package com.example.cartoon

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

/**
 * Built-in 2D cartoon character styles rendered procedurally in [CartoonRenderer].
 */
enum class CartoonCharacterStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val defaultSkinArgb: Long,
    val defaultShirtArgb: Long,
    val defaultHairArgb: Long,
    val defaultPantsArgb: Long,
) {
    CLASSIC_COMIC(
        id = "classic_comic",
        label = "Classic Comic",
        subtitle = "Bold 2D cel-shaded hero",
        defaultSkinArgb = 0xFFFFCFA8L,
        defaultShirtArgb = 0xFF2979FFL,
        defaultHairArgb = 0xFF231F20L,
        defaultPantsArgb = 0xFF1A2942L,
    ),
    DOODLE_STICK(
        id = "doodle_stick",
        label = "Doodle Stick",
        subtitle = "Expressive sketch stickman",
        defaultSkinArgb = 0xFFFFF8E7L,
        defaultShirtArgb = 0xFFF5C542L,
        defaultHairArgb = 0xFF18181BL,
        defaultPantsArgb = 0xFF18181BL,
    ),
    VILLAGE_HERO(
        id = "village_hero",
        label = "Village Outfit",
        subtitle = "Traditional kurta & scarf",
        defaultSkinArgb = 0xFFD99B66L,
        defaultShirtArgb = 0xFFE67E22L,
        defaultHairArgb = 0xFF1E1A18L,
        defaultPantsArgb = 0xFFF2E8D5L,
    ),
    MODERN_CREATOR(
        id = "modern_creator",
        label = "Modern Hoodie",
        subtitle = "Streetwear creator style",
        defaultSkinArgb = 0xFFF4C29FL,
        defaultShirtArgb = 0xFF7C4DFFL,
        defaultHairArgb = 0xFF3E2723L,
        defaultPantsArgb = 0xFF263238L,
    ),
    CHIBI_TOON(
        id = "chibi_toon",
        label = "Chibi Toon",
        subtitle = "Big expressive eyes & head",
        defaultSkinArgb = 0xFFFFD8B8L,
        defaultShirtArgb = 0xFF00BCD4L,
        defaultHairArgb = 0xFF4A2C2AL,
        defaultPantsArgb = 0xFF283593L,
    );

    companion object {
        fun fromId(id: String?): CartoonCharacterStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC_COMIC
    }
}

/**
 * Facial expressions & acting states switchable across timeline timestamps.
 */
enum class CartoonExpression(
    val id: String,
    val label: String,
    val badge: String,
) {
    HAPPY("happy", "Happy", "☺"),
    ANGRY("angry", "Angry", "😠"),
    SURPRISED("surprised", "Surprised", "😮"),
    SAD("sad", "Sad", "😢"),
    TALKING("talking", "Talking / Lip-Sync", "🗣"),
    LAUGHING("laughing", "Laughing", "😄"),
    IDLE("idle", "Idle", "😐");

    companion object {
        fun fromId(id: String?): CartoonExpression =
            entries.firstOrNull { it.id == id } ?: HAPPY
    }
}

/**
 * Props & accessories that either attach to a character or sit independently on canvas.
 */
