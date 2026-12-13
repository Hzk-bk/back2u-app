package com.hzk.back2u.ui.items

import com.hzk.back2u.domain.ItemStatus
import com.hzk.back2u.testing.FakeItemRepository
import com.hzk.back2u.testing.MainDispatcherRule
import com.hzk.back2u.testing.item
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class ItemListViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val wallet = item(id = "1", title = "Black wallet", daysAgo = 3)
    private val keys = item(id = "2", title = "House keys", daysAgo = 1)

    @Test
    fun items_areShownNewestFirst() {
        val vm = ItemListViewModel(FakeItemRepository(listOf(wallet, keys)))

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(listOf("2", "1"), vm.uiState.value.items.map { it.id })
    }

    @Test
    fun whenLoadingFails_showsAReadableError_insteadOfCrashing() {
        val repo = FakeItemRepository().apply { failObserve = true }

        val vm = ItemListViewModel(repo)

        assertFalse(vm.uiState.value.isLoading)
        assertEquals(
            "Could not load items. Check your connection and try again.",
            vm.uiState.value.error
        )
    }

    @Test
    fun searchQuery_changesOnlyTheVisibleItems() {
        val vm = ItemListViewModel(FakeItemRepository(listOf(wallet, keys)))

        vm.onQueryChange("keys")

        assertEquals(listOf("2"), vm.uiState.value.visibleItems.map { it.id })
        assertEquals(2, vm.uiState.value.items.size)
    }

    @Test
    fun tappingDelete_opensTheDialog_withoutDeleting() {
        val repo = FakeItemRepository(listOf(wallet))
        val vm = ItemListViewModel(repo)

        vm.onDeleteClick(wallet)

        assertEquals(wallet, vm.uiState.value.itemToDelete)
        assertTrue(repo.deleted.isEmpty())
    }

    @Test
    fun cancellingTheDeleteDialog_leavesTheItemUntouched() {
        val repo = FakeItemRepository(listOf(wallet))
        val vm = ItemListViewModel(repo)
        vm.onDeleteClick(wallet)

        vm.onDeleteDismiss()

        assertNull(vm.uiState.value.itemToDelete)
        assertTrue(repo.deleted.isEmpty())
    }

    @Test
    fun confirmingDelete_deletesTheItem_andShowsAMessage() {
        val repo = FakeItemRepository(listOf(wallet))
        val vm = ItemListViewModel(repo)
        vm.onDeleteClick(wallet)

        vm.onDeleteConfirm()

        assertEquals(listOf("1"), repo.deleted)
        assertEquals("Deleted \"Black wallet\"", vm.uiState.value.message)
    }

    @Test
    fun confirmingDelete_whenItFails_showsAReadableMessage() {
        val repo = FakeItemRepository(listOf(wallet)).apply { failWrites = true }
        val vm = ItemListViewModel(repo)
        vm.onDeleteClick(wallet)

        vm.onDeleteConfirm()

        assertEquals("Could not delete \"Black wallet\". Try again.", vm.uiState.value.message)
    }

    @Test
    fun togglingAnOpenItem_marksItReturned() {
        val repo = FakeItemRepository(listOf(wallet))
        val vm = ItemListViewModel(repo)

        vm.onToggleStatus(wallet)

        assertEquals(listOf("1" to ItemStatus.RETURNED), repo.statusChanges)
        assertEquals("Marked \"Black wallet\" as returned", vm.uiState.value.message)
    }

    @Test
    fun togglingAReturnedItem_opensItAgain() {
        val returned = wallet.copy(status = ItemStatus.RETURNED)
        val repo = FakeItemRepository(listOf(returned))
        val vm = ItemListViewModel(repo)

        vm.onToggleStatus(returned)

        assertEquals(listOf("1" to ItemStatus.OPEN), repo.statusChanges)
        assertNotNull(vm.uiState.value.message)
    }
}
