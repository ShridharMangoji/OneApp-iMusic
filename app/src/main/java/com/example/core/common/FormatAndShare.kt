package com.example.core.common

import android.content.Context
import android.content.Intent
import com.example.R
import com.example.domain.model.Playlist
import com.example.domain.model.Song

object FormatUtils {
    fun formatDuration(ms: Long): String {
        val totalSec = (ms / 1000L).coerceAtLeast(0L)
        val hours = totalSec / 3600L
        val minutes = (totalSec % 3600L) / 60L
        val seconds = totalSec % 60L
        return if (hours > 0) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }

    fun formatDurationHuman(ms: Long): String {
        val totalMin = (ms / 60_000L).coerceAtLeast(0L)
        val hours = totalMin / 60L
        val mins = totalMin % 60L
        return when {
            hours > 0 -> "${hours}h ${mins}m"
            mins > 0 -> "${mins}m"
            else -> "<1m"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Unknown"
        val mb = bytes / (1024.0 * 1024.0)
        return if (mb >= 1.0) "%.2f MB".format(mb) else "${bytes / 1024L} KB"
    }

    fun formatTimer(totalSec: Int): String {
        val m = totalSec / 60
        val s = totalSec % 60
        return "%02d:%02d".format(m, s)
    }
}

object ShareHelper {
    fun shareSong(context: Context, song: Song, activeMode: String) {
        val text = buildString {
            append("Listening to \"${song.title}\" by ${song.artist} ")
            append("in $activeMode on OneApp: iMusic! ")
            append("\nAlbum: ${song.album}")
        }
        launchShareIntent(context, text, "Share Song")
    }

    fun sharePlaylist(context: Context, playlist: Playlist) {
        val text = "Check out my playlist \"${playlist.name}\" (${playlist.songCount} songs, " +
            "${FormatUtils.formatDurationHuman(playlist.totalDurationMs)}) on OneApp: iMusic!"
        launchShareIntent(context, text, "Share Playlist")
    }

    fun shareApp(context: Context) {
        val text = context.getString(R.string.share_app_text) +
            "\nPackage: com.minutetoplay.allInOneApp"
        launchShareIntent(context, text, "Share OneApp: iMusic")
    }

    private fun launchShareIntent(context: Context, message: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "OneApp: iMusic")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
