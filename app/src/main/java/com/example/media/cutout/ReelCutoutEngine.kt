package com.example.media.cutout

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.MediaClipEntity
import com.example.data.model.MediaType
import com.example.data.model.ReelCutoutStyle
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.FileOutputStream
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class SubjectCutoutExtraction(
    val isolatedSubjectBitmap: Bitmap,
    val usedMlKit: Boolean,
    val sourceWidth: Int,
    val sourceHeight: Int,
)

/**
 * On-device Reel Subject Cutout & Effect Compositing Engine.
 *
 * 1. Runs Google ML Kit Selfie Segmentation (single-image mode) for crisp subject alpha masks.
 * 2. Automatically falls back to a border-chroma + center-saliency foreground extractor if the
 *    ML Kit native runtime/model is unavailable (e.g. offline emulators or JVM tests), ensuring
 *    zero crashes and reliable transparent PNG cutouts everywhere.
 * 3. Composites trending Reels cutout styles: Clean Cutout, Floating Cutout, Neon Rim,
 *    Shadow Pop, and Duplicated Subject Overlay.
 */
object ReelCutoutEngine {

    private const val MAX_WORKING_DIMENSION = 960

    suspend fun loadBitmapFromClip(
        context: Context,
        clip: MediaClipEntity,
        timelineOffsetMs: Long,
    ): Bitmap? = withContext(Dispatchers.IO) {
        if (clip.mediaType == MediaType.PHOTO.id) {
            return@withContext loadBitmapFromUri(context, Uri.parse(clip.uri))
        }
        val retriever = MediaMetadataRetriever()
        try {
            val uri = Uri.parse(clip.uri)
            if (uri.scheme == "file" && uri.path != null) {
                retriever.setDataSource(uri.path)
            } else {
                retriever.setDataSource(context, uri)
            }
            val curve = clip.parsedSpeedCurve()
            val sourceOffset = curve.sourceOffsetForTimelineOffset(
                timelineOffsetMs = timelineOffsetMs.coerceAtLeast(0L),
                sourceSpanMs = clip.trimmedSourceSpanMs,
                isReversed = clip.isReversed,
            )
            val frameUs = (clip.trimStartMs + sourceOffset).coerceAtLeast(0L) * 1_000L
            val raw = retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(frameUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return@withContext null
            scaleDownSafely(raw, MAX_WORKING_DIMENSION)
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    suspend fun loadBitmapFromUri(
        context: Context,
        uri: Uri,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path, bounds)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
            }
            val maxSide = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
            var sample = 1
            while (maxSide / (sample * 2) >= MAX_WORKING_DIMENSION) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path, opts)
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, opts)
                }
            } ?: return@runCatching null
            scaleDownSafely(decoded, MAX_WORKING_DIMENSION)
        }.getOrNull()
    }

    /**
     * Separates the foreground subject from its background into a transparent RGBA bitmap.
     * Uses ML Kit Selfie Segmentation first, with a graceful border-chroma + saliency fallback.
     */
    suspend fun extractSubjectCutout(
        source: Bitmap,
        preferMlKit: Boolean = true,
    ): SubjectCutoutExtraction = extractSubjectWithControls(
        source = source,
        threshold = 0.50f,
        edgeFeather = 0.25f,
        preferMlKit = preferMlKit,
    )

    /**
     * On-device Remove BG processor with tunable [threshold] (0.15..0.90) and [edgeFeather] (0..1).
     * Runs ML Kit Selfie Segmentation first and falls back deterministically to border-chroma +
     * saliency segmentation when ML Kit is unavailable so it never crashes.
     */
    suspend fun extractSubjectWithControls(
        source: Bitmap,
        threshold: Float = 0.52f,
        edgeFeather: Float = 0.25f,
        preferMlKit: Boolean = true,
    ): SubjectCutoutExtraction = withContext(Dispatchers.Default) {
        val working = scaleDownSafely(source, MAX_WORKING_DIMENSION)
        val clampedThreshold = threshold.coerceIn(0.15f, 0.90f)
        val clampedFeather = edgeFeather.coerceIn(0f, 1.0f)

        if (preferMlKit) {
            val mlMask = runCatching { runMlKitSelfieSegmentation(working) }.getOrNull()
            if (mlMask != null) {
                val coverage = computeMaskCoverage(mlMask)
                if (coverage in 0.02f..0.96f) {
                    val refined = applyFeatherPasses(mlMask, working.width, working.height, clampedFeather)
                    val isolated = applyAlphaMaskToBitmap(working, refined, clampedThreshold, clampedFeather)
                    return@withContext SubjectCutoutExtraction(
                        isolatedSubjectBitmap = isolated,
                        usedMlKit = true,
                        sourceWidth = working.width,
                        sourceHeight = working.height,
                    )
                }
            }
        }

        val fallbackMask = buildSmartFallbackMask(working)
        val refined = applyFeatherPasses(fallbackMask, working.width, working.height, clampedFeather)
        val isolated = applyAlphaMaskToBitmap(working, refined, clampedThreshold, clampedFeather)
        SubjectCutoutExtraction(
            isolatedSubjectBitmap = isolated,
            usedMlKit = false,
            sourceWidth = working.width,
            sourceHeight = working.height,
        )
    }

    private fun applyFeatherPasses(
        mask: FloatArray,
        width: Int,
        height: Int,
        edgeFeather: Float,
    ): FloatArray {
        val passes = when {
            edgeFeather >= 0.72f -> 3
            edgeFeather >= 0.38f -> 2
            edgeFeather >= 0.10f -> 1
            else -> 0
        }
        var current = mask
        repeat(passes) {
            current = smoothMask3x3(current, width, height)
        }
        return current
    }

    /**
     * Renders one of the 5 trending Reels cutout styles onto a padded transparent RGBA canvas
     * so glow rims, offset drop shadows, and duplicated subject clones are never clipped.
     */
    fun renderStyledCutout(
        isolatedSubject: Bitmap,
        style: ReelCutoutStyle,
        accentArgb: Long = 0xFF00E5FFL,
        outlineStrength: Float = 0.65f,
    ): Bitmap {
        val srcW = isolatedSubject.width.coerceAtLeast(16)
        val srcH = isolatedSubject.height.coerceAtLeast(16)
        val padX = when (style) {
            ReelCutoutStyle.DUPLICATED_SUBJECT -> (srcW * 0.20f).roundToInt().coerceAtLeast(24)
            ReelCutoutStyle.NEON_RIM, ReelCutoutStyle.SHADOW_POP, ReelCutoutStyle.FLOATING_CUTOUT ->
                (srcW * 0.10f).roundToInt().coerceAtLeast(16)
            else -> (srcW * 0.04f).roundToInt().coerceAtLeast(8)
        }
        val padY = (srcH * 0.10f).roundToInt().coerceAtLeast(16)

        val outW = srcW + padX * 2
        val outH = srcH + padY * 2
        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val accentColor = accentArgb.toInt()
        val strength = outlineStrength.coerceIn(0.2f, 1.0f)

        val basePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        when (style) {
            ReelCutoutStyle.NONE, ReelCutoutStyle.CLEAN_CUTOUT -> {
                canvas.drawBitmap(isolatedSubject, padX.toFloat(), padY.toFloat(), basePaint)
            }

            ReelCutoutStyle.FLOATING_CUTOUT -> {
                val shadowRadius = max(10f, min(srcW, srcH) * 0.032f * strength)
                val alphaMask = isolatedSubject.extractAlpha()
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(175, 4, 10, 24)
                    maskFilter = BlurMaskFilter(shadowRadius, BlurMaskFilter.Blur.NORMAL)
                }
                val shadowOffsetY = max(8f, srcH * 0.032f)
                canvas.drawBitmap(alphaMask, padX.toFloat(), padY + shadowOffsetY, shadowPaint)

                // Soft subtle accent rim behind floating subject
                val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(
                        (115 * strength).roundToInt(),
                        Color.red(accentColor),
                        Color.green(accentColor),
                        Color.blue(accentColor),
                    )
                    maskFilter = BlurMaskFilter(shadowRadius * 0.65f, BlurMaskFilter.Blur.OUTER)
                }
                canvas.drawBitmap(alphaMask, padX.toFloat(), padY.toFloat(), glowPaint)
                alphaMask.recycle()

                canvas.drawBitmap(isolatedSubject, padX.toFloat(), padY.toFloat(), basePaint)
            }

            ReelCutoutStyle.NEON_RIM -> {
                val alphaMask = isolatedSubject.extractAlpha()
                val outerBlur = max(14f, min(srcW, srcH) * 0.042f * strength)
                val innerStroke = max(3f, min(srcW, srcH) * 0.012f * strength)

                // Layer 1: Wide outer neon bloom
                val outerGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(215, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                    maskFilter = BlurMaskFilter(outerBlur, BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawBitmap(alphaMask, padX.toFloat(), padY.toFloat(), outerGlowPaint)

                // Layer 2: Crisp 8-direction dilated silhouette rim
                val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                }
                val dirs = arrayOf(
                    -1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f,
                    -0.7f to -0.7f, 0.7f to -0.7f, -0.7f to 0.7f, 0.7f to 0.7f,
                )
                for ((dx, dy) in dirs) {
                    canvas.drawBitmap(
                        alphaMask,
                        padX + dx * innerStroke,
                        padY + dy * innerStroke,
                        rimPaint,
                    )
                }

                // Layer 3: Inner bright white-hot core highlight
                val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(200, 255, 255, 255)
                }
                val coreStroke = (innerStroke * 0.45f).coerceAtLeast(1.5f)
                for ((dx, dy) in dirs) {
                    canvas.drawBitmap(
                        alphaMask,
                        padX + dx * coreStroke,
                        padY + dy * coreStroke,
                        corePaint,
                    )
                }
                alphaMask.recycle()

                // Layer 4: Crisp subject on top
                canvas.drawBitmap(isolatedSubject, padX.toFloat(), padY.toFloat(), basePaint)
            }

            ReelCutoutStyle.SHADOW_POP -> {
                val alphaMask = isolatedSubject.extractAlpha()
                val dropOffsetX = max(10f, srcW * 0.036f * strength)
                val dropOffsetY = max(10f, srcH * 0.032f * strength)

                // Dramatic editorial dark offset drop shadow
                val hardShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(210, 6, 12, 28)
                    maskFilter = BlurMaskFilter(max(4f, srcW * 0.014f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawBitmap(alphaMask, padX + dropOffsetX, padY + dropOffsetY, hardShadowPaint)

                // Bold sticker contour border in accent/white
                val borderThickness = max(4f, min(srcW, srcH) * 0.016f * strength)
                val stickerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                }
                val ringSteps = 12
                for (i in 0 until ringSteps) {
                    val angle = (i.toDouble() / ringSteps.toDouble()) * Math.PI * 2.0
                    val ox = (kotlin.math.cos(angle) * borderThickness).toFloat()
                    val oy = (kotlin.math.sin(angle) * borderThickness).toFloat()
                    canvas.drawBitmap(alphaMask, padX + ox, padY + oy, stickerBorderPaint)
                }
                alphaMask.recycle()

                canvas.drawBitmap(isolatedSubject, padX.toFloat(), padY.toFloat(), basePaint)
            }

            ReelCutoutStyle.DUPLICATED_SUBJECT -> {
                val spreadX = (srcW * 0.125f * strength).coerceAtLeast(14f)
                val secondaryColor = if (accentColor == 0xFFF5C542.toInt()) 0xFF00E5FF.toInt() else 0xFFF5C542.toInt()

                // Left tinted echo clone
                val leftClonePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 155
                    colorFilter = PorterDuffColorFilter(accentColor, PorterDuff.Mode.SRC_ATOP)
                }
                canvas.save()
                canvas.translate(padX - spreadX, padY.toFloat())
                canvas.drawBitmap(isolatedSubject, 0f, 0f, leftClonePaint)
                canvas.restore()

                // Right contrasting gold/cyan echo clone
                val rightClonePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    alpha = 155
                    colorFilter = PorterDuffColorFilter(secondaryColor, PorterDuff.Mode.SRC_ATOP)
                }
                canvas.save()
                canvas.translate(padX + spreadX, padY.toFloat())
                canvas.drawBitmap(isolatedSubject, 0f, 0f, rightClonePaint)
                canvas.restore()

                // Subtle boosted contrast main subject in foreground center
                val popMatrix = ColorMatrix().apply { setSaturation(1.12f) }
                val mainPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                    colorFilter = ColorMatrixColorFilter(popMatrix)
                }
                canvas.drawBitmap(isolatedSubject, padX.toFloat(), padY.toFloat(), mainPaint)
            }
        }

        return output
    }

    suspend fun saveCutoutPng(
        context: Context,
        projectId: Long,
        styledCutout: Bitmap,
        styleId: String,
    ): File = withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "projects/project_$projectId/cutouts").apply {
            if (!exists()) mkdirs()
        }
        val outFile = File(dir, "cutout_${styleId}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { fos ->
            styledCutout.compress(Bitmap.CompressFormat.PNG, 100, fos)
        }
        outFile
    }

    private suspend fun runMlKitSelfieSegmentation(bitmap: Bitmap): FloatArray? {
        return withTimeoutOrNull(4_500L) {
            suspendCancellableCoroutine { cont ->
                val options = SelfieSegmenterOptions.Builder()
                    .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
                    .enableRawSizeMask()
                    .build()
                val segmenter = try {
                    Segmentation.getClient(options)
                } catch (_: Throwable) {
                    if (cont.isActive) cont.resume(null)
                    return@suspendCancellableCoroutine
                }

                val inputImage = InputImage.fromBitmap(bitmap, 0)
                segmenter.process(inputImage)
                    .addOnSuccessListener { mask ->
                        val result = runCatching {
                            val mw = mask.width
                            val mh = mask.height
                            val buf = mask.buffer
                            buf.rewind()
                            val raw = FloatArray(mw * mh)
                            for (i in raw.indices) {
                                raw[i] = buf.float.coerceIn(0f, 1f)
                            }
                            if (mw == bitmap.width && mh == bitmap.height) {
                                raw
                            } else {
                                bilinearResizeMask(raw, mw, mh, bitmap.width, bitmap.height)
                            }
                        }.getOrNull()
                        runCatching { segmenter.close() }
                        if (cont.isActive) cont.resume(result)
                    }
                    .addOnFailureListener {
                        runCatching { segmenter.close() }
                        if (cont.isActive) cont.resume(null)
                    }

                cont.invokeOnCancellation {
                    runCatching { segmenter.close() }
                }
            }
        }
    }

    /**
     * Fast, zero-dependency fallback foreground subject extractor using border background
     * color modeling + portrait oval saliency + soft feathering.
     */
    internal fun buildSmartFallbackMask(bitmap: Bitmap): FloatArray {
        val w = bitmap.width
        val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        // Sample border pixels (top, left, right margins) to estimate background color distribution
        var bgR = 0.0
        var bgG = 0.0
        var bgB = 0.0
        var count = 0
        val step = max(1, min(w, h) / 48)
        for (x in 0 until w step step) {
            for (y in listOf(0, min(h - 1, 2), max(0, h - 1))) {
                val p = pixels[y * w + x]
                bgR += Color.red(p)
                bgG += Color.green(p)
                bgB += Color.blue(p)
                count++
            }
        }
        for (y in 0 until h step step) {
            for (x in listOf(0, max(0, w - 1))) {
                val p = pixels[y * w + x]
                bgR += Color.red(p)
                bgG += Color.green(p)
                bgB += Color.blue(p)
                count++
            }
        }
        val meanR = (bgR / count.coerceAtLeast(1)).toFloat()
        val meanG = (bgG / count.coerceAtLeast(1)).toFloat()
        val meanB = (bgB / count.coerceAtLeast(1)).toFloat()

        // Measure background variance so solid studios get crisp threshold while complex scenes lean on portrait prior
        var varAccum = 0.0
        for (x in 0 until w step step) {
            val p = pixels[x]
            val d = colorDist(Color.red(p).toFloat(), Color.green(p).toFloat(), Color.blue(p).toFloat(), meanR, meanG, meanB)
            varAccum += d
        }
        val avgBorderDist = (varAccum / (w / step).coerceAtLeast(1)).toFloat()
        val colorThreshold = (avgBorderDist * 1.45f + 26f).coerceIn(32f, 95f)

        val mask = FloatArray(w * h)
        val cx = w * 0.50f
        val cy = h * 0.52f
        val rx = w * 0.36f
        val ry = h * 0.44f

        for (y in 0 until h) {
            val ny = (y - cy) / ry.coerceAtLeast(1f)
            val rowOff = y * w
            for (x in 0 until w) {
                val nx = (x - cx) / rx.coerceAtLeast(1f)
                val radial = hypot(nx.toDouble(), ny.toDouble()).toFloat()
                // Portrait-biased spatial prior (strong in center/lower torso, fades near corners)
                val spatialPrior = (1.18f - radial).coerceIn(0f, 1f)

                val p = pixels[rowOff + x]
                val r = Color.red(p).toFloat()
                val g = Color.green(p).toFloat()
                val b = Color.blue(p).toFloat()
                val distFromBg = colorDist(r, g, b, meanR, meanG, meanB)
                val chromaScore = ((distFromBg - colorThreshold * 0.55f) / colorThreshold).coerceIn(0f, 1f)

                val combined = (chromaScore * 0.62f + spatialPrior * 0.56f).coerceIn(0f, 1f)
                // Smooth ramp around 0.48 threshold for feathered anti-aliased edge
                mask[rowOff + x] = ((combined - 0.38f) / 0.28f).coerceIn(0f, 1f)
            }
        }

        // Single fast 3x3 box-blur pass to feather jagged silhouette edges
        return smoothMask3x3(mask, w, h)
    }

    private fun applyAlphaMaskToBitmap(
        source: Bitmap,
        mask: FloatArray,
        threshold: Float = 0.50f,
        edgeFeather: Float = 0.25f,
    ): Bitmap {
        val w = source.width
        val h = source.height
        val srcPixels = IntArray(w * h)
        source.getPixels(srcPixels, 0, w, 0, 0, w, h)
        val outPixels = IntArray(w * h)

        val rampHalf = (0.04f + edgeFeather.coerceIn(0f, 1f) * 0.26f)
        val low = (threshold - rampHalf).coerceIn(0.02f, 0.90f)
        val span = (rampHalf * 2f).coerceAtLeast(0.06f)

        for (i in srcPixels.indices) {
            val conf = mask[i].coerceIn(0f, 1f)
            val alphaFrac = ((conf - low) / span).coerceIn(0f, 1f)
            val origAlpha = Color.alpha(srcPixels[i])
            val finalAlpha = (origAlpha * alphaFrac).roundToInt().coerceIn(0, 255)
            outPixels[i] = if (finalAlpha <= 3) {
                Color.TRANSPARENT
            } else {
                (finalAlpha shl 24) or (srcPixels[i] and 0x00FFFFFF)
            }
        }

        return Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
    }

    private fun smoothMask3x3(mask: FloatArray, w: Int, h: Int): FloatArray {
        val out = FloatArray(w * h)
        for (y in 0 until h) {
            val y0 = (y - 1).coerceAtLeast(0)
            val y1 = (y + 1).coerceAtMost(h - 1)
            for (x in 0 until w) {
                val x0 = (x - 1).coerceAtLeast(0)
                val x1 = (x + 1).coerceAtMost(w - 1)
                var sum = 0f
                for (yy in y0..y1) {
                    val row = yy * w
                    for (xx in x0..x1) {
                        sum += mask[row + xx]
                    }
                }
                out[y * w + x] = sum / 9f
            }
        }
        return out
    }

    private fun bilinearResizeMask(
        src: FloatArray,
        srcW: Int,
        srcH: Int,
        dstW: Int,
        dstH: Int,
    ): FloatArray {
        val dst = FloatArray(dstW * dstH)
        val xRatio = (srcW - 1).coerceAtLeast(1).toFloat() / (dstW - 1).coerceAtLeast(1).toFloat()
        val yRatio = (srcH - 1).coerceAtLeast(1).toFloat() / (dstH - 1).coerceAtLeast(1).toFloat()
        for (y in 0 until dstH) {
            val sy = y * yRatio
            val y0 = sy.toInt().coerceIn(0, srcH - 1)
            val y1 = (y0 + 1).coerceIn(0, srcH - 1)
            val wy = sy - y0
            for (x in 0 until dstW) {
                val sx = x * xRatio
                val x0 = sx.toInt().coerceIn(0, srcW - 1)
                val x1 = (x0 + 1).coerceIn(0, srcW - 1)
                val wx = sx - x0
                val top = src[y0 * srcW + x0] * (1f - wx) + src[y0 * srcW + x1] * wx
                val bot = src[y1 * srcW + x0] * (1f - wx) + src[y1 * srcW + x1] * wx
                dst[y * dstW + x] = top * (1f - wy) + bot * wy
            }
        }
        return dst
    }

    private fun computeMaskCoverage(mask: FloatArray): Float {
        if (mask.isEmpty()) return 0f
        var fg = 0
        for (v in mask) {
            if (v >= 0.5f) fg++
        }
        return fg.toFloat() / mask.size.toFloat()
    }

    private fun colorDist(r1: Float, g1: Float, b1: Float, r2: Float, g2: Float, b2: Float): Float {
        val dr = r1 - r2
        val dg = g1 - g2
        val db = b1 - b2
        return sqrt((0.30f * dr * dr + 0.59f * dg * dg + 0.11f * db * db).toDouble()).toFloat()
    }

    private fun scaleDownSafely(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) {
            return if (source.config == Bitmap.Config.ARGB_8888) source
            else source.copy(Bitmap.Config.ARGB_8888, false)
        }
        val scale = maxDim.toFloat() / max(w, h).toFloat()
        val nw = (w * scale).roundToInt().coerceAtLeast(32)
        val nh = (h * scale).roundToInt().coerceAtLeast(32)
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }
}
