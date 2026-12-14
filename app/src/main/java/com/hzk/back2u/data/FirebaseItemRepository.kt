package com.hzk.back2u.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.hzk.back2u.domain.ItemInput
import com.hzk.back2u.domain.ItemStatus
import com.hzk.back2u.domain.ReviewStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.util.Date

class FirebaseItemRepository(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : ItemRepository {

    private val items = db.collection("items")

    private fun requireUid(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Not logged in")

    // The query itself filters by owner; the listener is removed when the flow is cancelled.
    override fun observeMyItems(): Flow<List<Item>> = callbackFlow {
        val registration = items
            .whereEqualTo("ownerId", requireUid())
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) trySend(snapshot.toObjects(Item::class.java))
            }
        awaitClose { registration.remove() }
    }

    override suspend fun getItem(id: String): Result<Item> = runCatching {
        items.document(id).get().await().toObject(Item::class.java)
            ?: throw IllegalStateException("Item not found")
    }

    override suspend fun getCategories(): Result<List<Category>> = runCatching {
        db.collection("categories").orderBy("sortOrder").get().await()
            .toObjects(Category::class.java)
    }

    override suspend fun addItem(input: ItemInput): Result<String> = runCatching {
        val data = mapOf(
            "ownerId" to requireUid(),
            "title" to input.title.trim(),
            "description" to input.description.trim(),
            "type" to input.type,
            "categoryId" to input.categoryId,
            "categoryName" to input.categoryName,
            "location" to input.location.trim(),
            "dateOccurred" to Date(requireNotNull(input.dateMillis)),
            "status" to ItemStatus.OPEN,
            // always created as pending: only the Cloud Function sets confirmed or rejected
            "reviewStatus" to ReviewStatus.PENDING,
            "rejectReason" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        items.add(data).await().id
    }

    override suspend fun updateItem(
        id: String,
        input: ItemInput,
        restartReview: Boolean
    ): Result<Unit> = runCatching {
        val data = mutableMapOf<String, Any>(
            "title" to input.title.trim(),
            "description" to input.description.trim(),
            "type" to input.type,
            "categoryId" to input.categoryId,
            "categoryName" to input.categoryName,
            "location" to input.location.trim(),
            "dateOccurred" to Date(requireNotNull(input.dateMillis)),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        // A changed title must be checked again by the server.
        if (restartReview) data["reviewStatus"] = ReviewStatus.PENDING
        items.document(id).update(data).await()
        Unit
    }

    // Changes only the status (and the update time). Everything else stays as it was.
    override suspend fun setStatus(id: String, status: String): Result<Unit> = runCatching {
        val data = mapOf(
            "status" to status,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        items.document(id).update(data).await()
        Unit
    }

    override suspend fun deleteItem(id: String): Result<Unit> = runCatching {
        items.document(id).delete().await()
        Unit
    }
}