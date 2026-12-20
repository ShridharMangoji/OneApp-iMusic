package com.example.core.media

import com.example.domain.model.LyricLine

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

    fun parse(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val synced = mutableListOf<LyricLine>()
        val lines = raw.lines()
        for (line in lines) {
            val match = lineRegex.matchEntire(line.trim())
            if (match != null) {
                val min = match.groupValues[1].toLongOrNull() ?: 0L
                val sec = match.groupValues[2].toLongOrNull() ?: 0L
                val fracRaw = match.groupValues[3]
                val ms = when (fracRaw.length) {
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10
                    3 -> fracRaw.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    synced.add(LyricLine((min * 60 + sec) * 1000 + ms, text))
                }
            }
        }
        return if (synced.isNotEmpty()) {
            synced.sortedBy { it.timeMs }
        } else {
            lines.filter { it.isNotBlank() }.mapIndexed { index, text ->
                LyricLine(index * 4000L, text.trim())
            }
        }
    }

    fun looksLikeLrc(raw: String): Boolean = raw.lines().any { lineRegex.matches(it.trim()) }
}
