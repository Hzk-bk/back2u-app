package com.hzk.back2u.testing

import com.hzk.back2u.data.Item
import com.hzk.back2u.domain.ItemStatus
import com.hzk.back2u.domain.ItemType
import java.util.Date

/** A fixed "now" so no test depends on today's date: 2026-12-01 10:00 UTC. */
const val NOW = 1_796_119_200_000L
const val DAY = 24L * 60 * 60 * 1000

fun item(
    id: String = "1",
    title: String = "Black wallet",
    description: String = "",
    location: String = "Library",
    categoryName: String = "Other",
    status: String = ItemStatus.OPEN,
    daysAgo: Long = 1
) = Item(
    id = id,
    ownerId = "user-1",
    title = title,
    description = description,
    type = ItemType.LOST,
    categoryId = "other",
    categoryName = categoryName,
    location = location,
    dateOccurred = Date(NOW - daysAgo * DAY),
    status = status
)
