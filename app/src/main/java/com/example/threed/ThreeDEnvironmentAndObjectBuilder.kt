package com.example.threed

import android.graphics.Color
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * PHASE 6 & PHASE 7: Real 3D Environment Scenery Builder (12 Built-in 3D Scenes)
 * and 3D Object Geometry Builder (Cube, Sphere, Cylinder, Plane, Extruded 3D Text,
 * Furniture, Vehicle, Tree, Building, Cartoon Prop).
 */
internal object ThreeDEnvironmentAndObjectBuilder {

    // -------------------------------------------------------------------------
    // PHASE 6: 12 REAL 3D ENVIRONMENTS
    // -------------------------------------------------------------------------

    fun buildEnvironmentTriangles(
        env: ThreeDEnvironmentPreset,
        timeSec: Float,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(220)
        val groundCol = env.groundArgb.toInt()
        val accentCol = env.accentArgb.toInt()

        when (env) {
            ThreeDEnvironmentPreset.STUDIO -> {
                // Raised studio stage circular dais + dual softbox lights on tripods
                addCylinder(out, Vec3(0f, -0.06f, 0f), 2.85f, 3.05f, 0.12f, 14, groundCol, metallic = 0.25f, roughness = 0.50f)
                addCylinder(out, Vec3(0f, -0.005f, 0f), 2.88f, 2.88f, 0.025f, 14, accentCol, emissive = 0.35f)
                for (side in listOf(-1f, 1f)) {
                    val sx = side * 2.55f
                    val sz = -2.15f
                    addCylinder(out, Vec3(sx, 1.05f, sz), 0.04f, 0.055f, 2.1f, 6, Color.rgb(36, 44, 62), metallic = 0.65f, roughness = 0.25f)
                    addBox(out, Vec3(sx, 2.25f, sz), Vec3(0.70f, 0.50f, 0.18f), Color.rgb(24, 30, 44), rotY = -side * 28f, rotX = 12f, metallic = 0.45f)
                    addBox(out, Vec3(sx - side * 0.06f, 2.24f, sz + 0.09f), Vec3(0.58f, 0.40f, 0.04f), Color.rgb(252, 250, 236), rotY = -side * 28f, rotX = 12f, emissive = 0.72f)
                }
            }

            ThreeDEnvironmentPreset.GREEN_SCREEN -> {
                // Pure chroma-key #00B140 floor & cyclorama wall
                val chroma = Color.rgb(0, 177, 64)
                addBox(out, Vec3(0f, -0.06f, 0f), Vec3(10.5f, 0.10f, 10.5f), chroma, metallic = 0f, roughness = 1.0f, emissive = 0.55f)
                addBox(out, Vec3(0f, 2.6f, -3.6f), Vec3(10.5f, 5.4f, 0.12f), chroma, metallic = 0f, roughness = 1.0f, emissive = 0.55f)
            }

            ThreeDEnvironmentPreset.VILLAGE -> {
                // Lush meadow floor, winding dirt path, 2 village cottages with pitched roofs, hills & trees
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(11.0f, 0.14f, 11.0f), groundCol, metallic = 0.04f, roughness = 0.88f)
                addBox(out, Vec3(0f, 0.005f, 0.2f), Vec3(1.55f, 0.02f, 9.0f), Color.rgb(194, 154, 108), metallic = 0.02f, roughness = 0.92f)
                // Background hills
                addEllipsoid(out, Vec3(-2.6f, 0.05f, -4.4f), 2.5f, 1.35f, 1.8f, 5, 8, Color.rgb(66, 134, 68), metallic = 0.04f, roughness = 0.85f)
                addEllipsoid(out, Vec3(2.8f, 0.05f, -4.7f), 2.8f, 1.55f, 1.9f, 5, 8, Color.rgb(58, 122, 62), metallic = 0.04f, roughness = 0.85f)
                // Village cottages
                buildCottage(out, Vec3(-2.3f, 0f, -2.5f), wallCol = Color.rgb(242, 224, 194), roofCol = Color.rgb(192, 82, 46), scale = 1.0f)
                buildCottage(out, Vec3(2.35f, 0f, -2.8f), wallCol = Color.rgb(232, 212, 180), roofCol = Color.rgb(168, 72, 40), scale = 0.88f)
                // Village trees & wooden fence
                buildTreeGeometry(out, Vec3(-3.3f, 0f, -1.2f), Color.rgb(46, 136, 58), Color.rgb(112, 74, 44), 1.05f)
                buildTreeGeometry(out, Vec3(3.2f, 0f, -1.4f), Color.rgb(52, 146, 62), Color.rgb(112, 74, 44), 0.95f)
                for (i in -3..3) {
                    if (abs(i) >= 2) {
                        addBox(out, Vec3(i * 0.95f, 0.30f, -1.75f), Vec3(0.08f, 0.60f, 0.08f), Color.rgb(138, 92, 52))
                    }
                }
            }

            ThreeDEnvironmentPreset.CITY -> {
                // Asphalt road, yellow lane lines, 5 skyscrapers with glowing windows & streetlamps
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(11.5f, 0.14f, 11.5f), groundCol, metallic = 0.10f, roughness = 0.78f)
                for (z in -3..3) {
                    addBox(out, Vec3(0f, 0.01f, z * 1.15f), Vec3(0.14f, 0.02f, 0.55f), Color.rgb(245, 197, 66), emissive = 0.25f)
                }
                buildBuildingGeometry(out, Vec3(-3.2f, 0f, -3.4f), Color.rgb(44, 58, 86), Color.rgb(245, 197, 66), width = 1.35f, height = 3.8f, depth = 1.35f)
                buildBuildingGeometry(out, Vec3(-1.45f, 0f, -4.0f), Color.rgb(34, 46, 72), Color.rgb(56, 189, 248), width = 1.45f, height = 4.9f, depth = 1.35f)
                buildBuildingGeometry(out, Vec3(0.55f, 0f, -4.2f), Color.rgb(52, 66, 98), Color.rgb(245, 197, 66), width = 1.50f, height = 4.2f, depth = 1.40f)
                buildBuildingGeometry(out, Vec3(2.45f, 0f, -3.6f), Color.rgb(38, 52, 82), Color.rgb(96, 165, 250), width = 1.45f, height = 5.1f, depth = 1.35f)
                buildBuildingGeometry(out, Vec3(3.8f, 0f, -2.5f), Color.rgb(48, 60, 88), Color.rgb(245, 197, 66), width = 1.25f, height = 3.2f, depth = 1.25f)
            }

