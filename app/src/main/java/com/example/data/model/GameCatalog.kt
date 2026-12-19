package com.example.data.model

object GameCatalog {
    // 8 Original Cartoon Heroes
    val heroes: List<HeroDef> = listOf(
        HeroDef("blaze", "Blaze", "بليز", 0xFFFF595E, 0xFFFFB703, 0xFF22D3EE, 1.0f, 1.0f, 1.0f, 100, 100, "دفعة طاقة متوازنة", "Balanced Energy Surge", 0),
        HeroDef("flash", "Flash", "فلاش", 0xFFFFCA3A, 0xFF1E3A8A, 0xFF38BDF8, 1.24f, 1.08f, 1.02f, 92, 110, "سرعة ركض فائقة", "Super Sprint Agility", 300),
        HeroDef("sky", "Sky", "سكاي", 0xFF38BDF8, 0xFFF8FAFC, 0xFFFFE066, 1.05f, 1.12f, 1.26f, 94, 112, "طيران Jetpack أطول", "Extended Jetpack Lift", 420),
        HeroDef("titan", "Titan", "تايتن", 0xFF64748B, 0xFF22C55E, 0xFF67E8F9, 0.90f, 0.95f, 0.94f, 138, 95, "درع وصحة أعلى", "Heavy Shield Vitality", 550),
        HeroDef("eagle", "Eagle", "إيجل", 0xFF8B5CF6, 0xFFF59E0B, 0xFF6EE7B7, 1.10f, 1.16f, 1.15f, 100, 108, "انزلاق وقفز مزدوج سلس", "Precision Air Control", 680),
        HeroDef("nova", "Nova", "نوفا", 0xFFEC4899, 0xFF22D3EE, 0xFFFFF3B0, 1.08f, 1.06f, 1.10f, 98, 130, "طاقة أسلحة مضاعفة", "High Energy Capacitor", 820),
        HeroDef("frost", "Frost", "فروست", 0xFF06B6D4, 0xFFE0F2FE, 0xFF1D4ED8, 1.02f, 1.04f, 1.08f, 110, 115, "مقاومة التجميد والهجوم", "Cryo Guard Stability", 950),
        HeroDef("rocket", "Rocket", "روكيت", 0xFFFF6B2B, 0xFF0F172A, 0xFF22D3EE, 1.14f, 1.12f, 1.32f, 104, 120, "انطلاق نفاث صاروخي", "Turbo Rocket Thrusters", 1200)
    )

