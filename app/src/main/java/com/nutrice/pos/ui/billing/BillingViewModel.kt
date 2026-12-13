package com.nutrice.pos.ui.billing

import com.nutrice.pos.domain.costPaiseOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.BillEntity
import com.nutrice.pos.data.ItemDao
import com.nutrice.pos.data.ItemWithStock
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import com.nutrice.pos.domain.rupees
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import java.util.UUID

data class CartState(
    /** Selected menu tab, see [menuGroup]. */
    val category: String = "Ice Cream · ₹25",
    val lines: List<CartLine> = emptyList(),
    val method: PayMethod = PayMethod.CASH,
    /** GPay part typed for a split payment; the rest is cash. */
    val splitGpay: String = "",
    /** Cash handed over by the customer, for the change line. Null = exact. */
    val received: Long? = null,
    val saving: Boolean = false,
    val message: String? = null,
    /** True when [message] reports a saved bill (success haptic), false for errors. */
    val savedOk: Boolean = false,
    /** Lines wiped by the last Clear, so the snackbar can put them back. */
    val undoLines: List<CartLine>? = null,
    /** Kept until this attempt is known to have committed or rolled back. */
    val checkoutId: String? = null,
    val savedBillId: Long? = null,
    val savedBillDay: String? = null,
) : java.io.Serializable {
    val total: Long get() = lines.sumOf { it.amount }
    val count: Int get() = lines.sumOf { it.qty }
    val payment: Payment? get() = Payment.of(method, total, splitGpay.toLongOrNull())
    // a typed amount below the cash due blocks the bill, so the drawer is never short
    val canCharge: Boolean get() = lines.isNotEmpty() && !saving && payment?.let { (received ?: it.cash) >= it.cash } == true
    val editable: Boolean get() = !saving && checkoutId == null
    fun qtyOf(itemId: Long): Int = lines.firstOrNull { it.itemId == itemId }?.qty ?: 0
}

internal fun CartState.canSubmitPayment(digitalVerified: Boolean): Boolean = canCharge && (checkoutId != null || method == PayMethod.CASH || digitalVerified)

private const val CART = "cart"

private fun restore(s: CartState?): CartState = when {
    s == null -> CartState()
    s.saving && s.checkoutId == null -> s.copy(saving = false, message = "Checkout was interrupted. Check recent bills before saving again.", savedOk = false, undoLines = null)
    else -> s.copy(saving = s.checkoutId != null, message = null, savedOk = false, undoLines = null, savedBillId = null, savedBillDay = null)
}

class BillingViewModel(
    items: ItemDao,
    private val bills: BillRepository,
    private val saved: SavedStateHandle,
    private val staff: () -> String,
) : ViewModel() {

    val menu: StateFlow<List<ItemWithStock>> =
        items.observeVisible().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    // Android may kill the app in the background (the cashier checking GPay for the payment); the open cart comes back with it
    private val _cart = MutableStateFlow(restore(saved.get<CartState>(CART)))
    val cart: StateFlow<CartState> = _cart.asStateFlow()

    init {
        saved[CART] = _cart.value
        _cart.value.checkoutId?.let { id ->
            viewModelScope.launch { resolve(id, "Checkout was interrupted. The bill was not saved; review it and try again.") }
        }
    }

    private fun update(block: (CartState) -> CartState) {
        _cart.update(block)
        // Persist the identity synchronously before a save coroutine can reach the database.
        saved[CART] = _cart.value
    }

    fun pickCategory(c: String) = update { if (it.editable) it.copy(category = c) else it }

    fun add(item: ItemWithStock) = change(item.item.id, item.item.name, item.item.price, +1, costPaiseOf(item.item.category))

    fun change(itemId: Long, name: String, price: Long, delta: Int, costPaise: Long = 0) = update { s ->
        if (!s.editable) return@update s
        val existing = s.lines.firstOrNull { it.itemId == itemId }
        val lines = when {
            existing == null && delta > 0 -> s.lines + CartLine(itemId, name, price, delta, costPaise)
            existing == null -> s.lines
            else -> s.lines.mapNotNull { if (it.itemId == itemId) it.copy(qty = it.qty + delta).takeIf { l -> l.qty > 0 } else it }
        }
        s.copy(lines = lines, message = null, undoLines = null)
    }

    fun clear() = update {
        if (!it.editable || it.lines.isEmpty()) it
        else it.copy(lines = emptyList(), splitGpay = "", received = null, message = "Bill cleared", savedOk = false, undoLines = it.lines)
    }

    fun undoClear() = update { s -> if (s.editable) s.undoLines?.let { s.copy(lines = it, undoLines = null, message = null) } ?: s else s }

    // received is per cash amount due, so it resets when that amount's meaning changes
    fun pickMethod(m: PayMethod) = update { if (it.editable) it.copy(method = m, received = null) else it }

    fun setSplitGpay(text: String) = update { if (it.editable) it.copy(splitGpay = text.filter(Char::isDigit).take(6), received = null) else it }

    fun setReceived(amount: Long) = update { if (it.editable) it.copy(received = amount) else it }

    fun dismissMessage() = update { it.copy(message = null, savedOk = false, undoLines = null, savedBillId = null, savedBillDay = null) }

    private fun saved(bill: BillEntity) = update {
        CartState(category = it.category, message = "Bill ${bill.billNo} saved · ${rupees(bill.total)} ${PayMethod.valueOf(bill.method).label}", savedOk = true, savedBillId = bill.id, savedBillDay = bill.day)
    }

    private suspend fun resolve(id: String, notSaved: String) {
        try {
            val bill = bills.byCheckoutId(id)
            if (bill != null) saved(bill)
            else update { it.copy(saving = false, checkoutId = null, message = notSaved) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Keep the frozen attempt so Retry can only resolve/save this same bill.
            update { it.copy(saving = false, message = "Could not verify the last save. Retry to check it safely: ${e.message ?: "storage unavailable"}") }
        }
    }

    fun charge() {
        val s = _cart.value
        val payment = s.payment ?: return
        if (!s.canCharge) return
        val id = s.checkoutId ?: UUID.randomUUID().toString()
        update { it.copy(saving = true, checkoutId = id, message = null, undoLines = null) }
        viewModelScope.launch {
            try {
                saved(bills.save(s.lines, payment, staff = staff(), checkoutId = id))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                resolve(id, "Not saved: ${e.message ?: "storage unavailable"}")
            }
        }
    }
}
