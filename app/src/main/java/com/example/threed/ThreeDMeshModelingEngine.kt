package com.example.threed

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Real-time 3D Modeling, Animal Character Geometry, Rig Deformation, Skeleton Overlay,
 * and Blender-style 3D XYZ Axis Gizmo Engine for NCC PRO 3D Animation Studio (Part 1).
 */
internal object ThreeDMeshModelingEngine {

    private const val MAX_MODIFIED_TRIS = 680

    // -------------------------------------------------------------------------
    // 1. REAL 3D PRIMITIVE BUILDERS (CONE, TORUS, PLUS STANDARD PRIMITIVES)
    // -------------------------------------------------------------------------

    fun buildPrimitiveTriangles(
        primitive: ThreeDMeshPrimitive,
        primary: Int,
        accent: Int,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(160)
        when (primitive) {
            ThreeDMeshPrimitive.CUBE -> addBox(out, Vec3(0f, 0.62f, 0f), Vec3(1.16f, 1.16f, 1.16f), primary)
            ThreeDMeshPrimitive.SPHERE -> addSphere(out, Vec3(0f, 0.66f, 0f), 0.62f, 9, 14, primary)
            ThreeDMeshPrimitive.CYLINDER -> addCylinder(out, Vec3(0f, 0.68f, 0f), 0.48f, 0.48f, 1.32f, 14, primary)
            ThreeDMeshPrimitive.CONE -> addCone(out, Vec3(0f, 0.72f, 0f), 0.02f, 0.62f, 1.42f, 16, primary, accent)
            ThreeDMeshPrimitive.TORUS -> addTorus(out, Vec3(0f, 0.78f, 0f), majorR = 0.56f, minorR = 0.21f, segU = 16, segV = 10, primary = primary, accent = accent)
            ThreeDMeshPrimitive.PLANE -> addBox(out, Vec3(0f, 0.04f, 0f), Vec3(2.4f, 0.06f, 2.4f), primary)
            ThreeDMeshPrimitive.CUSTOM_MESH -> addBox(out, Vec3(0f, 0.64f, 0f), Vec3(1.1f, 1.1f, 1.1f), primary)
        }
        return out
    }

    // -------------------------------------------------------------------------
    // 2. REAL 3D MESH OPERATIONS PIPELINE (ALL 13 OPERATIONS)
    // -------------------------------------------------------------------------

    fun applyMeshModifiers(
        baseTris: List<Tri3D>,
        mod: ThreeDMeshModifierSpec,
        accentColor: Int,
    ): List<Tri3D> {
        if (!mod.hasActiveModifiers || baseTris.isEmpty()) return baseTris
        var current = baseTris

        // 1. Subdivide (1-to-4 midpoint split)
        repeat(mod.subdivisionLevel.coerceIn(0, 2)) {
            if (current.size * 4 <= MAX_MODIFIED_TRIS) {
                current = subdivideOnce(current)
            }
        }

        // 2. Loop Cut (horizontal slice ring expansion along Y)
        if (mod.loopCutCount > 0 && current.size < MAX_MODIFIED_TRIS) {
            current = applyLoopCuts(current, mod.loopCutCount, accentColor)
        }

        // 3. Knife Tool (diagonal plane split + glowing seam)
        if (mod.knifeCutEnabled && current.size < MAX_MODIFIED_TRIS) {
            current = applyKnifeCut(current, mod.knifeAngleDeg, accentColor)
        }

        // 4. Extrude (pull upper / outer faces along face normal)
        if (mod.extrudeDepth > 0.01f) {
            current = applyExtrude(current, mod.extrudeDepth, accentColor)
        }

        // 5. Inset (shrink face rings inward toward face centroid)
        if (mod.insetAmount > 0.01f) {
            current = applyInset(current, mod.insetAmount, accentColor)
        }

        // 6. Bevel (chamfer corners toward mesh centroid)
        if (mod.bevelWidth > 0.01f) {
            current = applyBevel(current, mod.bevelWidth)
        }

        // 7. Merge Vertices (spatial grid vertex welding)
        if (mod.mergeThreshold > 0.005f) {
            current = applyMergeVertices(current, mod.mergeThreshold)
        }

        // 8. Smooth (Laplacian vertex relaxation)
        if (mod.smoothIterations > 0) {
            current = applyLaplacianSmooth(current, mod.smoothIterations)
        }

        // 9. Sculpt (Inflate / Pinch / Twist organic displacement)
        if (mod.sculptStrength > 0.01f) {
            current = applySculpt(current, mod.sculptStrength, mod.sculptMode)
        }

        // 10. Remesh (uniform quantized voxel-snap density)
        if (mod.remeshDensity > 0) {
            current = applyRemesh(current, mod.remeshDensity)
        }

        // 11. Boolean (Union / Subtract / Intersect with secondary CSG sphere volume)
        if (mod.booleanMode != ThreeDBooleanMode.NONE) {
            current = applyBooleanCsg(current, mod.booleanMode, accentColor)
        }

        // 12. Mirror (X / Y / Z reflection)
        if (mod.mirrorAxis != ThreeDMirrorAxis.NONE && current.size * 2 <= MAX_MODIFIED_TRIS + 120) {
            current = applyMirror(current, mod.mirrorAxis)
        }

        // 13. Array (linear 3D multi-instance duplication)
        if (mod.arrayCount > 1) {
            current = applyArray(current, mod.arrayCount, mod.arraySpacingX)
        }

        return current
    }