    // 7 Distinct Cartoon Worlds
    val worlds: List<WorldDef> = listOf(
        WorldDef(
            id = "green_valley", index = 0,
            nameEn = "Green Valley", nameAr = "الوادي الأخضر",
            bossNameEn = "Bramble Bot King", bossNameAr = "ملك الروبوت الأخضر",
            skyTop = 0xFF0EA5E9, skyBottom = 0xFFBAE6FD,
            mountainFar = 0xFF34D399, mountainNear = 0xFF10B981,
            groundTop = 0xFF22C55E, groundBody = 0xFF92400E,
            accentColor = 0xFFFACC15, hazardColor = 0xFFF97316,
            enemyPrimary = 0xFFEF4444, bossColor = 0xFF15803D,
            gravityScale = 1.0f, unlockPrice = 0
        ),
        WorldDef(
            id = "desert_kingdom", index = 1,
            nameEn = "Desert Kingdom", nameAr = "المملكة الصحراوية",
            bossNameEn = "Golden Dune Beetle", bossNameAr = "خنفساء الكثبان الذهبية",
            skyTop = 0xFFF59E0B, skyBottom = 0xFFFEF08A,
            mountainFar = 0xFFD97706, mountainNear = 0xFFB45309,
            groundTop = 0xFFFBBF24, groundBody = 0xFF92400E,
            accentColor = 0xFF38BDF8, hazardColor = 0xFFDC2626,
            enemyPrimary = 0xFF7C3AED, bossColor = 0xFFD97706,
            gravityScale = 1.0f, unlockPrice = 0
        ),
        WorldDef(
            id = "frozen_world", index = 2,
            nameEn = "Frozen World", nameAr = "العالم المتجمد",
            bossNameEn = "Frosty Mecha Yeti", bossNameAr = "يتي الجليد الآلي",
            skyTop = 0xFF1D4ED8, skyBottom = 0xFFCFFAFE,
            mountainFar = 0xFF60A5FA, mountainNear = 0xFF93C5FD,
            groundTop = 0xFFE0F2FE, groundBody = 0xFF0284C7,
            accentColor = 0xFF22D3EE, hazardColor = 0xFF6366F1,
            enemyPrimary = 0xFF2563EB, bossColor = 0xFF06B6D4,
            gravityScale = 0.94f, unlockPrice = 250
        ),
        WorldDef(
            id = "lost_city", index = 3,
            nameEn = "Lost City", nameAr = "المدينة المفقودة",
            bossNameEn = "Ancient Relic Guardian", bossNameAr = "حارس الآثار القديم",
            skyTop = 0xFF0F766E, skyBottom = 0xFF99F6E4,
            mountainFar = 0xFF115E59, mountainNear = 0xFF134E4A,
            groundTop = 0xFF4ADE80, groundBody = 0xFF57534E,
            accentColor = 0xFFFBBF24, hazardColor = 0xFFEC4899,
            enemyPrimary = 0xFFF59E0B, bossColor = 0xFF78716C,
            gravityScale = 1.0f, unlockPrice = 400
        ),
        WorldDef(
            id = "volcano_land", index = 4,
            nameEn = "Volcano Land", nameAr = "أرض البراكين",
            bossNameEn = "Magma Core Dragon", bossNameAr = "تنين قلب الحمم",
            skyTop = 0xFF7C2D12, skyBottom = 0xFFFB923C,
            mountainFar = 0xFF431407, mountainNear = 0xFF7F1D1D,
            groundTop = 0xFF57534E, groundBody = 0xFF292524,
            accentColor = 0xFFFB923C, hazardColor = 0xFFFF4500,
            enemyPrimary = 0xFFFF6B2B, bossColor = 0xFFDC2626,
            gravityScale = 1.02f, unlockPrice = 600
        ),
        WorldDef(
            id = "space_station", index = 5,
            nameEn = "Space Station", nameAr = "المحطة الفضائية",
            bossNameEn = "Omega Drone Prime", bossNameAr = "أوميغا درون القائد",
            skyTop = 0xFF020617, skyBottom = 0xFF1E1B4B,
            mountainFar = 0xFF312E81, mountainNear = 0xFF334155,
            groundTop = 0xFF38BDF8, groundBody = 0xFF1E293B,
            accentColor = 0xFFA855F7, hazardColor = 0xFFF43F5E,
            enemyPrimary = 0xFF22D3EE, bossColor = 0xFF8B5CF6,
            gravityScale = 0.72f, unlockPrice = 850
        ),
        WorldDef(
            id = "mystery_island", index = 6,
            nameEn = "Mystery Island", nameAr = "الجزيرة الغامضة",
            bossNameEn = "Prism Cloud Titan", bossNameAr = "عملاق الغيمة السحرية",
            skyTop = 0xFF4C1D95, skyBottom = 0xFF2DD4BF,
            mountainFar = 0xFF5B21B6, mountainNear = 0xFF0D9488,
            groundTop = 0xFF2DD4BF, groundBody = 0xFF3730A3,
            accentColor = 0xFFFFD166, hazardColor = 0xFFE879F9,
            enemyPrimary = 0xFFC084FC, bossColor = 0xFF14B8A6,
            gravityScale = 0.90f, unlockPrice = 1100
        )
    )

