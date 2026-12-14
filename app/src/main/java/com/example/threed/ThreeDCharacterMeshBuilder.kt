package com.example.threed

import android.graphics.Color
import com.example.data.local.TimelineTrackItemEntity
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Real 3D polyhedral character mesh builder for NCC PRO 3D Cartoon Studio (Phases 2–5).
 * Generates shaded 3D triangles (ellipsoids, cylinders, cones, boxes, articulated limbs,
 * facial features, clothing, shoes, accessories, and 3D expression effects) rendered via
 * [ThreeDRenderer]'s perspective camera, depth sort, and Blinn-Phong lighting pipeline.
 */
internal object ThreeDCharacterMeshBuilder {

    fun buildCartoonCharacter(
        layer: ThreeDLayerSpec,
        action: ThreeDActionPreset,
        timeSec: Float,
        globalTimeMs: Long,
        audioItems: List<TimelineTrackItemEntity> = emptyList(),
    ): List<Tri3D> {
        val cfg = layer.characterConfig
        val prop = cfg.proportions.clamped()
        val cloth = cfg.clothing
        val exprState = ThreeDExpressionEvaluator.evaluateAt(layer, globalTimeMs)
        val lipState = ThreeDLipSyncEngine.evaluateAt(layer, globalTimeMs, audioItems)

        val out = ArrayList<Tri3D>(460)

        val isStickman = cfg.style == ThreeDCharacterStyle.STICKMAN
        val isChibi = cfg.style == ThreeDCharacterStyle.CHIBI_CHARACTER
        val isFunny = cfg.style == ThreeDCharacterStyle.FUNNY_CARTOON
        val isVillage = cfg.style == ThreeDCharacterStyle.VILLAGE_CHARACTER
        val isPro = cfg.style == ThreeDCharacterStyle.PROFESSIONAL_HUMAN

        val skinColor = cfg.skinColorArgb.toInt()
        val hairColor = cfg.hairColorArgb.toInt()
        val eyeColor = cfg.eyeColorArgb.toInt()
        val topColor = cloth.topColorArgb.toInt()
        val pantsColor = cloth.pantsColorArgb.toInt()
        val shoeColor = cloth.shoeColorArgb.toInt()
        val accColor = cloth.accessoryColorArgb.toInt()

        val clothMet = cloth.clothingMaterial.metallic
        val clothRough = cloth.clothingMaterial.roughness
        val accMet = cloth.accessoryMaterial.metallic
        val accRough = cloth.accessoryMaterial.roughness

        val overallScale = prop.characterScale
        val hScale = prop.heightScale * overallScale
        val wScale = prop.torsoWidthScale * overallScale
        val headScale = prop.headSizeScale * overallScale

        // PHASE 4 & 8: Full 20-preset procedural action kinematics
        val baseBobY = when (action) {
            ThreeDActionPreset.IDLE -> sin(timeSec * 2.4f) * 0.03f
            ThreeDActionPreset.WALK -> abs(sin(timeSec * 6.0f)) * 0.075f
            ThreeDActionPreset.RUN -> abs(sin(timeSec * 10.5f)) * 0.13f
            ThreeDActionPreset.WAVE -> sin(timeSec * 3.0f) * 0.025f
            ThreeDActionPreset.JUMP -> max(0f, sin(timeSec * 4.2f)) * 0.58f
            ThreeDActionPreset.DANCE -> abs(sin(timeSec * 7.2f)) * 0.12f
            ThreeDActionPreset.BOUNCE -> abs(sin(timeSec * 6.5f)) * 0.42f
            ThreeDActionPreset.SHAKE -> abs(sin(timeSec * 26f)) * 0.03f
            ThreeDActionPreset.FLY -> 0.68f + sin(timeSec * 3.4f) * 0.14f
            ThreeDActionPreset.FALL -> {
                val p = (timeSec * 0.75f) % 1f
                (1f - p * p) * 1.15f
            }
            ThreeDActionPreset.TURN -> sin(timeSec * 3.0f) * 0.03f
            ThreeDActionPreset.TALK -> abs(sin(timeSec * 5.2f)) * 0.035f
            ThreeDActionPreset.SIT -> -0.26f * hScale + sin(timeSec * 1.8f) * 0.01f
            ThreeDActionPreset.STAND -> sin(timeSec * 1.6f) * 0.012f
            ThreeDActionPreset.LAUGH -> abs(sin(timeSec * 13.5f)) * 0.065f
            ThreeDActionPreset.CRY -> sin(timeSec * 8.5f) * 0.025f - 0.04f
            ThreeDActionPreset.ANGRY -> abs(sin(timeSec * 11f)) * 0.04f
            ThreeDActionPreset.HAPPY -> abs(sin(timeSec * 6.4f)) * 0.14f
            ThreeDActionPreset.SAD -> -0.05f + sin(timeSec * 1.6f) * 0.015f
            ThreeDActionPreset.CUSTOM -> sin(timeSec * 4.2f) * 0.08f
        } + exprState.laughBounce

        val bodyYaw = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 24f
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 6f
            ThreeDActionPreset.RUN -> sin(timeSec * 10.5f) * 12f
            ThreeDActionPreset.SHAKE -> sin(timeSec * 28f) * 16f
            ThreeDActionPreset.TURN -> (timeSec * 90f) % 360f
            ThreeDActionPreset.TALK -> sin(timeSec * 2.8f) * 8f
            ThreeDActionPreset.HAPPY -> sin(timeSec * 4.5f) * 14f
            ThreeDActionPreset.ANGRY -> sin(timeSec * 16f) * 8f
            ThreeDActionPreset.CUSTOM -> sin(timeSec * 2.5f) * 20f
            else -> 0f
        }
        val bodyTiltZ = when (action) {
            ThreeDActionPreset.DANCE -> sin(timeSec * 3.6f) * 9f
            ThreeDActionPreset.WAVE -> -4f
            ThreeDActionPreset.SHAKE -> sin(timeSec * 28f) * 10f
            ThreeDActionPreset.FLY -> sin(timeSec * 2.2f) * 10f
            ThreeDActionPreset.FALL -> 22f + sin(timeSec * 9f) * 14f
            ThreeDActionPreset.LAUGH -> sin(timeSec * 10f) * 5f
            ThreeDActionPreset.CRY -> 6f + sin(timeSec * 8f) * 4f
            ThreeDActionPreset.SAD -> 7f
            ThreeDActionPreset.HAPPY -> sin(timeSec * 6.4f) * 7f
            else -> 0f
        }

        // Proportions & vertical anchors (feet rest near y = 0)
        val shoeH = 0.10f * overallScale * prop.footSizeScale
        val legLen = (if (isChibi) 0.44f else 0.62f) * hScale * prop.legLengthScale
        val hipY = shoeH + legLen + baseBobY
        val torsoH = (if (isChibi) 0.42f else 0.56f) * hScale
        val torsoW = (if (isStickman) 0.18f else 0.48f) * wScale
        val torsoD = (if (isStickman) 0.16f else if (isFunny) 0.36f else 0.28f) * wScale
        val torsoCenterY = hipY + torsoH * 0.5f
        val shoulderY = hipY + torsoH * 0.88f
        val neckY = hipY + torsoH + 0.04f * hScale

        val headRx = (when (cfg.faceShape) {
            ThreeDFaceShape.OVAL -> 0.21f
            ThreeDFaceShape.SQUARE_HERO -> 0.225f
            ThreeDFaceShape.HEART_ANIME -> 0.215f
            ThreeDFaceShape.CHUBBY_COMIC -> 0.255f
            ThreeDFaceShape.ROUND -> 0.23f
        }) * headScale
        val headRy = (when (cfg.faceShape) {
            ThreeDFaceShape.OVAL -> 0.255f
            ThreeDFaceShape.SQUARE_HERO -> 0.24f
            ThreeDFaceShape.HEART_ANIME -> 0.24f
            ThreeDFaceShape.CHUBBY_COMIC -> 0.235f
            ThreeDFaceShape.ROUND -> 0.235f
        }) * headScale
        val headRz = 0.225f * headScale
        val headCenterY = neckY + headRy * 0.96f