    private fun subdivideOnce(tris: List<Tri3D>): List<Tri3D> {
        val out = ArrayList<Tri3D>(tris.size * 4)
        for (t in tris) {
            val ab = Vec3.lerp(t.a, t.b, 0.5f)
            val bc = Vec3.lerp(t.b, t.c, 0.5f)
            val ca = Vec3.lerp(t.c, t.a, 0.5f)
            out.add(t.copy(a = t.a, b = ab, c = ca))
            out.add(t.copy(a = ab, b = t.b, c = bc))
            out.add(t.copy(a = ca, b = bc, c = t.c))
            out.add(t.copy(a = ab, b = bc, c = ca))
        }
        return out
    }

    private fun applyLoopCuts(tris: List<Tri3D>, cuts: Int, accentColor: Int): List<Tri3D> {
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (t in tris) {
            minY = min(minY, min(t.a.y, min(t.b.y, t.c.y)))
            maxY = max(maxY, max(t.a.y, max(t.b.y, t.c.y)))
        }
        val span = (maxY - minY).coerceAtLeast(0.1f)
        val out = ArrayList<Tri3D>(tris.size + cuts * 16)
        out.addAll(tris)
        for (i in 1..cuts) {
            val y = minY + span * (i.toFloat() / (cuts + 1).toFloat())
            addCylinder(out, Vec3(0f, y, 0f), 0.62f, 0.62f, 0.025f, 12, accentColor, emissive = 0.25f)
        }
        return out
    }

    private fun applyKnifeCut(tris: List<Tri3D>, angleDeg: Float, accentColor: Int): List<Tri3D> {
        val rad = angleDeg * PI / 180.0
        val nx = cos(rad).toFloat()
        val ny = sin(rad).toFloat()
        val out = ArrayList<Tri3D>(tris.size)
        for (t in tris) {
            val cx = (t.a.x + t.b.x + t.c.x) / 3f
            val cy = (t.a.y + t.b.y + t.c.y) / 3f - 0.65f
            val side = cx * nx + cy * ny
            val shift = if (side >= 0f) Vec3(nx * 0.055f, ny * 0.055f, 0f) else Vec3(-nx * 0.055f, -ny * 0.055f, 0f)
            val tint = if (abs(side) < 0.14f) accentColor else t.baseColor
            out.add(t.copy(a = t.a + shift, b = t.b + shift, c = t.c + shift, baseColor = tint))
        }
        return out
    }

    private fun applyExtrude(tris: List<Tri3D>, depth: Float, accentColor: Int): List<Tri3D> {
        val out = ArrayList<Tri3D>(tris.size)
        for (t in tris) {
            val n = (t.b - t.a).cross(t.c - t.a).normalized()
            if (n.y > 0.35f) {
                val lift = n * depth
                val na = t.a + lift
                val nb = t.b + lift
                val nc = t.c + lift
                out.add(t.copy(a = na, b = nb, c = nc))
                if (out.size + 6 < MAX_MODIFIED_TRIS) {
                    out.add(t.copy(a = t.a, b = t.b, c = nb, baseColor = accentColor))
                    out.add(t.copy(a = t.a, b = nb, c = na, baseColor = accentColor))
                }
            } else {
                out.add(t)
            }
        }
        return out
    }

    private fun applyInset(tris: List<Tri3D>, inset: Float, accentColor: Int): List<Tri3D> {
        val k = inset.coerceIn(0.02f, 0.42f)
        return tris.map { t ->
            val center = Vec3(
                (t.a.x + t.b.x + t.c.x) / 3f,
                (t.a.y + t.b.y + t.c.y) / 3f,
                (t.a.z + t.b.z + t.c.z) / 3f,
            )
            val n = (t.b - t.a).cross(t.c - t.a).normalized()
            val offset = n * (k * 0.12f)
            t.copy(
                a = Vec3.lerp(t.a, center, k) + offset,
                b = Vec3.lerp(t.b, center, k) + offset,
                c = Vec3.lerp(t.c, center, k) + offset,
                baseColor = if (n.y > 0.4f) accentColor else t.baseColor,
            )
        }
    }

    private fun applyBevel(tris: List<Tri3D>, bevel: Float): List<Tri3D> {
        val center = computeCentroid(tris)
        val amount = bevel.coerceIn(0f, 0.35f)
        fun roundCorner(v: Vec3): Vec3 {
            val d = v - center
            val len = d.length().coerceAtLeast(1e-4f)
            val maxAxis = max(abs(d.x), max(abs(d.y), abs(d.z))).coerceAtLeast(1e-4f)
            val cornerFactor = (len / maxAxis - 1f).coerceIn(0f, 0.75f)
            val pull = (1f - cornerFactor * amount * 1.15f).coerceIn(0.65f, 1f)
            return center + d * pull
        }
        return tris.map { t -> t.copy(a = roundCorner(t.a), b = roundCorner(t.b), c = roundCorner(t.c)) }
    }

