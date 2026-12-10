package com.velolite.player.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.velolite.player.model.CustomThemeItem
import com.velolite.player.theme.ThemeManager
import java.util.UUID

@Composable
fun ThemeCustomizerScreen(
    themeManager: ThemeManager,
    savedThemes: List<CustomThemeItem>,
    activeTheme: CustomThemeItem?,
    onApplyTheme: (CustomThemeItem) -> Unit,
    onUpdateThemes: (List<CustomThemeItem>) -> Unit
) {
    val context = LocalContext.current
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var isVideoTheme by remember { mutableStateOf(false) }
    var startDrag by remember { mutableStateOf(Offset(60f, 60f)) }
    var endDrag by remember { mutableStateOf(Offset(320f, 520f)) }

    var themeBrightness by remember(activeTheme) {
        mutableFloatStateOf(activeTheme?.themeBrightness ?: 0.85f)
    }
    var cardOpacity by remember(activeTheme) {
        mutableFloatStateOf(activeTheme?.cardOpacity ?: 0.25f)
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            isVideoTheme = false
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            pickedUri = uri
            isVideoTheme = true
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Theme & Crop Studio", color = Color.White, style = MaterialTheme.typography.titleLarge)

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { imagePicker.launch("image/*") }) {
                Text("Pick Photo/GIF")
            }
            Button(onClick = { videoPicker.launch("video/*") }) {
                Text("Pick Video Theme")
            }
        }

        if (!isVideoTheme && pickedUri != null) {
            Text("Drag to select custom crop area:", color = Color.White)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color.DarkGray)
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                startDrag = offset
                                endDrag = offset
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                endDrag = change.position
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val left = minOf(startDrag.x, endDrag.x)
                    val top = minOf(startDrag.y, endDrag.y)
                    val width = kotlin.math.abs(endDrag.x - startDrag.x).coerceAtLeast(40f)
                    val height = kotlin.math.abs(endDrag.y - startDrag.y).coerceAtLeast(40f)

                    drawRect(
                        color = Color.Yellow,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        style = Stroke(width = 3f)
                    )
                }
            }

            Button(
                onClick = {
                    val uri = pickedUri ?: return@Button
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream)
                        if (bmp != null) {
                            val cropRect = android.graphics.Rect(
                                (minOf(startDrag.x, endDrag.x) / 500f * bmp.width).toInt(),
                                (minOf(startDrag.y, endDrag.y) / 500f * bmp.height).toInt(),
                                (maxOf(startDrag.x, endDrag.x) / 500f * bmp.width).toInt(),
                                (maxOf(startDrag.y, endDrag.y) / 500f * bmp.height).toInt()
                            )
                            val savedFile = themeManager.saveCroppedBitmap(
                                bmp,
                                cropRect,
                                "theme_${UUID.randomUUID().toString().take(5)}"
                            )
                            val item = CustomThemeItem(
                                id = UUID.randomUUID().toString(),
                                name = "Saved Theme ${savedThemes.size + 1}",
                                mediaUriString = Uri.fromFile(savedFile).toString(),
                                isVideoTheme = false,
                                themeBrightness = themeBrightness,
                                cardOpacity = cardOpacity
                            )
                            val updated = listOf(item) + savedThemes
                            themeManager.saveThemes(updated)
                            onUpdateThemes(updated)
                            onApplyTheme(item)
                        }
                    }
                }
            ) {
                Text("Crop & Save Theme")
            }
        } else if (isVideoTheme && pickedUri != null) {
            Button(
                onClick = {
                    val item = CustomThemeItem(
                        id = UUID.randomUUID().toString(),
                        name = "Video Theme ${savedThemes.size + 1}",
                        mediaUriString = pickedUri.toString(),
                        isVideoTheme = true,
                        themeBrightness = themeBrightness,
                        cardOpacity = cardOpacity
                    )
                    val updated = listOf(item) + savedThemes
                    themeManager.saveThemes(updated)
                    onUpdateThemes(updated)
                    onApplyTheme(item)
                }
            ) {
                Text("Save Video Theme")
            }
        }

        Text("Theme Brightness: ${(themeBrightness * 100).toInt()}%", color = Color.White)
        Slider(
            value = themeBrightness,
            onValueChange = {
                themeBrightness = it
                activeTheme?.let { cur -> onApplyTheme(cur.copy(themeBrightness = it)) }
            },
            valueRange = 0.1f..1.2f
        )

        Text(
            "Folder/Card Shadow (0% = Transparent, 90% = Shadowy): ${(cardOpacity * 100).toInt()}%",
            color = Color.White
        )
        Slider(
            value = cardOpacity,
            onValueChange = {
                cardOpacity = it
                activeTheme?.let { cur -> onApplyTheme(cur.copy(cardOpacity = it)) }
            },
            valueRange = 0f..0.9f
        )

        Text("Saved Themes", color = Color.White, style = MaterialTheme.typography.titleMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(savedThemes) { theme ->
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    modifier = Modifier.clickable { onApplyTheme(theme) }
                ) {
                    Text(
                        text = theme.name,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}