        val leftLegSwing = when (action) {
            ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 30f
            ThreeDActionPreset.RUN -> sin(timeSec * 10.5f) * 48f
            ThreeDActionPreset.JUMP -> -20f
            ThreeDActionPreset.DANCE -> sin(timeSec * 7.2f) * 16f
            ThreeDActionPreset.BOUNCE -> -14f
            ThreeDActionPreset.FLY -> 26f + sin(timeSec * 4.5f) * 10f
            ThreeDActionPreset.FALL -> -32f + sin(timeSec * 12f) * 18f
            ThreeDActionPreset.SIT -> -78f
            ThreeDActionPreset.HAPPY -> sin(timeSec * 6.4f) * 18f
            else -> 0f
        }
        val rightLegSwing = when (action) {
            ThreeDActionPreset.WALK -> -sin(timeSec * 6.0f) * 30f
            ThreeDActionPreset.RUN -> -sin(timeSec * 10.5f) * 48f
            ThreeDActionPreset.JUMP -> 20f
            ThreeDActionPreset.DANCE -> -sin(timeSec * 7.2f) * 16f
            ThreeDActionPreset.BOUNCE -> 14f
            ThreeDActionPreset.FLY -> 34f - sin(timeSec * 4.5f) * 10f
            ThreeDActionPreset.FALL -> 32f - sin(timeSec * 12f) * 18f
            ThreeDActionPreset.SIT -> -78f
            ThreeDActionPreset.HAPPY -> -sin(timeSec * 6.4f) * 18f
            else -> 0f
        }

        val hasMic = ThreeDAccessoryType.MICROPHONE in cloth.accessories
        val hasMegaphone = ThreeDAccessoryType.MEGAPHONE in cloth.accessories
        val hasStick = ThreeDAccessoryType.STICK in cloth.accessories

        val leftArmX = when {
            hasMic -> -72f + sin(timeSec * 4.5f) * 6f
            action == ThreeDActionPreset.WALK -> -sin(timeSec * 6.0f) * 26f
            action == ThreeDActionPreset.RUN -> -sin(timeSec * 10.5f) * 52f
            action == ThreeDActionPreset.JUMP -> -125f
            action == ThreeDActionPreset.DANCE -> -95f + sin(timeSec * 7.2f) * 30f
            action == ThreeDActionPreset.BOUNCE -> -110f + sin(timeSec * 6.5f) * 18f
            action == ThreeDActionPreset.SHAKE -> -40f + sin(timeSec * 28f) * 22f
            action == ThreeDActionPreset.FLY -> -155f
            action == ThreeDActionPreset.FALL -> -145f + sin(timeSec * 14f) * 24f
            action == ThreeDActionPreset.TALK -> -48f + sin(timeSec * 6.2f) * 18f
            action == ThreeDActionPreset.SIT -> -36f
            action == ThreeDActionPreset.LAUGH -> -65f + sin(timeSec * 13f) * 16f
            action == ThreeDActionPreset.CRY -> -115f + sin(timeSec * 8f) * 8f
            action == ThreeDActionPreset.ANGRY -> -88f + sin(timeSec * 14f) * 18f
            action == ThreeDActionPreset.HAPPY -> -135f + sin(timeSec * 6.4f) * 20f
            action == ThreeDActionPreset.SAD -> 8f
            action == ThreeDActionPreset.CUSTOM -> -55f + sin(timeSec * 4.5f) * 25f
            else -> sin(timeSec * 2.4f) * 5f
        }
        val rightArmX = when {
            hasMegaphone -> -88f + sin(timeSec * 5f) * 5f
            hasStick -> -28f
            action == ThreeDActionPreset.WALK -> sin(timeSec * 6.0f) * 26f
            action == ThreeDActionPreset.RUN -> sin(timeSec * 10.5f) * 52f
            action == ThreeDActionPreset.WAVE -> -148f
            action == ThreeDActionPreset.JUMP -> -125f
            action == ThreeDActionPreset.DANCE -> -95f - sin(timeSec * 7.2f) * 30f
            action == ThreeDActionPreset.BOUNCE -> -110f - sin(timeSec * 6.5f) * 18f
            action == ThreeDActionPreset.SHAKE -> -40f - sin(timeSec * 28f) * 22f
            action == ThreeDActionPreset.FLY -> -155f
            action == ThreeDActionPreset.FALL -> -145f - sin(timeSec * 14f) * 24f
            action == ThreeDActionPreset.TALK -> -56f - sin(timeSec * 5.6f) * 22f
            action == ThreeDActionPreset.SIT -> -36f
            action == ThreeDActionPreset.LAUGH -> -65f - sin(timeSec * 13f) * 16f
            action == ThreeDActionPreset.CRY -> -115f - sin(timeSec * 8f) * 8f
            action == ThreeDActionPreset.ANGRY -> -88f - sin(timeSec * 14f) * 18f
            action == ThreeDActionPreset.HAPPY -> -135f - sin(timeSec * 6.4f) * 20f
            action == ThreeDActionPreset.SAD -> 8f
            action == ThreeDActionPreset.CUSTOM -> -55f - sin(timeSec * 4.5f) * 25f
            else -> -sin(timeSec * 2.4f) * 5f
        }
        val leftArmZ = when {
            hasMic -> 18f
            action == ThreeDActionPreset.DANCE -> 22f - cos(timeSec * 7.2f) * 16f
            action == ThreeDActionPreset.FLY -> 24f
            action == ThreeDActionPreset.FALL -> 38f
            action == ThreeDActionPreset.TALK -> 16f + sin(timeSec * 4.5f) * 8f
            action == ThreeDActionPreset.CRY -> 28f
            action == ThreeDActionPreset.ANGRY -> 24f
            action == ThreeDActionPreset.HAPPY -> 28f
            else -> 10f
        }
        val rightArmZ = when {
            hasMegaphone -> -14f
            action == ThreeDActionPreset.WAVE -> -24f + sin(timeSec * 9.5f) * 20f
            action == ThreeDActionPreset.DANCE -> -22f + cos(timeSec * 7.2f) * 16f
            action == ThreeDActionPreset.FLY -> -24f
            action == ThreeDActionPreset.FALL -> -38f
            action == ThreeDActionPreset.TALK -> -16f - sin(timeSec * 4.5f) * 8f
            action == ThreeDActionPreset.CRY -> -28f
            action == ThreeDActionPreset.ANGRY -> -24f
            action == ThreeDActionPreset.HAPPY -> -28f
            else -> -10f
        }

        // ---------------------------------------------------------------------
        // 1. LEGS, PANTS & SHOES (Phase 4)
        // ---------------------------------------------------------------------
        val hipSpacing = (if (isStickman) 0.11f else 0.15f) * wScale
        val legRadius = (if (isStickman) 0.045f else 0.085f) * wScale.coerceIn(0.65f, 1.3f)

        buildLegAndShoe(
            out = out,
            hipPivot = Vec3(-hipSpacing, hipY, 0f),
            legLen = legLen,
            legRadius = legRadius,
            shoeH = shoeH,
            footSizeScale = prop.footSizeScale,
            swingX = leftLegSwing,
            bodyYaw = bodyYaw,
            pantsStyle = cloth.pantsStyle,
            shoeStyle = cloth.shoeStyle,
            pantsColor = pantsColor,
            skinColor = skinColor,
            shoeColor = shoeColor,
            clothMet = clothMet,
            clothRough = clothRough,
        )
        buildLegAndShoe(
            out = out,
            hipPivot = Vec3(hipSpacing, hipY, 0f),
            legLen = legLen,
            legRadius = legRadius,
            shoeH = shoeH,
            footSizeScale = prop.footSizeScale,
            swingX = rightLegSwing,
            bodyYaw = bodyYaw,
            pantsStyle = cloth.pantsStyle,
            shoeStyle = cloth.shoeStyle,
            pantsColor = pantsColor,
            skinColor = skinColor,
            shoeColor = shoeColor,
            clothMet = clothMet,
            clothRough = clothRough,
        )

        // Pelvis / Waistband
        val pelvisColor = if (cloth.pantsStyle == ThreeDClothingPants.TROUSERS) darken(pantsColor, 0.85f) else pantsColor
        addBox(
            out = out,
            center = Vec3(0f, hipY + 0.04f * hScale, 0f),
            size = Vec3(torsoW * 0.92f, 0.12f * hScale, torsoD * 0.92f),
            color = pelvisColor,
            rotY = bodyYaw,
            rotZ = bodyTiltZ,
            metallic = clothMet,
            roughness = clothRough,
        )

