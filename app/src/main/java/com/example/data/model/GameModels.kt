package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class AppLanguage { AR, EN }

enum class GraphicsQuality { AUTO, LOW, MEDIUM, HIGH }

enum class Rarity(val colorHex: Long, val labelAr: String, val labelEn: String) {
    COMMON(0xFF94A3B8, "عادي", "Common"),
    RARE(0xFF38BDF8, "نادر", "Rare"),
    EPIC(0xFFA855F7, "ملحمي", "Epic"),
    LEGENDARY(0xFFFFB703, "أسطوري", "Legendary");

    fun color(): Color = Color(colorHex)
}

enum class EquipmentSlot(val labelAr: String, val labelEn: String) {
    JETPACK("حقيبة طيران", "Jetpack"),
    ARMOR("درع", "Armor"),
    HELMET("خوذة", "Helmet"),
    BOOTS("أحذية قفز", "Jump Boots"),
    PARACHUTE("مظلة", "Parachute"),
    GRAPPLE("خطاف تسلق", "Grappling Hook")
}

enum class ConsumableType(val labelAr: String, val labelEn: String) {
    HEALTH_PACK("استعادة صحة", "Health Pack"),
    ENERGY_CELL("استعادة طاقة", "Energy Cell"),
    TEMP_SHIELD("درع مؤقت", "Temp Shield")
}

enum class WeaponBehavior {
    ENERGY_BOLT,
    BUBBLE,
    LASER_BEAM,
    FREEZE_CRYSTAL,
    SHOCK_ARC,
    PAINT_SPLAT,
    NET_SNARE,
    PLASMA_ORB
}

enum class CompanionType {
    ROBOT,
    BABY_DRAGON,
    FOX,
    ROBO_BIRD,
    TURTLE
}

enum class GameMode(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val descEn: String,
    val supportsMultiplayer: Boolean = true
) {
    ADVENTURE_COOP(
        "adventure_coop", "مغامرة تعاونية", "Adventure Co-op",
        "استكشف العوالم وافتح الكنوز واهزم الزعيم", "Explore worlds, collect treasure & defeat the boss"
    ),
    FREE_FOR_ALL(
        "free_for_all", "الجميع ضد الجميع", "Free For All",
        "معركة سريعة وممتعة لجمع أعلى نقاط", "Fast cartoon arena battle for top score"
    ),
    TEAM_BATTLE(
        "team_battle", "معركة الفرق", "Team Battle",
        "فريق الأزرق ضد الفريق الأحمر", "Blue Squad vs Red Squad clash"
    ),
    SURVIVAL(
        "survival", "البقاء", "Survival",
        "موجات متصاعدة من الأعداء والمكافآت", "Escalating enemy waves with bigger rewards"
    ),
    TREASURE_HUNT(
        "treasure_hunt", "البحث عن الكنوز", "Treasure Hunt",
        "اجمع أكبر عدد من الصناديق السرية قبل انتهاء الوقت", "Find hidden chests before the timer ends"
    ),
    BOSS_BATTLE(
        "boss_battle", "معركة الزعيم", "Boss Battle",
        "واجه زعماء العوالم بمراحل قتال متعددة", "Face multi-phase world bosses solo or co-op"
    ),
    SKY_RACE(
        "sky_race", "سباق السماء", "Sky Race",
        "حلّق بـ Jetpack واعبر حلقات السرعة", "Fly with Jetpack through sky rings to the finish"
    ),
    CAPTURE_THE_FLAG(
        "capture_the_flag", "الاستيلاء على العلم", "Capture the Flag",
        "اجلب علم الخصم إلى قاعدتك", "Grab the rival flag and return it to your base"
    )
}

enum class ChallengeCategory(val labelAr: String, val labelEn: String) {
    DAILY("يومي", "Daily"),
    WEEKLY("أسبوعي", "Weekly"),
    EXPLORATION("استكشاف", "Exploration"),
    SKILL("مهارة", "Skill"),
    MULTIPLAYER("جماعي", "Multiplayer")
}

data class HeroDef(
    val id: String,
    val name: String,
    val nameAr: String,
    val primaryColor: Long,
    val secondaryColor: Long,
    val visorColor: Long,
    val speed: Float,
    val jumpPower: Float,
    val jetpackPower: Float,
    val maxHp: Int,
    val maxEnergy: Int,
    val abilityAr: String,
    val abilityEn: String,
    val price: Int
)

