package com.example.data.model

enum class TrackType(
    val id: String,
    val label: String,
    val shortLabel: String,
) {
    OVERLAY("overlay", "Overlay", "OVL"),
    TEXT("text", "Text", "TXT"),
    STICKER("sticker", "Sticker", "STK"),
    AUDIO("audio", "Audio", "AUD");

    companion object {
        fun fromId(id: String): TrackType =
            entries.firstOrNull { it.id == id } ?: TEXT
    }
}

enum class TransitionType(
    val id: String,
    val label: String,
    val shortCode: String,
) {
    NONE("none", "Cut (None)", "CUT"),
    DISSOLVE("dissolve", "Cross Dissolve", "MIX"),
    FADE_BLACK("fade_black", "Fade Black", "BLK"),
    FLASH_WHITE("flash_white", "Flash White", "FLS"),
    SLIDE_LEFT("slide_left", "Slide Left", "S-L"),
    SLIDE_RIGHT("slide_right", "Slide Right", "S-R"),
    SLIDE_UP("slide_up", "Slide Up", "S-U"),
    ZOOM_IN("zoom_in", "Zoom In", "ZIN"),
    ZOOM_OUT("zoom_out", "Zoom Out", "ZOT"),
    SPIN_BLUR("spin_blur", "Whip Spin", "SPN"),
    GLITCH_CUT("glitch_cut", "Glitch Cut", "GLC"),
    FLIP_3D("flip_3d", "3D Flip", "3DF");

    companion object {
        fun fromId(id: String): TransitionType =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}
