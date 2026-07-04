package com.timeshtamp.feature.gallery

object GalleryLabels {
    fun photoCount(count: Int): String {
        val word = pluralPhoto(count)
        return "$count $word"
    }

    fun selectedCount(count: Int): String {
        val mod10 = count % 10
        val mod100 = count % 100
        val word = when {
            mod100 in 11..14 -> "выбрано"
            mod10 == 1 -> "выбрана"
            mod10 in 2..4 -> "выбраны"
            else -> "выбрано"
        }
        return "$count $word"
    }

    fun deleteConfirmWord(count: Int): String = pluralPhoto(count)

    fun deletedCount(count: Int): String {
        val mod10 = count % 10
        val mod100 = count % 100
        val word = when {
            mod100 in 11..14 -> "фото удалено"
            mod10 == 1 -> "фото удалено"
            mod10 in 2..4 -> "фото удалены"
            else -> "фото удалено"
        }
        return "$count $word"
    }

    private fun pluralPhoto(count: Int): String {
        val mod10 = count % 10
        val mod100 = count % 100
        return when {
            mod100 in 11..14 -> "фотографий"
            mod10 == 1 -> "фотография"
            mod10 in 2..4 -> "фотографии"
            else -> "фотографий"
        }
    }
}
