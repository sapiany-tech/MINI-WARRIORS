package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import com.example.data.model.EquipmentDef
import com.example.data.model.EquipmentSlot
import com.example.data.model.GameCatalog
import com.example.data.model.PlayerProfile
import com.example.ui.AppScreen
import com.example.ui.i18n.tr
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange

@Composable
fun CharactersScreen(
    profile: PlayerProfile,
    onBuyOrSelectHero: (String) -> Unit,
    onUpgradeHero: (String) -> Unit,
    onBuyOrSelectSkin: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    val selectedSkin = GameCatalog.skinById(profile.selectedSkinId)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "الشخصيات والمظاهر", "Heroes & Skins"), profile, onBack)

        // Pixar-style Human Squad & Animal Companions Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .clip(RoundedCornerShape(16.dp))
        ) {
            Image(
                painter = painterResource(R.drawable.img_squad_animals_1797725052198),
                contentDescription = "Mini Warriors Squad",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.horizontalGradient(listOf(Color(0xAA0E1C36), Color.Transparent, Color(0x880E1C36))))
            )
            Text(
                tr(lang, "اختر بطلك المفضل وارتقِ به!", "Pick & Upgrade Your Hero!"),
                color = MwGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 16.dp)
            )
        }
        Spacer(Modifier.height(6.dp))

        // Skin Selector Strip
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(GameCatalog.skins, key = { it.id }) { skin ->
                val unlocked = skin.id in profile.unlockedSkinIds
                val active = profile.selectedSkinId == skin.id
                Surface(
                    onClick = { onBuyOrSelectSkin(skin.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (active) MwGold.copy(alpha = 0.22f) else MwNavyCard,
                    border = androidx.compose.foundation.BorderStroke(1.dp, if (active) MwGold else MwNavyCardBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(if (skin.trailColor != 0L) skin.trailColor else 0xFF22D3EE))
                        )
                        Text(
                            text = tr(lang, skin.nameAr, skin.nameEn) + if (!unlocked) " (${skin.price})" else "",
                            color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // 8 Heroes Grid
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 185.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.heroes, key = { it.id }) { hero ->
                val unlocked = hero.id in profile.unlockedHeroIds
                val selected = profile.selectedHeroId == hero.id
                val lvl = profile.heroLevels[hero.id] ?: 1

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(MwNavyCard)
                        .border(if (selected) 2.dp else 1.dp, if (selected) MwGold else MwNavyCardBorder, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        HeroAvatarPreview(hero = hero, skin = if (selected) selectedSkin else null, size = 56.dp)
                        Column(horizontalAlignment = Alignment.End) {
                            Text(tr(lang, hero.nameAr, hero.name), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            Text("Lv.$lvl", color = MwCyan, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(tr(lang, hero.abilityAr, hero.abilityEn), color = Color(0xFFCBD5E1), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    StatBarRow(tr(lang, "السرعة", "Speed"), hero.speed / 1.3f, MwCyan, "${(hero.speed * 100).toInt()}")
                    StatBarRow(tr(lang, "الطيران", "Jetpack"), hero.jetpackPower / 1.35f, MwOrange, "${(hero.jetpackPower * 100).toInt()}")
                    StatBarRow(tr(lang, "الصحة", "HP"), hero.maxHp / 145f, MwEmerald, "${hero.maxHp}")

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onBuyOrSelectHero(hero.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    selected -> MwEmerald
                                    unlocked -> MwCyan
                                    else -> MwGold
                                },
                                contentColor = MwNavyDeep
                            ),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("hero_${hero.id}")
                        ) {
                            if (selected) Icon(Icons.Filled.Check, null, Modifier.size(16.dp))
                            if (!unlocked) Icon(Icons.Filled.Lock, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                when {
                                    selected -> tr(lang, "مختار", "Active")
                                    unlocked -> tr(lang, "اختيار", "Select")
                                    else -> "${hero.price} MW"
                                },
                                fontSize = 12.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        if (unlocked && lvl < 10) {
                            Button(
                                onClick = { onUpgradeHero(hero.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MwOrange, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Upgrade, null, Modifier.size(16.dp))
                                Text("${120 * lvl}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeaponsScreen(
    profile: PlayerProfile,
    onBuyOrEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "الأسلحة (اختر حتى 3)", "Weapons (Equip up to 3)"), profile, onBack)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 195.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(GameCatalog.weapons, key = { it.id }) { weapon ->
                val unlocked = weapon.id in profile.unlockedWeaponIds
                val equipped = weapon.id in profile.selectedWeaponIds
                val lvl = profile.weaponLevels[weapon.id] ?: 1
                val dmgScaled = (weapon.damage * (1f + (lvl - 1) * 0.16f)).toInt()

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(MwNavyCard)
                        .border(if (equipped) 2.dp else 1.dp, if (equipped) Color(weapon.color) else MwNavyCardBorder, RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr(lang, weapon.nameAr, weapon.nameEn), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(tr(lang, weapon.descAr, weapon.descEn), color = Color(0xFFCBD5E1), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(weapon.color).copy(alpha = 0.25f))
                                .border(1.5.dp, Color(weapon.color), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("L$lvl", color = Color(weapon.color), fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                        WeaponPreview(weapon = weapon, width = 108.dp, height = 40.dp)
                    }
                    StatBarRow(tr(lang, "الضرر", "Damage"), dmgScaled / 85f, Color(weapon.color), "$dmgScaled")
                    StatBarRow(tr(lang, "السرعة", "Fire Rate"), weapon.fireRate / 5f, MwCyan, "${weapon.fireRate}/s")
                    StatBarRow(tr(lang, "المدى", "Range"), weapon.range / 750f, MwGold, "${weapon.range.toInt()}m")

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onBuyOrEquipWeapon(weapon.id) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (equipped) MwEmerald else if (unlocked) MwCyan else MwGold,
                                contentColor = MwNavyDeep
                            ),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                when {
                                    equipped -> tr(lang, "مُجهّز", "Equipped")
                                    unlocked -> tr(lang, "تجهيز", "Equip")
                                    else -> "${weapon.price} MW"
                                },
                                fontSize = 12.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        if (unlocked && lvl < 10) {
                            Button(
                                onClick = { onUpgradeWeapon(weapon.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MwOrange, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("↑${110 * lvl}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EquipmentScreen(
    profile: PlayerProfile,
    onBuyOrEquip: (String) -> Unit,
    onBuyConsumable: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    var activeSlot by remember { mutableStateOf(EquipmentSlot.JETPACK) }
    val slotItems = remember(activeSlot) { GameCatalog.equipment.filter { it.slot == activeSlot } }
    val currentEquippedId = profile.equippedBySlot[activeSlot] ?: ""
    val currentEquipped = GameCatalog.equipmentById(currentEquippedId)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "المعدات والمقارنة", "Equipment & Compare"), profile, onBack)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(EquipmentSlot.entries) { slot ->
                FilterChip(
                    selected = activeSlot == slot,
                    onClick = { activeSlot = slot },
                    label = { Text(tr(lang, slot.labelAr, slot.labelEn), fontWeight = FontWeight.Bold) },
                    modifier = Modifier.height(48.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 205.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(slotItems, key = { it.id }) { item ->
                val unlocked = item.id in profile.unlockedEquipmentIds
                val equipped = currentEquippedId == item.id
                EquipmentCard(
                    item = item,
                    equipped = currentEquipped,
                    isEquipped = equipped,
                    unlocked = unlocked,
                    lang = lang,
                    onAction = { onBuyOrEquip(item.id) }
                )
            }
        }

        // Consumables Quick Buy Strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MwNavyCard)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameCatalog.consumables.forEach { c ->
                val count = profile.consumableCounts[c.id] ?: 0
                Surface(
                    onClick = { onBuyConsumable(c.id) },
                    shape = RoundedCornerShape(12.dp),
                    color = MwNavyDeep,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(c.color).copy(alpha = 0.65f)),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tr(lang, c.nameAr, c.nameEn), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text("x$count", color = Color(c.color), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        Text("+1 (${c.price})", color = MwGold, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun EquipmentCard(
    item: EquipmentDef,
    equipped: EquipmentDef,
    isEquipped: Boolean,
    unlocked: Boolean,
    lang: com.example.data.model.AppLanguage,
    onAction: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MwNavyCard)
            .border(if (isEquipped) 2.dp else 1.dp, if (isEquipped) MwEmerald else item.rarity.color().copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(tr(lang, item.nameAr, item.nameEn), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            RarityChip(item.rarity, lang)
        }
        // Live side-by-side stat delta vs currently equipped item!
        val hpDiff = item.hpBonus - equipped.hpBonus
        val fuelDiff = (item.jetpackFuelBonus - equipped.jetpackFuelBonus).toInt()
        val spdDiff = ((item.speedBonus - equipped.speedBonus) * 100).toInt()
        val jmpDiff = ((item.jumpBonus - equipped.jumpBonus) * 100).toInt()

        if (item.hpBonus > 0 || hpDiff != 0) DeltaLine(tr(lang, "الصحة", "HP"), item.hpBonus, hpDiff)
        if (item.jetpackFuelBonus > 0 || fuelDiff != 0) DeltaLine(tr(lang, "وقود الطيران", "Fuel"), item.jetpackFuelBonus.toInt(), fuelDiff)
        if (item.speedBonus > 0 || spdDiff != 0) DeltaLine(tr(lang, "السرعة%", "Speed%"), (item.speedBonus * 100).toInt(), spdDiff)
        if (item.jumpBonus > 0 || jmpDiff != 0) DeltaLine(tr(lang, "القفز%", "Jump%"), (item.jumpBonus * 100).toInt(), jmpDiff)
        if (item.armorReduction > 0) DeltaLine(tr(lang, "الحماية%", "Armor%"), (item.armorReduction * 100).toInt(), ((item.armorReduction - equipped.armorReduction) * 100).toInt())
        if (item.grappleRange > 0) DeltaLine(tr(lang, "مدى الخطاف", "Hook"), item.grappleRange.toInt(), (item.grappleRange - equipped.grappleRange).toInt())

        Button(
            onClick = onAction,
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isEquipped) MwEmerald else if (unlocked) MwCyan else MwGold,
                contentColor = MwNavyDeep
            ),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(
                when {
                    isEquipped -> tr(lang, "مركّب حالياً", "Equipped")
                    unlocked -> tr(lang, "تركيب", "Equip")
                    else -> "${item.price} MW"
                },
                fontSize = 12.sp, fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun DeltaLine(label: String, value: Int, diff: Int) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = Color(0xFFCBD5E1), fontSize = 11.sp)
        val deltaText = when {
            diff > 0 -> " (+$diff)"
            diff < 0 -> " ($diff)"
            else -> ""
        }
        val deltaColor = when {
            diff > 0 -> MwEmerald
            diff < 0 -> Color(0xFFFF4D6D)
            else -> Color.White
        }
        Text("$value$deltaText", color = deltaColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InventoryScreen(
    profile: PlayerProfile,
    onNavigate: (AppScreen) -> Unit = {},
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "المخزون الكامل (اضغط للفتح)", "Inventory (Tap to open)"), profile, onBack)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 180.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                InvSummaryCard(
                    tr(lang, "الشخصيات المفتوحة", "Unlocked Heroes"),
                    "${profile.unlockedHeroIds.size} / ${GameCatalog.heroes.size}", MwGold
                ) { onNavigate(AppScreen.CHARACTERS) }
            }
            item {
                InvSummaryCard(
                    tr(lang, "الأسلحة المفتوحة", "Unlocked Weapons"),
                    "${profile.unlockedWeaponIds.size} / ${GameCatalog.weapons.size}", MwOrange
                ) { onNavigate(AppScreen.WEAPONS) }
            }
            item {
                InvSummaryCard(
                    tr(lang, "المعدات المفتوحة", "Unlocked Gear"),
                    "${profile.unlockedEquipmentIds.size} / ${GameCatalog.equipment.size}", MwCyan
                ) { onNavigate(AppScreen.EQUIPMENT) }
            }
            item {
                InvSummaryCard(
                    tr(lang, "المرافقون", "Companions"),
                    "${profile.unlockedCompanionIds.size} / ${GameCatalog.companions.size}", Color(0xFFF472B6)
                ) { onNavigate(AppScreen.COMPANIONS) }
            }
            items(GameCatalog.consumables, key = { it.id }) { c ->
                val count = profile.consumableCounts[c.id] ?: 0
                InvSummaryCard(tr(lang, c.nameAr, c.nameEn), "x$count", Color(c.color)) {
                    onNavigate(AppScreen.SHOP)
                }
            }
            items(EquipmentSlot.entries.toList()) { slot ->
                val eq = GameCatalog.equipmentById(profile.equippedBySlot[slot] ?: "")
                InvSummaryCard(tr(lang, slot.labelAr, slot.labelEn), tr(lang, eq.nameAr, eq.nameEn), eq.rarity.color()) {
                    onNavigate(AppScreen.EQUIPMENT)
                }
            }
        }
    }
}

@Composable
private fun InvSummaryCard(title: String, value: String, accent: Color, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MwNavyCard)
            .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(title, color = Color(0xFFCBD5E1), fontSize = 12.sp)
        Text(value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}
