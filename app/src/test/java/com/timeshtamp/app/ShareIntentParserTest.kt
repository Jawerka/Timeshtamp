package com.timeshtamp.app

import android.content.Intent
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [30])
class ShareIntentParserTest {
    @Test
    fun extractImageUri_sendAction_returnsStream() {
        val uri = Uri.parse("content://media/photo")
        val intent = Intent(Intent.ACTION_SEND).apply {
            putExtra(Intent.EXTRA_STREAM, uri)
        }
        assertEquals(uri, ShareIntentParser.extractImageUri(intent))
    }

    @Test
    fun extractImageUri_wrongAction_returnsNull() {
        val intent = Intent(Intent.ACTION_VIEW)
        assertNull(ShareIntentParser.extractImageUri(intent))
    }

    @Test
    fun extractImageUri_missingStream_returnsNull() {
        val intent = Intent(Intent.ACTION_SEND)
        assertNull(ShareIntentParser.extractImageUri(intent))
    }
}
