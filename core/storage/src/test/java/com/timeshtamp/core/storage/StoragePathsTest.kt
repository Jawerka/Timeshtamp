package com.timeshtamp.core.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StoragePathsTest {
    @Test
    fun root_isUnderDcim() {
        assertTrue(StoragePaths.ROOT.startsWith("DCIM/"))
        assertEquals("DCIM/Timeshtamp", StoragePaths.ROOT)
    }

    @Test
    fun stamped_and_originals_underRoot() {
        assertTrue(StoragePaths.STAMPED.startsWith(StoragePaths.ROOT))
        assertTrue(StoragePaths.ORIGINALS.startsWith(StoragePaths.ROOT))
    }
}