data class WorldDef(
    val id: String,
    val index: Int,
    val nameEn: String,
    val nameAr: String,
    val bossNameEn: String,
    val bossNameAr: String,
    val skyTop: Long,
    val skyBottom: Long,
    val mountainFar: Long,
    val mountainNear: Long,
    val groundTop: Long,
    val groundBody: Long,
    val accentColor: Long,
    val hazardColor: Long,
    val enemyPrimary: Long,
    val bossColor: Long,
    val gravityScale: Float = 1f,
    val unlockPrice: Int = 0
)

data class WeaponDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val behavior: WeaponBehavior,
    val damage: Int,
    val fireRate: Float,       // shots per second
    val range: Float,          // world units
    val energyCost: Int,
    val projectileSpeed: Float,
    val color: Long,
    val descAr: String,
    val descEn: String,
    val price: Int
)

data class EquipmentDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val slot: EquipmentSlot,
    val rarity: Rarity,
    val hpBonus: Int = 0,
    val speedBonus: Float = 0f,
    val jumpBonus: Float = 0f,
    val jetpackFuelBonus: Float = 0f,
    val jetpackThrustBonus: Float = 0f,
    val armorReduction: Float = 0f,
    val glideFactor: Float = 0f,
    val grappleRange: Float = 0f,
    val price: Int
)

data class ConsumableDef(
    val id: String,
    val type: ConsumableType,
    val nameEn: String,
    val nameAr: String,
    val power: Int,
    val price: Int,
    val color: Long
)

data class CompanionDef(
    val id: String,
    val type: CompanionType,
    val nameEn: String,
    val nameAr: String,
    val abilityAr: String,
    val abilityEn: String,
    val color: Long,
    val accentColor: Long,
    val price: Int
)

data class SkinDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val tintPrimary: Long,
    val tintSecondary: Long,
    val trailColor: Long,
    val price: Int
)

data class ChallengeDef(
    val id: String,
    val category: ChallengeCategory,
    val titleAr: String,
    val titleEn: String,
    val target: Int,
    val rewardCoins: Int,
    val metricKey: String // coins, chests, enemies, bosses, fly_meters, matches_won, no_loss_win, mp_matches, worlds_played
)

data class AchievementDef(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val target: Int,
    val rewardCoins: Int,
    val metricKey: String
)

enum class ControlButtonId {
    JOYSTICK,
    JUMP,
    FLY,
    FIRE,
    SWITCH_WEAPON,
    USE_GEAR,
    INTERACT,
    PAUSE
}

data class ControlButtonConfig(
    val xFraction: Float, // 0..1 relative to screen width
    val yFraction: Float, // 0..1 relative to screen height
    val scale: Float = 1f,
    val alpha: Float = 0.85f
)

data class PlayerStats(
    val totalCoinsEarned: Int = 0,
    val totalChestsOpened: Int = 0,
    val totalEnemiesDefeated: Int = 0,
    val totalBossesDefeated: Int = 0,
    val totalFlyMeters: Int = 0,
    val matchesWon: Int = 0,
    val flawlessWins: Int = 0,
    val multiplayerMatches: Int = 0,
    val dailyCoins: Int = 0,
    val dailyEnemies: Int = 0,
    val weeklyChests: Int = 0,
    val weeklyMatchesWon: Int = 0,
    val lastDailyKey: String = "",
    val lastWeeklyKey: String = "",
    val lastSeenTimestampMs: Long = 0L
)

