package com.example.threed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.util.Base64
import com.example.data.local.TimelineTrackItemEntity
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Decoded 3D triangle mesh extracted from a .glb or .gltf file, normalized to fit on stage.
 */
data class ParsedGltfMesh(
    val sourceUri: String,
    val vertices: List<Vec3>,
    val indices: IntArray,
    val triangleCount: Int,
)

/**
 * Zero-crash binary .GLB and JSON .GLTF 2.0 parser with LRU caching and safe fallback.
 */
object GltfMeshLoader {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942  // "BIN\0"
    private const val MAX_RENDER_TRIANGLES = 900

    private val cacheLock = Any()
    private val meshCache = LinkedHashMap<String, ParsedGltfMesh?>(8, 0.75f, true)

    fun copyImportedModelToAppStorage(
        context: Context,
        projectId: Long,
        sourceUri: Uri,
        displayName: String,
    ): Pair<String, String>? {
        return runCatching {
            val dir = File(context.filesDir, "threed_models/project_$projectId").apply { mkdirs() }
            val safeName = displayName
                .ifBlank { "model.glb" }
                .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val finalName = if (safeName.endsWith(".glb", true) || safeName.endsWith(".gltf", true)) {
                safeName
            } else {
                "$safeName.glb"
            }
            val dest = File(dir, "${System.currentTimeMillis()}_$finalName")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            if (!dest.exists() || dest.length() == 0L) return null
            Uri.fromFile(dest).toString() to finalName
        }.getOrNull()
    }

    fun loadOrNull(context: Context?, uriString: String): ParsedGltfMesh? {
        if (uriString.isBlank()) return null
        synchronized(cacheLock) {
            if (meshCache.containsKey(uriString)) {
                return meshCache[uriString]
            }
        }
        val parsed = runCatching {
            val bytes = readBytesSafely(context, uriString) ?: return@runCatching null
            parseGltfOrGlb(uriString, bytes)
        }.getOrNull()

        synchronized(cacheLock) {
            if (meshCache.size >= 12) {
                val oldest = meshCache.keys.firstOrNull()
                if (oldest != null) meshCache.remove(oldest)
            }
            meshCache[uriString] = parsed
        }
        return parsed
    }

    fun parseGltfOrGlb(sourceUri: String, bytes: ByteArray): ParsedGltfMesh? {
        if (bytes.size < 12) return null
        val header = ByteBuffer.wrap(bytes, 0, 12).order(ByteOrder.LITTLE_ENDIAN)
        val magic = header.int
        return if (magic == GLB_MAGIC) {
            parseGlbBytes(sourceUri, bytes)
        } else {
            parseGltfJsonBytes(sourceUri, bytes)
        }
    }

    private fun parseGlbBytes(sourceUri: String, bytes: ByteArray): ParsedGltfMesh? {
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        if (buf.capacity() < 20) return null
        buf.position(12)
        var jsonText: String? = null
        var binData: ByteArray? = null

        while (buf.remaining() >= 8) {
            val chunkLength = buf.int
            val chunkType = buf.int
            if (chunkLength <= 0 || chunkLength > buf.remaining()) break
            val chunkBytes = ByteArray(chunkLength)
            buf.get(chunkBytes)
            when (chunkType) {
                CHUNK_JSON -> jsonText = String(chunkBytes, Charsets.UTF_8).trim()
                CHUNK_BIN -> binData = chunkBytes
            }
        }
        if (jsonText.isNullOrBlank() || binData == null) return null
        return decodeMeshFromGltfJson(sourceUri, JSONObject(jsonText), binData)
    }

    private fun parseGltfJsonBytes(sourceUri: String, bytes: ByteArray): ParsedGltfMesh? {
        val text = String(bytes, Charsets.UTF_8).trim()
        if (!text.startsWith("{")) return null
        val root = JSONObject(text)
        val buffers = root.optJSONArray("buffers") ?: return null
        val firstBuf = buffers.optJSONObject(0) ?: return null
        val uri = firstBuf.optString("uri", "")
        val binData = if (uri.startsWith("data:") && uri.contains("base64,")) {
            val b64 = uri.substringAfter("base64,")
            Base64.decode(b64, Base64.DEFAULT)
        } else {
            null
        } ?: return null
        return decodeMeshFromGltfJson(sourceUri, root, binData)
    }

    private fun decodeMeshFromGltfJson(
        sourceUri: String,
        root: JSONObject,
        binData: ByteArray,
    ): ParsedGltfMesh? {
        val meshes = root.optJSONArray("meshes") ?: return null
        val accessors = root.optJSONArray("accessors") ?: return null
        val bufferViews = root.optJSONArray("bufferViews") ?: return null
        if (meshes.length() == 0) return null

        val firstMesh = meshes.optJSONObject(0) ?: return null
        val primitives = firstMesh.optJSONArray("primitives") ?: return null
        val prim = primitives.optJSONObject(0) ?: return null
        val attrs = prim.optJSONObject("attributes") ?: return null
        val posAccessorIdx = attrs.optInt("POSITION", -1)
        if (posAccessorIdx !in 0 until accessors.length()) return null

        val posAccessor = accessors.getJSONObject(posAccessorIdx)
        val posBvIdx = posAccessor.optInt("bufferView", -1)
        if (posBvIdx !in 0 until bufferViews.length()) return null
        val posBv = bufferViews.getJSONObject(posBvIdx)
        val posCount = posAccessor.optInt("count", 0)
        if (posCount < 3) return null

        val posOffset = posBv.optInt("byteOffset", 0) + posAccessor.optInt("byteOffset", 0)
        val posStride = posBv.optInt("byteStride", 12).coerceAtLeast(12)
        val bb = ByteBuffer.wrap(binData).order(ByteOrder.LITTLE_ENDIAN)

        val rawVerts = ArrayList<Vec3>(posCount)
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var minZ = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        var maxZ = -Float.MAX_VALUE

        for (i in 0 until posCount) {
            val base = posOffset + i * posStride
            if (base + 12 > binData.size) break
            val x = bb.getFloat(base)
            val y = bb.getFloat(base + 4)
            val z = bb.getFloat(base + 8)
            if (!x.isFinite() || !y.isFinite() || !z.isFinite()) continue
            rawVerts.add(Vec3(x, y, z))
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (z < minZ) minZ = z
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
            if (z > maxZ) maxZ = z
        }
        if (rawVerts.size < 3) return null

        // Normalize model so its feet sit at y = 0 and height fits nicely within ~1.8 stage units
        val cx = (minX + maxX) * 0.5f
        val cz = (minZ + maxZ) * 0.5f
        val maxSpan = max(maxX - minX, max(maxY - minY, maxZ - minZ)).coerceAtLeast(1e-4f)
        val normScale = 1.85f / maxSpan
        val normalizedVerts = rawVerts.map { v ->
            Vec3(
                x = (v.x - cx) * normScale,
                y = (v.y - minY) * normScale,
                z = (v.z - cz) * normScale,
            )
        }

        // Read triangle indices (or synthesize sequential triplets if non-indexed)
        val rawIndices: IntArray = if (prim.has("indices")) {
            val idxAccIndex = prim.optInt("indices", -1)
            if (idxAccIndex !in 0 until accessors.length()) return null
            val idxAcc = accessors.getJSONObject(idxAccIndex)
            val idxBvIndex = idxAcc.optInt("bufferView", -1)
            if (idxBvIndex !in 0 until bufferViews.length()) return null
            val idxBv = bufferViews.getJSONObject(idxBvIndex)
            val idxCount = idxAcc.optInt("count", 0)
            val compType = idxAcc.optInt("componentType", 5123) // 5121=u8, 5123=u16, 5125=u32
            val idxOffset = idxBv.optInt("byteOffset", 0) + idxAcc.optInt("byteOffset", 0)
            val out = IntArray(idxCount)
            for (i in 0 until idxCount) {
                out[i] = when (compType) {
                    5121 -> {
                        val p = idxOffset + i
                        if (p < binData.size) binData[p].toInt() and 0xFF else 0
                    }
                    5123 -> {
                        val p = idxOffset + i * 2
                        if (p + 2 <= binData.size) bb.getShort(p).toInt() and 0xFFFF else 0
                    }
                    5125 -> {
                        val p = idxOffset + i * 4
                        if (p + 4 <= binData.size) bb.getInt(p) else 0
                    }
                    else -> 0
                }
            }
            out
        } else {
            IntArray(normalizedVerts.size) { it }
        }

        val totalTris = rawIndices.size / 3
        if (totalTris <= 0) return null
        val strideTri = max(1, (totalTris + MAX_RENDER_TRIANGLES - 1) / MAX_RENDER_TRIANGLES)
        val decimated = ArrayList<Int>(min(totalTris, MAX_RENDER_TRIANGLES) * 3)
        var tri = 0
        while (tri < totalTris) {
            val i0 = rawIndices[tri * 3]
            val i1 = rawIndices[tri * 3 + 1]
            val i2 = rawIndices[tri * 3 + 2]
            if (i0 in normalizedVerts.indices && i1 in normalizedVerts.indices && i2 in normalizedVerts.indices) {
                decimated.add(i0)
                decimated.add(i1)
                decimated.add(i2)
            }
            tri += strideTri
        }
        if (decimated.size < 3) return null
        return ParsedGltfMesh(
            sourceUri = sourceUri,
            vertices = normalizedVerts,
            indices = decimated.toIntArray(),
            triangleCount = decimated.size / 3,
        )
    }

    private fun readBytesSafely(context: Context?, uriString: String): ByteArray? {
        val uri = Uri.parse(uriString)
        if (uri.scheme == "file" && uri.path != null) {
            val f = File(uri.path!!)
            if (f.exists() && f.isFile && f.length() in 1L..24_000_000L) {
                return f.readBytes()
            }
        }
        if (context != null) {
            return context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }
        return null
    }
}

private data class ProjectedTri(
    val x0: Float,
    val y0: Float,
    val x1: Float,
    val y1: Float,
    val x2: Float,
    val y2: Float,
    val depth: Float,
    val shadedColor: Int,
    val edgeColor: Int,
    val edgeWidth: Float = 1f,
)

