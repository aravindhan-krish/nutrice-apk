package com.nutrice.pos.ui.billing

import com.nutrice.pos.domain.MenuSeed
import org.junit.Assert.assertEquals
import org.junit.Test

class FlavourImagesTest {

    @Test
    fun everySeedFlavourHasAPhoto() {
        assertEquals(emptyList<String>(), MenuSeed.items.map { it.name }.filter { flavourImage(it) == null })
    }
}
