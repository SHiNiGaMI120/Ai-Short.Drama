package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.text.Layout
import android.text.Spannable
import android.text.SpannableStringBuilder
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.util.Log
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.model.VideoProject
import com.example.model.resolveBundledSceneDrawable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

private const val TAG = "VerticalVideoExporter"
private const val VIDEO_WIDTH = 720
private const val VIDEO_HEIGHT = 1280
private const val FPS = 20
private const val VIDEO_BITRATE = 2_800_000
private const val AUDIO_BITRATE = 128_000
private const val AUDIO_CHANNELS = 1

data class ExportedVideoResult(
    val file: File,
    val hasAudioTrack: Boolean,
    val usedArabicVoice: Boolean,
    val totalDurationSec: Int
)

/**
 * Assembles a real, watermark-free 9:16 H.264 + AAC MP4 vertical video directly on-device
 * using MediaCodec + MediaExtractor + MediaMuxer with:
 * - Generated 9:16 scene images + Ken Burns motion
 * - Real synthesized Arabic voice-over + ducked royalty-free background score (AAC audio track)
 * - Word-by-word highlighted kinetic subtitles with full Arabic RTL shaping
 */
object VerticalVideoExporter {

    suspend fun exportMp4(
        context: Context,
        project: VideoProject,
        generatedFrames: Map<Int, Bitmap>,
        sceneAudios: List<SynthesizedSceneAudio> = emptyList(),
        onProgress: (Float) -> Unit
    ): Result<ExportedVideoResult> = withContext(Dispatchers.Default) {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = project.title
            .replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
            .take(36)
            .ifBlank { "shortcraft_video" }
        val stamp = System.currentTimeMillis()
        val tempVideoFile = File(exportDir, "${safeName}_${stamp}_vtmp.mp4")
        val tempAudioFile = File(exportDir, "${safeName}_${stamp}_atmp.m4a")
        val finalFile = File(exportDir, "${safeName}_9x16.mp4")

        try {
            val scenes = project.scenes.ifEmpty {
                return@withContext Result.failure(IllegalStateException("Video has no scenes to export."))
            }

            if (finalFile.exists()) finalFile.delete()
            if (tempVideoFile.exists()) tempVideoFile.delete()
            if (tempAudioFile.exists()) tempAudioFile.delete()

            val effectiveAudios = if (sceneAudios.size == scenes.size) {
                sceneAudios
            } else {
                scenes.mapIndexed { idx, s ->
                    val durMs = s.durationSec.coerceIn(4L, 6L) * 1000L
                    SynthesizedSceneAudio(
                        sceneIndex = idx,
                        pcm44100Mono = ShortArray(((durMs * TARGET_AUDIO_SAMPLE_RATE) / 1000L).toInt()),
                        durationMs = durMs,
                        wordWindows = ArabicVoiceSynthesizer.computeWordHighlightWindows(
                            subtitleText = s.onScreenText.ifBlank { s.voiceOverLine },
                            highlightedKeyword = s.highlightedKeyword
                        ),
                        hasSpokenVoice = false,
                        usedArabicLocale = false
                    )
                }
            }

            // Stage 1 (0% -> 72%): Encode 9:16 H.264 video with generated scene art & word-highlighted subtitles
            encodeVideoTrack(
                context = context,
                project = project,
                generatedFrames = generatedFrames,
                sceneAudios = effectiveAudios,
                outFile = tempVideoFile,
                onProgress = { p -> onProgress(p * 0.72f) }
            )

            // Stage 2 (72% -> 90%): Mix Arabic voice-over + procedural underscore and encode AAC audio
            val masterPcm = ArabicVoiceSynthesizer.mixMasterAudioTrack(
                sceneAudios = effectiveAudios,
                musicMood = project.musicMood
            )
            val audioEncoded = if (masterPcm.isNotEmpty()) {
                runCatching {
                    encodeAacAudioTrack(
                        pcmSamples = masterPcm,
                        outFile = tempAudioFile,
                        onProgress = { p -> onProgress(0.72f + p * 0.18f) }
                    )
                    tempAudioFile.exists() && tempAudioFile.length() > 128L
                }.onFailure { err ->
                    Log.w(TAG, "AAC audio encoding failed; proceeding with video-only MP4", err)
                }.getOrDefault(false)
            } else {
                false
            }

            // Stage 3 (90% -> 100%): Mux H.264 video + AAC audio into final playable 9:16 MP4
            val muxedWithAudio = if (audioEncoded) {
                runCatching {
                    muxVideoAndAudio(
                        videoFile = tempVideoFile,
                        audioFile = tempAudioFile,
                        outputFile = finalFile
                    )
                    true
                }.onFailure { err ->
                    Log.w(TAG, "Audio+video muxing failed; falling back to video track", err)
                    tempVideoFile.copyTo(finalFile, overwrite = true)
                }.getOrDefault(false)
            } else {
                tempVideoFile.copyTo(finalFile, overwrite = true)
                false
            }

            onProgress(1f)
            val totalSec = (effectiveAudios.sumOf { it.durationMs } / 1000L).toInt().coerceAtLeast(1)
            val usedArabic = effectiveAudios.any { it.usedArabicLocale && it.hasSpokenVoice }

            Result.success(
                ExportedVideoResult(
                    file = finalFile,
                    hasAudioTrack = muxedWithAudio,
                    usedArabicVoice = usedArabic,
                    totalDurationSec = totalSec
                )
            )
        } catch (e: Exception) {
            Log.e(TAG, "MP4 export failed", e)
            Result.failure(e)
        } finally {
            runCatching { tempVideoFile.delete() }
            runCatching { tempAudioFile.delete() }
        }
    }

