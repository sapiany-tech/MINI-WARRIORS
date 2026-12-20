package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.PlayerProfile
import com.example.ui.AppScreen
import com.example.ui.i18n.tr
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.MwCoral
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange
import com.example.ui.theme.MwSkyBlue
import com.example.ui.theme.MwViolet
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    lang: AppLanguage,
    onComplete: () -> Unit
) {
    var progress by remember { mutableFloatStateOf(0f) }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    LaunchedEffect(Unit) {
        val steps = 20
        for (i in 1..steps) {
            delay(55L)
            progress = i.toFloat() / steps
        }
        delay(180L)
        onComplete()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(R.drawable.img_hero_banner_1797721173757),
            contentDescription = "Mini Warriors Banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0x550E1C36), Color(0xCC0E1C36))
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "MINI WARRIORS",
                fontFamily = FredokaFontFamily,
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                color = MwGold,
                modifier = Modifier.scale(pulse)
            )
            Text(
                text = "المحاربون الصغار",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = MwCyan,
                trackColor = MwNavyCard,
                modifier = Modifier
                    .width(260.dp)
                    .height(10.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = tr(lang, "جارٍ تجهيز العوالم والمغامرة...", "Preparing worlds & adventure..."),
                color = Color(0xFFE2E8F0),
                fontSize = 13.sp
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "Developed by Abdulmajeed Al-Sabyani",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp
            )
        }
    }
}

private data class MenuTileItem(
    val screen: AppScreen?,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector,
    val accent: Color,
    val tag: String,
    val directAction: (() -> Unit)? = null
)

