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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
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
    onUpdateHostSettings: (String, GameMode) -> Unit,
    onStartMatch: () -> Unit,
    onLeave: () -> Unit,
    onSendEmote: (String) -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler {
        onLeave()
        onBack()
    }
    var joinIp by remember { mutableStateOf("192.168.43.1") }
    var joinPort by remember { mutableStateOf("24860") }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "اللعب الجماعي المحلي (2–8 لاعبين)", "Local LAN Multiplayer (2–8)"), profile, {
            onLeave(); onBack()
        })

        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Hotspot guide + Host / Join controls
            LazyColumn(
                modifier = Modifier.weight(0.48f).fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MwNavyCard)
                            .border(1.dp, MwCyan.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(tr(lang, "بدون إنترنت عبر Hotspot أو Wi-Fi محلي", "Offline via Hotspot or Local Wi-Fi"), color = MwCyan, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Text(
                            tr(
                                lang,
                                "1) يفعّل أحد اللاعبين Hotspot من هاتفه.\n2) يتصل الآخرون بالشبكة.\n3) ينشئ المضيف غرفة (يلعب ويستضيف معاً) ويظهر IP للآخرين.\nملاحظة: خروج هاتف المضيف قد ينهي الجولة الحالية، ويجب اختبار 2 ثم 4 ثم 8 هواتف فعلياً.",
                                "1) One player enables Hotspot.\n2) Others join the Wi-Fi.\n3) Host creates room (plays & hosts together).\nNote: Host disconnect may end the match. Verify on 2 → 4 → 8 physical phones."
                            ),
                            color = Color(0xFFCBD5E1), fontSize = 11.sp
                        )
                        Text("IP: ${lanState.localIp}:${lanState.tcpPort}", color = MwGold, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
                    }
                }

                item {
                    Button(
                        onClick = { onHost(profile.selectedWorldId, lanState.selectedMode) },
                        colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("lan_host_button")
                    ) {
                        Text(tr(lang, "إنشاء غرفة (مضيف)", "Host Room"), fontWeight = FontWeight.ExtraBold)
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MwNavyCard)
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(tr(lang, "الانضمام يدوياً بـ IP والمنفذ", "Manual Join by IP & Port"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                            Text(tr(lang, "انضمام إلى الغرفة", "Join Room"), fontWeight = FontWeight.Bold)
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MwNavyDeep)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${lp.nickname} ${if (lp.isHost) "👑" else ""}",
                                color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp
                            )
                            Text(
                                "${tr(lang, hero.nameAr, hero.name)} • ${if (lp.team == 0) "Blue" else "Red"}",
                                color = if (lp.team == 0) MwCyan else Color(0xFFFF4D6D), fontSize = 11.sp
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
