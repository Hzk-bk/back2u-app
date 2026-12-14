package com.hzk.back2u.ui.items

import com.hzk.back2u.data.Category
import com.hzk.back2u.domain.ItemType
import com.hzk.back2u.testing.DAY
import com.hzk.back2u.testing.FakeItemRepository
import com.hzk.back2u.testing.MainDispatcherRule
import com.hzk.back2u.testing.NOW
import com.hzk.back2u.testing.item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ItemFormViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repo = FakeItemRepository()

    private fun newForm(itemId: String? = null) =
        ItemFormViewModel(repo, itemId, clock = { NOW })

    private fun ItemFormViewModel.fillValidLostItem() {
        onTitleChange("Black wallet")
        onCategorySelected(Category("bags", "Bags", 1))
        onDateSelected(NOW - DAY)
    }

    @Test
    fun save_withEmptyTitle_showsError_andDoesNotWrite() {
        val vm = newForm()
        vm.fillValidLostItem()
        vm.onTitleChange("")

        vm.save()

        assertEquals("Title is required", vm.uiState.value.errors.title)
        assertTrue(repo.added.isEmpty())
        assertFalse(vm.uiState.value.saved)
    }

    @Test
    fun save_foundItemWithoutLocation_showsLocationError_andDoesNotWrite() {
        val vm = newForm()
        vm.fillValidLostItem()
        vm.onTypeChange(ItemType.FOUND)

        vm.save()

        assertEquals("Location is required for a found item", vm.uiState.value.errors.location)
        assertTrue(repo.added.isEmpty())
    }

    @Test
    fun save_withValidInput_addsTheItem_andReportsSuccess() {
        val vm = newForm()
        vm.fillValidLostItem()

        vm.save()

        assertEquals(1, repo.added.size)
        assertEquals("Black wallet", repo.added.first().title)
        assertEquals("bags", repo.added.first().categoryId)
        assertTrue(vm.uiState.value.saved)
        assertFalse(vm.uiState.value.isSaving)
    }

    @Test
    fun save_whenTheRepositoryFails_showsAReadableError() {
        repo.failWrites = true
        val vm = newForm()
        vm.fillValidLostItem()

        vm.save()

        assertEquals(1, repo.added.size)
        assertFalse(vm.uiState.value.saved)
        assertFalse(vm.uiState.value.isSaving)
        assertNotNull(vm.uiState.value.saveError)
        assertEquals(
            "Could not save the item. Check your connection and try again.",
            vm.uiState.value.saveError
        )
    }

    @Test
    fun editMode_loadsTheItem_andSaveUpdatesInsteadOfAdding() {
        repo.items.value = listOf(item(id = "abc", title = "Old title"))
        val vm = newForm(itemId = "abc")
        assertEquals("Old title", vm.uiState.value.title)

        vm.onTitleChange("New title")
        vm.save()

        assertTrue(repo.added.isEmpty())
        assertEquals(1, repo.updated.size)
        assertEquals("abc", repo.updated.first().first)
        assertEquals("New title", repo.updated.first().second.title)
        assertTrue(vm.uiState.value.saved)
    }

    @Test
    fun editMode_changingTheTitle_asksForANewReview() {
        repo.items.value = listOf(item(id = "abc", title = "Old title"))
        val vm = newForm(itemId = "abc")

        vm.onTitleChange("New title")
        vm.save()

        assertEquals(listOf(true), repo.restartedReview)
    }

    @Test
    fun editMode_keepingTheTitle_doesNotAskForANewReview() {
        repo.items.value = listOf(item(id = "abc", title = "Old title"))
        val vm = newForm(itemId = "abc")

        vm.onDescriptionChange("Only the description changed")
        vm.save()

        assertEquals(listOf(false), repo.restartedReview)
    }

    @Test
    fun loadingTheCategories_whenTheyFail_showsALoadError() {
        repo.failCategories = true

        val vm = newForm()

        assertNotNull(vm.uiState.value.loadError)
        assertFalse(vm.uiState.value.isLoading)
    }

    @Test
    fun typingInAField_clearsItsOldError() {
        val vm = newForm()
        vm.save()
        assertNotNull(vm.uiState.value.errors.title)

        vm.onTitleChange("Wallet")

        assertNull(vm.uiState.value.errors.title)
    }
}
