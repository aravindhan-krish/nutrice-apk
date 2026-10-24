package com.nutrice.pos.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinTest {

    @Test
    fun rightPinVerifiesWrongOneDoesNot() {
        val stored = Pin.hash("4321")
        assertTrue(Pin.verify("4321", stored))
        assertFalse(Pin.verify("1234", stored))
        assertFalse("4321" in stored)
    }

    @Test
    fun samePinHashesDifferentlyEachTime() {
        assertNotEquals(Pin.hash("4321"), Pin.hash("4321"))
    }

    @Test
    fun missingOrBrokenHashNeverVerifies() {
        assertFalse(Pin.verify("4321", null))
        assertFalse(Pin.verify("4321", "garbage"))
    }

    @Test
    fun pinMustBeFourToSixDigits() {
        assertTrue(Pin.isValid("0000"))
        assertTrue(Pin.isValid("123456"))
        assertFalse(Pin.isValid("123"))
        assertFalse(Pin.isValid("1234567"))
        assertFalse(Pin.isValid("12a4"))
    }
}
