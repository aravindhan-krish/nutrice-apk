package com.nutrice.pos.domain

import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BillingTest {

    @Test
    fun splitMustAddUpWithBothParts() {
        assertEquals(Payment(PayMethod.SPLIT, 60, 40), Payment.of(PayMethod.SPLIT, 100, 40))
        // ₹170 bill, ₹100 on GPay: only ₹70 cash counts, whatever note the customer hands over
        assertEquals(Payment(PayMethod.SPLIT, 70, 100), Payment.of(PayMethod.SPLIT, 170, 100))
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
    fun billNumberShowsDateShiftAndCount() {
        assertEquals("26OCT26-M001", BillNumber.format(LocalDateTime.of(2026, 10, 26, 14, 59), 1))
        assertEquals("26OCT26-E014", BillNumber.format(LocalDateTime.of(2026, 10, 26, 15, 0), 14))
        assertEquals("04JAN27-E1234", BillNumber.format(LocalDateTime.of(2027, 1, 4, 21, 0), 1234))
        assertEquals("bill-2026-10-26", BillNumber.counterName(LocalDate.of(2026, 10, 26)))
    }

    @Test
    fun rupeesFormatting() {
        assertEquals("₹120", rupees(120))
        assertEquals("₹5,345", rupees(5345))
        assertEquals("−₹20", rupees(-20))
    }
}
