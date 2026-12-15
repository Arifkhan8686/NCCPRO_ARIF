package com.example.cartoon

/**
 * Categories for the Ready-Made 2D Cartoon Story Studio Library (TweenCraft / Chroma Toons style).
 */
enum class CartoonActorCategory(
    val id: String,
    val label: String,
    val hindiLabel: String,
) {
    PEOPLE("people", "People", "लोग"),
    ANIMALS("animals", "Animals", "जानवर"),
    VEHICLES("vehicles", "Vehicles", "वाहन");

    companion object {
        fun fromId(id: String?): CartoonActorCategory =
            entries.firstOrNull { it.id == id } ?: PEOPLE
    }
}

/**
 * Distinguishes human cartoon characters from animated 2D animals and vehicles on the same stage.
 */
enum class CartoonActorKind(
    val id: String,
    val label: String,
    val category: CartoonActorCategory,
) {
    PERSON("person", "Person", CartoonActorCategory.PEOPLE),
    HORSE("horse", "Horse", CartoonActorCategory.ANIMALS),
    DOG("dog", "Dog", CartoonActorCategory.ANIMALS),
    CAT("cat", "Cat", CartoonActorCategory.ANIMALS),
    COW("cow", "Cow", CartoonActorCategory.ANIMALS),
    CAR("car", "Car", CartoonActorCategory.VEHICLES),
    BIKE("bike", "Bike", CartoonActorCategory.VEHICLES),
    BUS("bus", "Auto / Bus", CartoonActorCategory.VEHICLES),
    TRUCK("truck", "Truck", CartoonActorCategory.VEHICLES);

    val isVehicle: Boolean
        get() = category == CartoonActorCategory.VEHICLES

    val isAnimal: Boolean
        get() = category == CartoonActorCategory.ANIMALS

    companion object {
        fun fromId(id: String?): CartoonActorKind =
            entries.firstOrNull { it.id == id } ?: PERSON
    }
}

/**
 * Visual role details rendered directly on 2D cartoon people (Police cap/badge, Doctor coat/stethoscope,
 * Elderly beard/glasses/cane, Woman/Girl dress silhouette, Child cute proportions).
 */
