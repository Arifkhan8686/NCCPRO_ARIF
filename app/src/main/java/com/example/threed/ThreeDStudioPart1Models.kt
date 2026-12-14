package com.example.threed

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddBox
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Publish
import androidx.compose.material.icons.rounded.Texture
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.core.ExportResolution
import com.example.data.model.AspectRatioPreset
import org.json.JSONArray
import org.json.JSONObject

// -----------------------------------------------------------------------------
// SECTION 1: 11 CORE 3D ANIMATION STUDIO SECTIONS
// -----------------------------------------------------------------------------

enum class ThreeDStudioSection(
    val id: String,
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector,
) {
    HOME(
        id = "home",
        label = "Home",
        shortLabel = "Home",
        subtitle = "Dashboard, recent projects & templates",
        icon = Icons.Rounded.Home,
    ),
    NEW_PROJECT(
        id = "new_project",
        label = "New Project",
        shortLabel = "Project",
        subtitle = "Project setup, templates, canvas, resolution & FPS",
        icon = Icons.Rounded.AddBox,
    ),
    MODELING(
        id = "modeling",
        label = "3D Modeling",
        shortLabel = "Model",
        subtitle = "Primitives & 13 real-time 3D mesh operations",
        icon = Icons.Rounded.ViewInAr,
    ),
    CHARACTER(
        id = "character",
        label = "Character Studio",
        shortLabel = "Character",
        subtitle = "Human, Cartoon & Animal character creation tools",
        icon = Icons.Rounded.Face,
    ),
    TIMELINE(
        id = "timeline",
        label = "Animation Timeline",
        shortLabel = "Timeline",
        subtitle = "Multi-track keyframes, actions, playback & camera",
        icon = Icons.Rounded.MovieCreation,
    ),
    RIGGING(
        id = "rigging",
        label = "Rigging Studio",
        shortLabel = "Rigging",
        subtitle = "Skeleton, bones, IK/FK, auto-rig, weights & face rig",
        icon = Icons.Rounded.Hub,
    ),
    MATERIALS(
        id = "materials",
        label = "Materials",
        shortLabel = "Materials",
        subtitle = "Matte, Glossy, Metallic, Transparent & Toon shaders",
        icon = Icons.Rounded.Texture,
    ),
    LIGHTING(
        id = "lighting",
        label = "Lighting",
        shortLabel = "Lighting",
        subtitle = "Directional, Point, Spot, Ambient & Soft Shadows",
        icon = Icons.Rounded.LightMode,
    ),
    VFX(
        id = "vfx",
        label = "VFX Studio",
        shortLabel = "VFX",
        subtitle = "Outline glow, stylized shaders, fog & studio backdrops",
        icon = Icons.Rounded.BlurOn,
    ),
    AI_3D(
        id = "ai_3d",
        label = "AI 3D Studio",
        shortLabel = "AI 3D",
        subtitle = "Procedural 3D prompt generator & NCC PRO AI Hub",
        icon = Icons.Rounded.AutoAwesome,
    ),
    RENDER_EXPORT(
        id = "render_export",
        label = "Render & Export",
        shortLabel = "Export",
        subtitle = "720p–4K · 24/30/60 FPS MP4 with 3s NCC PRO outro",
        icon = Icons.Rounded.Publish,
    );

    companion object {
        fun fromId(id: String?): ThreeDStudioSection =
            entries.firstOrNull { it.id == id } ?: MODELING
    }
}

// -----------------------------------------------------------------------------
// SECTION 2: PROJECT TEMPLATES & SCENE SETUP
// -----------------------------------------------------------------------------