private data class CameraBasis(
    val eye: Vec3,
    val right: Vec3,
    val up: Vec3,
    val forward: Vec3,
    val focalLength: Float,
    val cx: Float,
    val cy: Float,
    val isOrthographic: Boolean = false,
    val orthoScale: Float = 120f,
) {
    fun project(world: Vec3): Vec3? {
        val rel = world - eye
        val cz = rel.dot(forward)
        if (cz <= 0.18f) return null
        val vx = rel.dot(right)
        val vy = rel.dot(up)
        return if (isOrthographic) {
            val sx = cx + vx * orthoScale
            val sy = cy - vy * orthoScale
            Vec3(sx, sy, cz)
        } else {
            val sx = cx + (vx / cz) * focalLength
            val sy = cy - (vy / cz) * focalLength
            Vec3(sx, sy, cz)
        }
    }
}

/**
 * Pure-Kotlin real 3D perspective & orthographic renderer shared by:
 * - ThreeDStudioScreen (interactive 3D Cartoon Studio viewport)
 * - VideoPreviewStage (live timeline preview)
 * - VideoRenderer (Media3 MP4 export frames)
 */
object ThreeDRenderer {

    @Volatile
    var lastRenderedTriangleCount: Int = 0
        private set

    private val bgCacheLock = Any()
    private val bgBitmapCache = LinkedHashMap<String, Bitmap?>(4, 0.75f, true)

