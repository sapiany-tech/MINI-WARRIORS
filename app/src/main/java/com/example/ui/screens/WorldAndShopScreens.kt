package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.PlayerProfile
import com.example.ui.i18n.tr
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange

@Composable
fun WorldsAndModesScreen(
    profile: PlayerProfile,
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    onBuyOrSelectWorld: (String) -> Unit,
    onLivesChange: (Int) -> Unit,
    onLaunch: (String, GameMode) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "العوالم السبعة وأنماط اللعب", "7 Worlds & Game Modes"), profile, onBack)

        // Banner artwork + Game Mode selector chips
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(82.dp)
                .padding(horizontal = 12.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.img_worlds_collage_1797721174610),
                contentDescription = "Seven Worlds",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(Color(0xCC0E1C36), Color(0x550E1C36), Color(0xCC0E1C36))))
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(tr(lang, selectedMode.nameAr, selectedMode.nameEn), color = MwGold, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text(tr(lang, selectedMode.descAr, selectedMode.descEn), color = Color.White, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // Lives adjuster (default 3)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50.dp))
                        .background(Color(0xCC0E1C36))
                        .padding(horizontal = 6.dp)
                ) {
                    IconButton(onClick = { onLivesChange(profile.defaultLives - 1) }) {
                        Icon(Icons.Filled.Remove, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Text("♥ ${profile.defaultLives}", color = Color(0xFFFF4D6D), fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    IconButton(onClick = { onLivesChange(profile.defaultLives + 1) }) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        // All 8 Game Modes Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(GameMode.entries) { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(tr(lang, mode.nameAr, mode.nameEn), fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        // 7 Worlds Cards Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 195.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.worlds, key = { it.id }) { world ->
                val unlocked = world.id in profile.unlockedWorldIds
                val selected = profile.selectedWorldId == world.id
                val progress = (profile.worldExplorationPercent[world.id] ?: 0) / 100f

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(
                            Brush.verticalGradient(listOf(Color(world.skyTop).copy(alpha = 0.35f), MwNavyCard))
                        )
                        .border(if (selected) 2.dp else 1.dp, if (selected) MwGold else Color(world.accentColor).copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(tr(lang, world.nameAr, world.nameEn), color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    Text(
                        "${tr(lang, "الزعيم", "Boss")}: ${tr(lang, world.bossNameAr, world.bossNameEn)}",
                        color = Color(world.accentColor), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        color = Color(world.groundTop),
                        trackColor = MwNavyDeep,
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                if (unlocked) {
                                    onBuyOrSelectWorld(world.id)
                                    onLaunch(world.id, selectedMode)
                                } else {
                                    onBuyOrSelectWorld(world.id)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (unlocked) MwGold else MwCyan,
                                contentColor = MwNavyDeep
                            ),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("world_${world.id}")
                        ) {
                            if (unlocked) Icon(Icons.Filled.PlayArrow, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (unlocked) tr(lang, "انطلق", "Launch") else "${world.unlockPrice} MW",
                                fontWeight = FontWeight.Bold, fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompanionsScreen(
    profile: PlayerProfile,
    onBuyOrSelect: (String) -> Unit,
    onUpgrade: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "المرافقون والحيوانات", "Companions & Animals"), profile, onBack)

        // Lively Hero Squad & Real-Style Animal Companions Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.img_squad_animals_1797725052198),
                contentDescription = "Animal Companions",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(Color(0xAA0E1C36), Color.Transparent, Color(0x880E1C36))))
            )
            Text(
                tr(lang, "أصدقاؤك المخلصون في المغامرة!", "Your Loyal Adventure Companions!"),
                color = MwGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp)
            )
        }
        Spacer(Modifier.height(4.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 195.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(GameCatalog.companions, key = { it.id }) { comp ->
                val unlocked = comp.id in profile.unlockedCompanionIds
                val active = profile.selectedCompanionId == comp.id
                val lvl = profile.companionLevels[comp.id] ?: 1

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(MwNavyCard)
                        .border(if (active) 2.dp else 1.dp, if (active) Color(comp.color) else MwNavyCardBorder, RoundedCornerShape(18.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CompanionAvatarPreview(
                            type = comp.type,
                            accentColor = Color(comp.accentColor),
                            size = 60.dp
                        )
                        Column {
                            Text(tr(lang, comp.nameAr, comp.nameEn), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Lv.$lvl", color = Color(comp.accentColor), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Text(tr(lang, comp.abilityAr, comp.abilityEn), color = Color(0xFFCBD5E1), fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onBuyOrSelect(comp.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (active) MwEmerald else if (unlocked) MwCyan else MwGold,
                                contentColor = MwNavyDeep
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                when {
                                    active -> tr(lang, "مُرافق", "Active")
                                    unlocked -> tr(lang, "تفعيل", "Equip")
                                    else -> "${comp.price} MW"
                                },
                                fontSize = 12.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        if (unlocked && lvl < 5) {
                            Button(
                                onClick = { onUpgrade(comp.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MwOrange, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("↑${150 * lvl}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class ShopTab(val ar: String, val en: String) {
    HEROES("شخصيات", "Heroes"),
    WEAPONS("أسلحة", "Weapons"),
    GEAR("معدات", "Gear"),
    SKINS("مظاهر", "Skins"),
    COMPANIONS("مرافقون", "Pets"),
    ITEMS("أدوات", "Items")
}

@Composable
fun ShopScreen(
    profile: PlayerProfile,
    onBuyHero: (String) -> Unit,
    onBuyWeapon: (String) -> Unit,
    onBuyEquipment: (String) -> Unit,
    onBuySkin: (String) -> Unit,
    onBuyCompanion: (String) -> Unit,
    onBuyConsumable: (String) -> Unit,
    onOpenDevPin: () -> Unit = {},
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    var tab by remember { mutableStateOf(ShopTab.HEROES) }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(
            title = tr(lang, "المتجر (بلا إعلانات)", "Shop (MW Coins)"),
            profile = profile,
            onBack = onBack,
            trailingAction = {
                Surface(
                    onClick = onOpenDevPin,
                    shape = RoundedCornerShape(50.dp),
                    color = if (profile.unlimitedCoins) MwEmerald else MwGold,
                    modifier = Modifier.height(48.dp).testTag("shop_secret_code_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = tr(lang, "الرمز السري", "Secret Code"), tint = MwNavyDeep, modifier = Modifier.size(18.dp))
                        Text(
                            if (profile.unlimitedCoins) "∞" else tr(lang, "الرمز", "Code"),
                            color = MwNavyDeep,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ShopTab.entries) { t ->
                FilterChip(
                    selected = tab == t,
                    onClick = { tab = t },
                    label = { Text(tr(lang, t.ar, t.en), fontWeight = FontWeight.Bold) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 175.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            when (tab) {
                ShopTab.HEROES -> items(GameCatalog.heroes, key = { it.id }) { h ->
                    val owned = h.id in profile.unlockedHeroIds
                    ShopTile(
                        title = tr(lang, h.nameAr, h.name),
                        subtitle = tr(lang, h.abilityAr, h.abilityEn),
                        price = h.price,
                        owned = owned,
                        accent = Color(h.primaryColor),
                        lang = lang,
                        preview = { HeroAvatarPreview(hero = h, size = 56.dp) }
                    ) { onBuyHero(h.id) }
                }
                ShopTab.WEAPONS -> items(GameCatalog.weapons, key = { it.id }) { w ->
                    val owned = w.id in profile.unlockedWeaponIds
                    ShopTile(
                        title = tr(lang, w.nameAr, w.nameEn),
                        subtitle = tr(lang, w.descAr, w.descEn),
                        price = w.price,
                        owned = owned,
                        accent = Color(w.color),
                        lang = lang,
                        preview = { WeaponPreview(weapon = w, width = 94.dp, height = 38.dp) }
                    ) { onBuyWeapon(w.id) }
                }
                ShopTab.GEAR -> items(GameCatalog.equipment, key = { it.id }) { e ->
                    val owned = e.id in profile.unlockedEquipmentIds
                    ShopTile(tr(lang, e.nameAr, e.nameEn), tr(lang, e.rarity.labelAr, e.rarity.labelEn), e.price, owned, e.rarity.color(), lang) { onBuyEquipment(e.id) }
                }
                ShopTab.SKINS -> items(GameCatalog.skins, key = { it.id }) { s ->
                    val owned = s.id in profile.unlockedSkinIds
                    ShopTile(
                        title = tr(lang, s.nameAr, s.nameEn),
                        subtitle = tr(lang, "مظهر مخصص", "Hero Skin"),
                        price = s.price,
                        owned = owned,
                        accent = Color(if (s.trailColor != 0L) s.trailColor else 0xFF22D3EE),
                        lang = lang,
                        preview = { HeroAvatarPreview(hero = GameCatalog.heroById(profile.selectedHeroId), skin = s, size = 52.dp) }
                    ) { onBuySkin(s.id) }
                }
                ShopTab.COMPANIONS -> items(GameCatalog.companions, key = { it.id }) { c ->
                    val owned = c.id in profile.unlockedCompanionIds
                    ShopTile(
                        title = tr(lang, c.nameAr, c.nameEn),
                        subtitle = tr(lang, c.abilityAr, c.abilityEn),
                        price = c.price,
                        owned = owned,
                        accent = Color(c.color),
                        lang = lang,
                        preview = { CompanionAvatarPreview(type = c.type, accentColor = Color(c.accentColor), size = 56.dp) }
                    ) { onBuyCompanion(c.id) }
                }
                ShopTab.ITEMS -> items(GameCatalog.consumables, key = { it.id }) { item ->
                    val count = profile.consumableCounts[item.id] ?: 0
                    ShopTile(tr(lang, item.nameAr, item.nameEn), "x$count", item.price, false, Color(item.color), lang) { onBuyConsumable(item.id) }
                }
            }
        }
    }
}

@Composable
private fun ShopTile(
    title: String,
    subtitle: String,
    price: Int,
    owned: Boolean,
    accent: Color,
    lang: com.example.data.model.AppLanguage,
    preview: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MwNavyCard)
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        preview?.invoke()
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(subtitle, color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Button(
            onClick = onClick,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (owned) MwEmerald else MwGold,
                contentColor = MwNavyDeep
            ),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                if (owned) tr(lang, "مملوك", "Owned") else "$price MW",
                fontWeight = FontWeight.ExtraBold, fontSize = 12.sp
            )
        }
    }
}