        // ---------------------------------------------------------------------
        // 2. TORSO & TOP CLOTHING (Phase 2 + Phase 4)
        // ---------------------------------------------------------------------
        if (isStickman) {
            addCylinder(
                out = out,
                center = Vec3(0f, torsoCenterY, 0f),
                radiusTop = 0.065f * overallScale,
                radiusBottom = 0.06f * overallScale,
                height = torsoH,
                segments = 8,
                color = topColor,
                rotY = bodyYaw,
                rotZ = bodyTiltZ,
                metallic = clothMet,
                roughness = clothRough,
            )
        } else if (isFunny) {
            // Plump rounded cartoon belly torso
            addEllipsoid(
                out = out,
                center = Vec3(0f, torsoCenterY, 0f),
                rx = torsoW * 0.58f,
                ry = torsoH * 0.56f,
                rz = torsoD * 0.60f,
                stacks = 6,
                slices = 10,
                color = topColor,
                rotY = bodyYaw,
                rotZ = bodyTiltZ,
                metallic = clothMet,
                roughness = clothRough,
            )
        } else {
            addBox(
                out = out,
                center = Vec3(0f, torsoCenterY, 0f),
                size = Vec3(torsoW, torsoH, torsoD),
                color = topColor,
                rotY = bodyYaw,
                rotZ = bodyTiltZ,
                metallic = clothMet,
                roughness = clothRough,
            )
        }

        // Top clothing architectural details (Shirt collar/buttons, Hoodie hood/pocket, Jacket lapels/inner shirt)
        when (cloth.topStyle) {
            ThreeDClothingTop.TSHIRT -> {
                // Crew neckline collar rim
                addCylinder(
                    out = out,
                    center = Vec3(0f, hipY + torsoH + 0.01f * hScale, 0f),
                    radiusTop = torsoW * 0.25f,
                    radiusBottom = torsoW * 0.28f,
                    height = 0.045f * hScale,
                    segments = 8,
                    color = darken(topColor, 0.82f),
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = clothMet,
                    roughness = clothRough,
                )
            }
            ThreeDClothingTop.SHIRT -> {
                // Structured shirt collar + front placket & buttons (plus kurta hem for Village style)
                val collarColor = lighten(topColor, 1.15f)
                addBox(
                    out = out,
                    center = Vec3(0f, hipY + torsoH + 0.02f * hScale, 0.01f),
                    size = Vec3(torsoW * 0.52f, 0.08f * hScale, torsoD * 0.58f),
                    color = collarColor,
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = clothMet,
                    roughness = clothRough,
                )
                addBox(
                    out = out,
                    center = Vec3(0f, torsoCenterY, torsoD * 0.51f),
                    size = Vec3(torsoW * 0.11f, torsoH * 0.88f, 0.025f),
                    color = darken(topColor, 0.86f),
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = clothMet,
                    roughness = clothRough,
                )
                if (isVillage) {
                    // Traditional long tunic hem over trousers
                    addBox(
                        out = out,
                        center = Vec3(0f, hipY - 0.06f * hScale, 0f),
                        size = Vec3(torsoW * 1.04f, 0.20f * hScale, torsoD * 1.04f),
                        color = topColor,
                        rotY = bodyYaw,
                        rotZ = bodyTiltZ,
                        metallic = clothMet,
                        roughness = clothRough,
                    )
                }
            }
            ThreeDClothingTop.HOODIE -> {
                val hoodTrim = darken(topColor, 0.84f)
                // 3D draped hood behind neck
                addEllipsoid(
                    out = out,
                    center = Vec3(0f, hipY + torsoH + 0.04f * hScale, -torsoD * 0.42f),
                    rx = torsoW * 0.42f,
                    ry = 0.12f * hScale,
                    rz = torsoD * 0.46f,
                    stacks = 5,
                    slices = 8,
                    color = hoodTrim,
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = clothMet,
                    roughness = clothRough,
                )
                // Front kangaroo pocket
                addBox(
                    out = out,
                    center = Vec3(0f, hipY + torsoH * 0.25f, torsoD * 0.52f),
                    size = Vec3(torsoW * 0.62f, torsoH * 0.28f, 0.045f),
                    color = hoodTrim,
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = clothMet,
                    roughness = clothRough,
                )
                // Drawstrings
                val stringColor = Color.rgb(238, 242, 248)
                addBox(out, Vec3(-torsoW * 0.12f, hipY + torsoH * 0.72f, torsoD * 0.52f), Vec3(0.022f, 0.15f * hScale, 0.02f), stringColor, rotY = bodyYaw, rotZ = bodyTiltZ)
                addBox(out, Vec3(torsoW * 0.12f, hipY + torsoH * 0.72f, torsoD * 0.52f), Vec3(0.022f, 0.15f * hScale, 0.02f), stringColor, rotY = bodyYaw, rotZ = bodyTiltZ)
            }
            ThreeDClothingTop.JACKET -> {
                // Inner shirt strip + left/right lapels + professional tie when Professional Human
                val innerShirt = Color.rgb(236, 242, 250)
                addBox(
                    out = out,
                    center = Vec3(0f, torsoCenterY + 0.03f * hScale, torsoD * 0.49f),
                    size = Vec3(torsoW * 0.26f, torsoH * 0.82f, 0.04f),
                    color = innerShirt,
                    rotY = bodyYaw,
                    rotZ = bodyTiltZ,
                    metallic = 0.08f,
                    roughness = 0.7f,
                )
                val lapelColor = darken(topColor, 0.78f)
                addBox(out, Vec3(-torsoW * 0.18f, torsoCenterY + 0.07f * hScale, torsoD * 0.52f), Vec3(torsoW * 0.14f, torsoH * 0.56f, 0.035f), lapelColor, rotY = bodyYaw, rotZ = bodyTiltZ + 10f, metallic = clothMet, roughness = clothRough)
                addBox(out, Vec3(torsoW * 0.18f, torsoCenterY + 0.07f * hScale, torsoD * 0.52f), Vec3(torsoW * 0.14f, torsoH * 0.56f, 0.035f), lapelColor, rotY = bodyYaw, rotZ = bodyTiltZ - 10f, metallic = clothMet, roughness = clothRough)
                if (isPro) {
                    addBox(out, Vec3(0f, torsoCenterY + 0.02f * hScale, torsoD * 0.53f), Vec3(torsoW * 0.09f, torsoH * 0.58f, 0.025f), accColor, rotY = bodyYaw, rotZ = bodyTiltZ, metallic = 0.35f, roughness = 0.35f)
                }
            }
        }

        // Backpack / Bag accessory mounted on the back of torso (Phase 4)
        if (ThreeDAccessoryType.BAG in cloth.accessories) {
            addBox(
                out = out,
                center = Vec3(0f, torsoCenterY + 0.02f * hScale, -(torsoD * 0.52f + 0.11f * overallScale)),
                size = Vec3(torsoW * 0.76f, torsoH * 0.74f, 0.20f * overallScale),
                color = accColor,
                rotY = bodyYaw,
                rotZ = bodyTiltZ,
                metallic = accMet,
                roughness = accRough,
            )
            addBox(
                out = out,
                center = Vec3(0f, torsoCenterY - 0.06f * hScale, -(torsoD * 0.52f + 0.21f * overallScale)),
                size = Vec3(torsoW * 0.54f, torsoH * 0.32f, 0.05f * overallScale),
                color = darken(accColor, 0.80f),
                rotY = bodyYaw,
                rotZ = bodyTiltZ,
                metallic = accMet,
                roughness = accRough,
            )
        }

        // ---------------------------------------------------------------------
        // 3. ARMS, HANDS & HANDHELD ACCESSORIES (Microphone, Megaphone, Stick)
        // ---------------------------------------------------------------------
        val armLen = (if (isChibi) 0.36f else 0.52f) * hScale * prop.armLengthScale
        val armRad = (if (isStickman) 0.040f else 0.070f) * wScale.coerceIn(0.65f, 1.25f)
        val shoulderOffsetX = torsoW * 0.56f + armRad * 0.5f
        val isShortSleeve = cloth.topStyle == ThreeDClothingTop.TSHIRT

        val leftHandPos = buildArm(
            out = out,
            shoulderPivot = Vec3(-shoulderOffsetX, shoulderY, 0f),
            armLen = armLen,
            armRad = armRad,
            handSizeScale = prop.handSizeScale,
            rotX = leftArmX,
            rotY = bodyYaw,
            rotZ = leftArmZ,
            sleeveColor = topColor,
            skinColor = skinColor,
            isShortSleeve = isShortSleeve,
            clothMet = clothMet,
            clothRough = clothRough,
        )
        val rightHandPos = buildArm(
            out = out,
            shoulderPivot = Vec3(shoulderOffsetX, shoulderY, 0f),
            armLen = armLen,
            armRad = armRad,
            handSizeScale = prop.handSizeScale,
            rotX = rightArmX,
            rotY = bodyYaw,
            rotZ = rightArmZ,
            sleeveColor = topColor,
            skinColor = skinColor,
            isShortSleeve = isShortSleeve,
            clothMet = clothMet,
            clothRough = clothRough,
        )

