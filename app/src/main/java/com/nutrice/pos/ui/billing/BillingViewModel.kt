package com.nutrice.pos.ui.billing

import com.nutrice.pos.domain.costPaiseOf
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nutrice.pos.data.BillRepository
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
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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
) : java.io.Serializable {
    val total: Long get() = lines.sumOf { it.amount }
    val count: Int get() = lines.sumOf { it.qty }
    val payment: Payment? get() = Payment.of(method, total, splitGpay.toLongOrNull())
    // a typed amount below the cash due blocks the bill, so the drawer is never short
    val canCharge: Boolean get() = lines.isNotEmpty() && !saving && payment?.let { (received ?: it.cash) >= it.cash } == true
    fun qtyOf(itemId: Long): Int = lines.firstOrNull { it.itemId == itemId }?.qty ?: 0
}

private const val CART = "cart"

/** A cart caught mid-save may already be a bill in the database, so it is dropped instead of risking a second charge. */
private fun restore(s: CartState?): CartState = when {
    s == null -> CartState()
    s.saving -> CartState(category = s.category)
    else -> s.copy(message = null, savedOk = false, undoLines = null)
}

class BillingViewModel(
    items: ItemDao,
    private val bills: BillRepository,
    saved: SavedStateHandle = SavedStateHandle(),
    private val staff: () -> String,
) : ViewModel() {

    val menu: StateFlow<List<ItemWithStock>> =
        items.observeVisible().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    // Android may kill the app in the background (the cashier checking GPay for the payment); the open cart comes back with it
    private val _cart = MutableStateFlow(restore(saved.get<CartState>(CART)))
    val cart: StateFlow<CartState> = _cart.asStateFlow()

    init {
        _cart.onEach { saved[CART] = it }.launchIn(viewModelScope)
    }

    fun pickCategory(c: String) = _cart.update { it.copy(category = c) }

    fun add(item: ItemWithStock) = change(item.item.id, item.item.name, item.item.price, +1, costPaiseOf(item.item.category))

    fun change(itemId: Long, name: String, price: Long, delta: Int, costPaise: Long = 0) = _cart.update { s ->
        val existing = s.lines.firstOrNull { it.itemId == itemId }
        val lines = when {
            existing == null && delta > 0 -> s.lines + CartLine(itemId, name, price, delta, costPaise)
            existing == null -> s.lines
            else -> s.lines.mapNotNull { if (it.itemId == itemId) it.copy(qty = it.qty + delta).takeIf { l -> l.qty > 0 } else it }
        }
        s.copy(lines = lines, message = null, undoLines = null)
    }

    fun clear() = _cart.update {
        if (it.lines.isEmpty()) it
        else it.copy(lines = emptyList(), splitGpay = "", received = null, message = "Bill cleared", savedOk = false, undoLines = it.lines)
    }

    fun undoClear() = _cart.update { s -> s.undoLines?.let { s.copy(lines = it, undoLines = null, message = null) } ?: s }

    // received is per cash amount due, so it resets when that amount's meaning changes
    fun pickMethod(m: PayMethod) = _cart.update { it.copy(method = m, received = null) }

    fun setSplitGpay(text: String) = _cart.update { it.copy(splitGpay = text.filter(Char::isDigit).take(6), received = null) }

    fun setReceived(amount: Long) = _cart.update { it.copy(received = amount) }

    fun dismissMessage() = _cart.update { it.copy(message = null, savedOk = false, undoLines = null) }

    fun charge() {
        val s = _cart.value
        val payment = s.payment ?: return
        if (!s.canCharge) return
        _cart.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching { bills.save(s.lines, payment, staff = staff()) }
                .onSuccess { bill ->
                    _cart.update {
                        CartState(category = it.category, method = PayMethod.CASH, message = "Bill ${bill.billNo} saved · ${rupees(bill.total)} ${payment.method.label}", savedOk = true)
                    }
                }
                .onFailure { e ->
                    // the cart stays on screen so nothing typed is lost
                    _cart.update { it.copy(saving = false, message = "Not saved: ${e.message ?: "unknown error"}") }
                }
        }
    }
}
