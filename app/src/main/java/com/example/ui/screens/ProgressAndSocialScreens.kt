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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AchievementDef
import com.example.data.model.ChallengeCategory
import com.example.data.model.ChallengeDef
import com.example.data.model.GameCatalog
import com.example.data.model.GameMode
import com.example.data.model.PlayerProfile
import com.example.net.LanRole
import com.example.net.LanState
import com.example.ui.i18n.tr
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange

@Composable
fun ChallengesScreen(
    profile: PlayerProfile,
    progressFor: (String) -> Int,
    onClaim: (ChallengeDef) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    var category by remember { mutableStateOf<ChallengeCategory?>(null) }
    val filtered = remember(category) {
        if (category == null) GameCatalog.challenges else GameCatalog.challenges.filter { it.category == category }
    }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "التحديات (تعمل دون إنترنت)", "Challenges (Offline Ready)"), profile, onBack)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(selected = category == null, onClick = { category = null }, label = { Text(tr(lang, "الكل", "All")) }, modifier = Modifier.height(48.dp))
            }
            items(ChallengeCategory.entries) { cat ->
                FilterChip(selected = category == cat, onClick = { category = cat }, label = { Text(tr(lang, cat.labelAr, cat.labelEn)) }, modifier = Modifier.height(48.dp))
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 240.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { ch ->
                val cur = progressFor(ch.metricKey).coerceAtMost(ch.target)
                val claimed = ch.id in profile.claimedChallengeIds
                val ready = cur >= ch.target && !claimed
                ProgressRewardCard(
                    title = tr(lang, ch.titleAr, ch.titleEn),
                    badge = tr(lang, ch.category.labelAr, ch.category.labelEn),
                    current = cur,
                    target = ch.target,
                    reward = ch.rewardCoins,
                    claimed = claimed,
                    ready = ready,
                    lang = lang,
                    onClaim = { onClaim(ch) }
                )
            }
        }
    }
}

@Composable
fun AchievementsScreen(
    profile: PlayerProfile,
    progressFor: (String) -> Int,
    onClaim: (AchievementDef) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "الإنجازات", "Achievements"), profile, onBack)

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 240.dp),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(GameCatalog.achievements, key = { it.id }) { ach ->
                val cur = progressFor(ach.metricKey).coerceAtMost(ach.target)
                val claimed = ach.id in profile.claimedAchievementIds
                val ready = cur >= ach.target && !claimed
                ProgressRewardCard(
                    title = tr(lang, ach.titleAr, ach.titleEn),
                    badge = tr(lang, ach.descAr, ach.descEn),
                    current = cur,
                    target = ach.target,
                    reward = ach.rewardCoins,
                    claimed = claimed,
                    ready = ready,
                    lang = lang,
                    onClaim = { onClaim(ach) }
                )
            }
        }
    }
}