enum class ThreeDProjectTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val environment: ThreeDEnvironmentPreset,
    val aspectRatio: AspectRatioPreset,
    val defaultFps: Int,
    val defaultResolution: ExportResolution,
) {
    HERO_STAGE(
        id = "hero_stage",
        title = "Hero Character Stage",
        subtitle = "Studio dais, rigged 3D character & spotlight",
        environment = ThreeDEnvironmentPreset.STUDIO,
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        defaultFps = 30,
        defaultResolution = ExportResolution.FHD_1080P,
    ),
    VILLAGE_STORY(
        id = "village_story",
        title = "Cartoon Village Story",
        subtitle = "2 characters in 3D Village with lip-sync",
        environment = ThreeDEnvironmentPreset.VILLAGE,
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        defaultFps = 30,
        defaultResolution = ExportResolution.FHD_1080P,
    ),
    PRODUCT_TURNTABLE(
        id = "product_turntable",
        title = "Product 3D Turntable",
        subtitle = "Metallic torus & crystal showcase at 60 FPS",
        environment = ThreeDEnvironmentPreset.STUDIO,
        aspectRatio = AspectRatioPreset.RATIO_1_1,
        defaultFps = 60,
        defaultResolution = ExportResolution.QHD_2K,
    ),
    ANIMAL_ADVENTURE(
        id = "animal_adventure",
        title = "Animal Friends Forest",
        subtitle = "Stylized 3D Fox & Bunny characters in Forest",
        environment = ThreeDEnvironmentPreset.FOREST,
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        defaultFps = 30,
        defaultResolution = ExportResolution.FHD_1080P,
    ),
    CITY_CINEMA(
        id = "city_cinema",
        title = "City Cinema Intro",
        subtitle = "Human hero, 3D Title & Sport Car in City",
        environment = ThreeDEnvironmentPreset.CITY,
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        defaultFps = 24,
        defaultResolution = ExportResolution.UHD_4K,
    ),
    GREEN_SCREEN_VFX(
        id = "green_screen_vfx",
        title = "Green Screen Studio",
        subtitle = "Chroma-key rigged hero for video compositing",
        environment = ThreeDEnvironmentPreset.GREEN_SCREEN,
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        defaultFps = 60,
        defaultResolution = ExportResolution.FHD_1080P,
    );

    companion object {
        fun fromId(id: String?): ThreeDProjectTemplate =
            entries.firstOrNull { it.id == id } ?: HERO_STAGE
    }
}

data class ThreeDSceneSetupConfig(
    val canvasGridUnits: Int = 8,
    val unitScaleLabel: String = "Meters (m)",
    val showAxisGizmo: Boolean = true,
    val snapToGrid: Boolean = true,
)

// -----------------------------------------------------------------------------
// SECTION 3: 3D MODELING & MESH TOOLS (7 Primitives + 13 Mesh Operations)
// -----------------------------------------------------------------------------

enum class ThreeDMeshPrimitive(
    val id: String,
    val label: String,
    val defaultPrimaryArgb: Long,
    val defaultAccentArgb: Long,
) {
    CUBE("cube", "Cube", 0xFF2979FFL, 0xFFF5C542L),
    SPHERE("sphere", "Sphere", 0xFF00E5FFL, 0xFFF5C542L),
    CYLINDER("cylinder", "Cylinder", 0xFF10B981L, 0xFFF5C542L),
    CONE("cone", "Cone", 0xFFF59E0BL, 0xFF00E5FFL),
    TORUS("torus", "Torus", 0xFFA855F7L, 0xFFF5C542L),
    PLANE("plane", "Plane", 0xFF475569L, 0xFF38BDF8L),
    CUSTOM_MESH("custom_mesh", "Custom Mesh", 0xFF38BDF8L, 0xFFF5C542L);

    companion object {
        fun fromId(id: String?): ThreeDMeshPrimitive? =
            entries.firstOrNull { it.id == id }
    }
}