            ThreeDEnvironmentPreset.SCHOOL -> {
                // School courtyard, red brick main building with roof bell tower, entrance arch & flagpole
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(11.0f, 0.14f, 11.0f), groundCol, metallic = 0.04f, roughness = 0.86f)
                addBox(out, Vec3(0f, 0.008f, 0.0f), Vec3(2.2f, 0.02f, 8.0f), Color.rgb(180, 186, 196), roughness = 0.80f)
                // Main school building
                addBox(out, Vec3(0f, 1.35f, -3.4f), Vec3(5.6f, 2.7f, 1.8f), Color.rgb(186, 74, 62), roughness = 0.78f)
                // Pitched roof & bell tower
                addBox(out, Vec3(0f, 2.82f, -3.4f), Vec3(5.9f, 0.28f, 2.0f), Color.rgb(56, 68, 92), roughness = 0.65f)
                addBox(out, Vec3(0f, 3.45f, -3.2f), Vec3(1.1f, 1.05f, 1.1f), Color.rgb(242, 236, 224), roughness = 0.60f)
                addCone(out, Vec3(0f, 4.35f, -3.2f), 0.05f, 0.85f, 0.85f, 4, Color.rgb(42, 54, 78))
                // Entrance doorway + windows
                addBox(out, Vec3(0f, 0.72f, -2.48f), Vec3(0.95f, 1.44f, 0.08f), Color.rgb(92, 56, 36))
                for (wx in listOf(-1.85f, -1.0f, 1.0f, 1.85f)) {
                    addBox(out, Vec3(wx, 1.75f, -2.48f), Vec3(0.52f, 0.56f, 0.06f), Color.rgb(190, 230, 255), emissive = 0.25f)
                    addBox(out, Vec3(wx, 0.90f, -2.48f), Vec3(0.52f, 0.56f, 0.06f), Color.rgb(190, 230, 255), emissive = 0.25f)
                }
                // Flagpole
                addCylinder(out, Vec3(-2.6f, 1.7f, -1.5f), 0.04f, 0.05f, 3.4f, 6, Color.rgb(218, 224, 234), metallic = 0.7f, roughness = 0.25f)
                addBox(out, Vec3(-2.15f, 3.05f, -1.5f), Vec3(0.85f, 0.48f, 0.04f), Color.rgb(245, 197, 66), rotY = sin(timeSec * 3f) * 8f)
            }

            ThreeDEnvironmentPreset.CLASSROOM -> {
                // Wood floor, back & side walls, 3D green chalkboard with chalk ledge, teacher desk & student desks
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(9.5f, 0.14f, 9.5f), groundCol, roughness = 0.72f)
                addBox(out, Vec3(0f, 2.1f, -3.1f), Vec3(9.5f, 4.4f, 0.18f), Color.rgb(228, 224, 210), roughness = 0.85f)
                addBox(out, Vec3(-4.6f, 2.1f, 0.5f), Vec3(0.18f, 4.4f, 7.6f), Color.rgb(214, 210, 196), roughness = 0.85f)
                // Green chalkboard with wood frame
                addBox(out, Vec3(0f, 1.85f, -2.96f), Vec3(3.8f, 1.65f, 0.08f), Color.rgb(122, 80, 44))
                addBox(out, Vec3(0f, 1.85f, -2.91f), Vec3(3.55f, 1.42f, 0.06f), Color.rgb(24, 88, 54), roughness = 0.82f)
                // Student desks
                buildDesk(out, Vec3(-1.75f, 0f, -1.35f))
                buildDesk(out, Vec3(1.75f, 0f, -1.35f))
            }

            ThreeDEnvironmentPreset.HOME -> {
                // Warm living room walls, wood floor, rug, 3D sofa, coffee table, framed art & floor lamp
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(9.5f, 0.14f, 9.5f), groundCol, roughness = 0.68f)
                addBox(out, Vec3(0f, 2.1f, -3.1f), Vec3(9.5f, 4.4f, 0.18f), Color.rgb(238, 228, 212), roughness = 0.84f)
                addBox(out, Vec3(0f, 0.01f, -0.4f), Vec3(3.8f, 0.02f, 2.4f), Color.rgb(168, 72, 62), roughness = 0.90f)
                // 3D Sofa
                addBox(out, Vec3(0f, 0.36f, -2.2f), Vec3(2.8f, 0.44f, 0.95f), Color.rgb(52, 86, 134), roughness = 0.82f)
                addBox(out, Vec3(0f, 0.82f, -2.56f), Vec3(2.8f, 0.68f, 0.28f), Color.rgb(44, 74, 118), roughness = 0.82f)
                addBox(out, Vec3(-1.32f, 0.56f, -2.2f), Vec3(0.24f, 0.56f, 0.95f), Color.rgb(44, 74, 118))
                addBox(out, Vec3(1.32f, 0.56f, -2.2f), Vec3(0.24f, 0.56f, 0.95f), Color.rgb(44, 74, 118))
                // Framed wall painting
                addBox(out, Vec3(0f, 2.15f, -2.96f), Vec3(1.65f, 1.05f, 0.07f), Color.rgb(212, 168, 66), metallic = 0.5f)
                addBox(out, Vec3(0f, 2.15f, -2.92f), Vec3(1.42f, 0.82f, 0.05f), Color.rgb(56, 152, 214))
                // Floor lamp
                addCylinder(out, Vec3(2.35f, 1.05f, -2.2f), 0.04f, 0.05f, 2.1f, 6, Color.rgb(64, 70, 82), metallic = 0.6f)
                addCone(out, Vec3(2.35f, 2.15f, -2.2f), 0.22f, 0.42f, 0.48f, 8, Color.rgb(254, 240, 198), emissive = 0.45f)
            }

            ThreeDEnvironmentPreset.BEDROOM -> {
                // Cozy bedroom walls, 3D bed with headboard & pillows, nightstand with lamp, window frame
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(9.5f, 0.14f, 9.5f), groundCol, roughness = 0.72f)
                addBox(out, Vec3(0f, 2.1f, -3.1f), Vec3(9.5f, 4.4f, 0.18f), Color.rgb(62, 68, 108), roughness = 0.82f)
                // 3D Bed
                addBox(out, Vec3(-0.9f, 0.34f, -2.0f), Vec3(2.15f, 0.46f, 1.85f), Color.rgb(122, 84, 54))
                addBox(out, Vec3(-0.9f, 0.58f, -1.96f), Vec3(2.02f, 0.24f, 1.72f), Color.rgb(99, 102, 241), roughness = 0.85f)
                addBox(out, Vec3(-0.9f, 0.92f, -2.88f), Vec3(2.18f, 1.15f, 0.16f), Color.rgb(96, 64, 40))
                addBox(out, Vec3(-1.35f, 0.76f, -2.52f), Vec3(0.68f, 0.18f, 0.42f), Color.rgb(245, 248, 255))
                addBox(out, Vec3(-0.45f, 0.76f, -2.52f), Vec3(0.68f, 0.18f, 0.42f), Color.rgb(245, 248, 255))
                // Nightstand + glowing lamp
                addBox(out, Vec3(1.15f, 0.34f, -2.45f), Vec3(0.76f, 0.68f, 0.65f), Color.rgb(112, 76, 48))
                addCone(out, Vec3(1.15f, 0.96f, -2.45f), 0.16f, 0.30f, 0.36f, 8, Color.rgb(254, 232, 168), emissive = 0.55f)
                // Night window
                addBox(out, Vec3(2.5f, 2.05f, -2.96f), Vec3(1.55f, 1.35f, 0.08f), Color.rgb(220, 226, 238))
                addBox(out, Vec3(2.5f, 2.05f, -2.91f), Vec3(1.34f, 1.14f, 0.05f), Color.rgb(22, 34, 72), emissive = 0.22f)
            }

            ThreeDEnvironmentPreset.STREET -> {
                // Road, crosswalk stripes, sidewalks, storefronts with awnings & streetlamps
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(11.5f, 0.14f, 11.5f), groundCol, roughness = 0.80f)
                addBox(out, Vec3(0f, 0.04f, -2.35f), Vec3(11.5f, 0.16f, 2.4f), Color.rgb(148, 156, 168), roughness = 0.84f)
                // Crosswalk stripes
                for (i in -2..2) {
                    addBox(out, Vec3(i * 0.72f, 0.01f, 0.8f), Vec3(0.38f, 0.02f, 1.35f), Color.rgb(242, 245, 250))
                }
                // Storefronts with awnings
                addBox(out, Vec3(-2.1f, 1.45f, -3.5f), Vec3(2.6f, 2.9f, 1.6f), Color.rgb(198, 114, 76))
                addBox(out, Vec3(-2.1f, 1.75f, -2.50f), Vec3(2.5f, 0.22f, 0.65f), Color.rgb(220, 54, 54), rotX = 18f)
                addBox(out, Vec3(2.1f, 1.65f, -3.5f), Vec3(2.6f, 3.3f, 1.6f), Color.rgb(74, 108, 152))
                addBox(out, Vec3(2.1f, 1.80f, -2.50f), Vec3(2.5f, 0.22f, 0.65f), Color.rgb(245, 197, 66), rotX = 18f)
                // Streetlamps
                for (lx in listOf(-2.8f, 2.8f)) {
                    addCylinder(out, Vec3(lx, 1.35f, -1.55f), 0.05f, 0.06f, 2.7f, 6, Color.rgb(42, 48, 60), metallic = 0.6f)
                    addEllipsoid(out, Vec3(lx, 2.75f, -1.55f), 0.18f, 0.18f, 0.18f, 4, 7, Color.rgb(255, 240, 178), emissive = 0.75f)
                }
            }

            ThreeDEnvironmentPreset.GARDEN -> {
                // Manicured lawn, stepping stones, colorful flower bushes, park bench & white fence
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(11.0f, 0.14f, 11.0f), groundCol, roughness = 0.88f)
                for (z in -2..2) {
                    addCylinder(out, Vec3(0f, 0.01f, z * 0.95f), 0.42f, 0.44f, 0.04f, 7, Color.rgb(194, 198, 206))
                }
                // Park bench
                addBox(out, Vec3(-1.85f, 0.42f, -1.95f), Vec3(1.55f, 0.10f, 0.52f), Color.rgb(138, 86, 46))
                addBox(out, Vec3(-1.85f, 0.78f, -2.18f), Vec3(1.55f, 0.42f, 0.08f), Color.rgb(138, 86, 46))
                // Flower bushes
                val flowerColors = listOf(Color.rgb(236, 72, 153), Color.rgb(250, 204, 21), Color.rgb(168, 85, 247))
                listOf(Vec3(-2.6f, 0.35f, -2.6f), Vec3(2.2f, 0.35f, -2.4f), Vec3(2.9f, 0.35f, -1.4f)).forEachIndexed { idx, p ->
                    addEllipsoid(out, p, 0.68f, 0.46f, 0.62f, 4, 7, Color.rgb(34, 134, 58))
                    addEllipsoid(out, p + Vec3(0f, 0.34f, 0.25f), 0.15f, 0.14f, 0.15f, 4, 6, flowerColors[idx % flowerColors.size], emissive = 0.18f)
                    addEllipsoid(out, p + Vec3(-0.32f, 0.24f, 0.28f), 0.13f, 0.13f, 0.13f, 4, 6, flowerColors[(idx + 1) % flowerColors.size], emissive = 0.18f)
                }
                // White picket fence
                for (i in -4..4) {
                    addBox(out, Vec3(i * 0.85f, 0.42f, -3.25f), Vec3(0.14f, 0.84f, 0.06f), Color.rgb(245, 248, 252))
                }
                addBox(out, Vec3(0f, 0.56f, -3.22f), Vec3(7.2f, 0.09f, 0.06f), Color.rgb(236, 240, 246))
            }

            ThreeDEnvironmentPreset.MOUNTAIN -> {
                // Alpine plateau, 4 snow-capped 3D mountain peaks & pine trees
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(12.0f, 0.14f, 12.0f), groundCol, roughness = 0.88f)
                val peaks = listOf(
                    Triple(Vec3(-2.8f, 0f, -4.4f), 2.1f, 3.8f),
                    Triple(Vec3(0.1f, 0f, -5.0f), 2.6f, 4.9f),
                    Triple(Vec3(2.9f, 0f, -4.3f), 2.2f, 4.1f),
                    Triple(Vec3(-4.2f, 0f, -3.2f), 1.6f, 2.7f),
                )
                peaks.forEach { (base, rad, h) ->
                    addCone(out, Vec3(base.x, h * 0.5f, base.z), 0.12f, rad, h, 7, Color.rgb(98, 114, 134), roughness = 0.82f)
                    addCone(out, Vec3(base.x, h * 0.84f, base.z), 0.04f, rad * 0.36f, h * 0.34f, 7, Color.rgb(244, 248, 255), roughness = 0.55f)
                }
                buildPineTree(out, Vec3(-2.4f, 0f, -2.0f), 1.15f)
                buildPineTree(out, Vec3(2.5f, 0f, -2.1f), 1.05f)
            }

            ThreeDEnvironmentPreset.FOREST -> {
                // Forest clearing floor, 7 layered 3D pine/oak trees & boulders
                addBox(out, Vec3(0f, -0.08f, 0f), Vec3(12.0f, 0.14f, 12.0f), groundCol, roughness = 0.90f)
                buildPineTree(out, Vec3(-2.9f, 0f, -2.5f), 1.35f)
                buildPineTree(out, Vec3(-1.3f, 0f, -3.6f), 1.50f)
                buildTreeGeometry(out, Vec3(0.4f, 0f, -3.8f), Color.rgb(34, 118, 52), Color.rgb(92, 62, 38), 1.40f)
                buildPineTree(out, Vec3(2.2f, 0f, -3.2f), 1.45f)
                buildTreeGeometry(out, Vec3(3.1f, 0f, -1.6f), Color.rgb(42, 128, 56), Color.rgb(96, 66, 40), 1.15f)
                buildPineTree(out, Vec3(-3.3f, 0f, -1.0f), 1.10f)
                // Boulders
                addEllipsoid(out, Vec3(-1.9f, 0.24f, -1.8f), 0.48f, 0.30f, 0.42f, 4, 7, Color.rgb(112, 120, 128), roughness = 0.88f)
                addEllipsoid(out, Vec3(2.1f, 0.20f, -1.5f), 0.38f, 0.24f, 0.34f, 4, 7, Color.rgb(104, 112, 120), roughness = 0.88f)
            }
        }
        return out
    }

    // -------------------------------------------------------------------------
    // PHASE 7: 11 REAL 3D OBJECTS & PROPS (WITH PHASE 8 ANIMATION KINEMATICS)
    // -------------------------------------------------------------------------

    fun buildObjectTriangles(
        layer: ThreeDLayerSpec,
        action: ThreeDActionPreset,
        timeSec: Float,
    ): List<Tri3D> {
        val out = ArrayList<Tri3D>(180)
        val primary = layer.primaryColorArgb.toInt()
        val accent = layer.accentColorArgb.toInt()

        // Apply Phase 8 procedural object animation offset/spin
        val (offX, offY, offZ, animRotX, animRotY, animRotZ) = computeObjectActionMotion(action, timeSec)
        val raw = ArrayList<Tri3D>(160)

        when (layer.objectType) {
            ThreeDObjectType.CUBE -> {
                addBox(raw, Vec3(0f, 0.60f, 0f), Vec3(1.15f, 1.15f, 1.15f), primary, metallic = 0.35f, roughness = 0.35f)
                addBox(raw, Vec3(0f, 0.60f, 0f), Vec3(1.20f, 0.16f, 1.20f), accent, metallic = 0.60f, roughness = 0.22f, emissive = 0.16f)
            }
            ThreeDObjectType.SPHERE -> {
                addEllipsoid(raw, Vec3(0f, 0.68f, 0f), 0.66f, 0.66f, 0.66f, 8, 12, primary, metallic = 0.42f, roughness = 0.25f)
                addCylinder(raw, Vec3(0f, 0.68f, 0f), 0.72f, 0.72f, 0.08f, 12, accent, rotX = 24f, metallic = 0.65f, emissive = 0.22f)
            }
            ThreeDObjectType.CYLINDER -> {
                addCylinder(raw, Vec3(0f, 0.72f, 0f), 0.50f, 0.50f, 1.40f, 12, primary, metallic = 0.35f, roughness = 0.35f)
                addCylinder(raw, Vec3(0f, 1.40f, 0f), 0.54f, 0.54f, 0.10f, 12, accent, metallic = 0.60f, roughness = 0.20f)
                addCylinder(raw, Vec3(0f, 0.06f, 0f), 0.54f, 0.54f, 0.10f, 12, accent, metallic = 0.60f, roughness = 0.20f)
            }
            ThreeDObjectType.PLANE -> {
                addBox(raw, Vec3(0f, 0.04f, 0f), Vec3(2.40f, 0.06f, 1.80f), primary, metallic = 0.18f, roughness = 0.60f)
                addBox(raw, Vec3(0f, 0.075f, 0f), Vec3(2.26f, 0.02f, 1.66f), accent, metallic = 0.25f, roughness = 0.45f)
            }
            ThreeDObjectType.TEXT_3D -> {
                buildExtruded3DText(raw, layer.text3DContent.ifBlank { "NCC PRO" }, primary, accent)
            }
            ThreeDObjectType.FURNITURE -> {
                // 3D Modern Armchair + Side Table
                val wood = Color.rgb(112, 74, 42)
                for (lx in listOf(-0.46f, 0.46f)) {
                    for (lz in listOf(-0.40f, 0.40f)) {
                        addCylinder(raw, Vec3(lx, 0.20f, lz), 0.05f, 0.04f, 0.40f, 6, wood)
                    }
                }
                addBox(raw, Vec3(0f, 0.46f, 0f), Vec3(1.10f, 0.24f, 0.94f), primary, roughness = 0.78f)
                addBox(raw, Vec3(0f, 0.92f, -0.38f), Vec3(1.10f, 0.74f, 0.20f), primary, roughness = 0.78f)
                addBox(raw, Vec3(-0.50f, 0.66f, 0.02f), Vec3(0.16f, 0.34f, 0.90f), accent, roughness = 0.70f)
                addBox(raw, Vec3(0.50f, 0.66f, 0.02f), Vec3(0.16f, 0.34f, 0.90f), accent, roughness = 0.70f)
            }
            ThreeDObjectType.VEHICLE -> {
                // 3D Cartoon Coupe Car (chassis, cabin, windshield, headlights, 4 wheels)
                addBox(raw, Vec3(0f, 0.42f, 0f), Vec3(1.18f, 0.44f, 2.05f), primary, metallic = 0.55f, roughness = 0.22f)
                addBox(raw, Vec3(0f, 0.80f, -0.08f), Vec3(0.98f, 0.42f, 1.05f), primary, metallic = 0.55f, roughness = 0.22f)
                addBox(raw, Vec3(0f, 0.80f, 0.46f), Vec3(0.86f, 0.32f, 0.06f), Color.rgb(174, 226, 255), metallic = 0.65f, roughness = 0.14f)
                addBox(raw, Vec3(-0.36f, 0.46f, 1.04f), Vec3(0.22f, 0.14f, 0.05f), accent, emissive = 0.70f)
                addBox(raw, Vec3(0.36f, 0.46f, 1.04f), Vec3(0.22f, 0.14f, 0.05f), accent, emissive = 0.70f)
                val tireCol = Color.rgb(24, 28, 36)
                for (wx in listOf(-0.62f, 0.62f)) {
                    for (wz in listOf(-0.58f, 0.58f)) {
                        addCylinder(raw, Vec3(wx, 0.22f, wz), 0.22f, 0.22f, 0.18f, 8, tireCol, rotZ = 90f, roughness = 0.82f)
                    }
                }
            }
            ThreeDObjectType.TREE -> {
                buildTreeGeometry(raw, Vec3(0f, 0f, 0f), primary, accent, 1.25f)
            }
            ThreeDObjectType.BUILDING -> {
                buildBuildingGeometry(raw, Vec3(0f, 0f, 0f), primary, accent, width = 1.45f, height = 2.65f, depth = 1.35f)
            }
            ThreeDObjectType.CARTOON_PROP -> {
                // 3D Stylized Crate + Glowing Star Crest Prop
                addBox(raw, Vec3(0f, 0.52f, 0f), Vec3(1.02f, 1.02f, 1.02f), primary, roughness = 0.55f)
                addBox(raw, Vec3(0f, 0.52f, 0f), Vec3(1.08f, 0.16f, 1.08f), accent, metallic = 0.55f)
                addBox(raw, Vec3(0f, 0.52f, 0f), Vec3(0.16f, 1.08f, 1.08f), accent, metallic = 0.55f)
                addCone(raw, Vec3(0f, 1.34f, 0f), 0.04f, 0.34f, 0.56f, 5, accent, rotY = (timeSec * 65f) % 360f, metallic = 0.75f, emissive = 0.30f)
            }
            ThreeDObjectType.CUSTOM_MODEL -> {
                addBox(raw, Vec3(0f, 0.60f, 0f), Vec3(1.05f, 1.05f, 1.05f), primary, metallic = 0.45f, roughness = 0.30f)
            }
            ThreeDObjectType.CHAIR -> {
                // 3D Wooden Studio Chair (4 legs, seat cushion, vertical backrest slats)
                val darkWood = Color.rgb(92, 56, 32)
                for (lx in listOf(-0.34f, 0.34f)) {
                    for (lz in listOf(-0.32f, 0.32f)) {
                        addCylinder(raw, Vec3(lx, 0.26f, lz), 0.042f, 0.036f, 0.52f, 6, darkWood, roughness = 0.72f)
                    }
                }
                addBox(raw, Vec3(0f, 0.56f, 0f), Vec3(0.84f, 0.12f, 0.80f), primary, roughness = 0.68f)
                addBox(raw, Vec3(0f, 0.63f, 0f), Vec3(0.76f, 0.06f, 0.72f), accent, roughness = 0.78f)
                addBox(raw, Vec3(-0.34f, 1.02f, -0.35f), Vec3(0.09f, 0.84f, 0.09f), darkWood)
                addBox(raw, Vec3(0.34f, 1.02f, -0.35f), Vec3(0.09f, 0.84f, 0.09f), darkWood)
                addBox(raw, Vec3(0f, 1.32f, -0.35f), Vec3(0.78f, 0.22f, 0.09f), primary)
                addBox(raw, Vec3(0f, 0.96f, -0.35f), Vec3(0.62f, 0.14f, 0.07f), primary)
            }
            ThreeDObjectType.TABLE -> {
                // 3D Dining / Studio Table
                addBox(raw, Vec3(0f, 0.84f, 0f), Vec3(1.80f, 0.12f, 1.08f), primary, roughness = 0.58f)
                addBox(raw, Vec3(0f, 0.75f, 0f), Vec3(1.62f, 0.08f, 0.92f), accent, metallic = 0.35f)
                for (lx in listOf(-0.76f, 0.76f)) {
                    for (lz in listOf(-0.42f, 0.42f)) {
                        addCylinder(raw, Vec3(lx, 0.39f, lz), 0.05f, 0.045f, 0.78f, 7, accent, metallic = 0.45f)
                    }
                }
            }
            ThreeDObjectType.HOUSE -> {
                buildCottage(raw, Vec3(0f, 0f, 0f), wallCol = primary, roofCol = accent, scale = 1.15f)
                addBox(raw, Vec3(0.45f, 2.35f, -0.25f), Vec3(0.28f, 0.65f, 0.28f), Color.rgb(120, 62, 48))
            }
            ThreeDObjectType.CAR -> {
                // 3D Sport Sedan Car
                addBox(raw, Vec3(0f, 0.44f, 0f), Vec3(1.24f, 0.42f, 2.20f), primary, metallic = 0.62f, roughness = 0.20f)
                addBox(raw, Vec3(0f, 0.82f, -0.06f), Vec3(1.04f, 0.40f, 1.12f), primary, metallic = 0.62f, roughness = 0.20f)
                addBox(raw, Vec3(0f, 0.82f, 0.52f), Vec3(0.92f, 0.30f, 0.06f), Color.rgb(168, 224, 255), metallic = 0.72f, roughness = 0.12f)
                addBox(raw, Vec3(0f, 0.82f, -0.63f), Vec3(0.92f, 0.28f, 0.06f), Color.rgb(148, 200, 240), metallic = 0.70f, roughness = 0.14f)
                addBox(raw, Vec3(-0.40f, 0.48f, 1.12f), Vec3(0.24f, 0.13f, 0.05f), accent, emissive = 0.75f)
                addBox(raw, Vec3(0.40f, 0.48f, 1.12f), Vec3(0.24f, 0.13f, 0.05f), accent, emissive = 0.75f)
                addBox(raw, Vec3(-0.40f, 0.48f, -1.12f), Vec3(0.24f, 0.12f, 0.05f), Color.rgb(239, 68, 68), emissive = 0.55f)
                addBox(raw, Vec3(0.40f, 0.48f, -1.12f), Vec3(0.24f, 0.12f, 0.05f), Color.rgb(239, 68, 68), emissive = 0.55f)
                val tire = Color.rgb(20, 24, 34)
                for (wx in listOf(-0.65f, 0.65f)) {
                    for (wz in listOf(-0.64f, 0.64f)) {
                        addCylinder(raw, Vec3(wx, 0.24f, wz), 0.24f, 0.24f, 0.20f, 9, tire, rotZ = 90f, roughness = 0.85f)
                        addCylinder(raw, Vec3(wx * 1.03f, 0.24f, wz), 0.12f, 0.12f, 0.18f, 7, accent, rotZ = 90f, metallic = 0.80f)
                    }
                }
            }
            ThreeDObjectType.BIKE -> {
                // 3D Stylized Motorcycle / Sport Bike
                val tire = Color.rgb(22, 26, 36)
                addCylinder(raw, Vec3(0f, 0.34f, -0.68f), 0.34f, 0.34f, 0.14f, 10, tire, rotZ = 90f, roughness = 0.82f)
                addCylinder(raw, Vec3(0f, 0.34f, 0.68f), 0.34f, 0.34f, 0.14f, 10, tire, rotZ = 90f, roughness = 0.82f)
                addBox(raw, Vec3(0f, 0.62f, 0f), Vec3(0.26f, 0.32f, 1.15f), primary, metallic = 0.55f, roughness = 0.25f)
                addBox(raw, Vec3(0f, 0.84f, -0.22f), Vec3(0.28f, 0.12f, 0.56f), Color.rgb(28, 34, 48), roughness = 0.78f)
                addCylinder(raw, Vec3(0f, 0.72f, 0.52f), 0.045f, 0.045f, 0.72f, 6, accent, rotX = -24f, metallic = 0.75f)
                addBox(raw, Vec3(0f, 1.02f, 0.44f), Vec3(0.76f, 0.06f, 0.06f), accent, metallic = 0.75f)
                addEllipsoid(raw, Vec3(0f, 0.90f, 0.64f), 0.11f, 0.11f, 0.11f, 4, 7, Color.rgb(254, 240, 178), emissive = 0.75f)
            }
            ThreeDObjectType.PHONE -> {
                // 3D Smartphone with glowing screen & camera island
                addBox(raw, Vec3(0f, 0.78f, 0f), Vec3(0.68f, 1.26f, 0.10f), primary, metallic = 0.68f, roughness = 0.20f)
                addBox(raw, Vec3(0f, 0.78f, 0.055f), Vec3(0.60f, 1.14f, 0.02f), accent, metallic = 0.35f, roughness = 0.15f, emissive = 0.42f)
                addBox(raw, Vec3(-0.18f, 1.14f, -0.065f), Vec3(0.22f, 0.26f, 0.04f), Color.rgb(15, 23, 42), metallic = 0.75f)
            }
            ThreeDObjectType.LAPTOP -> {
                // 3D Studio Laptop (keyboard base + angled glowing lid)
                addBox(raw, Vec3(0f, 0.08f, 0.14f), Vec3(1.36f, 0.08f, 0.92f), primary, metallic = 0.65f, roughness = 0.24f)
                addBox(raw, Vec3(0f, 0.125f, 0.08f), Vec3(1.18f, 0.02f, 0.56f), Color.rgb(18, 24, 38), roughness = 0.70f)
                addBox(raw, Vec3(0f, 0.54f, -0.36f), Vec3(1.36f, 0.86f, 0.06f), primary, rotX = -16f, metallic = 0.65f, roughness = 0.24f)
                addBox(raw, Vec3(0f, 0.54f, -0.32f), Vec3(1.24f, 0.74f, 0.03f), accent, rotX = -16f, emissive = 0.45f)
            }
            ThreeDObjectType.BALL -> {
                // 3D Striped Sports Ball
                addEllipsoid(raw, Vec3(0f, 0.56f, 0f), 0.54f, 0.54f, 0.54f, 8, 12, primary, metallic = 0.22f, roughness = 0.36f)
                addCylinder(raw, Vec3(0f, 0.56f, 0f), 0.555f, 0.555f, 0.11f, 12, accent, roughness = 0.38f)
                addCylinder(raw, Vec3(0f, 0.56f, 0f), 0.555f, 0.555f, 0.11f, 12, accent, rotZ = 90f, roughness = 0.38f)
            }
            ThreeDObjectType.DOOR -> {
                // 3D Architectural Door in Frame with Gold Handle
                val frameCol = Color.rgb(66, 38, 22)
                addBox(raw, Vec3(-0.62f, 1.05f, 0f), Vec3(0.12f, 2.10f, 0.18f), frameCol)
                addBox(raw, Vec3(0.62f, 1.05f, 0f), Vec3(0.12f, 2.10f, 0.18f), frameCol)
                addBox(raw, Vec3(0f, 2.12f, 0f), Vec3(1.36f, 0.14f, 0.18f), frameCol)
                addBox(raw, Vec3(0f, 1.02f, 0f), Vec3(1.12f, 2.02f, 0.10f), primary, roughness = 0.68f)
                addBox(raw, Vec3(0f, 1.48f, 0.06f), Vec3(0.76f, 0.62f, 0.03f), frameCol)
                addBox(raw, Vec3(0f, 0.62f, 0.06f), Vec3(0.76f, 0.62f, 0.03f), frameCol)
                addEllipsoid(raw, Vec3(0.42f, 0.98f, 0.09f), 0.065f, 0.065f, 0.065f, 4, 7, accent, metallic = 0.85f, roughness = 0.18f)
            }
            ThreeDObjectType.WINDOW -> {
                // 3D Framed Window with Mullions & Reflective Sky Glass
                addBox(raw, Vec3(0f, 1.25f, 0f), Vec3(1.56f, 1.36f, 0.14f), primary, roughness = 0.55f)
                addBox(raw, Vec3(0f, 1.25f, 0.02f), Vec3(1.36f, 1.16f, 0.06f), accent, metallic = 0.60f, roughness = 0.14f, emissive = 0.34f)
                addBox(raw, Vec3(0f, 1.25f, 0.06f), Vec3(0.08f, 1.18f, 0.06f), primary)
                addBox(raw, Vec3(0f, 1.25f, 0.06f), Vec3(1.38f, 0.08f, 0.06f), primary)
                addBox(raw, Vec3(0f, 0.54f, 0.08f), Vec3(1.70f, 0.10f, 0.24f), primary)
            }
            ThreeDObjectType.ROAD -> {
                // 3D Modular Road Segment with Curbs & Dashed Yellow Center Line
                addBox(raw, Vec3(0f, 0.04f, 0f), Vec3(2.80f, 0.08f, 4.40f), primary, roughness = 0.84f)
                addBox(raw, Vec3(-1.44f, 0.09f, 0f), Vec3(0.18f, 0.14f, 4.40f), Color.rgb(156, 163, 175), roughness = 0.78f)
                addBox(raw, Vec3(1.44f, 0.09f, 0f), Vec3(0.18f, 0.14f, 4.40f), Color.rgb(156, 163, 175), roughness = 0.78f)
                for (z in listOf(-1.45f, 0f, 1.45f)) {
                    addBox(raw, Vec3(0f, 0.088f, z), Vec3(0.14f, 0.02f, 0.82f), accent, emissive = 0.22f)
                }
            }
        }

        // Transform animated object vertices
        val hasAnim = offX != 0f || offY != 0f || offZ != 0f || animRotX != 0f || animRotY != 0f || animRotZ != 0f
        if (!hasAnim) return raw
        val delta = Vec3(offX, offY, offZ)
        raw.forEach { t ->
            out.add(
                t.copy(
                    a = rotateEuler(t.a, animRotX, animRotY, animRotZ) + delta,
                    b = rotateEuler(t.b, animRotX, animRotY, animRotZ) + delta,
                    c = rotateEuler(t.c, animRotX, animRotY, animRotZ) + delta,
                )
            )
        }
        return out
    }

    private data class MotionOffset(
        val x: Float = 0f,
        val y: Float = 0f,
        val z: Float = 0f,
        val rotX: Float = 0f,
        val rotY: Float = 0f,
        val rotZ: Float = 0f,
    )

    private fun computeObjectActionMotion(action: ThreeDActionPreset, t: Float): MotionOffset = when (action) {
        ThreeDActionPreset.IDLE -> MotionOffset(y = sin(t * 2.2f) * 0.04f)
        ThreeDActionPreset.WALK -> MotionOffset(y = abs(sin(t * 5.5f)) * 0.09f, rotZ = sin(t * 5.5f) * 5f)
        ThreeDActionPreset.RUN -> MotionOffset(y = abs(sin(t * 9.5f)) * 0.14f, rotX = 12f, rotZ = sin(t * 9.5f) * 8f)
        ThreeDActionPreset.JUMP -> MotionOffset(y = max(0f, sin(t * 4.2f)) * 0.62f)
        ThreeDActionPreset.DANCE -> MotionOffset(y = abs(sin(t * 7.2f)) * 0.16f, rotY = sin(t * 3.6f) * 28f, rotZ = sin(t * 7.2f) * 10f)
        ThreeDActionPreset.WAVE -> MotionOffset(rotZ = sin(t * 6.5f) * 14f)
        ThreeDActionPreset.BOUNCE -> MotionOffset(y = abs(sin(t * 6.2f)) * 0.42f)
        ThreeDActionPreset.SHAKE -> MotionOffset(x = sin(t * 28f) * 0.08f, rotZ = sin(t * 28f) * 9f)
        ThreeDActionPreset.FLY -> MotionOffset(y = 0.72f + sin(t * 3.4f) * 0.16f, rotX = 10f, rotZ = sin(t * 2.2f) * 8f)
        ThreeDActionPreset.FALL -> {
            val phase = (t * 0.75f) % 1f
            MotionOffset(y = (1f - phase * phase) * 1.15f, rotX = phase * 48f, rotZ = phase * 32f)
        }
        ThreeDActionPreset.TURN -> MotionOffset(rotY = (t * 90f) % 360f)
        ThreeDActionPreset.TALK -> MotionOffset(y = abs(sin(t * 8.0f)) * 0.06f, rotX = sin(t * 5.0f) * 5f)
        ThreeDActionPreset.SIT -> MotionOffset(y = -0.18f)
        ThreeDActionPreset.STAND -> MotionOffset()
        ThreeDActionPreset.LAUGH -> MotionOffset(y = abs(sin(t * 13f)) * 0.12f, rotZ = sin(t * 10f) * 6f)
        ThreeDActionPreset.CRY -> MotionOffset(y = sin(t * 8f) * 0.03f, rotZ = 6f)
        ThreeDActionPreset.ANGRY -> MotionOffset(x = sin(t * 22f) * 0.04f, rotX = 8f)
        ThreeDActionPreset.HAPPY -> MotionOffset(y = abs(sin(t * 6.4f)) * 0.24f, rotY = sin(t * 4f) * 18f)
        ThreeDActionPreset.SAD -> MotionOffset(y = -0.05f, rotZ = 8f)
        ThreeDActionPreset.CUSTOM -> MotionOffset(y = sin(t * 4.2f) * 0.10f, rotY = sin(t * 2.4f) * 22f)
    }

    // -------------------------------------------------------------------------
    // TRUE 3D EXTRUDED BLOCK TEXT BUILDER (Phase 7: 3D Text)
    // -------------------------------------------------------------------------

    private fun buildExtruded3DText(
        out: MutableList<Tri3D>,
        rawText: String,
        faceColor: Int,
        extrudeAccent: Int,
    ) {
        val text = rawText.trim().uppercase().take(10).ifEmpty { "3D" }
        val charW = 0.34f
        val spacing = 0.42f
        val totalW = (text.length - 1) * spacing
        val startX = -totalW * 0.5f
        val baseY = 0.62f
        val stroke = 0.075f
        val depth = 0.16f

        // Backing bar for bold studio title legibility
        addBox(out, Vec3(0f, baseY - 0.34f, -0.06f), Vec3(totalW + 0.68f, 0.10f, 0.24f), extrudeAccent, metallic = 0.60f, roughness = 0.22f)

        text.forEachIndexed { idx, ch ->
            if (ch == ' ') return@forEachIndexed
            val cx = startX + idx * spacing
            val segs = glyphSegments(ch)
            segs.forEach { (x0, y0, x1, y1) ->
                val mx = cx + ((x0 + x1) * 0.5f - 0.5f) * charW
                val my = baseY + ((y0 + y1) * 0.5f - 0.5f) * 0.54f
                val dx = abs(x1 - x0) * charW
                val dy = abs(y1 - y0) * 0.54f
                val w = max(stroke, dx + stroke * 0.65f)
                val h = max(stroke, dy + stroke * 0.65f)
                addBox(out, Vec3(mx, my, 0f), Vec3(w, h, depth), faceColor, metallic = 0.45f, roughness = 0.25f, emissive = 0.12f)
            }
        }
    }

    /** Normalized [0..1] 7-segment / stroke-bar definitions for extruded 3D uppercase text. */
    private fun glyphSegments(ch: Char): List<FloatArray> {
        val top = floatArrayOf(0f, 1f, 1f, 1f)
        val mid = floatArrayOf(0f, 0.5f, 1f, 0.5f)
        val bot = floatArrayOf(0f, 0f, 1f, 0f)
        val left = floatArrayOf(0f, 0f, 0f, 1f)
        val right = floatArrayOf(1f, 0f, 1f, 1f)
        val leftTop = floatArrayOf(0f, 0.5f, 0f, 1f)
        val leftBot = floatArrayOf(0f, 0f, 0f, 0.5f)
        val rightTop = floatArrayOf(1f, 0.5f, 1f, 1f)
        val rightBot = floatArrayOf(1f, 0f, 1f, 0.5f)
        val centerV = floatArrayOf(0.5f, 0f, 0.5f, 1f)

        return when (ch) {
            'A' -> listOf(left, right, top, mid)
            'B', '8' -> listOf(left, right, top, mid, bot)
            'C' -> listOf(left, top, bot)
            'D', 'O', '0' -> listOf(left, right, top, bot)
            'E' -> listOf(left, top, mid, bot)
            'F' -> listOf(left, top, mid)
            'G' -> listOf(left, top, bot, rightBot, floatArrayOf(0.5f, 0.5f, 1f, 0.5f))
            'H' -> listOf(left, right, mid)
            'I', '1' -> listOf(centerV, top, bot)
            'J' -> listOf(right, bot, leftBot)
            'K' -> listOf(left, mid, rightTop, rightBot)
            'L' -> listOf(left, bot)
            'M', 'N' -> listOf(left, right, top)
            'P' -> listOf(left, top, mid, rightTop)
            'Q' -> listOf(left, right, top, bot, floatArrayOf(0.6f, 0f, 1f, 0.25f))
            'R' -> listOf(left, top, mid, rightTop, rightBot)
            'S', '5' -> listOf(top, leftTop, mid, rightBot, bot)
            'T' -> listOf(top, centerV)
            'U', 'V', 'W' -> listOf(left, right, bot)
            'X' -> listOf(leftTop, rightTop, mid, leftBot, rightBot)
            'Y' -> listOf(leftTop, rightTop, mid, floatArrayOf(0.5f, 0f, 0.5f, 0.5f))
            'Z', '2' -> listOf(top, rightTop, mid, leftBot, bot)
            '3' -> listOf(top, mid, bot, right)
            '4' -> listOf(leftTop, mid, right)
            '6' -> listOf(top, left, mid, rightBot, bot)
            '7' -> listOf(top, right)
            '9' -> listOf(top, leftTop, mid, right, bot)
            '-' -> listOf(mid)
            '!' -> listOf(floatArrayOf(0.5f, 0.3f, 0.5f, 1f), floatArrayOf(0.5f, 0f, 0.5f, 0.1f))
            else -> listOf(top, bot, left, right)
        }
    }

    // -------------------------------------------------------------------------
    // SHARED ENVIRONMENT & OBJECT COMPOSITE BUILDERS
    // -------------------------------------------------------------------------

    private fun buildCottage(out: MutableList<Tri3D>, base: Vec3, wallCol: Int, roofCol: Int, scale: Float) {
        addBox(out, base + Vec3(0f, 0.72f * scale, 0f), Vec3(1.65f * scale, 1.44f * scale, 1.45f * scale), wallCol, roughness = 0.84f)
        addCone(out, base + Vec3(0f, 1.88f * scale, 0f), 0.08f * scale, 1.32f * scale, 0.96f * scale, 4, roofCol, rotY = 45f, roughness = 0.75f)
        addBox(out, base + Vec3(0f, 0.42f * scale, 0.74f * scale), Vec3(0.42f * scale, 0.84f * scale, 0.06f), Color.rgb(104, 62, 34))
        addBox(out, base + Vec3(0.46f * scale, 0.88f * scale, 0.74f * scale), Vec3(0.34f * scale, 0.34f * scale, 0.05f), Color.rgb(254, 228, 146), emissive = 0.38f)
    }

    private fun buildDesk(out: MutableList<Tri3D>, base: Vec3) {
        val wood = Color.rgb(162, 114, 68)
        val metal = Color.rgb(64, 72, 86)
        addBox(out, base + Vec3(0f, 0.68f, 0f), Vec3(1.15f, 0.09f, 0.68f), wood)
        for (lx in listOf(-0.48f, 0.48f)) {
            for (lz in listOf(-0.26f, 0.26f)) {
                addCylinder(out, base + Vec3(lx, 0.32f, lz), 0.03f, 0.03f, 0.64f, 6, metal, metallic = 0.5f)
            }
        }
    }

    private fun buildTreeGeometry(out: MutableList<Tri3D>, base: Vec3, leafCol: Int, trunkCol: Int, scale: Float) {
        addCylinder(out, base + Vec3(0f, 0.56f * scale, 0f), 0.14f * scale, 0.18f * scale, 1.12f * scale, 7, trunkCol, roughness = 0.86f)
        addEllipsoid(out, base + Vec3(0f, 1.38f * scale, 0f), 0.68f * scale, 0.58f * scale, 0.68f * scale, 5, 8, leafCol, roughness = 0.82f)
        addEllipsoid(out, base + Vec3(0.32f * scale, 1.18f * scale, 0.18f * scale), 0.44f * scale, 0.38f * scale, 0.44f * scale, 4, 7, leafCol, roughness = 0.82f)
    }

    private fun buildPineTree(out: MutableList<Tri3D>, base: Vec3, scale: Float) {
        addCylinder(out, base + Vec3(0f, 0.35f * scale, 0f), 0.10f * scale, 0.13f * scale, 0.70f * scale, 6, Color.rgb(98, 64, 38), roughness = 0.88f)
        addCone(out, base + Vec3(0f, 1.05f * scale, 0f), 0.06f * scale, 0.68f * scale, 0.96f * scale, 7, Color.rgb(28, 96, 48), roughness = 0.85f)
        addCone(out, base + Vec3(0f, 1.62f * scale, 0f), 0.04f * scale, 0.52f * scale, 0.82f * scale, 7, Color.rgb(34, 114, 56), roughness = 0.85f)
    }

    private fun buildBuildingGeometry(
        out: MutableList<Tri3D>,
        base: Vec3,
        wallCol: Int,
        windowCol: Int,
        width: Float,
        height: Float,
        depth: Float,
    ) {
        addBox(out, base + Vec3(0f, height * 0.5f, 0f), Vec3(width, height, depth), wallCol, metallic = 0.22f, roughness = 0.65f)
        addBox(out, base + Vec3(0f, height + 0.08f, 0f), Vec3(width * 1.04f, 0.14f, depth * 1.04f), Color.rgb(24, 32, 48), metallic = 0.35f)
        val floors = max(2, (height / 0.85f).toInt().coerceAtMost(5))
        for (f in 0 until floors) {
            val wy = 0.55f + f * ((height - 0.85f) / floors.coerceAtLeast(1))
            addBox(out, base + Vec3(-width * 0.24f, wy, depth * 0.51f), Vec3(width * 0.24f, 0.26f, 0.04f), windowCol, emissive = 0.45f)
            addBox(out, base + Vec3(width * 0.24f, wy, depth * 0.51f), Vec3(width * 0.24f, 0.26f, 0.04f), windowCol, emissive = 0.45f)
        }
    }

    // -------------------------------------------------------------------------
    // LOCAL 3D PRIMITIVE HELPERS
    // -------------------------------------------------------------------------

    private fun rotateEuler(p: Vec3, rotX: Float, rotY: Float, rotZ: Float): Vec3 {
        val cx = cos(rotX * PI / 180.0).toFloat()
        val sx = sin(rotX * PI / 180.0).toFloat()
        val cy = cos(rotY * PI / 180.0).toFloat()
        val sy = sin(rotY * PI / 180.0).toFloat()
        val cz = cos(rotZ * PI / 180.0).toFloat()
        val sz = sin(rotZ * PI / 180.0).toFloat()

        val y1 = p.y * cx - p.z * sx
        val z1 = p.y * sx + p.z * cx
        val x2 = p.x * cy + z1 * sy
        val z2 = -p.x * sy + z1 * cy
        val x3 = x2 * cz - y1 * sz
        val y3 = x2 * sz + y1 * cz
        return Vec3(x3, y3, z2)
    }

    private fun addEllipsoid(
        out: MutableList<Tri3D>,
        center: Vec3,
        rx: Float,
        ry: Float,
        rz: Float,
        stacks: Int,
        slices: Int,
        color: Int,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        metallic: Float = 0.15f,
        roughness: Float = 0.55f,
        emissive: Float = 0f,
    ) {
        val rings = Array(stacks + 1) { s ->
            val phi = PI * s / stacks - PI * 0.5
            val cosPhi = cos(phi).toFloat()
            val sinPhi = sin(phi).toFloat()
            Array(slices) { sl ->
                val theta = 2.0 * PI * sl / slices
                val local = Vec3(cosPhi * cos(theta).toFloat() * rx, sinPhi * ry, cosPhi * sin(theta).toFloat() * rz)
                center + rotateEuler(local, rotX, rotY, rotZ)
            }
        }
        for (s in 0 until stacks) {
            for (sl in 0 until slices) {
                val n = (sl + 1) % slices
                val a = rings[s][sl]
                val b = rings[s][n]
                val c = rings[s + 1][n]
                val d = rings[s + 1][sl]
                if (s > 0) out.add(Tri3D(a, b, c, color, metallic, emissive, roughness))
                if (s < stacks - 1) out.add(Tri3D(a, c, d, color, metallic, emissive, roughness))
            }
        }
    }

    private fun addCylinder(
        out: MutableList<Tri3D>,
        center: Vec3,
        radiusTop: Float,
        radiusBottom: Float,
        height: Float,
        segments: Int,
        color: Int,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        metallic: Float = 0.18f,
        roughness: Float = 0.55f,
        emissive: Float = 0f,
    ) {
        val halfH = height * 0.5f
        val topCenter = center + rotateEuler(Vec3(0f, halfH, 0f), rotX, rotY, rotZ)
        val botCenter = center + rotateEuler(Vec3(0f, -halfH, 0f), rotX, rotY, rotZ)
        val topRing = Array(segments) { i ->
            val a = 2.0 * PI * i / segments
            center + rotateEuler(Vec3(cos(a).toFloat() * radiusTop, halfH, sin(a).toFloat() * radiusTop), rotX, rotY, rotZ)
        }
        val botRing = Array(segments) { i ->
            val a = 2.0 * PI * i / segments
            center + rotateEuler(Vec3(cos(a).toFloat() * radiusBottom, -halfH, sin(a).toFloat() * radiusBottom), rotX, rotY, rotZ)
        }
        for (i in 0 until segments) {
            val n = (i + 1) % segments
            out.add(Tri3D(botRing[i], botRing[n], topRing[n], color, metallic, emissive, roughness))
            out.add(Tri3D(botRing[i], topRing[n], topRing[i], color, metallic, emissive, roughness))
            if (radiusTop > 0.01f) out.add(Tri3D(topCenter, topRing[i], topRing[n], color, metallic, emissive, roughness))
            if (radiusBottom > 0.01f) out.add(Tri3D(botCenter, botRing[n], botRing[i], color, metallic, emissive, roughness))
        }
    }

    private fun addCone(
        out: MutableList<Tri3D>,
        center: Vec3,
        radiusTop: Float,
        radiusBottom: Float,
        height: Float,
        segments: Int,
        color: Int,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        metallic: Float = 0.18f,
        roughness: Float = 0.55f,
        emissive: Float = 0f,
    ) {
        addCylinder(out, center, radiusTop, radiusBottom, height, segments, color, rotX, rotY, rotZ, metallic, roughness, emissive)
    }

    private fun addBox(
        out: MutableList<Tri3D>,
        center: Vec3,
        size: Vec3,
        color: Int,
        rotX: Float = 0f,
        rotY: Float = 0f,
        rotZ: Float = 0f,
        metallic: Float = 0.18f,
        roughness: Float = 0.55f,
        emissive: Float = 0f,
    ) {
        val hx = size.x * 0.5f
        val hy = size.y * 0.5f
        val hz = size.z * 0.5f
        val localVerts = arrayOf(
            Vec3(-hx, -hy, -hz), Vec3(hx, -hy, -hz), Vec3(hx, hy, -hz), Vec3(-hx, hy, -hz),
            Vec3(-hx, -hy, hz), Vec3(hx, -hy, hz), Vec3(hx, hy, hz), Vec3(-hx, hy, hz),
        )
        val v = Array(8) { i -> center + rotateEuler(localVerts[i], rotX, rotY, rotZ) }
        val faces = arrayOf(
            intArrayOf(4, 5, 6, 7),
            intArrayOf(1, 0, 3, 2),
            intArrayOf(0, 4, 7, 3),
            intArrayOf(5, 1, 2, 6),
            intArrayOf(3, 7, 6, 2),
            intArrayOf(0, 1, 5, 4),
        )
        for (f in faces) {
            out.add(Tri3D(v[f[0]], v[f[1]], v[f[2]], color, metallic, emissive, roughness))
            out.add(Tri3D(v[f[0]], v[f[2]], v[f[3]], color, metallic, emissive, roughness))
        }
    }
}