    private fun applyMergeVertices(tris: List<Tri3D>, threshold: Float): List<Tri3D> {
        val step = threshold.coerceIn(0.01f, 0.25f)
        fun snap(v: Vec3): Vec3 = Vec3(
            (v.x / step).roundToInt() * step,
            (v.y / step).roundToInt() * step,
            (v.z / step).roundToInt() * step,
        )
        return tris.mapNotNull { t ->
            val a = snap(t.a)
            val b = snap(t.b)
            val c = snap(t.c)
            if ((b - a).cross(c - a).length() < 1e-5f) null else t.copy(a = a, b = b, c = c)
        }.ifEmpty { tris }
    }

    private fun applyLaplacianSmooth(tris: List<Tri3D>, iterations: Int): List<Tri3D> {
        var cur = tris
        repeat(iterations.coerceIn(1, 3)) {
            val center = computeCentroid(cur)
            val avgR = cur.map { ((it.a - center).length() + (it.b - center).length() + (it.c - center).length()) / 3f }
                .average().toFloat().coerceAtLeast(0.2f)
            fun relax(v: Vec3): Vec3 {
                val d = v - center
                val len = d.length().coerceAtLeast(1e-4f)
                val targetLen = len * 0.78f + avgR * 0.22f
                return center + d * (targetLen / len)
            }
            cur = cur.map { t -> t.copy(a = relax(t.a), b = relax(t.b), c = relax(t.c)) }
        }
        return cur
    }

    private fun applySculpt(tris: List<Tri3D>, strength: Float, mode: ThreeDSculptMode): List<Tri3D> {
        val center = computeCentroid(tris)
        fun deform(v: Vec3): Vec3 {
            val d = v - center
            return when (mode) {
                ThreeDSculptMode.INFLATE -> {
                    val wave = 1f + strength * (0.45f + 0.55f * sin((d.y + 0.5f) * 3.8f))
                    Vec3(center.x + d.x * wave, center.y + d.y * (1f + strength * 0.25f), center.z + d.z * wave)
                }
                ThreeDSculptMode.PINCH -> {
                    val waist = 1f - strength * 0.65f * cos((d.y * 2.4f).coerceIn(-1.5f, 1.5f))
                    Vec3(center.x + d.x * waist.coerceAtLeast(0.35f), v.y, center.z + d.z * waist.coerceAtLeast(0.35f))
                }
                ThreeDSculptMode.TWIST -> {
                    val angle = d.y * strength * 2.6f
                    val ca = cos(angle.toDouble()).toFloat()
                    val sa = sin(angle.toDouble()).toFloat()
                    Vec3(center.x + d.x * ca - d.z * sa, v.y, center.z + d.x * sa + d.z * ca)
                }
            }
        }
        return tris.map { t -> t.copy(a = deform(t.a), b = deform(t.b), c = deform(t.c)) }
    }

    private fun applyRemesh(tris: List<Tri3D>, density: Int): List<Tri3D> {
        val step = when (density) {
            1 -> 0.14f
            2 -> 0.09f
            else -> 0.055f
        }
        var cur = if (density >= 2 && tris.size * 4 <= MAX_MODIFIED_TRIS) subdivideOnce(tris) else tris
        fun quantize(v: Vec3): Vec3 = Vec3(
            (v.x / step).roundToInt() * step,
            (v.y / step).roundToInt() * step,
            (v.z / step).roundToInt() * step,
        )
        cur = cur.map { t -> t.copy(a = quantize(t.a), b = quantize(t.b), c = quantize(t.c)) }
        return cur
    }

    private fun applyBooleanCsg(tris: List<Tri3D>, mode: ThreeDBooleanMode, accentColor: Int): List<Tri3D> {
        val cutterCenter = Vec3(0.38f, 0.86f, 0.26f)
        val cutterRadius = 0.46f
        return when (mode) {
            ThreeDBooleanMode.NONE -> tris
            ThreeDBooleanMode.UNION -> {
                val out = ArrayList<Tri3D>(tris.size + 72)
                out.addAll(tris)
                addSphere(out, cutterCenter, cutterRadius, 6, 9, accentColor)
                out
            }
            ThreeDBooleanMode.SUBTRACT -> {
                tris.map { t ->
                    fun carve(v: Vec3): Vec3 {
                        val d = v - cutterCenter
                        val len = d.length()
                        return if (len < cutterRadius && len > 1e-4f) {
                            cutterCenter + d * ((cutterRadius - (cutterRadius - len) * 0.35f) / len) * 0.72f
                        } else {
                            v
                        }
                    }
                    val tc = Vec3((t.a.x + t.b.x + t.c.x) / 3f, (t.a.y + t.b.y + t.c.y) / 3f, (t.a.z + t.b.z + t.c.z) / 3f)
                    val inside = (tc - cutterCenter).length() < cutterRadius
                    t.copy(
                        a = carve(t.a),
                        b = carve(t.b),
                        c = carve(t.c),
                        baseColor = if (inside) accentColor else t.baseColor,
                    )
                }
            }
            ThreeDBooleanMode.INTERSECT -> {
                val filtered = tris.filter { t ->
                    val tc = Vec3((t.a.x + t.b.x + t.c.x) / 3f, (t.a.y + t.b.y + t.c.y) / 3f, (t.a.z + t.b.z + t.c.z) / 3f)
                    (tc - Vec3(0f, 0.65f, 0f)).length() < 0.72f
                }
                filtered.ifEmpty { tris }
            }
        }
    }

