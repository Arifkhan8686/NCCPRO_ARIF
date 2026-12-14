package com.example.threed

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Lightweight 3D vector for transforms, mesh geometry, lighting, and camera projection.
 */
data class Vec3(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
) {
    operator fun plus(o: Vec3): Vec3 = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3): Vec3 = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float): Vec3 = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3): Vec3 = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x,
    )

    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 1f, 0f)
    }

    companion object {
        fun lerp(a: Vec3, b: Vec3, t: Float): Vec3 {
            val c = t.coerceIn(0f, 1f)
            return Vec3(
                x = a.x + (b.x - a.x) * c,
                y = a.y + (b.y - a.y) * c,
                z = a.z + (b.z - a.z) * c,
            )
        }
    }
}

/**
 * Shared shaded 3D triangle primitive passed from procedural 3D character/prop mesh builders
 * into [ThreeDRenderer]'s perspective projection & Blinn-Phong lighting pipeline.
 */
internal data class Tri3D(
    val a: Vec3,
    val b: Vec3,
    val c: Vec3,
    val baseColor: Int,
    val metallic: Float = 0.22f,
    val emissive: Float = 0f,
    val roughness: Float = 0.45f,
)

/**
 * Built-in 3D character/object presets plus external .glb/.gltf model import.
 * Preserves all existing NCC PRO presets and adds [CARTOON_CHARACTER] for the full
 * Phase 2–5 customizable 3D Cartoon Character rig.
 */