    // 8 Unique Cartoon Weapons
    val weapons: List<WeaponDef> = listOf(
        WeaponDef("energy_blaster", "Energy Blaster", "مسدس الطاقة", WeaponBehavior.ENERGY_BOLT, 18, 4.5f, 520f, 3, 660f, 0xFF22D3EE, "طلقات سريعة ومتوازنة", "Fast balanced energy bolts", 0),
        WeaponDef("bubble_gun", "Bubble Gun", "مدفع الفقاعات", WeaponBehavior.BUBBLE, 15, 3.8f, 440f, 3, 400f, 0xFF60A5FA, "فقاعات طافية ترتد بلطف", "Bouncy floating cartoon bubbles", 0),
        WeaponDef("laser_rifle", "Laser Rifle", "بندقية الليزر", WeaponBehavior.LASER_BEAM, 28, 3.0f, 700f, 6, 980f, 0xFFFF4D6D, "شعاع سريع يخترق الأعداء", "High-speed piercing laser pulse", 260),
        WeaponDef("freeze_gun", "Freeze Gun", "مدفع التجميد", WeaponBehavior.FREEZE_CRYSTAL, 20, 3.2f, 490f, 5, 560f, 0xFF67E8F9, "يبطئ حركة الأعداء", "Chills and slows enemies down", 380),
        WeaponDef("shock_cannon", "Shock Cannon", "مدفع الصعق", WeaponBehavior.SHOCK_ARC, 25, 2.8f, 460f, 7, 610f, 0xFFFACC15, "شرارة تقفز للأعداء القريبين", "Arcs sparks to nearby foes", 520),
        WeaponDef("paint_launcher", "Paint Launcher", "قاذف الألوان", WeaponBehavior.PAINT_SPLAT, 24, 3.6f, 470f, 5, 520f, 0xFFEC4899, "بقع ألوان واسعة وممتعة", "Wide colorful splash blast", 650),
        WeaponDef("net_launcher", "Net Launcher", "قاذف الشبكة", WeaponBehavior.NET_SNARE, 19, 2.5f, 480f, 6, 540f, 0xFF4ADE80, "يُثبت الأعداء السريعين لحظات", "Briefly snares fast/flying foes", 780),
        WeaponDef("plasma_cannon", "Plasma Cannon", "مدفع البلازما", WeaponBehavior.PLASMA_ORB, 42, 1.9f, 560f, 10, 500f, 0xFFA855F7, "كرة بلازما قوية بانفجار كرتوني", "Big plasma orb with area blast", 1050)
    )