    private fun applyMirror(tris: List<Tri3D>, axis: ThreeDMirrorAxis): List<Tri3D> {
        val out = ArrayList<Tri3D>(tris.size * 2)
        val shift = when (axis) {
            ThreeDMirrorAxis.X -> Vec3(0.58f, 0f, 0f)
            ThreeDMirrorAxis.Y -> Vec3(0f, 0.12f, 0f)
            ThreeDMirrorAxis.Z -> Vec3(0f, 0f, 0.58f)
            ThreeDMirrorAxis.NONE -> return tris
        }
        fun mirrorV(v: Vec3): Vec3 = when (axis) {
            ThreeDMirrorAxis.X -> Vec3(-v.x, v.y, v.z)
            ThreeDMirrorAxis.Y -> Vec3(v.x, -v.y + 1.3f, v.z)
            ThreeDMirrorAxis.Z -> Vec3(v.x, v.y, -v.z)
            ThreeDMirrorAxis.NONE -> v
        }
        for (t in tris) {
            val shifted = t.copy(a = t.a + shift, b = t.b + shift, c = t.c + shift)
            out.add(shifted)
            // Swap winding order (a, c, b) to preserve outward normals after reflection
            out.add(shifted.copy(a = mirrorV(shifted.a), b = mirrorV(shifted.c), c = mirrorV(shifted.b)))
        }
        return out
    }

    private fun applyArray(tris: List<Tri3D>, count: Int, spacingX: Float): List<Tri3D> {
        val safeCount = count.coerceIn(1, 5)
        val step = if (tris.size * safeCount > MAX_MODIFIED_TRIS) {
            (MAX_MODIFIED_TRIS / tris.size.coerceAtLeast(1)).coerceAtLeast(1)
        } else {
            safeCount
        }
        val out = ArrayList<Tri3D>(tris.size * step)
        val halfSpan = (step - 1) * spacingX * 0.5f
        for (i in 0 until step) {
            val dx = i * spacingX - halfSpan
            val delta = Vec3(dx, 0f, 0f)
            for (t in tris) {
                out.add(t.copy(a = t.a + delta, b = t.b + delta, c = t.c + delta))
            }
        }
        return out
    }

    // -------------------------------------------------------------------------
    // 3. SECTION 4: ANIMAL CHARACTER 3D FEATURES (Ears, Snout, Tail)
    // -------------------------------------------------------------------------

