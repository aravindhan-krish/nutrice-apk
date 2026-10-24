package com.nutrice.pos.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class Role(val label: String) { OWNER("Owner"), STAFF("Staff") }

/** PINs are stored only as "salt:hash" (PBKDF2), never as the digits. */
object Pin {
    private const val ITERATIONS = 20_000

    fun isValid(pin: String): Boolean = pin.length in 4..6 && pin.all(Char::isDigit)

    fun hash(pin: String, salt: ByteArray = ByteArray(16).also(SecureRandom()::nextBytes)): String {
        val enc = Base64.getEncoder()
        return enc.encodeToString(salt) + ":" + enc.encodeToString(derive(pin, salt))
    }

    fun verify(pin: String, stored: String?): Boolean {
        val parts = stored?.split(":")?.takeIf { it.size == 2 } ?: return false
        val dec = Base64.getDecoder()
        return MessageDigest.isEqual(derive(pin, dec.decode(parts[0])), dec.decode(parts[1]))
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray =
        SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, 256))
            .encoded
}

enum class ExpenseCategory(val label: String) {
    SELAVU("Selavu"),
    SALARY("Salary"),
    REPAIR("Repair"),
    SUPPLIER("Supplier"),
    OTHER("Other"),
}

enum class WasteReason(val label: String) {
    MELTED("Melted"),
    BROKEN("Broken"),
    POWER_CUT("Power cut"),
    EXPIRED("Expired"),
    OTHER("Other"),
}

enum class FixedCostKind(val label: String) { RENT("Rent"), EB("EB") }
