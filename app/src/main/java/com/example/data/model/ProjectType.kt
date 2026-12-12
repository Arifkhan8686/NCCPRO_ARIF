package com.example.data.model

enum class ProjectType(
    val id: String,
    val displayName: String,
) {
    VIDEO("video", "Video"),
    PHOTO("photo", "Photo"),
    SLIDESHOW("slideshow", "Slideshow");

    companion object {
        fun fromId(id: String): ProjectType =
            entries.firstOrNull { it.id == id } ?: VIDEO
    }
}
