package com.hzk.back2u.domain

import com.hzk.back2u.testing.item
import org.junit.Assert.assertEquals
import org.junit.Test

class ItemFilterTest {

    private val wallet = item(id = "1", title = "Black wallet", location = "Library", categoryName = "Bags")
    private val keys = item(id = "2", title = "House keys", description = "Blue keychain", location = "Main gate", categoryName = "Keys")
    private val phone = item(id = "3", title = "Phone", location = "Canteen", categoryName = "Electronics", status = ItemStatus.RETURNED)
    private val all = listOf(wallet, keys, phone)

    @Test
    fun emptyQuery_returnsAllItems() {
        assertEquals(all, filterItems(all, ""))
    }

    @Test
    fun blankQuery_isTreatedAsEmpty() {
        assertEquals(all, filterItems(all, "   "))
    }

    @Test
    fun query_matchesTitle_ignoringCase() {
        assertEquals(listOf(wallet), filterItems(all, "WALLET"))
    }

    @Test
    fun query_matchesLocation() {
        assertEquals(listOf(keys), filterItems(all, "main gate"))
    }

    @Test
    fun query_matchesDescriptionAndCategoryName() {
        assertEquals(listOf(keys), filterItems(all, "keychain"))
        assertEquals(listOf(phone), filterItems(all, "electronics"))
    }

    @Test
    fun query_withNoMatch_returnsEmptyList() {
        assertEquals(emptyList<Any>(), filterItems(all, "umbrella"))
    }

    @Test
    fun hideReturned_leavesOutReturnedItems() {
        assertEquals(listOf(wallet, keys), filterItems(all, "", hideReturned = true))
    }

    @Test
    fun hideReturned_worksTogetherWithTheQuery() {
        assertEquals(emptyList<Any>(), filterItems(all, "phone", hideReturned = true))
    }

    @Test
    fun toggledStatus_opensAReturnedItem() {
        assertEquals(ItemStatus.OPEN, toggledStatus(ItemStatus.RETURNED))
    }

    @Test
    fun toggledStatus_returnsAnOpenItem() {
        assertEquals(ItemStatus.RETURNED, toggledStatus(ItemStatus.OPEN))
    }
}
