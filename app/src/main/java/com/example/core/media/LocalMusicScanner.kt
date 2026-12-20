package com.example.core.media

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.core.database.SongEntity
import java.io.File

/**
 * Scans device-local audio files via Android MediaStore and supports single-file
 * Storage Access Framework imports (MP3, M4A, AAC, FLAC, WAV, OGG, Opus).
 */
class LocalMusicScanner(private val context: Context) {

    fun scanDeviceAudio(excludedFolders: Set<String> = emptySet()): List<SongEntity> {
        val songs = mutableListOf<SongEntity>()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = mutableListOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.DATA
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            projection.add(MediaStore.Audio.Media.ALBUM_ARTIST)
            projection.add(MediaStore.Audio.Media.GENRE)
        }

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 2000"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        try {
            context.contentResolver.query(
                collection,
                projection.toTypedArray(),
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val trackCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumArtistCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ARTIST)
                } else -1
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1

                val seenKeys = HashSet<String>()
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val path = cursor.getString(dataCol) ?: ""
                    val folderFile = if (path.isNotBlank()) File(path).parentFile else null
                    val folderPath = folderFile?.absolutePath ?: "Music"
                    val folderName = folderFile?.name?.takeIf { it.isNotBlank() } ?: "Music"

                    if (excludedFolders.any { folderPath.equals(it, ignoreCase = true) || folderName.equals(it, ignoreCase = true) }) {
                        continue
                    }

                    val title = cursor.getString(titleCol)?.takeIf { it.isNotBlank() } ?: "Untitled Track"
                    val artist = cursor.getString(artistCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Artist"
                    val album = cursor.getString(albumCol)?.takeIf { it.isNotBlank() && it != "<unknown>" } ?: "Unknown Album"
                    val duration = cursor.getLong(durCol)

                    // Deduplicate identical title+artist+duration entries
                    val dedupKey = "${title.lowercase()}|${artist.lowercase()}|${duration / 1000}"
                    if (!seenKeys.add(dedupKey)) continue

                    val contentUri = ContentUris.withAppendedId(collection, id).toString()
                    val albumId = cursor.getLong(albumIdCol)
                    val artworkUri = if (albumId > 0) {
                        ContentUris.withAppendedId(Uri.parse("content://media/external/audio/albumart"), albumId).toString()
                    } else null

                    val albumArtist = if (albumArtistCol >= 0) cursor.getString(albumArtistCol) ?: artist else artist
                    val genre = if (genreCol >= 0) cursor.getString(genreCol)?.takeIf { it.isNotBlank() } ?: "Music" else "Music"
                    val mime = cursor.getString(mimeCol) ?: "audio/mpeg"

                    songs.add(
                        SongEntity(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumArtist = albumArtist,
                            genre = genre,
                            durationMs = duration,
                            uri = contentUri,
                            artworkUri = artworkUri,
                            folderPath = folderPath,
                            folderName = folderName,
                            trackNumber = cursor.getInt(trackCol) % 1000,
                            mimeType = mime,
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedSec = cursor.getLong(dateCol),
                            isDemoSample = false
                        )
                    )
                }
            }
        } catch (_: Exception) {
            // Permission denied or unavailable volume
        }

        return songs
    }

    fun importFromSafUri(uri: Uri): SongEntity? {
        return try {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                ?: uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.')
                ?: "Imported Audio"
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                ?: "Local File"
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                ?: "Imported"
            val genre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                ?: "Music"
            val duration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                ?: 180_000L
            val mime = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
                ?: "audio/*"
            retriever.release()

            SongEntity(
                id = -(uri.toString().hashCode().toLong().let { if (it == 0L) 1L else kotlin.math.abs(it) } + 10_000L),
                title = title,
                artist = artist,
                album = album,
                albumArtist = artist,
                genre = genre,
                durationMs = duration,
                uri = uri.toString(),
                artworkUri = null,
                folderPath = "Imported",
                folderName = "Imported",
                trackNumber = 0,
                mimeType = mime,
                sizeBytes = 0L,
                dateAddedSec = System.currentTimeMillis() / 1000L,
                isDemoSample = false
            )
        } catch (_: Exception) {
            null
        }
    }
}
