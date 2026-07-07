package com.timeshtamp.core.domain

object SequenceFileName {
    fun formatIndex(index: Int): String {
        require(index >= 1) { "Index must be >= 1" }
        return if (index < 100) "%02d".format(index) else index.toString()
    }

    fun stampedName(index: Int, extension: String): String {
        val ext = extension.removePrefix(".")
        return "${formatIndex(index)}.$ext"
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