enum class ThreeDModelPreset(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultPrimaryArgb: Long,
    val defaultAccentArgb: Long,
) {
    CARTOON_CHARACTER(
        id = "cartoon_character",
        label = "3D Cartoon Hero",
        subtitle = "Customizable 3D character with face, outfit & lip-sync",
        defaultPrimaryArgb = 0xFF2979FFL,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    CYBER_BOT(
        id = "cyber_bot",
        label = "Cyber Hero",
        subtitle = "Articulated 3D mech character",
        defaultPrimaryArgb = 0xFF2979FFL,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    STYLIZED_AVATAR(
        id = "stylized_avatar",
        label = "Studio Avatar",
        subtitle = "3D creator character rig",
        defaultPrimaryArgb = 0xFF1E3A8AL,
        defaultAccentArgb = 0xFF00E5FFL,
    ),
    HOVER_DRONE(
        id = "hover_drone",
        label = "Cinema Drone",
        subtitle = "3D aerial quad-rotor prop",
        defaultPrimaryArgb = 0xFF334155L,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    PRISM_TROPHY(
        id = "prism_trophy",
        label = "Gold Crystal",
        subtitle = "Faceted 3D emblem & rings",
        defaultPrimaryArgb = 0xFFF5C542L,
        defaultAccentArgb = 0xFF00E5FFL,
    ),
    OBJECT_3D(
        id = "object_3d",
        label = "3D Object / Prop",
        subtitle = "Primitive, 3D Text, Furniture, Vehicle, Tree or Building",
        defaultPrimaryArgb = 0xFF2979FFL,
        defaultAccentArgb = 0xFFF5C542L,
    ),
    CUSTOM_GLTF(
        id = "custom_gltf",
        label = "Imported .GLB/.GLTF",
        subtitle = "Custom 3D mesh with safe fallback",
        defaultPrimaryArgb = 0xFF38BDF8L,
        defaultAccentArgb = 0xFFF5C542L,
    );

    companion object {
        val builtInPresets: List<ThreeDModelPreset> = listOf(
            CARTOON_CHARACTER,
            OBJECT_3D,
            CYBER_BOT,
            STYLIZED_AVATAR,
            HOVER_DRONE,
            PRISM_TROPHY,
        )

        fun fromId(id: String): ThreeDModelPreset =
            entries.firstOrNull { it.id == id } ?: CARTOON_CHARACTER
    }
}

// -----------------------------------------------------------------------------
// PHASE 2: 3D CHARACTER CREATOR MODELS (8 Styles + Face, Hair, Proportions)
// -----------------------------------------------------------------------------

enum class ThreeDCharacterStyle(
    val id: String,
    val label: String,
    val defaultSkinArgb: Long,
    val defaultHairArgb: Long,
    val defaultTopArgb: Long,
    val defaultPantsArgb: Long,
    val defaultShoeArgb: Long,
    val defaultTop: ThreeDClothingTop,
    val defaultHeadScale: Float,
    val defaultHeightScale: Float,
    val defaultTorsoWidth: Float,
) {
    CLASSIC_COMIC(
        id = "classic_comic",
        label = "3D Classic Comic",
        defaultSkinArgb = 0xFFFFD6B0L,
        defaultHairArgb = 0xFF231F20L,
        defaultTopArgb = 0xFF2979FFL,
        defaultPantsArgb = 0xFF1E293BL,
        defaultShoeArgb = 0xFFE53935L,
        defaultTop = ThreeDClothingTop.TSHIRT,
        defaultHeadScale = 1.05f,
        defaultHeightScale = 1.0f,
        defaultTorsoWidth = 1.0f,
    ),
    STICKMAN(
        id = "stickman",
        label = "3D Stickman",
        defaultSkinArgb = 0xFFF8FAACL,
        defaultHairArgb = 0xFF0F172AL,
        defaultTopArgb = 0xFF1E293BL,
        defaultPantsArgb = 0xFF1E293BL,
        defaultShoeArgb = 0xFFF5C542L,
        defaultTop = ThreeDClothingTop.TSHIRT,
        defaultHeadScale = 0.95f,
        defaultHeightScale = 1.04f,
        defaultTorsoWidth = 0.42f,
    ),
    VILLAGE_CHARACTER(
        id = "village_character",
        label = "3D Village Character",
        defaultSkinArgb = 0xFFE6AC7EL,
        defaultHairArgb = 0xFF1C1917L,
        defaultTopArgb = 0xFFF59E0BL,
        defaultPantsArgb = 0xFFF3E8D2L,
        defaultShoeArgb = 0xFF6D4C41L,
        defaultTop = ThreeDClothingTop.SHIRT,
        defaultHeadScale = 1.02f,
        defaultHeightScale = 1.0f,
        defaultTorsoWidth = 1.02f,
    ),
    MODERN_HOODIE(
        id = "modern_hoodie",
        label = "3D Modern Hoodie",
        defaultSkinArgb = 0xFFFFCFA8L,
        defaultHairArgb = 0xFF2D1E18L,
        defaultTopArgb = 0xFF1D4ED8L,
        defaultPantsArgb = 0xFF0F172AL,
        defaultShoeArgb = 0xFFFFFFFFL,
        defaultTop = ThreeDClothingTop.HOODIE,
        defaultHeadScale = 1.04f,
        defaultHeightScale = 1.02f,
        defaultTorsoWidth = 1.08f,
    ),
    CHIBI_CHARACTER(
        id = "chibi_character",
        label = "3D Chibi Character",
        defaultSkinArgb = 0xFFFFE2C6L,
        defaultHairArgb = 0xFF5C6BC0L,
        defaultTopArgb = 0xFFEC407AL,
        defaultPantsArgb = 0xFF1E3A8AL,
        defaultShoeArgb = 0xFFF5C542L,
        defaultTop = ThreeDClothingTop.HOODIE,
        defaultHeadScale = 1.48f,
        defaultHeightScale = 0.78f,
        defaultTorsoWidth = 0.96f,
    ),
    ANIME_CHARACTER(
        id = "anime_character",
        label = "3D Anime Character",
        defaultSkinArgb = 0xFFFFE5CCL,
        defaultHairArgb = 0xFF1A237EL,
        defaultTopArgb = 0xFF0F172AL,
        defaultPantsArgb = 0xFF334155L,
        defaultShoeArgb = 0xFF2979FFL,
        defaultTop = ThreeDClothingTop.JACKET,
        defaultHeadScale = 1.10f,
        defaultHeightScale = 1.06f,
        defaultTorsoWidth = 0.88f,
    ),
    FUNNY_CARTOON(
        id = "funny_cartoon",
        label = "3D Funny Cartoon",
        defaultSkinArgb = 0xFFFFD29DL,
        defaultHairArgb = 0xFFD97706L,
        defaultTopArgb = 0xFF10B981L,
        defaultPantsArgb = 0xFF7C3AEDL,
        defaultShoeArgb = 0xFFEF4444L,
        defaultTop = ThreeDClothingTop.TSHIRT,
        defaultHeadScale = 1.24f,
        defaultHeightScale = 0.94f,
        defaultTorsoWidth = 1.22f,
    ),
    PROFESSIONAL_HUMAN(
        id = "professional_human",
        label = "3D Professional Human",
        defaultSkinArgb = 0xFFE8B48AL,
        defaultHairArgb = 0xFF261C15L,
        defaultTopArgb = 0xFF1E293BL,
        defaultPantsArgb = 0xFF0F172AL,
        defaultShoeArgb = 0xFF1C1917L,
        defaultTop = ThreeDClothingTop.JACKET,
        defaultHeadScale = 0.90f,
        defaultHeightScale = 1.12f,
        defaultTorsoWidth = 1.04f,
    );

    companion object {
        fun fromId(id: String?): ThreeDCharacterStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC_COMIC
    }
}

enum class ThreeDFaceShape(val id: String, val label: String) {
    ROUND("round", "Round"),
    OVAL("oval", "Oval"),
    SQUARE_HERO("square_hero", "Hero Jaw"),
    HEART_ANIME("heart_anime", "Anime Chin"),
    CHUBBY_COMIC("chubby_comic", "Comic Round");

    companion object {
        fun fromId(id: String?): ThreeDFaceShape = entries.firstOrNull { it.id == id } ?: ROUND
    }
}

enum class ThreeDEyeStyle(val id: String, val label: String) {
    CARTOON_BIG("cartoon_big", "Cartoon Big"),
    ANIME_SPARKLE("anime_sparkle", "Anime Sparkle"),
    CLASSIC_DOT("classic_dot", "Classic"),
    NARROW_COOL("narrow_cool", "Cool Narrow"),
    ROUND_WIDE("round_wide", "Wide Goofy");

    companion object {
        fun fromId(id: String?): ThreeDEyeStyle = entries.firstOrNull { it.id == id } ?: CARTOON_BIG
    }
}

enum class ThreeDEyebrowStyle(val id: String, val label: String) {
    NATURAL("natural", "Natural"),
    THICK_COMIC("thick_comic", "Thick Comic"),
    ARCHED("arched", "Arched"),
    SLIM_ANIME("slim_anime", "Slim"),
    EXPRESSIVE_BOLD("expressive_bold", "Bold");

    companion object {
        fun fromId(id: String?): ThreeDEyebrowStyle = entries.firstOrNull { it.id == id } ?: NATURAL
    }
}

enum class ThreeDNoseStyle(val id: String, val label: String) {
    BUTTON("button", "Button"),
    ROUND_CARTOON("round_cartoon", "Cartoon Bulb"),
    SCULPTED("sculpted", "Sculpted"),
    SMALL_ANIME("small_anime", "Small Anime"),
    LONG_FUNNY("long_funny", "Funny Long");

    companion object {
        fun fromId(id: String?): ThreeDNoseStyle = entries.firstOrNull { it.id == id } ?: BUTTON
    }
}

enum class ThreeDMouthStyle(val id: String, val label: String) {
    CARTOON_SMILE("cartoon_smile", "Cartoon"),
    ANIME_CLEAN("anime_clean", "Anime"),
    WIDE_COMEDY("wide_comedy", "Wide Comedy"),
    REALISTIC_LIP("realistic_lip", "Sculpted");

    companion object {
        fun fromId(id: String?): ThreeDMouthStyle = entries.firstOrNull { it.id == id } ?: CARTOON_SMILE
    }
}

enum class ThreeDHairStyle(val id: String, val label: String) {
    SHORT_CLASSIC("short_classic", "Short Classic"),
    SPIKY_ANIME("spiky_anime", "Spiky Anime"),
    CURLY_AFRO("curly_afro", "Curly Volume"),
    SIDE_PART_PRO("side_part_pro", "Side Part Pro"),
    PONYTAIL("ponytail", "Ponytail"),
    BOB_CUT("bob_cut", "Bob Cut"),
    BALD("bald", "Bald");

    companion object {
        fun fromId(id: String?): ThreeDHairStyle = entries.firstOrNull { it.id == id } ?: SHORT_CLASSIC
    }
}

data class ThreeDBodyProportions(
    val heightScale: Float = 1.0f,
    val headSizeScale: Float = 1.05f,
    val torsoWidthScale: Float = 1.0f,
    val armLengthScale: Float = 1.0f,
    val legLengthScale: Float = 1.0f,
    val handSizeScale: Float = 1.0f,
    val footSizeScale: Float = 1.0f,
    val characterScale: Float = 1.0f,
) {
    fun clamped(): ThreeDBodyProportions = copy(
        heightScale = heightScale.coerceIn(0.65f, 1.40f),
        headSizeScale = headSizeScale.coerceIn(0.65f, 1.75f),
        torsoWidthScale = torsoWidthScale.coerceIn(0.40f, 1.50f),
        armLengthScale = armLengthScale.coerceIn(0.60f, 1.55f),
        legLengthScale = legLengthScale.coerceIn(0.60f, 1.55f),
        handSizeScale = handSizeScale.coerceIn(0.60f, 1.65f),
        footSizeScale = footSizeScale.coerceIn(0.60f, 1.65f),
        characterScale = characterScale.coerceIn(0.50f, 2.00f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("h", heightScale.toDouble())
        put("head", headSizeScale.toDouble())
        put("torso", torsoWidthScale.toDouble())
        put("arm", armLengthScale.toDouble())
        put("leg", legLengthScale.toDouble())
        put("hand", handSizeScale.toDouble())
        put("foot", footSizeScale.toDouble())
        put("scale", characterScale.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDBodyProportions {
            if (obj == null) return ThreeDBodyProportions()
            return ThreeDBodyProportions(
                heightScale = obj.optDouble("h", 1.0).toFloat(),
                headSizeScale = obj.optDouble("head", 1.05).toFloat(),
                torsoWidthScale = obj.optDouble("torso", 1.0).toFloat(),
                armLengthScale = obj.optDouble("arm", 1.0).toFloat(),
                legLengthScale = obj.optDouble("leg", 1.0).toFloat(),
                handSizeScale = obj.optDouble("hand", 1.0).toFloat(),
                footSizeScale = obj.optDouble("foot", 1.0).toFloat(),
                characterScale = obj.optDouble("scale", 1.0).toFloat(),
            ).clamped()
        }
    }
}

// -----------------------------------------------------------------------------
// PHASE 3: 3D FACIAL EXPRESSIONS (9 Expressions + Intensity + Keyframes)
// -----------------------------------------------------------------------------

enum class ThreeDFacialExpression(val id: String, val label: String) {
    HAPPY("happy", "Happy"),
    ANGRY("angry", "Angry"),
    SAD("sad", "Sad"),
    SURPRISED("surprised", "Surprised"),
    LAUGHING("laughing", "Laughing"),
    CRYING("crying", "Crying"),
    TALKING("talking", "Talking"),
    SLEEPING("sleeping", "Sleeping"),
    CONFUSED("confused", "Confused");

    companion object {
        fun fromId(id: String?): ThreeDFacialExpression =
            entries.firstOrNull { it.id == id } ?: HAPPY
    }
}

data class ThreeDExpressionKeyframe(
    val timeMs: Long,
    val expression: ThreeDFacialExpression,
    val intensity: Float = 0.85f,
)

// -----------------------------------------------------------------------------
// PHASE 4: 3D CLOTHING & ACCESSORIES (Materials + Colors + Combinable Props)
// -----------------------------------------------------------------------------

enum class ThreeDClothingTop(val id: String, val label: String) {
    TSHIRT("tshirt", "T-Shirt"),
    SHIRT("shirt", "Shirt"),
    HOODIE("hoodie", "Hoodie"),
    JACKET("jacket", "Jacket");

    companion object {
        fun fromId(id: String?): ThreeDClothingTop = entries.firstOrNull { it.id == id } ?: TSHIRT
    }
}

enum class ThreeDClothingPants(val id: String, val label: String) {
    JEANS("jeans", "Jeans"),
    TROUSERS("trousers", "Formal Pants"),
    SHORTS("shorts", "Shorts"),
    JOGGERS("joggers", "Joggers");

    companion object {
        fun fromId(id: String?): ThreeDClothingPants = entries.firstOrNull { it.id == id } ?: JEANS
    }
}

enum class ThreeDShoeStyle(val id: String, val label: String) {
    SNEAKERS("sneakers", "Sneakers"),
    BOOTS("boots", "Boots"),
    FORMAL("formal", "Formal Shoes"),
    SANDALS("sandals", "Sandals");

    companion object {
        fun fromId(id: String?): ThreeDShoeStyle = entries.firstOrNull { it.id == id } ?: SNEAKERS
    }
}

enum class ThreeDAccessoryType(val id: String, val label: String) {
    HAT("hat", "Hat"),
    GLASSES("glasses", "Glasses"),
    MICROPHONE("microphone", "Microphone"),
    MEGAPHONE("megaphone", "Megaphone"),
    STICK("stick", "Stick"),
    BAG("bag", "Bag");

    companion object {
        fun fromId(id: String?): ThreeDAccessoryType? = entries.firstOrNull { it.id == id }
    }
}

enum class ThreeDMaterialFinish(
    val id: String,
    val label: String,
    val metallic: Float,
    val roughness: Float,
) {
    MATTE("matte", "Matte", 0.05f, 0.82f),
    FABRIC("fabric", "Fabric", 0.10f, 0.72f),
    SATIN("satin", "Satin", 0.30f, 0.42f),
    GLOSSY("glossy", "Glossy", 0.55f, 0.18f),
    METALLIC("metallic", "Metallic", 0.85f, 0.14f);

    companion object {
        fun fromId(id: String?): ThreeDMaterialFinish = entries.firstOrNull { it.id == id } ?: FABRIC
    }
}

data class ThreeDClothingSpec(
    val topStyle: ThreeDClothingTop = ThreeDClothingTop.TSHIRT,
    val pantsStyle: ThreeDClothingPants = ThreeDClothingPants.JEANS,
    val shoeStyle: ThreeDShoeStyle = ThreeDShoeStyle.SNEAKERS,
    val topColorArgb: Long = 0xFF2979FFL,
    val pantsColorArgb: Long = 0xFF1E293BL,
    val shoeColorArgb: Long = 0xFFE53935L,
    val accessoryColorArgb: Long = 0xFFF5C542L,
    val clothingMaterial: ThreeDMaterialFinish = ThreeDMaterialFinish.FABRIC,
    val accessoryMaterial: ThreeDMaterialFinish = ThreeDMaterialFinish.GLOSSY,
    val accessories: List<ThreeDAccessoryType> = emptyList(),
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("top", topStyle.id)
        put("pants", pantsStyle.id)
        put("shoes", shoeStyle.id)
        put("topCol", topColorArgb)
        put("pantsCol", pantsColorArgb)
        put("shoeCol", shoeColorArgb)
        put("accCol", accessoryColorArgb)
        put("mat", clothingMaterial.id)
        put("accMat", accessoryMaterial.id)
        put(
            "acc",
            JSONArray().apply { accessories.distinct().forEach { put(it.id) } }
        )
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDClothingSpec {
            if (obj == null) return ThreeDClothingSpec()
            val arr = obj.optJSONArray("acc")
            val accList = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        ThreeDAccessoryType.fromId(arr.optString(i))?.let { add(it) }
                    }
                }
            }.distinct()
            return ThreeDClothingSpec(
                topStyle = ThreeDClothingTop.fromId(obj.optString("top", ThreeDClothingTop.TSHIRT.id)),
                pantsStyle = ThreeDClothingPants.fromId(obj.optString("pants", ThreeDClothingPants.JEANS.id)),
                shoeStyle = ThreeDShoeStyle.fromId(obj.optString("shoes", ThreeDShoeStyle.SNEAKERS.id)),
                topColorArgb = obj.optLong("topCol", 0xFF2979FFL),
                pantsColorArgb = obj.optLong("pantsCol", 0xFF1E293BL),
                shoeColorArgb = obj.optLong("shoeCol", 0xFFE53935L),
                accessoryColorArgb = obj.optLong("accCol", 0xFFF5C542L),
                clothingMaterial = ThreeDMaterialFinish.fromId(obj.optString("mat", ThreeDMaterialFinish.FABRIC.id)),
                accessoryMaterial = ThreeDMaterialFinish.fromId(obj.optString("accMat", ThreeDMaterialFinish.GLOSSY.id)),
                accessories = accList,
            )
        }
    }
}

// -----------------------------------------------------------------------------
// PHASE 5: 3D LIP SYNC (Auto Lip-Sync, Mouth Flap, Talking, Shapes, Timeline)
// -----------------------------------------------------------------------------

enum class ThreeDMouthShape(val id: String, val label: String) {
    AUTO("auto", "Auto Viseme"),
    CLOSED("closed", "Closed (M/B/P)"),
    WIDE_AH("wide_ah", "Wide Ah (A)"),
    ROUND_OO("round_oo", "Round Oo (O/U)"),
    SMILE_EE("smile_ee", "Smile Ee (E/I)"),
    SMALL_O("small_o", "Small O"),
    TEETH_FV("teeth_fv", "Teeth F/V");

    companion object {
        fun fromId(id: String?): ThreeDMouthShape = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

data class ThreeDLipSyncKeyframe(
    val timeMs: Long,
    val mouthShape: ThreeDMouthShape,
    val openness: Float = 0.7f,
)

data class ThreeDLipSyncConfig(
    val autoLipSyncEnabled: Boolean = true,
    val mouthFlapEnabled: Boolean = true,
    val talkingEnabled: Boolean = false,
    val mouthShapeOverride: ThreeDMouthShape = ThreeDMouthShape.AUTO,
    val timingOffsetMs: Long = 0L,
    val timelineCues: List<ThreeDLipSyncKeyframe> = emptyList(),
) {
    fun withCue(timeMs: Long, shape: ThreeDMouthShape, openness: Float): ThreeDLipSyncConfig {
        val clampedT = timeMs.coerceAtLeast(0L)
        val filtered = timelineCues.filterNot { abs(it.timeMs - clampedT) <= 120L }
        val updated = (filtered + ThreeDLipSyncKeyframe(clampedT, shape, openness.coerceIn(0f, 1f)))
            .sortedBy { it.timeMs }
        return copy(timelineCues = updated)
    }

    fun withoutCueNear(timeMs: Long): ThreeDLipSyncConfig =
        copy(timelineCues = timelineCues.filterNot { abs(it.timeMs - timeMs) <= 150L })

    fun toJson(): JSONObject = JSONObject().apply {
        put("auto", autoLipSyncEnabled)
        put("flap", mouthFlapEnabled)
        put("talk", talkingEnabled)
        put("shape", mouthShapeOverride.id)
        put("offset", timingOffsetMs.coerceIn(-1_000L, 1_000L))
        put(
            "cues",
            JSONArray().apply {
                timelineCues.sortedBy { it.timeMs }.forEach { cue ->
                    put(
                        JSONObject().apply {
                            put("t", cue.timeMs)
                            put("s", cue.mouthShape.id)
                            put("o", cue.openness.toDouble())
                        }
                    )
                }
            }
        )
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDLipSyncConfig {
            if (obj == null) return ThreeDLipSyncConfig()
            val arr = obj.optJSONArray("cues")
            val cues = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val c = arr.optJSONObject(i) ?: continue
                        add(
                            ThreeDLipSyncKeyframe(
                                timeMs = c.optLong("t", 0L).coerceAtLeast(0L),
                                mouthShape = ThreeDMouthShape.fromId(c.optString("s", ThreeDMouthShape.AUTO.id)),
                                openness = c.optDouble("o", 0.7).toFloat().coerceIn(0f, 1f),
                            )
                        )
                    }
                }
            }.sortedBy { it.timeMs }
            return ThreeDLipSyncConfig(
                autoLipSyncEnabled = obj.optBoolean("auto", true),
                mouthFlapEnabled = obj.optBoolean("flap", true),
                talkingEnabled = obj.optBoolean("talk", false),
                mouthShapeOverride = ThreeDMouthShape.fromId(obj.optString("shape", ThreeDMouthShape.AUTO.id)),
                timingOffsetMs = obj.optLong("offset", 0L).coerceIn(-1_000L, 1_000L),
                timelineCues = cues,
            )
        }
    }
}

