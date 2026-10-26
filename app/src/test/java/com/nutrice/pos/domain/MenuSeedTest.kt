package com.nutrice.pos.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MenuSeedTest {

    @Test
    fun seedMatchesMenuBoards() {
        assertEquals(44, MenuSeed.items.size)
        val counts = Category.entries.associateWith { MenuSeed.inCategory(it).size }
        assertEquals(
            mapOf(
                Category.P10 to 7, Category.P25 to 18, Category.P30 to 7,
                Category.P40 to 4, Category.KULFI to 4, Category.P50 to 4,
            ),
            counts,
        )
    }

    @Test
    fun namesAreUnique() {
        assertEquals(MenuSeed.items.size, MenuSeed.items.map { it.name }.toSet().size)
    }

    @Test
    fun priceComesFromCategory() {
        assertEquals(40L, MenuSeed.items.first { it.name == "Badam Kulfi" }.price)
        assertEquals(10L, MenuSeed.items.first { it.name == "Grape" }.price)
    }

    @Test
    fun profitSheetMatchesTheOwnersTable() {
        // S. No., rate, buying price (paise), percentage, profit (paise), exactly as the owner's sheet
        val rows = profitByRate.mapIndexed { n, c -> listOf(n + 1L, c.price, c.costPaise, c.costPaise / c.price, c.price * 100 - c.costPaise) }
        assertEquals(
            listOf(
                listOf(1L, 10L, 700L, 70L, 300L),
                listOf(2L, 25L, 1500L, 60L, 1000L),
                listOf(3L, 30L, 1950L, 65L, 1050L),
                listOf(4L, 40L, 2600L, 65L, 1400L),
                listOf(5L, 50L, 3000L, 60L, 2000L),
            ),
            rows,
        )
        assertEquals(2600L, costPaiseOf("KULFI"))
        assertEquals(0L, costPaiseOf("GONE"))
    }
}