enum class ThreeDMeshOperation(
    val id: String,
    val label: String,
    val shortHint: String,
) {
    EXTRUDE("extrude", "Extrude", "Pull top/outer faces outward"),
    INSET("inset", "Inset", "Shrink face rings inward"),
    BEVEL("bevel", "Bevel", "Chamfer sharp edges smoothly"),
    LOOP_CUT("loop_cut", "Loop Cut", "Add edge loop subdivisions"),
    KNIFE_TOOL("knife_tool", "Knife Tool", "Slice mesh along diagonal cut"),
    MERGE_VERTICES("merge_vertices", "Merge Vertices", "Weld nearby vertices cleanly"),
    SUBDIVIDE("subdivide", "Subdivide", "Split triangles 1-to-4"),
    SMOOTH("smooth", "Smooth", "Laplacian surface smoothing"),
    SCULPT("sculpt", "Sculpt", "Organic inflate/pinch/twist sculpt"),
    BOOLEAN("boolean", "Boolean", "Union / Subtract / Intersect CSG"),
    MIRROR("mirror", "Mirror", "Symmetrical X / Y / Z reflection"),
    ARRAY("array", "Array", "Linear multi-instance 3D array"),
    REMESH("remesh", "Remesh", "Uniform voxel-grid retessellation");

    companion object {
        fun fromId(id: String?): ThreeDMeshOperation =
            entries.firstOrNull { it.id == id } ?: EXTRUDE
    }
}

enum class ThreeDMirrorAxis(val id: String, val label: String) {
    NONE("none", "Off"),
    X("x", "X-Axis"),
    Y("y", "Y-Axis"),
    Z("z", "Z-Axis");

