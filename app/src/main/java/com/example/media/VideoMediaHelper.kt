package com.example.media

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import com.example.data.CaptionLanguage
import com.example.data.GeneratedClip
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.nio.ByteBuffer

private const val TAG = "VideoMediaHelper"

data class LocalVideoInspection(
    val uri: Uri,
    val displayName: String,
    val durationSec: Long,
    val width: Int,
    val height: Int,
    val keyframes: List<Bitmap>
)

data class YouTubeOEmbedInfo(
    val title: String?,
    val authorName: String?
)

object VideoMediaHelper {

    suspend fun inspectLocalVideo(
        context: Context,
        uri: Uri,
        maxKeyframes: Int = 5
    ): LocalVideoInspection = withContext(Dispatchers.IO) {
        val displayName = queryDisplayName(context, uri) ?: "Authorized Creator Video"
        val retriever = MediaMetadataRetriever()
        val keyframes = mutableListOf<Bitmap>()
        var durationSec = 60L
        var width = 1080
        var height = 1920

        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 60_000L
            durationSec = (durationMs / 1000L).coerceIn(5L, 36000L)
            width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 1080
            height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1920

            val sampleCount = maxKeyframes.coerceAtLeast(1)
            for (i in 0 until sampleCount) {
                val fraction = (i + 0.5) / sampleCount.toDouble()
                val timeUs = (durationMs * 1000L * fraction).toLong()
                val rawBitmap = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                )
                if (rawBitmap != null) {
                    val scaled = scaleDownBitmap(rawBitmap, 480)
                    if (scaled !== rawBitmap) {
                        rawBitmap.recycle()
                    }
                    keyframes.add(scaled)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Partial failure inspecting local video metadata: ${e.message}")
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }

        LocalVideoInspection(
            uri = uri,
            displayName = displayName.substringBeforeLast('.').ifBlank { "Authorized Video" },
            durationSec = durationSec,
            width = width,
            height = height,
            keyframes = keyframes
        )
    }

    suspend fun fetchYouTubeOEmbed(canonicalUrl: String): YouTubeOEmbedInfo = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val encoded = URLEncoder.encode(canonicalUrl, "UTF-8")
            val endpoint = URL("https://www.youtube.com/oembed?url=$encoded&format=json")
            connection = (endpoint.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 5000
                readTimeout = 5000
            }
            if (connection.responseCode == 200) {
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                YouTubeOEmbedInfo(
                    title = json.optString("title").takeIf { it.isNotBlank() },
                    authorName = json.optString("author_name").takeIf { it.isNotBlank() }
                )
            } else {
                YouTubeOEmbedInfo(null, null)
            }
        } catch (e: Exception) {
            Log.w(TAG, "oEmbed lookup skipped or failed: ${e.message}")
            YouTubeOEmbedInfo(null, null)
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun exportTrimmedMp4(
        context: Context,
        sourceUri: Uri,
        startSec: Long,
        endSec: Long,
        clipTitle: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        val safeName = clipTitle.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(36)
        val fileName = "ClipGenius_${safeName}_${System.currentTimeMillis()}.mp4"
        val tempFile = File(context.cacheDir, fileName)

        try {
            trimMp4Segment(context, sourceUri, tempFile, startSec * 1_000_000L, endSec * 1_000_000L)

            val savedUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                    put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/ClipGeniusAI")
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val collection = MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                val itemUri = resolver.insert(collection, values)
                    ?: throw IllegalStateException("Unable to create MediaStore entry for MP4 export.")
                resolver.openOutputStream(itemUri)?.use { out ->
                    tempFile.inputStream().use { input -> input.copyTo(out) }
                } ?: throw IllegalStateException("Unable to write MP4 export stream.")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
                tempFile.delete()
                itemUri
            } else {
                val moviesDir = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                val outFile = File(moviesDir, fileName)
                tempFile.copyTo(outFile, overwrite = true)
                tempFile.delete()
                Uri.fromFile(outFile)
            }

            Result.success(savedUri)
        } catch (e: Exception) {
            tempFile.delete()
            Log.e(TAG, "MP4 trim export failed", e)
            Result.failure(e)
        }
    }

    private fun trimMp4Segment(
        context: Context,
        sourceUri: Uri,
        outputFile: File,
        startUs: Long,
        endUs: Long
    ) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        try {
            extractor.setDataSource(context, sourceUri, null)
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 1024 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    trackIndexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        val size = format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE)
                        if (size > maxBufferSize) maxBufferSize = size
                    }
                }
            }

            if (trackIndexMap.isEmpty()) {
                throw IllegalStateException("No playable audio or video tracks found in selected file.")
            }

            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, sourceUri)
                val rotation = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull()
                if (rotation != null) {
                    muxer.setOrientationHint(rotation)
                }
            } catch (_: Exception) {
            } finally {
                try {
                    retriever.release()
                } catch (_: Exception) {
                }
            }

            muxer.start()
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()
            val trackStartOffsets = mutableMapOf<Int, Long>()

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (endUs > startUs && sampleTimeUs > endUs) break

                val trackIndex = extractor.sampleTrackIndex
                val dstTrack = trackIndexMap[trackIndex]
                if (dstTrack != null) {
                    val baseOffset = trackStartOffsets.getOrPut(trackIndex) { sampleTimeUs }
                    bufferInfo.presentationTimeUs = (sampleTimeUs - baseOffset).coerceAtLeast(0L)
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }

            muxer.stop()
        } finally {
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
            try {
                extractor.release()
            } catch (_: Exception) {
            }
        }
    }

    fun buildSrtScript(clip: GeneratedClip, language: CaptionLanguage): String {
        val text = when (language) {
            CaptionLanguage.EN -> clip.captionEn
            CaptionLanguage.HI -> clip.captionHi
            CaptionLanguage.DUAL -> "${clip.captionEn}\n${clip.captionHi}"
        }
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
            .ifEmpty { listOf(clip.title) }
        val totalDuration = (clip.endSec - clip.startSec).coerceAtLeast(3L)
        val step = (totalDuration.toDouble() / lines.size.coerceAtLeast(1)).coerceAtLeast(1.0)

        return buildString {
            lines.forEachIndexed { idx, line ->
                val segStart = (idx * step).toLong()
                val segEnd = (((idx + 1) * step).toLong()).coerceAtLeast(segStart + 1L)
                appendLine(idx + 1)
                appendLine("${formatSrtTime(segStart)} --> ${formatSrtTime(segEnd)}")
                appendLine(line)
                appendLine()
            }
        }
    }

    fun shareSubtitlePackage(
        context: Context,
        clip: GeneratedClip,
        language: CaptionLanguage
    ) {
        val srt = buildSrtScript(clip, language)
        val shareText = buildString {
            appendLine("ClipGenius AI — Short #${clip.clipIndex}: ${clip.title}")
            appendLine("Hook: ${clip.hook}")
            appendLine("Quality Score: ${clip.qualityScore}/100")
            appendLine()
            appendLine("--- SRT Subtitles (${language.label}) ---")
            append(srt)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "ClipGenius AI Short #${clip.clipIndex}")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Export Clip Package"))
    }

    private fun formatSrtTime(totalSeconds: Long): String {
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format("%02d:%02d:%02d,000", hours, minutes, seconds)
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDownBitmap(bitmap: Bitmap, maxWidth: Int): Bitmap {
        if (bitmap.width <= maxWidth) return bitmap
        val ratio = maxWidth.toFloat() / bitmap.width.toFloat()
        val newHeight = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, maxWidth, newHeight, true)
    }
}