        if (hasMic) {
            // 3D Stage Microphone in left hand
            addCylinder(
                out = out,
                center = leftHandPos + Vec3(0f, 0.08f * overallScale, 0.08f * overallScale),
                radiusTop = 0.024f * overallScale,
                radiusBottom = 0.018f * overallScale,
                height = 0.18f * overallScale,
                segments = 7,
                color = Color.rgb(30, 38, 54),
                rotX = 32f,
                rotY = bodyYaw,
                metallic = accMet,
                roughness = accRough,
            )
            addEllipsoid(
                out = out,
                center = leftHandPos + Vec3(0f, 0.17f * overallScale, 0.13f * overallScale),
                rx = 0.052f * overallScale,
                ry = 0.058f * overallScale,
                rz = 0.052f * overallScale,
                stacks = 5,
                slices = 8,
                color = accColor,
                rotY = bodyYaw,
                metallic = max(0.65f, accMet),
                roughness = minOf(0.25f, accRough),
            )
        }

        if (hasMegaphone) {
            // 3D Flared Megaphone in right hand pointing forward (+Z)
            val megaBase = rightHandPos + Vec3(0f, 0.07f * overallScale, 0.10f * overallScale)
            addCylinder(
                out = out,
                center = megaBase + Vec3(0f, -0.04f * overallScale, -0.02f * overallScale),
                radiusTop = 0.024f * overallScale,
                radiusBottom = 0.022f * overallScale,
                height = 0.12f * overallScale,
                segments = 6,
                color = Color.rgb(32, 40, 56),
                rotY = bodyYaw,
                metallic = accMet,
                roughness = accRough,
            )
            addCone(
                out = out,
                center = megaBase + Vec3(0f, 0.04f * overallScale, 0.14f * overallScale),
                radiusTop = 0.145f * overallScale,
                radiusBottom = 0.045f * overallScale,
                height = 0.28f * overallScale,
                segments = 10,
                color = accColor,
                rotX = 90f,
                rotY = bodyYaw,
                metallic = accMet,
                roughness = accRough,
            )
        }

        if (hasStick) {
            // 3D Prop Staff / Walking Stick held in right hand
            addCylinder(
                out = out,
                center = rightHandPos + Vec3(0.02f * overallScale, 0.06f * overallScale, 0.06f * overallScale),
                radiusTop = 0.022f * overallScale,
                radiusBottom = 0.018f * overallScale,
                height = 1.15f * hScale,
                segments = 7,
                color = Color.rgb(120, 76, 42),
                rotX = 10f,
                rotY = bodyYaw,
                metallic = 0.12f,
                roughness = 0.72f,
            )
            addEllipsoid(
                out = out,
                center = rightHandPos + Vec3(0.02f * overallScale, 0.64f * hScale, 0.14f * overallScale),
                rx = 0.05f * overallScale,
                ry = 0.05f * overallScale,
                rz = 0.05f * overallScale,
                stacks = 4,
                slices = 7,
                color = accColor,
                rotY = bodyYaw,
                metallic = accMet,
                roughness = accRough,
                emissive = 0.22f,
            )
        }

        // ---------------------------------------------------------------------
        // 4. NECK, 3D SCULPTED HEAD, FACE, EYES, BROWS, NOSE, MOUTH & HAIR
        // ---------------------------------------------------------------------
        val headNod = (if (action == ThreeDActionPreset.DANCE) sin(timeSec * 7.2f) * 9f else sin(timeSec * 2.0f) * 3f) +
            (if (exprState.expression == ThreeDFacialExpression.SLEEPING) 14f * exprState.intensity else 0f)
        val headRollZ = bodyTiltZ + exprState.showConfusedTilt

        // Neck
        addCylinder(
            out = out,
            center = Vec3(0f, neckY, 0f),
            radiusTop = 0.065f * headScale.coerceAtMost(1.25f),
            radiusBottom = 0.075f * headScale.coerceAtMost(1.25f),
            height = 0.12f * hScale,
            segments = 7,
            color = darken(skinColor, 0.92f),
            rotY = bodyYaw,
            rotZ = bodyTiltZ,
            metallic = 0.06f,
            roughness = 0.70f,
        )

        val headPivot = Vec3(0f, headCenterY, 0f)

        // Primary 3D cranium ellipsoid
        addEllipsoid(
            out = out,
            center = headPivot,
            rx = headRx,
            ry = headRy,
            rz = headRz,
            stacks = 7,
            slices = 12,
            color = skinColor,
            rotX = headNod,
            rotY = bodyYaw,
            rotZ = headRollZ,
            metallic = 0.06f,
            roughness = 0.65f,
        )

        // Face shape sculptural contours
        when (cfg.faceShape) {
            ThreeDFaceShape.SQUARE_HERO -> {
                addBox(
                    out = out,
                    center = headOffset(headPivot, Vec3(0f, -headRy * 0.42f, headRz * 0.14f), headNod, bodyYaw, headRollZ),
                    size = Vec3(headRx * 1.48f, headRy * 0.72f, headRz * 1.44f),
                    color = skinColor,
                    rotX = headNod,
                    rotY = bodyYaw,
                    rotZ = headRollZ,
                    metallic = 0.06f,
                    roughness = 0.65f,
                )
            }
            ThreeDFaceShape.HEART_ANIME -> {
                addCone(
                    out = out,
                    center = headOffset(headPivot, Vec3(0f, -headRy * 0.72f, headRz * 0.20f), headNod, bodyYaw, headRollZ),
                    radiusTop = headRx * 0.56f,
                    radiusBottom = headRx * 0.14f,
                    height = headRy * 0.48f,
                    segments = 7,
                    color = skinColor,
                    rotX = headNod,
                    rotY = bodyYaw,
                    rotZ = headRollZ,
                    metallic = 0.06f,
                    roughness = 0.65f,
                )
            }
            ThreeDFaceShape.CHUBBY_COMIC -> {
                val cheekCol = blendColor(skinColor, Color.rgb(255, 132, 132), 0.18f)
                addEllipsoid(out, headOffset(headPivot, Vec3(-headRx * 0.64f, -headRy * 0.22f, headRz * 0.48f), headNod, bodyYaw, headRollZ), headRx * 0.34f, headRy * 0.28f, headRz * 0.32f, 4, 7, cheekCol, headNod, bodyYaw, headRollZ, 0.05f, 0.7f)
                addEllipsoid(out, headOffset(headPivot, Vec3(headRx * 0.64f, -headRy * 0.22f, headRz * 0.48f), headNod, bodyYaw, headRollZ), headRx * 0.34f, headRy * 0.28f, headRz * 0.32f, 4, 7, cheekCol, headNod, bodyYaw, headRollZ, 0.05f, 0.7f)
            }
            else -> Unit
        }

        // 3D Ears
        if (!isStickman) {
            val earColor = darken(skinColor, 0.94f)
            addEllipsoid(out, headOffset(headPivot, Vec3(-headRx * 0.98f, 0f, 0f), headNod, bodyYaw, headRollZ), 0.045f * headScale, 0.068f * headScale, 0.038f * headScale, 4, 6, earColor, headNod, bodyYaw, headRollZ, 0.05f, 0.68f)
            addEllipsoid(out, headOffset(headPivot, Vec3(headRx * 0.98f, 0f, 0f), headNod, bodyYaw, headRollZ), 0.045f * headScale, 0.068f * headScale, 0.038f * headScale, 4, 6, earColor, headNod, bodyYaw, headRollZ, 0.05f, 0.68f)
        }

        // 3D Eyes + Pupils + Interactive Gaze Movement + Animated Eyelids (Phase 2 + Phase 3 + Phase 8)
        buildEyesAndBrows(
            out = out,
            headPivot = headPivot,
            headRx = headRx,
            headRy = headRy,
            headRz = headRz,
            headScale = headScale,
            headNod = headNod,
            bodyYaw = bodyYaw,
            headRollZ = headRollZ,
            eyeStyle = cfg.eyeStyle,
            eyebrowStyle = cfg.eyebrowStyle,
            eyeColor = eyeColor,
            eyeLookX = cfg.eyeLookX,
            eyeLookY = cfg.eyeLookY,
            hairColor = hairColor,
            skinColor = skinColor,
            exprState = exprState,
            timeSec = timeSec,
        )

        // 3D Nose (Phase 2)
        buildNose(
            out = out,
            headPivot = headPivot,
            headRx = headRx,
            headRy = headRy,
            headRz = headRz,
            headScale = headScale,
            headNod = headNod,
            bodyYaw = bodyYaw,
            headRollZ = headRollZ,
            noseStyle = cfg.noseStyle,
            skinColor = skinColor,
        )

