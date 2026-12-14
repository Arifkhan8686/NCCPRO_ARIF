package com.example.threed

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Part 2 Real-Time 3D World, Material/Texture Shader, Physics Simulation, VFX Particle,
 * Volumetric Lighting, Camera Shake/DOF, Motion Path & Transform Gizmo Engine.
 */
internal object ThreeDPart2VisualEngine {

    // -------------------------------------------------------------------------
    // 1. CUSTOM SKY CREATOR & ENVIRONMENT LIGHTING BACKDROP
    // -------------------------------------------------------------------------

    fun drawCustomSkyAndClouds(
        canvas: Canvas,
        width: Float,
        height: Float,
        world: ThreeDWorldConfig,
        timeSec: Float,
    ) {
        if (world.customSkyEnabled) {
            val topCol = world.skyPreset.topArgb.toInt()
            val botCol = world.skyPreset.horizonArgb.toInt()
            val skyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, 0f, height, topCol, botCol, Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, width, height, skyPaint)

            if (world.skyPreset == ThreeDSkyTimePreset.MIDNIGHT_STARS || world.skyPreset == ThreeDSkyTimePreset.TWILIGHT) {
                val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(190, 235, 244, 255) }
                for (i in 0 until 28) {
                    val sx = ((i * 73.17f) % 100f) / 100f * width
                    val sy = ((i * 41.31f) % 45f) / 100f * height
                    val twinkle = 0.55f + 0.45f * sin(timeSec * 2.5f + i)
                    starPaint.alpha = (twinkle * 215).roundToInt().coerceIn(40, 235)
                    canvas.drawCircle(sx, sy, 1.2f + (i % 3) * 0.65f, starPaint)
                }
            } else {
                val sunX = when (world.skyPreset) {
                    ThreeDSkyTimePreset.SUNRISE -> width * 0.24f
                    ThreeDSkyTimePreset.GOLDEN_HOUR -> width * 0.78f
                    else -> width * 0.62f
                }
                val sunY = height * 0.20f
                val sunGlow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        sunX, sunY, min(width, height) * 0.28f,
                        intArrayOf(Color.argb(170, 255, 240, 185), Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawCircle(sunX, sunY, min(width, height) * 0.28f, sunGlow)
            }
        }