    // Equipment across slots & rarities (Common / Rare / Epic / Legendary)
    val equipment: List<EquipmentDef> = listOf(
        // Jetpacks
        EquipmentDef("jet_basic", "Scout Jetpack", "حقيبة الكشاف", EquipmentSlot.JETPACK, Rarity.COMMON, jetpackFuelBonus = 0f, jetpackThrustBonus = 0f, price = 0),
        EquipmentDef("jet_turbo", "Turbo Wings", "أجنحة التوربو", EquipmentSlot.JETPACK, Rarity.RARE, jetpackFuelBonus = 30f, jetpackThrustBonus = 0.14f, price = 240),
        EquipmentDef("jet_nova", "Solar Thruster", "الدافع الشمسي", EquipmentSlot.JETPACK, Rarity.EPIC, jetpackFuelBonus = 60f, jetpackThrustBonus = 0.28f, price = 560),
        EquipmentDef("jet_legend", "Phoenix Pack", "حقيبة العنقاء", EquipmentSlot.JETPACK, Rarity.LEGENDARY, jetpackFuelBonus = 100f, jetpackThrustBonus = 0.42f, speedBonus = 0.08f, price = 980),
        // Armor
        EquipmentDef("armor_basic", "Light Vest", "سترة خفيفة", EquipmentSlot.ARMOR, Rarity.COMMON, hpBonus = 0, armorReduction = 0f, price = 0),
        EquipmentDef("armor_rare", "Alloy Plate", "درع السبيكة", EquipmentSlot.ARMOR, Rarity.RARE, hpBonus = 25, armorReduction = 0.12f, price = 260),
        EquipmentDef("armor_epic", "Star Guardian", "درع النجم", EquipmentSlot.ARMOR, Rarity.EPIC, hpBonus = 55, armorReduction = 0.22f, price = 600),
        EquipmentDef("armor_legend", "Titan Aegis", "درع التايتن الأسطوري", EquipmentSlot.ARMOR, Rarity.LEGENDARY, hpBonus = 90, armorReduction = 0.32f, price = 1050),
        // Helmets
        EquipmentDef("helmet_basic", "Cadet Helmet", "خوذة المتدرب", EquipmentSlot.HELMET, Rarity.COMMON, hpBonus = 0, price = 0),
        EquipmentDef("helmet_rare", "Visor Mk II", "خوذة الرؤية", EquipmentSlot.HELMET, Rarity.RARE, hpBonus = 15, jetpackFuelBonus = 15f, price = 220),
        EquipmentDef("helmet_epic", "Cyber Crown", "تاج السايبر", EquipmentSlot.HELMET, Rarity.EPIC, hpBonus = 30, armorReduction = 0.10f, price = 520),
        // Jump Boots
        EquipmentDef("boots_basic", "Runner Boots", "أحذية الجري", EquipmentSlot.BOOTS, Rarity.COMMON, speedBonus = 0f, jumpBonus = 0f, price = 0),
        EquipmentDef("boots_rare", "Spring Sneakers", "أحذية النابض", EquipmentSlot.BOOTS, Rarity.RARE, speedBonus = 0.10f, jumpBonus = 0.14f, price = 240),
        EquipmentDef("boots_epic", "Cloud Striders", "أحذية السحاب", EquipmentSlot.BOOTS, Rarity.EPIC, speedBonus = 0.18f, jumpBonus = 0.26f, price = 560),
        // Parachutes
        EquipmentDef("chute_basic", "Mini Chute", "مظلة صغيرة", EquipmentSlot.PARACHUTE, Rarity.COMMON, glideFactor = 0.55f, price = 0),
        EquipmentDef("chute_rare", "Aero Glider", "طائرة شراعية", EquipmentSlot.PARACHUTE, Rarity.RARE, glideFactor = 0.38f, speedBonus = 0.05f, price = 250),
        EquipmentDef("chute_legend", "Sky Sail", "شراع السماء الأسطوري", EquipmentSlot.PARACHUTE, Rarity.LEGENDARY, glideFactor = 0.24f, jetpackFuelBonus = 25f, price = 820),
        // Grappling Hooks
        EquipmentDef("grapple_basic", "Rope Hook", "خطاف الحبل", EquipmentSlot.GRAPPLE, Rarity.COMMON, grappleRange = 220f, price = 0),
        EquipmentDef("grapple_rare", "Magnet Hook", "خطاف المغناطيس", EquipmentSlot.GRAPPLE, Rarity.RARE, grappleRange = 300f, price = 280),
        EquipmentDef("grapple_epic", "Hyper Tether", "الخطاف الفائق", EquipmentSlot.GRAPPLE, Rarity.EPIC, grappleRange = 380f, jumpBonus = 0.08f, price = 620)
    )

    val consumables: List<ConsumableDef> = listOf(
        ConsumableDef("cons_hp", ConsumableType.HEALTH_PACK, "Health Pack", "حقيبة صحة", 50, 45, 0xFF22C55E),
        ConsumableDef("cons_energy", ConsumableType.ENERGY_CELL, "Energy Cell", "خلية طاقة", 60, 40, 0xFF38BDF8),
        ConsumableDef("cons_shield", ConsumableType.TEMP_SHIELD, "Bubble Shield", "درع فقاعي مؤقت", 6, 65, 0xFFFFB703)
    )