/**
 * Unified Phase 2–5 configuration for a customizable 3D Cartoon Character.
 */
data class ThreeDCharacterConfig(
    val style: ThreeDCharacterStyle = ThreeDCharacterStyle.CLASSIC_COMIC,
    val faceShape: ThreeDFaceShape = ThreeDFaceShape.ROUND,
    val eyeStyle: ThreeDEyeStyle = ThreeDEyeStyle.CARTOON_BIG,
    val eyebrowStyle: ThreeDEyebrowStyle = ThreeDEyebrowStyle.NATURAL,
    val noseStyle: ThreeDNoseStyle = ThreeDNoseStyle.BUTTON,
    val mouthStyle: ThreeDMouthStyle = ThreeDMouthStyle.CARTOON_SMILE,
    val hairStyle: ThreeDHairStyle = ThreeDHairStyle.SHORT_CLASSIC,
    val skinColorArgb: Long = ThreeDCharacterStyle.CLASSIC_COMIC.defaultSkinArgb,
    val hairColorArgb: Long = ThreeDCharacterStyle.CLASSIC_COMIC.defaultHairArgb,
    val eyeColorArgb: Long = 0xFF1E3A8AL,
    val eyeLookX: Float = 0f,
    val eyeLookY: Float = 0f,
    val proportions: ThreeDBodyProportions = ThreeDBodyProportions(),
    val expression: ThreeDFacialExpression = ThreeDFacialExpression.HAPPY,
    val expressionIntensity: Float = 0.85f,
    val expressionKeyframes: List<ThreeDExpressionKeyframe> = emptyList(),
    val clothing: ThreeDClothingSpec = ThreeDClothingSpec(),
    val lipSync: ThreeDLipSyncConfig = ThreeDLipSyncConfig(),
    val archetype: ThreeDCharacterArchetype = ThreeDCharacterArchetype.CARTOON,
    val animalSpecies: ThreeDAnimalSpecies = ThreeDAnimalSpecies.FOX,
) {
    fun withStylePreset(newStyle: ThreeDCharacterStyle): ThreeDCharacterConfig = copy(
        style = newStyle,
        skinColorArgb = newStyle.defaultSkinArgb,
        hairColorArgb = newStyle.defaultHairArgb,
        faceShape = when (newStyle) {
            ThreeDCharacterStyle.ANIME_CHARACTER -> ThreeDFaceShape.HEART_ANIME
            ThreeDCharacterStyle.FUNNY_CARTOON -> ThreeDFaceShape.CHUBBY_COMIC
            ThreeDCharacterStyle.PROFESSIONAL_HUMAN -> ThreeDFaceShape.SQUARE_HERO
            else -> ThreeDFaceShape.ROUND
        },
        eyeStyle = when (newStyle) {
            ThreeDCharacterStyle.ANIME_CHARACTER, ThreeDCharacterStyle.CHIBI_CHARACTER -> ThreeDEyeStyle.ANIME_SPARKLE
            ThreeDCharacterStyle.FUNNY_CARTOON -> ThreeDEyeStyle.ROUND_WIDE
            ThreeDCharacterStyle.STICKMAN -> ThreeDEyeStyle.CLASSIC_DOT
            else -> ThreeDEyeStyle.CARTOON_BIG
        },
        hairStyle = when (newStyle) {
            ThreeDCharacterStyle.ANIME_CHARACTER -> ThreeDHairStyle.SPIKY_ANIME
            ThreeDCharacterStyle.STICKMAN -> ThreeDHairStyle.BALD
            ThreeDCharacterStyle.PROFESSIONAL_HUMAN -> ThreeDHairStyle.SIDE_PART_PRO
            ThreeDCharacterStyle.FUNNY_CARTOON -> ThreeDHairStyle.CURLY_AFRO
            else -> ThreeDHairStyle.SHORT_CLASSIC
        },
        proportions = ThreeDBodyProportions(
            heightScale = newStyle.defaultHeightScale,
            headSizeScale = newStyle.defaultHeadScale,
            torsoWidthScale = newStyle.defaultTorsoWidth,
            characterScale = proportions.characterScale,
        ),
        clothing = clothing.copy(
            topStyle = newStyle.defaultTop,
            topColorArgb = newStyle.defaultTopArgb,
            pantsColorArgb = newStyle.defaultPantsArgb,
            shoeColorArgb = newStyle.defaultShoeArgb,
        ),
    )

    fun withExpressionKeyframe(timeMs: Long, expr: ThreeDFacialExpression, intensity: Float): ThreeDCharacterConfig {
        val clampedT = timeMs.coerceAtLeast(0L)
        val filtered = expressionKeyframes.filterNot { abs(it.timeMs - clampedT) <= 120L }
        val updated = (filtered + ThreeDExpressionKeyframe(clampedT, expr, intensity.coerceIn(0f, 1f)))
            .sortedBy { it.timeMs }
        return copy(expression = expr, expressionIntensity = intensity.coerceIn(0f, 1f), expressionKeyframes = updated)
    }

    fun expressionAt(localTimeMs: Long): Pair<ThreeDFacialExpression, Float> {
        if (expressionKeyframes.isEmpty()) return expression to expressionIntensity.coerceIn(0f, 1f)
        val sorted = expressionKeyframes.sortedBy { it.timeMs }
        val hit = sorted.lastOrNull { it.timeMs <= localTimeMs } ?: sorted.first()
        return hit.expression to hit.intensity.coerceIn(0f, 1f)
    }

    fun toJson(): JSONObject = JSONObject().apply {
        put("style", style.id)
        put("face", faceShape.id)
        put("eye", eyeStyle.id)
        put("brow", eyebrowStyle.id)
        put("nose", noseStyle.id)
        put("mouth", mouthStyle.id)
        put("hair", hairStyle.id)
        put("skin", skinColorArgb)
        put("hairCol", hairColorArgb)
        put("eyeCol", eyeColorArgb)
        put("eyeX", eyeLookX.coerceIn(-1f, 1f).toDouble())
        put("eyeY", eyeLookY.coerceIn(-1f, 1f).toDouble())
        put("prop", proportions.toJson())
        put("expr", expression.id)
        put("exprInt", expressionIntensity.toDouble())
        put(
            "exprKfs",
            JSONArray().apply {
                expressionKeyframes.sortedBy { it.timeMs }.forEach { kf ->
                    put(
                        JSONObject().apply {
                            put("t", kf.timeMs)
                            put("e", kf.expression.id)
                            put("i", kf.intensity.toDouble())
                        }
                    )
                }
            }
        )
        put("cloth", clothing.toJson())
        put("lip", lipSync.toJson())
        put("arch", archetype.id)
        put("animal", animalSpecies.id)
    }

    companion object {
        fun fromStyle(style: ThreeDCharacterStyle): ThreeDCharacterConfig =
            ThreeDCharacterConfig().withStylePreset(style)

        fun fromJson(obj: JSONObject?): ThreeDCharacterConfig {
            if (obj == null) return ThreeDCharacterConfig()
            val ekArr = obj.optJSONArray("exprKfs")
            val exprKfs = buildList {
                if (ekArr != null) {
                    for (i in 0 until ekArr.length()) {
                        val item = ekArr.optJSONObject(i) ?: continue
                        add(
                            ThreeDExpressionKeyframe(
                                timeMs = item.optLong("t", 0L).coerceAtLeast(0L),
                                expression = ThreeDFacialExpression.fromId(item.optString("e")),
                                intensity = item.optDouble("i", 0.85).toFloat().coerceIn(0f, 1f),
                            )
                        )
                    }
                }
            }.sortedBy { it.timeMs }
            val parsedStyle = ThreeDCharacterStyle.fromId(obj.optString("style"))
            return ThreeDCharacterConfig(
                style = parsedStyle,
                faceShape = ThreeDFaceShape.fromId(obj.optString("face")),
                eyeStyle = ThreeDEyeStyle.fromId(obj.optString("eye")),
                eyebrowStyle = ThreeDEyebrowStyle.fromId(obj.optString("brow")),
                noseStyle = ThreeDNoseStyle.fromId(obj.optString("nose")),
                mouthStyle = ThreeDMouthStyle.fromId(obj.optString("mouth")),
                hairStyle = ThreeDHairStyle.fromId(obj.optString("hair")),
                skinColorArgb = obj.optLong("skin", parsedStyle.defaultSkinArgb),
                hairColorArgb = obj.optLong("hairCol", parsedStyle.defaultHairArgb),
                eyeColorArgb = obj.optLong("eyeCol", 0xFF1E3A8AL),
                eyeLookX = obj.optDouble("eyeX", 0.0).toFloat().coerceIn(-1f, 1f),
                eyeLookY = obj.optDouble("eyeY", 0.0).toFloat().coerceIn(-1f, 1f),
                proportions = ThreeDBodyProportions.fromJson(obj.optJSONObject("prop")),
                expression = ThreeDFacialExpression.fromId(obj.optString("expr")),
                expressionIntensity = obj.optDouble("exprInt", 0.85).toFloat().coerceIn(0f, 1f),
                expressionKeyframes = exprKfs,
                clothing = ThreeDClothingSpec.fromJson(obj.optJSONObject("cloth")),
                lipSync = ThreeDLipSyncConfig.fromJson(obj.optJSONObject("lip")),
                archetype = ThreeDCharacterArchetype.fromId(obj.optString("arch")),
                animalSpecies = ThreeDAnimalSpecies.fromId(obj.optString("animal")),
            )
        }
    }
}