data class PlayerProfile(
    val schemaVersion: Int = 2,
    val nickname: String = "Hero",
    val hasEnteredName: Boolean = false,
    val playerBadgeSymbol: String = "⭐",
    val playerBadgeColorHex: Long = 0xFF38BDF8,
    val level: Int = 1,
    val xp: Int = 0,
    val coins: Int = 350,
    val unlimitedCoins: Boolean = false,
    val defaultLives: Int = 3,
    val selectedHeroId: String = "blaze",
    val selectedWorldId: String = "green_valley",
    val selectedWeaponIds: List<String> = listOf("energy_blaster", "bubble_gun"),
    val activeWeaponIndex: Int = 0,
    val selectedSkinId: String = "default_skin",
    val selectedCompanionId: String? = "fox",
    val unlockedHeroIds: Set<String> = setOf("blaze"),
    val unlockedWorldIds: Set<String> = setOf("green_valley", "desert_kingdom"),
    val unlockedWeaponIds: Set<String> = setOf("energy_blaster", "bubble_gun"),
    val unlockedEquipmentIds: Set<String> = setOf("jet_basic", "armor_basic", "helmet_basic", "boots_basic", "chute_basic", "grapple_basic"),
    val unlockedCompanionIds: Set<String> = setOf("robot", "fox"),
    val unlockedSkinIds: Set<String> = setOf("default_skin"),
    val heroLevels: Map<String, Int> = mapOf("blaze" to 1),
    val weaponLevels: Map<String, Int> = mapOf("energy_blaster" to 1, "bubble_gun" to 1),
    val companionLevels: Map<String, Int> = mapOf("robot" to 1, "fox" to 1),
    val equippedBySlot: Map<EquipmentSlot, String> = mapOf(
        EquipmentSlot.JETPACK to "jet_basic",
        EquipmentSlot.ARMOR to "armor_basic",
        EquipmentSlot.HELMET to "helmet_basic",
        EquipmentSlot.BOOTS to "boots_basic",
        EquipmentSlot.PARACHUTE to "chute_basic",
        EquipmentSlot.GRAPPLE to "grapple_basic"
    ),
    val consumableCounts: Map<String, Int> = mapOf(
        "cons_hp" to 3,
        "cons_energy" to 3,
        "cons_shield" to 2
    ),
    val worldExplorationPercent: Map<String, Int> = mapOf("green_valley" to 10),
    val worldSecretsFound: Map<String, Int> = emptyMap(),
    val claimedChallengeIds: Set<String> = emptySet(),
    val claimedAchievementIds: Set<String> = emptySet(),
    val stats: PlayerStats = PlayerStats(),
    val language: AppLanguage = AppLanguage.AR,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.AUTO,
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.45f,
    val controlLayout: Map<ControlButtonId, ControlButtonConfig> = defaultTouchLayout(),
    val devConsoleUnlockedOnce: Boolean = false
)

fun defaultTouchLayout(): Map<ControlButtonId, ControlButtonConfig> = mapOf(
    // RIGHT SIDE: Movement Joystick + Jump + Interact
    ControlButtonId.JOYSTICK to ControlButtonConfig(0.86f, 0.72f, 1.04f, 0.88f),
    ControlButtonId.JUMP to ControlButtonConfig(0.71f, 0.77f, 0.98f, 0.88f),
    ControlButtonId.INTERACT to ControlButtonConfig(0.72f, 0.55f, 0.84f, 0.84f),
    // LEFT SIDE: 2D Jetpack Flight Joystick + Fire + Switch Weapon + Grappling Hook
    ControlButtonId.FLY to ControlButtonConfig(0.14f, 0.72f, 1.04f, 0.88f),
    ControlButtonId.FIRE to ControlButtonConfig(0.29f, 0.77f, 1.06f, 0.92f),
    ControlButtonId.SWITCH_WEAPON to ControlButtonConfig(0.28f, 0.55f, 0.86f, 0.85f),
    ControlButtonId.USE_GEAR to ControlButtonConfig(0.14f, 0.43f, 0.86f, 0.85f),
    // Pause is docked inside the top HUD bar, kept here only for editor compatibility
    ControlButtonId.PAUSE to ControlButtonConfig(0.95f, 0.10f, 0.85f, 0.92f)
)

val playerBadgeSymbols: List<String> = listOf(
    "⭐", "⚡", "👑", "🔥", "🛡️", "🦅", "🚀", "💎", "🦁", "🌙"
)

val playerBadgeColors: List<Long> = listOf(
    0xFF38BDF8, // Cyan Blue
    0xFFFF4D6D, // Coral Red
    0xFF22C55E, // Emerald Green
    0xFFFFB703, // Solar Gold
    0xFFA855F7, // Electric Violet
    0xFFFF7A18, // Blaze Orange
    0xFFF472B6, // Berry Pink
    0xFF2DD4BF  // Bright Teal
)

