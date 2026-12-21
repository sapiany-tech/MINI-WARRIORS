package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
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
import com.example.data.model.playerBadgeColors
import com.example.data.model.playerBadgeSymbols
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
    onSecretDevTap: () -> Unit,
    onEditIdentity: () -> Unit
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
                        Surface(
                            onClick = onEditIdentity,
                            shape = RoundedCornerShape(50.dp),
                            color = MwNavyDeep.copy(alpha = 0.92f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.6.dp,
                                Color(profile.playerBadgeColorHex)
                            ),
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .height(48.dp)
                                .testTag("menu_edit_identity_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(profile.playerBadgeSymbol, fontSize = 15.sp)
                                Text(
                                    text = profile.nickname,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = tr(lang, "تعديل الاسم والرمز", "Edit name & badge"),
                                    tint = Color(profile.playerBadgeColorHex),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                        Text(
                            text = tr(lang, world.nameAr, world.nameEn),
                            color = MwCyan,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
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

@Composable
fun PlayerIdentityDialog(
    profile: PlayerProfile,
    canDismiss: Boolean,
    onSave: (name: String, badgeSymbol: String, badgeColorHex: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = profile.language
    val keyboard = LocalSoftwareKeyboardController.current
    var name by remember {
        mutableStateOf(if (profile.hasEnteredName) profile.nickname else "")
    }
    var selectedSymbol by remember { mutableStateOf(profile.playerBadgeSymbol) }
    var selectedColor by remember { mutableLongStateOf(profile.playerBadgeColorHex) }

    val confirmAndSave = {
        keyboard?.hide()
        val finalName = name.trim().ifBlank { tr(lang, "البطل", "Hero") }
        onSave(finalName, selectedSymbol, selectedColor)
    }

    // Intercept Back press cleanly while overlay is open
    BackHandler {
        if (canDismiss) {
            keyboard?.hide()
            onDismiss()
        }
    }

    // In-window fullscreen modal overlay: avoids Android Dialog clipping in landscape on One UI / phones
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xC9070F1E))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (canDismiss) {
                        keyboard?.hide()
                        onDismiss()
                    }
                }
            )
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 680.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MwNavyCard)
                .border(2.dp, Color(selectedColor), RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
                // Header: always visible at top
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(lang, "اختر اسمك ورمزك المميز!", "Pick Your Name & Badge!"),
                        color = MwGold,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = MwNavyDeep,
                        border = androidx.compose.foundation.BorderStroke(2.dp, Color(selectedColor))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(selectedSymbol, fontSize = 17.sp)
                            Text(
                                text = name.trim().ifBlank { tr(lang, "البطل", "Hero") },
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact landscape 2-column body (scrollable if screen is tiny or keyboard is tall)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        // Left column: Name input
                        Column(
                            modifier = Modifier.weight(0.42f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr(lang, "اسمك في اللعبة", "Player Name"),
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { if (it.length <= 16) name = it },
                                placeholder = { Text(tr(lang, "مثال: أحمد", "e.g. Ali")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(onDone = { confirmAndSave() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("identity_name_input")
                            )
                            Text(
                                text = tr(lang, "يظهر فوق شخصيتك وأمام أصدقائك", "Shown above your hero & to friends"),
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp
                            )
                        }

                        // Right column: Symbol & Color rows
                        Column(
                            modifier = Modifier.weight(0.58f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr(lang, "اختر رمزك", "Choose Symbol"),
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(playerBadgeSymbols) { sym ->
                                    val active = sym == selectedSymbol
                                    Surface(
                                        onClick = { selectedSymbol = sym },
                                        shape = CircleShape,
                                        color = if (active) Color(selectedColor).copy(alpha = 0.28f) else MwNavyDeep,
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (active) 2.5.dp else 1.dp,
                                            if (active) Color(selectedColor) else MwNavyCardBorder
                                        ),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(sym, fontSize = 20.sp)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = tr(lang, "اختر لونك", "Choose Color"),
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(playerBadgeColors) { hex ->
                                    val active = hex == selectedColor
                                    Surface(
                                        onClick = { selectedColor = hex },
                                        shape = CircleShape,
                                        color = Color(hex),
                                        border = androidx.compose.foundation.BorderStroke(
                                            if (active) 3.dp else 1.dp,
                                            if (active) Color.White else Color.Transparent
                                        ),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        if (active) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "Selected",
                                                    tint = MwNavyDeep,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned Footer: ALWAYS visible on screen (even with keyboard open!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (canDismiss) {
                        TextButton(
                            onClick = {
                                keyboard?.hide()
                                onDismiss()
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(tr(lang, "إلغاء", "Cancel"), color = Color(0xFFCBD5E1), fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = confirmAndSave,
                        colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("identity_save_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = tr(lang, "تأكيد وحفظ والبدء", "Confirm & Play"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp
                        )
                    }
                }
            }
        }
}
