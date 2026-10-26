package com.nutrice.pos.ui.billing

import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CartStateTest {

    private val cart = CartState(lines = listOf(CartLine(1, "Mango", 25, 5)))

    @Test
    fun cashGivenBelowTotalBlocksCharge() {
        assertTrue(cart.canCharge)
        assertFalse(cart.copy(received = 100).canCharge)
        assertTrue(cart.copy(received = 125).canCharge)
        assertTrue(cart.copy(received = 500).canCharge)
    }

    @Test
    fun splitChecksOnlyTheCashPart() {
        val split = cart.copy(method = PayMethod.SPLIT, splitGpay = "100")
        assertTrue(split.copy(received = 25).canCharge)
        assertFalse(split.copy(received = 20).canCharge)
    }
}
