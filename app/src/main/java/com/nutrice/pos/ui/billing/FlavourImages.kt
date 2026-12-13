package com.nutrice.pos.ui.billing

import android.content.Context
import android.content.res.Resources
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.imageResource
import com.nutrice.pos.R
import com.nutrice.pos.backup.photosDir
import com.nutrice.pos.data.ItemEntity
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/** Photo for the billing tile, keyed by name so items stored in Room find theirs; null for items added later. Credits: IMAGE_CREDITS.md. */
internal fun flavourImage(name: String): Int? = FLAVOUR_IMAGES[name]

// painterResource decodes a photo again every time a screen opens; decoded once here, screens switch without a main-thread stall
private val bitmaps = ConcurrentHashMap<Int, ImageBitmap>()

private fun bitmap(res: Resources, @DrawableRes id: Int) = bitmaps.getOrPut(id) { ImageBitmap.imageResource(res, id) }

@Composable
fun cachedImage(@DrawableRes id: Int): ImageBitmap {
    val res = LocalResources.current
    return remember(id) { bitmap(res, id) }
}

private val uploads = ConcurrentHashMap<String, ImageBitmap>()

/** An owner-uploaded photo by file name, decoded once; null if the file is missing. */
internal fun uploadedPhoto(context: Context, name: String): ImageBitmap? =
    uploads[name] ?: BitmapFactory.decodeFile(File(photosDir(context), name).path)?.asImageBitmap()?.also { uploads[name] = it }

/** The owner's uploaded photo, else the bundled one; null when the item has neither and its colour stands in. */
@Composable
fun itemPhoto(item: ItemEntity): ImageBitmap? {
    val context = LocalContext.current
    item.photo?.let { name -> remember(name) { uploadedPhoto(context, name) }?.let { return it } }
    return flavourImage(item.name)?.let { cachedImage(it) }
}

/** Decodes every photo, bundled and [uploaded], off the main thread at launch, so the first Home grid already has them. */
fun prewarmImages(context: Context, uploaded: List<String>) {
    (listOf(R.drawable.nutrice_logo_wide, R.drawable.nutrice_logo) + FLAVOUR_IMAGES.values).forEach { bitmap(context.resources, it) }
    uploaded.forEach { uploadedPhoto(context, it) }
}

private val FLAVOUR_IMAGES = mapOf(
    "Grape" to R.drawable.flavour_grape, "Pineapple" to R.drawable.flavour_pineapple,
    "Passion Fruit" to R.drawable.flavour_passion_fruit, "Litchi" to R.drawable.flavour_litchi,
    "Salt" to R.drawable.flavour_salt, "Guava" to R.drawable.flavour_guava, "Green Apple" to R.drawable.flavour_green_apple,
    "Black Currant" to R.drawable.flavour_black_currant, "Black Forest" to R.drawable.flavour_black_forest,
    "Red Velvet" to R.drawable.flavour_red_velvet, "Cotton Candy" to R.drawable.flavour_cotton_candy,
    "Boost" to R.drawable.flavour_boost, "Chikku" to R.drawable.flavour_chikku,
    "Tender Coconut" to R.drawable.flavour_tender_coconut, "Butterscotch" to R.drawable.flavour_butterscotch,
    "Milky" to R.drawable.flavour_milky, "Spanish Delight" to R.drawable.flavour_spanish_delight,
    "Chocolate" to R.drawable.flavour_chocolate, "Mango" to R.drawable.flavour_mango,
    "Strawberry" to R.drawable.flavour_strawberry, "Jack Fruit" to R.drawable.flavour_jack_fruit,
    "Blueberry" to R.drawable.flavour_blueberry, "Pista" to R.drawable.flavour_pista,
    "Dark Fantasy" to R.drawable.flavour_dark_fantasy, "Oreo" to R.drawable.flavour_oreo,
    "Snickers" to R.drawable.flavour_snickers, "Dairy Milk" to R.drawable.flavour_dairy_milk,
    "Kitkat" to R.drawable.flavour_kitkat, "Avocado" to R.drawable.flavour_avocado,
    "Avil Milk" to R.drawable.flavour_avil_milk, "Semiya" to R.drawable.flavour_semiya, "Sitafal" to R.drawable.flavour_sitafal,
    "Kunafa Pistachio" to R.drawable.flavour_kunafa_pistachio, "Lotus Biscoff" to R.drawable.flavour_lotus_biscoff,
    "Ferrero Rocher" to R.drawable.flavour_ferrero_rocher, "Dry Fruit" to R.drawable.flavour_dry_fruit,
    "Badam Kulfi" to R.drawable.flavour_badam_kulfi, "Mava Kulfi" to R.drawable.flavour_mava_kulfi,
    "Nutrice Kulfi" to R.drawable.flavour_nutrice_kulfi, "Pista Kulfi" to R.drawable.flavour_pista_kulfi,
    "Snow Dragon" to R.drawable.flavour_snow_dragon, "Chocolate Pop" to R.drawable.flavour_chocolate_pop,
    "Bounty" to R.drawable.flavour_bounty, "Ki Berry" to R.drawable.flavour_ki_berry,
)
