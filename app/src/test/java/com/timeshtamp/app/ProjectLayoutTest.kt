package com.timeshtamp.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Smoke checks for repository layout (runs on JVM without Android).
 */
class ProjectLayoutTest {
    @Test
    fun agentsDocExists() {
        val root = File(System.getProperty("user.dir"))
        val agents = sequenceOf(root, root.parentFile)
            .filterNotNull()
            .map { File(it, "AGENTS.md") }
            .firstOrNull { it.exists() }
        assertTrue("AGENTS.md should exist at repo root", agents != null)
    }

    @Test
    fun manifest_hasNoInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml")
        assertTrue(manifest.exists())
        val text = manifest.readText()
        assertFalse(text.contains("android.permission.INTERNET"))
    }
}