@Composable
fun MainMenuScreen(
    profile: PlayerProfile,
    onPlayNow: () -> Unit,
    onAdventure: () -> Unit,
    onSurvival: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    onToggleLanguage: () -> Unit,
    onSecretDevTap: () -> Unit
) {
    val lang = profile.language
    val hero = GameCatalog.heroById(profile.selectedHeroId)
    val skin = GameCatalog.skinById(profile.selectedSkinId)
    val world = GameCatalog.worldById(profile.selectedWorldId)
    var secretTaps by remember { mutableIntStateOf(0) }

    val tiles = remember(lang) {
        listOf(
            MenuTileItem(AppScreen.WORLDS, "المغامرة", "Adventure", Icons.Filled.Explore, MwEmerald, "menu_adventure", onAdventure),
            MenuTileItem(AppScreen.MULTIPLAYER, "لعب جماعي", "Multiplayer", Icons.Filled.Groups, MwCyan, "menu_multiplayer"),
            MenuTileItem(null, "البقاء", "Survival", Icons.Filled.Whatshot, MwCoral, "menu_survival", onSurvival),
            MenuTileItem(AppScreen.CHARACTERS, "الشخصيات", "Characters", Icons.Filled.Person, MwGold, "menu_characters"),
            MenuTileItem(AppScreen.WEAPONS, "الأسلحة", "Weapons", Icons.Filled.Bolt, MwOrange, "menu_weapons"),
            MenuTileItem(AppScreen.EQUIPMENT, "المعدات", "Equipment", Icons.Filled.Shield, MwSkyBlue, "menu_equipment"),
            MenuTileItem(AppScreen.INVENTORY, "المخزون", "Inventory", Icons.Filled.Backpack, Color(0xFF2DD4BF), "menu_inventory"),
            MenuTileItem(AppScreen.COMPANIONS, "المرافقون", "Companions", Icons.Filled.Pets, Color(0xFFF472B6), "menu_companions"),
            MenuTileItem(AppScreen.SHOP, "المتجر", "Shop", Icons.Filled.Storefront, MwGold, "menu_shop"),
            MenuTileItem(AppScreen.CHALLENGES, "التحديات", "Challenges", Icons.Filled.MilitaryTech, MwViolet, "menu_challenges"),
            MenuTileItem(AppScreen.ACHIEVEMENTS, "الإنجازات", "Achievements", Icons.Filled.EmojiEvents, Color(0xFFFACC15), "menu_achievements"),
            MenuTileItem(AppScreen.FRIENDS_HUB, "ساحة الأصدقاء", "Friends Hub", Icons.Filled.SportsEsports, Color(0xFF34D399), "menu_friends_hub"),
            MenuTileItem(AppScreen.SETTINGS, "الإعدادات", "Settings", Icons.Filled.Settings, Color(0xFF94A3B8), "menu_settings"),
            MenuTileItem(AppScreen.ABOUT_US, "من نحن", "About Us", Icons.Filled.Info, MwSkyBlue, "menu_about")
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Dynamic Hero Key Art Background
        Image(
            painter = painterResource(R.drawable.img_hero_banner_1797721173757),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xDD0E1C36), Color(0xA60E1C36), Color(0xDD0E1C36))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Top bar: Logo + Language + Coins/Level
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable {
                        secretTaps++
                        if (secretTaps >= 5) {
                            secretTaps = 0
                            onSecretDevTap()
                        }
                    }
                ) {
                    Text(
                        text = "MINI WARRIORS",
                        fontFamily = FredokaFontFamily,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MwGold
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "المحاربون الصغار",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onSecretDevTap,
                        shape = RoundedCornerShape(50.dp),
                        color = if (profile.unlimitedCoins) MwEmerald else MwGold,
                        modifier = Modifier.height(48.dp).testTag("menu_secret_code_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Key, contentDescription = tr(lang, "الرمز السري", "Secret Code"), tint = MwNavyDeep, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (profile.unlimitedCoins) "∞" else tr(lang, "الرمز", "Code"),
                                color = MwNavyDeep,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(50.dp),
                        color = MwNavyCard.copy(alpha = 0.9f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MwCyan.copy(alpha = 0.6f)),
                        modifier = Modifier.height(48.dp).testTag("lang_toggle_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Filled.Language, contentDescription = null, tint = MwCyan, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (lang == AppLanguage.AR) "EN" else "عربي",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    CurrencyLevelPill(profile = profile)
                }
            }

            Spacer(Modifier.height(10.dp))

            // Main Split Landscape Layout: Left Hero Spotlight + PLAY CTA | Right 14-item Menu Grid
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Spotlight & Primary PLAY Action
                Column(
                    modifier = Modifier
                        .weight(0.36f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(MwNavyCard.copy(alpha = 0.86f))
                        .border(1.5.dp, MwNavyCardBorder, RoundedCornerShape(22.dp))
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            HeroAvatarPreview(hero = hero, skin = skin, size = 86.dp)
                            GameCatalog.companionById(profile.selectedCompanionId)?.let { comp ->
                                CompanionAvatarPreview(
                                    type = comp.type,
                                    accentColor = Color(comp.accentColor),
                                    size = 54.dp
                                )
                            }
                        }
                        Text(
                            text = tr(lang, hero.nameAr, hero.name),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${profile.nickname} • ${tr(lang, world.nameAr, world.nameEn)}",
                            color = MwCyan,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onPlayNow,
                            colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("play_button")
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = tr(lang, "العب الآن", "PLAY"),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "v1.0 • Abdulmajeed Al-Sabyani",
                            color = Color(0xFF94A3B8),
                            fontSize = 10.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    secretTaps++
                                    if (secretTaps >= 5) {
                                        secretTaps = 0
                                        onSecretDevTap()
                                    }
                                }
                        )
                    }
                }

                // All 14 Interactive Menu Tiles
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    modifier = Modifier.weight(0.64f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tiles, key = { it.tag }) { item ->
                        Surface(
                            onClick = {
                                if (item.directAction != null) {
                                    item.directAction.invoke()
                                } else if (item.screen != null) {
                                    onNavigate(item.screen)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            color = MwNavyCard.copy(alpha = 0.90f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, item.accent.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .height(68.dp)
                                .testTag(item.tag)
                        ) {
                            Column(
                                modifier = Modifier.padding(6.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = tr(lang, item.labelAr, item.labelEn),
                                    tint = item.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = tr(lang, item.labelAr, item.labelEn),
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
