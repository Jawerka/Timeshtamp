package com.timeshtamp.core.domain

object SequenceFileName {
    private val invalidFileNameChars = Regex("""[\\/:*?"<>|]""")

    fun formatIndex(index: Int): String {
        require(index >= 1) { "Index must be >= 1" }
        return if (index < 100) "%02d".format(index) else index.toString()
    }

    fun sanitizeAlbumPrefix(name: String): String {
        val sanitized = name.trim().replace(invalidFileNameChars, "").trim()
        require(sanitized.isNotEmpty()) { "Album name is empty after sanitization" }
        return sanitized
    }

    fun stampedName(index: Int, extension: String, albumPrefix: String? = null): String {
        val ext = extension.removePrefix(".")
        val base = formatIndex(index)
        val fileName = if (albumPrefix.isNullOrBlank()) {
            "$base.$ext"
        } else {
            "$albumPrefix-$base.$ext"
        }
        return fileName
    }

    fun extensionFromFileName(fileName: String): String {
        val dot = fileName.lastIndexOf('.')
        return if (dot >= 0 && dot < fileName.lastIndex) {
            fileName.substring(dot + 1)
        } else {
            "jpg"
        }
    }
}