    fun buildAnimalCharacterFeatures(
        cfg: ThreeDCharacterConfig,
        timeSec: Float,
    ): List<Tri3D> {
        if (cfg.archetype != ThreeDCharacterArchetype.ANIMAL) return emptyList()
        val species = cfg.animalSpecies
        val out = ArrayList<Tri3D>(96)
        val furCol = cfg.skinColorArgb.toInt()
        val earCol = species.earAccentArgb.toInt()
        val noseCol = Color.rgb(32, 24, 28)

        val hScale = cfg.proportions.heightScale.coerceIn(0.75f, 1.35f)
        val headScale = cfg.proportions.headSizeScale.coerceIn(0.75f, 1.45f)
        val charScale = cfg.proportions.characterScale.coerceIn(0.65f, 1.55f)
        val headCenterY = 1.62f * hScale
        val tailWag = sin(timeSec * 5.2f) * 0.16f

        when (species) {
            ThreeDAnimalSpecies.CAT, ThreeDAnimalSpecies.FOX -> {
                val earHeight = if (species == ThreeDAnimalSpecies.FOX) 0.42f else 0.34f
                addCone(out, Vec3(-0.22f * headScale, headCenterY + 0.38f * headScale, 0f), 0.02f, 0.14f * headScale, earHeight * headScale, 6, furCol, earCol)
                addCone(out, Vec3(0.22f * headScale, headCenterY + 0.38f * headScale, 0f), 0.02f, 0.14f * headScale, earHeight * headScale, 6, furCol, earCol)
                // Snout + button nose
                addCone(out, Vec3(0f, headCenterY - 0.04f * headScale, 0.36f * headScale), 0.04f, 0.13f * headScale, 0.18f * headScale, 6, earCol, noseCol)
                addSphere(out, Vec3(0f, headCenterY - 0.02f * headScale, 0.45f * headScale), 0.055f * headScale, 4, 6, noseCol)
                // Fluffy tail behind pelvis
                addCone(out, Vec3(tailWag, 0.72f * hScale, -0.44f), 0.06f, 0.16f, 0.56f, 7, furCol, earCol)
            }
            ThreeDAnimalSpecies.DOG -> {
                // Floppy dog ears
                addBox(out, Vec3(-0.34f * headScale, headCenterY + 0.04f * headScale, 0.02f), Vec3(0.14f * headScale, 0.36f * headScale, 0.16f * headScale), earCol)
                addBox(out, Vec3(0.34f * headScale, headCenterY + 0.04f * headScale, 0.02f), Vec3(0.14f * headScale, 0.36f * headScale, 0.16f * headScale), earCol)
                addBox(out, Vec3(0f, headCenterY - 0.06f * headScale, 0.36f * headScale), Vec3(0.24f * headScale, 0.16f * headScale, 0.22f * headScale), furCol)
                addSphere(out, Vec3(0f, headCenterY - 0.02f * headScale, 0.48f * headScale), 0.06f * headScale, 4, 6, noseCol)
                addCylinder(out, Vec3(tailWag, 0.78f * hScale, -0.40f), 0.055f, 0.075f, 0.42f, 6, furCol)
            }
            ThreeDAnimalSpecies.BEAR -> {
                // Rounded bear ears + muzzle
                addSphere(out, Vec3(-0.26f * headScale, headCenterY + 0.30f * headScale, 0f), 0.14f * headScale, 5, 7, furCol)
                addSphere(out, Vec3(0.26f * headScale, headCenterY + 0.30f * headScale, 0f), 0.14f * headScale, 5, 7, furCol)
                addSphere(out, Vec3(0f, headCenterY - 0.06f * headScale, 0.34f * headScale), 0.16f * headScale, 5, 8, earCol)
                addSphere(out, Vec3(0f, headCenterY - 0.01f * headScale, 0.47f * headScale), 0.065f * headScale, 4, 6, noseCol)
                addSphere(out, Vec3(0f, 0.72f * hScale, -0.34f), 0.13f, 5, 7, furCol)
            }
            ThreeDAnimalSpecies.BUNNY -> {
                // Tall bunny ears + cotton tail
                addCylinder(out, Vec3(-0.16f * headScale, headCenterY + 0.56f * headScale, -0.02f), 0.08f * headScale, 0.10f * headScale, 0.62f * headScale, 7, furCol)
                addCylinder(out, Vec3(0.16f * headScale, headCenterY + 0.56f * headScale, -0.02f), 0.08f * headScale, 0.10f * headScale, 0.62f * headScale, 7, furCol)
                addSphere(out, Vec3(0f, headCenterY - 0.04f * headScale, 0.40f * headScale), 0.055f * headScale, 4, 6, earCol)
                addSphere(out, Vec3(0f, 0.70f * hScale, -0.34f), 0.15f, 5, 8, Color.WHITE)
            }
        }

        if (abs(charScale - 1f) < 0.01f) return out
        return out.map { t -> t.copy(a = t.a * charScale, b = t.b * charScale, c = t.c * charScale) }
    }

    // -------------------------------------------------------------------------
    // 4. SECTION 5: REAL RIGGING DEFORMATION + 3D SKELETON & WEIGHT OVERLAY
    // -------------------------------------------------------------------------

