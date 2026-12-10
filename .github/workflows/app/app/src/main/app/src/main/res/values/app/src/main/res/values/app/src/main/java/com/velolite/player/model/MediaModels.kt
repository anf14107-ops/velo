package com.velolite.player.model

import android.net.Uri

data class VideoItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val folderName: String,
    val folderPath: String,
    val durationMs: Long,
    val sizeBytes: Long
)

data class VideoFolder(
    val name: String,
    val path: String,
    val videos: List<VideoItem>
)

enum class ZoomMode {
    FIT_TO_SCREEN,
    STRETCH,
    CROP,
    ZOOM_100,
    CUSTOM
}

data class CustomThemeItem(
    val id: String,
    val name: String,
    val mediaUriString: String,
    val isVideoTheme: Boolean = false,
    val themeBrightness: Float = 0.85f,
    val cardOpacity: Float = 0.25f
)

data class SubtitleStyle(
    val fontSizeSp: Float = 18f,
    val bottomOffsetDp: Float = 48f,
    val colorHex: Long = 0xFFFFFFFF
)
