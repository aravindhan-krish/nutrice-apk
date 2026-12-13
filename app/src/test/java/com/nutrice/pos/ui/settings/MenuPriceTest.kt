package com.nutrice.pos.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MenuPriceTest {
    @Test
    fun acceptsCustomWholeRupeeAmounts() {
        assertEquals(1L, parseMenuPrice("1"))
        assertEquals(35L, parseMenuPrice("35"))
        assertEquals(65L, parseMenuPrice("65"))
        assertEquals(999_999L, parseMenuPrice("999999"))
    }

    @Test
    fun rejectsEmptyDecimalNegativeAndOutOfRangeAmounts() {
        listOf("", " ", "0", "-35", "35.50", "₹35", "abc", "1000000", "999999999999999999999").forEach {
            assertNull(it, parseMenuPrice(it))
        }
    }
}
