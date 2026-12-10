package com.velolite.player.ui

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.velolite.player.model.SubtitleStyle
import com.velolite.player.model.VideoItem
import com.velolite.player.model.ZoomMode
import kotlinx.coroutines.delay

@Composable
fun PlayerScreen(
    video: VideoItem,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }

    val prefs = remember { context.getSharedPreferences("velolite_resume", Context.MODE_PRIVATE) }
    val savedResumeMs = remember(video.id) { prefs.getLong("pos_${video.id}", 0L) }

    var zoomMode by remember { mutableStateOf(ZoomMode.FIT_TO_SCREEN) }
    var customWidthScale by remember { mutableFloatStateOf(1f) }
    var customHeightScale by remember { mutableFloatStateOf(1f) }
    var linkWidthHeight by remember { mutableStateOf(true) }

    var playerBrightness by remember { mutableFloatStateOf(0.5f) }
    var showSubtitleControls by remember { mutableStateOf(false) }
    var subtitleStyle by remember { mutableStateOf(SubtitleStyle()) }
    var externalSubtitleUri by remember { mutableStateOf<Uri?>(null) }
    var embeddedTrackLabels by remember { mutableStateOf(listOf<String>()) }

    var currentPosition by remember { mutableLongStateOf(savedResumeMs) }
    var duration by remember { mutableLongStateOf(video.durationMs.coerceAtLeast(1L)) }
    var isPlaying by remember { mutableStateOf(true) }

    val exoPlayer = remember(video.uri, externalSubtitleUri) {
        ExoPlayer.Builder(context).build().apply {
            val builder = MediaItem.Builder().setUri(video.uri)
            externalSubtitleUri?.let { subUri ->
                val mime = if (subUri.toString().endsWith(".ass", true)) {
                    MimeTypes.TEXT_SSA
                } else {
                    MimeTypes.APPLICATION_SUBRIP
                }
                val subConfig = MediaItem.SubtitleConfiguration.Builder(subUri)
                    .setMimeType(mime)
                    .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                    .build()
                builder.setSubtitleConfigurations(listOf(subConfig))
            }
            setMediaItem(builder.build())
            playWhenReady = true
            prepare()
            if (savedResumeMs > 0L) {
                seekTo(savedResumeMs)
            }
            addListener(object : Player.Listener {
                override fun onTracksChanged(tracks: Tracks) {
                    val labels = mutableListOf<String>()
                    tracks.groups.forEachIndexed { groupIdx, group ->
                        if (group.type == C.TRACK_TYPE_TEXT) {
                            for (trackIdx in 0 until group.length) {
                                val format = group.getTrackFormat(trackIdx)
                                labels.add(format.language ?: "Embedded Sub ${groupIdx + 1}-${trackIdx + 1}")
                            }
                        }
                    }
                    embeddedTrackLabels = labels
                }

                override fun onIsPlayingChanged(playing: Boolean) {
                    isPlaying = playing
                }
            })
        }
    }

    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            externalSubtitleUri = uri
        }
    }

    LaunchedEffect(exoPlayer) {
        while (true) {
            currentPosition = exoPlayer.currentPosition.coerceAtLeast(0L)
            duration = exoPlayer.duration.takeIf { it > 0 } ?: video.durationMs.coerceAtLeast(1L)
            prefs.edit().putLong("pos_${video.id}", currentPosition).apply()
            delay(500L)
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            prefs.edit().putLong("pos_${video.id}", exoPlayer.currentPosition.coerceAtLeast(0L)).apply()
            exoPlayer.release()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    player = exoPlayer
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                }
            },
            update = { view ->
                view.player = exoPlayer
                when (zoomMode) {
                    ZoomMode.FIT_TO_SCREEN -> {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        view.scaleX = 1f
                        view.scaleY = 1f
                    }
                    ZoomMode.STRETCH -> {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FILL
                        view.scaleX = 1f
                        view.scaleY = 1f
                    }
                    ZoomMode.CROP -> {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                        view.scaleX = 1f
                        view.scaleY = 1f
                    }
                    ZoomMode.ZOOM_100 -> {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIXED_WIDTH
                        view.scaleX = 1f
                        view.scaleY = 1f
                    }
                    ZoomMode.CUSTOM -> {
                        view.resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        view.scaleX = customWidthScale
                        view.scaleY = customHeightScale
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        val dimAlpha = (1f - playerBrightness).coerceIn(0f, 0.92f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha))
        )

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.5f)
                .align(Alignment.CenterStart)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        playerBrightness = (playerBrightness - dragAmount / 600f).coerceIn(0f, 1f)
                        activity?.window?.attributes = activity.window.attributes.apply {
                            screenBrightness = playerBrightness.coerceAtLeast(0.01f)
                        }
                    }
                }
        )

        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.5f)
                .align(Alignment.CenterEnd)
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                        val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                        val delta = (-dragAmount / 80f).toInt()
                        if (delta != 0) {
                            audioManager.setStreamVolume(
                                AudioManager.STREAM_MUSIC,
                                (curVol + delta).coerceIn(0, maxVol),
                                0
                            )
                        }
                    }
                }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = subtitleStyle.bottomOffsetDp.dp, start = 24.dp, end = 24.dp)
        ) {
            if (externalSubtitleUri != null || embeddedTrackLabels.isNotEmpty()) {
                Text(
                    text = if (externalSubtitleUri != null) "External Subtitle Active"
                    else "Embedded Track: ${embeddedTrackLabels.first()}",
                    color = Color(subtitleStyle.colorHex),
                    fontSize = subtitleStyle.fontSizeSp.sp,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(Color.Black.copy(alpha = 0.45f))
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text(
                text = video.title,
                color = Color.White,
                maxLines = 1,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = {
                activity?.let { act ->
                    act.requestedOrientation =
                        if (act.requestedOrientation == ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE) {
                            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                        }
                }
            }) {
                Icon(Icons.Default.ScreenRotation, contentDescription = "Rotate", tint = Color.White)
            }
            IconButton(onClick = { showSubtitleControls = !showSubtitleControls }) {
                Icon(Icons.Default.Subtitles, contentDescription = "Subtitles", tint = Color.White)
            }
            IconButton(onClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && activity != null) {
                    val params = PictureInPictureParams.Builder()
                        .setAspectRatio(Rational(16, 9))
                        .build()
                    activity.enterPictureInPictureMode(params)
                }
            }) {
                Icon(Icons.Default.PictureInPictureAlt, contentDescription = "PiP", tint = Color.White)
            }
        }

        if (zoomMode == ZoomMode.CUSTOM) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .background(Color.Black.copy(alpha = 0.7f))
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(onClick = { customHeightScale = (customHeightScale + 0.08f).coerceAtMost(2.5f) }) {
                    Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Height +", tint = Color.White)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { customWidthScale = (customWidthScale - 0.08f).coerceAtLeast(0.4f) }) {
                        Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Width -", tint = Color.White)
                    }
                    IconButton(onClick = { linkWidthHeight = !linkWidthHeight }) {
                        Icon(
                            imageVector = if (linkWidthHeight) Icons.Default.Link else Icons.Default.LinkOff,
                            contentDescription = "Link W/H",
                            tint = Color.Yellow
                        )
                    }
                    IconButton(onClick = { customWidthScale = (customWidthScale + 0.08f).coerceAtMost(2.5f) }) {
                        Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Width +", tint = Color.White)
                    }
                }
                IconButton(onClick = { customHeightScale = (customHeightScale - 0.08f).coerceAtLeast(0.4f) }) {
                    Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Height -", tint = Color.White)
                }
            }
        }

        if (showSubtitleControls) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(16.dp)
                    .width(260.dp)
                    .background(Color.Black.copy(alpha = 0.85f))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Subtitles", color = Color.White)
                Button(onClick = { subtitlePicker.launch("*/*") }) {
                    Text("Load .SRT / .ASS")
                }
                Text("Embedded: ${embeddedTrackLabels.size} track(s)", color = Color.LightGray)
                Text("Size: ${subtitleStyle.fontSizeSp.toInt()}sp", color = Color.White)
                Slider(
                    value = subtitleStyle.fontSizeSp,
                    onValueChange = { subtitleStyle = subtitleStyle.copy(fontSizeSp = it) },
                    valueRange = 12f..36f
                )
                Text("Position: ${subtitleStyle.bottomOffsetDp.toInt()}dp", color = Color.White)
                Slider(
                    value = subtitleStyle.bottomOffsetDp,
                    onValueChange = { subtitleStyle = subtitleStyle.copy(bottomOffsetDp = it) },
                    valueRange = 16f..180f
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0xFFFFFFFF, 0xFFFFEB3B, 0xFF00E5FF).forEach { hex ->
                        Button(onClick = { subtitleStyle = subtitleStyle.copy(colorHex = hex) }) {
                            Text(if (hex == 0xFFFFFFFF) "White" else if (hex == 0xFFFFEB3B) "Yellow" else "Cyan")
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Slider(
                value = (currentPosition.toFloat() / duration.toFloat()).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val target = (frac * duration).toLong()
                    exoPlayer.seekTo(target)
                    currentPosition = target
                },
                modifier = Modifier.height(18.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                }) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = "Play/Pause",
                        tint = Color.White
                    )
                }

                TextButton(onClick = {
                    val modes = ZoomMode.entries
                    zoomMode = modes[(modes.indexOf(zoomMode) + 1) % modes.size]
                }) {
                    Text(zoomMode.name, color = Color.White)
                }

                Text(
                    text = "B:${(playerBrightness * 100).toInt()}%",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
