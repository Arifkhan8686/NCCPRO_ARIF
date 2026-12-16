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
 * Hair style customization options for 2D cartoon characters.
 */
enum class CartoonHairStyle(
    val id: String,
    val label: String,
) {
    SHORT_CLASSIC("short_classic", "Classic"),
    SPIKY("spiky", "Spiky"),
    CURLY("curly", "Curly"),
    LONG_FLOWING("long_flowing", "Long"),
    SIDE_PART("side_part", "Side Part"),
    PONYTAIL("ponytail", "Ponytail"),
    BALD("bald", "Bald");

    companion object {
        fun fromId(id: String?): CartoonHairStyle =
            entries.firstOrNull { it.id == id } ?: SHORT_CLASSIC
    }
}

/**
 * Face customization presets (eye shape, brows, blush, facial hair accents).
 */
enum class CartoonFaceStyle(
    val id: String,
    val label: String,
) {
    CLASSIC_ROUND("classic_round", "Classic"),
    BIG_ANIME("big_anime", "Big Eyes"),
    BOLD_COMIC("bold_comic", "Bold Comic"),
    SOFT_CUTE("soft_cute", "Soft Blush"),
    EXPRESSIVE_BROWS("expressive_brows", "Thick Brows"),
    BEARD_STUBBLE("beard_stubble", "Mustache & Beard");

    companion object {
        fun fromId(id: String?): CartoonFaceStyle =
            entries.firstOrNull { it.id == id } ?: CLASSIC_ROUND
    }
}

/**
 * Outfit customization presets that layer on top of any character body style.
 */
