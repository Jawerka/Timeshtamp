package com.timeshtamp.feature.gallery

import android.Manifest
import android.os.Build
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
class MediaReadPermissionsTest {

    @Test
    fun mediaReadPermissions_api33_usesReadMediaImages() {
        assertArrayEquals(
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES),
            mediaReadPermissions(),
        )
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.R])
    fun mediaReadPermissions_api30_usesLegacyStorage() {
        assertEquals(
            Manifest.permission.READ_EXTERNAL_STORAGE,
            mediaReadPermissions().single(),
        )
    }
}