enum class CartoonPersonRole(
    val id: String,
    val label: String,
) {
    STANDARD("standard", "Standard"),
    WOMAN("woman", "Woman / Girl"),
    CHILD("child", "Child"),
    ELDERLY("elderly", "Elderly"),
    POLICE("police", "Police"),
    DOCTOR("doctor", "Doctor"),
    BUSINESSMAN("businessman", "Business"),
    VILLAGER("villager", "Villager");

    companion object {
        fun fromId(id: String?): CartoonPersonRole =
            entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

/**
 * 18 Ready-Made 1-Tap Animated Actors for the 2D Cartoon Story Studio:
 * - 10 People: Man, Woman, Boy, Girl, Child, Old Man, Police Officer, Doctor, Businessman, Villager
 * - 4 Animals: Horse, Dog, Cat, Cow
 * - 4 Vehicles: Car, Bike, Auto/Bus, Truck
 */
enum class CartoonReadyMadeActor(
    val id: String,
    val displayName: String,
    val hindiName: String,
    val category: CartoonActorCategory,
    val actorKind: CartoonActorKind,
    val personRole: CartoonPersonRole = CartoonPersonRole.STANDARD,
    val characterStyle: CartoonCharacterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
    val hairStyle: CartoonHairStyle = CartoonHairStyle.SHORT_CLASSIC,
    val faceStyle: CartoonFaceStyle = CartoonFaceStyle.CLASSIC_ROUND,
    val outfitStyle: CartoonOutfitStyle = CartoonOutfitStyle.CASUAL_TEE,
    val skinColorArgb: Long = 0xFFF1C29BL,
    val primaryColorArgb: Long = 0xFF2979FFL,
    val secondaryColorArgb: Long = 0xFF1E293BL,
    val hairColorArgb: Long = 0xFF231F20L,
    val defaultAnimation: CartoonAnimationType = CartoonAnimationType.IDLE_BREATHING,
    val defaultExpression: CartoonExpression = CartoonExpression.HAPPY,
    val defaultScale: Float = 1.0f,
    val defaultPosY: Float = 0.68f,
    val attachedProps: List<CartoonPropType> = emptyList(),
) {
    // 10 Ready-Made People
    MAN(
        id = "man",
        displayName = "Man",
        hindiName = "आदमी",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.STANDARD,
        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
        hairStyle = CartoonHairStyle.SIDE_PART,
        faceStyle = CartoonFaceStyle.EXPRESSIVE_BROWS,
        outfitStyle = CartoonOutfitStyle.CASUAL_TEE,
        skinColorArgb = 0xFFE8B58AL,
        primaryColorArgb = 0xFF2563EBL,
        secondaryColorArgb = 0xFF1E293BL,
        hairColorArgb = 0xFF1F1B18L,
        defaultAnimation = CartoonAnimationType.IDLE_BREATHING,
        defaultScale = 1.05f,
    ),
    WOMAN(
        id = "woman",
        displayName = "Woman",
        hindiName = "औरत",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.WOMAN,
        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
        hairStyle = CartoonHairStyle.LONG_FLOWING,
        faceStyle = CartoonFaceStyle.SOFT_CUTE,
        outfitStyle = CartoonOutfitStyle.KURTA_SCARF,
        skinColorArgb = 0xFFF3C39DL,
        primaryColorArgb = 0xFFEC4899L,
        secondaryColorArgb = 0xFF7C3AEDL,
        hairColorArgb = 0xFF241715L,
        defaultAnimation = CartoonAnimationType.WAVE_HAND,
        defaultScale = 1.02f,
    ),
    BOY(
        id = "boy",
        displayName = "Boy",
        hindiName = "लड़का",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.STANDARD,
        characterStyle = CartoonCharacterStyle.MODERN_CREATOR,
        hairStyle = CartoonHairStyle.SPIKY,
        faceStyle = CartoonFaceStyle.BIG_ANIME,
        outfitStyle = CartoonOutfitStyle.STREET_HOODIE,
        skinColorArgb = 0xFFF2C29BL,
        primaryColorArgb = 0xFF06B6D4L,
        secondaryColorArgb = 0xFF1E3A5FL,
        hairColorArgb = 0xFF261C15L,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 0.92f,
    ),
    GIRL(
        id = "girl",
        displayName = "Girl",
        hindiName = "लड़की",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.WOMAN,
        characterStyle = CartoonCharacterStyle.CHIBI_TOON,
        hairStyle = CartoonHairStyle.PONYTAIL,
        faceStyle = CartoonFaceStyle.BIG_ANIME,
        outfitStyle = CartoonOutfitStyle.SCHOOL_UNIFORM,
        skinColorArgb = 0xFFFFD3B0L,
        primaryColorArgb = 0xFFF43F5EL,
        secondaryColorArgb = 0xFF1E3A8AL,
        hairColorArgb = 0xFF3A2318L,
        defaultAnimation = CartoonAnimationType.WAVE_HAND,
        defaultScale = 0.90f,
    ),
    CHILD(
        id = "child",
        displayName = "Child",
        hindiName = "बच्चा",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.CHILD,
        characterStyle = CartoonCharacterStyle.CHIBI_TOON,
        hairStyle = CartoonHairStyle.CURLY,
        faceStyle = CartoonFaceStyle.SOFT_CUTE,
        outfitStyle = CartoonOutfitStyle.SPORT_JERSEY,
        skinColorArgb = 0xFFFFD5B4L,
        primaryColorArgb = 0xFFF59E0BL,
        secondaryColorArgb = 0xFF2563EBL,
        hairColorArgb = 0xFF2A1B12L,
        defaultAnimation = CartoonAnimationType.BOUNCE,
        defaultScale = 0.76f,
        defaultPosY = 0.72f,
    ),
    OLD_MAN(
        id = "old_man",
        displayName = "Old Man",
        hindiName = "बूढ़ा",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.ELDERLY,
        characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
        hairStyle = CartoonHairStyle.SHORT_CLASSIC,
        faceStyle = CartoonFaceStyle.BEARD_STUBBLE,
        outfitStyle = CartoonOutfitStyle.KURTA_SCARF,
        skinColorArgb = 0xFFD9A277L,
        primaryColorArgb = 0xFFF1E5D1L,
        secondaryColorArgb = 0xFF8D6E63L,
        hairColorArgb = 0xFFE2E8F0L,
        defaultAnimation = CartoonAnimationType.IDLE_BREATHING,
        defaultScale = 1.0f,
        attachedProps = listOf(CartoonPropType.GLASSES, CartoonPropType.STICK),
    ),
    POLICE_OFFICER(
        id = "police_officer",
        displayName = "Police",
        hindiName = "पुलिस",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.POLICE,
        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
        hairStyle = CartoonHairStyle.SHORT_CLASSIC,
        faceStyle = CartoonFaceStyle.BEARD_STUBBLE,
        outfitStyle = CartoonOutfitStyle.SUIT_JACKET,
        skinColorArgb = 0xFFDFAA7EL,
        primaryColorArgb = 0xFFB08D57L,
        secondaryColorArgb = 0xFF6B4F2AL,
        hairColorArgb = 0xFF1C1917L,
        defaultAnimation = CartoonAnimationType.POINT_EXPLAIN,
        defaultScale = 1.06f,
    ),
    DOCTOR(
        id = "doctor",
        displayName = "Doctor",
        hindiName = "डॉक्टर",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.DOCTOR,
        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
        hairStyle = CartoonHairStyle.SIDE_PART,
        faceStyle = CartoonFaceStyle.CLASSIC_ROUND,
        outfitStyle = CartoonOutfitStyle.SUIT_JACKET,
        skinColorArgb = 0xFFF2C29BL,
        primaryColorArgb = 0xFFF8FAFC,
        secondaryColorArgb = 0xFF0F766EL,
        hairColorArgb = 0xFF1E293BL,
        defaultAnimation = CartoonAnimationType.TALK_MOUTH_FLAP,
        defaultScale = 1.04f,
        attachedProps = listOf(CartoonPropType.GLASSES),
    ),
    BUSINESSMAN(
        id = "businessman",
        displayName = "Business",
        hindiName = "बिज़नेसमैन",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.BUSINESSMAN,
        characterStyle = CartoonCharacterStyle.CLASSIC_COMIC,
        hairStyle = CartoonHairStyle.SIDE_PART,
        faceStyle = CartoonFaceStyle.BOLD_COMIC,
        outfitStyle = CartoonOutfitStyle.SUIT_JACKET,
        skinColorArgb = 0xFFF1C29BL,
        primaryColorArgb = 0xFF1E293BL,
        secondaryColorArgb = 0xFF0F172AL,
        hairColorArgb = 0xFF18181BL,
        defaultAnimation = CartoonAnimationType.TALK_MOUTH_FLAP,
        defaultScale = 1.05f,
    ),
    VILLAGER(
        id = "villager",
        displayName = "Villager",
        hindiName = "गाँव वाला",
        category = CartoonActorCategory.PEOPLE,
        actorKind = CartoonActorKind.PERSON,
        personRole = CartoonPersonRole.VILLAGER,
        characterStyle = CartoonCharacterStyle.VILLAGE_HERO,
        hairStyle = CartoonHairStyle.SHORT_CLASSIC,
        faceStyle = CartoonFaceStyle.BEARD_STUBBLE,
        outfitStyle = CartoonOutfitStyle.KURTA_SCARF,
        skinColorArgb = 0xFFD99B66L,
        primaryColorArgb = 0xFFE67E22L,
        secondaryColorArgb = 0xFFF5EFE6L,
        hairColorArgb = 0xFF1F1A18L,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.04f,
    ),

    // 4 Ready-Made Animated Animals
    HORSE(
        id = "horse",
        displayName = "Horse",
        hindiName = "घोड़ा",
        category = CartoonActorCategory.ANIMALS,
        actorKind = CartoonActorKind.HORSE,
        primaryColorArgb = 0xFF8D4E2AL,
        secondaryColorArgb = 0xFF3E2212L,
        hairColorArgb = 0xFF2B170CL,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.12f,
        defaultPosY = 0.70f,
    ),
    DOG(
        id = "dog",
        displayName = "Dog",
        hindiName = "कुत्ता",
        category = CartoonActorCategory.ANIMALS,
        actorKind = CartoonActorKind.DOG,
        primaryColorArgb = 0xFFD9944EL,
        secondaryColorArgb = 0xFF7A4419L,
        hairColorArgb = 0xFFFDE68AL,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 0.85f,
        defaultPosY = 0.75f,
    ),
    CAT(
        id = "cat",
        displayName = "Cat",
        hindiName = "बिल्ली",
        category = CartoonActorCategory.ANIMALS,
        actorKind = CartoonActorKind.CAT,
        primaryColorArgb = 0xFFF59E0BL,
        secondaryColorArgb = 0xFFFFF7EDL,
        hairColorArgb = 0xFFB45309L,
        defaultAnimation = CartoonAnimationType.IDLE_BREATHING,
        defaultScale = 0.76f,
        defaultPosY = 0.76f,
    ),
    COW(
        id = "cow",
        displayName = "Cow",
        hindiName = "गाय",
        category = CartoonActorCategory.ANIMALS,
        actorKind = CartoonActorKind.COW,
        primaryColorArgb = 0xFFF8FAFC,
        secondaryColorArgb = 0xFF1E293BL,
        hairColorArgb = 0xFFFDA4AFL,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.10f,
        defaultPosY = 0.71f,
    ),

    // 4 Ready-Made Animated Vehicles
    CAR(
        id = "car",
        displayName = "Car",
        hindiName = "कार",
        category = CartoonActorCategory.VEHICLES,
        actorKind = CartoonActorKind.CAR,
        primaryColorArgb = 0xFFEF4444L,
        secondaryColorArgb = 0xFF38BDF8L,
        hairColorArgb = 0xFF1E293BL,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.16f,
        defaultPosY = 0.74f,
    ),
    BIKE(
        id = "bike",
        displayName = "Bike",
        hindiName = "बाइक",
        category = CartoonActorCategory.VEHICLES,
        actorKind = CartoonActorKind.BIKE,
        primaryColorArgb = 0xFF06B6D4L,
        secondaryColorArgb = 0xFF0F172AL,
        hairColorArgb = 0xFFF59E0BL,
        defaultAnimation = CartoonAnimationType.RUN,
        defaultScale = 1.0f,
        defaultPosY = 0.75f,
    ),
    BUS(
        id = "bus",
        displayName = "Auto / Bus",
        hindiName = "बस",
        category = CartoonActorCategory.VEHICLES,
        actorKind = CartoonActorKind.BUS,
        primaryColorArgb = 0xFFF59E0BL,
        secondaryColorArgb = 0xFF10B981L,
        hairColorArgb = 0xFF38BDF8L,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.24f,
        defaultPosY = 0.72f,
    ),
    TRUCK(
        id = "truck",
        displayName = "Truck",
        hindiName = "ट्रक",
        category = CartoonActorCategory.VEHICLES,
        actorKind = CartoonActorKind.TRUCK,
        primaryColorArgb = 0xFF2563EBL,
        secondaryColorArgb = 0xFFEC4899L,
        hairColorArgb = 0xFFF5C542L,
        defaultAnimation = CartoonAnimationType.WALK_SLIDE,
        defaultScale = 1.28f,
        defaultPosY = 0.72f,
    );

    val bilingualLabel: String
        get() = "$displayName ($hindiName)"

    fun toLayerSpec(
        sceneId: String,
        startMs: Long,
        durationMs: Long,
        posX: Float,
        posY: Float = defaultPosY,
        zOrder: Int = 2,
    ): CartoonLayerSpec {
        return CartoonLayerSpec(
            layerId = "actor_${id}_${System.nanoTime()}",
            layerType = CartoonLayerType.CHARACTER,
            label = displayName,
            startMs = startMs.coerceAtLeast(0L),
            durationMs = durationMs.coerceAtLeast(1_500L),
            posX = posX.coerceIn(0.10f, 0.90f),
            posY = posY.coerceIn(0.18f, 0.86f),
            scale = defaultScale,
            zOrder = zOrder,
            actorKind = actorKind,
            personRole = personRole,
            characterStyle = characterStyle,
            hairStyle = hairStyle,
            faceStyle = faceStyle,
            outfitStyle = outfitStyle,
            skinColorArgb = skinColorArgb,
            shirtColorArgb = primaryColorArgb,
            hairColorArgb = hairColorArgb,
            pantsColorArgb = secondaryColorArgb,
            baseExpression = defaultExpression,
            attachedProps = attachedProps,
            animationType = defaultAnimation,
            audioLipSyncEnabled = !actorKind.isVehicle,
            talkingEnabled = defaultAnimation == CartoonAnimationType.TALK_MOUTH_FLAP ||
                defaultAnimation == CartoonAnimationType.POINT_EXPLAIN,
            mouthFlapEnabled = true,
            sceneId = sceneId,
        )
    }

    companion object {
        fun byCategory(category: CartoonActorCategory): List<CartoonReadyMadeActor> =
            entries.filter { it.category == category }

        fun fromId(id: String?): CartoonReadyMadeActor? =
            entries.firstOrNull { it.id == id }
    }
}