/**
 * PHASE 4 & 8: Procedural 3D animation presets (20 full motion & emotion presets) driven smoothly over timeline playback.
 */
enum class ThreeDActionPreset(
    val id: String,
    val label: String,
) {
    IDLE("idle", "Idle"),
    WALK("walk", "Walk"),
    RUN("run", "Run"),
    JUMP("jump", "Jump"),
    DANCE("dance", "Dance"),
    WAVE("wave", "Wave"),
    BOUNCE("bounce", "Bounce"),
    SHAKE("shake", "Shake"),
    FLY("fly", "Fly"),
    FALL("fall", "Fall"),
    TURN("turn", "Turn"),
    TALK("talk", "Talk"),
    SIT("sit", "Sit"),
    STAND("stand", "Stand"),
    LAUGH("laugh", "Laugh"),
    CRY("cry", "Cry"),
    ANGRY("angry", "Angry"),
    HAPPY("happy", "Happy"),
    SAD("sad", "Sad"),
    CUSTOM("custom", "Custom");

    companion object {
        fun fromId(id: String): ThreeDActionPreset =
            entries.firstOrNull { it.id == id } ?: IDLE
    }
}

/**
 * PHASE 3: Real-time 3D viewport render/shading modes (Material Preview, Solid Clay, Wireframe).
 */