    companion object {
        fun fromId(id: String?): ThreeDMirrorAxis =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ThreeDBooleanMode(val id: String, val label: String) {
    NONE("none", "Off"),
    UNION("union", "Union"),
    SUBTRACT("subtract", "Subtract"),
    INTERSECT("intersect", "Intersect");

    companion object {
        fun fromId(id: String?): ThreeDBooleanMode =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

enum class ThreeDSculptMode(val id: String, val label: String) {
    INFLATE("inflate", "Inflate"),
    PINCH("pinch", "Pinch"),
    TWIST("twist", "Twist");

    companion object {
        fun fromId(id: String?): ThreeDSculptMode =
            entries.firstOrNull { it.id == id } ?: INFLATE
    }
}

data class ThreeDMeshModifierSpec(
    val primitiveOverride: ThreeDMeshPrimitive? = null,
    val extrudeDepth: Float = 0f,
    val insetAmount: Float = 0f,
    val bevelWidth: Float = 0f,
    val loopCutCount: Int = 0,
    val knifeCutEnabled: Boolean = false,
    val knifeAngleDeg: Float = 35f,
    val mergeThreshold: Float = 0f,
    val subdivisionLevel: Int = 0,
    val smoothIterations: Int = 0,
    val sculptStrength: Float = 0f,
    val sculptMode: ThreeDSculptMode = ThreeDSculptMode.INFLATE,
    val booleanMode: ThreeDBooleanMode = ThreeDBooleanMode.NONE,
    val mirrorAxis: ThreeDMirrorAxis = ThreeDMirrorAxis.NONE,
    val arrayCount: Int = 1,
    val arraySpacingX: Float = 1.25f,
    val remeshDensity: Int = 0,
    val appliedOps: List<String> = emptyList(),
) {
    val hasActiveModifiers: Boolean
        get() = extrudeDepth > 0.01f ||
            insetAmount > 0.01f ||
            bevelWidth > 0.01f ||
            loopCutCount > 0 ||
            knifeCutEnabled ||
            mergeThreshold > 0.005f ||
            subdivisionLevel > 0 ||
            smoothIterations > 0 ||
            sculptStrength > 0.01f ||
            booleanMode != ThreeDBooleanMode.NONE ||
            mirrorAxis != ThreeDMirrorAxis.NONE ||
            arrayCount > 1 ||
            remeshDensity > 0

    fun clamped(): ThreeDMeshModifierSpec = copy(
        extrudeDepth = extrudeDepth.coerceIn(0f, 1.5f),
        insetAmount = insetAmount.coerceIn(0f, 0.45f),
        bevelWidth = bevelWidth.coerceIn(0f, 0.35f),
        loopCutCount = loopCutCount.coerceIn(0, 4),
        knifeAngleDeg = knifeAngleDeg.coerceIn(-75f, 75f),
        mergeThreshold = mergeThreshold.coerceIn(0f, 0.25f),
        subdivisionLevel = subdivisionLevel.coerceIn(0, 2),
        smoothIterations = smoothIterations.coerceIn(0, 3),
        sculptStrength = sculptStrength.coerceIn(0f, 0.65f),
        arrayCount = arrayCount.coerceIn(1, 5),
        arraySpacingX = arraySpacingX.coerceIn(0.6f, 2.6f),
        remeshDensity = remeshDensity.coerceIn(0, 3),
        appliedOps = appliedOps.distinct().takeLast(13),
    )

    fun recordOp(op: ThreeDMeshOperation): ThreeDMeshModifierSpec =
        copy(appliedOps = (appliedOps.filterNot { it == op.id } + op.id).takeLast(13))

    fun toJson(): JSONObject = JSONObject().apply {
        put("prim", primitiveOverride?.id ?: "")
        put("ext", extrudeDepth.toDouble())
        put("ins", insetAmount.toDouble())
        put("bev", bevelWidth.toDouble())
        put("lcut", loopCutCount)
        put("knf", knifeCutEnabled)
        put("knfA", knifeAngleDeg.toDouble())
        put("mrg", mergeThreshold.toDouble())
        put("sub", subdivisionLevel)
        put("smt", smoothIterations)
        put("scp", sculptStrength.toDouble())
        put("scpM", sculptMode.id)
        put("bool", booleanMode.id)
        put("mir", mirrorAxis.id)
        put("arrN", arrayCount)
        put("arrS", arraySpacingX.toDouble())
        put("rem", remeshDensity)
        put("ops", JSONArray().apply { appliedOps.forEach { put(it) } })
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDMeshModifierSpec {
            if (obj == null) return ThreeDMeshModifierSpec()
            val opsArr = obj.optJSONArray("ops")
            val ops = buildList {
                if (opsArr != null) {
                    for (i in 0 until opsArr.length()) {
                        val s = opsArr.optString(i)
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            return ThreeDMeshModifierSpec(
                primitiveOverride = obj.optString("prim", "").takeIf { it.isNotBlank() }?.let { ThreeDMeshPrimitive.fromId(it) },
                extrudeDepth = obj.optDouble("ext", 0.0).toFloat(),
                insetAmount = obj.optDouble("ins", 0.0).toFloat(),
                bevelWidth = obj.optDouble("bev", 0.0).toFloat(),
                loopCutCount = obj.optInt("lcut", 0),
                knifeCutEnabled = obj.optBoolean("knf", false),
                knifeAngleDeg = obj.optDouble("knfA", 35.0).toFloat(),
                mergeThreshold = obj.optDouble("mrg", 0.0).toFloat(),
                subdivisionLevel = obj.optInt("sub", 0),
                smoothIterations = obj.optInt("smt", 0),
                sculptStrength = obj.optDouble("scp", 0.0).toFloat(),
                sculptMode = ThreeDSculptMode.fromId(obj.optString("scpM")),
                booleanMode = ThreeDBooleanMode.fromId(obj.optString("bool")),
                mirrorAxis = ThreeDMirrorAxis.fromId(obj.optString("mir")),
                arrayCount = obj.optInt("arrN", 1),
                arraySpacingX = obj.optDouble("arrS", 1.25).toFloat(),
                remeshDensity = obj.optInt("rem", 0),
                appliedOps = ops,
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// SECTION 4: CHARACTER CREATION TOOLS (10 Required Tools + Archetypes)
// -----------------------------------------------------------------------------

enum class ThreeDCharacterArchetype(val id: String, val label: String) {
    HUMAN("human", "Human Character"),
    CARTOON("cartoon", "Cartoon Character"),
    ANIMAL("animal", "Animal Character");

    companion object {
        fun fromId(id: String?): ThreeDCharacterArchetype =
            entries.firstOrNull { it.id == id } ?: CARTOON
    }
}

enum class ThreeDAnimalSpecies(
    val id: String,
    val label: String,
    val defaultFurArgb: Long,
    val earAccentArgb: Long,
) {
    CAT("cat", "3D Cat", 0xFFF59E0BL, 0xFFFFB4C8L),
    DOG("dog", "3D Dog", 0xFFB47442L, 0xFF5C3820L),
    FOX("fox", "3D Fox", 0xFFEA580CL, 0xFFFFF7EDL),
    BEAR("bear", "3D Bear", 0xFF784421L, 0xFFD9A87CL),
    BUNNY("bunny", "3D Bunny", 0xFFE2E8F0L, 0xFFF9A8D4L);

    companion object {
        fun fromId(id: String?): ThreeDAnimalSpecies =
            entries.firstOrNull { it.id == id } ?: FOX
    }
}

enum class ThreeDCharacterSubTool(val id: String, val label: String) {
    HUMAN_CHARACTER("human_character", "Human Character"),
    CARTOON_CHARACTER("cartoon_character", "Cartoon Character"),
    ANIMAL_CHARACTER("animal_character", "Animal Character"),
    FACE_CREATOR("face_creator", "Face Creator"),
    BODY_EDITOR("body_editor", "Body Editor"),
    HAIR_CREATOR("hair_creator", "Hair Creator"),
    EYE_EDITOR("eye_editor", "Eye Editor"),
    CLOTHING_CREATOR("clothing_creator", "Clothing Creator"),
    SHOES_CREATOR("shoes_creator", "Shoes Creator"),
    CHARACTER_CUSTOMIZER("character_customizer", "Character Customizer");
}

// -----------------------------------------------------------------------------
// SECTION 5: RIGGING STUDIO MODELS (10 Required Rigging Tools + Bones/IK/FK)
// -----------------------------------------------------------------------------

enum class ThreeDRiggingTool(val id: String, val label: String, val description: String) {
    ADD_SKELETON("add_skeleton", "Add Skeleton", "Attach full humanoid or animal 3D armature"),
    BONE_CREATION("bone_creation", "Bone Creation", "Add new child bone to selected joint"),
    BONE_EDITING("bone_editing", "Bone Editing", "Adjust bone length, roll & joint position"),
    IK_CONTROLLER("ik_controller", "IK Controller", "Inverse Kinematics hand & foot targets"),
    FK_CONTROLLER("fk_controller", "FK Controller", "Forward Kinematics direct bone rotation"),
    AUTO_RIGGING("auto_rigging", "Auto Rigging", "Auto-fit skeleton to character proportions"),
    SKIN_BINDING("skin_binding", "Skin Binding", "Bind 3D mesh vertices to armature bones"),
    WEIGHT_PAINTING("weight_painting", "Weight Painting", "Inspect & paint bone vertex influence"),
    JOINT_CONTROL("joint_control", "Joint Control", "Articulate head, spine, arms & legs"),
    FACIAL_RIGGING("facial_rigging", "Facial Rigging", "Drive jaw, brow, smile & eyelid rig bones");
}

enum class ThreeDRigControlMode(val id: String, val label: String) {
    IK("ik", "IK Solver"),
    FK("fk", "FK Direct"),
    HYBRID("hybrid", "IK + FK Hybrid");

    companion object {
        fun fromId(id: String?): ThreeDRigControlMode =
            entries.firstOrNull { it.id == id } ?: HYBRID
    }
}

data class ThreeDBoneNode(
    val id: String,
    val name: String,
    val parentId: String? = null,
    val head: Vec3 = Vec3(),
    val tail: Vec3 = Vec3(0f, 0.35f, 0f),
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val weight: Float = 0.85f,
    val isIkTarget: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("n", name)
        put("p", parentId ?: "")
        put("hx", head.x.toDouble()); put("hy", head.y.toDouble()); put("hz", head.z.toDouble())
        put("tx", tail.x.toDouble()); put("ty", tail.y.toDouble()); put("tz", tail.z.toDouble())
        put("rx", rotX.toDouble()); put("ry", rotY.toDouble()); put("rz", rotZ.toDouble())
        put("w", weight.toDouble())
        put("ik", isIkTarget)
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDBoneNode? {
            if (obj == null) return null
            val id = obj.optString("id", "").ifBlank { return null }
            return ThreeDBoneNode(
                id = id,
                name = obj.optString("n", id),
                parentId = obj.optString("p", "").takeIf { it.isNotBlank() },
                head = Vec3(
                    obj.optDouble("hx", 0.0).toFloat(),
                    obj.optDouble("hy", 0.0).toFloat(),
                    obj.optDouble("hz", 0.0).toFloat(),
                ),
                tail = Vec3(
                    obj.optDouble("tx", 0.0).toFloat(),
                    obj.optDouble("ty", 0.35).toFloat(),
                    obj.optDouble("tz", 0.0).toFloat(),
                ),
                rotX = obj.optDouble("rx", 0.0).toFloat().coerceIn(-120f, 120f),
                rotY = obj.optDouble("ry", 0.0).toFloat().coerceIn(-120f, 120f),
                rotZ = obj.optDouble("rz", 0.0).toFloat().coerceIn(-120f, 120f),
                weight = obj.optDouble("w", 0.85).toFloat().coerceIn(0f, 1f),
                isIkTarget = obj.optBoolean("ik", false),
            )
        }
    }
}

data class ThreeDRigSpec(
    val hasSkeleton: Boolean = false,
    val showBonesOverlay: Boolean = false,
    val showWeightHeatmap: Boolean = false,
    val autoRigged: Boolean = false,
    val skinBound: Boolean = false,
    val controlMode: ThreeDRigControlMode = ThreeDRigControlMode.HYBRID,
    val activeBoneId: String = "spine",
    val ikLeftHandY: Float = 0f,
    val ikRightHandY: Float = 0f,
    val ikLeftFootY: Float = 0f,
    val ikRightFootY: Float = 0f,
    val weightBrushRadius: Float = 0.45f,
    val weightBrushStrength: Float = 0.80f,
    val facialJawOpen: Float = 0f,
    val facialBrowRaise: Float = 0f,
    val facialSmile: Float = 0.25f,
    val facialBlink: Float = 0f,
    val bones: List<ThreeDBoneNode> = emptyList(),
) {
    val activeBone: ThreeDBoneNode?
        get() = bones.firstOrNull { it.id == activeBoneId } ?: bones.firstOrNull()

    fun updateBone(boneId: String, transform: (ThreeDBoneNode) -> ThreeDBoneNode): ThreeDRigSpec =
        copy(bones = bones.map { if (it.id == boneId) transform(it) else it })

    fun toJson(): JSONObject = JSONObject().apply {
        put("has", hasSkeleton)
        put("show", showBonesOverlay)
        put("heat", showWeightHeatmap)
        put("auto", autoRigged)
        put("bind", skinBound)
        put("mode", controlMode.id)
        put("act", activeBoneId)
        put("ikLH", ikLeftHandY.toDouble())
        put("ikRH", ikRightHandY.toDouble())
        put("ikLF", ikLeftFootY.toDouble())
        put("ikRF", ikRightFootY.toDouble())
        put("wRad", weightBrushRadius.toDouble())
        put("wStr", weightBrushStrength.toDouble())
        put("fJaw", facialJawOpen.toDouble())
        put("fBrw", facialBrowRaise.toDouble())
        put("fSml", facialSmile.toDouble())
        put("fBlk", facialBlink.toDouble())
        put("bones", JSONArray().apply { bones.forEach { put(it.toJson()) } })
    }

    companion object {
        fun createHumanoidSkeleton(heightScale: Float = 1.0f, torsoWidth: Float = 1.0f): List<ThreeDBoneNode> {
            val h = heightScale.coerceIn(0.75f, 1.35f)
            val w = torsoWidth.coerceIn(0.45f, 1.35f)
            return listOf(
                ThreeDBoneNode("root", "Root Pelvis", null, Vec3(0f, 0.72f * h, 0f), Vec3(0f, 0.92f * h, 0f), weight = 1.0f),
                ThreeDBoneNode("spine", "Spine", "root", Vec3(0f, 0.92f * h, 0f), Vec3(0f, 1.32f * h, 0f), weight = 0.95f),
                ThreeDBoneNode("neck", "Neck", "spine", Vec3(0f, 1.32f * h, 0f), Vec3(0f, 1.48f * h, 0f), weight = 0.90f),
                ThreeDBoneNode("head", "Head", "neck", Vec3(0f, 1.48f * h, 0f), Vec3(0f, 1.92f * h, 0f), weight = 1.0f),
                ThreeDBoneNode("arm_l", "Left Arm", "spine", Vec3(-0.28f * w, 1.28f * h, 0f), Vec3(-0.56f * w, 0.96f * h, 0f), weight = 0.85f),
                ThreeDBoneNode("hand_l", "Left Hand IK", "arm_l", Vec3(-0.56f * w, 0.96f * h, 0f), Vec3(-0.68f * w, 0.74f * h, 0f), weight = 0.80f, isIkTarget = true),
                ThreeDBoneNode("arm_r", "Right Arm", "spine", Vec3(0.28f * w, 1.28f * h, 0f), Vec3(0.56f * w, 0.96f * h, 0f), weight = 0.85f),
                ThreeDBoneNode("hand_r", "Right Hand IK", "arm_r", Vec3(0.56f * w, 0.96f * h, 0f), Vec3(0.68f * w, 0.74f * h, 0f), weight = 0.80f, isIkTarget = true),
                ThreeDBoneNode("leg_l", "Left Leg", "root", Vec3(-0.16f * w, 0.72f * h, 0f), Vec3(-0.18f * w, 0.36f * h, 0f), weight = 0.90f),
                ThreeDBoneNode("foot_l", "Left Foot IK", "leg_l", Vec3(-0.18f * w, 0.36f * h, 0f), Vec3(-0.18f * w, 0.04f * h, 0.12f), weight = 0.85f, isIkTarget = true),
                ThreeDBoneNode("leg_r", "Right Leg", "root", Vec3(0.16f * w, 0.72f * h, 0f), Vec3(0.18f * w, 0.36f * h, 0f), weight = 0.90f),
                ThreeDBoneNode("foot_r", "Right Foot IK", "leg_r", Vec3(0.18f * w, 0.36f * h, 0f), Vec3(0.18f * w, 0.04f * h, 0.12f), weight = 0.85f, isIkTarget = true),
            )
        }

        fun fromJson(obj: JSONObject?): ThreeDRigSpec {
            if (obj == null) return ThreeDRigSpec()
            val arr = obj.optJSONArray("bones")
            val parsedBones = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        ThreeDBoneNode.fromJson(arr.optJSONObject(i))?.let { add(it) }
                    }
                }
            }
            return ThreeDRigSpec(
                hasSkeleton = obj.optBoolean("has", false),
                showBonesOverlay = obj.optBoolean("show", false),
                showWeightHeatmap = obj.optBoolean("heat", false),
                autoRigged = obj.optBoolean("auto", false),
                skinBound = obj.optBoolean("bind", false),
                controlMode = ThreeDRigControlMode.fromId(obj.optString("mode")),
                activeBoneId = obj.optString("act", "spine").ifBlank { "spine" },
                ikLeftHandY = obj.optDouble("ikLH", 0.0).toFloat().coerceIn(-0.6f, 0.8f),
                ikRightHandY = obj.optDouble("ikRH", 0.0).toFloat().coerceIn(-0.6f, 0.8f),
                ikLeftFootY = obj.optDouble("ikLF", 0.0).toFloat().coerceIn(-0.3f, 0.6f),
                ikRightFootY = obj.optDouble("ikRF", 0.0).toFloat().coerceIn(-0.3f, 0.6f),
                weightBrushRadius = obj.optDouble("wRad", 0.45).toFloat().coerceIn(0.1f, 1.0f),
                weightBrushStrength = obj.optDouble("wStr", 0.80).toFloat().coerceIn(0.05f, 1.0f),
                facialJawOpen = obj.optDouble("fJaw", 0.0).toFloat().coerceIn(0f, 1f),
                facialBrowRaise = obj.optDouble("fBrw", 0.0).toFloat().coerceIn(-1f, 1f),
                facialSmile = obj.optDouble("fSml", 0.25).toFloat().coerceIn(0f, 1f),
                facialBlink = obj.optDouble("fBlk", 0.0).toFloat().coerceIn(0f, 1f),
                bones = parsedBones,
            )
        }
    }
}
