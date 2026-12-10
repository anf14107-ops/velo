package com.velolite.player

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.velolite.player.data.MediaScanner
import com.velolite.player.model.VideoFolder
import com.velolite.player.model.VideoItem
import com.velolite.player.theme.ThemeManager
import com.velolite.player.ui.LibraryScreen
import com.velolite.player.ui.PlayerScreen
import com.velolite.player.ui.ThemeCustomizerScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val themeManager = remember { ThemeManager(context) }

            var savedThemes by remember { mutableStateOf(themeManager.getSavedThemes()) }
            var activeTheme by remember { mutableStateOf(savedThemes.firstOrNull()) }
            var showThemeScreen by remember { mutableStateOf(false) }
            var currentVideo by remember { mutableStateOf<VideoItem?>(null) }

            var folders by remember { mutableStateOf(emptyList<VideoFolder>()) }
            var allVideos by remember { mutableStateOf(emptyList<VideoItem>()) }

            val permissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions()
            ) {
                val (f, v) = MediaScanner.scanVideos(context)
                folders = f
                allVideos = v
            }

            LaunchedEffect(Unit) {
                val needed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
                } else {
                    arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                }
                val granted = needed.all {
                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                }
                if (granted) {
                    val (f, v) = MediaScanner.scanVideos(context)
                    folders = f
                    allVideos = v
                } else {
                    permissionLauncher.launch(needed)
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                activeTheme?.let { theme ->
                    if (!theme.isVideoTheme) {
                        Image(
                            painter = rememberAsyncImagePainter(theme.mediaUriString),
                            contentDescription = "Theme Background",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    alpha = theme.themeBrightness.coerceIn(0.1f, 1f)
                                }
                        )
                    }
                }

                when {
                    currentVideo != null -> {
                        PlayerScreen(
                            video = currentVideo!!,
                            onBack = { currentVideo = null }
                        )
                    }
                    showThemeScreen -> {
                        ThemeCustomizerScreen(
                            themeManager = themeManager,
                            savedThemes = savedThemes,
                            activeTheme = activeTheme,
                            onApplyTheme = { applied ->
                                activeTheme = applied
                                showThemeScreen = false
                            },
                            onUpdateThemes = { updated -> savedThemes = updated }
                        )
                    }
                    else -> {
                        LibraryScreen(
                            folders = folders,
                            allVideos = allVideos,
                            activeTheme = activeTheme,
                            onPlayVideo = { vid -> currentVideo = vid },
                            onOpenThemes = { showThemeScreen = true }
                        )
                    }
                }
            }
        }
    }
}