        // 3D Mouth + Animated Lip-Sync Jaw/Teeth/Visemes (Phase 2 + Phase 3 + Phase 5)
        buildAnimatedMouth(
            out = out,
            headPivot = headPivot,
            headRx = headRx,
            headRy = headRy,
            headRz = headRz,
            headScale = headScale,
            headNod = headNod,
            bodyYaw = bodyYaw,
            headRollZ = headRollZ,
            mouthStyle = cfg.mouthStyle,
            exprState = exprState,
            lipState = lipState,
        )

        // 3D Hair Style (Phase 2)
        buildHair(
            out = out,
            headPivot = headPivot,
            headRx = headRx,
            headRy = headRy,
            headRz = headRz,
            headScale = headScale,
            headNod = headNod,
            bodyYaw = bodyYaw,
            headRollZ = headRollZ,
            hairStyle = cfg.hairStyle,
            hairColor = hairColor,
        )

        // Head-mounted Accessories: Hat & Glasses (Phase 4)
        if (ThreeDAccessoryType.HAT in cloth.accessories) {
            buildHat(out, headPivot, headRx, headRy, headRz, headNod, bodyYaw, headRollZ, accColor, accMet, accRough)
        }
        if (ThreeDAccessoryType.GLASSES in cloth.accessories) {
            buildGlasses(out, headPivot, headRx, headRy, headRz, headScale, headNod, bodyYaw, headRollZ, accColor, accMet, accRough)
        }

        // 3D Secondary Expression Effects: Sleeping Zzz (Phase 3)
        if (exprState.showSleepZzz) {
            val drift = (timeSec * 0.55f) % 1f
            val zColor = Color.rgb(245, 197, 66)
            val zBase = Vec3(headRx * 1.15f + drift * 0.14f, headCenterY + headRy * 1.05f + drift * 0.36f, headRz * 0.35f)
            addBox(out, zBase + Vec3(0f, 0.08f, 0f), Vec3(0.14f, 0.03f, 0.03f), zColor, rotY = bodyYaw, emissive = 0.55f)
            addBox(out, zBase + Vec3(0f, 0.04f, 0f), Vec3(0.14f, 0.03f, 0.03f), zColor, rotY = bodyYaw, rotZ = 42f, emissive = 0.55f)
            addBox(out, zBase, Vec3(0.14f, 0.03f, 0.03f), zColor, rotY = bodyYaw, emissive = 0.55f)
        }

