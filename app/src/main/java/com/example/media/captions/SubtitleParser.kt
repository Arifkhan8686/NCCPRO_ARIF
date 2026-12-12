package com.example.media.captions

import android.content.Context
import android.net.Uri
import com.example.data.local.TimelineTrackItemEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

data class TimedCaptionCue(
    val text: String,
    val startMs: Long,
    val durationMs: Long,
) {
    val endMs: Long get() = startMs + durationMs.coerceAtLeast(300L)
}

/**
 * Subtitle cue engine for parsing SRT/VTT files, exporting SRT tracks,
 * splitting transcripts into timed cues, and locating vocal energy intervals from waveforms.
 */
object SubtitleParser {

    private val cueTimePattern = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[.,](\d{3})"""
    )

    suspend fun parseFromUri(context: Context, uri: Uri): List<TimedCaptionCue> =
        withContext(Dispatchers.IO) {
            val content = runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull() ?: return@withContext emptyList()
            parseSubtitleText(content)
        }

    fun parseSubtitleText(input: String): List<TimedCaptionCue> {
        val cleaned = input.replace("\r\n", "\n").replace("\r", "\n").trim()
        if (cleaned.isEmpty()) return emptyList()

        val sections = cleaned.split(Regex("\n\\s*\n"))
        val parsed = mutableListOf<TimedCaptionCue>()

        for (section in sections) {
            val rows = section.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (rows.isEmpty() || rows.first().startsWith("WEBVTT", ignoreCase = true)) continue

            val timingRowIdx = rows.indexOfFirst { cueTimePattern.containsMatchIn(it) }
            if (timingRowIdx < 0) continue

            val m = cueTimePattern.find(rows[timingRowIdx]) ?: continue
            val start = toMillis(
                m.groupValues[1].trimEnd(':'),
                m.groupValues[2],
                m.groupValues[3],
                m.groupValues[4],
            )
            val end = toMillis(
                m.groupValues[5].trimEnd(':'),
                m.groupValues[6],
                m.groupValues[7],
                m.groupValues[8],
            )

            val captionBody = rows.drop(timingRowIdx + 1)
                .map { it.replace(Regex("<[^>]+>"), "").trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")

            if (captionBody.isNotEmpty()) {
                parsed.add(
                    TimedCaptionCue(
                        text = captionBody,
                        startMs = start.coerceAtLeast(0L),
                        durationMs = (end - start).coerceAtLeast(400L),
                    )
                )
            }
        }
        return parsed.sortedBy { it.startMs }
    }

    fun buildSrtDocument(cues: List<TimedCaptionCue>): String {
        val ordered = cues.sortedBy { it.startMs }
        return buildString {
            ordered.forEachIndexed { idx, cue ->
                append(idx + 1).append('\n')
                append(formatSrtTime(cue.startMs))
                append(" --> ")
                append(formatSrtTime(cue.endMs))
                append('\n')
                append(cue.text.trim())
                append("\n\n")
            }
        }
    }

    suspend fun writeSrtFile(
        context: Context,
        projectId: Long,
        projectTitle: String,
        cues: List<TimedCaptionCue>,
    ): File? = withContext(Dispatchers.IO) {
        if (cues.isEmpty()) return@withContext null
        runCatching {
            val folder = File(context.filesDir, "projects/project_$projectId/subtitles").apply {
                if (!exists()) mkdirs()
            }
            val prefix = projectTitle.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(24).ifBlank { "subtitles" }
            val outFile = File(folder, "${prefix}_${System.currentTimeMillis()}.srt")
            outFile.writeText(buildSrtDocument(cues), Charsets.UTF_8)
            outFile
        }.getOrNull()
    }

    fun segmentTranscriptToCues(
        transcript: String,
        anchorStartMs: Long,
        wordsPerBlock: Int = 4,
        msPerWord: Long = 370L,
    ): List<TimedCaptionCue> {
        val tokens = transcript.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()
        val groupLen = wordsPerBlock.coerceIn(2, 8)
        val cues = mutableListOf<TimedCaptionCue>()
        var cursor = anchorStartMs.coerceAtLeast(0L)
        var offset = 0
        while (offset < tokens.size) {
            val slice = tokens.subList(offset, minOf(tokens.size, offset + groupLen))
            val dur = (slice.size * msPerWord).coerceIn(900L, 4_200L)
            cues.add(TimedCaptionCue(text = slice.joinToString(" "), startMs = cursor, durationMs = dur))
            cursor += dur + 60L
            offset += groupLen
        }
        return cues
    }

    fun detectVocalIntervals(audioItems: List<TimelineTrackItemEntity>): List<Pair<Long, Long>> {
        val slots = mutableListOf<Pair<Long, Long>>()
        for (item in audioItems.sortedBy { it.startMs }) {
            val peaks = item.parsedWaveform()
            if (peaks.isEmpty()) continue
            val mean = peaks.average().toFloat()
            val gate = (mean * 0.72f).coerceIn(0.18f, 0.55f)
            val msStep = item.durationMs.toFloat() / peaks.size.coerceAtLeast(1)

            var startBar = -1
            for (i in peaks.indices) {
                val loud = peaks[i] >= gate
                if (loud && startBar < 0) {
                    startBar = i
                } else if (!loud && startBar >= 0) {
                    val sMs = item.startMs + (startBar * msStep).toLong()
                    val dMs = ((i - startBar) * msStep).toLong()
                    if (dMs >= 600L) slots.add(sMs to dMs.coerceAtMost(4_500L))
                    startBar = -1
                }
            }
            if (startBar >= 0) {
                val sMs = item.startMs + (startBar * msStep).toLong()
                val dMs = ((peaks.size - startBar) * msStep).toLong()
                if (dMs >= 600L) slots.add(sMs to dMs.coerceAtMost(4_500L))
            }
        }
        return slots.take(24)
    }

    private fun toMillis(h: String, m: String, s: String, ms: String): Long {
        val hh = h.toLongOrNull() ?: 0L
        val mm = m.toLongOrNull() ?: 0L
        val ss = s.toLongOrNull() ?: 0L
        val millis = ms.toLongOrNull() ?: 0L
        return ((hh * 3600L) + (mm * 60L) + ss) * 1000L + millis
    }

    private fun formatSrtTime(totalMs: Long): String {
        val safe = totalMs.coerceAtLeast(0L)
        val hh = safe / 3_600_000L
        val mm = (safe % 3_600_000L) / 60_000L
        val ss = (safe % 60_000L) / 1_000L
        val ms = safe % 1_000L
        return String.format(Locale.US, "%02d:%02d:%02d,%03d", hh, mm, ss, ms)
    }
}