enum class CartoonPropType(
    val id: String,
    val label: String,
    val defaultAccentArgb: Long,
) {
    NONE("none", "None", 0xFFF5C542L),
    MEGAPHONE("megaphone", "Megaphone", 0xFFFF5252L),
    HAT("hat", "Hat", 0xFFF5C542L),
    GLASSES("glasses", "Glasses", 0xFF1A237EL),
    STICK("stick", "Stick", 0xFF8D6E63L),
    MIC("mic", "Mic", 0xFF00E5FFL),
    BAG("bag", "Bag", 0xFF26A69AL);

    companion object {
        val selectableProps: List<CartoonPropType> = entries.filter { it != NONE }

        fun fromId(id: String?): CartoonPropType =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * Built-in illustrated cartoon scene backgrounds + custom imported media support.
 */
enum class CartoonBackgroundStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val previewAccentArgb: Long,
) {
    VILLAGE_HILLS("village_hills", "Village & Hills", "Cottage, hills & sunny sky", 0xFF4CAF50L),
    CITY_STREET("city_street", "City Street", "Skyline, lamps & crosswalk", 0xFF2979FFL),
    CLASSROOM("classroom", "Classroom", "Chalkboard, desks & clock", 0xFF00897BL),
    PARK("park", "Sunny Park", "Trees, bench & winding path", 0xFF66BB6AL),
    NIGHT_SKY("night_sky", "Night Sky", "Crescent moon & starry hills", 0xFF3F51B5L),
    CUSTOM_MEDIA("custom_media", "Custom Media", "Imported image or video", 0xFFF5C542L);

    companion object {
        val builtInScenes: List<CartoonBackgroundStyle> = entries.filter { it != CUSTOM_MEDIA }

        fun fromId(id: String?): CartoonBackgroundStyle =
            entries.firstOrNull { it.id == id } ?: VILLAGE_HILLS
    }
}

/**
 * Speech bubble, thought cloud, and stylized comic title templates.
 */
enum class CartoonBubbleStyle(
    val id: String,
    val label: String,
) {
    SPEECH_LEFT("speech_left", "Speech (Left Tail)"),
    SPEECH_RIGHT("speech_right", "Speech (Right Tail)"),
    THOUGHT_CLOUD("thought_cloud", "Thought Cloud"),
    SHOUT_BURST("shout_burst", "Shout Burst"),
    COMIC_TITLE("comic_title", "Comic Title");

    companion object {
        fun fromId(id: String?): CartoonBubbleStyle =
            entries.firstOrNull { it.id == id } ?: SPEECH_LEFT
    }
}

/**
 * Character & prop motion animation presets with timeline start/end support.
 */
enum class CartoonAnimationType(
    val id: String,
    val label: String,
) {
    IDLE_BREATHING("idle_breathing", "Idle Breathing"),
    WALK_SLIDE("walk_slide", "Walk / Slide"),
    BOUNCE("bounce", "Bounce"),
    JUMP_FLOAT("jump_float", "Jump / Float"),
    WAVE_HAND("wave_hand", "Wave Hand"),
    TALK_MOUTH_FLAP("talk_mouth_flap", "Talk Mouth Flap"),
    SHAKE_REACTION("shake_reaction", "Shake Reaction"),
    POP_IN_SLIDE_OUT("pop_in_slide_out", "Pop-In / Slide-Out");

    companion object {
        fun fromId(id: String?): CartoonAnimationType =
            entries.firstOrNull { it.id == id } ?: IDLE_BREATHING
    }
}

enum class CartoonLayerType(val id: String, val trackTypeId: String) {
    CHARACTER("character", "overlay"),
    PROP("prop", "sticker"),
    SPEECH_BUBBLE("speech_bubble", "text");

    companion object {
        fun fromId(id: String?): CartoonLayerType =
            entries.firstOrNull { it.id == id } ?: CHARACTER
    }
}

/**
 * Timestamped expression switch along a character's timeline duration.
 */
data class ExpressionKeyframe(
    val timeOffsetMs: Long,
    val expression: CartoonExpression,
)

/**
 * Spatial keyframe along a layer's timeline duration for smooth movement paths.
 */
data class CartoonMotionKeyframe(
    val timeOffsetMs: Long,
    val posX: Float,
    val posY: Float,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
)

/**
 * Curated dark-navy-studio-friendly color swatches for customizing cartoon characters & bubbles.
 */
object CartoonPalettes {
    val skinSwatches: List<Long> = listOf(
        0xFFFFE0BDL,
        0xFFFFCFA8L,
        0xFFE8B088L,
        0xFFD99B66L,
        0xFFB87344L,
        0xFF7D4927L,
    )

    val shirtSwatches: List<Long> = listOf(
        0xFF2979FFL,
        0xFFF5C542L,
        0xFFE53935L,
        0xFF00BCD4L,
        0xFF43A047L,
        0xFF8E24AAL,
        0xFFFF7043L,
        0xFFEC407AL,
    )

    val hairSwatches: List<Long> = listOf(
        0xFF1C1917L,
        0xFF4E342EL,
        0xFF8D5524L,
        0xFFD4A017L,
        0xFFC62828L,
        0xFF5C6BC0L,
        0xFFB0BEC5L,
    )

    val bubbleBgSwatches: List<Long> = listOf(
        0xFFFFFFFFL,
        0xFFFFF59DL,
        0xFF0F1A33L,
        0xFF00E5FFL,
        0xFFFFCDD2L,
    )
}

/**
 * Complete serializable specification for a Cartoon Layer (Character, Standalone Prop, or Speech Bubble).
 * Persisted inside [com.example.data.local.TimelineTrackItemEntity.cartoonPayload] so it renders
 * identically across Cartoon Studio, Project Workspace Preview, and Export Studio MP4 output.
 */
data class CartoonLayerSpec(
    val layerId: String,
    val linkedTrackItemId: Long? = null,
    val layerType: CartoonLayerType = CartoonLayerType.CHARACTER,
    val label: String = "Cartoon Hero",
    val startMs: Long = 0L,
    val durationMs: Long = 6_000L,
    val posX: Float = 0.5f,
    val posY: Float = 0.62f,
    val scale: Float = 1.0f,
    val rotationDeg: Float = 0f,
    val flipHorizontal: Boolean = false,
    val zOrder: Int = 0,
    val isLocked: Boolean = false,
    // Character properties
    val characterStyle: CartoonCharacterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
    val skinColorArgb: Long = CartoonCharacterStyle.CLASSIC_COMIC.defaultSkinArgb,
    val shirtColorArgb: Long = CartoonCharacterStyle.CLASSIC_COMIC.defaultShirtArgb,
    val hairColorArgb: Long = CartoonCharacterStyle.CLASSIC_COMIC.defaultHairArgb,
    val pantsColorArgb: Long = CartoonCharacterStyle.CLASSIC_COMIC.defaultPantsArgb,
    val baseExpression: CartoonExpression = CartoonExpression.HAPPY,
    val expressionKeyframes: List<ExpressionKeyframe> = emptyList(),
    val attachedProps: List<CartoonPropType> = emptyList(),
    // Standalone prop properties
    val propType: CartoonPropType = CartoonPropType.MEGAPHONE,
    val propAccentArgb: Long = CartoonPropType.MEGAPHONE.defaultAccentArgb,
    // Speech bubble / title properties
    val bubbleStyle: CartoonBubbleStyle = CartoonBubbleStyle.SPEECH_LEFT,
    val bubbleText: String = "Hello everyone!",
    val bubbleBgArgb: Long = 0xFFFFFFFFL,
    val bubbleTextArgb: Long = 0xFF0B1224L,
    // Animation & lip-sync
    val animationType: CartoonAnimationType = CartoonAnimationType.IDLE_BREATHING,
    val motionKeyframes: List<CartoonMotionKeyframe> = emptyList(),
    val audioLipSyncEnabled: Boolean = false,
) {
    val endMs: Long
        get() = startMs + durationMs.coerceAtLeast(300L)

    /**
     * Resolves the active facial expression at [localTimeMs] (relative to [startMs]).
     */
    fun expressionAt(localTimeMs: Long): CartoonExpression {
        if (expressionKeyframes.isEmpty()) return baseExpression
        val sorted = expressionKeyframes.sortedBy { it.timeOffsetMs }
        var active = baseExpression
        for (kf in sorted) {
            if (localTimeMs >= kf.timeOffsetMs) {
                active = kf.expression
            } else {
                break
            }
        }
        return active
    }

    /**
     * Evaluates smoothly interpolated spatial transform (posX, posY, scale, rotationDeg) at [localTimeMs].
     */
    fun evaluateSpatialAt(localTimeMs: Long): CartoonMotionKeyframe {
        if (motionKeyframes.isEmpty()) {
            return CartoonMotionKeyframe(localTimeMs, posX, posY, scale, rotationDeg)
        }
        val sorted = motionKeyframes.sortedBy { it.timeOffsetMs }
        if (sorted.size == 1 || localTimeMs <= sorted.first().timeOffsetMs) {
            return sorted.first()
        }
        if (localTimeMs >= sorted.last().timeOffsetMs) {
            return sorted.last()
        }
        for (i in 0 until sorted.lastIndex) {
            val k0 = sorted[i]
            val k1 = sorted[i + 1]
            if (localTimeMs in k0.timeOffsetMs..k1.timeOffsetMs) {
                val span = (k1.timeOffsetMs - k0.timeOffsetMs).coerceAtLeast(1L).toFloat()
                val rawT = ((localTimeMs - k0.timeOffsetMs).toFloat() / span).coerceIn(0f, 1f)
                // Smoothstep ease-in-out for natural cartoon motion paths
                val t = rawT * rawT * (3f - 2f * rawT)
                return CartoonMotionKeyframe(
                    timeOffsetMs = localTimeMs,
                    posX = k0.posX + (k1.posX - k0.posX) * t,
                    posY = k0.posY + (k1.posY - k0.posY) * t,
                    scale = k0.scale + (k1.scale - k0.scale) * t,
                    rotationDeg = k0.rotationDeg + (k1.rotationDeg - k0.rotationDeg) * t,
                )
            }
        }
        return sorted.last()
    }

    fun withExpressionKeyframe(timeOffsetMs: Long, expression: CartoonExpression): CartoonLayerSpec {
        val clamped = timeOffsetMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        val filtered = expressionKeyframes.filterNot { abs(it.timeOffsetMs - clamped) < 120L }
        val updated = (filtered + ExpressionKeyframe(clamped, expression)).sortedBy { it.timeOffsetMs }
        return copy(
            baseExpression = if (clamped < 150L) expression else baseExpression,
            expressionKeyframes = updated,
        )
    }

    fun withMotionKeyframe(
        timeOffsetMs: Long,
        px: Float = posX,
        py: Float = posY,
        sc: Float = scale,
        rot: Float = rotationDeg,
    ): CartoonLayerSpec {
        val clamped = timeOffsetMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        val filtered = motionKeyframes.filterNot { abs(it.timeOffsetMs - clamped) < 120L }
        val kf = CartoonMotionKeyframe(
            timeOffsetMs = clamped,
            posX = px.coerceIn(0.05f, 0.95f),
            posY = py.coerceIn(0.05f, 0.95f),
            scale = sc.coerceIn(0.35f, 2.5f),
            rotationDeg = rot.coerceIn(-180f, 180f),
        )
        return copy(motionKeyframes = (filtered + kf).sortedBy { it.timeOffsetMs })
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("layerId", layerId)
        root.put("layerType", layerType.id)
        root.put("label", label)
        root.put("flipH", flipHorizontal)
        root.put("zOrder", zOrder)
        root.put("locked", isLocked)
        root.put("charStyle", characterStyle.id)
        root.put("skin", skinColorArgb)
        root.put("shirt", shirtColorArgb)
        root.put("hair", hairColorArgb)
        root.put("pants", pantsColorArgb)
        root.put("baseExpr", baseExpression.id)
        root.put("propType", propType.id)
        root.put("propAccent", propAccentArgb)
        root.put("bubbleStyle", bubbleStyle.id)
        root.put("bubbleText", bubbleText)
        root.put("bubbleBg", bubbleBgArgb)
        root.put("bubbleTextColor", bubbleTextArgb)
        root.put("anim", animationType.id)
        root.put("lipSync", audioLipSyncEnabled)

        val propsArr = JSONArray()
        attachedProps.filter { it != CartoonPropType.NONE }.distinct().forEach { propsArr.put(it.id) }
        root.put("attachedProps", propsArr)

        val exprArr = JSONArray()
        expressionKeyframes.sortedBy { it.timeOffsetMs }.forEach { kf ->
            exprArr.put(
                JSONObject().apply {
                    put("t", kf.timeOffsetMs)
                    put("e", kf.expression.id)
                }
            )
        }
        root.put("exprKfs", exprArr)

        val motArr = JSONArray()
        motionKeyframes.sortedBy { it.timeOffsetMs }.forEach { kf ->
            motArr.put(
                JSONObject().apply {
                    put("t", kf.timeOffsetMs)
                    put("x", kf.posX.toDouble())
                    put("y", kf.posY.toDouble())
                    put("s", kf.scale.toDouble())
                    put("r", kf.rotationDeg.toDouble())
                }
            )
        }
        root.put("motKfs", motArr)
        return root.toString()
    }

    companion object {
        fun fromJsonString(
            json: String,
            linkedTrackItemId: Long? = null,
            startMs: Long = 0L,
            durationMs: Long = 5_000L,
            posX: Float = 0.5f,
            posY: Float = 0.6f,
            scale: Float = 1f,
            rotationDeg: Float = 0f,
            flipHorizontalOverride: Boolean? = null,
            zOrderOverride: Int? = null,
            lockedOverride: Boolean? = null,
        ): CartoonLayerSpec? {
            if (json.isBlank()) return null
            return runCatching {
                val root = JSONObject(json)
                val attached = mutableListOf<CartoonPropType>()
                val propsArr = root.optJSONArray("attachedProps")
                if (propsArr != null) {
                    for (i in 0 until propsArr.length()) {
                        val p = CartoonPropType.fromId(propsArr.optString(i))
                        if (p != CartoonPropType.NONE) attached.add(p)
                    }
                }
                val exprKfs = mutableListOf<ExpressionKeyframe>()
                val exprArr = root.optJSONArray("exprKfs")
                if (exprArr != null) {
                    for (i in 0 until exprArr.length()) {
                        val obj = exprArr.optJSONObject(i) ?: continue
                        exprKfs.add(
                            ExpressionKeyframe(
                                timeOffsetMs = obj.optLong("t", 0L).coerceAtLeast(0L),
                                expression = CartoonExpression.fromId(obj.optString("e")),
                            )
                        )
                    }
                }
                val motKfs = mutableListOf<CartoonMotionKeyframe>()
                val motArr = root.optJSONArray("motKfs")
                if (motArr != null) {
                    for (i in 0 until motArr.length()) {
                        val obj = motArr.optJSONObject(i) ?: continue
                        motKfs.add(
                            CartoonMotionKeyframe(
                                timeOffsetMs = obj.optLong("t", 0L).coerceAtLeast(0L),
                                posX = obj.optDouble("x", posX.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                                posY = obj.optDouble("y", posY.toDouble()).toFloat().coerceIn(0.05f, 0.95f),
                                scale = obj.optDouble("s", scale.toDouble()).toFloat().coerceIn(0.35f, 2.5f),
                                rotationDeg = obj.optDouble("r", rotationDeg.toDouble()).toFloat().coerceIn(-180f, 180f),
                            )
                        )
                    }
                }
                val charStyle = CartoonCharacterStyle.fromId(root.optString("charStyle"))
                CartoonLayerSpec(
                    layerId = root.optString("layerId").ifBlank { "cartoon_${linkedTrackItemId ?: System.nanoTime()}" },
                    linkedTrackItemId = linkedTrackItemId,
                    layerType = CartoonLayerType.fromId(root.optString("layerType")),
                    label = root.optString("label").ifBlank { charStyle.label },
                    startMs = startMs.coerceAtLeast(0L),
                    durationMs = durationMs.coerceAtLeast(300L),
                    posX = posX.coerceIn(0.05f, 0.95f),
                    posY = posY.coerceIn(0.05f, 0.95f),
                    scale = scale.coerceIn(0.35f, 2.5f),
                    rotationDeg = rotationDeg.coerceIn(-180f, 180f),
                    flipHorizontal = flipHorizontalOverride ?: root.optBoolean("flipH", false),
                    zOrder = zOrderOverride ?: root.optInt("zOrder", 0),
                    isLocked = lockedOverride ?: root.optBoolean("locked", false),
                    characterStyle = charStyle,
                    skinColorArgb = root.optLong("skin", charStyle.defaultSkinArgb),
                    shirtColorArgb = root.optLong("shirt", charStyle.defaultShirtArgb),
                    hairColorArgb = root.optLong("hair", charStyle.defaultHairArgb),
                    pantsColorArgb = root.optLong("pants", charStyle.defaultPantsArgb),
                    baseExpression = CartoonExpression.fromId(root.optString("baseExpr")),
                    expressionKeyframes = exprKfs,
                    attachedProps = attached,
                    propType = CartoonPropType.fromId(root.optString("propType")),
                    propAccentArgb = root.optLong("propAccent", CartoonPropType.MEGAPHONE.defaultAccentArgb),
                    bubbleStyle = CartoonBubbleStyle.fromId(root.optString("bubbleStyle")),
                    bubbleText = root.optString("bubbleText", "Hello!"),
                    bubbleBgArgb = root.optLong("bubbleBg", 0xFFFFFFFFL),
                    bubbleTextArgb = root.optLong("bubbleTextColor", 0xFF0B1224L),
                    animationType = CartoonAnimationType.fromId(root.optString("anim")),
                    motionKeyframes = motKfs,
                    audioLipSyncEnabled = root.optBoolean("lipSync", false),
                )
            }.getOrNull()
        }

        fun createStarterSceneLayers(sceneDurationMs: Long = 8_000L): List<CartoonLayerSpec> {
            val hero = CartoonLayerSpec(
                layerId = "starter_hero",
                layerType = CartoonLayerType.CHARACTER,
                label = "Village Hero",
                startMs = 0L,
                durationMs = sceneDurationMs,
                posX = 0.36f,
                posY = 0.68f,
                scale = 1.05f,
                zOrder = 1,
                characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
                skinColorArgb = CartoonCharacterStyle.VILLAGE_HERO.defaultSkinArgb,
                shirtColorArgb = CartoonCharacterStyle.VILLAGE_HERO.defaultShirtArgb,
                hairColorArgb = CartoonCharacterStyle.VILLAGE_HERO.defaultHairArgb,
                pantsColorArgb = CartoonCharacterStyle.VILLAGE_HERO.defaultPantsArgb,
                baseExpression = CartoonExpression.TALKING,
                expressionKeyframes = listOf(
                    ExpressionKeyframe(0L, CartoonExpression.TALKING),
                    ExpressionKeyframe((sceneDurationMs * 0.55f).toLong(), CartoonExpression.LAUGHING),
                ),
                attachedProps = listOf(CartoonPropType.MEGAPHONE),
                animationType = CartoonAnimationType.WAVE_HAND,
                audioLipSyncEnabled = true,
            )
            val bubble = CartoonLayerSpec(
                layerId = "starter_bubble",
                layerType = CartoonLayerType.SPEECH_BUBBLE,
                label = "Speech Bubble",
                startMs = 300L,
                durationMs = (sceneDurationMs - 600L).coerceAtLeast(2_000L),
                posX = 0.62f,
                posY = 0.28f,
                scale = 1.0f,
                zOrder = 2,
                bubbleStyle = CartoonBubbleStyle.SPEECH_LEFT,
                bubbleText = "Welcome to our Cartoon Story!",
                bubbleBgArgb = 0xFFFFFFFFL,
                bubbleTextArgb = 0xFF0B1224L,
                animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
            )
            return listOf(hero, bubble)
        }
    }
}