    private fun encodeVideoTrack(
        context: Context,
        project: VideoProject,
        generatedFrames: Map<Int, Bitmap>,
        sceneAudios: List<SynthesizedSceneAudio>,
        outFile: File,
        onProgress: (Float) -> Unit
    ) {
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createVideoFormat(
                MediaFormat.MIMETYPE_VIDEO_AVC,
                VIDEO_WIDTH,
                VIDEO_HEIGHT
            ).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
                )
                setInteger(MediaFormat.KEY_BIT_RATE, VIDEO_BITRATE)
                setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            val inputSurface = codec.createInputSurface()
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1

            val antonTypeface = ResourcesCompat.getFont(context, R.font.anton) ?: Typeface.DEFAULT_BOLD
            val bodyTypeface = ResourcesCompat.getFont(context, R.font.plus_jakarta_sans) ?: Typeface.DEFAULT_BOLD
            val arabicBoldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)

            val scenes = project.scenes
            val sceneFrameCounts = sceneAudios.map { audio ->
                ((audio.durationMs * FPS) / 1000L).toInt().coerceAtLeast(FPS * 2)
            }
            val totalFrames = sceneFrameCounts.sum().coerceAtLeast(1)

            val sceneBitmaps = scenes.mapIndexed { idx, scene ->
                generatedFrames[idx] ?: resolveBundledSceneDrawable(scene.bundledDrawableKey)?.let { resId ->
                    BitmapFactory.decodeResource(context.resources, resId)
                }
            }

            var writtenFrames = 0L
            val frameDurationUs = 1_000_000L / FPS

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) {
                    codec?.signalEndOfInputStream()
                }
                val activeCodec = codec ?: return
                val activeMuxer = muxer ?: return
                while (true) {
                    val outputIndex = activeCodec.dequeueOutputBuffer(bufferInfo, 10_000L)
                    when {
                        outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) break
                        }
                        outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            trackIndex = activeMuxer.addTrack(activeCodec.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                        outputIndex >= 0 -> {
                            val encodedData = activeCodec.getOutputBuffer(outputIndex)
                            if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                                if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                    encodedData.position(bufferInfo.offset)
                                    encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                    bufferInfo.presentationTimeUs = writtenFrames * frameDurationUs
                                    activeMuxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                                    writtenFrames++
                                }
                            }
                            activeCodec.releaseOutputBuffer(outputIndex, false)
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                                break
                            }
                        }
                    }
                }
            }

            var renderedFrames = 0
            scenes.forEachIndexed { sceneIdx, scene ->
                val framesInScene = sceneFrameCounts[sceneIdx]
                val sceneBitmap = sceneBitmaps[sceneIdx]
                val wordWindows = sceneAudios[sceneIdx].wordWindows
                val captionText = scene.onScreenText.ifBlank { scene.voiceOverLine }

                for (f in 0 until framesInScene) {
                    val progressInScene = f.toFloat() / framesInScene.coerceAtLeast(1)
                    val canvas = inputSurface.lockCanvas(null)
                    try {
                        drawVerticalFrame(
                            canvas = canvas,
                            bitmap = sceneBitmap,
                            sceneIndex = sceneIdx,
                            totalScenes = scenes.size,
                            progressInScene = progressInScene,
                            characterName = scene.characterName,
                            captionText = captionText,
                            wordWindows = wordWindows,
                            nicheBadge = project.nicheName,
                            antonTypeface = antonTypeface,
                            arabicBoldTypeface = arabicBoldTypeface,
                            bodyTypeface = bodyTypeface
                        )
                    } finally {
                        inputSurface.unlockCanvasAndPost(canvas)
                    }
                    drainEncoder(endOfStream = false)
                    renderedFrames++
                    if (renderedFrames % 5 == 0 || renderedFrames == totalFrames) {
                        onProgress(renderedFrames.toFloat() / totalFrames.toFloat())
                    }
                }
            }

            drainEncoder(endOfStream = true)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun encodeAacAudioTrack(
        pcmSamples: ShortArray,
        outFile: File,
        onProgress: (Float) -> Unit
    ) {
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false

        try {
            val format = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC,
                TARGET_AUDIO_SAMPLE_RATE,
                AUDIO_CHANNELS
            ).apply {
                setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
                setInteger(MediaFormat.KEY_BIT_RATE, AUDIO_BITRATE)
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }

            codec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
            codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            codec.start()

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()
            var trackIndex = -1

            var sampleOffset = 0
            var inputDone = false
            var outputDone = false
            val totalSamples = pcmSamples.size

            while (!outputDone) {
                if (!inputDone) {
                    val inputIndex = codec.dequeueInputBuffer(10_000L)
                    if (inputIndex >= 0) {
                        val inputBuffer = codec.getInputBuffer(inputIndex)!!
                        inputBuffer.clear()
                        val remainingSamples = totalSamples - sampleOffset
                        if (remainingSamples <= 0) {
                            val ptsUs = (sampleOffset.toLong() * 1_000_000L) / TARGET_AUDIO_SAMPLE_RATE
                            codec.queueInputBuffer(inputIndex, 0, 0, ptsUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                            inputDone = true
                        } else {
                            val maxSamplesForBuf = inputBuffer.capacity() / 2
                            val chunkSamples = minOf(remainingSamples, maxSamplesForBuf, 2048)
                            inputBuffer.order(ByteOrder.LITTLE_ENDIAN)
                            for (i in 0 until chunkSamples) {
                                inputBuffer.putShort(pcmSamples[sampleOffset + i])
                            }
                            val ptsUs = (sampleOffset.toLong() * 1_000_000L) / TARGET_AUDIO_SAMPLE_RATE
                            sampleOffset += chunkSamples
                            codec.queueInputBuffer(inputIndex, 0, chunkSamples * 2, ptsUs, 0)
                            onProgress((sampleOffset.toFloat() / totalSamples.coerceAtLeast(1)).coerceIn(0f, 1f))
                        }
                    }
                }

                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000L)
                when {
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(codec.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outputIndex >= 0 -> {
                        val encodedData = codec.getOutputBuffer(outputIndex)
                        if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                            }
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { if (muxerStarted) muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun muxVideoAndAudio(
        videoFile: File,
        audioFile: File,
        outputFile: File
    ) {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var started = false

        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            val vTrackSrc = findTrackIndex(videoExtractor, "video/")
                ?: throw IllegalStateException("No video track found in temp MP4.")
            videoExtractor.selectTrack(vTrackSrc)
            val vFormat = videoExtractor.getTrackFormat(vTrackSrc)

            audioExtractor.setDataSource(audioFile.absolutePath)
            val aTrackSrc = findTrackIndex(audioExtractor, "audio/")
                ?: throw IllegalStateException("No audio track found in temp M4A.")
            audioExtractor.selectTrack(aTrackSrc)
            val aFormat = audioExtractor.getTrackFormat(aTrackSrc)

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val vTrackDst = muxer.addTrack(vFormat)
            val aTrackDst = muxer.addTrack(aFormat)
            muxer.start()
            started = true

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()

            // Copy all video samples
            while (true) {
                val sampleSize = videoExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = mapExtractorFlags(videoExtractor.sampleFlags)
                muxer.writeSampleData(vTrackDst, buffer, info)
                videoExtractor.advance()
            }

            // Copy all audio samples
            while (true) {
                val sampleSize = audioExtractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                info.offset = 0
                info.size = sampleSize
                info.presentationTimeUs = audioExtractor.sampleTime
                info.flags = mapExtractorFlags(audioExtractor.sampleFlags)
                muxer.writeSampleData(aTrackDst, buffer, info)
                audioExtractor.advance()
            }
        } finally {
            runCatching { videoExtractor.release() }
            runCatching { audioExtractor.release() }
            runCatching { if (started) muxer?.stop() }
            runCatching { muxer?.release() }
        }
    }

    private fun findTrackIndex(extractor: MediaExtractor, mimePrefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME)
            if (mime != null && mime.startsWith(mimePrefix)) return i
        }
        return null
    }

    private fun mapExtractorFlags(sampleFlags: Int): Int {
        var flags = 0
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
            flags = flags or MediaCodec.BUFFER_FLAG_KEY_FRAME
        }
        if ((sampleFlags and MediaExtractor.SAMPLE_FLAG_PARTIAL_FRAME) != 0) {
            flags = flags or MediaCodec.BUFFER_FLAG_PARTIAL_FRAME
        }
        return flags
    }

    private fun drawVerticalFrame(
        canvas: Canvas,
        bitmap: Bitmap?,
        sceneIndex: Int,
        totalScenes: Int,
        progressInScene: Float,
        characterName: String,
        captionText: String,
        wordWindows: List<WordHighlightWindow>,
        nicheBadge: String,
        antonTypeface: Typeface,
        arabicBoldTypeface: Typeface,
        bodyTypeface: Typeface
    ) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()

        // 1. Scene image with smooth Ken Burns zoom/pan or cinematic fallback
        if (bitmap != null) {
            val zoom = 1.0f + 0.09f * progressInScene
            val srcRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
            val dstRatio = w / h
            val drawW: Float
            val drawH: Float
            if (srcRatio > dstRatio) {
                drawH = h * zoom
                drawW = drawH * srcRatio
            } else {
                drawW = w * zoom
                drawH = drawW / srcRatio
            }
            val panOffset = (if (sceneIndex % 2 == 0) 1f else -1f) * (progressInScene - 0.5f) * 28f
            val left = (w - drawW) / 2f + panOffset
            val top = (h - drawH) / 2f
            canvas.drawBitmap(
                bitmap,
                Rect(0, 0, bitmap.width, bitmap.height),
                RectF(left, top, left + drawW, top + drawH),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
        } else {
            val palette = listOf(
                intArrayOf(Color.parseColor("#2B1330"), Color.parseColor("#11101C")),
                intArrayOf(Color.parseColor("#102A38"), Color.parseColor("#0D0D1A")),
                intArrayOf(Color.parseColor("#381E10"), Color.parseColor("#140E1A")),
                intArrayOf(Color.parseColor("#153028"), Color.parseColor("#0E1019"))
            )[sceneIndex % 4]
            val bgPaint = Paint().apply {
                shader = LinearGradient(0f, 0f, w, h, palette[0], palette[1], Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, w, h, bgPaint)
        }

        // 2. Bottom readability scrim
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.48f, 0f, h,
                Color.TRANSPARENT,
                Color.argb(232, 10, 9, 18),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.48f, w, h, scrimPaint)

        // 3. Top TikTok/Reels segmented progress bar
        val barMargin = 28f
        val gap = 10f
        val barWidth = (w - barMargin * 2 - gap * (totalScenes - 1)) / totalScenes
        val barPaintBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 255, 255, 255) }
        val barPaintFg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FF4D5E") }
        for (i in 0 until totalScenes) {
            val x = barMargin + i * (barWidth + gap)
            canvas.drawRoundRect(RectF(x, 38f, x + barWidth, 46f), 4f, 4f, barPaintBg)
            val fillRatio = when {
                i < sceneIndex -> 1f
                i == sceneIndex -> progressInScene
                else -> 0f
            }
            if (fillRatio > 0f) {
                canvas.drawRoundRect(RectF(x, 38f, x + barWidth * fillRatio, 46f), 4f, 4f, barPaintFg)
            }
        }

        // 4. Character speaker pill
        val isArabic = containsArabicScript(captionText)
        val speakerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 20, 18, 34)
        }
        val speakerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FF9E3D")
            textSize = 26f
            typeface = if (containsArabicScript(characterName)) arabicBoldTypeface else bodyTypeface
        }
        val speakerLabel = "$characterName  •  $nicheBadge"
        val labelW = speakerTextPaint.measureText(speakerLabel).coerceAtMost(w - 96f)
        val pillLeft = (w - (labelW + 44f)) / 2f
        val pillTop = h * 0.65f
        canvas.drawRoundRect(
            RectF(pillLeft, pillTop, pillLeft + labelW + 44f, pillTop + 50f),
            25f, 25f, speakerPaint
        )
        canvas.drawText(speakerLabel, pillLeft + 22f, pillTop + 34f, speakerTextPaint)

        // 5. Word-by-Word Highlighted Subtitles using StaticLayout (full native Arabic RTL & BiDi shaping!)
        val trimmedCaption = captionText.trim()
        val displayCaption = if (isArabic) trimmedCaption else trimmedCaption.uppercase()
        val spannable = SpannableStringBuilder(displayCaption)

        // Highlight active spoken word based on progressInScene + accentuate scene keyword
        val spokenProgress = (progressInScene / 0.90f).coerceIn(0f, 0.999f)
        val activeWord = wordWindows.firstOrNull { spokenProgress >= it.startFraction && spokenProgress < it.endFraction }
            ?: wordWindows.lastOrNull()

        wordWindows.forEach { win ->
            val start = win.startCharIndex.coerceIn(0, spannable.length)
            val end = win.endCharIndex.coerceIn(start, spannable.length)
            if (start < end) {
                when {
                    win == activeWord -> {
                        // Active word pill highlight: vibrant Kinetic Yellow background + deep dark text
                        spannable.setSpan(
                            BackgroundColorSpan(Color.parseColor("#FFD84D")),
                            start,
                            end,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        spannable.setSpan(
                            ForegroundColorSpan(Color.parseColor("#11101C")),
                            start,
                            end,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    win.isKeyword -> {
                        spannable.setSpan(
                            ForegroundColorSpan(Color.parseColor("#FFD84D")),
                            start,
                            end,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                    else -> {
                        spannable.setSpan(
                            ForegroundColorSpan(Color.WHITE),
                            start,
                            end,
                            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                }
            }
        }

        val subtitleMaxWidth = (w - 88f).toInt().coerceAtLeast(320)
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isArabic) 52f else 58f
            typeface = if (isArabic) arabicBoldTypeface else antonTypeface
            setShadowLayer(10f, 0f, 4f, Color.BLACK)
        }

        val layout = StaticLayout.Builder
            .obtain(spannable, 0, spannable.length, textPaint, subtitleMaxWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setLineSpacing(12f, 1.12f)
            .setIncludePad(true)
            .setMaxLines(4)
            .setTextDirection(
                if (isArabic) TextDirectionHeuristics.RTL else TextDirectionHeuristics.FIRSTSTRONG_LTR
            )
            .build()

        val boxTop = h * 0.72f
        val boxPadX = 24f
        val boxPadY = 18f
        val subtitleBackdrop = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(150, 14, 12, 24)
        }
        canvas.drawRoundRect(
            RectF(
                (w - subtitleMaxWidth) / 2f - boxPadX,
                boxTop - boxPadY,
                (w + subtitleMaxWidth) / 2f + boxPadX,
                boxTop + layout.height + boxPadY
            ),
            24f,
            24f,
            subtitleBackdrop
        )

        canvas.save()
        canvas.translate((w - subtitleMaxWidth) / 2f, boxTop)
        layout.draw(canvas)
        canvas.restore()
    }
}