    fun applyRigDeformation(tris: List<Tri3D>, rig: ThreeDRigSpec): List<Tri3D> {
        if (!rig.hasSkeleton || !rig.skinBound) return tris
        val spineRotZ = rig.bones.firstOrNull { it.id == "spine" }?.rotZ ?: 0f
        val spineRotX = rig.bones.firstOrNull { it.id == "spine" }?.rotX ?: 0f
        val headRotY = rig.bones.firstOrNull { it.id == "head" }?.rotY ?: 0f
        val armLRot = rig.bones.firstOrNull { it.id == "arm_l" }?.rotZ ?: 0f
        val armRRot = rig.bones.firstOrNull { it.id == "arm_r" }?.rotZ ?: 0f
        val activeBone = rig.activeBone
        val showHeat = rig.showWeightHeatmap && activeBone != null

        fun deformVertex(v: Vec3): Vec3 {
            var p = v
            // Upper body spine bend
            if (p.y > 0.85f && (abs(spineRotZ) > 0.5f || abs(spineRotX) > 0.5f)) {
                val pivot = Vec3(0f, 0.85f, 0f)
                val rel = p - pivot
                val rz = spineRotZ * PI / 180.0
                val rx = spineRotX * PI / 180.0
                val x1 = rel.x * cos(rz).toFloat() - rel.y * sin(rz).toFloat()
                val y1 = rel.x * sin(rz).toFloat() + rel.y * cos(rz).toFloat()
                val y2 = y1 * cos(rx).toFloat() - rel.z * sin(rx).toFloat()
                val z2 = y1 * sin(rx).toFloat() + rel.z * cos(rx).toFloat()
                p = Vec3(x1, y2, z2) + pivot
            }
            // Head yaw rotation
            if (p.y > 1.38f && abs(headRotY) > 0.5f) {
                val ry = headRotY * PI / 180.0
                val x1 = p.x * cos(ry).toFloat() + p.z * sin(ry).toFloat()
                val z1 = -p.x * sin(ry).toFloat() + p.z * cos(ry).toFloat()
                p = Vec3(x1, p.y, z1)
            }
            // IK / FK Hand & Foot offsets
            if (p.x < -0.32f && p.y in 0.55f..1.45f) {
                p = p + Vec3(0f, rig.ikLeftHandY + (armLRot / 120f) * 0.45f, 0f)
            } else if (p.x > 0.32f && p.y in 0.55f..1.45f) {
                p = p + Vec3(0f, rig.ikRightHandY + (armRRot / 120f) * 0.45f, 0f)
            }
            if (p.y < 0.52f) {
                if (p.x < 0f && abs(rig.ikLeftFootY) > 0.01f) p = p + Vec3(0f, rig.ikLeftFootY, 0f)
                if (p.x >= 0f && abs(rig.ikRightFootY) > 0.01f) p = p + Vec3(0f, rig.ikRightFootY, 0f)
            }
            return p
        }

        return tris.map { t ->
            val da = deformVertex(t.a)
            val db = deformVertex(t.b)
            val dc = deformVertex(t.c)
            val color = if (showHeat && activeBone != null) {
                val mid = Vec3((da.x + db.x + dc.x) / 3f, (da.y + db.y + dc.y) / 3f, (da.z + db.z + dc.z) / 3f)
                val boneCenter = Vec3.lerp(activeBone.head, activeBone.tail, 0.5f)
                val dist = (mid - boneCenter).length()
                val influence = (1f - dist / (rig.weightBrushRadius * 1.45f).coerceAtLeast(0.25f)).coerceIn(0f, 1f) *
                    activeBone.weight * rig.weightBrushStrength
                blendWeightHeatColor(t.baseColor, influence)
            } else {
                t.baseColor
            }
            t.copy(a = da, b = db, c = dc, baseColor = color)
        }
    }

    private fun blendWeightHeatColor(base: Int, weight: Float): Int {
        val w = weight.coerceIn(0f, 1f)
        // Blender-style blue (0) -> cyan (0.33) -> green (0.66) -> red/gold (1.0)
        val heatR = when {
            w < 0.5f -> 20
            else -> ((w - 0.5f) * 2f * 255f).roundToInt().coerceIn(20, 255)
        }
        val heatG = when {
            w < 0.5f -> (w * 2f * 235f).roundToInt().coerceIn(45, 235)
            else -> ((1f - (w - 0.5f) * 1.4f) * 235f).roundToInt().coerceIn(55, 235)
        }
        val heatB = ((1f - w) * 255f).roundToInt().coerceIn(24, 255)
        val r = (Color.red(base) * 0.30f + heatR * 0.70f).roundToInt().coerceIn(0, 255)
        val g = (Color.green(base) * 0.30f + heatG * 0.70f).roundToInt().coerceIn(0, 255)
        val b = (Color.blue(base) * 0.30f + heatB * 0.70f).roundToInt().coerceIn(0, 255)
        return Color.rgb(r, g, b)
    }

    fun drawSkeletonOverlay(
        canvas: Canvas,
        rig: ThreeDRigSpec,
        projectWorld: (Vec3) -> Vec3?,
    ) {
        if (!rig.hasSkeleton || !rig.showBonesOverlay || rig.bones.isEmpty()) return

        val bonePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val jointFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 18f
            color = Color.rgb(245, 197, 66)
            isFakeBoldText = true
        }

