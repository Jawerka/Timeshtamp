package com.timeshtamp.app

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ManifestInstrumentedTest {
    @Test
    fun packageName_matches() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.timeshtamp.app", context.packageName)
    }
}