@Composable
private fun ProgressRewardCard(
    title: String,
    badge: String,
    current: Int,
    target: Int,
    reward: Int,
    claimed: Boolean,
    ready: Boolean,
    lang: com.example.data.model.AppLanguage,
    onClaim: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MwNavyCard)
            .border(1.dp, if (ready) MwGold else MwNavyCardBorder, RoundedCornerShape(16.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text(badge, color = MwCyan, fontSize = 11.sp)
        LinearProgressIndicator(
            progress = { (current.toFloat() / target.coerceAtLeast(1)).coerceIn(0f, 1f) },
            color = if (claimed || ready) MwEmerald else MwGold,
            trackColor = MwNavyDeep,
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("$current / $target", color = Color(0xFFCBD5E1), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Button(
                onClick = onClaim,
                enabled = ready,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (ready) MwGold else Color(0xFF334155),
                    contentColor = if (ready) MwNavyDeep else Color(0xFF94A3B8)
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(
                    when {
                        claimed -> tr(lang, "تم الاستلام", "Claimed")
                        ready -> tr(lang, "استلام +$reward", "Claim +$reward")
                        else -> "+$reward MW"
                    },
                    fontSize = 11.sp, fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun MultiplayerLobbyScreen(
    profile: PlayerProfile,
    lanState: LanState,
    onHost: (String, GameMode) -> Unit,
    onJoin: (String, Int) -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onEditIdentity: () -> Unit,
    onUpdateHostSettings: (String, GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onLeave: () -> Unit,
    onSendEmote: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler {
        onStopDiscovery()
        onLeave()
        onBack()
    }
    LaunchedEffect(lanState.role) {
        if (lanState.role == LanRole.NONE) {
            onStartDiscovery()
        }
    }

    var showManualJoin by remember { mutableStateOf(false) }
    var joinIp by remember(lanState.suggestedHostIp) {
        mutableStateOf(lanState.suggestedHostIp.ifBlank { "192.168.43.1" })
    }
    var joinPort by remember { mutableStateOf("24860") }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "اللعب الجماعي التلقائي (Hotspot)", "1-Tap Hotspot Multiplayer"), profile, {
            onStopDiscovery(); onLeave(); onBack()
        })

        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Identity Pill + Simple Host/Auto-Join Cards (NO IP typing required!)
            LazyColumn(
                modifier = Modifier.weight(0.49f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    // Quick editable identity card showing player's unique symbol & color
                    Surface(
                        onClick = onEditIdentity,
                        shape = RoundedCornerShape(16.dp),
                        color = MwNavyCard,
                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(profile.playerBadgeColorHex)),
                        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("lan_edit_identity_button")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(profile.playerBadgeColorHex).copy(alpha = 0.25f))
                                        .border(2.dp, Color(profile.playerBadgeColorHex), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(profile.playerBadgeSymbol, fontSize = 15.sp)
                                }
                                Column {
                                    Text(profile.nickname, color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                                    Text(
                                        tr(lang, "اسمك ورمزك في اللعب الجماعي", "Your in-game name & badge"),
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, tint = Color(profile.playerBadgeColorHex), modifier = Modifier.size(16.dp))
                                Text(tr(lang, "تعديل", "Edit"), color = Color(profile.playerBadgeColorHex), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MwNavyCard)
                            .border(1.dp, MwCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Filled.Wifi, contentDescription = null, tint = MwCyan, modifier = Modifier.size(18.dp))
                            Text(
                                tr(lang, "بدون إنترنت وبدون كتابة IP!", "Zero-IP Offline Hotspot Play!"),
                                color = MwCyan,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.sp
                            )
                        }
                        Text(
                            tr(
                                lang,
                                "1) يشغّل أحد الأصدقاء Hotspot ويضغط «إنشاء غرفة».\n2) يتصل الباقون بالشبكة ويضغطون «انضم الآن!» — يظهر تلقائياً.",
                                "1) One friend turns on Hotspot & taps Host Room.\n2) Others join the Wi-Fi & tap Join Now! — auto-detected."
                            ),
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                        if (lanState.role == LanRole.HOST) {
                            Text(
                                "${tr(lang, "الغرفة جاهزة! يظهر عنوانك تلقائياً:", "Room live! Auto-broadcasting:")} ${lanState.localIp}",
                                color = MwGold,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                if (lanState.role == LanRole.NONE) {
                    item {
                        Button(
                            onClick = { onHost(profile.selectedWorldId, lanState.selectedMode) },
                            colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("lan_host_button")
                        ) {
                            Text(tr(lang, "إنشاء غرفة (أنت المضيف 👑)", "Host Room (You're Host 👑)"), fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    // Auto-Discovered Rooms (1-TAP JOIN!)
                    if (lanState.discoveredRooms.isNotEmpty()) {
                        items(lanState.discoveredRooms, key = { "${it.hostIp}:${it.port}" }) { room ->
                            val world = GameCatalog.worldById(room.worldId)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MwNavyCard)
                                    .border(2.dp, MwEmerald, RoundedCornerShape(16.dp))
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(Color(room.hostBadgeColorHex).copy(alpha = 0.25f))
                                                .border(2.dp, Color(room.hostBadgeColorHex), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(room.hostBadgeSymbol, fontSize = 16.sp)
                                        }
                                        Column {
                                            Text(
                                                "👑 ${room.hostName}",
                                                color = Color.White,
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                "${tr(lang, world.nameAr, world.nameEn)} • ${room.hostIp}",
                                                color = MwCyan,
                                                fontSize = 11.sp
                                            )
                                        }
                                    }
                                    Text(
                                        "${room.playerCount}/${room.maxPlayers}",
                                        color = MwGold,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp
                                    )
                                }
                                Button(
                                    onClick = { onJoin(room.hostIp, room.port) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("lan_quick_join_${room.hostIp}")
                                ) {
                                    Text(
                                        tr(lang, "انضم والعب الآن!", "Join & Play Now!"),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp
                                    )
                                }
                            }
                        }
                    } else {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MwNavyCard)
                                    .border(1.dp, MwNavyCardBorder, RoundedCornerShape(16.dp))
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        color = MwCyan,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        tr(lang, "جارٍ البحث تلقائياً عن غرفة المضيف...", "Auto-scanning Hotspot for host room..."),
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                                TextButton(
                                    onClick = onStartDiscovery,
                                    modifier = Modifier.height(48.dp).testTag("lan_refresh_discovery")
                                ) {
                                    Icon(Icons.Filled.Refresh, contentDescription = null, tint = MwCyan, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr(lang, "إعادة البحث الآن", "Scan Again"), color = MwCyan, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Collapsed optional manual IP fallback ONLY for special routers
                if (lanState.role == LanRole.NONE) {
                    item {
                        TextButton(
                            onClick = { showManualJoin = !showManualJoin },
                            modifier = Modifier.height(48.dp).testTag("lan_manual_toggle")
                        ) {
                            Text(
                                text = if (showManualJoin) {
                                    tr(lang, "إخفاء الإدخال اليدوي", "Hide Manual IP")
                                } else {
                                    tr(lang, "إعدادات متقدمة (إدخال IP يدوياً)", "Advanced (Manual IP)")
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 11.sp
                            )
                        }
                        if (showManualJoin) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MwNavyCard)
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    OutlinedTextField(
                                        value = joinIp,
                                        onValueChange = { joinIp = it },
                                        label = { Text("IP") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                    OutlinedTextField(
                                        value = joinPort,
                                        onValueChange = { joinPort = it.filter(Char::isDigit).take(5) },
                                        label = { Text("Port") },
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                }
                                Button(
                                    onClick = { onJoin(joinIp, joinPort.toIntOrNull() ?: 24860) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MwCyan, contentColor = MwNavyDeep),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("lan_join_button")
                                ) {
                                    Text(tr(lang, "انضمام يدوياً", "Join Manually"), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Right: Connected players + Mode + Safe Phrases + Start Match
            Column(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(MwNavyCard)
                    .border(1.dp, MwNavyCardBorder, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "${tr(lang, "اللاعبون المتصلون", "Connected Players")} (${lanState.players.size}/${lanState.maxPlayers})",
                        color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp
                    )
                    Text("Seed #${lanState.sharedSeed}", color = MwCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                lanState.errorMessage?.let { err ->
                    Text(err, color = Color(0xFFFF4D6D), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                lanState.lastEmote?.let { (sender, phrase) ->
                    Text("$sender: $phrase", color = MwGold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                if (lanState.role == LanRole.HOST) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(GameMode.entries) { m ->
                            FilterChip(
                                selected = lanState.selectedMode == m,
                                onClick = { onUpdateHostSettings(lanState.selectedWorldId, m) },
                                label = { Text(tr(lang, m.nameAr, m.nameEn), fontSize = 11.sp) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(lanState.players, key = { it.id }) { lp ->
                        val hero = GameCatalog.heroById(lp.heroId)
                        val pColor = Color(lp.badgeColorHex)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MwNavyDeep)
                                .border(1.2.dp, pColor.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(pColor.copy(alpha = 0.25f))
                                        .border(1.8.dp, pColor, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lp.badgeSymbol, fontSize = 14.sp)
                                }
                                Text(
                                    "${if (lp.isHost) "👑 " else ""}${lp.nickname}",
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 13.sp
                                )
                            }
                            Text(
                                tr(lang, hero.nameAr, hero.name),
                                color = pColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                // Safe Quick Phrases (NO open chat)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(GameCatalog.safePhrases) { (ar, en) ->
                        val txt = tr(lang, ar, en)
                        Surface(
                            onClick = { onSendEmote(txt) },
                            shape = RoundedCornerShape(10.dp),
                            color = MwNavyDeep,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(txt, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (lanState.role == LanRole.HOST) {
                        Button(
                            onClick = onStartMatch,
                            colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                            modifier = Modifier.weight(1f).height(50.dp).testTag("lan_start_match")
                        ) {
                            Text(tr(lang, "بدء الجولة", "Start Match"), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    if (lanState.role != LanRole.NONE) {
                        Button(
                            onClick = onLeave,
                            colors = ButtonDefaults.buttonColors(containerColor = MwOrange, contentColor = Color.White),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text(tr(lang, "مغادرة", "Leave"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FriendsHubScreen(
    profile: PlayerProfile,
    onEnterPlaza: () -> Unit,
    onOpenMultiplayer: () -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "ساحة الأصدقاء — Friends Hub", "Friends Hub Plaza"), profile, onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MwNavyCard)
                .border(1.5.dp, MwCyan.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_squad_animals_1797725052198),
                    contentDescription = "Friends Hub Squad",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x990E1C36))))
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                HeroAvatarPreview(
                    hero = GameCatalog.heroById(profile.selectedHeroId),
                    skin = GameCatalog.skinById(profile.selectedSkinId),
                    size = 84.dp
                )
                GameCatalog.companionById(profile.selectedCompanionId)?.let { comp ->
                    CompanionAvatarPreview(
                        type = comp.type,
                        accentColor = Color(comp.accentColor),
                        size = 72.dp
                    )
                }
            }
            Text(
                tr(
                    lang,
                    "تجمّع مع أصدقائك محلياً في ساحة خفيفة للتدريب والقفز والطيران واستعراض الشخصيات والحيوانات والمظاهر — مع عبارات جاهزة آمنة للأطفال بدون دردشة مفتوحة.",
                    "Meet locally in a lightweight plaza to train, fly with Jetpack, show off heroes, animals & skins, and use kid-safe quick phrases (no open chat)."
                ),
                color = Color(0xFFE2E8F0), fontSize = 13.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onEnterPlaza,
                    colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                    modifier = Modifier.weight(1f).height(54.dp).testTag("enter_friends_hub")
                ) {
                    Text(tr(lang, "دخول الساحة والتدريب", "Enter Friends Hub"), fontWeight = FontWeight.ExtraBold)
                }
                Button(
                    onClick = onOpenMultiplayer,
                    colors = ButtonDefaults.buttonColors(containerColor = MwCyan, contentColor = MwNavyDeep),
                    modifier = Modifier.weight(1f).height(54.dp)
                ) {
                    Text(tr(lang, "الاتصال بالأصدقاء LAN", "Connect LAN Friends"), fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