        // Drifting stylized 3D Clouds
        if (world.cloudDensity > 0) {
            val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, 232, 242, 255)
            }
            for (i in 0 until world.cloudDensity) {
                val speed = 8f + (i % 4) * 5f
                val cx = ((i * width * 0.27f + timeSec * speed) % (width + 160f)) - 80f
                val cy = height * (0.09f + (i % 4) * 0.055f)
                val r = min(width, height) * (0.045f + (i % 3) * 0.015f)
                canvas.drawCircle(cx, cy, r, cloudPaint)
                canvas.drawCircle(cx - r * 0.85f, cy + r * 0.18f, r * 0.74f, cloudPaint)
                canvas.drawCircle(cx + r * 0.90f, cy + r * 0.16f, r * 0.78f, cloudPaint)
            }
        }
    }

    // -------------------------------------------------------------------------
    // 2. PROCEDURAL 3D WORLD GEOMETRY (TERRAIN, MOUNTAINS, WATER, TREES, GRASS, ROADS, BUILDINGS)
    // -------------------------------------------------------------------------

    fun buildWorldTriangles(world: ThreeDWorldConfig, timeSec: Float): List<Tri3D> {
        if (!world.hasWorldElements) return emptyList()
        val out = ArrayList<Tri3D>(220)

        // Terrain Creator: undulating low-poly 3D terrain mesh
        if (world.terrainEnabled) {
            val grid = 5
            val span = 8.4f
            val step = span / grid
            val baseCol = Color.rgb(46, 118, 78)
            val ridgeCol = Color.rgb(72, 146, 94)
            fun heightAt(gx: Int, gz: Int): Float {
                val wx = -span * 0.5f + gx * step
                val wz = -span * 0.5f + gz * step
                val distCenter = kotlin.math.sqrt(wx * wx + wz * wz)
                val centerFlat = ((distCenter - 1.3f) / 2.2f).coerceIn(0f, 1f)
                return (sin(wx * 0.9f) * cos(wz * 0.85f) * 0.5f + 0.5f) * world.terrainHeight * centerFlat
            }
            for (gx in 0 until grid) {
                for (gz in 0 until grid) {
                    val x0 = -span * 0.5f + gx * step
                    val z0 = -span * 0.5f + gz * step
                    val v00 = Vec3(x0, heightAt(gx, gz) - 0.04f, z0)
                    val v10 = Vec3(x0 + step, heightAt(gx + 1, gz) - 0.04f, z0)
                    val v01 = Vec3(x0, heightAt(gx, gz + 1) - 0.04f, z0 + step)
                    val v11 = Vec3(x0 + step, heightAt(gx + 1, gz + 1) - 0.04f, z0 + step)
                    val col = if ((gx + gz) % 2 == 0) baseCol else ridgeCol
                    out.add(Tri3D(v00, v10, v11, col, metallic = 0.04f, roughness = 0.92f))
                    out.add(Tri3D(v00, v11, v01, col, metallic = 0.04f, roughness = 0.92f))
                }
            }
        }

        // Mountains: 3D faceted mountain peaks in background ring
        if (world.mountainHeight > 0.05f) {
            val peakPositions = listOf(
                Vec3(-3.8f, 0f, -4.4f) to 1.45f,
                Vec3(-1.2f, 0f, -5.0f) to 1.85f,
                Vec3(1.8f, 0f, -4.7f) to 1.60f,
                Vec3(4.1f, 0f, -4.1f) to 1.35f,
            )
            peakPositions.forEachIndexed { idx, (center, rad) ->
                val h = world.mountainHeight * (1.25f + (idx % 2) * 0.42f)
                val apex = Vec3(center.x, h, center.z)
                val col = if (idx % 2 == 0) Color.rgb(68, 86, 118) else Color.rgb(86, 104, 138)
                val segs = 5
                for (s in 0 until segs) {
                    val a0 = (s.toFloat() / segs) * (2f * PI.toFloat())
                    val a1 = ((s + 1).toFloat() / segs) * (2f * PI.toFloat())
                    val b0 = Vec3(center.x + cos(a0) * rad, -0.04f, center.z + sin(a0) * rad)
                    val b1 = Vec3(center.x + cos(a1) * rad, -0.04f, center.z + sin(a1) * rad)
                    out.add(Tri3D(apex, b0, b1, col, metallic = 0.06f, roughness = 0.88f))
                }
            }
        }

        // Water: animated shimmering 3D water surface
        if (world.waterEnabled) {
            val wy = world.waterLevel
            val wave = sin(timeSec * 2.6f) * 0.035f
            val waterCol = Color.rgb(14, 148, 224)
            val waterHighlight = Color.rgb(56, 189, 248)
            val zFront = 2.8f
            val zBack = -3.4f
            val xL = -4.0f
            val xR = 4.0f
            val c0 = Vec3(xL, wy + wave, zBack)
            val c1 = Vec3(xR, wy - wave, zBack)
            val c2 = Vec3(xR, wy + wave, zFront)
            val c3 = Vec3(xL, wy - wave, zFront)
            out.add(Tri3D(c0, c1, c2, waterCol, metallic = 0.72f, roughness = 0.14f))
            out.add(Tri3D(c0, c2, c3, waterHighlight, metallic = 0.72f, roughness = 0.14f))
        }

        // Road strip with golden center lane dashes
        if (world.roadEnabled) {
            val roadCol = Color.rgb(34, 41, 56)
            val stripeCol = Color.rgb(245, 197, 66)
            addQuad(out, Vec3(-0.85f, 0.015f, -4.2f), Vec3(0.85f, 0.015f, -4.2f), Vec3(0.85f, 0.015f, 3.2f), Vec3(-0.85f, 0.015f, 3.2f), roadCol)
            for (d in 0 until 5) {
                val z0 = -3.6f + d * 1.45f
                addQuad(out, Vec3(-0.06f, 0.024f, z0), Vec3(0.06f, 0.024f, z0), Vec3(0.06f, 0.024f, z0 + 0.65f), Vec3(-0.06f, 0.024f, z0 + 0.65f), stripeCol)
            }
        }

        // Grass tufts
        if (world.grassDensity > 0) {
            val grassCol = Color.rgb(34, 197, 94)
            for (i in 0 until world.grassDensity) {
                val angle = i * 1.17f
                val dist = 1.45f + (i % 4) * 0.65f
                val gx = cos(angle) * dist
                val gz = sin(angle) * dist - 0.4f
                val sway = sin(timeSec * 3.0f + i) * 0.04f
                out.add(
                    Tri3D(
                        Vec3(gx - 0.08f, 0f, gz),
                        Vec3(gx + 0.08f, 0f, gz),
                        Vec3(gx + sway, 0.28f + (i % 3) * 0.06f, gz + 0.04f),
                        grassCol,
                        metallic = 0.04f,
                        roughness = 0.85f,
                    )
                )
            }
        }

        // Procedural 3D Trees
        if (world.treeCount > 0) {
            val trunkCol = Color.rgb(109, 76, 65)
            val leafCol = Color.rgb(22, 163, 74)
            for (i in 0 until world.treeCount) {
                val side = if (i % 2 == 0) -1f else 1f
                val tx = side * (1.85f + (i / 2) * 0.65f)
                val tz = -0.8f - (i % 4) * 0.85f
                addSimpleBox(out, Vec3(tx, 0.42f, tz), Vec3(0.18f, 0.84f, 0.18f), trunkCol)
                val apex = Vec3(tx, 1.85f, tz)
                val r = 0.56f
                for (s in 0 until 4) {
                    val a0 = s * (PI.toFloat() * 0.5f)
                    val a1 = (s + 1) * (PI.toFloat() * 0.5f)
                    out.add(
                        Tri3D(
                            apex,
                            Vec3(tx + cos(a0) * r, 0.78f, tz + sin(a0) * r),
                            Vec3(tx + cos(a1) * r, 0.78f, tz + sin(a1) * r),
                            leafCol,
                            metallic = 0.06f,
                            roughness = 0.8f,
                        )
                    )
                }
            }
        }

        // Procedural 3D Buildings
        if (world.buildingCount > 0) {
            for (i in 0 until world.buildingCount) {
                val side = if (i % 2 == 0) -1f else 1f
                val bx = side * (2.35f + (i / 2) * 0.78f)
                val bz = -2.2f - (i % 3) * 0.85f
                val bh = 1.65f + (i % 4) * 0.58f
                val col = if (i % 2 == 0) Color.rgb(30, 58, 138) else Color.rgb(51, 65, 85)
                addSimpleBox(out, Vec3(bx, bh * 0.5f, bz), Vec3(0.88f, bh, 0.88f), col)
            }
        }

        return out
    }

    // -------------------------------------------------------------------------
    // 3. MATERIAL, TEXTURE PATTERN, BUMP/NORMAL, PBR & SHADER MODIFIER
    // -------------------------------------------------------------------------

    fun applySurfaceMaterialToTriangles(
        tris: List<Tri3D>,
        surface: ThreeDMaterialSurfaceConfig,
        timeSec: Float,
    ): List<Tri3D> {
        if (!surface.hasCustomShading && surface.metallic == 0.22f && surface.roughness == 0.45f) {
            return tris
        }
        return tris.mapIndexed { idx, tri ->
            val centroid = (tri.a + tri.b + tri.c) * (1f / 3f)
            val u = centroid.x * surface.uvScaleX + surface.uvOffsetX
            val v = centroid.y * surface.uvScaleY + surface.uvOffsetY

            var baseCol = tri.baseColor
            var emissive = tri.emissive
            var metallic = ((tri.metallic + surface.metallic) * 0.5f).coerceIn(0f, 1f)
            var roughness = ((tri.roughness + surface.roughness) * 0.5f).coerceIn(0.05f, 1f)

            // Procedural Texture Pattern
            val patFactor = when (surface.texturePattern) {
                ThreeDProceduralTexturePattern.SOLID -> 1.0f
                ThreeDProceduralTexturePattern.CHECKER -> {
                    val cx = kotlin.math.floor(u * 4f).toInt()
                    val cy = kotlin.math.floor(v * 4f).toInt()
                    if ((cx + cy) and 1 == 0) 1.18f else 0.70f
                }
                ThreeDProceduralTexturePattern.BRICK -> {
                    val row = kotlin.math.floor(v * 5f).toInt()
                    val col = kotlin.math.floor(u * 3f + (row % 2) * 0.5f).toInt()
                    if ((row + col) % 2 == 0) 1.12f else 0.82f
                }
                ThreeDProceduralTexturePattern.WOOD_GRAIN -> 0.85f + 0.22f * sin(v * 14f + sin(u * 3f) * 2f)
                ThreeDProceduralTexturePattern.MARBLE -> 0.88f + 0.24f * cos((u + v) * 9f)
                ThreeDProceduralTexturePattern.HEX_GRID -> if (idx % 3 == 0) 1.24f else 0.84f
                ThreeDProceduralTexturePattern.FABRIC_WEAVE -> if (idx % 2 == 0) 1.07f else 0.92f
                ThreeDProceduralTexturePattern.PAINTED_STROKES -> 1.0f
            }

            // Bump / Normal micro-contrast modulation
            val relief = 1f + (surface.normalMapStrength * 0.16f + surface.bumpMapStrength * 0.18f) * sin(idx * 1.9f + u * 6f)
            val totalMul = (patFactor * relief).coerceIn(0.52f, 1.38f)
            baseCol = multiplyRgb(baseCol, totalMul)

            // Texture Painting brush strokes overlay
            if (surface.paintStrokesCount > 0 && idx % max(2, 12 - surface.paintStrokesCount / 3) == 0) {
                baseCol = blendRgb(baseCol, surface.paintBrushColorArgb.toInt(), 0.62f)
            }

            // Shader Node Modes
            when (surface.shaderMode) {
                ThreeDShaderNodeMode.PBR_STANDARD -> Unit
                ThreeDShaderNodeMode.TOON_CEL -> {
                    roughness = 0.65f
                }
                ThreeDShaderNodeMode.HOLOGRAM_SCAN -> {
                    val scan = 0.65f + 0.35f * sin(centroid.y * 18f - timeSec * 6f)
                    baseCol = blendRgb(baseCol, Color.rgb(0, 229, 255), 0.55f * scan)
                    emissive = max(emissive, 0.55f * scan)
                }
                ThreeDShaderNodeMode.WIREFRAME_GLOW -> {
                    baseCol = blendRgb(baseCol, Color.rgb(41, 121, 255), 0.45f)
                    emissive = max(emissive, 0.40f)
                }
                ThreeDShaderNodeMode.XRAY_FRESNEL -> {
                    baseCol = blendRgb(baseCol, Color.rgb(56, 189, 248), 0.60f)
                    emissive = max(emissive, 0.32f)
                }
            }

            tri.copy(baseColor = baseCol, metallic = metallic, emissive = emissive, roughness = roughness)
        }
    }

    // -------------------------------------------------------------------------
    // 4. REAL-TIME PHYSICS, COLLISION, RIGID/SOFT BODY & CLOTH/HAIR SIMULATION
    // -------------------------------------------------------------------------

    fun applyPhysicsAndClothToTransform(
        baseXf: ThreeDTransform,
        vfx: ThreeDVfxPhysicsConfig,
        animCfg: ThreeDAnimationEngineConfig,
        timeSec: Float,
    ): ThreeDTransform {
        var posX = baseXf.posX
        var posY = baseXf.posY
        var posZ = baseXf.posZ
        var rotZ = baseXf.rotZ
        var scaleX = baseXf.scaleX
        var scaleY = baseXf.scaleY
        var scaleZ = baseXf.scaleZ

        // Motion Path arc offset
        if (animCfg.motionPathEnabled) {
            val phase = (timeSec * 0.45f) % 1f
            val curved = animCfg.curveType.evaluate(phase)
            posX += (curved - 0.5f) * 1.45f
            posY += sin(curved * PI.toFloat()) * animCfg.motionPathArcHeight
        }

        // Motion Capture live organic kinetic drive
        if (animCfg.mocapLiveEnabled) {
            posY += abs(sin(timeSec * 4.2f)) * 0.10f
            rotZ += sin(timeSec * 3.1f) * 6.5f
        }

        // Cloth & Hair wind micro-sway
        if (vfx.clothSimEnabled) {
            rotZ += sin(timeSec * 4.5f) * (3.5f * vfx.clothWindStrength)
        }
        if (vfx.hairSimEnabled) {
            scaleY *= 1f + sin(timeSec * 6.2f) * (0.03f * vfx.hairBounce)
        }

        // Physics Simulation (Gravity, Floor Collision Detection, Rigid & Soft Body)
        if (vfx.physicsEnabled && vfx.bodyType != ThreeDPhysicsBodyType.NONE) {
            val cycleSec = (timeSec % 2.4f)
            val fall = 0.5f * (vfx.gravity * 0.12f) * cycleSec * cycleSec
            var simY = (baseXf.posY + 1.15f) - fall
            if (vfx.collisionDetectionEnabled && simY < 0f) {
                val penetration = -simY
                simY = abs(sin(penetration * 6f)) * vfx.floorBounce * 0.55f
                if (vfx.bodyType == ThreeDPhysicsBodyType.SOFT_BODY) {
                    val squish = (vfx.softBodySquish * 0.45f).coerceIn(0f, 0.35f)
                    scaleY *= (1f - squish)
                    scaleX *= (1f + squish * 0.65f)
                    scaleZ *= (1f + squish * 0.65f)
                }
            }
            posY = if (vfx.collisionDetectionEnabled) max(0f, simY) else simY
            if (vfx.bodyType == ThreeDPhysicsBodyType.RIGID_BODY) {
                rotZ += sin(timeSec * 3.8f) * 14f * vfx.floorBounce
            }
        }

        return baseXf.copy(
            posX = posX,
            posY = posY,
            posZ = posZ,
            rotZ = rotZ,
            scaleX = scaleX,
            scaleY = scaleY,
            scaleZ = scaleZ,
        )
    }

    // -------------------------------------------------------------------------
    // 5. VOLUMETRIC LIGHTING, CAMERA DOF/SHAKE, MOTION PATH & VFX OVERLAYS
    // -------------------------------------------------------------------------

    fun drawVolumetricLighting(
        canvas: Canvas,
        width: Float,
        height: Float,
        advLight: ThreeDAdvancedLightingConfig,
    ) {
        if (!advLight.volumetricEnabled || advLight.volumetricDensity <= 0.02f) return
        val baseCol = advLight.volumetricColorArgb.toInt()
        val alpha = (advLight.volumetricDensity * 105f).roundToInt().coerceIn(12, 125)
        val rayColor = Color.argb(alpha, Color.red(baseCol), Color.green(baseCol), Color.blue(baseCol))
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(width * 0.5f, 0f, width * 0.5f, height * 0.85f, rayColor, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        val path = Path().apply {
            moveTo(width * 0.34f, 0f)
            lineTo(width * 0.66f, 0f)
            lineTo(width * 0.90f, height * 0.88f)
            lineTo(width * 0.10f, height * 0.88f)
            close()
        }
        canvas.drawPath(path, rayPaint)
    }

    fun drawVfxParticlesOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        vfx: ThreeDVfxPhysicsConfig,
        globalTimeMs: Long,
    ) {
        if (!vfx.hasActiveVisualVfx) return
        val timeSec = globalTimeMs / 1000f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // 1. Magic / Spark Particle System
        if (vfx.particlesEnabled) {
            for (i in 0 until vfx.particleDensity) {
                val px = ((i * 37.7f + sin(timeSec * 1.4f + i) * 28f) % width + width) % width
                val py = ((height - ((timeSec * (36f + (i % 5) * 14f) + i * 29f) % height)) + height) % height
                paint.color = if (i % 2 == 0) Color.argb(185, 0, 229, 255) else Color.argb(195, 245, 197, 66)
                canvas.drawCircle(px, py, 2.2f + (i % 3) * 1.1f, paint)
            }
        }

        // 2. Fire Simulation (rising flickering flame tongues)
        if (vfx.fireEnabled) {
            val count = (22 * vfx.fireIntensity).roundToInt().coerceIn(8, 42)
            for (i in 0 until count) {
                val life = ((timeSec * 1.8f + i * 0.17f) % 1f)
                val fx = width * 0.5f + sin(i * 2.1f + timeSec * 5f) * (width * 0.14f * (1f - life * 0.5f))
                val fy = height * 0.78f - life * height * 0.36f * vfx.fireIntensity
                val r = (12f + (i % 5) * 3f) * (1f - life * 0.65f)
                paint.color = when {
                    life < 0.35f -> Color.argb(((1f - life) * 215).roundToInt(), 255, 240, 120)
                    life < 0.70f -> Color.argb(((1f - life) * 190).roundToInt(), 255, 126, 24)
                    else -> Color.argb(((1f - life) * 150).roundToInt(), 220, 38, 38)
                }
                canvas.drawCircle(fx, fy, r.coerceAtLeast(2f), paint)
            }
        }

        // 3. Smoke Simulation (expanding rising translucent clouds)
        if (vfx.smokeEnabled) {
            for (i in 0 until 16) {
                val life = ((timeSec * 0.65f + i * 0.23f) % 1f)
                val sx = width * 0.5f + sin(i * 1.4f + timeSec * 1.2f) * (width * 0.16f * (0.4f + life))
                val sy = height * 0.68f - life * height * 0.52f
                val r = (14f + life * 28f)
                val alpha = ((1f - life) * vfx.smokeOpacity * 135f).roundToInt().coerceIn(8, 130)
                paint.color = Color.argb(alpha, 180, 194, 212)
                canvas.drawCircle(sx, sy, r, paint)
            }
        }

        // 4. Explosion Effects (expanding shockwave ring + radial fire sparks)
        if (vfx.explosionEnabled) {
            val elapsed = ((globalTimeMs - vfx.explosionTriggerMs).coerceAtLeast(0L) % 2_200L) / 2_200f
            val cx = width * 0.5f
            val cy = height * 0.55f
            val maxR = min(width, height) * 0.42f
            val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (10f * (1f - elapsed)).coerceAtLeast(1.5f)
                color = Color.argb(((1f - elapsed) * 220).roundToInt(), 255, 196, 54)
            }
            canvas.drawCircle(cx, cy, elapsed * maxR, ringPaint)
            for (i in 0 until 20) {
                val a = (i / 20f) * (2f * PI.toFloat())
                val dist = elapsed * maxR * (0.65f + (i % 3) * 0.22f)
                paint.color = Color.argb(((1f - elapsed) * 230).roundToInt(), 255, 108, 34)
                canvas.drawCircle(cx + cos(a) * dist, cy + sin(a) * dist, (6f * (1f - elapsed)).coerceAtLeast(1.5f), paint)
            }
        }

        // 5. Rain Effects (diagonal falling rain streaks)
        if (vfx.rainEnabled) {
            val drops = (36 * vfx.rainIntensity).roundToInt().coerceIn(14, 64)
            val rainPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(145, 147, 197, 253)
                strokeWidth = 1.6f
            }
            for (i in 0 until drops) {
                val rx = ((i * 43.3f + timeSec * 120f) % width + width) % width
                val ry = ((i * 61.7f + timeSec * 460f) % height + height) % height
                canvas.drawLine(rx, ry, rx - 5f, ry + 16f, rainPaint)
            }
        }

        // 6. Snow Effects (drifting layered snowflakes)
        if (vfx.snowEnabled) {
            val flakes = (32 * vfx.snowIntensity).roundToInt().coerceIn(12, 56)
            paint.color = Color.argb(215, 241, 245, 249)
            for (i in 0 until flakes) {
                val sx = ((i * 51.1f + sin(timeSec * 1.5f + i) * 24f) % width + width) % width
                val sy = ((i * 39.7f + timeSec * (55f + (i % 4) * 18f)) % height + height) % height
                canvas.drawCircle(sx, sy, 2.0f + (i % 3) * 1.2f, paint)
            }
        }

        // 7. Water Simulation (animated water splash ripples along stage floor)
        if (vfx.waterSimEnabled) {
            val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.0f
            }
            for (i in 0 until 4) {
                val phase = (timeSec * 0.75f + i * 0.25f) % 1f
                val rx = width * (0.28f + i * 0.15f)
                val ry = height * 0.78f
                ripplePaint.color = Color.argb(((1f - phase) * 165).roundToInt(), 56, 189, 248)
                canvas.drawOval(rx - phase * 44f, ry - phase * 14f, rx + phase * 44f, ry + phase * 14f, ripplePaint)
            }
        }
    }

    fun drawCameraDofOverlay(
        canvas: Canvas,
        width: Float,
        height: Float,
        camRig: ThreeDCameraRig,
    ) {
        if (!camRig.dofEnabled) return
        val alpha = (camRig.dofAperture * 135f).roundToInt().coerceIn(24, 150)
        val dofPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                width * 0.5f, height * 0.5f, max(width, height) * 0.64f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(alpha, 8, 16, 36)),
                floatArrayOf(0f, 0.56f, 1f),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, dofPaint)
    }

    fun drawMotionPathAndTransformGizmo(
        canvas: Canvas,
        selectedLayer: ThreeDLayerSpec?,
        animCfg: ThreeDAnimationEngineConfig,
        projectWorld: (Vec3) -> Vec3?,
    ) {
        if (selectedLayer == null) return

        // Motion Path spline preview
        if (animCfg.motionPathEnabled) {
            val pathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.6f
                color = Color.rgb(0, 229, 255)
                pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
            }
            val splinePath = Path()
            var started = false
            val base = selectedLayer.baseTransform
            for (step in 0..16) {
                val t = step / 16f
                val pt = Vec3(
                    x = base.posX + (t - 0.5f) * 1.45f,
                    y = base.posY + 0.5f + sin(t * PI.toFloat()) * animCfg.motionPathArcHeight,
                    z = base.posZ,
                )
                val p = projectWorld(pt) ?: continue
                if (!started) {
                    splinePath.moveTo(p.x, p.y)
                    started = true
                } else {
                    splinePath.lineTo(p.x, p.y)
                }
            }
            if (started) canvas.drawPath(splinePath, pathPaint)
        }
    }

    fun computeCameraShakeOffsets(camRig: ThreeDCameraRig, timeSec: Float): Pair<Float, Float> {
        if (camRig.shakeIntensity <= 0.01f) return 0f to 0f
        val f = camRig.shakeFrequency
        val amp = camRig.shakeIntensity * 0.22f
        return (sin(timeSec * f * 2.1f) * amp) to (cos(timeSec * f * 1.7f) * amp * 0.8f)
    }

    private fun addQuad(out: MutableList<Tri3D>, a: Vec3, b: Vec3, c: Vec3, d: Vec3, col: Int) {
        out.add(Tri3D(a, b, c, col, metallic = 0.06f, roughness = 0.85f))
        out.add(Tri3D(a, c, d, col, metallic = 0.06f, roughness = 0.85f))
    }

    private fun addSimpleBox(out: MutableList<Tri3D>, center: Vec3, size: Vec3, col: Int) {
        val hx = size.x * 0.5f; val hy = size.y * 0.5f; val hz = size.z * 0.5f
        val p000 = Vec3(center.x - hx, center.y - hy, center.z - hz)
        val p100 = Vec3(center.x + hx, center.y - hy, center.z - hz)
        val p110 = Vec3(center.x + hx, center.y + hy, center.z - hz)
        val p010 = Vec3(center.x - hx, center.y + hy, center.z - hz)
        val p001 = Vec3(center.x - hx, center.y - hy, center.z + hz)
        val p101 = Vec3(center.x + hx, center.y - hy, center.z + hz)
        val p111 = Vec3(center.x + hx, center.y + hy, center.z + hz)
        val p011 = Vec3(center.x - hx, center.y + hy, center.z + hz)
        addQuad(out, p001, p101, p111, p011, col)
        addQuad(out, p100, p000, p010, p110, col)
        addQuad(out, p000, p001, p011, p010, col)
        addQuad(out, p101, p100, p110, p111, col)
        addQuad(out, p011, p111, p110, p010, col)
    }

    private fun multiplyRgb(col: Int, mul: Float): Int = Color.rgb(
        (Color.red(col) * mul).roundToInt().coerceIn(0, 255),
        (Color.green(col) * mul).roundToInt().coerceIn(0, 255),
        (Color.blue(col) * mul).roundToInt().coerceIn(0, 255),
    )

    private fun blendRgb(a: Int, b: Int, t: Float): Int {
        val c = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) + (Color.red(b) - Color.red(a)) * c).roundToInt().coerceIn(0, 255),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * c).roundToInt().coerceIn(0, 255),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * c).roundToInt().coerceIn(0, 255),
        )
    }
}
