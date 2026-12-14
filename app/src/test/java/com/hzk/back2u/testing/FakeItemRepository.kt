package com.hzk.back2u.testing

import com.hzk.back2u.data.Category
import com.hzk.back2u.data.Item
import com.hzk.back2u.data.ItemRepository
import com.hzk.back2u.domain.ItemInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow

/** In-memory ItemRepository for unit tests. It records every call so tests can check them. */
class FakeItemRepository(
    initialItems: List<Item> = emptyList(),
    var categories: List<Category> = listOf(Category("bags", "Bags", 1), Category("keys", "Keys", 2))
) : ItemRepository {

    val items = MutableStateFlow(initialItems)

    // switches to simulate failures
    var failObserve = false
    var failCategories = false
    var failWrites = false

    // recorded calls
    val added = mutableListOf<ItemInput>()
    val updated = mutableListOf<Pair<String, ItemInput>>()
    val restartedReview = mutableListOf<Boolean>()
    val statusChanges = mutableListOf<Pair<String, String>>()
    val deleted = mutableListOf<String>()

    override fun observeMyItems(): Flow<List<Item>> =
        if (failObserve) flow { throw IllegalStateException("offline") } else items

    override suspend fun getItem(id: String): Result<Item> =
        items.value.firstOrNull { it.id == id }
            ?.let { Result.success(it) }
            ?: Result.failure(IllegalStateException("Item not found"))

    override suspend fun getCategories(): Result<List<Category>> =
        if (failCategories) Result.failure(IllegalStateException("offline"))
        else Result.success(categories)

    override suspend fun addItem(input: ItemInput): Result<String> {
        added += input
        return if (failWrites) Result.failure(IllegalStateException("offline"))
        else Result.success("new-id")
    }

    override suspend fun updateItem(
        id: String,
        input: ItemInput,
        restartReview: Boolean
    ): Result<Unit> {
        updated += id to input
        restartedReview += restartReview
        return if (failWrites) Result.failure(IllegalStateException("offline"))
        else Result.success(Unit)
    }

    override suspend fun setStatus(id: String, status: String): Result<Unit> {
        statusChanges += id to status
        return if (failWrites) Result.failure(IllegalStateException("offline"))
        else Result.success(Unit)
    }

    override suspend fun deleteItem(id: String): Result<Unit> {
        deleted += id
        return if (failWrites) Result.failure(IllegalStateException("offline"))
        else Result.success(Unit)
    }
}