    fun copyCustomBackgroundToAppStorage(
        context: Context,
        projectId: Long,
        sourceUri: Uri,
    ): String? {
        return runCatching {
            val dir = File(context.filesDir, "threed_backgrounds/project_$projectId").apply { mkdirs() }
            val dest = File(dir, "bg_${System.currentTimeMillis()}.jpg")
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(dest).use { output -> input.copyTo(output) }
            } ?: return null
            if (!dest.exists() || dest.length() == 0L) return null
            Uri.fromFile(dest).toString()
        }.getOrNull()
    }

    private fun loadBackgroundBitmapOrNull(context: Context?, uriString: String): Bitmap? {
        if (uriString.isBlank()) return null
        synchronized(bgCacheLock) {
            if (bgBitmapCache.containsKey(uriString)) {
                val cached = bgBitmapCache[uriString]
                if (cached != null && !cached.isRecycled) return cached
            }
        }
        val decoded = runCatching {
            val uri = Uri.parse(uriString)
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            if (uri.scheme == "file" && uri.path != null) {
                BitmapFactory.decodeFile(uri.path!!, opts)
            } else if (context != null) {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            } else {
                null
            }
        }.getOrNull()
        synchronized(bgCacheLock) {
            if (bgBitmapCache.size >= 4) {
                val oldest = bgBitmapCache.keys.firstOrNull()
                if (oldest != null) bgBitmapCache.remove(oldest)
            }
            bgBitmapCache[uriString] = decoded
        }
        return decoded
    }

    fun drawStageBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        lighting: ThreeDLightingPreset,
        environment: ThreeDEnvironmentPreset = ThreeDEnvironmentPreset.STUDIO,
        customBackgroundUri: String = "",
        context: Context? = null,
    ) {
        if (width <= 1f || height <= 1f) return

        // Custom imported background image (Phase 6)
        if (customBackgroundUri.isNotBlank()) {
            val bmp = loadBackgroundBitmapOrNull(context, customBackgroundUri)
            if (bmp != null && !bmp.isRecycled && bmp.width > 0 && bmp.height > 0) {
                val scale = max(width / bmp.width.toFloat(), height / bmp.height.toFloat())
                val dw = bmp.width * scale
                val dh = bmp.height * scale
                val left = (width - dw) * 0.5f
                val top = (height - dh) * 0.5f
                canvas.drawBitmap(
                    bmp,
                    Rect(0, 0, bmp.width, bmp.height),
                    RectF(left, top, left + dw, top + dh),
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG),
                )
                return
            }
        }

        // Pure chroma-key green screen
        if (environment.isGreenScreen) {
            canvas.drawColor(Color.rgb(0, 177, 64))
            return
        }

        // Blend environment sky colors with active lighting preset
        val topCol = if (environment == ThreeDEnvironmentPreset.STUDIO) {
            lighting.skyTopArgb.toInt()
        } else {
            environment.skyTopArgb.toInt()
        }
        val botCol = if (environment == ThreeDEnvironmentPreset.STUDIO) {
            lighting.skyBottomArgb.toInt()
        } else {
            environment.skyBottomArgb.toInt()
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height, topCol, botCol, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Atmospheric radial light bloom matching lighting preset
        val glowX = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> width * 0.78f
            ThreeDLightingPreset.SUNSET -> width * 0.25f
            ThreeDLightingPreset.SPOTLIGHT -> width * 0.50f
            ThreeDLightingPreset.STUDIO -> width * 0.50f
            ThreeDLightingPreset.NIGHT -> width * 0.72f
        }
        val glowY = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> height * 0.18f
            ThreeDLightingPreset.SUNSET -> height * 0.52f
            ThreeDLightingPreset.SPOTLIGHT -> height * 0.14f
            ThreeDLightingPreset.STUDIO -> height * 0.22f
            ThreeDLightingPreset.NIGHT -> height * 0.16f
        }
        val glowColor = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> Color.argb(88, 255, 250, 225)
            ThreeDLightingPreset.SUNSET -> Color.argb(118, 255, 165, 72)
            ThreeDLightingPreset.SPOTLIGHT -> Color.argb(88, 41, 121, 255)
            ThreeDLightingPreset.STUDIO -> Color.argb(82, 0, 229, 255)
            ThreeDLightingPreset.NIGHT -> Color.argb(74, 96, 165, 250)
        }
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                glowX, glowY, max(width, height) * 0.62f,
                intArrayOf(glowColor, Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, glowPaint)
    }

    fun renderStageBackdropPng(
        context: Context,
        projectId: Long,
        lighting: ThreeDLightingPreset,
        width: Int,
        height: Int,
        environment: ThreeDEnvironmentPreset = ThreeDEnvironmentPreset.STUDIO,
        customBackgroundUri: String = "",
    ): File {
        val dir = File(context.filesDir, "threed_scenes/project_$projectId").apply { mkdirs() }
        val file = File(dir, "threed_stage_${environment.id}_${lighting.id}_${width}x${height}.png")
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(360), height.coerceAtLeast(360), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStageBackdrop(
            canvas = canvas,
            width = bmp.width.toFloat(),
            height = bmp.height.toFloat(),
            lighting = lighting,
            environment = environment,
            customBackgroundUri = customBackgroundUri,
            context = context,
        )
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 94, out)
        }
        bmp.recycle()
        return file
    }

    /**
     * Renders a complete multi-object 3D stage with real 3D environment geometry, perspective/orthographic
     * camera keyframes, multi-light Blinn-Phong shading, and depth-sorted characters & objects.
     * Returns true if any imported GLTF/GLB layer fell back to safe placeholder geometry.
     */
    fun drawThreeDScene(
        canvas: Canvas,
        width: Float,
        height: Float,
        layers: List<ThreeDLayerSpec>,
        sceneConfig: ThreeDSceneConfig,
        globalTimeMs: Long,
        context: Context? = null,
        selectedLayerId: String? = null,
        drawBackdrop: Boolean = sceneConfig.showBackdrop,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): Boolean {
        if (width <= 2f || height <= 2f) return false
        val lighting = sceneConfig.lightingPreset
        val lightCfg = sceneConfig.lightingConfig
        val env = sceneConfig.environmentPreset
        val timeSec = globalTimeMs / 1000f

        if (drawBackdrop) {
            drawStageBackdrop(
                canvas = canvas,
                width = width,
                height = height,
                lighting = lighting,
                environment = env,
                customBackgroundUri = sceneConfig.customBackgroundUri,
                context = context,
            )
            if (!env.isGreenScreen && (sceneConfig.worldConfig.customSkyEnabled || sceneConfig.worldConfig.cloudDensity > 0)) {
                ThreeDPart2VisualEngine.drawCustomSkyAndClouds(
                    canvas = canvas,
                    width = width,
                    height = height,
                    world = sceneConfig.worldConfig,
                    timeSec = timeSec,
                )
            }
        }

        val activeVisibleLayers = layers.filter { it.isVisible && it.isActiveAt(globalTimeMs) }
        val activeCamRig = sceneConfig.multiCamera.activeCamera
        val (shakeX, shakeY) = ThreeDPart2VisualEngine.computeCameraShakeOffsets(activeCamRig, timeSec)

        // Phase 10: Camera Focus target (explicit focus layer > selected layer > first active layer)
        val focusLayer = activeVisibleLayers.firstOrNull { it.layerId == sceneConfig.cameraFocusLayerId }
            ?: activeVisibleLayers.firstOrNull { it.layerId == selectedLayerId }
            ?: activeVisibleLayers.firstOrNull()
        val focusPos = if (focusLayer != null) {
            val localMs = (globalTimeMs - focusLayer.startMs).coerceIn(0L, focusLayer.durationMs.coerceAtLeast(1L))
            val xf = focusLayer.evaluateTransformAt(localMs)
            Vec3(xf.posX + shakeX, xf.posY + 0.9f + shakeY, xf.posZ)
        } else {
            Vec3(shakeX, 0.85f + shakeY, 0f)
        }

        val camera = buildCamera(width, height, sceneConfig, focusPos, globalTimeMs)

        // Collect triangles from Phase 6 3D environment + all active visible 3D layers
        val allProjected = ArrayList<ProjectedTri>(900)
        var usedFallback = false
        val lightDir = lighting.lightDir.normalized()
        val renderCfg = sceneConfig.renderConfig.clamped()
        val proPipe = sceneConfig.proPipeline.clamped()
        val baseMatFx = sceneConfig.materialEffects.clamped()
        val matFx = baseMatFx.copy(
            ambientOcclusionEnabled = baseMatFx.ambientOcclusionEnabled && renderCfg.ambientOcclusionEnabled,
            ambientOcclusionStrength = if (renderCfg.ambientOcclusionEnabled) {
                max(baseMatFx.ambientOcclusionStrength, renderCfg.ambientOcclusionStrength)
            } else {
                0f
            },
        )
        val path = Path()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val baseStrokePx = max(0.8f, min(width, height) * 0.0014f)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = baseStrokePx
            strokeJoin = Paint.Join.ROUND
        }

        fun projectAndPush(
            wa: Vec3,
            wb: Vec3,
            wc: Vec3,
            tri: Tri3D,
            edgeColor: Int,
            edgeWidth: Float = baseStrokePx,
            materialType: Cartoon3DMaterialType = Cartoon3DMaterialType.MATTE,
            surfaceAlpha: Float = 1.0f,
            applyStylizedEffects: Boolean = true,
            depthBias: Float = 0f,
        ) {
            val p0 = camera.project(wa) ?: return
            val p1 = camera.project(wb) ?: return
            val p2 = camera.project(wc) ?: return
            val cross2D = (p1.x - p0.x) * (p2.y - p0.y) - (p1.y - p0.y) * (p2.x - p0.x)
            if (abs(cross2D) < 0.25f) return

            val centroid = (wa + wb + wc) * (1f / 3f)
            val rawNormal = (wb - wa).cross(wc - wa).normalized()
            val viewDir = (camera.eye - centroid).normalized()
            val normal = if (rawNormal.dot(viewDir) < 0f) rawNormal * -1f else rawNormal

            val shaded = if (env.isGreenScreen && tri.baseColor == Color.rgb(0, 177, 64)) {
                tri.baseColor
            } else {
                shadeFace(
                    baseColor = tri.baseColor,
                    worldCenter = centroid,
                    normal = normal,
                    viewDir = viewDir,
                    lightDir = lightDir,
                    lighting = lighting,
                    lightCfg = lightCfg,
                    env = env,
                    metallic = tri.metallic,
                    emissive = tri.emissive,
                    roughness = tri.roughness,
                    materialType = materialType,
                    matFx = matFx,
                    surfaceAlpha = surfaceAlpha,
                    applyStylizedEffects = applyStylizedEffects,
                )
            }
            val avgDepth = (p0.z + p1.z + p2.z) * (1f / 3f) + depthBias
            allProjected.add(ProjectedTri(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, avgDepth, shaded, edgeColor, edgeWidth))
        }

        val shadeMode = sceneConfig.viewportShadingMode
        val isWireframe = shadeMode == ThreeDViewportShadingMode.WIREFRAME
        val isSolidClay = shadeMode == ThreeDViewportShadingMode.SOLID

        // Phase 6: Project real 3D environment geometry when backdrop is shown (or non-studio/green-screen)
        if (drawBackdrop || env != ThreeDEnvironmentPreset.STUDIO) {
            val envTris = ThreeDEnvironmentAndObjectBuilder.buildEnvironmentTriangles(env, timeSec)
            val envEdge = when {
                env.isGreenScreen -> Color.TRANSPARENT
                isWireframe -> Color.argb(135, 0, 229, 255)
                else -> Color.argb(24, 10, 16, 30)
            }
            envTris.forEach { tri ->
                projectAndPush(
                    wa = tri.a,
                    wb = tri.b,
                    wc = tri.c,
                    tri = tri,
                    edgeColor = envEdge,
                    edgeWidth = if (isWireframe) baseStrokePx * 0.95f else baseStrokePx * 0.75f,
                    materialType = Cartoon3DMaterialType.MATTE,
                    surfaceAlpha = if (isWireframe) 0.10f else 1.0f,
                    applyStylizedEffects = false,
                    depthBias = 0.04f,
                )
            }
        }

        // Part 2: World Builder procedural 3D terrain, mountains, water, trees, grass, buildings & roads
        if (!env.isGreenScreen && sceneConfig.worldConfig.hasWorldElements) {
            val worldTris = ThreeDPart2VisualEngine.buildWorldTriangles(sceneConfig.worldConfig, timeSec)
            val worldEdge = if (isWireframe) Color.argb(135, 0, 229, 255) else Color.argb(26, 10, 16, 30)
            worldTris.forEach { tri ->
                projectAndPush(
                    wa = tri.a,
                    wb = tri.b,
                    wc = tri.c,
                    tri = tri,
                    edgeColor = worldEdge,
                    edgeWidth = baseStrokePx * 0.75f,
                    materialType = Cartoon3DMaterialType.MATTE,
                    surfaceAlpha = if (isWireframe) 0.12f else 1.0f,
                    applyStylizedEffects = false,
                    depthBias = 0.03f,
                )
            }
        }

        // Draw perspective 3D ground grid on top of backdrop (skip on Green Screen)
        if (sceneConfig.showStageGrid && !env.isGreenScreen) {
            drawPerspectiveStageGrid(canvas, camera, lighting)
        }

        val layerLookup = activeVisibleLayers.associateBy { it.layerId }

        activeVisibleLayers.sortedBy { it.zOrder }.forEach { layer ->
            val localMs = (globalTimeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))
            val rawXf = layer.evaluateTransformAt(localMs)
            val parentXf = layer.hierarchyMeta.parentLayerId?.let { pid ->
                layerLookup[pid]?.let { pLayer ->
                    val pLocal = (globalTimeMs - pLayer.startMs).coerceIn(0L, pLayer.durationMs.coerceAtLeast(1L))
                    pLayer.evaluateTransformAt(pLocal)
                }
            }
            val inheritedXf = if (parentXf != null) {
                rawXf.copy(
                    posX = rawXf.posX + parentXf.posX,
                    posY = rawXf.posY + parentXf.posY,
                    posZ = rawXf.posZ + parentXf.posZ,
                    rotY = rawXf.rotY + parentXf.rotY,
                )
            } else {
                rawXf
            }
            val xf = ThreeDPart2VisualEngine.applyPhysicsAndClothToTransform(
                baseXf = inheritedXf,
                vfx = sceneConfig.vfxPhysics,
                animCfg = sceneConfig.animationEngine,
                timeSec = timeSec,
            )
            val activeAction = layer.actionAt(localMs)

            // Phase 11, 12 & Part 3: Ground contact shadow controlled by shadowsEnabled, renderConfig.shadowsRenderingEnabled, and softShadowsEnabled
            if (lightCfg.shadowsEnabled && renderCfg.shadowsRenderingEnabled && !env.isGreenScreen && !isWireframe) {
                drawGroundShadow(
                    canvas = canvas,
                    camera = camera,
                    xf = xf,
                    lighting = lighting,
                    shadowOpacity = lightCfg.shadowOpacity,
                    softShadows = matFx.softShadowsEnabled,
                )
            }

            val (rawTris, fellBack) = buildModelTriangles(
                layer = layer,
                action = activeAction,
                timeSec = timeSec,
                globalTimeMs = globalTimeMs,
                context = context,
                audioItems = audioItems,
            )
            if (fellBack) usedFallback = true
            val tris = ThreeDPart2VisualEngine.applySurfaceMaterialToTriangles(
                tris = rawTris,
                surface = layer.surfaceMaterial,
                timeSec = timeSec,
            )

            val cosX = cos(xf.rotX * PI / 180.0).toFloat()
            val sinX = sin(xf.rotX * PI / 180.0).toFloat()
            val cosY = cos(xf.rotY * PI / 180.0).toFloat()
            val sinY = sin(xf.rotY * PI / 180.0).toFloat()
            val cosZ = cos(xf.rotZ * PI / 180.0).toFloat()
            val sinZ = sin(xf.rotZ * PI / 180.0).toFloat()

            fun toWorld(v: Vec3): Vec3 {
                val x = v.x * xf.scaleX
                val y = v.y * xf.scaleY
                val z = v.z * xf.scaleZ
                val y1 = y * cosX - z * sinX
                val z1 = y * sinX + z * cosX
                val x2 = x * cosY + z1 * sySafe(sinY)
                val z2 = -x * sySafe(sinY) + z1 * cosY
                val x3 = x2 * cosZ - y1 * sinZ
                val y3 = x2 * sinZ + y1 * cosZ
                return Vec3(x3 + xf.posX, y3 + xf.posY, z2 + xf.posZ)
            }

            val layerMaterial = when {
                isSolidClay -> Cartoon3DMaterialType.MATTE
                else -> layer.materialOverride ?: matFx.materialType
            }
            val surfaceOpacityMul = (1f - layer.surfaceMaterial.transparency).coerceIn(0.18f, 1.0f)
            val layerAlpha = when {
                isWireframe -> 0.14f
                isSolidClay -> 1.0f
                layerMaterial == Cartoon3DMaterialType.TRANSPARENT ->
                    (layer.opacity * matFx.transparencyAlpha * surfaceOpacityMul).coerceIn(0.16f, 0.92f)
                else -> (layer.opacity * surfaceOpacityMul).coerceIn(0.16f, 1.0f)
            }

            val edgeColor = when {
                isWireframe -> if (layer.layerId == selectedLayerId) Color.argb(235, 245, 197, 66) else Color.argb(215, 0, 229, 255)
                isSolidClay -> if (layer.layerId == selectedLayerId) Color.argb(92, 245, 197, 66) else Color.argb(26, 15, 23, 42)
                layer.layerId == selectedLayerId -> Color.argb(92, 245, 197, 66)
                matFx.outlineEffectEnabled -> {
                    val oc = matFx.outlineColorArgb.toInt()
                    val outlineAlpha = (145 * layerAlpha).roundToInt().coerceIn(35, 220)
                    Color.argb(outlineAlpha, Color.red(oc), Color.green(oc), Color.blue(oc))
                }
                else -> Color.TRANSPARENT
            }
            val edgeWidth = when {
                isWireframe -> if (layer.layerId == selectedLayerId) baseStrokePx * 1.45f else baseStrokePx * 1.10f
                isSolidClay -> if (layer.layerId == selectedLayerId) baseStrokePx * 1.25f else baseStrokePx * 0.70f
                layer.layerId == selectedLayerId -> baseStrokePx * 1.35f
                matFx.outlineEffectEnabled -> baseStrokePx * matFx.outlineThickness
                else -> 0f
            }

            val worldTris = ArrayList<Tri3D>(tris.size)
            tris.forEach { tri ->
                val effTri = if (isSolidClay) {
                    tri.copy(baseColor = Color.rgb(184, 198, 220), metallic = 0.08f, emissive = 0f, roughness = 0.85f)
                } else {
                    tri
                }
                worldTris.add(
                    effTri.copy(
                        a = toWorld(effTri.a),
                        b = toWorld(effTri.b),
                        c = toWorld(effTri.c),
                    )
                )
            }

            // Part 3: Procedural Geometry Nodes & Node Editor displacement
            val finalWorldTris = ThreeDPart3VisualEngine.applyGeometryNodes(
                worldTris = worldTris,
                pro = proPipe,
                timeSec = timeSec,
            )

            // Part 3: Planar Floor Reflections (disabled on Green Screen & Wireframe)
            if (renderCfg.reflectionEnabled && !env.isGreenScreen && !isWireframe) {
                val reflAlpha = (renderCfg.reflectionStrength * 0.44f * layerAlpha).coerceIn(0.12f, 0.48f)
                val reflTris = ThreeDPart3VisualEngine.buildPlanarReflectionTriangles(finalWorldTris, renderCfg)
                reflTris.forEach { rTri ->
                    projectAndPush(
                        wa = rTri.a,
                        wb = rTri.b,
                        wc = rTri.c,
                        tri = rTri,
                        edgeColor = Color.TRANSPARENT,
                        edgeWidth = 0f,
                        materialType = Cartoon3DMaterialType.GLOSSY,
                        surfaceAlpha = reflAlpha,
                        applyStylizedEffects = false,
                        depthBias = 0.06f,
                    )
                }
            }

            val compAlpha = (layerAlpha * proPipe.sceneCompositingAlphaBlend).coerceIn(0.16f, 1.0f)
            finalWorldTris.forEach { wTri ->
                projectAndPush(
                    wa = wTri.a,
                    wb = wTri.b,
                    wc = wTri.c,
                    tri = wTri,
                    edgeColor = edgeColor,
                    edgeWidth = edgeWidth,
                    materialType = layerMaterial,
                    surfaceAlpha = compAlpha,
                    applyStylizedEffects = !isSolidClay && !isWireframe,
                )
            }
        }

        // Painter's algorithm sort (far-to-near) across unified 3D environment + characters + objects
        allProjected.sortByDescending { it.depth }
        lastRenderedTriangleCount = allProjected.size

        for (i in allProjected.indices) {
            val t = allProjected[i]
            path.reset()
            path.moveTo(t.x0, t.y0)
            path.lineTo(t.x1, t.y1)
            path.lineTo(t.x2, t.y2)
            path.close()
            if (!isWireframe || Color.alpha(t.shadedColor) > 8) {
                fillPaint.color = t.shadedColor
                canvas.drawPath(path, fillPaint)
            }
            if (t.edgeColor != Color.TRANSPARENT && t.edgeWidth > 0.05f) {
                strokePaint.color = t.edgeColor
                strokePaint.strokeWidth = t.edgeWidth
                canvas.drawPath(path, strokePaint)
            }
        }

        // Section 5: Draw 3D Skeleton / Bone / IK-FK overlay above shaded geometry
        activeVisibleLayers.sortedBy { it.zOrder }.forEach { layer ->
            if (layer.rigSpec.hasSkeleton && layer.rigSpec.showBonesOverlay) {
                val localMs = (globalTimeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))
                val xf = layer.evaluateTransformAt(localMs)
                val cosX = cos(xf.rotX * PI / 180.0).toFloat()
                val sinX = sin(xf.rotX * PI / 180.0).toFloat()
                val cosY = cos(xf.rotY * PI / 180.0).toFloat()
                val sinY = sin(xf.rotY * PI / 180.0).toFloat()
                val cosZ = cos(xf.rotZ * PI / 180.0).toFloat()
                val sinZ = sin(xf.rotZ * PI / 180.0).toFloat()
                ThreeDMeshModelingEngine.drawSkeletonOverlay(
                    canvas = canvas,
                    rig = layer.rigSpec,
                    projectWorld = { v ->
                        val sx = v.x * xf.scaleX; val sy = v.y * xf.scaleY; val sz = v.z * xf.scaleZ
                        val y1 = sy * cosX - sz * sinX; val z1 = sy * sinX + sz * cosX
                        val x2 = sx * cosY + z1 * sinY; val z2 = -sx * sinY + z1 * cosY
                        val x3 = x2 * cosZ - y1 * sinZ; val y3 = x2 * sinZ + y1 * cosZ
                        camera.project(Vec3(x3 + xf.posX, y3 + xf.posY, z2 + xf.posZ))
                    },
                )
            }
        }

        // Part 2: Motion Path, Volumetric Lighting, VFX Particle/Weather/Fire/Explosion & Camera DOF overlays
        if (!env.isGreenScreen) {
            val selectedObj = activeVisibleLayers.firstOrNull { it.layerId == selectedLayerId }
            ThreeDPart2VisualEngine.drawMotionPathAndTransformGizmo(
                canvas = canvas,
                selectedLayer = selectedObj,
                animCfg = sceneConfig.animationEngine,
                projectWorld = { v -> camera.project(v) },
            )
            ThreeDPart2VisualEngine.drawVolumetricLighting(
                canvas = canvas,
                width = width,
                height = height,
                advLight = sceneConfig.advancedLighting,
            )
            ThreeDPart2VisualEngine.drawVfxParticlesOverlay(
                canvas = canvas,
                width = width,
                height = height,
                vfx = sceneConfig.vfxPhysics,
                globalTimeMs = globalTimeMs,
            )
            ThreeDPart2VisualEngine.drawCameraDofOverlay(
                canvas = canvas,
                width = width,
                height = height,
                camRig = activeCamRig,
            )
            // Part 3: Motion Blur, Compositor Bloom/Vignette/Chromatic, Color Management & Motion Tracking
            ThreeDPart3VisualEngine.drawPostRenderAndProOverlays(
                canvas = canvas,
                width = width,
                height = height,
                renderCfg = renderCfg,
                pro = proPipe,
                timeSec = timeSec,
            )
        }

        // Section 1: Draw live Blender-style 3D XYZ Orientation Axis Gizmo in Viewport
        if (drawBackdrop && !env.isGreenScreen) {
            ThreeDMeshModelingEngine.drawAxisGizmo3D(
                canvas = canvas,
                width = width,
                height = height,
                right = camera.right,
                up = camera.up,
                forward = camera.forward,
            )
        }

        return usedFallback
    }

    private fun sySafe(v: Float): Float = v

    /**
     * Convenience wrapper for rendering a single 3D timeline layer inside VideoPreviewStage or VideoRenderer.
     */
    fun drawThreeDLayer(
        canvas: Canvas,
        width: Float,
        height: Float,
        spec: ThreeDLayerSpec,
        globalTimeMs: Long,
        context: Context? = null,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ) {
        drawThreeDScene(
            canvas = canvas,
            width = width,
            height = height,
            layers = listOf(spec),
            sceneConfig = spec.sceneConfig,
            globalTimeMs = globalTimeMs,
            context = context,
            selectedLayerId = null,
            drawBackdrop = spec.sceneConfig.showBackdrop,
            audioItems = audioItems,
        )
    }

    /**
     * PART 3: Extracts world-space triangles from all active visible 3D layers (with transforms,
     * surface materials, and Geometry Nodes applied) for real OBJ / STL / GLTF / GLB / FBX exports.
     */
    internal fun extractSceneWorldTriangles(
        layers: List<ThreeDLayerSpec>,
        sceneConfig: ThreeDSceneConfig,
        globalTimeMs: Long,
        context: Context? = null,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): List<Tri3D> {
        val timeSec = globalTimeMs / 1000f
        val proPipe = sceneConfig.proPipeline.clamped()
        val visibleLayers = layers.filter { it.isVisible }
        val targetLayers = visibleLayers.ifEmpty { layers }
        val layerLookup = targetLayers.associateBy { it.layerId }
        val result = ArrayList<Tri3D>(640)

        targetLayers.sortedBy { it.zOrder }.forEach { layer ->
            val localMs = (globalTimeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))
            val rawXf = layer.evaluateTransformAt(localMs)
            val parentXf = layer.hierarchyMeta.parentLayerId?.let { pid ->
                layerLookup[pid]?.let { pLayer ->
                    val pLocal = (globalTimeMs - pLayer.startMs).coerceIn(0L, pLayer.durationMs.coerceAtLeast(1L))
                    pLayer.evaluateTransformAt(pLocal)
                }
            }
            val inheritedXf = if (parentXf != null) {
                rawXf.copy(
                    posX = rawXf.posX + parentXf.posX,
                    posY = rawXf.posY + parentXf.posY,
                    posZ = rawXf.posZ + parentXf.posZ,
                    rotY = rawXf.rotY + parentXf.rotY,
                )
            } else {
                rawXf
            }
            val xf = ThreeDPart2VisualEngine.applyPhysicsAndClothToTransform(
                baseXf = inheritedXf,
                vfx = sceneConfig.vfxPhysics,
                animCfg = sceneConfig.animationEngine,
                timeSec = timeSec,
            )
            val activeAction = layer.actionAt(localMs)
            val (rawTris, _) = buildModelTriangles(
                layer = layer,
                action = activeAction,
                timeSec = timeSec,
                globalTimeMs = globalTimeMs,
                context = context,
                audioItems = audioItems,
            )
            val tris = ThreeDPart2VisualEngine.applySurfaceMaterialToTriangles(
                tris = rawTris,
                surface = layer.surfaceMaterial,
                timeSec = timeSec,
            )
            val cosX = cos(xf.rotX * PI / 180.0).toFloat()
            val sinX = sin(xf.rotX * PI / 180.0).toFloat()
            val cosY = cos(xf.rotY * PI / 180.0).toFloat()
            val sinY = sin(xf.rotY * PI / 180.0).toFloat()
            val cosZ = cos(xf.rotZ * PI / 180.0).toFloat()
            val sinZ = sin(xf.rotZ * PI / 180.0).toFloat()

            fun toWorld(v: Vec3): Vec3 {
                val x = v.x * xf.scaleX
                val y = v.y * xf.scaleY
                val z = v.z * xf.scaleZ
                val y1 = y * cosX - z * sinX
                val z1 = y * sinX + z * cosX
                val x2 = x * cosY + z1 * sinY
                val z2 = -x * sinY + z1 * cosY
                val x3 = x2 * cosZ - y1 * sinZ
                val y3 = x2 * sinZ + y1 * cosZ
                return Vec3(x3 + xf.posX, y3 + xf.posY, z2 + xf.posZ)
            }

            val layerWorld = tris.map { tri ->
                tri.copy(a = toWorld(tri.a), b = toWorld(tri.b), c = toWorld(tri.c))
            }
            result.addAll(ThreeDPart3VisualEngine.applyGeometryNodes(layerWorld, proPipe, timeSec))
        }

        if (result.isEmpty()) {
            // Ensure exported 3D mesh files always contain valid geometry even on an empty stage
            val fallbackCube = ThreeDLayerSpec(
                layerId = "fallback_export_cube",
                modelPreset = ThreeDModelPreset.OBJECT_3D,
                objectType = ThreeDObjectType.CUBE,
                primaryColorArgb = 0xFF2979FFL,
                accentColorArgb = 0xFFF5C542L,
            )
            result.addAll(
                buildModelTriangles(
                    layer = fallbackCube,
                    action = ThreeDActionPreset.IDLE,
                    timeSec = timeSec,
                    globalTimeMs = globalTimeMs,
                    context = context,
                    audioItems = emptyList(),
                ).first
            )
        }
        return result
    }

    /**
     * PHASE 10: Builds Perspective or Orthographic camera basis from active mode,
     * interpolated Camera Keyframes, Pan X/Y, Roll, and Camera Focus target.
     */
    private fun buildCamera(
        width: Float,
        height: Float,
        config: ThreeDSceneConfig,
        focusTarget: Vec3,
        globalTimeMs: Long,
    ): CameraBasis {
        val tSec = globalTimeMs / 1000f
        val evalCam = config.evaluateCameraAt(globalTimeMs)
        val baseCenter = if (config.cameraFocusLayerId != null) {
            focusTarget
        } else {
            Vec3(evalCam.panX, 0.85f + evalCam.panY, 0f)
        }
        val pannedFocus = Vec3(focusTarget.x + evalCam.panX, focusTarget.y + evalCam.panY, focusTarget.z)

        val (yawDeg, pitchDeg, dist, target) = when (config.cameraMode) {
            ThreeDCameraMode.ORBIT, ThreeDCameraMode.PERSPECTIVE, ThreeDCameraMode.FREE -> {
                Quad(evalCam.yawDeg, evalCam.pitchDeg, evalCam.zoomDistance, baseCenter)
            }
            ThreeDCameraMode.ORTHOGRAPHIC -> {
                Quad(evalCam.yawDeg, evalCam.pitchDeg, evalCam.zoomDistance, baseCenter)
            }
            ThreeDCameraMode.FRONT -> {
                Quad(0f, 4f, evalCam.zoomDistance, baseCenter)
            }
            ThreeDCameraMode.BACK -> {
                Quad(180f, 6f, evalCam.zoomDistance, baseCenter)
            }
            ThreeDCameraMode.SIDE -> {
                Quad(90f, 6f, evalCam.zoomDistance, baseCenter)
            }
            ThreeDCameraMode.TOP -> {
                Quad(evalCam.yawDeg, 80f, evalCam.zoomDistance.coerceAtLeast(4.5f), baseCenter)
            }
            ThreeDCameraMode.ZOOM -> {
                val dolly = evalCam.zoomDistance - sin(tSec * 1.15f) * 1.15f
                Quad(evalCam.yawDeg + sin(tSec * 0.5f) * 8f, evalCam.pitchDeg, dolly.coerceIn(2.0f, 14.0f), pannedFocus)
            }
            ThreeDCameraMode.FOLLOW -> {
                Quad(evalCam.yawDeg, evalCam.pitchDeg, evalCam.zoomDistance.coerceAtMost(7.5f), pannedFocus)
            }
            ThreeDCameraMode.CINEMATIC -> {
                val arcYaw = evalCam.yawDeg + sin(tSec * 0.55f) * 34f
                val cranePitch = (evalCam.pitchDeg + cos(tSec * 0.42f) * 10f).coerceIn(-12f, 52f)
                val dolly = (evalCam.zoomDistance - sin(tSec * 0.65f) * 0.9f).coerceIn(2.4f, 12.0f)
                Quad(arcYaw, cranePitch, dolly, pannedFocus)
            }
        }

        val yawRad = yawDeg * PI / 180.0
        val pitchRad = pitchDeg.coerceIn(-25f, 82f) * PI / 180.0
        val horiz = cos(pitchRad).toFloat() * dist
        val eye = Vec3(
            x = target.x + sin(yawRad).toFloat() * horiz,
            y = target.y + sin(pitchRad).toFloat() * dist,
            z = target.z + cos(yawRad).toFloat() * horiz,
        )
        val forward = (target - eye).normalized()
        val worldUp = if (abs(forward.y) > 0.985f) Vec3(0f, 0f, -1f) else Vec3(0f, 1f, 0f)
        val baseRight = forward.cross(worldUp).normalized()
        val baseUp = baseRight.cross(forward).normalized()

        // Apply Camera Roll around forward axis
        val rollRad = evalCam.rollDeg * PI / 180.0
        val cosR = cos(rollRad).toFloat()
        val sinR = sin(rollRad).toFloat()
        val right = (baseRight * cosR + baseUp * sinR).normalized()
        val up = (baseUp * cosR - baseRight * sinR).normalized()

        val focalMm = config.proPipeline.cameraFocalLengthMm.coerceIn(16f, 135f)
        val fovDeg = (48.0 * (35.0 / focalMm.toDouble())).coerceIn(18.0, 82.0)
        val fovRad = fovDeg * PI / 180.0
        val focal = (min(width, height) * 0.5f) / tan(fovRad * 0.5).toFloat()
        val isOrtho = config.cameraMode == ThreeDCameraMode.ORTHOGRAPHIC
        val orthoScale = (min(width, height) * 0.92f) / dist.coerceAtLeast(1.8f)

        return CameraBasis(
            eye = eye,
            right = right,
            up = up,
            forward = forward,
            focalLength = focal,
            cx = width * 0.5f,
            cy = height * 0.54f,
            isOrthographic = isOrtho,
            orthoScale = orthoScale,
        )
    }

    private data class Quad(val a: Float, val b: Float, val c: Float, val d: Vec3)

    private fun drawPerspectiveStageGrid(
        canvas: Canvas,
        camera: CameraBasis,
        lighting: ThreeDLightingPreset,
    ) {
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = lighting.gridColorArgb.toInt()
            strokeWidth = 1.4f
        }
        val axisPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = 2.2f }
        val extent = 4
        for (i in -extent..extent) {
            val f = i.toFloat()
            val p1 = camera.project(Vec3(f, 0f, -extent.toFloat()))
            val p2 = camera.project(Vec3(f, 0f, extent.toFloat()))
            if (p1 != null && p2 != null) {
                val paint = if (i == 0) axisPaint.apply { color = Color.argb(145, 41, 121, 255) } else gridPaint
                canvas.drawLine(p1.x, p1.y, p2.x, p2.y, paint)
            }
            val p3 = camera.project(Vec3(-extent.toFloat(), 0f, f))
            val p4 = camera.project(Vec3(extent.toFloat(), 0f, f))
            if (p3 != null && p4 != null) {
                val paint = if (i == 0) axisPaint.apply { color = Color.argb(145, 245, 197, 66) } else gridPaint
                canvas.drawLine(p3.x, p3.y, p4.x, p4.y, paint)
            }
        }
    }

    private fun drawGroundShadow(
        canvas: Canvas,
        camera: CameraBasis,
        xf: ThreeDTransform,
        lighting: ThreeDLightingPreset,
        shadowOpacity: Float = 0.55f,
        softShadows: Boolean = true,
    ) {
        val center = camera.project(Vec3(xf.posX, 0.01f, xf.posZ)) ?: return
        val edge = camera.project(Vec3(xf.posX + 0.65f * xf.scaleX, 0.01f, xf.posZ)) ?: return
        val baseRx = abs(edge.x - center.x).coerceIn(14f, 180f)
        val rx = if (softShadows) baseRx * 1.24f else baseRx * 0.92f
        val ry = (rx * 0.36f).coerceAtLeast(6f)
        val baseAlpha = when (lighting) {
            ThreeDLightingPreset.SPOTLIGHT -> 165f
            ThreeDLightingPreset.SUNSET -> 140f
            ThreeDLightingPreset.DAYLIGHT -> 120f
            ThreeDLightingPreset.STUDIO -> 132f
            ThreeDLightingPreset.NIGHT -> 185f
        }
        val shadowAlpha = (baseAlpha * shadowOpacity.coerceIn(0f, 1f)).roundToInt().coerceIn(0, 220)
        if (shadowAlpha <= 2) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (softShadows) {
                shader = RadialGradient(
                    0f, 0f, rx,
                    intArrayOf(
                        Color.argb(shadowAlpha, 4, 8, 18),
                        Color.argb((shadowAlpha * 0.52f).roundToInt(), 4, 8, 18),
                        Color.TRANSPARENT,
                    ),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                color = Color.argb((shadowAlpha * 0.85f).roundToInt().coerceIn(0, 220), 4, 8, 18)
            }
        }
        canvas.save()
        canvas.translate(center.x, center.y)
        canvas.scale(1f, ry / rx)
        canvas.drawCircle(0f, 0f, rx, paint)
        canvas.restore()
    }

    /**
     * PHASE 11 & 12: Multi-Light 3D Shader with Matte/Glossy/Metallic/Transparent materials,
     * Toon Shading bands, Cartoon Shader stylization, and Ambient Occlusion.
     */
    private fun shadeFace(
        baseColor: Int,
        worldCenter: Vec3,
        normal: Vec3,
        viewDir: Vec3,
        lightDir: Vec3,
        lighting: ThreeDLightingPreset,
        lightCfg: ThreeDLightingConfig,
        env: ThreeDEnvironmentPreset,
        metallic: Float,
        emissive: Float,
        roughness: Float = 0.45f,
        materialType: Cartoon3DMaterialType = Cartoon3DMaterialType.MATTE,
        matFx: Cartoon3DMaterialEffectsConfig = Cartoon3DMaterialEffectsConfig(),
        surfaceAlpha: Float = 1.0f,
        applyStylizedEffects: Boolean = true,
    ): Int {
        // Blend triangle physical properties with active Phase 12 Material Mode
        val effMetallic = if (applyStylizedEffects) {
            (metallic * 0.35f + materialType.metallicFactor * 0.65f).coerceIn(0f, 1f)
        } else {
            metallic.coerceIn(0f, 1f)
        }
        val effRoughness = if (applyStylizedEffects) {
            (roughness * 0.30f + materialType.roughnessFactor * 0.70f).coerceIn(0.08f, 1.0f)
        } else {
            roughness.coerceIn(0.08f, 1.0f)
        }
        val glossBoost = if (applyStylizedEffects) materialType.glossFactor else 0.25f

        val shininess = 4f + (1f - effRoughness) * 52f
        val specScale = (0.10f + effMetallic * 0.68f + glossBoost * 0.36f) * (1.15f - effRoughness * 0.72f)

        val br = Color.red(baseColor) / 255f
        val bg = Color.green(baseColor) / 255f
        val bb = Color.blue(baseColor) / 255f

        fun quantizeDiffuse(rawNdl: Float): Float {
            val clamped = rawNdl.coerceIn(0f, 1.5f)
            if (!applyStylizedEffects || !matFx.toonShadingEnabled) return clamped
            val bands = matFx.toonBands.coerceIn(2, 5).toFloat()
            val stepped = kotlin.math.floor(clamped.coerceIn(0f, 1f) * bands + 0.35f) / bands
            return stepped.coerceIn(0.12f, 1.0f)
        }

        // Phase 12: Procedural Ambient Occlusion (ground-contact + downward cavity darkening)
        val aoFactor = if (applyStylizedEffects && matFx.ambientOcclusionEnabled && matFx.ambientOcclusionStrength > 0.01f) {
            val groundProx = (1f - (worldCenter.y / 0.55f).coerceIn(0f, 1f)) * 0.42f
            val cavityDown = max(0f, -normal.y) * 0.36f
            val occlusion = ((groundProx + cavityDown) * matFx.ambientOcclusionStrength).coerceIn(0f, 0.58f)
            1f - occlusion
        } else {
            1f
        }

        // 1. Ambient + Environment hemisphere lighting
        val skyInt = env.skyTopArgb.toInt()
        val envR = Color.red(skyInt) / 255f
        val envG = Color.green(skyInt) / 255f
        val envB = Color.blue(skyInt) / 255f
        val hemi = (normal.y * 0.5f + 0.5f).coerceIn(0.2f, 1f) * lightCfg.environmentLightStrength * 0.45f
        var accR = br * (lightCfg.ambientIntensity + envR * hemi) * aoFactor
        var accG = bg * (lightCfg.ambientIntensity + envG * hemi) * aoFactor
        var accB = bb * (lightCfg.ambientIntensity + envB * hemi) * aoFactor

        // Specular tint: Metallic tints reflections with surface albedo; Glossy/Transparent reflect crisp white
        val specTintR = 1f - effMetallic * (1f - br)
        val specTintG = 1f - effMetallic * (1f - bg)
        val specTintB = 1f - effMetallic * (1f - bb)

        // 2. Directional Light
        if (lightCfg.directionalEnabled && lightCfg.directionalIntensity > 0.01f) {
            val ndl = quantizeDiffuse(max(0f, normal.dot(lightDir))) * lightCfg.directionalIntensity
            val halfVec = (lightDir + viewDir).normalized()
            val rawSpec = max(0f, normal.dot(halfVec)).pow(shininess)
            val stylizedSpec = if (applyStylizedEffects && matFx.toonShadingEnabled) {
                if (rawSpec > 0.48f) 0.92f else 0f
            } else {
                rawSpec
            }
            val spec = stylizedSpec * specScale * lightCfg.directionalIntensity
            val dc = lightCfg.directionalColorArgb.toInt()
            val dr = Color.red(dc) / 255f
            val dg = Color.green(dc) / 255f
            val db = Color.blue(dc) / 255f
            accR += br * ndl * 0.80f * dr + spec * dr * specTintR
            accG += bg * ndl * 0.80f * dg + spec * dg * specTintG
            accB += bb * ndl * 0.80f * db + spec * db * specTintB
        }

        // 3. Point Light (3D position with smooth inverse distance attenuation)
        if (lightCfg.pointLightEnabled && lightCfg.pointLightIntensity > 0.01f) {
            val ptPos = Vec3(lightCfg.pointLightPosX, lightCfg.pointLightPosY, lightCfg.pointLightPosZ)
            val toPt = ptPos - worldCenter
            val dist = toPt.length().coerceAtLeast(0.35f)
            val atten = (1f / (1f + 0.14f * dist * dist)) * lightCfg.pointLightIntensity
            val ptDir = toPt * (1f / dist)
            val ndp = quantizeDiffuse(max(0f, normal.dot(ptDir))) * atten
            val halfPt = (ptDir + viewDir).normalized()
            val specPt = max(0f, normal.dot(halfPt)).pow(shininess) * specScale * atten * 0.7f
            val pc = lightCfg.pointLightColorArgb.toInt()
            val pr = Color.red(pc) / 255f
            val pg = Color.green(pc) / 255f
            val pb = Color.blue(pc) / 255f
            accR += br * ndp * pr + specPt * pr * specTintR
            accG += bg * ndp * pg + specPt * pg * specTintG
            accB += bb * ndp * pb + specPt * pb * specTintB
        }

        // 4. Spot Light (overhead cone pointing toward stage center)
        if (lightCfg.spotLightEnabled && lightCfg.spotLightIntensity > 0.01f) {
            val spotPos = Vec3(0f, 4.2f, 1.4f)
            val spotAim = Vec3(0f, 0.7f, 0f)
            val spotAxis = (spotAim - spotPos).normalized()
            val fromSpot = (worldCenter - spotPos).normalized()
            val cosTheta = spotAxis.dot(fromSpot)
            val cosCutoff = cos((lightCfg.spotConeAngleDeg * PI / 180.0)).toFloat()
            if (cosTheta > cosCutoff) {
                val coneFactor = ((cosTheta - cosCutoff) / (1f - cosCutoff).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                val toSpot = fromSpot * -1f
                val nds = quantizeDiffuse(max(0f, normal.dot(toSpot))) * coneFactor * lightCfg.spotLightIntensity
                val sc = lightCfg.spotLightColorArgb.toInt()
                val sr = Color.red(sc) / 255f
                val sg = Color.green(sc) / 255f
                val sb = Color.blue(sc) / 255f
                accR += br * nds * 0.85f * sr
                accG += bg * nds * 0.85f * sg
                accB += bb * nds * 0.85f * sb
            }
        }

        // 5. Phase 12 Cartoon Shader Rim & Fresnel + Emissive + Global Brightness
        val fresnel = (1f - max(0f, normal.dot(viewDir))).pow(if (materialType == Cartoon3DMaterialType.TRANSPARENT) 1.6f else 2.3f)
        val cartoonRimBoost = if (applyStylizedEffects && matFx.cartoonShaderEnabled) {
            if (fresnel > 0.56f) 0.48f else fresnel * 0.28f
        } else {
            fresnel * (0.24f + effMetallic * 0.24f)
        }
        val rim = cartoonRimBoost * lightCfg.environmentLightStrength.coerceAtLeast(0.35f)
        val (rr, rg, rb) = lighting.rimColorRgb
        val bright = lightCfg.brightness.coerceIn(0.4f, 1.8f)

        // Cartoon shader subtly boosts color vibrancy for crisp animated film look
        val satBoost = if (applyStylizedEffects && matFx.cartoonShaderEnabled) 1.07f else 1.0f
        val r = (((accR * satBoost + rim * rr) * bright + br * emissive) * 255f).roundToInt().coerceIn(0, 255)
        val g = (((accG * satBoost + rim * rg) * bright + bg * emissive) * 255f).roundToInt().coerceIn(0, 255)
        val b = (((accB * satBoost + rim * rb) * bright + bb * emissive) * 255f).roundToInt().coerceIn(0, 255)

        val finalAlpha = if (materialType == Cartoon3DMaterialType.TRANSPARENT) {
            ((surfaceAlpha + fresnel * 0.28f).coerceIn(0.18f, 0.96f) * 255f).roundToInt()
        } else {
            (surfaceAlpha.coerceIn(0.16f, 1.0f) * 255f).roundToInt()
        }
        return Color.argb(finalAlpha, r, g, b)
    }

    private fun buildModelTriangles(
        layer: ThreeDLayerSpec,
        action: ThreeDActionPreset,
        timeSec: Float,
        globalTimeMs: Long,
        context: Context?,
        audioItems: List<TimelineTrackItemEntity>,
    ): Pair<List<Tri3D>, Boolean> {
        val primary = layer.primaryColorArgb.toInt()
        val accent = layer.accentColorArgb.toInt()
        val darkMetal = Color.rgb(24, 34, 58)
        val lightNeutral = Color.rgb(228, 236, 248)

        // Phase 4 & 8 procedural action offsets (all 20 presets)
        val bobY = when (action) {
            ThreeDActionPreset.IDLE -> sin(timeSec * 2.4f) * 0.04f
            ThreeDActionPreset.WALK -> abs(sin(timeSec * 6.0f)) * 0.09f
            ThreeDActionPreset.RUN -> abs(sin(timeSec * 10.5f)) * 0.14f
            ThreeDActionPreset.WAVE -> sin(timeSec * 3.0f) * 0.03f
            ThreeDActionPreset.JUMP -> max(0f, sin(timeSec * 4.2f)) * 0.62f
            ThreeDActionPreset.DANCE -> abs(sin(timeSec * 7.2f)) * 0.14f
            ThreeDActionPreset.BOUNCE -> abs(sin(timeSec * 6.4f)) * 0.42f
            ThreeDActionPreset.SHAKE -> abs(sin(timeSec * 28f)) * 0.04f
            ThreeDActionPreset.FLY -> 0.72f + sin(timeSec * 3.4f) * 0.15f
            ThreeDActionPreset.FALL -> {
                val p = (timeSec * 0.75f) % 1f
                (1f - p * p) * 1.15f
            }
            ThreeDActionPreset.TURN -> sin(timeSec * 3.0f) * 0.03f
            ThreeDActionPreset.TALK -> abs(sin(timeSec * 5.2f)) * 0.04f
            ThreeDActionPreset.SIT -> -0.22f
            ThreeDActionPreset.STAND -> sin(timeSec * 1.6f) * 0.015f
            ThreeDActionPreset.LAUGH -> abs(sin(timeSec * 13f)) * 0.07f
            ThreeDActionPreset.CRY -> sin(timeSec * 8f) * 0.025f - 0.04f
            ThreeDActionPreset.ANGRY -> abs(sin(timeSec * 11f)) * 0.04f
            ThreeDActionPreset.HAPPY -> abs(sin(timeSec * 6.4f)) * 0.16f
            ThreeDActionPreset.SAD -> -0.05f
            ThreeDActionPreset.CUSTOM -> sin(timeSec * 4.2f) * 0.08f
        }
        val bodyYaw = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 26f
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 6f
            ThreeDActionPreset.RUN -> sin(timeSec * 10.5f) * 12f
            ThreeDActionPreset.SHAKE -> sin(timeSec * 28f) * 16f
            ThreeDActionPreset.TURN -> (timeSec * 90f) % 360f
            ThreeDActionPreset.TALK -> sin(timeSec * 3.0f) * 8f
            ThreeDActionPreset.HAPPY -> sin(timeSec * 4.5f) * 14f
            ThreeDActionPreset.CUSTOM -> sin(timeSec * 2.5f) * 20f
            else -> 0f
        }
        val bodyTiltZ = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 10f
            ThreeDActionPreset.WAVE -> -5f
            ThreeDActionPreset.SHAKE -> sin(timeSec * 28f) * 10f
            ThreeDActionPreset.FLY -> sin(timeSec * 2.4f) * 10f
            ThreeDActionPreset.FALL -> 20f
            ThreeDActionPreset.CRY -> 6f
            ThreeDActionPreset.SAD -> 7f
            else -> 0f
        }

        val isCustomMesh = layer.modelPreset == ThreeDModelPreset.CUSTOM_GLTF ||
            (layer.modelPreset == ThreeDModelPreset.OBJECT_3D &&
                layer.objectType == ThreeDObjectType.CUSTOM_MODEL &&
                layer.customModelUri.isNotBlank())

        if (isCustomMesh) {
            val mesh = GltfMeshLoader.loadOrNull(context, layer.customModelUri)
            if (mesh != null && mesh.triangleCount > 0) {
                val out = ArrayList<Tri3D>(mesh.triangleCount)
                val cosB = cos(bodyYaw * PI / 180.0).toFloat()
                val sinB = sin(bodyYaw * PI / 180.0).toFloat()
                fun animV(v: Vec3): Vec3 {
                    val rx = v.x * cosB + v.z * sinB
                    val rz = -v.x * sinB + v.z * cosB
                    return Vec3(rx, v.y + bobY, rz)
                }
                var i = 0
                while (i + 2 < mesh.indices.size) {
                    val a = animV(mesh.vertices[mesh.indices[i]])
                    val b = animV(mesh.vertices[mesh.indices[i + 1]])
                    val c = animV(mesh.vertices[mesh.indices[i + 2]])
                    val tint = if ((i / 3) % 5 == 0) accent else primary
                    out.add(Tri3D(a, b, c, tint, metallic = 0.4f))
                    i += 3
                }
                return out to false
            }
            return buildPrismTrophy(primary, accent, darkMetal, timeSec, bobY, bodyYaw) to true
        }

        val baseTris = when (layer.modelPreset) {
            ThreeDModelPreset.CARTOON_CHARACTER -> {
                val body = ThreeDCharacterMeshBuilder.buildCartoonCharacter(
                    layer = layer,
                    action = action,
                    timeSec = timeSec,
                    globalTimeMs = globalTimeMs,
                    audioItems = audioItems,
                )
                val animalExtras = ThreeDMeshModelingEngine.buildAnimalCharacterFeatures(
                    cfg = layer.characterConfig,
                    timeSec = timeSec,
                )
                if (animalExtras.isEmpty()) body else body + animalExtras
            }
            ThreeDModelPreset.OBJECT_3D -> {
                val primOverride = layer.meshModifier.primitiveOverride
                if (primOverride != null && primOverride != ThreeDMeshPrimitive.CUSTOM_MESH) {
                    ThreeDMeshModelingEngine.buildPrimitiveTriangles(primOverride, primary, accent)
                } else {
                    ThreeDEnvironmentAndObjectBuilder.buildObjectTriangles(
                        layer = layer,
                        action = action,
                        timeSec = timeSec,
                    )
                }
            }
            ThreeDModelPreset.CYBER_BOT -> buildHumanoidRig(
                primary = primary,
                accent = accent,
                jointColor = darkMetal,
                headColor = lightNeutral,
                isCyberBot = true,
                action = action,
                timeSec = timeSec,
                bobY = bobY,
                bodyYaw = bodyYaw,
                bodyTiltZ = bodyTiltZ,
            )
            ThreeDModelPreset.STYLIZED_AVATAR -> buildHumanoidRig(
                primary = primary,
                accent = accent,
                jointColor = Color.rgb(32, 46, 78),
                headColor = Color.rgb(245, 200, 165),
                isCyberBot = false,
                action = action,
                timeSec = timeSec,
                bobY = bobY,
                bodyYaw = bodyYaw,
                bodyTiltZ = bodyTiltZ,
            )
            ThreeDModelPreset.HOVER_DRONE -> buildHoverDrone(primary, accent, darkMetal, action, timeSec, bobY, bodyYaw)
            ThreeDModelPreset.PRISM_TROPHY -> buildPrismTrophy(primary, accent, darkMetal, timeSec, bobY, bodyYaw)
            ThreeDModelPreset.CUSTOM_GLTF -> buildPrismTrophy(primary, accent, darkMetal, timeSec, bobY, bodyYaw)
        }
        val modifiedTris = ThreeDMeshModelingEngine.applyMeshModifiers(baseTris, layer.meshModifier, accent)
        val riggedTris = ThreeDMeshModelingEngine.applyRigDeformation(modifiedTris, layer.rigSpec)
        return riggedTris to false
    }

    private fun buildHumanoidRig(
        primary: Int,
        accent: Int,
        jointColor: Int,
        headColor: Int,
        isCyberBot: Boolean,
        action: ThreeDActionPreset,
        timeSec: Float,
        bobY: Float,
        bodyYaw: Float,
        bodyTiltZ: Float,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(144)

        val leftLegSwing = when (action) {
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 32f
            ThreeDActionPreset.JUMP -> -22f
            ThreeDActionPreset.DANCE -> sin(timeSec * 7.2f) * 18f
            else -> 0f
        }
        val rightLegSwing = when (action) {
            ThreeDActionPreset.WALK -> -sin(timeSec * 6.0f) * 32f
            ThreeDActionPreset.JUMP -> 22f
            ThreeDActionPreset.DANCE -> -sin(timeSec * 7.2f) * 18f
            else -> 0f
        }
        val leftArmX = when (action) {
            ThreeDActionPreset.WALK -> -sin(timeSec * 6.0f) * 28f
            ThreeDActionPreset.JUMP -> -125f
            ThreeDActionPreset.DANCE -> -95f + sin(timeSec * 7.2f) * 32f
            else -> sin(timeSec * 2.4f) * 4f
        }
        val rightArmX = when (action) {
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 28f
            ThreeDActionPreset.WAVE -> -148f
            ThreeDActionPreset.JUMP -> -125f
            ThreeDActionPreset.DANCE -> -95f - sin(timeSec * 7.2f) * 32f
            else -> -sin(timeSec * 2.4f) * 4f
        }
        val rightArmZ = when (action) {
            ThreeDActionPreset.WAVE -> -24f + sin(timeSec * 9.5f) * 22f
            ThreeDActionPreset.DANCE -> -20f + cos(timeSec * 7.2f) * 16f
            else -> -8f
        }
        val leftArmZ = when (action) {
            ThreeDActionPreset.DANCE -> 20f - cos(timeSec * 7.2f) * 16f
            else -> 8f
        }

        // Pelvis / Hip block
        addBox(out, Vec3(0f, 0.78f + bobY, 0f), Vec3(0.46f, 0.18f, 0.28f), jointColor, rotY = bodyYaw, rotZ = bodyTiltZ)

        // Torso / Chest
        addBox(out, Vec3(0f, 1.18f + bobY, 0f), Vec3(0.56f, 0.60f, 0.34f), primary, rotY = bodyYaw, rotZ = bodyTiltZ, metallic = if (isCyberBot) 0.55f else 0.18f)
        // Glowing chest core / badge
        addBox(out, Vec3(0f, 1.24f + bobY, 0.18f), Vec3(0.22f, 0.16f, 0.05f), accent, rotY = bodyYaw, rotZ = bodyTiltZ, emissive = 0.35f)

        // Head + Visor / Hair
        val headNod = if (action == ThreeDActionPreset.DANCE) sin(timeSec * 7.2f) * 10f else sin(timeSec * 2.0f) * 3f
        addBox(out, Vec3(0f, 1.72f + bobY, 0f), Vec3(0.40f, 0.38f, 0.38f), headColor, rotX = headNod, rotY = bodyYaw, rotZ = bodyTiltZ)
        if (isCyberBot) {
            addBox(out, Vec3(0f, 1.74f + bobY, 0.20f), Vec3(0.32f, 0.12f, 0.04f), accent, rotX = headNod, rotY = bodyYaw, rotZ = bodyTiltZ, emissive = 0.45f)
            // Antenna fin
            addBox(out, Vec3(0f, 1.98f + bobY, 0f), Vec3(0.06f, 0.18f, 0.16f), accent, rotY = bodyYaw, rotZ = bodyTiltZ, metallic = 0.6f)
        } else {
            // Stylized hair cap + eyes
            addBox(out, Vec3(0f, 1.90f + bobY, -0.02f), Vec3(0.43f, 0.14f, 0.42f), Color.rgb(22, 26, 42), rotX = headNod, rotY = bodyYaw, rotZ = bodyTiltZ)
            addBox(out, Vec3(-0.09f, 1.74f + bobY, 0.20f), Vec3(0.06f, 0.06f, 0.03f), Color.rgb(15, 23, 42), rotY = bodyYaw)
            addBox(out, Vec3(0.09f, 1.74f + bobY, 0.20f), Vec3(0.06f, 0.06f, 0.03f), Color.rgb(15, 23, 42), rotY = bodyYaw)
        }

        // Left & Right Arms (pivoted around shoulder y = 1.40)
        addLimb(out, pivot = Vec3(-0.40f, 1.40f + bobY, 0f), size = Vec3(0.18f, 0.56f, 0.18f), color = primary, rotX = leftArmX, rotY = bodyYaw, rotZ = leftArmZ)
        addLimb(out, pivot = Vec3(0.40f, 1.40f + bobY, 0f), size = Vec3(0.18f, 0.56f, 0.18f), color = if (action == ThreeDActionPreset.WAVE) accent else primary, rotX = rightArmX, rotY = bodyYaw, rotZ = rightArmZ)

        // Left & Right Legs (pivoted around hip y = 0.72)
        addLimb(out, pivot = Vec3(-0.15f, 0.72f + bobY, 0f), size = Vec3(0.20f, 0.70f, 0.22f), color = jointColor, rotX = leftLegSwing, rotY = bodyYaw, rotZ = 0f)
        addLimb(out, pivot = Vec3(0.15f, 0.72f + bobY, 0f), size = Vec3(0.20f, 0.70f, 0.22f), color = jointColor, rotX = rightLegSwing, rotY = bodyYaw, rotZ = 0f)

        return out
    }

    private fun buildHoverDrone(
        primary: Int,
        accent: Int,
        darkMetal: Int,
        action: ThreeDActionPreset,
        timeSec: Float,
        bobY: Float,
        bodyYaw: Float,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(96)
        val hoverY = 1.15f + bobY + sin(timeSec * 3.8f) * 0.08f
        val pitch = if (action == ThreeDActionPreset.WALK) 14f else 0f
        val rotorSpin = (timeSec * 520f) % 360f

        addBox(out, Vec3(0f, hoverY, 0f), Vec3(0.74f, 0.24f, 0.54f), primary, rotX = pitch, rotY = bodyYaw, metallic = 0.55f)
        // Camera gimbal lens
        addBox(out, Vec3(0f, hoverY - 0.14f, 0.28f), Vec3(0.22f, 0.16f, 0.16f), accent, rotX = pitch, rotY = bodyYaw, emissive = 0.4f)
        // 4 Arms + spinning rotor blades
        val offsets = listOf(
            Vec3(-0.62f, hoverY + 0.06f, 0.44f),
            Vec3(0.62f, hoverY + 0.06f, 0.44f),
            Vec3(-0.62f, hoverY + 0.06f, -0.44f),
            Vec3(0.62f, hoverY + 0.06f, -0.44f),
        )
        addBox(out, Vec3(0f, hoverY + 0.02f, 0f), Vec3(1.32f, 0.07f, 0.10f), darkMetal, rotY = bodyYaw + 35f)
        addBox(out, Vec3(0f, hoverY + 0.02f, 0f), Vec3(1.32f, 0.07f, 0.10f), darkMetal, rotY = bodyYaw - 35f)
        offsets.forEach { pos ->
            addBox(out, pos, Vec3(0.14f, 0.12f, 0.14f), darkMetal, rotY = bodyYaw)
            addBox(out, Vec3(pos.x, pos.y + 0.08f, pos.z), Vec3(0.46f, 0.025f, 0.07f), accent, rotY = rotorSpin, emissive = 0.25f)
        }
        return out
    }

    private fun buildPrismTrophy(
        primary: Int,
        accent: Int,
        darkMetal: Int,
        timeSec: Float,
        bobY: Float,
        bodyYaw: Float,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(84)
        val spin = (timeSec * 45f + bodyYaw) % 360f
        // Pedestal base
        addBox(out, Vec3(0f, 0.12f, 0f), Vec3(0.92f, 0.22f, 0.92f), darkMetal, rotY = 22f, metallic = 0.6f)
        addBox(out, Vec3(0f, 0.26f, 0f), Vec3(0.66f, 0.08f, 0.66f), accent, rotY = 22f, emissive = 0.35f)

        // Floating faceted octahedral crystal
        val cy = 1.18f + bobY + sin(timeSec * 2.8f) * 0.08f
        val top = Vec3(0f, cy + 0.72f, 0f)
        val bot = Vec3(0f, cy - 0.62f, 0f)
        val sides = 6
        val r = 0.46f
        val ring = List(sides) { idx ->
            val ang = (idx * 2.0 * PI / sides) + (spin * PI / 180.0)
            Vec3(cos(ang).toFloat() * r, cy, sin(ang).toFloat() * r)
        }
        for (i in 0 until sides) {
            val n = (i + 1) % sides
            val col = if (i % 2 == 0) primary else accent
            out.add(Tri3D(top, ring[i], ring[n], col, metallic = 0.75f, emissive = 0.15f))
            out.add(Tri3D(bot, ring[n], ring[i], primary, metallic = 0.65f))
        }

        // Orbiting halo ring segments
        for (i in 0 until 8) {
            val a0 = (i * 2.0 * PI / 8.0) - (spin * 1.4 * PI / 180.0)
            val rx = cos(a0).toFloat() * 0.78f
            val rz = sin(a0).toFloat() * 0.78f
            addBox(out, Vec3(rx, cy + sin(a0).toFloat() * 0.18f, rz), Vec3(0.14f, 0.06f, 0.08f), accent, rotY = -spin, emissive = 0.45f)
        }
        return out
    }

    private fun addLimb(
        out: MutableList<Tri3D>,
        pivot: Vec3,
        size: Vec3,
        color: Int,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
    ) {
        val hx = size.x * 0.5f
        val hy = size.y
        val hz = size.z * 0.5f
        val localVerts = arrayOf(
            Vec3(-hx, 0f, -hz), Vec3(hx, 0f, -hz), Vec3(hx, -hy, -hz), Vec3(-hx, -hy, -hz),
            Vec3(-hx, 0f, hz), Vec3(hx, 0f, hz), Vec3(hx, -hy, hz), Vec3(-hx, -hy, hz),
        )
        addCubeFromLocal(out, localVerts, pivot, color, rotX, rotY, rotZ, metallic = 0.25f, emissive = 0f)
    }

    private fun addBox(
        out: MutableList<Tri3D>,
        center: Vec3,
        size: Vec3,
        color: Int,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        metallic: Float = 0.25f,
        emissive: Float = 0f,
    ) {
        val hx = size.x * 0.5f
        val hy = size.y * 0.5f
        val hz = size.z * 0.5f
        val localVerts = arrayOf(
            Vec3(-hx, -hy, -hz), Vec3(hx, -hy, -hz), Vec3(hx, hy, -hz), Vec3(-hx, hy, -hz),
            Vec3(-hx, -hy, hz), Vec3(hx, -hy, hz), Vec3(hx, hy, hz), Vec3(-hx, hy, hz),
        )
        addCubeFromLocal(out, localVerts, center, color, rotX, rotY, rotZ, metallic, emissive)
    }

    private fun addCubeFromLocal(
        out: MutableList<Tri3D>,
        localVerts: Array<Vec3>,
        offset: Vec3,
        color: Int,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        metallic: Float,
        emissive: Float,
    ) {
        val cx = cos(rotX * PI / 180.0).toFloat()
        val sx = sin(rotX * PI / 180.0).toFloat()
        val cy = cos(rotY * PI / 180.0).toFloat()
        val sy = sin(rotY * PI / 180.0).toFloat()
        val cz = cos(rotZ * PI / 180.0).toFloat()
        val sz = sin(rotZ * PI / 180.0).toFloat()

        val v = Array(8) { i ->
            val p = localVerts[i]
            val y1 = p.y * cx - p.z * sx
            val z1 = p.y * sx + p.z * cx
            val x2 = p.x * cy + z1 * sy
            val z2 = -p.x * sy + z1 * cy
            val x3 = x2 * cz - y1 * sz
            val y3 = x2 * sz + y1 * cz
            Vec3(x3 + offset.x, y3 + offset.y, z2 + offset.z)
        }

        val faces = arrayOf(
            intArrayOf(4, 5, 6, 7), // front
            intArrayOf(1, 0, 3, 2), // back
            intArrayOf(0, 4, 7, 3), // left
            intArrayOf(5, 1, 2, 6), // right
            intArrayOf(3, 7, 6, 2), // top
            intArrayOf(0, 1, 5, 4), // bottom
        )
        for (f in faces) {
            out.add(Tri3D(v[f[0]], v[f[1]], v[f[2]], color, metallic, emissive))
            out.add(Tri3D(v[f[0]], v[f[2]], v[f[3]], color, metallic, emissive))
        }
    }
}
