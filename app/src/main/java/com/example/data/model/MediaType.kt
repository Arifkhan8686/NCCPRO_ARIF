package com.example.data.model

enum class MediaType(val id: String, val label: String) {
    VIDEO("video", "Video"),
    PHOTO("photo", "Photo");

    companion object {
        fun fromId(id: String): MediaType =
            entries.firstOrNull { it.id == id } ?: VIDEO
    }
}
