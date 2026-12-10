package com.velolite.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.velolite.player.model.CustomThemeItem
import com.velolite.player.model.VideoFolder
import com.velolite.player.model.VideoItem

@Composable
fun LibraryScreen(
    folders: List<VideoFolder>,
    allVideos: List<VideoItem>,
    activeTheme: CustomThemeItem?,
    onPlayVideo: (VideoItem) -> Unit,
    onOpenThemes: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf<VideoFolder?>(null) }
    var selectedVideoIds by remember { mutableStateOf(setOf<Long>()) }

    val cardBgColor = Color.Black.copy(alpha = activeTheme?.cardOpacity ?: 0.25f)

    val matchingFolders = remember(searchQuery, folders) {
        if (searchQuery.isBlank()) folders
        else folders.filter { it.name.contains(searchQuery, ignoreCase = true) }
    }

    val matchingVideos = remember(searchQuery, allVideos, selectedFolder) {
        val base = selectedFolder?.videos ?: allVideos
        if (searchQuery.isBlank()) base
        else base.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("VeloLite Player", color = Color.White, style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = onOpenThemes) {
                Icon(Icons.Default.Palette, contentDescription = "Themes", tint = Color.White)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search folders or videos...", color = Color.White.copy(alpha = 0.7f)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (selectedVideoIds.isNotEmpty()) {
            Text(
                text = "${selectedVideoIds.size} selected",
                color = Color.Yellow,
                modifier = Modifier.clickable { selectedVideoIds = emptySet() }
            )
        }

        if (selectedFolder != null) {
            Button(onClick = { selectedFolder = null }) {
                Text("← All Folders (${selectedFolder!!.name})")
            }
        } else if (searchQuery.isBlank()) {
            Text("Folders", color = Color.White, style = MaterialTheme.typography.titleMedium)
            LazyColumn(
                modifier = Modifier.weight(0.45f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(matchingFolders) { folder ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBgColor)
                            .clickable { selectedFolder = folder }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = Color.White)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${folder.name} (${folder.videos.size})",
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        Text(
            text = if (searchQuery.isNotBlank()) "Matching Videos" else "Videos",
            color = Color.White,
            style = MaterialTheme.typography.titleMedium
        )

        LazyColumn(
            modifier = Modifier.weight(0.55f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(matchingVideos) { video ->
                val isChecked = selectedVideoIds.contains(video.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(cardBgColor)
                        .clickable { onPlayVideo(video) }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isChecked,
                        onCheckedChange = { checked ->
                            selectedVideoIds = if (checked) selectedVideoIds + video.id
                            else selectedVideoIds - video.id
                        }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(video.title, color = Color.White, maxLines = 1)
                        Text(
                            text = video.folderName,
                            color = Color.White.copy(alpha = 0.7f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play", tint = Color.White)
                }
            }
        }
    }
}
