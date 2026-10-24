package com.nutrice.pos.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillingTest {

    @Test
    fun splitMustAddUpWithBothParts() {
        assertEquals(Payment(PayMethod.SPLIT, 60, 40), Payment.of(PayMethod.SPLIT, 100, 60))
        assertNull(Payment.of(PayMethod.SPLIT, 100, 100))
        assertNull(Payment.of(PayMethod.SPLIT, 100, 0))
        assertNull(Payment.of(PayMethod.SPLIT, 100, 150))
        assertNull(Payment.of(PayMethod.SPLIT, 100, null))
    }

    @Test
    fun cashAndGpayTakeTheWholeTotal() {
        assertEquals(Payment(PayMethod.CASH, 120, 0), Payment.of(PayMethod.CASH, 120))
        assertEquals(Payment(PayMethod.GPAY, 0, 120), Payment.of(PayMethod.GPAY, 120))
    }

    @Test
    fun billNumberFollowsIndianFinancialYear() {
        assertEquals(2025, BillNumber.fiscalYearStart(LocalDate.of(2026, 3, 31)))
        assertEquals(2026, BillNumber.fiscalYearStart(LocalDate.of(2026, 4, 1)))
        assertEquals("NP-2026-000123", BillNumber.format(2026, 123))
    }

    @Test
    fun rupeesFormatting() {
        assertEquals("₹120", rupees(120))
        assertEquals("₹5,345", rupees(5345))
        assertEquals("−₹20", rupees(-20))
    }
}