enum class ThreeDViewportShadingMode(
    val id: String,
    val label: String,
    val shortLabel: String,
) {
    MATERIAL_PREVIEW("material", "Material Preview", "Mat"),
    SOLID("solid", "Solid Mode", "Solid"),
    WIREFRAME("wireframe", "Wireframe Mode", "Wire");

    companion object {
        fun fromId(id: String?): ThreeDViewportShadingMode =
            entries.firstOrNull { it.id == id } ?: MATERIAL_PREVIEW
    }
}

/**
 * 3D stage lighting presets controlling directional light, rim glow, and sky ambience.
 */
enum class ThreeDLightingPreset(
    val id: String,
    val label: String,
    val skyTopArgb: Long,
    val skyBottomArgb: Long,
    val lightDir: Vec3,
    val lightColorRgb: Triple<Float, Float, Float>,
    val ambientStrength: Float,
    val rimColorRgb: Triple<Float, Float, Float>,
    val gridColorArgb: Long,
) {
    DAYLIGHT(
        id = "daylight",
        label = "Daylight",
        skyTopArgb = 0xFF1A3A6EL,
        skyBottomArgb = 0xFF5FA8E8L,
        lightDir = Vec3(0.55f, 0.85f, 0.45f),
        lightColorRgb = Triple(1.0f, 0.98f, 0.94f),
        ambientStrength = 0.44f,
        rimColorRgb = Triple(0.55f, 0.82f, 1.0f),
        gridColorArgb = 0x55FFFFFFL,
    ),
    SUNSET(
        id = "sunset",
        label = "Sunset",
        skyTopArgb = 0xFF1A1038L,
        skyBottomArgb = 0xFFD96B38L,
        lightDir = Vec3(-0.78f, 0.35f, 0.52f),
        lightColorRgb = Triple(1.0f, 0.68f, 0.38f),
        ambientStrength = 0.32f,
        rimColorRgb = Triple(1.0f, 0.80f, 0.35f),
        gridColorArgb = 0x55F5C542L,
    ),
    SPOTLIGHT(
        id = "spotlight",
        label = "Spotlight",
        skyTopArgb = 0xFF050A18L,
        skyBottomArgb = 0xFF0E1D3BL,
        lightDir = Vec3(0.25f, 0.95f, 0.65f),
        lightColorRgb = Triple(0.95f, 0.96f, 1.0f),
        ambientStrength = 0.28f,
        rimColorRgb = Triple(0.18f, 0.72f, 1.0f),
        gridColorArgb = 0x552979FFL,
    ),
    STUDIO(
        id = "studio",
        label = "Studio",
        skyTopArgb = 0xFF0B162EL,
        skyBottomArgb = 0xFF1A2D54L,
        lightDir = Vec3(0.42f, 0.88f, 0.58f),
        lightColorRgb = Triple(0.98f, 0.99f, 1.0f),
        ambientStrength = 0.46f,
        rimColorRgb = Triple(0.22f, 0.88f, 1.0f),
        gridColorArgb = 0x5500E5FFL,
    ),
    NIGHT(
        id = "night",
        label = "Night",
        skyTopArgb = 0xFF030614L,
        skyBottomArgb = 0xFF0B1330L,
        lightDir = Vec3(-0.35f, 0.82f, 0.48f),
        lightColorRgb = Triple(0.56f, 0.72f, 1.0f),
        ambientStrength = 0.20f,
        rimColorRgb = Triple(0.32f, 0.68f, 1.0f),
        gridColorArgb = 0x4438BDF8L,
    );

    companion object {
        fun fromId(id: String): ThreeDLightingPreset =
            entries.firstOrNull { it.id == id } ?: SPOTLIGHT
    }
}

/**
 * PHASE 7 & 10: Professional 3D camera projection & navigation modes.
 */
enum class ThreeDCameraMode(
    val id: String,
    val label: String,
) {
    PERSPECTIVE("perspective", "Perspective"),
    ORTHOGRAPHIC("orthographic", "Orthographic"),
    FRONT("front", "Front"),
    BACK("back", "Back"),
    SIDE("side", "Side"),
    TOP("top", "Top"),
    FREE("free", "Free Cam"),
    ORBIT("orbit", "Orbit"),
    ZOOM("zoom", "Zoom"),
    FOLLOW("follow", "Follow"),
    CINEMATIC("cinematic", "Cinematic");

    companion object {
        fun fromId(id: String): ThreeDCameraMode =
            entries.firstOrNull { it.id == id } ?: ORBIT
    }
}

/**
 * Full 9-DOF 3D transform: Position (X, Y, Z), Rotation degrees (X, Y, Z), and Scale (X, Y, Z).
 */
