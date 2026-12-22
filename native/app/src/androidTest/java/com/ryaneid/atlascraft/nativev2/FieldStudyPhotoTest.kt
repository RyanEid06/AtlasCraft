package com.ryaneid.atlascraft.nativev2

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ryaneid.atlascraft.nativev2.ui.countryLandmarkShowcase
import com.ryaneid.atlascraft.nativev2.ui.curatedLandmarkById
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FieldStudyPhotoTest {
    @Test
    fun amphitheatrePhotoIsLocalAttributedAndDoesNotReplaceCountryShowcase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val id = "mountain-ranges-1159103881"
        val photo = requireNotNull(context.curatedLandmarkById(id)?.photo)
        assertEquals("landmark-photos/drakensberg-amphitheatre.webp", photo.asset)
        assertEquals("Bothar", photo.author)
        assertEquals("Public domain", photo.license)
        assertTrue(context.countryLandmarkShowcase("ZA").none { it.id == id })
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.assets.open(photo.asset).use { BitmapFactory.decodeStream(it, null, bounds) }
        assertEquals(1600, bounds.outWidth)
        assertEquals(1067, bounds.outHeight)
    }
}
