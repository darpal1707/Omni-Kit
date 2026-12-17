package com.omnikit.app.engines

import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

data class MediaInfo(
    val title: String,
    val artist: String,
    val mimeType: String,
    val durationMs: Long,
    val bitrateBps: Long,
    val sampleRateHz: Int,
    val width: Int,
    val height: Int
)

object MediaEngine {

    fun inspectMedia(context: Context, uri: Uri): Result<MediaInfo> = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            MediaInfo(
                title = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: "",
                artist = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "",
                mimeType = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) ?: "unknown",
                durationMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L,
                bitrateBps = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toLongOrNull() ?: 0L,
                sampleRateHz = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0,
                width = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0,
                height = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            )
        } finally {
            mmr.release()
        }
    }

    fun extractVideoFrame(context: Context, uri: Uri, timeUs: Long): Result<Bitmap> = runCatching {
        val mmr = MediaMetadataRetriever()
        try {
            mmr.setDataSource(context, uri)
            mmr.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: throw IllegalStateException("Could not decode frame at this timestamp")
        } finally {
            mmr.release()
        }
    }

    /**
     * Generates a playable PCM tone burst via Android AudioTrack (Sine, Square, Triangle, Sawtooth).
     */
    fun playToneBurst(frequencyHz: Double, waveform: String = "Sine", durationMs: Int = 800, volume: Float = 0.5f) {
        val sampleRate = 44100
        val count = (sampleRate * (durationMs / 1000.0)).toInt().coerceIn(4410, sampleRate * 3)
        val buffer = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val phase = (t * frequencyHz) % 1.0
            val sample = when (waveform) {
                "Square" -> if (phase < 0.5) 1.0 else -1.0
                "Triangle" -> 4.0 * kotlin.math.abs(phase - 0.5) - 1.0
                "Sawtooth" -> 2.0 * phase - 1.0
                else -> sin(2.0 * PI * phase)
            }
            // Smooth 10ms fade-in/out to avoid click artifacts
            val env = minOf(1.0, i / 441.0, (count - i) / 441.0)
            buffer[i] = (sample * env * volume * Short.MAX_VALUE).roundToInt().toShort()
        }
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(buffer, 0, buffer.size)
        track.play()
    }

    // ==================== SUBTITLE SRT <-> VTT & SHIFT ====================
    fun srtToVtt(srt: String): String {
        val body = srt.trim().replace("\r\n", "\n")
            .replace(Regex("""(\d{2}:\d{2}:\d{2}),(\d{3})"""), "$1.$2")
        return if (body.startsWith("WEBVTT")) body else "WEBVTT\n\n$body"
    }

    fun vttToSrt(vtt: String): String {
        val cleaned = vtt.trim().replace("\r\n", "\n")
            .removePrefix("WEBVTT").trimStart()
            .replace(Regex("""(\d{2}:\d{2}:\d{2})\.(\d{3})"""), "$1,$2")
        return cleaned
    }

    fun shiftSubtitleTimestamps(content: String, offsetMs: Long): String {
        val regex = Regex("""(\d{2}):(\d{2}):(\d{2})([,.])(\d{3})""")
        return regex.replace(content) { m ->
            val h = m.groupValues[1].toLong()
            val min = m.groupValues[2].toLong()
            val sec = m.groupValues[3].toLong()
            val sep = m.groupValues[4]
            val ms = m.groupValues[5].toLong()
            val total = (h * 3_600_000L + min * 60_000L + sec * 1000L + ms + offsetMs).coerceAtLeast(0L)
            val nh = total / 3_600_000L
            val nmin = (total % 3_600_000L) / 60_000L
            val nsec = (total % 60_000L) / 1000L
            val nms = total % 1000L
            "%02d:%02d:%02d%s%03d".format(nh, nmin, nsec, sep, nms)
        }
    }

    fun estimateMediaSizeBytes(durationSec: Double, videoKbps: Double, audioKbps: Double): Long {
        val totalKbps = (videoKbps + audioKbps).coerceAtLeast(0.0)
        return ((totalKbps * 1000.0 / 8.0) * durationSec.coerceAtLeast(0.0)).toLong()
    }
}