data class ThreeDTransform(
    val posX: Float = 0f,
    val posY: Float = 0f,
    val posZ: Float = 0f,
    val rotX: Float = 0f,
    val rotY: Float = 0f,
    val rotZ: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
) {
    fun clamped(): ThreeDTransform = copy(
        posX = posX.coerceIn(-3.5f, 3.5f),
        posY = posY.coerceIn(-2.5f, 3.0f),
        posZ = posZ.coerceIn(-3.5f, 3.5f),
        rotX = rotX.coerceIn(-180f, 180f),
        rotY = rotY.coerceIn(-180f, 180f),
        rotZ = rotZ.coerceIn(-180f, 180f),
        scaleX = scaleX.coerceIn(0.25f, 2.5f),
        scaleY = scaleY.coerceIn(0.25f, 2.5f),
        scaleZ = scaleZ.coerceIn(0.25f, 2.5f),
    )

    fun toJson(): JSONObject = JSONObject().apply {
        put("px", posX.toDouble())
        put("py", posY.toDouble())
        put("pz", posZ.toDouble())
        put("rx", rotX.toDouble())
        put("ry", rotY.toDouble())
        put("rz", rotZ.toDouble())
        put("sx", scaleX.toDouble())
        put("sy", scaleY.toDouble())
        put("sz", scaleZ.toDouble())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDTransform {
            if (obj == null) return ThreeDTransform()
            return ThreeDTransform(
                posX = obj.optDouble("px", 0.0).toFloat(),
                posY = obj.optDouble("py", 0.0).toFloat(),
                posZ = obj.optDouble("pz", 0.0).toFloat(),
                rotX = obj.optDouble("rx", 0.0).toFloat(),
                rotY = obj.optDouble("ry", 0.0).toFloat(),
                rotZ = obj.optDouble("rz", 0.0).toFloat(),
                scaleX = obj.optDouble("sx", 1.0).toFloat(),
                scaleY = obj.optDouble("sy", 1.0).toFloat(),
                scaleZ = obj.optDouble("sz", 1.0).toFloat(),
            ).clamped()
        }

        fun smoothStep(t: Float): Float {
            val c = t.coerceIn(0f, 1f)
            return c * c * (3f - 2f * c)
        }

        fun interpolate(a: ThreeDTransform, b: ThreeDTransform, rawT: Float): ThreeDTransform {
            val t = smoothStep(rawT)
            fun mix(v0: Float, v1: Float): Float = v0 + (v1 - v0) * t
            return ThreeDTransform(
                posX = mix(a.posX, b.posX),
                posY = mix(a.posY, b.posY),
                posZ = mix(a.posZ, b.posZ),
                rotX = mix(a.rotX, b.rotX),
                rotY = mix(a.rotY, b.rotY),
                rotZ = mix(a.rotZ, b.rotZ),
                scaleX = mix(a.scaleX, b.scaleX),
                scaleY = mix(a.scaleY, b.scaleY),
                scaleZ = mix(a.scaleZ, b.scaleZ),
            )
        }
    }
}

/**
 * Single timeline keyframe capturing 3D transform and active preset action at [timeMs].
 */
data class ThreeDKeyframe(
    val timeMs: Long,
    val transform: ThreeDTransform,
    val action: ThreeDActionPreset = ThreeDActionPreset.IDLE,
)

/**
 * Complete 3D stage environment, camera (Phase 10), and lighting (Phase 11) configuration.
 */
data class ThreeDSceneConfig(
    val sceneName: String = "Main 3D Scene",
    val environmentPreset: ThreeDEnvironmentPreset = ThreeDEnvironmentPreset.STUDIO,
    val customBackgroundUri: String = "",
    val viewportShadingMode: ThreeDViewportShadingMode = ThreeDViewportShadingMode.MATERIAL_PREVIEW,
    val cameraMode: ThreeDCameraMode = ThreeDCameraMode.ORBIT,
    val orbitYawDeg: Float = -20f,
    val orbitPitchDeg: Float = 15f,
    val cameraRollDeg: Float = 0f,
    val zoomDistance: Float = 5.0f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val cameraFocusLayerId: String? = null,
    val cameraKeyframes: List<ThreeDCameraKeyframe> = emptyList(),
    val lightingPreset: ThreeDLightingPreset = ThreeDLightingPreset.SPOTLIGHT,
    val lightingConfig: ThreeDLightingConfig = ThreeDLightingConfig(),
    val materialEffects: Cartoon3DMaterialEffectsConfig = Cartoon3DMaterialEffectsConfig(),
    val showStageGrid: Boolean = true,
    val showBackdrop: Boolean = false,
    val animationEngine: ThreeDAnimationEngineConfig = ThreeDAnimationEngineConfig(),
    val multiCamera: ThreeDMultiCameraConfig = ThreeDMultiCameraConfig(),
    val advancedLighting: ThreeDAdvancedLightingConfig = ThreeDAdvancedLightingConfig(),
    val worldConfig: ThreeDWorldConfig = ThreeDWorldConfig(),
    val vfxPhysics: ThreeDVfxPhysicsConfig = ThreeDVfxPhysicsConfig(),
    val renderConfig: ThreeDRenderEngineConfig = ThreeDRenderEngineConfig(),
    val proPipeline: ThreeDProPipelineConfig = ThreeDProPipelineConfig(),
) {
    fun clamped(): ThreeDSceneConfig = copy(
        sceneName = sceneName.trim().ifBlank { "Main 3D Scene" }.take(36),
        orbitYawDeg = ((orbitYawDeg + 540f) % 360f) - 180f,
        orbitPitchDeg = orbitPitchDeg.coerceIn(-25f, 82f),
        cameraRollDeg = cameraRollDeg.coerceIn(-90f, 90f),
        zoomDistance = zoomDistance.coerceIn(2.0f, 14.0f),
        panX = panX.coerceIn(-5.0f, 5.0f),
        panY = panY.coerceIn(-3.0f, 4.0f),
        lightingConfig = lightingConfig.clamped(),
        materialEffects = materialEffects.clamped(),
        animationEngine = animationEngine.clamped(),
        advancedLighting = advancedLighting.clamped(),
        worldConfig = worldConfig.clamped(),
        vfxPhysics = vfxPhysics.clamped(),
        renderConfig = renderConfig.clamped(),
        proPipeline = proPipeline.clamped(),
    )

    fun evaluateCameraAt(timeMs: Long): ThreeDCameraKeyframe {
        if (cameraKeyframes.isEmpty()) {
            return ThreeDCameraKeyframe(
                timeMs = timeMs,
                yawDeg = orbitYawDeg,
                pitchDeg = orbitPitchDeg,
                rollDeg = cameraRollDeg,
                zoomDistance = zoomDistance,
                panX = panX,
                panY = panY,
            )
        }
        val sorted = cameraKeyframes.sortedBy { it.timeMs }
        val t = timeMs.coerceAtLeast(0L)
        if (t <= sorted.first().timeMs) return sorted.first()
        if (t >= sorted.last().timeMs) return sorted.last()
        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (t in k0.timeMs..k1.timeMs) {
                val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
                val frac = (t - k0.timeMs).toFloat() / span.toFloat()
                return ThreeDCameraKeyframe.interpolate(k0, k1, frac)
            }
        }
        return sorted.last()
    }

    fun withCameraKeyframe(timeMs: Long): ThreeDSceneConfig {
        val kf = ThreeDCameraKeyframe(
            timeMs = timeMs.coerceAtLeast(0L),
            yawDeg = orbitYawDeg,
            pitchDeg = orbitPitchDeg,
            rollDeg = cameraRollDeg,
            zoomDistance = zoomDistance,
            panX = panX,
            panY = panY,
        )
        return copy(cameraKeyframes = upsertCameraKeyframe(cameraKeyframes, kf))
    }

    fun withoutCameraKeyframeNear(timeMs: Long): ThreeDSceneConfig =
        copy(cameraKeyframes = cameraKeyframes.filterNot { abs(it.timeMs - timeMs) <= 150L })

    fun toJson(): JSONObject = JSONObject().apply {
        put("sceneName", sceneName)
        put("env", environmentPreset.id)
        put("customBg", customBackgroundUri)
        put("shadeMode", viewportShadingMode.id)
        put("cameraMode", cameraMode.id)
        put("yaw", orbitYawDeg.toDouble())
        put("pitch", orbitPitchDeg.toDouble())
        put("roll", cameraRollDeg.toDouble())
        put("zoom", zoomDistance.toDouble())
        put("panX", panX.toDouble())
        put("panY", panY.toDouble())
        put("focusId", cameraFocusLayerId ?: "")
        put("camKfs", serializeCameraKeyframesJson(cameraKeyframes))
        put("lighting", lightingPreset.id)
        put("lightCfg", lightingConfig.toJson())
        put("matFx", materialEffects.toJson())
        put("grid", showStageGrid)
        put("backdrop", showBackdrop)
        put("animEng", animationEngine.toJson())
        put("mCam", multiCamera.toJson())
        put("advLgt", advancedLighting.toJson())
        put("world", worldConfig.toJson())
        put("vfxPhy", vfxPhysics.toJson())
        put("renderCfg", renderConfig.toJson())
        put("proPipe", proPipeline.toJson())
    }

    companion object {
        fun fromJson(obj: JSONObject?): ThreeDSceneConfig {
            if (obj == null) return ThreeDSceneConfig()
            val preset = ThreeDLightingPreset.fromId(obj.optString("lighting", ThreeDLightingPreset.SPOTLIGHT.id))
            val focusRaw = obj.optString("focusId", "")
            val parsedLightCfg = if (obj.has("lightCfg")) {
                ThreeDLightingConfig.fromJson(obj.optJSONObject("lightCfg"))
            } else {
                ThreeDLightingConfig.fromPreset(preset)
            }
            return ThreeDSceneConfig(
                sceneName = obj.optString("sceneName", "Main 3D Scene").ifBlank { "Main 3D Scene" },
                environmentPreset = ThreeDEnvironmentPreset.fromId(obj.optString("env", ThreeDEnvironmentPreset.STUDIO.id)),
                customBackgroundUri = obj.optString("customBg", ""),
                viewportShadingMode = ThreeDViewportShadingMode.fromId(obj.optString("shadeMode", ThreeDViewportShadingMode.MATERIAL_PREVIEW.id)),
                cameraMode = ThreeDCameraMode.fromId(obj.optString("cameraMode", ThreeDCameraMode.ORBIT.id)),
                orbitYawDeg = obj.optDouble("yaw", -20.0).toFloat(),
                orbitPitchDeg = obj.optDouble("pitch", 15.0).toFloat(),
                cameraRollDeg = obj.optDouble("roll", 0.0).toFloat(),
                zoomDistance = obj.optDouble("zoom", 5.0).toFloat(),
                panX = obj.optDouble("panX", 0.0).toFloat(),
                panY = obj.optDouble("panY", 0.0).toFloat(),
                cameraFocusLayerId = focusRaw.ifBlank { null },
                cameraKeyframes = parseCameraKeyframesJson(obj.optJSONArray("camKfs")),
                lightingPreset = preset,
                lightingConfig = parsedLightCfg,
                materialEffects = Cartoon3DMaterialEffectsConfig.fromJson(obj.optJSONObject("matFx")),
                showStageGrid = obj.optBoolean("grid", true),
                showBackdrop = obj.optBoolean("backdrop", false),
                animationEngine = ThreeDAnimationEngineConfig.fromJson(obj.optJSONObject("animEng")),
                multiCamera = ThreeDMultiCameraConfig.fromJson(obj.optJSONObject("mCam")),
                advancedLighting = ThreeDAdvancedLightingConfig.fromJson(obj.optJSONObject("advLgt")),
                worldConfig = ThreeDWorldConfig.fromJson(obj.optJSONObject("world")),
                vfxPhysics = ThreeDVfxPhysicsConfig.fromJson(obj.optJSONObject("vfxPhy")),
                renderConfig = ThreeDRenderEngineConfig.fromJson(obj.optJSONObject("renderCfg")),
                proPipeline = ThreeDProPipelineConfig.fromJson(obj.optJSONObject("proPipe")),
            ).clamped()
        }
    }
}

