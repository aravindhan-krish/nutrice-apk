package com.nutrice.pos.ui.stock

import com.nutrice.pos.data.ItemEntity
import com.nutrice.pos.data.StockRow
import org.junit.Assert.assertEquals
import org.junit.Test

class StockFilterTest {
    private val rows = listOf(
        row(1, "Mango", 25, 8), row(2, "Chocolate", 25, 5),
        row(3, "Mango Kulfi", 40, 0), row(4, "Pista", 25, -1),
    )

    private fun row(id: Long, name: String, price: Long, stock: Int) =
        StockRow(ItemEntity(id = id, name = name, category = "P25", price = price, color = 0, sort = 0), stock, 0)

    @Test
    fun categoryAndStockFiltersPreserveOrderAndRespectLowStockBoundary() {
        assertEquals(listOf(1L, 2L, 4L), filterStockRows(rows, "Ice Cream · ₹25", "", StockFilter.ALL).map { it.item.id })
        assertEquals(listOf(2L), filterStockRows(rows, "Ice Cream · ₹25", "", StockFilter.LOW).map { it.item.id })
        assertEquals(listOf(4L), filterStockRows(rows, "Ice Cream · ₹25", "", StockFilter.OUT).map { it.item.id })
    }

    @Test
    fun searchSpansCategoriesAndCombinesWithStockFilter() {
        assertEquals(listOf(1L, 3L), filterStockRows(rows, "Ice Cream · ₹25", " MANGO ", StockFilter.ALL).map { it.item.id })
        assertEquals(listOf(3L), filterStockRows(rows, "Ice Cream · ₹25", "mango", StockFilter.OUT).map { it.item.id })
        assertEquals(emptyList<StockRow>(), filterStockRows(rows, "Ice Cream · ₹25", "missing", StockFilter.ALL))
        assertEquals(emptyList<StockRow>(), filterStockRows(emptyList(), "", "", StockFilter.ALL))
    }
}
