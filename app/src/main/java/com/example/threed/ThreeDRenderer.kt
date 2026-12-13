package com.example.threed

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.util.Base64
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

private data class Tri3D(
    val a: Vec3,
    val b: Vec3,
    val c: Vec3,
    val baseColor: Int,
    val metallic: Float = 0.25f,
    val emissive: Float = 0f,
)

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
)

private data class CameraBasis(
    val eye: Vec3,
    val right: Vec3,
    val up: Vec3,
    val forward: Vec3,
    val focalLength: Float,
    val cx: Float,
    val cy: Float,
) {
    fun project(world: Vec3): Vec3? {
        val rel = world - eye
        val cz = rel.dot(forward)
        if (cz <= 0.18f) return null
        val vx = rel.dot(right)
        val vy = rel.dot(up)
        val sx = cx + (vx / cz) * focalLength
        val sy = cy - (vy / cz) * focalLength
        return Vec3(sx, sy, cz)
    }
}

/**
 * Pure-Kotlin 3D perspective software renderer shared by:
 * - ThreeDStudioScreen (interactive orbit/zoom viewport)
 * - VideoPreviewStage (live timeline preview)
 * - VideoRenderer (Media3 MP4 export frames)
 */
object ThreeDRenderer {

    fun drawStageBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        lighting: ThreeDLightingPreset,
    ) {
        if (width <= 1f || height <= 1f) return
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height,
                lighting.skyTopArgb.toInt(),
                lighting.skyBottomArgb.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        // Subtle atmospheric radial light bloom matching lighting preset
        val glowX = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> width * 0.78f
            ThreeDLightingPreset.SUNSET -> width * 0.25f
            ThreeDLightingPreset.SPOTLIGHT -> width * 0.50f
        }
        val glowY = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> height * 0.18f
            ThreeDLightingPreset.SUNSET -> height * 0.52f
            ThreeDLightingPreset.SPOTLIGHT -> height * 0.14f
        }
        val glowColor = when (lighting) {
            ThreeDLightingPreset.DAYLIGHT -> Color.argb(95, 255, 250, 225)
            ThreeDLightingPreset.SUNSET -> Color.argb(120, 255, 165, 72)
            ThreeDLightingPreset.SPOTLIGHT -> Color.argb(95, 41, 121, 255)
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
    ): File {
        val dir = File(context.filesDir, "threed_scenes/project_$projectId").apply { mkdirs() }
        val file = File(dir, "threed_stage_${lighting.id}_${width}x${height}.png")
        val bmp = Bitmap.createBitmap(width.coerceAtLeast(360), height.coerceAtLeast(360), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawStageBackdrop(canvas, bmp.width.toFloat(), bmp.height.toFloat(), lighting)
        FileOutputStream(file).use { out ->
            bmp.compress(Bitmap.CompressFormat.PNG, 94, out)
        }
        bmp.recycle()
        return file
    }

    /**
     * Renders a complete multi-object 3D stage (used by ThreeDStudioScreen and timeline/export).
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
    ): Boolean {
        if (width <= 2f || height <= 2f) return false
        val lighting = sceneConfig.lightingPreset

        if (drawBackdrop) {
            drawStageBackdrop(canvas, width, height, lighting)
        }

        // Determine primary follow target for FOLLOW camera mode
        val focusLayer = layers.firstOrNull { it.layerId == selectedLayerId } ?: layers.firstOrNull()
        val focusPos = if (focusLayer != null) {
            val localMs = (globalTimeMs - focusLayer.startMs).coerceIn(0L, focusLayer.durationMs.coerceAtLeast(1L))
            val xf = focusLayer.evaluateTransformAt(localMs)
            Vec3(xf.posX, xf.posY + 0.9f, xf.posZ)
        } else {
            Vec3(0f, 0.85f, 0f)
        }

        val camera = buildCamera(width, height, sceneConfig, focusPos, globalTimeMs)

        // Draw perspective 3D ground grid & stage glow
        if (sceneConfig.showStageGrid) {
            drawPerspectiveStageGrid(canvas, camera, lighting)
        }

        // Collect triangles from all active 3D layers
        val allProjected = ArrayList<ProjectedTri>(512)
        var usedFallback = false
        val lightDir = lighting.lightDir.normalized()
        val path = Path()
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(0.8f, min(width, height) * 0.0014f)
            strokeJoin = Paint.Join.ROUND
        }

        layers.sortedBy { it.zOrder }.forEach { layer ->
            val localMs = (globalTimeMs - layer.startMs).coerceIn(0L, layer.durationMs.coerceAtLeast(1L))
            val xf = layer.evaluateTransformAt(localMs)
            val activeAction = layer.actionAt(localMs)

            // Draw soft ground contact shadow directly under object
            drawGroundShadow(canvas, camera, xf, lighting)

            val (tris, fellBack) = buildModelTriangles(
                layer = layer,
                action = activeAction,
                timeSec = globalTimeMs / 1000f,
                context = context,
            )
            if (fellBack) usedFallback = true

            // Apply model transform (Scale -> RotateXYZ -> Translate) and project
            val cosX = cos(xf.rotX * PI / 180.0).toFloat()
            val sinX = sin(xf.rotX * PI / 180.0).toFloat()
            val cosY = cos(xf.rotY * PI / 180.0).toFloat()
            val sinY = sin(xf.rotY * PI / 180.0).toFloat()
            val cosZ = cos(xf.rotZ * PI / 180.0).toFloat()
            val sinZ = sin(xf.rotZ * PI / 180.0).toFloat()

            fun toWorld(v: Vec3): Vec3 {
                var x = v.x * xf.scaleX
                var y = v.y * xf.scaleY
                var z = v.z * xf.scaleZ
                // Rot X
                val y1 = y * cosX - z * sinX
                val z1 = y * sinX + z * cosX
                // Rot Y
                val x2 = x * cosY + z1 * sinY
                val z2 = -x * sinY + z1 * cosY
                // Rot Z
                val x3 = x2 * cosZ - y1 * sinZ
                val y3 = x2 * sinZ + y1 * cosZ
                return Vec3(x3 + xf.posX, y3 + xf.posY, z2 + xf.posZ)
            }

            tris.forEach { tri ->
                val wa = toWorld(tri.a)
                val wb = toWorld(tri.b)
                val wc = toWorld(tri.c)

                val p0 = camera.project(wa) ?: return@forEach
                val p1 = camera.project(wb) ?: return@forEach
                val p2 = camera.project(wc) ?: return@forEach

                // Screen-space area check (skip degenerate triangles)
                val cross2D = (p1.x - p0.x) * (p2.y - p0.y) - (p1.y - p0.y) * (p2.x - p0.x)
                if (abs(cross2D) < 0.25f) return@forEach

                val rawNormal = (wb - wa).cross(wc - wa).normalized()
                val viewDir = (camera.eye - ((wa + wb + wc) * (1f / 3f))).normalized()
                val normal = if (rawNormal.dot(viewDir) < 0f) rawNormal * -1f else rawNormal

                val shaded = shadeFace(
                    baseColor = tri.baseColor,
                    normal = normal,
                    viewDir = viewDir,
                    lightDir = lightDir,
                    lighting = lighting,
                    metallic = tri.metallic,
                    emissive = tri.emissive,
                )
                val edge = if (layer.layerId == selectedLayerId) {
                    Color.argb(65, 245, 197, 66)
                } else {
                    Color.argb(38, 12, 20, 40)
                }
                val avgDepth = (p0.z + p1.z + p2.z) * (1f / 3f)
                allProjected.add(ProjectedTri(p0.x, p0.y, p1.x, p1.y, p2.x, p2.y, avgDepth, shaded, edge))
            }
        }

        // Painter's algorithm sort (far-to-near)
        allProjected.sortByDescending { it.depth }

        for (i in allProjected.indices) {
            val t = allProjected[i]
            path.reset()
            path.moveTo(t.x0, t.y0)
            path.lineTo(t.x1, t.y1)
            path.lineTo(t.x2, t.y2)
            path.close()
            fillPaint.color = t.shadedColor
            canvas.drawPath(path, fillPaint)
            strokePaint.color = t.edgeColor
            canvas.drawPath(path, strokePaint)
        }

        return usedFallback
    }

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
        )
    }

    private fun buildCamera(
        width: Float,
        height: Float,
        config: ThreeDSceneConfig,
        focusTarget: Vec3,
        globalTimeMs: Long,
    ): CameraBasis {
        val tSec = globalTimeMs / 1000f
        val (yawDeg, pitchDeg, dist, target) = when (config.cameraMode) {
            ThreeDCameraMode.ORBIT -> {
                Quad(config.orbitYawDeg, config.orbitPitchDeg, config.zoomDistance, Vec3(0f, 0.85f, 0f))
            }
            ThreeDCameraMode.ZOOM -> {
                val dolly = config.zoomDistance - sin(tSec * 1.15f) * 1.15f
                Quad(config.orbitYawDeg + sin(tSec * 0.5f) * 8f, config.orbitPitchDeg, dolly.coerceIn(2.6f, 10.5f), focusTarget)
            }
            ThreeDCameraMode.FOLLOW -> {
                Quad(config.orbitYawDeg, config.orbitPitchDeg, config.zoomDistance.coerceAtMost(6.0f), focusTarget)
            }
        }

        val yawRad = yawDeg * PI / 180.0
        val pitchRad = pitchDeg.coerceIn(-25f, 70f) * PI / 180.0
        val horiz = cos(pitchRad).toFloat() * dist
        val eye = Vec3(
            x = target.x + sin(yawRad).toFloat() * horiz,
            y = target.y + sin(pitchRad).toFloat() * dist,
            z = target.z + cos(yawRad).toFloat() * horiz,
        )
        val forward = (target - eye).normalized()
        val worldUp = Vec3(0f, 1f, 0f)
        val right = forward.cross(worldUp).normalized()
        val up = right.cross(forward).normalized()

        val fovRad = 48.0 * PI / 180.0
        val focal = (min(width, height) * 0.5f) / tan(fovRad * 0.5).toFloat()
        return CameraBasis(
            eye = eye,
            right = right,
            up = up,
            forward = forward,
            focalLength = focal,
            cx = width * 0.5f,
            cy = height * 0.54f,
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
    ) {
        val center = camera.project(Vec3(xf.posX, 0.01f, xf.posZ)) ?: return
        val edge = camera.project(Vec3(xf.posX + 0.65f * xf.scaleX, 0.01f, xf.posZ)) ?: return
        val rx = abs(edge.x - center.x).coerceIn(14f, 180f)
        val ry = (rx * 0.36f).coerceAtLeast(6f)
        val shadowAlpha = when (lighting) {
            ThreeDLightingPreset.SPOTLIGHT -> 125
            ThreeDLightingPreset.SUNSET -> 105
            ThreeDLightingPreset.DAYLIGHT -> 85
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                center.x, center.y, rx,
                intArrayOf(Color.argb(shadowAlpha, 0, 0, 0), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.save()
        canvas.translate(center.x, center.y)
        canvas.scale(1f, ry / rx)
        canvas.drawCircle(0f, 0f, rx, paint)
        canvas.restore()
    }

    private fun shadeFace(
        baseColor: Int,
        normal: Vec3,
        viewDir: Vec3,
        lightDir: Vec3,
        lighting: ThreeDLightingPreset,
        metallic: Float,
        emissive: Float,
    ): Int {
        val ndl = max(0f, normal.dot(lightDir))
        val halfVec = (lightDir + viewDir).normalized()
        val spec = max(0f, normal.dot(halfVec)).pow(16f) * (0.25f + metallic * 0.65f)
        val rim = (1f - max(0f, normal.dot(viewDir))).pow(2.4f) * 0.45f

        val (lr, lg, lb) = lighting.lightColorRgb
        val (rr, rg, rb) = lighting.rimColorRgb
        val amb = lighting.ambientStrength

        val br = Color.red(baseColor) / 255f
        val bg = Color.green(baseColor) / 255f
        val bb = Color.blue(baseColor) / 255f

        val r = ((br * (amb + ndl * 0.78f * lr) + spec * lr + rim * rr + br * emissive) * 255f).roundToInt().coerceIn(0, 255)
        val g = ((bg * (amb + ndl * 0.78f * lg) + spec * lg + rim * rg + bg * emissive) * 255f).roundToInt().coerceIn(0, 255)
        val b = ((bb * (amb + ndl * 0.78f * lb) + spec * lb + rim * rb + bb * emissive) * 255f).roundToInt().coerceIn(0, 255)
        return Color.argb(255, r, g, b)
    }

    private fun buildModelTriangles(
        layer: ThreeDLayerSpec,
        action: ThreeDActionPreset,
        timeSec: Float,
        context: Context?,
    ): Pair<List<Tri3D>, Boolean> {
        val primary = layer.primaryColorArgb.toInt()
        val accent = layer.accentColorArgb.toInt()
        val darkMetal = Color.rgb(24, 34, 58)
        val lightNeutral = Color.rgb(228, 236, 248)

        // Procedural action offsets
        val bobY = when (action) {
            ThreeDActionPreset.IDLE -> sin(timeSec * 2.4f) * 0.04f
            ThreeDActionPreset.WALK -> abs(sin(timeSec * 6.0f)) * 0.09f
            ThreeDActionPreset.WAVE -> sin(timeSec * 3.0f) * 0.03f
            ThreeDActionPreset.JUMP -> max(0f, sin(timeSec * 4.2f)) * 0.62f
            ThreeDActionPreset.DANCE -> abs(sin(timeSec * 7.2f)) * 0.14f
        }
        val bodyYaw = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 26f
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 6f
            else -> 0f
        }
        val bodyTiltZ = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 10f
            ThreeDActionPreset.WAVE -> -5f
            else -> 0f
        }

        if (layer.modelPreset == ThreeDModelPreset.CUSTOM_GLTF) {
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
            // Safe fallback 3D holographic prism + ring when model isn't loaded or file is unreadable
            return buildPrismTrophy(primary, accent, darkMetal, timeSec, bobY, bodyYaw) to true
        }

        val tris = when (layer.modelPreset) {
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
        return tris to false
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