object ThreeDPalettes {
    val skinSwatches: List<Long> = listOf(
        0xFFFFE5CCL,
        0xFFFFD6B0L,
        0xFFE8B48AL,
        0xFFD49666L,
        0xFFA86A3EL,
        0xFF6F3F20L,
    )
    val hairSwatches: List<Long> = listOf(
        0xFF1C1917L,
        0xFF4E342EL,
        0xFF8D5524L,
        0xFFD97706L,
        0xFF1A237EL,
        0xFFDC2626L,
        0xFF7C3AEDL,
        0xFFE2E8F0L,
    )
    val primarySwatches: List<Long> = listOf(
        0xFF2979FFL,
        0xFFF5C542L,
        0xFF00E5FFL,
        0xFF1E3A8AL,
        0xFFEF4444L,
        0xFF10B981L,
        0xFFA855F7L,
        0xFF1E293BL,
        0xFFE2E8F0L,
    )
    val accentSwatches: List<Long> = listOf(
        0xFFF5C542L,
        0xFF00E5FFL,
        0xFF2979FFL,
        0xFFFF6B6BL,
        0xFF34D399L,
        0xFF6D4C41L,
        0xFF0F172AL,
        0xFFFFFFFFL,
    )
}

/**
 * Persistent 3D animation layer spec stored in Room (`TimelineTrackItemEntity.threeDPayload`)
 * and evaluated identically by ThreeDStudioScreen, VideoPreviewStage, and VideoRenderer.
 */