    // 5 Balanced Companions
    val companions: List<CompanionDef> = listOf(
        CompanionDef("robot", CompanionType.ROBOT, "Spark Bot", "روبوت سبارك", "يساعد في جذب العملات القريبة", "Magnets nearby MW Coins", 0xFF38BDF8, 0xFFFFB703, 0),
        CompanionDef("dragon", CompanionType.BABY_DRAGON, "Pip Dragon", "تنين صغير", "يساعد بهجوم ناري خفيف كل بضع ثوانٍ", "Light fireball assist on nearby foes", 0xFFFF6B2B, 0xFFFFE066, 360),
        CompanionDef("fox", CompanionType.FOX, "Koko Fox", "ثعلب كوكو", "يكشف الكنوز والصناديق السرية", "Highlights hidden treasures & chests", 0xFFF97316, 0xFFF8FAFC, 420),
        CompanionDef("bird", CompanionType.ROBO_BIRD, "Aero Bird", "طائر آلي", "يستكشف المنصات ويضيف مكافأة سرعة", "Scouts ahead with small agility boost", 0xFF22D3EE, 0xFFA855F7, 500),
        CompanionDef("turtle", CompanionType.TURTLE, "Shell Guard", "سلحفاة الدرع", "تمنح حماية فقاعية دورية", "Grants periodic bubble protection", 0xFF22C55E, 0xFFFACC15, 620)
    )

    // Skins / Appearance Palettes
    val skins: List<SkinDef> = listOf(
        SkinDef("default_skin", "Classic Suit", "الزي الكلاسيكي", 0x00000000, 0x00000000, 0xFF22D3EE, 0),
        SkinDef("gold_champion", "Golden Star", "نجم الذهب", 0xFFFFB703, 0xFFFFF3B0, 0xFFFFD166, 280),
        SkinDef("neon_pulse", "Neon Pulse", "نبض النيون", 0xFFEC4899, 0xFF22D3EE, 0xFFF472B6, 360),
        SkinDef("emerald_leaf", "Emerald Ranger", "حارس الزمرد", 0xFF10B981, 0xFFA7F3D0, 0xFF34D399, 320),
        SkinDef("cosmic_nova", "Cosmic Violet", "بنفسجي الفضاء", 0xFF7C3AED, 0xFF38BDF8, 0xFFC084FC, 480),
        SkinDef("arctic_frost", "Arctic Snow", "ثلج القطب", 0xFFE0F2FE, 0xFF0EA5E9, 0xFFBAE6FD, 350),
        SkinDef("lava_blaze", "Volcano Flare", "لهب البركان", 0xFFDC2626, 0xFFFACC15, 0xFFFB923C, 420),
        SkinDef("rainbow_hero", "Prism Champion", "بطل الطيف", 0xFF06B6D4, 0xFFFF6B2B, 0xFFFACC15, 700)
    )

    val challenges: List<ChallengeDef> = listOf(
        ChallengeDef("daily_coins", ChallengeCategory.DAILY, "جامع العملات اليومي", "Daily Coin Collector", 150, 90, "daily_coins"),
        ChallengeDef("daily_enemies", ChallengeCategory.DAILY, "حامي الوادي", "Valley Protector", 12, 100, "daily_enemies"),
        ChallengeDef("weekly_chests", ChallengeCategory.WEEKLY, "صائد الكنوز الأسبوعي", "Weekly Treasure Hunter", 10, 260, "weekly_chests"),
        ChallengeDef("weekly_wins", ChallengeCategory.WEEKLY, "بطل الأسبوع", "Weekly Champion", 5, 300, "weekly_wins"),
        ChallengeDef("exp_worlds", ChallengeCategory.EXPLORATION, "مستكشف العوالم", "World Explorer", 3, 220, "worlds_played"),
        ChallengeDef("exp_chests", ChallengeCategory.EXPLORATION, "مكتشف الصناديق", "Chest Discoverer", 15, 250, "chests"),
        ChallengeDef("skill_fly", ChallengeCategory.SKILL, "فارس السماء", "Sky Knight", 400, 180, "fly_meters"),
        ChallengeDef("skill_flawless", ChallengeCategory.SKILL, "فوز بلا خسارة روح", "Flawless Victory", 1, 240, "no_loss_win"),
        ChallengeDef("skill_boss", ChallengeCategory.SKILL, "قاهر الزعيم", "Boss Crusher", 1, 280, "bosses"),
        ChallengeDef("mp_play", ChallengeCategory.MULTIPLAYER, "لعب مع الأصدقاء", "Play With Friends", 2, 260, "mp_matches")
    )

