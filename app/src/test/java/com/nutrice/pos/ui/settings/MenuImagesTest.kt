package com.nutrice.pos.ui.settings

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Looper
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import com.nutrice.pos.NutriceApp
import com.nutrice.pos.backup.photosDir
import com.nutrice.pos.data.ItemEntity
import com.nutrice.pos.data.ItemWithStock
import com.nutrice.pos.data.BillRepository
import com.nutrice.pos.data.DayRepository
import com.nutrice.pos.data.MoveType
import com.nutrice.pos.data.StockMoveEntity
import com.nutrice.pos.domain.Category
import com.nutrice.pos.domain.CartLine
import com.nutrice.pos.domain.PayMethod
import com.nutrice.pos.domain.Payment
import com.nutrice.pos.domain.costPaiseOf
import com.nutrice.pos.ui.billing.BillingViewModel
import com.nutrice.pos.ui.billing.menuGroup
import com.nutrice.pos.ui.billing.menuGroups
import com.nutrice.pos.ui.billing.uploadedPhoto
import java.io.File
import java.util.UUID
import java.time.LocalDateTime
import kotlinx.coroutines.cancel
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
// Robolectric's native file-image decoder on Windows requires an API below 35.
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MenuImagesTest {
    private val app = ApplicationProvider.getApplicationContext<NutriceApp>()
    private val db = app.db
    private val vm = SettingsViewModel(app)

    @After
    fun tearDown() { vm.viewModelScope.cancel() }

    private suspend fun original(): ItemEntity = withTimeout(10_000) {
        val item = async { db.itemDao().observeAll().first { it.isNotEmpty() }.first() }
        while (!item.isCompleted) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(10)
        }
        item.await()
    }

    private suspend fun awaitSave() = withTimeout(10_000) {
        while (vm.saving.value) {
            shadowOf(Looper.getMainLooper()).idle()
            delay(10)
        }
    }

    private suspend fun upload(): String {
        val source = File(app.cacheDir, "${UUID.randomUUID()}.png")
        val bitmap = Bitmap.createBitmap(2048, 1024, Bitmap.Config.ARGB_8888)
        try {
            source.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            return requireNotNull(vm.savePhoto(Uri.fromFile(source))) { vm.error.value.orEmpty() }
        } finally {
            bitmap.recycle()
            source.delete()
        }
    }

    @Test
    fun marginInputUsesExactPaiseAndCannotExceedSellingPrice() {
        assertEquals(400L, parseMenuMargin("4", 10))
        assertEquals(425L, parseMenuMargin("4.25", 10))
        assertEquals(0L, parseMenuMargin("0", 10))
        assertNull(parseMenuMargin("10.01", 10))
        assertNull(parseMenuMargin("-1", 10))
        assertNull(parseMenuMargin("4.001", 10))
    }

    @Test
    fun newFlavourSavesAnUploadedImageForBilling() = runBlocking {
        original()
        val photo = upload()
        vm.addItem("New flavour", "Ice Cream", Category.P25, 35, photo)
        awaitSave()

        val item = db.itemDao().observeVisible().first().single { it.item.name == "New flavour" }.item
        assertEquals(photo, item.photo)
        assertEquals(35L, item.price)
        assertEquals(Category.P25.name, item.category)
        assertEquals("Ice Cream · ₹35", item.menuGroup())
        assertNotNull(uploadedPhoto(app, photo))
        val bitmap = BitmapFactory.decodeFile(File(photosDir(app), photo).path)
        assertEquals(512, bitmap.width)
        assertEquals(256, bitmap.height)
        bitmap.recycle()
        assertEquals("newItem", vm.completed.value)
    }

    @Test
    fun typedCategoryIsSavedReusedAndAvailableInMenuBillingAndStock() = runBlocking {
        original()
        vm.addItem("Rose milk", "  Milkshakes  ", Category.P25, 65, null)
        awaitSave()

        val item = db.itemDao().observeVisible().first().single { it.item.name == "Rose milk" }.item
        assertEquals("Milkshakes", item.type)
        assertEquals(Category.P25.name, item.category)
        assertEquals("Milkshakes", db.stockDao().observeRows("2026-11-13").first().single { it.item.id == item.id }.item.type)

        vm.addItem("Chocolate shake", item.type, Category.P25, 65, null)
        awaitSave()
        val items = db.itemDao().observeAll().first()
        assertEquals(2, items.count { it.type == "Milkshakes" })
        assertEquals(1, menuGroups(items).count { it == "Milkshakes · ₹65" })
    }

    @Test
    fun replacingImageKeepsOtherDetailsAndStock() = runBlocking {
        val item = original()
        db.stockDao().insert(StockMoveEntity(itemId = item.id, day = "2026-11-13", qty = 9, type = MoveType.IN, createdAt = 0))
        val first = upload()
        vm.updateItem(item, Category.valueOf(item.category), item.price, first)
        awaitSave()
        val saved = requireNotNull(db.itemDao().get(item.id))
        assertNotNull(uploadedPhoto(app, first))

        val replacement = upload()
        assertNotEquals(first, replacement)
        // Picking an image only changes the draft until Save changes is tapped.
        assertEquals(first, db.itemDao().get(item.id)?.photo)
        vm.updateItem(saved, Category.valueOf(saved.category), saved.price, replacement)
        awaitSave()

        assertEquals(item.copy(photo = replacement), db.itemDao().get(item.id))
        assertEquals(replacement, db.itemDao().observeVisible().first().single { it.item.id == item.id }.item.photo)
        assertNotNull(uploadedPhoto(app, replacement))
        assertEquals(9, db.stockDao().stockOf(item.id))
        assertEquals("item:${item.id}", vm.completed.value)
    }

    @Test
    fun imageAndPriceCanBeSavedTogether() = runBlocking {
        val item = original()
        val photo = upload()
        vm.updateItem(item, Category.P40, 45, photo)
        awaitSave()

        assertEquals(item.copy(category = Category.P40.name, price = 45, photo = photo), db.itemDao().get(item.id))
    }

    @Test
    fun imageOnlyEditPreservesALegacyPrice() = runBlocking {
        original()
        val item = ItemEntity(name = "Legacy flavour", category = "legacy", price = 27, color = 0, sort = 100)
        val id = db.itemDao().insert(item)
        val photo = upload()
        vm.updateItem(item.copy(id = id), null, item.price, photo)
        awaitSave()

        assertEquals(item.copy(id = id, photo = photo), db.itemDao().get(id))
    }

    @Test
    fun unreadableImageLeavesTheExistingImageAndNoPartialFile() = runBlocking {
        val item = original()
        val photo = upload()
        vm.updateItem(item, Category.valueOf(item.category), item.price, photo)
        awaitSave()
        val before = photosDir(app).list().orEmpty().toSet()
        val invalid = File(app.cacheDir, "invalid-image.txt").apply { writeText("not an image") }
        try {
            assertNull(vm.savePhoto(Uri.fromFile(invalid)))
            assertFalse(vm.saving.value)
            assertTrue(vm.error.value.orEmpty().startsWith("Photo not added:"))
            assertEquals(before, photosDir(app).list().orEmpty().toSet())
            assertEquals(photo, db.itemDao().get(item.id)?.photo)
        } finally { invalid.delete() }
    }

    @Test
    fun priceOnlyEditPreservesTheImageAndBuyingCost() = runBlocking {
        val item = original()
        val photo = upload()
        vm.updateItem(item, Category.valueOf(item.category), item.price, photo)
        awaitSave()
        val saved = requireNotNull(db.itemDao().get(item.id))

        vm.updateItem(saved, Category.valueOf(saved.category), 65, saved.photo)
        awaitSave()

        assertEquals(saved.copy(price = 65), db.itemDao().get(item.id))
        assertNull(vm.error.value)
    }

    @Test
    fun invalidPricesCannotAddOrChangeAFlavour() = runBlocking {
        val item = original()
        val count = db.itemDao().count()
        for (price in listOf(0L, -1L, 1_000_000L, Long.MAX_VALUE)) {
            vm.updateItem(item, Category.P40, price, "changed.jpg")
            awaitSave()
            assertNotNull(vm.error.value)
            assertNull(vm.completed.value)
            assertEquals(item, db.itemDao().get(item.id))

            vm.addItem("Invalid price", "Ice Cream", Category.P25, price, null)
            awaitSave()
            assertNotNull(vm.error.value)
            assertEquals(count, db.itemDao().count())
        }
    }

    @Test
    fun customPriceUpdatesNewBillsAndProfitWhileKeepingOldBills() = runBlocking {
        val item = original()
        val at = LocalDateTime.of(2026, 11, 13, 10, 0)
        val repo = BillRepository(db) { at }
        DayRepository(db) { at }.open(0, "Owner")
        db.stockDao().insert(StockMoveEntity(itemId = item.id, day = at.toLocalDate().toString(), qty = 3, type = MoveType.IN, createdAt = 0))
        val cost = costPaiseOf(item.category)
        val before = repo.save(listOf(CartLine(item.id, item.name, item.price, 1, cost)), Payment(PayMethod.CASH, item.price, 0), "Owner")

        vm.updateItem(item, Category.valueOf(item.category), 35, item.photo)
        awaitSave()
        val updated = requireNotNull(db.itemDao().get(item.id))
        val billing = BillingViewModel(db.itemDao(), repo, SavedStateHandle()) { "Owner" }
        try {
            billing.add(ItemWithStock(updated, 2))
            val cart = billing.cart.value.lines
            assertEquals(35L, cart.single().unitPrice)
            assertEquals(cost, cart.single().costPaise)
            val after = repo.save(cart, Payment(PayMethod.CASH, 35, 0), "Owner")

            assertEquals(item.price, db.billDao().lines(before.id).single().unitPrice)
            assertEquals(item.price, db.billDao().get(before.id)?.total)
            assertEquals(35L, db.billDao().get(after.id)?.total)
            assertEquals((item.price + 35) * 100 - 2 * cost, db.dayDao().salesOn(at.toLocalDate().toString())?.margin)
            assertEquals(1, db.stockDao().stockOf(item.id))
        } finally { billing.viewModelScope.cancel() }
    }
}