enum class CartoonOutfitStyle(
    val id: String,
    val label: String,
) {
    DEFAULT_STYLE("default_style", "Style Default"),
    CASUAL_TEE("casual_tee", "Casual Tee"),
    KURTA_SCARF("kurta_scarf", "Kurta & Scarf"),
    STREET_HOODIE("street_hoodie", "Street Hoodie"),
    SUIT_JACKET("suit_jacket", "Suit & Tie"),
    SCHOOL_UNIFORM("school_uniform", "School Uniform"),
    SPORT_JERSEY("sport_jersey", "Sport Jersey");

    companion object {
        fun fromId(id: String?): CartoonOutfitStyle =
            entries.firstOrNull { it.id == id } ?: DEFAULT_STYLE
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
    LAUGHING("laughing", "Laughing", "😄"),
    TALKING("talking", "Talking", "🗣"),
    IDLE("idle", "Idle", "😐");

    companion object {
        fun fromId(id: String?): CartoonExpression =
            entries.firstOrNull { it.id == id } ?: HAPPY
    }
}

/**
 * Viseme mouth shapes used for audio-synchronized lip-sync & mouth flap animation.
 */
enum class CartoonMouthShape(
    val id: String,
    val label: String,
) {
    AUTO("auto", "Auto Visemes"),
    CLOSED("closed", "Closed"),
    SMALL_O("small_o", "Small O"),
    WIDE_AH("wide_ah", "Wide Ah"),
    SMILE_EE("smile_ee", "Smile Ee"),
    ROUND_OO("round_oo", "Round Oo"),
    TEETH_FV("teeth_fv", "Teeth F/V");

    companion object {
        val selectableVisemes: List<CartoonMouthShape> = entries

        fun fromId(id: String?): CartoonMouthShape =
            entries.firstOrNull { it.id == id } ?: AUTO
    }
}

/**
 * Evaluated lip-sync state at a specific project playback timestamp.
 */
data class LipSyncFrameState(
    val openness: Float = 0f,
    val mouthShape: CartoonMouthShape = CartoonMouthShape.CLOSED,
    val isTalkingActive: Boolean = false,
    val audioEnergy: Float = 0f,
)

/**
 * Props & accessories that either attach to a character or sit independently on canvas.
 */
enum class CartoonPropType(
    val id: String,
    val label: String,
    val defaultAccentArgb: Long,
    val isStoryOverlay: Boolean = false,
) {
    NONE("none", "None", 0xFFF5C542L, false),
    MEGAPHONE("megaphone", "Megaphone", 0xFFFF5252L, false),
    HAT("hat", "Hat", 0xFFF5C542L, false),
    GLASSES("glasses", "Glasses", 0xFF1A237EL, false),
    MIC("mic", "Microphone", 0xFF00E5FFL, false),
    STICK("stick", "Stick", 0xFF8D6E63L, false),
    BAG("bag", "Bag", 0xFF26A69AL, false),
    OFFICE_DESK("office_desk", "Office Desk", 0xFF8D5524L, true),
    COMPUTER_MONITOR("computer_monitor", "PC Monitor", 0xFF38BDF8L, true),
    PHONE("phone", "Phone / फ़ोन", 0xFF00E5FFL, true),
    LAPTOP("laptop", "Laptop / लैपटॉप", 0xFF60A5FAL, true),
    DUKAAN_SHOP("dukaan_shop", "Dukaan / दुकान", 0xFFF59E0BL, true),
    CHAIR("chair", "Chair / कुर्सी", 0xFFB45309L, true),
    TREE("tree", "Tree / पेड़", 0xFF22C55EL, true),
    RED_X_MARK("red_x_mark", "Red X Mark", 0xFFEF4444L, true),
    FILE_WINDOW("file_window", "File Window", 0xFF3B82F6L, true),
    CHECK_MARK("check_mark", "Check Badge", 0xFF10B981L, true),
    ALERT_POPUP("alert_popup", "Alert Box", 0xFFF59E0BL, true),
    ARROW_POINTER("arrow_pointer", "Arrow Pointer", 0xFFF43F5EL, true),
    CHAT_CARD("chat_card", "Chat Window", 0xFF8B5CF6L, true);

    companion object {
        val selectableProps: List<CartoonPropType> = entries.filter { it != NONE }
        val characterWearableProps: List<CartoonPropType> = entries.filter { it != NONE && !it.isStoryOverlay }
        val storyOverlayProps: List<CartoonPropType> = entries.filter { it.isStoryOverlay }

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
    OFFICE_DESK("office_desk", "Desk & PC", "Office desk, monitor & lamp", 0xFF00E5FFL),
    DUKAAN_SHOP("dukaan_shop", "Dukaan / Shop", "Storefront counter, shelves & awning", 0xFFF59E0BL),
    VILLAGE_HILLS("village_hills", "Village", "Cottage, hills & sunny sky", 0xFF4CAF50L),
    CITY_STREET("city_street", "City", "Skyline, lamps & crosswalk", 0xFF2979FFL),
    CLASSROOM("classroom", "Classroom", "Chalkboard, desks & clock", 0xFF00897BL),
    SCHOOL("school", "School", "Campus building, bell & yard", 0xFFEF6C00L),
    COZY_ROOM("cozy_room", "Home", "Living room, sofa & window", 0xFFFF8F00L),
    STREET("street", "Street", "Shops, road, trees & walkway", 0xFF42A5F5L),
    STUDIO("studio", "Studio", "Softbox lights & cyclorama", 0xFF7E57C2L),
    GREEN_SCREEN("green_screen", "Green Screen", "Chroma key green backdrop", 0xFF00B140L),
    PARK("park", "Sunny Park", "Trees, bench & winding path", 0xFF66BB6AL),
    FOREST_JUNGLE("forest_jungle", "Forest / Jungle", "Lush trees, river & sunlight", 0xFF2E7D32L),
    MARKET_BAZAAR("market_bazaar", "Market / बाज़ार", "Colorful stalls, awnings & lamps", 0xFFF43F5EL),
    NIGHT_ROOFTOP("night_rooftop", "Night Rooftop", "Moonlit terrace, skyline & lights", 0xFF6366F1L),
    NIGHT_SKY("night_sky", "Night Sky", "Crescent moon & starry hills", 0xFF3F51B5L),
    CUSTOM_MEDIA("custom_media", "Custom Background", "Imported image or video", 0xFFF5C542L);

    companion object {
        val builtInScenes: List<CartoonBackgroundStyle> = entries.filter { it != CUSTOM_MEDIA }

        fun fromId(id: String?): CartoonBackgroundStyle =
            entries.firstOrNull { it.id == id } ?: VILLAGE_HILLS
    }
}

/**
 * Phase 6: Speech Bubble, Thought Bubble, Comic Dialogue, Rounded Bubble, Rectangular Bubble,
 * Custom Text Bubble, and Comic Title templates.
 */
enum class CartoonBubbleStyle(
    val id: String,
    val label: String,
) {
    SPEECH_LEFT("speech_left", "Speech Bubble"),
    SPEECH_RIGHT("speech_right", "Speech (Right)"),
    THOUGHT_CLOUD("thought_cloud", "Thought Bubble"),
    SHOUT_BURST("shout_burst", "Comic Dialogue"),
    ROUNDED_BUBBLE("rounded_bubble", "Rounded Bubble"),
    RECTANGULAR_BUBBLE("rectangular_bubble", "Rectangular Bubble"),
    CUSTOM_TEXT_BUBBLE("custom_text_bubble", "Custom Text Bubble"),
    COMIC_TITLE("comic_title", "Comic Title");

    companion object {
        fun fromId(id: String?): CartoonBubbleStyle =
            entries.firstOrNull { it.id == id } ?: SPEECH_LEFT
    }
}

/**
 * Phase 7: Independent per-layer animation presets synchronized with project playback time.
 */
enum class CartoonAnimationType(
    val id: String,
    val label: String,
) {
    IDLE_BREATHING("idle_breathing", "Idle"),
    WALK_SLIDE("walk_slide", "Walk"),
    RUN("run", "Run"),
    PACE_ROAM("pace_roam", "Pace / Roam"),
    SIT("sit", "Sit"),
    SLEEP("sleep", "Sleep"),
    TALK_MOUTH_FLAP("talk_mouth_flap", "Talk"),
    LAUGH_HAPPY("laugh_happy", "Laugh"),
    CRY_SAD("cry_sad", "Cry"),
    SLIDE("slide", "Slide"),
    BOUNCE("bounce", "Bounce"),
    JUMP_FLOAT("jump_float", "Jump"),
    WAVE_HAND("wave_hand", "Wave"),
    SHAKE_REACTION("shake_reaction", "Shake"),
    DESK_TYPING("desk_typing", "Desk Typing"),
    POINT_EXPLAIN("point_explain", "Point & Explain"),
    POP_IN_SLIDE_OUT("pop_in_slide_out", "Pop-In / Out");

    companion object {
        fun fromId(id: String?): CartoonAnimationType =
            entries.firstOrNull { it.id == id } ?: IDLE_BREATHING
    }
}

/**
 * Seat assignment role when a human character boards a vehicle or bullock cart.
 */
enum class CartoonSeatRole(
    val id: String,
    val label: String,
) {
    NONE("none", "Standing / Free"),
    DRIVER("driver", "Driver"),
    PASSENGER_1("passenger_1", "Passenger 1"),
    PASSENGER_2("passenger_2", "Passenger 2");

    companion object {
        val seatRoles: List<CartoonSeatRole> = entries.filter { it != NONE }

        fun fromId(id: String?): CartoonSeatRole =
            entries.firstOrNull { it.id == id } ?: NONE
    }
}

/**
 * Interpolation curve used between consecutive [CartoonMotionKeyframe]s.
 */
enum class CartoonKeyframeEasing(
    val id: String,
    val label: String,
) {
    LINEAR("linear", "Linear"),
    EASE_IN("ease_in", "Ease In"),
    EASE_OUT("ease_out", "Ease Out"),
    EASE_IN_OUT("ease_in_out", "Smooth"),
    BOUNCE_OUT("bounce_out", "Bounce");

    companion object {
        fun fromId(id: String?): CartoonKeyframeEasing =
            entries.firstOrNull { it.id == id } ?: EASE_IN_OUT
    }
}

/**
 * Supported layer categories in Cartoon Studio (Phase 5 & Phase 8 Multi-Track Timeline).
 */
enum class CartoonLayerType(
    val id: String,
    val trackTypeId: String,
    val displayLabel: String,
) {
    BACKGROUND("background", "overlay", "Background"),
    CHARACTER("character", "overlay", "Character"),
    PROP("prop", "sticker", "Props"),
    SPEECH_BUBBLE("speech_bubble", "text", "Bubble"),
    TEXT("text", "text", "Text"),
    AUDIO("audio", "audio", "Audio"),
    VIDEO("video", "overlay", "Video");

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
 * Phase 7: Keyframe along a layer's timeline duration supporting Position, Scale, Rotation,
 * Opacity, and smooth Easing transitions.
 */
data class CartoonMotionKeyframe(
    val timeOffsetMs: Long,
    val posX: Float,
    val posY: Float,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val easing: CartoonKeyframeEasing = CartoonKeyframeEasing.EASE_IN_OUT,
)

/**
 * Multi-scene container enabling scene creation, editing, duplication, deletion, and switching.
 */
data class CartoonSceneSpec(
    val sceneId: String,
    val name: String,
    val backgroundStyle: CartoonBackgroundStyle = CartoonBackgroundStyle.VILLAGE_HILLS,
    val customMediaUri: String? = null,
    val isVideoBackground: Boolean = false,
    val durationMs: Long = 8_000L,
    val layers: List<CartoonLayerSpec> = emptyList(),
)

/**
 * One-tap multi-layer Story & Scene Animation presets (character at desk with computer monitor,
 * popping Red X mark / File Window overlays, talking expressions, and timeline keyframes).
 */
enum class CartoonStoryTemplate(
    val id: String,
    val title: String,
    val subtitle: String,
    val accentArgb: Long,
) {
    DESK_ERROR_STORY(
        id = "desk_error_story",
        title = "Desk & PC Error",
        subtitle = "Character at desk, monitor, File Window & Red X alert",
        accentArgb = 0xFFEF4444L,
    ),
    FILE_EXPLAINER_STORY(
        id = "file_explainer_story",
        title = "File Explainer",
        subtitle = "Creator pointing to File Window, Check Badge & dialogue",
        accentArgb = 0xFF38BDF8L,
    ),
    STUDIO_REACTION_STORY(
        id = "studio_reaction_story",
        title = "Alert Reaction",
        subtitle = "Studio host reacting to Alert Box & Chat Window",
        accentArgb = 0xFFF5C542L,
    );

    fun buildScene(sceneId: String = "scene_story_${System.nanoTime()}"): CartoonSceneSpec {
        return when (this) {
            DESK_ERROR_STORY -> CartoonSceneSpec(
                sceneId = sceneId,
                name = "Desk Error Story",
                backgroundStyle = CartoonBackgroundStyle.OFFICE_DESK,
                durationMs = 10_000L,
                layers = listOf(
                    CartoonLayerSpec(
                        layerId = "story_char_${System.nanoTime()}",
                        layerType = CartoonLayerType.CHARACTER,
                        label = "Desk Character",
                        startMs = 0L,
                        durationMs = 10_000L,
                        posX = 0.34f,
                        posY = 0.62f,
                        scale = 1.02f,
                        zOrder = 1,
                        sceneId = sceneId,
                        characterStyle = CartoonCharacterStyle.MODERN_CREATOR,
                        hairStyle = CartoonHairStyle.SIDE_PART,
                        faceStyle = CartoonFaceStyle.EXPRESSIVE_BROWS,
                        outfitStyle = CartoonOutfitStyle.STREET_HOODIE,
                        baseExpression = CartoonExpression.TALKING,
                        expressionKeyframes = listOf(
                            ExpressionKeyframe(0L, CartoonExpression.TALKING),
                            ExpressionKeyframe(2_800L, CartoonExpression.SURPRISED),
                            ExpressionKeyframe(5_500L, CartoonExpression.ANGRY),
                            ExpressionKeyframe(7_800L, CartoonExpression.TALKING),
                        ),
                        attachedProps = listOf(CartoonPropType.GLASSES),
                        talkingEnabled = true,
                        mouthFlapEnabled = true,
                        animationType = CartoonAnimationType.DESK_TYPING,
                        audioLipSyncEnabled = true,
                        skinColorArgb = CartoonCharacterStyle.MODERN_CREATOR.defaultSkinArgb,
                        shirtColorArgb = 0xFF1D4ED8L,
                        hairColorArgb = 0xFF1F1713L,
                        pantsColorArgb = 0xFF0F172AL,
                    ),
                    CartoonLayerSpec(
                        layerId = "story_desk_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "Office Desk",
                        startMs = 0L,
                        durationMs = 10_000L,
                        posX = 0.50f,
                        posY = 0.80f,
                        scale = 1.75f,
                        zOrder = 2,
                        sceneId = sceneId,
                        propType = CartoonPropType.OFFICE_DESK,
                        propAccentArgb = CartoonPropType.OFFICE_DESK.defaultAccentArgb,
                        animationType = CartoonAnimationType.IDLE_BREATHING,
                    ),
                    CartoonLayerSpec(
                        layerId = "story_monitor_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "PC Monitor",
                        startMs = 0L,
                        durationMs = 10_000L,
                        posX = 0.72f,
                        posY = 0.61f,
                        scale = 1.05f,
                        zOrder = 3,
                        sceneId = sceneId,
                        propType = CartoonPropType.COMPUTER_MONITOR,
                        propAccentArgb = CartoonPropType.COMPUTER_MONITOR.defaultAccentArgb,
                        animationType = CartoonAnimationType.IDLE_BREATHING,
                    ),
                    CartoonLayerSpec(
                        layerId = "story_filewin_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "File Window",
                        startMs = 1_200L,
                        durationMs = 8_200L,
                        posX = 0.68f,
                        posY = 0.30f,
                        scale = 1.08f,
                        zOrder = 4,
                        sceneId = sceneId,
                        propType = CartoonPropType.FILE_WINDOW,
                        propAccentArgb = CartoonPropType.FILE_WINDOW.defaultAccentArgb,
                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                        motionKeyframes = listOf(
                            CartoonMotionKeyframe(0L, 0.72f, 0.36f, scale = 0.75f, opacity = 0.2f, easing = CartoonKeyframeEasing.BOUNCE_OUT),
                            CartoonMotionKeyframe(600L, 0.68f, 0.30f, scale = 1.08f, opacity = 1.0f, easing = CartoonKeyframeEasing.BOUNCE_OUT),
                        ),
                    ),
                    CartoonLayerSpec(
                        layerId = "story_redx_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "Red X Mark",
                        startMs = 2_800L,
                        durationMs = 5_200L,
                        posX = 0.78f,
                        posY = 0.24f,
                        scale = 0.88f,
                        zOrder = 5,
                        sceneId = sceneId,
                        propType = CartoonPropType.RED_X_MARK,
                        propAccentArgb = CartoonPropType.RED_X_MARK.defaultAccentArgb,
                        animationType = CartoonAnimationType.SHAKE_REACTION,
                    ),
                    CartoonLayerSpec(
                        layerId = "story_bubble_${System.nanoTime()}",
                        layerType = CartoonLayerType.SPEECH_BUBBLE,
                        label = "Story Dialogue",
                        startMs = 400L,
                        durationMs = 8_800L,
                        posX = 0.32f,
                        posY = 0.18f,
                        scale = 0.92f,
                        zOrder = 6,
                        sceneId = sceneId,
                        bubbleStyle = CartoonBubbleStyle.SPEECH_LEFT,
                        bubbleText = "Wait — that file won't open!",
                        bubbleBgArgb = 0xFFFFFFFFL,
                        bubbleTextArgb = 0xFF0E172BL,
                        bubbleBorderArgb = 0xFFEF4444L,
                        bubbleFontSizeSp = 17f,
                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                    ),
                ),
            )
            FILE_EXPLAINER_STORY -> CartoonSceneSpec(
                sceneId = sceneId,
                name = "File Explainer",
                backgroundStyle = CartoonBackgroundStyle.OFFICE_DESK,
                durationMs = 8_000L,
                layers = listOf(
                    CartoonLayerSpec(
                        layerId = "exp_char_${System.nanoTime()}",
                        layerType = CartoonLayerType.CHARACTER,
                        label = "Presenter",
                        startMs = 0L,
                        durationMs = 8_000L,
                        posX = 0.30f,
                        posY = 0.64f,
                        scale = 1.0f,
                        zOrder = 1,
                        sceneId = sceneId,
                        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
                        outfitStyle = CartoonOutfitStyle.SUIT_JACKET,
                        baseExpression = CartoonExpression.HAPPY,
                        expressionKeyframes = listOf(
                            ExpressionKeyframe(0L, CartoonExpression.TALKING),
                            ExpressionKeyframe(4_200L, CartoonExpression.HAPPY),
                        ),
                        talkingEnabled = true,
                        animationType = CartoonAnimationType.POINT_EXPLAIN,
                        audioLipSyncEnabled = true,
                    ),
                    CartoonLayerSpec(
                        layerId = "exp_file_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "File Window",
                        startMs = 500L,
                        durationMs = 7_500L,
                        posX = 0.68f,
                        posY = 0.40f,
                        scale = 1.15f,
                        zOrder = 2,
                        sceneId = sceneId,
                        propType = CartoonPropType.FILE_WINDOW,
                        propAccentArgb = CartoonPropType.FILE_WINDOW.defaultAccentArgb,
                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                    ),
                    CartoonLayerSpec(
                        layerId = "exp_check_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "Check Badge",
                        startMs = 3_600L,
                        durationMs = 4_200L,
                        posX = 0.78f,
                        posY = 0.25f,
                        scale = 0.84f,
                        zOrder = 3,
                        sceneId = sceneId,
                        propType = CartoonPropType.CHECK_MARK,
                        propAccentArgb = CartoonPropType.CHECK_MARK.defaultAccentArgb,
                        animationType = CartoonAnimationType.BOUNCE,
                    ),
                    CartoonLayerSpec(
                        layerId = "exp_bubble_${System.nanoTime()}",
                        layerType = CartoonLayerType.SPEECH_BUBBLE,
                        label = "Explainer Line",
                        startMs = 300L,
                        durationMs = 7_200L,
                        posX = 0.36f,
                        posY = 0.17f,
                        scale = 0.92f,
                        zOrder = 4,
                        sceneId = sceneId,
                        bubbleStyle = CartoonBubbleStyle.ROUNDED_BUBBLE,
                        bubbleText = "Fixed in one click!",
                        bubbleBgArgb = 0xFFFFFFFFL,
                        bubbleTextArgb = 0xFF0E172BL,
                        bubbleBorderArgb = 0xFF10B981L,
                        bubbleFontSizeSp = 17f,
                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                    ),
                ),
            )
            STUDIO_REACTION_STORY -> CartoonSceneSpec(
                sceneId = sceneId,
                name = "Alert Reaction",
                backgroundStyle = CartoonBackgroundStyle.STUDIO,
                durationMs = 8_000L,
                layers = listOf(
                    CartoonLayerSpec(
                        layerId = "react_char_${System.nanoTime()}",
                        layerType = CartoonLayerType.CHARACTER,
                        label = "Studio Host",
                        startMs = 0L,
                        durationMs = 8_000L,
                        posX = 0.36f,
                        posY = 0.66f,
                        scale = 1.02f,
                        zOrder = 1,
                        sceneId = sceneId,
                        characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
                        baseExpression = CartoonExpression.SURPRISED,
                        expressionKeyframes = listOf(
                            ExpressionKeyframe(0L, CartoonExpression.TALKING),
                            ExpressionKeyframe(2_200L, CartoonExpression.SURPRISED),
                            ExpressionKeyframe(5_000L, CartoonExpression.LAUGHING),
                        ),
                        talkingEnabled = true,
                        animationType = CartoonAnimationType.TALK_MOUTH_FLAP,
                        audioLipSyncEnabled = true,
                    ),
                    CartoonLayerSpec(
                        layerId = "react_alert_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "Alert Box",
                        startMs = 1_500L,
                        durationMs = 5_800L,
                        posX = 0.72f,
                        posY = 0.34f,
                        scale = 1.0f,
                        zOrder = 2,
                        sceneId = sceneId,
                        propType = CartoonPropType.ALERT_POPUP,
                        propAccentArgb = CartoonPropType.ALERT_POPUP.defaultAccentArgb,
                        animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                    ),
                    CartoonLayerSpec(
                        layerId = "react_chat_${System.nanoTime()}",
                        layerType = CartoonLayerType.PROP,
                        label = "Chat Window",
                        startMs = 3_200L,
                        durationMs = 4_600L,
                        posX = 0.72f,
                        posY = 0.62f,
                        scale = 0.92f,
                        zOrder = 3,
                        sceneId = sceneId,
                        propType = CartoonPropType.CHAT_CARD,
                        propAccentArgb = CartoonPropType.CHAT_CARD.defaultAccentArgb,
                        animationType = CartoonAnimationType.SLIDE,
                    ),
                ),
            )
        }
    }
}

/**
 * Curated studio color swatches for customizing cartoon characters, outfits, hair & bubbles.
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

    val pantsSwatches: List<Long> = listOf(
        0xFF1A2942L,
        0xFF263238L,
        0xFFF2E8D5L,
        0xFF37474FL,
        0xFF5D4037L,
        0xFF1E88E5L,
        0xFF2E7D32L,
        0xFF6A1B9AL,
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
        0xFFC8E6C9L,
        0xFFE1BEE7L,
    )

    val bubbleTextSwatches: List<Long> = listOf(
        0xFF0B1224L,
        0xFFFFFFFFL,
        0xFFF5C542L,
        0xFFE53935L,
        0xFF1565C0L,
        0xFF2E7D32L,
    )

    val bubbleBorderSwatches: List<Long> = listOf(
        0xFF141824L,
        0xFFF5C542L,
        0xFF2979FFL,
        0xFFE53935L,
        0xFF00E5FFL,
        0xFFFFFFFFL,
    )
}

/**
 * Complete serializable specification for a Cartoon Layer (Background, Character, Prop, Speech Bubble,
 * Text, Audio, or Video). Persisted inside [com.example.data.local.TimelineTrackItemEntity.cartoonPayload]
 * so it renders identically across Cartoon Studio, Project Workspace Preview, and Export Studio MP4 output.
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
    val opacity: Float = 1.0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val zOrder: Int = 0,
    val isLocked: Boolean = false,
    val isVisible: Boolean = true,
    // Character properties
    val characterStyle: CartoonCharacterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
    val hairStyle: CartoonHairStyle = CartoonHairStyle.SHORT_CLASSIC,
    val faceStyle: CartoonFaceStyle = CartoonFaceStyle.CLASSIC_ROUND,
    val outfitStyle: CartoonOutfitStyle = CartoonOutfitStyle.DEFAULT_STYLE,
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
    // Phase 6: Speech bubble / text properties
    val bubbleStyle: CartoonBubbleStyle = CartoonBubbleStyle.SPEECH_LEFT,
    val bubbleText: String = "Hello everyone!",
    val bubbleFontId: String = "space_grotesk",
    val bubbleFontSizeSp: Float = 18f,
    val bubbleBgArgb: Long = 0xFFFFFFFFL,
    val bubbleTextArgb: Long = 0xFF0B1224L,
    val bubbleBorderArgb: Long = 0xFF141824L,
    // Phase 7: Animation & lip-sync
    val animationType: CartoonAnimationType = CartoonAnimationType.IDLE_BREATHING,
    val motionKeyframes: List<CartoonMotionKeyframe> = emptyList(),
    val audioLipSyncEnabled: Boolean = false,
    val talkingEnabled: Boolean = false,
    val mouthFlapEnabled: Boolean = true,
    val mouthShapeOverride: CartoonMouthShape = CartoonMouthShape.AUTO,
    // Background / Media / Audio layer fields
    val mediaUri: String = "",
    val backgroundStyle: CartoonBackgroundStyle = CartoonBackgroundStyle.VILLAGE_HILLS,
    val audioVolume: Float = 1.0f,
    val sceneId: String = "scene_1",
    // Ready-Made 2D Story Studio Actor & Targeted Voiceover Assignment fields
    val actorKind: CartoonActorKind = CartoonActorKind.PERSON,
    val personRole: CartoonPersonRole = CartoonPersonRole.STANDARD,
    val assignedAudioTrackId: Long? = null,
    // Vehicle Driver & Passenger seating attachment
    val attachedVehicleId: String? = null,
    val seatRole: CartoonSeatRole = CartoonSeatRole.NONE,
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
     * Evaluates smoothly interpolated spatial + opacity transform at [localTimeMs].
     */
    fun evaluateSpatialAt(localTimeMs: Long): CartoonMotionKeyframe {
        return CartoonAnimationEngine.interpolateKeyframes(this, localTimeMs)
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
        op: Float = opacity,
        ease: CartoonKeyframeEasing = CartoonKeyframeEasing.EASE_IN_OUT,
    ): CartoonLayerSpec {
        val clamped = timeOffsetMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        val filtered = motionKeyframes.filterNot { abs(it.timeOffsetMs - clamped) < 120L }
        val kf = CartoonMotionKeyframe(
            timeOffsetMs = clamped,
            posX = px.coerceIn(0.05f, 0.95f),
            posY = py.coerceIn(0.05f, 0.95f),
            scale = sc.coerceIn(0.35f, 2.5f),
            rotationDeg = rot.coerceIn(-180f, 180f),
            opacity = op.coerceIn(0f, 1f),
            easing = ease,
        )
        return copy(motionKeyframes = (filtered + kf).sortedBy { it.timeOffsetMs })
    }

    fun withoutMotionKeyframeNear(timeOffsetMs: Long): CartoonLayerSpec {
        val clamped = timeOffsetMs.coerceIn(0L, durationMs.coerceAtLeast(300L))
        return copy(motionKeyframes = motionKeyframes.filterNot { abs(it.timeOffsetMs - clamped) < 180L })
    }

    fun toJsonString(): String {
        val root = JSONObject()
        root.put("layerId", layerId)
        root.put("layerType", layerType.id)
        root.put("label", label)
        root.put("opacity", opacity.toDouble())
        root.put("flipH", flipHorizontal)
        root.put("flipV", flipVertical)
        root.put("zOrder", zOrder)
        root.put("locked", isLocked)
        root.put("visible", isVisible)
        root.put("charStyle", characterStyle.id)
        root.put("hairStyle", hairStyle.id)
        root.put("faceStyle", faceStyle.id)
        root.put("outfitStyle", outfitStyle.id)
        root.put("skin", skinColorArgb)
        root.put("shirt", shirtColorArgb)
        root.put("hair", hairColorArgb)
        root.put("pants", pantsColorArgb)
        root.put("baseExpr", baseExpression.id)
        root.put("propType", propType.id)
        root.put("propAccent", propAccentArgb)
        root.put("bubbleStyle", bubbleStyle.id)
        root.put("bubbleText", bubbleText)
        root.put("bubbleFontId", bubbleFontId)
        root.put("bubbleFontSize", bubbleFontSizeSp.toDouble())
        root.put("bubbleBg", bubbleBgArgb)
        root.put("bubbleTextColor", bubbleTextArgb)
        root.put("bubbleBorderColor", bubbleBorderArgb)
        root.put("anim", animationType.id)
        root.put("lipSync", audioLipSyncEnabled)
        root.put("talking", talkingEnabled)
        root.put("mouthFlap", mouthFlapEnabled)
        root.put("mouthShape", mouthShapeOverride.id)
        root.put("mediaUri", mediaUri)
        root.put("bgStyle", backgroundStyle.id)
        root.put("audioVol", audioVolume.toDouble())
        root.put("sceneId", sceneId)
        root.put("actorKind", actorKind.id)
        root.put("personRole", personRole.id)
        if (assignedAudioTrackId != null) {
            root.put("assignedAudioId", assignedAudioTrackId)
        }
        if (!attachedVehicleId.isNullOrBlank()) {
            root.put("attachedVehicleId", attachedVehicleId)
        }
        root.put("seatRole", seatRole.id)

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
                    put("o", kf.opacity.toDouble())
                    put("ease", kf.easing.id)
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
                                opacity = obj.optDouble("o", 1.0).toFloat().coerceIn(0f, 1f),
                                easing = CartoonKeyframeEasing.fromId(obj.optString("ease")),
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
                    opacity = root.optDouble("opacity", 1.0).toFloat().coerceIn(0f, 1f),
                    flipHorizontal = flipHorizontalOverride ?: root.optBoolean("flipH", false),
                    flipVertical = root.optBoolean("flipV", false),
                    zOrder = zOrderOverride ?: root.optInt("zOrder", 0),
                    isLocked = lockedOverride ?: root.optBoolean("locked", false),
                    isVisible = root.optBoolean("visible", true),
                    characterStyle = charStyle,
                    hairStyle = CartoonHairStyle.fromId(root.optString("hairStyle")),
                    faceStyle = CartoonFaceStyle.fromId(root.optString("faceStyle")),
                    outfitStyle = CartoonOutfitStyle.fromId(root.optString("outfitStyle")),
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
                    bubbleFontId = root.optString("bubbleFontId", "space_grotesk").ifBlank { "space_grotesk" },
                    bubbleFontSizeSp = root.optDouble("bubbleFontSize", 18.0).toFloat().coerceIn(10f, 48f),
                    bubbleBgArgb = root.optLong("bubbleBg", 0xFFFFFFFFL),
                    bubbleTextArgb = root.optLong("bubbleTextColor", 0xFF0B1224L),
                    bubbleBorderArgb = root.optLong("bubbleBorderColor", 0xFF141824L),
                    animationType = CartoonAnimationType.fromId(root.optString("anim")),
                    motionKeyframes = motKfs,
                    audioLipSyncEnabled = root.optBoolean("lipSync", false),
                    talkingEnabled = root.optBoolean("talking", false),
                    mouthFlapEnabled = root.optBoolean("mouthFlap", true),
                    mouthShapeOverride = CartoonMouthShape.fromId(root.optString("mouthShape")),
                    mediaUri = root.optString("mediaUri", ""),
                    backgroundStyle = CartoonBackgroundStyle.fromId(root.optString("bgStyle")),
                    audioVolume = root.optDouble("audioVol", 1.0).toFloat().coerceIn(0f, 2f),
                    sceneId = root.optString("sceneId", "scene_1").ifBlank { "scene_1" },
                    actorKind = CartoonActorKind.fromId(root.optString("actorKind")),
                    personRole = CartoonPersonRole.fromId(root.optString("personRole")),
                    assignedAudioTrackId = if (root.has("assignedAudioId") && !root.isNull("assignedAudioId")) {
                        root.optLong("assignedAudioId", -1L).takeIf { it > 0L }
                    } else null,
                    attachedVehicleId = root.optString("attachedVehicleId", "").takeIf { it.isNotBlank() },
                    seatRole = CartoonSeatRole.fromId(root.optString("seatRole")),
                )
            }.getOrNull()
        }

        fun createStarterSceneLayers(
            sceneDurationMs: Long = 8_000L,
            sceneId: String = "scene_1",
        ): List<CartoonLayerSpec> {
            val hero = CartoonLayerSpec(
                layerId = "starter_hero_$sceneId",
                layerType = CartoonLayerType.CHARACTER,
                label = "Village Hero",
                startMs = 0L,
                durationMs = sceneDurationMs,
                posX = 0.36f,
                posY = 0.68f,
                scale = 1.05f,
                zOrder = 1,
                characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
                hairStyle = CartoonHairStyle.SHORT_CLASSIC,
                faceStyle = CartoonFaceStyle.CLASSIC_ROUND,
                outfitStyle = CartoonOutfitStyle.KURTA_SCARF,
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
                talkingEnabled = true,
                mouthFlapEnabled = true,
                sceneId = sceneId,
            )
            val bubble = CartoonLayerSpec(
                layerId = "starter_bubble_$sceneId",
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
                bubbleFontId = "space_grotesk",
                bubbleFontSizeSp = 18f,
                bubbleBgArgb = 0xFFFFFFFFL,
                bubbleTextArgb = 0xFF0B1224L,
                bubbleBorderArgb = 0xFF141824L,
                animationType = CartoonAnimationType.POP_IN_SLIDE_OUT,
                sceneId = sceneId,
            )
            return listOf(hero, bubble)
        }
    }
}