    val achievements: List<AchievementDef> = listOf(
        AchievementDef("ach_first_win", "أول انتصار", "First Victory", "فز بأول جولة لك", "Win your first match", 1, 120, "matches_won"),
        AchievementDef("ach_coin_500", "ثري صغير", "Coin Starter", "اجمع 500 عملة MW", "Collect 500 MW Coins", 500, 150, "total_coins"),
        AchievementDef("ach_coin_2500", "ملك الكنوز", "Treasure Royalty", "اجمع 2500 عملة MW", "Collect 2500 MW Coins", 2500, 350, "total_coins"),
        AchievementDef("ach_enemies_50", "بطل القتال", "Action Hero", "أقصِ 50 عدواً كرتونياً", "Defeat 50 cartoon foes", 50, 220, "enemies"),
        AchievementDef("ach_boss_3", "صائد الزعماء", "Boss Slayer", "اهزم 3 زعماء", "Defeat 3 bosses", 3, 400, "bosses"),
        AchievementDef("ach_fly_1000", "أسطورة الطيران", "Jetpack Legend", "حلّق لمسافة 1000 متر", "Fly 1000m with Jetpack", 1000, 260, "fly_meters"),
        AchievementDef("ach_chests_20", "مستكشف أسطوري", "Relic Finder", "افتح 20 صندوق كنز", "Open 20 treasure chests", 20, 300, "chests"),
        AchievementDef("ach_flawless_3", "البطل الذي لا يُهزم", "Unstoppable", "فز 3 مرات دون خسارة روح", "Win 3 times without losing a life", 3, 380, "no_loss_win"),
        AchievementDef("ach_worlds_7", "رحالة العوالم السبعة", "Seven Worlds Traveler", "افتح أو استكشف كل العوالم", "Unlock/explore all 7 worlds", 7, 500, "worlds_unlocked"),
        AchievementDef("ach_mp_5", "روح الفريق", "Squad Spirit", "العب 5 مباريات جماعية", "Play 5 local multiplayer matches", 5, 350, "mp_matches")
    )

    // Safe kid-friendly preset phrases for Friends Hub & Multiplayer (NO open chat)
    val safePhrases: List<Pair<String, String>> = listOf(
        "أهلاً يا أبطال! 👋" to "Hi Heroes! 👋",
        "هل أنتم مستعدون؟ 🚀" to "Ready to fly? 🚀",
        "لعب رائع! ⭐" to "Great game! ⭐",
        "ساعدوني عند الزعيم! 🛡️" to "Help at the boss! 🛡️",
        "سباق سريع؟ ⚡" to "Quick sky race? ⚡",
        "أحسنتم يا فريق! 🎉" to "Awesome teamwork! 🎉"
    )

    fun heroById(id: String): HeroDef = heroes.firstOrNull { it.id == id } ?: heroes.first()
    fun worldById(id: String): WorldDef = worlds.firstOrNull { it.id == id } ?: worlds.first()
    fun weaponById(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()
    fun equipmentById(id: String): EquipmentDef = equipment.firstOrNull { it.id == id } ?: equipment.first()
    fun consumableById(id: String): ConsumableDef = consumables.firstOrNull { it.id == id } ?: consumables.first()
    fun companionById(id: String?): CompanionDef? = if (id == null) null else companions.firstOrNull { it.id == id }
    fun skinById(id: String): SkinDef = skins.firstOrNull { it.id == id } ?: skins.first()
}
