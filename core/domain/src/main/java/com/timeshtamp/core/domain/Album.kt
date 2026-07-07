package com.timeshtamp.core.domain

data class Album(
    val id: String,
    val name: String,
    val slug: String,
    val createdAtMs: Long,
)

object AlbumDefaults {
    const val ID = "default"
    const val NAME = "Общее"
    const val SLUG = ""
}