data class ThreeDLayerSpec(
    val layerId: String,
    val linkedTrackItemId: Long? = null,
    val label: String = "3D Classic Comic",
    val startMs: Long = 0L,
    val durationMs: Long = 8_000L,
    val zOrder: Int = 0,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val modelPreset: ThreeDModelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
    val objectType: ThreeDObjectType = ThreeDObjectType.CUBE,
    val text3DContent: String = "NCC PRO",
    val customModelUri: String = "",
    val customModelName: String = "",
    val primaryColorArgb: Long = ThreeDModelPreset.CARTOON_CHARACTER.defaultPrimaryArgb,
    val accentColorArgb: Long = ThreeDModelPreset.CARTOON_CHARACTER.defaultAccentArgb,
    val baseTransform: ThreeDTransform = ThreeDTransform(),
    val action: ThreeDActionPreset = ThreeDActionPreset.IDLE,
    val keyframes: List<ThreeDKeyframe> = emptyList(),
    val sceneConfig: ThreeDSceneConfig = ThreeDSceneConfig(),
    val characterConfig: ThreeDCharacterConfig = ThreeDCharacterConfig(),
    val materialOverride: Cartoon3DMaterialType? = null,
    val opacity: Float = 1.0f,
    val meshModifier: ThreeDMeshModifierSpec = ThreeDMeshModifierSpec(),
    val rigSpec: ThreeDRigSpec = ThreeDRigSpec(),
    val surfaceMaterial: ThreeDMaterialSurfaceConfig = ThreeDMaterialSurfaceConfig(),
    val hierarchyMeta: ThreeDLayerHierarchyMeta = ThreeDLayerHierarchyMeta(),
) {
    val endMs: Long
        get() = startMs + durationMs.coerceAtLeast(300L)

    fun isActiveAt(globalTimeMs: Long): Boolean =
        globalTimeMs >= startMs && globalTimeMs <= endMs
    fun evaluateTransformAt(localTimeMs: Long): ThreeDTransform {
        if (keyframes.isEmpty()) return baseTransform
        val sorted = keyframes.sortedBy { it.timeMs }
        val t = localTimeMs.coerceAtLeast(0L)
        if (t <= sorted.first().timeMs) return sorted.first().transform
        if (t >= sorted.last().timeMs) return sorted.last().transform
        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (t in k0.timeMs..k1.timeMs) {
                val span = (k1.timeMs - k0.timeMs).coerceAtLeast(1L)
                val frac = (t - k0.timeMs).toFloat() / span.toFloat()
                return ThreeDTransform.interpolate(k0.transform, k1.transform, frac)
            }
        }
        return baseTransform
    }

    fun actionAt(localTimeMs: Long): ThreeDActionPreset {
        if (keyframes.isEmpty()) return action
        val sorted = keyframes.sortedBy { it.timeMs }
        val t = localTimeMs.coerceAtLeast(0L)
        return sorted.lastOrNull { it.timeMs <= t }?.action ?: sorted.first().action
    }

    fun withKeyframe(
        localTimeMs: Long,
        transform: ThreeDTransform = baseTransform,
        actionOverride: ThreeDActionPreset = action,
    ): ThreeDLayerSpec {
        val clampedTime = localTimeMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        val filtered = keyframes.filterNot { abs(it.timeMs - clampedTime) <= 120L }
        val updated = (filtered + ThreeDKeyframe(clampedTime, transform.clamped(), actionOverride))
            .sortedBy { it.timeMs }
        return copy(
            baseTransform = transform.clamped(),
            action = actionOverride,
            keyframes = updated,
        )
    }

    fun withoutKeyframeAt(timeMs: Long): ThreeDLayerSpec =
        copy(keyframes = keyframes.filterNot { abs(it.timeMs - timeMs) <= 120L })

    fun toJsonString(): String = JSONObject().apply {
        put("layerId", layerId)
        put("label", label)
        put("visible", isVisible)
        put("locked", isLocked)
        put("modelPreset", modelPreset.id)
        put("objType", objectType.id)
        put("text3d", text3DContent)
        put("customModelUri", customModelUri)
        put("customModelName", customModelName)
        put("primaryColor", primaryColorArgb)
        put("accentColor", accentColorArgb)
        put("baseTransform", baseTransform.toJson())
        put("action", action.id)
        put("sceneConfig", sceneConfig.toJson())
        put("charCfg", characterConfig.toJson())
        put("matOvr", materialOverride?.id ?: "")
        put("opacity", opacity.coerceIn(0.1f, 1.0f).toDouble())
        put("meshMod", meshModifier.toJson())
        put("rig", rigSpec.toJson())
        put("surfMat", surfaceMaterial.toJson())
        put("hier", hierarchyMeta.toJson())
        put(
            "keyframes",
            JSONArray().apply {
                keyframes.sortedBy { it.timeMs }.forEach { kf ->
                    put(
                        JSONObject().apply {
                            put("t", kf.timeMs)
                            put("action", kf.action.id)
                            put("xf", kf.transform.toJson())
                        }
                    )
                }
            }
        )
    }.toString()

    companion object {
        fun fromJsonString(
            json: String,
            linkedTrackItemId: Long? = null,
            startMs: Long = 0L,
            durationMs: Long = 8_000L,
            zOrderOverride: Int? = null,
        ): ThreeDLayerSpec? {
            if (json.isBlank()) return null
            return runCatching {
                val obj = JSONObject(json)
                val preset = ThreeDModelPreset.fromId(obj.optString("modelPreset", ThreeDModelPreset.CARTOON_CHARACTER.id))
                val kfArr = obj.optJSONArray("keyframes")
                val parsedKeyframes = buildList {
                    if (kfArr != null) {
                        for (i in 0 until kfArr.length()) {
                            val k = kfArr.optJSONObject(i) ?: continue
                            add(
                                ThreeDKeyframe(
                                    timeMs = k.optLong("t", 0L).coerceAtLeast(0L),
                                    transform = ThreeDTransform.fromJson(k.optJSONObject("xf")),
                                    action = ThreeDActionPreset.fromId(k.optString("action", ThreeDActionPreset.IDLE.id)),
                                )
                            )
                        }
                    }
                }.sortedBy { it.timeMs }

                ThreeDLayerSpec(
                    layerId = obj.optString("layerId", "threed_${System.nanoTime()}"),
                    linkedTrackItemId = linkedTrackItemId,
                    label = obj.optString("label", preset.label),
                    startMs = startMs,
                    durationMs = durationMs,
                    zOrder = zOrderOverride ?: 0,
                    isVisible = obj.optBoolean("visible", true),
                    isLocked = obj.optBoolean("locked", false),
                    modelPreset = preset,
                    objectType = ThreeDObjectType.fromId(obj.optString("objType", ThreeDObjectType.CUBE.id)),
                    text3DContent = obj.optString("text3d", "NCC PRO").ifBlank { "NCC PRO" },
                    customModelUri = obj.optString("customModelUri", ""),
                    customModelName = obj.optString("customModelName", ""),
                    primaryColorArgb = obj.optLong("primaryColor", preset.defaultPrimaryArgb),
                    accentColorArgb = obj.optLong("accentColor", preset.defaultAccentArgb),
                    baseTransform = ThreeDTransform.fromJson(obj.optJSONObject("baseTransform")),
                    action = ThreeDActionPreset.fromId(obj.optString("action", ThreeDActionPreset.IDLE.id)),
                    keyframes = parsedKeyframes,
                    sceneConfig = ThreeDSceneConfig.fromJson(obj.optJSONObject("sceneConfig")),
                    characterConfig = ThreeDCharacterConfig.fromJson(obj.optJSONObject("charCfg")),
                    materialOverride = obj.optString("matOvr", "").takeIf { it.isNotBlank() }?.let { Cartoon3DMaterialType.fromId(it) },
                    opacity = obj.optDouble("opacity", 1.0).toFloat().coerceIn(0.1f, 1.0f),
                    meshModifier = ThreeDMeshModifierSpec.fromJson(obj.optJSONObject("meshMod")),
                    rigSpec = ThreeDRigSpec.fromJson(obj.optJSONObject("rig")),
                    surfaceMaterial = ThreeDMaterialSurfaceConfig.fromJson(obj.optJSONObject("surfMat")),
                    hierarchyMeta = ThreeDLayerHierarchyMeta.fromJson(obj.optJSONObject("hier")),
                )
            }.getOrNull()
        }

        fun createStarterScene(durationMs: Long): List<ThreeDLayerSpec> {
            val dur = durationMs.coerceIn(4_000L, 60_000L)
            val heroCfg = ThreeDCharacterConfig.fromStyle(ThreeDCharacterStyle.MODERN_HOODIE).copy(
                expression = ThreeDFacialExpression.HAPPY,
                expressionIntensity = 0.85f,
                clothing = ThreeDClothingSpec(
                    topStyle = ThreeDClothingTop.HOODIE,
                    pantsStyle = ThreeDClothingPants.JEANS,
                    shoeStyle = ThreeDShoeStyle.SNEAKERS,
                    topColorArgb = 0xFF2979FFL,
                    pantsColorArgb = 0xFF1E293BL,
                    shoeColorArgb = 0xFFF5C542L,
                    accessoryColorArgb = 0xFFF5C542L,
                    clothingMaterial = ThreeDMaterialFinish.FABRIC,
                    accessoryMaterial = ThreeDMaterialFinish.GLOSSY,
                    accessories = listOf(ThreeDAccessoryType.GLASSES),
                ),
                lipSync = ThreeDLipSyncConfig(
                    autoLipSyncEnabled = true,
                    mouthFlapEnabled = true,
                    talkingEnabled = true,
                ),
            )
            val hero = ThreeDLayerSpec(
                layerId = "threed_hero_1",
                label = "3D Modern Hoodie",
                startMs = 0L,
                durationMs = dur,
                zOrder = 0,
                isVisible = true,
                modelPreset = ThreeDModelPreset.CARTOON_CHARACTER,
                primaryColorArgb = heroCfg.clothing.topColorArgb,
                accentColorArgb = heroCfg.clothing.accessoryColorArgb,
                baseTransform = ThreeDTransform(posX = 0f, posY = 0f, posZ = 0f, rotY = -10f),
                action = ThreeDActionPreset.WAVE,
                keyframes = listOf(
                    ThreeDKeyframe(
                        timeMs = 0L,
                        transform = ThreeDTransform(posX = -0.65f, posY = 0f, posZ = -0.20f, rotY = 18f),
                        action = ThreeDActionPreset.WALK,
                    ),
                    ThreeDKeyframe(
                        timeMs = (dur * 0.42f).toLong(),
                        transform = ThreeDTransform(posX = 0f, posY = 0f, posZ = 0f, rotY = 0f),
                        action = ThreeDActionPreset.WAVE,
                    ),
                    ThreeDKeyframe(
                        timeMs = (dur * 0.85f).toLong(),
                        transform = ThreeDTransform(posX = 0.25f, posY = 0f, posZ = 0.15f, rotY = -14f),
                        action = ThreeDActionPreset.DANCE,
                    ),
                ),
                sceneConfig = ThreeDSceneConfig(
                    cameraMode = ThreeDCameraMode.ORBIT,
                    orbitYawDeg = -18f,
                    orbitPitchDeg = 14f,
                    zoomDistance = 4.9f,
                    lightingPreset = ThreeDLightingPreset.SPOTLIGHT,
                    showStageGrid = true,
                    showBackdrop = false,
                ),
                characterConfig = heroCfg,
            )
            return listOf(hero)
        }
    }
}
