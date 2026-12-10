package com.velolite.player.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import com.velolite.player.model.VideoFolder
import com.velolite.player.model.VideoItem
import java.io.File

object MediaScanner {
    fun scanVideos(context: Context): Pair<List<VideoFolder>, List<VideoItem>> {
        val allVideos = mutableListOf<VideoItem>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATA
        )

        context.contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val name = cursor.getString(nameCol) ?: "Unknown"
                val dur = cursor.getLong(durCol)
                val size = cursor.getLong(sizeCol)
                val path = cursor.getString(dataCol) ?: ""
                val parentFile = File(path).parentFile
                val folderName = parentFile?.name ?: "Videos"
                val folderPath = parentFile?.absolutePath ?: ""
                val uri = ContentUris.withAppendedId(
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                allVideos.add(
                    VideoItem(
                        id = id,
                        title = name,
                        uri = uri,
                        folderName = folderName,
                        folderPath = folderPath,
                        durationMs = dur,
                        sizeBytes = size
                    )
                )
            }
        }

        val folders = allVideos
            .groupBy { it.folderPath }
            .map { (path, list) ->
                VideoFolder(
                    name = list.firstOrNull()?.folderName ?: "Folder",
                    path = path,
                    videos = list
                )
            }
            .sortedBy { it.name.lowercase() }

        return folders to allVideos
    }
}