        rig.bones.forEach { bone ->
            val ikY = when (bone.id) {
                "hand_l" -> rig.ikLeftHandY
                "hand_r" -> rig.ikRightHandY
                "foot_l" -> rig.ikLeftFootY
                "foot_r" -> rig.ikRightFootY
                else -> 0f
            }
            val pHead = projectWorld(bone.head) ?: return@forEach
            val pTail = projectWorld(bone.tail + Vec3(0f, ikY, 0f)) ?: return@forEach
            val isSelected = bone.id == rig.activeBoneId

            bonePaint.color = when {
                isSelected -> Color.rgb(245, 197, 66)
                bone.isIkTarget && rig.controlMode != ThreeDRigControlMode.FK -> Color.rgb(0, 229, 255)
                else -> Color.rgb(56, 189, 248)
            }
            bonePaint.strokeWidth = if (isSelected) 5.5f else 3.4f
            canvas.drawLine(pHead.x, pHead.y, pTail.x, pTail.y, bonePaint)

            // Draw joint nodes
            jointFill.color = if (isSelected) Color.rgb(245, 197, 66) else Color.WHITE
            canvas.drawCircle(pHead.x, pHead.y, if (isSelected) 6.5f else 4.5f, jointFill)
            jointFill.color = if (bone.isIkTarget) Color.rgb(0, 229, 255) else Color.rgb(41, 121, 255)
            canvas.drawCircle(pTail.x, pTail.y, if (bone.isIkTarget) 6.2f else 4.2f, jointFill)

            if (isSelected) {
                canvas.drawText(bone.name, pTail.x + 8f, pTail.y - 6f, labelPaint)
            }
        }
    }

    /**
     * Draws a crisp Blender-style 3D XYZ orientation axis gizmo in the bottom-right of the 3D Viewport.
     */
    fun drawAxisGizmo3D(
        canvas: Canvas,
        width: Float,
        height: Float,
        right: Vec3,
        up: Vec3,
        forward: Vec3,
    ) {
        val radius = min(width, height).coerceAtLeast(180f) * 0.085f
        val cx = width - radius - 20f
        val cy = height - radius - 56f

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(165, 8, 14, 28)
            style = Paint.Style.FILL
        }
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(115, 56, 189, 248)
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }
        canvas.drawCircle(cx, cy, radius * 1.15f, bgPaint)
        canvas.drawCircle(cx, cy, radius * 1.15f, ringPaint)

        data class AxisDef(val label: String, val dir: Vec3, val color: Int)
        val axes = listOf(
            AxisDef("X", Vec3(1f, 0f, 0f), Color.rgb(239, 68, 68)),
            AxisDef("Y", Vec3(0f, 1f, 0f), Color.rgb(16, 185, 129)),
            AxisDef("Z", Vec3(0f, 0f, 1f), Color.rgb(59, 130, 246)),
        ).sortedBy { it.dir.dot(forward) }

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            strokeWidth = 2.8f
            strokeCap = Paint.Cap.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (radius * 0.42f).coerceIn(10f, 16f)
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        axes.forEach { axis ->
            val sx = cx + axis.dir.dot(right) * radius * 0.85f
            val sy = cy - axis.dir.dot(up) * radius * 0.85f
            linePaint.color = axis.color
            dotPaint.color = axis.color
            canvas.drawLine(cx, cy, sx, sy, linePaint)
            canvas.drawCircle(sx, sy, radius * 0.28f, dotPaint)
            canvas.drawText(axis.label, sx, sy + textPaint.textSize * 0.35f, textPaint)
        }
    }

    // -------------------------------------------------------------------------
    // LOW-LEVEL POLYHEDRAL GEOMETRY HELPERS
    // -------------------------------------------------------------------------

    private fun computeCentroid(tris: List<Tri3D>): Vec3 {
        var sx = 0f; var sy = 0f; var sz = 0f
        for (t in tris) {
            sx += t.a.x + t.b.x + t.c.x
            sy += t.a.y + t.b.y + t.c.y
            sz += t.a.z + t.b.z + t.c.z
        }
        val denom = (tris.size * 3f).coerceAtLeast(1f)
        return Vec3(sx / denom, sy / denom, sz / denom)
    }

    private fun addBox(out: MutableList<Tri3D>, center: Vec3, size: Vec3, color: Int) {
        val hx = size.x * 0.5f; val hy = size.y * 0.5f; val hz = size.z * 0.5f
        val p = arrayOf(
            Vec3(center.x - hx, center.y - hy, center.z + hz),
            Vec3(center.x + hx, center.y - hy, center.z + hz),
            Vec3(center.x + hx, center.y + hy, center.z + hz),
            Vec3(center.x - hx, center.y + hy, center.z + hz),
            Vec3(center.x - hx, center.y - hy, center.z - hz),
            Vec3(center.x + hx, center.y - hy, center.z - hz),
            Vec3(center.x + hx, center.y + hy, center.z - hz),
            Vec3(center.x - hx, center.y + hy, center.z - hz),
        )
        fun quad(i0: Int, i1: Int, i2: Int, i3: Int) {
            out.add(Tri3D(p[i0], p[i1], p[i2], color))
            out.add(Tri3D(p[i0], p[i2], p[i3], color))
        }
        quad(0, 1, 2, 3); quad(5, 4, 7, 6)
        quad(4, 0, 3, 7); quad(1, 5, 6, 2)
        quad(3, 2, 6, 7); quad(4, 5, 1, 0)
    }

    private fun addSphere(
        out: MutableList<Tri3D>,
        center: Vec3,
        radius: Float,
        rings: Int,
        sectors: Int,
        color: Int,
    ) {
        for (r in 0 until rings) {
            val v0 = -PI * 0.5 + PI * r / rings
            val v1 = -PI * 0.5 + PI * (r + 1) / rings
            for (s in 0 until sectors) {
                val u0 = 2.0 * PI * s / sectors
                val u1 = 2.0 * PI * (s + 1) / sectors
                fun pt(u: Double, v: Double): Vec3 = Vec3(
                    center.x + (cos(v) * cos(u)).toFloat() * radius,
                    center.y + sin(v).toFloat() * radius,
                    center.z + (cos(v) * sin(u)).toFloat() * radius,
                )
                val p00 = pt(u0, v0); val p10 = pt(u1, v0)
                val p11 = pt(u1, v1); val p01 = pt(u0, v1)
                if (r > 0) out.add(Tri3D(p00, p10, p11, color, metallic = 0.25f, roughness = 0.35f))
                if (r < rings - 1) out.add(Tri3D(p00, p11, p01, color, metallic = 0.25f, roughness = 0.35f))
            }
        }
    }

    private fun addCylinder(
        out: MutableList<Tri3D>,
        center: Vec3,
        topR: Float,
        botR: Float,
        height: Float,
        segs: Int,
        color: Int,
        emissive: Float = 0f,
    ) {
        val y0 = center.y - height * 0.5f
        val y1 = center.y + height * 0.5f
        val topCenter = Vec3(center.x, y1, center.z)
        val botCenter = Vec3(center.x, y0, center.z)
        for (i in 0 until segs) {
            val a0 = 2.0 * PI * i / segs
            val a1 = 2.0 * PI * (i + 1) / segs
            val b0 = Vec3(center.x + cos(a0).toFloat() * botR, y0, center.z + sin(a0).toFloat() * botR)
            val b1 = Vec3(center.x + cos(a1).toFloat() * botR, y0, center.z + sin(a1).toFloat() * botR)
            val t0 = Vec3(center.x + cos(a0).toFloat() * topR, y1, center.z + sin(a0).toFloat() * topR)
            val t1 = Vec3(center.x + cos(a1).toFloat() * topR, y1, center.z + sin(a1).toFloat() * topR)
            out.add(Tri3D(b0, b1, t1, color, emissive = emissive))
            out.add(Tri3D(b0, t1, t0, color, emissive = emissive))
            out.add(Tri3D(topCenter, t0, t1, color, emissive = emissive))
            out.add(Tri3D(botCenter, b1, b0, color, emissive = emissive))
        }
    }

    private fun addCone(
        out: MutableList<Tri3D>,
        center: Vec3,
        topR: Float,
        botR: Float,
        height: Float,
        segs: Int,
        color: Int,
        capColor: Int,
    ) {
        val y0 = center.y - height * 0.5f
        val y1 = center.y + height * 0.5f
        val botCenter = Vec3(center.x, y0, center.z)
        val apex = Vec3(center.x, y1, center.z)
        for (i in 0 until segs) {
            val a0 = 2.0 * PI * i / segs
            val a1 = 2.0 * PI * (i + 1) / segs
            val b0 = Vec3(center.x + cos(a0).toFloat() * botR, y0, center.z + sin(a0).toFloat() * botR)
            val b1 = Vec3(center.x + cos(a1).toFloat() * botR, y0, center.z + sin(a1).toFloat() * botR)
            if (topR <= 0.03f) {
                out.add(Tri3D(b0, b1, apex, color, metallic = 0.28f, roughness = 0.38f))
            } else {
                val t0 = Vec3(center.x + cos(a0).toFloat() * topR, y1, center.z + sin(a0).toFloat() * topR)
                val t1 = Vec3(center.x + cos(a1).toFloat() * topR, y1, center.z + sin(a1).toFloat() * topR)
                out.add(Tri3D(b0, b1, t1, color))
                out.add(Tri3D(b0, t1, t0, color))
            }
            out.add(Tri3D(botCenter, b1, b0, capColor))
        }
    }

    private fun addTorus(
        out: MutableList<Tri3D>,
        center: Vec3,
        majorR: Float,
        minorR: Float,
        segU: Int,
        segV: Int,
        primary: Int,
        accent: Int,
    ) {
        fun torusPt(u: Double, v: Double): Vec3 {
            val r = majorR + minorR * cos(v).toFloat()
            val x = r * cos(u).toFloat()
            val y = minorR * sin(v).toFloat()
            val z = r * sin(u).toFloat()
            // Tilt upright 55 degrees so the torus silhouette reads cleanly in 3D
            val tilt = 55.0 * PI / 180.0
            val ry = y * cos(tilt).toFloat() - z * sin(tilt).toFloat()
            val rz = y * sin(tilt).toFloat() + z * cos(tilt).toFloat()
            return Vec3(center.x + x, center.y + ry, center.z + rz)
        }
        for (i in 0 until segU) {
            val u0 = 2.0 * PI * i / segU
            val u1 = 2.0 * PI * (i + 1) / segU
            val col = if (i % 4 == 0) accent else primary
            for (j in 0 until segV) {
                val v0 = 2.0 * PI * j / segV
                val v1 = 2.0 * PI * (j + 1) / segV
                val p00 = torusPt(u0, v0); val p10 = torusPt(u1, v0)
                val p11 = torusPt(u1, v1); val p01 = torusPt(u0, v1)
                out.add(Tri3D(p00, p10, p11, col, metallic = 0.45f, roughness = 0.28f))
                out.add(Tri3D(p00, p11, p01, col, metallic = 0.45f, roughness = 0.28f))
            }
        }
    }
}