        return out
    }

    private fun buildLegAndShoe(
        out: MutableList<Tri3D>,
        hipPivot: Vec3,
        legLen: Float,
        legRadius: Float,
        shoeH: Float,
        footSizeScale: Float,
        swingX: Float,
        bodyYaw: Float,
        pantsStyle: ThreeDClothingPants,
        shoeStyle: ThreeDShoeStyle,
        pantsColor: Int,
        skinColor: Int,
        shoeColor: Int,
        clothMet: Float,
        clothRough: Float,
    ) {
        val isShorts = pantsStyle == ThreeDClothingPants.SHORTS
        val upperLen = if (isShorts) legLen * 0.48f else legLen * 0.92f
        val lowerLen = legLen - upperLen
        val rTop = legRadius
        val rMid = if (pantsStyle == ThreeDClothingPants.JOGGERS) legRadius * 0.78f else legRadius * 0.92f

        // Upper pants segment
        val upperCenter = hipPivot + rotateEuler(Vec3(0f, -upperLen * 0.5f, 0f), swingX, bodyYaw, 0f)
        addCylinder(
            out = out,
            center = upperCenter,
            radiusTop = rTop,
            radiusBottom = rMid,
            height = upperLen,
            segments = 7,
            color = pantsColor,
            rotX = swingX,
            rotY = bodyYaw,
            metallic = clothMet,
            roughness = clothRough,
        )

        // Lower leg (exposed skin for Shorts, cuff for Joggers/Jeans)
        if (lowerLen > 0.02f) {
            val lowerColor = if (isShorts) skinColor else darken(pantsColor, 0.85f)
            val lowerCenter = hipPivot + rotateEuler(Vec3(0f, -(upperLen + lowerLen * 0.5f), 0f), swingX, bodyYaw, 0f)
            addCylinder(
                out = out,
                center = lowerCenter,
                radiusTop = if (isShorts) legRadius * 0.72f else rMid * 0.95f,
                radiusBottom = if (isShorts) legRadius * 0.65f else rMid * 0.88f,
                height = lowerLen,
                segments = 7,
                color = lowerColor,
                rotX = swingX,
                rotY = bodyYaw,
                metallic = if (isShorts) 0.06f else clothMet,
                roughness = if (isShorts) 0.68f else clothRough,
            )
        }

        // Shoe at bottom of leg
        val anklePos = hipPivot + rotateEuler(Vec3(0f, -legLen, 0f), swingX, bodyYaw, 0f)
        val shoeFwd = rotateEuler(Vec3(0f, -shoeH * 0.45f, legRadius * 0.62f * footSizeScale), swingX, bodyYaw, 0f)
        val shoeCenter = anklePos + shoeFwd
        val shoeW = legRadius * 2.15f * footSizeScale
        val shoeL = legRadius * 3.35f * footSizeScale

        when (shoeStyle) {
            ThreeDShoeStyle.SNEAKERS -> {
                addBox(out, shoeCenter + Vec3(0f, shoeH * 0.14f, 0f), Vec3(shoeW, shoeH * 0.78f, shoeL), shoeColor, rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.22f, roughness = 0.45f)
                addBox(out, shoeCenter + Vec3(0f, -shoeH * 0.34f, 0f), Vec3(shoeW * 1.05f, shoeH * 0.32f, shoeL * 1.04f), Color.rgb(244, 247, 252), rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.10f, roughness = 0.65f)
            }
            ThreeDShoeStyle.BOOTS -> {
                addBox(out, shoeCenter, Vec3(shoeW * 1.12f, shoeH * 1.15f, shoeL * 1.08f), shoeColor, rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.20f, roughness = 0.62f)
                addCylinder(out, anklePos + Vec3(0f, shoeH * 0.75f, 0f), legRadius * 1.14f, legRadius * 1.10f, shoeH * 1.45f, 7, darken(shoeColor, 0.88f), rotX = swingX, rotY = bodyYaw, metallic = 0.20f, roughness = 0.62f)
            }
            ThreeDShoeStyle.FORMAL -> {
                addBox(out, shoeCenter, Vec3(shoeW * 0.94f, shoeH * 0.76f, shoeL * 1.16f), shoeColor, rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.48f, roughness = 0.22f)
            }
            ThreeDShoeStyle.SANDALS -> {
                addBox(out, shoeCenter + Vec3(0f, -shoeH * 0.28f, 0f), Vec3(shoeW, shoeH * 0.32f, shoeL), shoeColor, rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.10f, roughness = 0.72f)
                addBox(out, shoeCenter + Vec3(0f, shoeH * 0.04f, 0f), Vec3(shoeW * 0.86f, shoeH * 0.42f, shoeL * 0.82f), skinColor, rotX = swingX * 0.4f, rotY = bodyYaw, metallic = 0.06f, roughness = 0.68f)
                addBox(out, shoeCenter + Vec3(0f, shoeH * 0.24f, shoeL * 0.10f), Vec3(shoeW * 0.94f, shoeH * 0.18f, shoeL * 0.26f), shoeColor, rotX = swingX * 0.4f, rotY = bodyYaw)
            }
        }
    }

    private fun buildArm(
        out: MutableList<Tri3D>,
        shoulderPivot: Vec3,
        armLen: Float,
        armRad: Float,
        handSizeScale: Float,
        rotX: Float,
        rotY: Float,
        rotZ: Float,
        sleeveColor: Int,
        skinColor: Int,
        isShortSleeve: Boolean,
        clothMet: Float,
        clothRough: Float,
    ): Vec3 {
        val sleeveLen = if (isShortSleeve) armLen * 0.44f else armLen * 0.88f
        val forearmLen = armLen - sleeveLen

        val sleeveCenter = shoulderPivot + rotateEuler(Vec3(0f, -sleeveLen * 0.5f, 0f), rotX, rotY, rotZ)
        addCylinder(
            out = out,
            center = sleeveCenter,
            radiusTop = armRad * 1.05f,
            radiusBottom = armRad * 0.92f,
            height = sleeveLen,
            segments = 7,
            color = sleeveColor,
            rotX = rotX,
            rotY = rotY,
            rotZ = rotZ,
            metallic = clothMet,
            roughness = clothRough,
        )

        if (forearmLen > 0.02f) {
            val foreCenter = shoulderPivot + rotateEuler(Vec3(0f, -(sleeveLen + forearmLen * 0.5f), 0f), rotX, rotY, rotZ)
            addCylinder(
                out = out,
                center = foreCenter,
                radiusTop = armRad * 0.82f,
                radiusBottom = armRad * 0.72f,
                height = forearmLen,
                segments = 7,
                color = skinColor,
                rotX = rotX,
                rotY = rotY,
                rotZ = rotZ,
                metallic = 0.06f,
                roughness = 0.66f,
            )
        }

        val handPos = shoulderPivot + rotateEuler(Vec3(0f, -armLen - armRad * 0.55f * handSizeScale, 0f), rotX, rotY, rotZ)
        addEllipsoid(
            out = out,
            center = handPos,
            rx = armRad * 1.05f * handSizeScale,
            ry = armRad * 1.15f * handSizeScale,
            rz = armRad * 0.95f * handSizeScale,
            stacks = 4,
            slices = 7,
            color = skinColor,
            rotX = rotX,
            rotY = rotY,
            rotZ = rotZ,
            metallic = 0.06f,
            roughness = 0.66f,
        )
        return handPos
    }

    private fun buildEyesAndBrows(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headScale: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        eyeStyle: ThreeDEyeStyle,
        eyebrowStyle: ThreeDEyebrowStyle,
        eyeColor: Int,
        eyeLookX: Float,
        eyeLookY: Float,
        hairColor: Int,
        skinColor: Int,
        exprState: ThreeDExpressionFrameState,
        timeSec: Float,
    ) {
        val eyeX = headRx * 0.36f
        val eyeY = headRy * 0.14f
        val eyeZ = headRz * 0.88f

        val baseEyeW = when (eyeStyle) {
            ThreeDEyeStyle.CARTOON_BIG -> 0.048f
            ThreeDEyeStyle.ANIME_SPARKLE -> 0.052f
            ThreeDEyeStyle.CLASSIC_DOT -> 0.030f
            ThreeDEyeStyle.NARROW_COOL -> 0.050f
            ThreeDEyeStyle.ROUND_WIDE -> 0.060f
        } * headScale
        val baseEyeH = when (eyeStyle) {
            ThreeDEyeStyle.CARTOON_BIG -> 0.052f
            ThreeDEyeStyle.ANIME_SPARKLE -> 0.064f
            ThreeDEyeStyle.CLASSIC_DOT -> 0.032f
            ThreeDEyeStyle.NARROW_COOL -> 0.032f
            ThreeDEyeStyle.ROUND_WIDE -> 0.062f
        } * headScale

        val openFactor = (1f - exprState.blinkClosure * 0.88f - exprState.eyeSquint * 0.32f).coerceIn(0.14f, 1.25f)
        val scleraH = baseEyeH * openFactor
        val scleraCol = if (eyeStyle == ThreeDEyeStyle.CLASSIC_DOT) Color.rgb(18, 22, 34) else Color.rgb(248, 250, 255)
        val lidCol = darken(skinColor, 0.90f)

        // Phase 8: Interactive 3D eye movement + subtle life-like micro-saccade
        val saccadeX = sin(timeSec * 0.9f) * 0.08f
        val gazeShiftX = (eyeLookX.coerceIn(-1f, 1f) + saccadeX).coerceIn(-1f, 1f) * baseEyeW * 0.36f
        val gazeShiftY = eyeLookY.coerceIn(-1f, 1f) * scleraH * 0.30f

        for (side in listOf(-1f, 1f)) {
            val pos = headOffset(headPivot, Vec3(side * eyeX, eyeY, eyeZ), headNod, bodyYaw, headRollZ)
            if (exprState.blinkClosure > 0.78f) {
                // Closed eyelid bar (natural blink / Sleeping expression)
                addBox(out, pos, Vec3(baseEyeW * 1.9f, 0.016f * headScale, 0.025f * headScale), Color.rgb(24, 28, 42), headNod, bodyYaw, headRollZ)
            } else {
                addEllipsoid(out, pos, baseEyeW, scleraH, 0.030f * headScale, 4, 7, scleraCol, headNod, bodyYaw, headRollZ, 0.15f, 0.25f)
                if (eyeStyle != ThreeDEyeStyle.CLASSIC_DOT) {
                    val irisPos = headOffset(headPivot, Vec3(side * eyeX + gazeShiftX, eyeY + gazeShiftY, eyeZ + 0.024f * headScale), headNod, bodyYaw, headRollZ)
                    addEllipsoid(out, irisPos, baseEyeW * 0.56f, scleraH * 0.62f, 0.016f * headScale, 4, 6, eyeColor, headNod, bodyYaw, headRollZ, 0.30f, 0.20f)
                    val pupilPos = headOffset(headPivot, Vec3(side * eyeX + gazeShiftX * 1.08f, eyeY + gazeShiftY * 1.08f, eyeZ + 0.034f * headScale), headNod, bodyYaw, headRollZ)
                    addBox(out, pupilPos, Vec3(baseEyeW * 0.48f, scleraH * 0.54f, 0.012f * headScale), Color.rgb(12, 16, 24), headNod, bodyYaw, headRollZ)
                    if (eyeStyle == ThreeDEyeStyle.ANIME_SPARKLE || eyeStyle == ThreeDEyeStyle.CARTOON_BIG) {
                        val glintPos = headOffset(headPivot, Vec3(side * eyeX + gazeShiftX + 0.014f * headScale, eyeY + gazeShiftY + scleraH * 0.26f, eyeZ + 0.042f * headScale), headNod, bodyYaw, headRollZ)
                        addBox(out, glintPos, Vec3(0.014f * headScale, 0.014f * headScale, 0.008f * headScale), Color.WHITE, headNod, bodyYaw, headRollZ, emissive = 0.65f)
                    }
                }
                if (exprState.eyeSquint > 0.25f) {
                    val lidPos = headOffset(headPivot, Vec3(side * eyeX, eyeY + scleraH * 0.72f, eyeZ + 0.015f * headScale), headNod, bodyYaw, headRollZ)
                    addBox(out, lidPos, Vec3(baseEyeW * 2.0f, baseEyeH * 0.42f, 0.026f * headScale), lidCol, headNod, bodyYaw, headRollZ)
                }
            }

            // Crying animated 3D tears falling from eyes (Phase 3)
            if (exprState.showTears) {
                val tearDrop = ((timeSec * 1.9f + if (side > 0f) 0.45f else 0f) % 1f)
                val tearPos = headOffset(
                    headPivot,
                    Vec3(side * (eyeX * 1.04f), eyeY - baseEyeH - tearDrop * headRy * 0.62f, eyeZ + 0.028f * headScale),
                    headNod, bodyYaw, headRollZ
                )
                addEllipsoid(out, tearPos, 0.018f * headScale, 0.028f * headScale, 0.018f * headScale, 4, 6, Color.rgb(56, 189, 248), headNod, bodyYaw, headRollZ, 0.45f, 0.18f, emissive = 0.22f)
            }

            // 3D Animated Eyebrow
            val browThickness = when (eyebrowStyle) {
                ThreeDEyebrowStyle.NATURAL -> 0.020f
                ThreeDEyebrowStyle.THICK_COMIC -> 0.032f
                ThreeDEyebrowStyle.ARCHED -> 0.022f
                ThreeDEyebrowStyle.SLIM_ANIME -> 0.013f
                ThreeDEyebrowStyle.EXPRESSIVE_BOLD -> 0.036f
            } * headScale
            val browWidth = baseEyeW * 2.25f
            val browTilt = if (side < 0f) exprState.leftBrowTiltDeg else exprState.rightBrowTiltDeg
            val browPos = headOffset(
                headPivot,
                Vec3(side * eyeX, eyeY + baseEyeH + (0.042f + exprState.browLiftOffset) * headScale, eyeZ + 0.025f * headScale),
                headNod, bodyYaw, headRollZ
            )
            addBox(
                out = out,
                center = browPos,
                size = Vec3(browWidth, browThickness, 0.026f * headScale),
                color = hairColor,
                rotX = headNod,
                rotY = bodyYaw,
                rotZ = headRollZ + browTilt,
                metallic = 0.08f,
                roughness = 0.72f,
            )
        }
    }

    private fun buildNose(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headScale: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        noseStyle: ThreeDNoseStyle,
        skinColor: Int,
    ) {
        val noseColor = darken(skinColor, 0.92f)
        val nosePos = headOffset(headPivot, Vec3(0f, -headRy * 0.05f, headRz * 0.98f), headNod, bodyYaw, headRollZ)
        when (noseStyle) {
            ThreeDNoseStyle.BUTTON -> {
                addEllipsoid(out, nosePos, 0.028f * headScale, 0.026f * headScale, 0.032f * headScale, 4, 6, noseColor, headNod, bodyYaw, headRollZ, 0.06f, 0.65f)
            }
            ThreeDNoseStyle.ROUND_CARTOON -> {
                addEllipsoid(out, nosePos + Vec3(0f, 0f, 0.015f * headScale), 0.044f * headScale, 0.038f * headScale, 0.048f * headScale, 4, 7, blendColor(noseColor, Color.rgb(255, 130, 110), 0.22f), headNod, bodyYaw, headRollZ, 0.08f, 0.58f)
            }
            ThreeDNoseStyle.SCULPTED -> {
                addBox(out, nosePos, Vec3(0.034f * headScale, 0.072f * headScale, 0.044f * headScale), noseColor, headNod - 12f, bodyYaw, headRollZ, 0.06f, 0.65f)
            }
            ThreeDNoseStyle.SMALL_ANIME -> {
                addBox(out, nosePos, Vec3(0.018f * headScale, 0.032f * headScale, 0.024f * headScale), noseColor, headNod - 10f, bodyYaw, headRollZ, 0.06f, 0.65f)
            }
            ThreeDNoseStyle.LONG_FUNNY -> {
                val longPos = headOffset(headPivot, Vec3(0f, -headRy * 0.05f, headRz * 1.15f), headNod, bodyYaw, headRollZ)
                addCone(out, longPos, 0.016f * headScale, 0.036f * headScale, 0.13f * headScale, 7, noseColor, headNod + 90f, bodyYaw, headRollZ, 0.06f, 0.62f)
            }
        }
    }

    private fun buildAnimatedMouth(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headScale: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        mouthStyle: ThreeDMouthStyle,
        exprState: ThreeDExpressionFrameState,
        lipState: ThreeDLipSyncFrameState,
    ) {
        val baseWidth = when (mouthStyle) {
            ThreeDMouthStyle.CARTOON_SMILE -> headRx * 0.62f
            ThreeDMouthStyle.ANIME_CLEAN -> headRx * 0.44f
            ThreeDMouthStyle.WIDE_COMEDY -> headRx * 0.84f
            ThreeDMouthStyle.REALISTIC_LIP -> headRx * 0.54f
        }
        val mouthW = (baseWidth * lipState.mouthWidthFactor).coerceIn(headRx * 0.24f, headRx * 0.96f)
        val openH = (lipState.openness * headRy * 0.44f).coerceAtLeast(0f)
        val mouthY = -headRy * 0.38f - lipState.jawDrop * headScale * 0.5f
        val mouthZ = headRz * 0.92f

        val cavityCol = Color.rgb(68, 16, 26)
        val tongueCol = Color.rgb(232, 92, 110)
        val lipCol = Color.rgb(164, 52, 62)

        if (openH > 0.012f * headScale) {
            // 3D open mouth cavity (viseme shape)
            val center = headOffset(headPivot, Vec3(0f, mouthY, mouthZ), headNod, bodyYaw, headRollZ)
            if (lipState.mouthShape == ThreeDMouthShape.ROUND_OO || lipState.mouthShape == ThreeDMouthShape.SMALL_O) {
                addEllipsoid(out, center, mouthW * 0.52f, openH * 0.65f, 0.026f * headScale, 4, 7, cavityCol, headNod, bodyYaw, headRollZ, 0.1f, 0.5f)
            } else {
                addBox(out, center, Vec3(mouthW, openH, 0.028f * headScale), cavityCol, headNod, bodyYaw, headRollZ, 0.08f, 0.6f)
            }

            // Upper white 3D teeth row
            if (lipState.showUpperTeeth) {
                val teethPos = headOffset(headPivot, Vec3(0f, mouthY + openH * 0.30f, mouthZ + 0.012f * headScale), headNod, bodyYaw, headRollZ)
                addBox(out, teethPos, Vec3(mouthW * 0.84f, max(0.014f * headScale, openH * 0.28f), 0.018f * headScale), Color.rgb(252, 252, 255), headNod, bodyYaw, headRollZ, 0.2f, 0.25f)
            }

            // Lower tongue inside wide open mouth
            if (lipState.openness > 0.38f) {
                val tonguePos = headOffset(headPivot, Vec3(0f, mouthY - openH * 0.26f, mouthZ + 0.010f * headScale), headNod, bodyYaw, headRollZ)
                addEllipsoid(out, tonguePos, mouthW * 0.32f, openH * 0.24f, 0.018f * headScale, 4, 6, tongueCol, headNod, bodyYaw, headRollZ, 0.15f, 0.4f)
            }
        } else {
            // Closed expressive 3D mouth bar with angled smile/frown corners
            val curve = exprState.smileCurve
            val barH = (if (mouthStyle == ThreeDMouthStyle.REALISTIC_LIP) 0.022f else 0.016f) * headScale
            val midPos = headOffset(headPivot, Vec3(0f, mouthY, mouthZ), headNod, bodyYaw, headRollZ)
            addBox(out, midPos, Vec3(mouthW * 0.56f, barH, 0.020f * headScale), lipCol, headNod, bodyYaw, headRollZ)

            val cornerDy = curve * 0.026f * headScale
            val cornerTilt = curve * 24f
            val leftCorner = headOffset(headPivot, Vec3(-mouthW * 0.36f, mouthY + cornerDy, mouthZ - 0.008f * headScale), headNod, bodyYaw, headRollZ)
            val rightCorner = headOffset(headPivot, Vec3(mouthW * 0.36f, mouthY + cornerDy, mouthZ - 0.008f * headScale), headNod, bodyYaw, headRollZ)
            addBox(out, leftCorner, Vec3(mouthW * 0.34f, barH * 0.9f, 0.018f * headScale), lipCol, headNod, bodyYaw, headRollZ - cornerTilt)
            addBox(out, rightCorner, Vec3(mouthW * 0.34f, barH * 0.9f, 0.018f * headScale), lipCol, headNod, bodyYaw, headRollZ + cornerTilt)
        }
    }

    private fun buildHair(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headScale: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        hairStyle: ThreeDHairStyle,
        hairColor: Int,
    ) {
        if (hairStyle == ThreeDHairStyle.BALD) return
        val hairDark = darken(hairColor, 0.85f)

        when (hairStyle) {
            ThreeDHairStyle.SHORT_CLASSIC -> {
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.42f, -headRz * 0.08f), headNod, bodyYaw, headRollZ), headRx * 1.08f, headRy * 0.70f, headRz * 1.08f, 5, 10, hairColor, headNod, bodyYaw, headRollZ, 0.14f, 0.58f)
                addBox(out, headOffset(headPivot, Vec3(0f, headRy * 0.72f, headRz * 0.52f), headNod, bodyYaw, headRollZ), Vec3(headRx * 1.35f, headRy * 0.24f, headRz * 0.52f), hairColor, headNod, bodyYaw, headRollZ, 0.14f, 0.58f)
            }
            ThreeDHairStyle.SPIKY_ANIME -> {
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.38f, -headRz * 0.12f), headNod, bodyYaw, headRollZ), headRx * 1.08f, headRy * 0.68f, headRz * 1.08f, 5, 9, hairColor, headNod, bodyYaw, headRollZ, 0.18f, 0.50f)
                val spikes = listOf(
                    Triple(Vec3(0f, headRy * 1.15f, headRz * 0.22f), 20f, 0f),
                    Triple(Vec3(-headRx * 0.58f, headRy * 1.02f, headRz * 0.12f), 12f, 26f),
                    Triple(Vec3(headRx * 0.58f, headRy * 1.02f, headRz * 0.12f), 12f, -26f),
                    Triple(Vec3(-headRx * 0.32f, headRy * 1.05f, -headRz * 0.42f), -22f, 16f),
                    Triple(Vec3(headRx * 0.32f, headRy * 1.05f, -headRz * 0.42f), -22f, -16f),
                )
                spikes.forEach { (off, rx, rz) ->
                    addCone(out, headOffset(headPivot, off, headNod, bodyYaw, headRollZ), 0.01f, headRx * 0.34f, headRy * 0.72f, 6, hairColor, headNod + rx, bodyYaw, headRollZ + rz, 0.20f, 0.48f)
                }
            }
            ThreeDHairStyle.CURLY_AFRO -> {
                val puffs = listOf(
                    Vec3(0f, headRy * 0.78f, 0f),
                    Vec3(-headRx * 0.72f, headRy * 0.56f, 0f),
                    Vec3(headRx * 0.72f, headRy * 0.56f, 0f),
                    Vec3(-headRx * 0.46f, headRy * 0.88f, -headRz * 0.35f),
                    Vec3(headRx * 0.46f, headRy * 0.88f, -headRz * 0.35f),
                    Vec3(0f, headRy * 0.42f, -headRz * 0.78f),
                )
                puffs.forEach { off ->
                    addEllipsoid(out, headOffset(headPivot, off, headNod, bodyYaw, headRollZ), headRx * 0.62f, headRy * 0.56f, headRz * 0.62f, 4, 7, hairColor, headNod, bodyYaw, headRollZ, 0.08f, 0.78f)
                }
            }
            ThreeDHairStyle.SIDE_PART_PRO -> {
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.46f, -headRz * 0.08f), headNod, bodyYaw, headRollZ), headRx * 1.06f, headRy * 0.64f, headRz * 1.06f, 5, 9, hairColor, headNod, bodyYaw, headRollZ, 0.22f, 0.44f)
                addBox(out, headOffset(headPivot, Vec3(headRx * 0.22f, headRy * 0.82f, headRz * 0.46f), headNod, bodyYaw, headRollZ), Vec3(headRx * 1.28f, headRy * 0.26f, headRz * 0.54f), hairDark, headNod, bodyYaw, headRollZ - 10f, 0.24f, 0.40f)
            }
            ThreeDHairStyle.PONYTAIL -> {
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.42f, -headRz * 0.10f), headNod, bodyYaw, headRollZ), headRx * 1.08f, headRy * 0.68f, headRz * 1.08f, 5, 9, hairColor, headNod, bodyYaw, headRollZ, 0.16f, 0.54f)
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.12f, -headRz * 1.32f), headNod, bodyYaw, headRollZ), headRx * 0.38f, headRy * 0.86f, headRz * 0.40f, 5, 8, hairDark, headNod - 18f, bodyYaw, headRollZ, 0.16f, 0.54f)
            }
            ThreeDHairStyle.BOB_CUT -> {
                addEllipsoid(out, headOffset(headPivot, Vec3(0f, headRy * 0.44f, -headRz * 0.12f), headNod, bodyYaw, headRollZ), headRx * 1.12f, headRy * 0.72f, headRz * 1.12f, 5, 9, hairColor, headNod, bodyYaw, headRollZ, 0.16f, 0.52f)
                addBox(out, headOffset(headPivot, Vec3(-headRx * 0.96f, -headRy * 0.18f, -headRz * 0.08f), headNod, bodyYaw, headRollZ), Vec3(headRx * 0.36f, headRy * 1.22f, headRz * 1.24f), hairDark, headNod, bodyYaw, headRollZ, 0.16f, 0.52f)
                addBox(out, headOffset(headPivot, Vec3(headRx * 0.96f, -headRy * 0.18f, -headRz * 0.08f), headNod, bodyYaw, headRollZ), Vec3(headRx * 0.36f, headRy * 1.22f, headRz * 1.24f), hairDark, headNod, bodyYaw, headRollZ, 0.16f, 0.52f)
            }
            ThreeDHairStyle.BALD -> Unit
        }
    }

    private fun buildHat(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        color: Int,
        metallic: Float,
        roughness: Float,
    ) {
        // 3D Cap crown + forward visor brim
        addEllipsoid(
            out = out,
            center = headOffset(headPivot, Vec3(0f, headRy * 0.82f, 0f), headNod, bodyYaw, headRollZ),
            rx = headRx * 1.16f,
            ry = headRy * 0.54f,
            rz = headRz * 1.16f,
            stacks = 5,
            slices = 9,
            color = color,
            rotX = headNod,
            rotY = bodyYaw,
            rotZ = headRollZ,
            metallic = metallic,
            roughness = roughness,
        )
        addBox(
            out = out,
            center = headOffset(headPivot, Vec3(0f, headRy * 0.72f, headRz * 1.10f), headNod, bodyYaw, headRollZ),
            size = Vec3(headRx * 1.85f, headRy * 0.14f, headRz * 0.96f),
            color = darken(color, 0.82f),
            rotX = headNod + 6f,
            rotY = bodyYaw,
            rotZ = headRollZ,
            metallic = metallic,
            roughness = roughness,
        )
    }

    private fun buildGlasses(
        out: MutableList<Tri3D>,
        headPivot: Vec3,
        headRx: Float,
        headRy: Float,
        headRz: Float,
        headScale: Float,
        headNod: Float,
        bodyYaw: Float,
        headRollZ: Float,
        color: Int,
        metallic: Float,
        roughness: Float,
    ) {
        val eyeX = headRx * 0.37f
        val eyeY = headRy * 0.14f
        val glassZ = headRz * 1.06f
        val lensW = headRx * 0.54f
        val lensH = headRy * 0.40f
        val lensTint = Color.rgb(28, 42, 68)

        for (side in listOf(-1f, 1f)) {
            val lensPos = headOffset(headPivot, Vec3(side * eyeX, eyeY, glassZ), headNod, bodyYaw, headRollZ)
            addBox(out, lensPos, Vec3(lensW, lensH, 0.022f * headScale), color, headNod, bodyYaw, headRollZ, metallic, roughness)
            addBox(out, headOffset(headPivot, Vec3(side * eyeX, eyeY, glassZ + 0.008f * headScale), headNod, bodyYaw, headRollZ), Vec3(lensW * 0.76f, lensH * 0.72f, 0.016f * headScale), lensTint, headNod, bodyYaw, headRollZ, 0.65f, 0.15f)
            // Side temple arm
            addBox(out, headOffset(headPivot, Vec3(side * headRx * 1.04f, eyeY, headRz * 0.25f), headNod, bodyYaw, headRollZ), Vec3(0.018f * headScale, 0.022f * headScale, headRz * 1.55f), color, headNod, bodyYaw, headRollZ, metallic, roughness)
        }
        // Nose bridge
        addBox(out, headOffset(headPivot, Vec3(0f, eyeY + 0.01f * headScale, glassZ), headNod, bodyYaw, headRollZ), Vec3(eyeX * 0.9f, 0.024f * headScale, 0.022f * headScale), color, headNod, bodyYaw, headRollZ, metallic, roughness)
    }

    // -------------------------------------------------------------------------
    // REAL 3D POLYHEDRAL GEOMETRY PRIMITIVES
    // -------------------------------------------------------------------------

    private fun headOffset(pivot: Vec3, local: Vec3, rotX: Float, rotY: Float, rotZ: Float): Vec3 =
        pivot + rotateEuler(local, rotX, rotY, rotZ)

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
                val local = Vec3(
                    x = cosPhi * cos(theta).toFloat() * rx,
                    y = sinPhi * ry,
                    z = cosPhi * sin(theta).toFloat() * rz,
                )
                center + rotateEuler(local, rotX, rotY, rotZ)
            }
        }
        for (s in 0 until stacks) {
            for (sl in 0 until slices) {
                val nextSl = (sl + 1) % slices
                val a = rings[s][sl]
                val b = rings[s][nextSl]
                val c = rings[s + 1][nextSl]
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
            if (radiusTop > 0.012f) out.add(Tri3D(topCenter, topRing[i], topRing[n], color, metallic, emissive, roughness))
            if (radiusBottom > 0.012f) out.add(Tri3D(botCenter, botRing[n], botRing[i], color, metallic, emissive, roughness))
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
        metallic: Float = 0.2f,
        roughness: Float = 0.5f,
    ) {
        addCylinder(out, center, radiusTop, radiusBottom, height, segments, color, rotX, rotY, rotZ, metallic, roughness)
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

    private fun darken(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )

    private fun lighten(color: Int, factor: Float): Int = Color.rgb(
        (Color.red(color) * factor).toInt().coerceIn(0, 255),
        (Color.green(color) * factor).toInt().coerceIn(0, 255),
        (Color.blue(color) * factor).toInt().coerceIn(0, 255),
    )

    private fun blendColor(a: Int, b: Int, t: Float): Int {
        val c = t.coerceIn(0f, 1f)
        return Color.rgb(
            (Color.red(a) * (1f - c) + Color.red(b) * c).toInt().coerceIn(0, 255),
            (Color.green(a) * (1f - c) + Color.green(b) * c).toInt().coerceIn(0, 255),
            (Color.blue(a) * (1f - c) + Color.blue(b) * c).toInt().coerceIn(0, 255),
        )
    }
}
