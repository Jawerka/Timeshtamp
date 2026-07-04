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
    fun readmeExists() {
        val readme = findRepoFile("README.md")
        assertTrue("README.md should exist at repo root", readme != null)
    }

    @Test
    fun architectureDocExists() {
        val doc = findRepoFile("docs/ARCHITECTURE.md")
        assertTrue("docs/ARCHITECTURE.md should exist", doc != null)
    }

    @Test
    fun manifest_hasNoInternetPermission() {
        val manifest = File("src/main/AndroidManifest.xml")
        assertTrue(manifest.exists())
        val text = manifest.readText()
        assertFalse(text.contains("android.permission.INTERNET"))
    }

    private fun findRepoFile(relativePath: String): File? {
        val start = File(requireNotNull(System.getProperty("user.dir")))
        return generateSequence(start) { it.parentFile }
            .take(6)
            .map { File(it, relativePath) }
            .firstOrNull { it.exists() }
    }
}
