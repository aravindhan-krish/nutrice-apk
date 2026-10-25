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
    fun everySeedFlavourHasAPicture() {
        assertEquals(emptyList<String>(), MenuSeed.items.map { it.name }.filter { flavourEmoji(it) == null })
    }

    @Test
    fun priceComesFromCategory() {
        assertEquals(40L, MenuSeed.items.first { it.name == "Badam Kulfi" }.price)
        assertEquals(10L, MenuSeed.items.first { it.name == "Grape" }.price)
    }
}
