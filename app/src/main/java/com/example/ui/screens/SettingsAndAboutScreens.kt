package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppLanguage
import com.example.data.model.GameMode
import com.example.data.model.GraphicsQuality
import com.example.data.model.PlayerProfile
import com.example.ui.i18n.tr
import com.example.ui.theme.FacebookBlue
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.MwCoral
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwEmerald
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep
import com.example.ui.theme.MwOrange
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    profile: PlayerProfile,
    onLanguage: (AppLanguage) -> Unit,
    onNickname: (String) -> Unit,
    onLives: (Int) -> Unit,
    onGraphics: (GraphicsQuality) -> Unit,
    onAudio: (Boolean, Boolean, Float, Float) -> Unit,
    onOpenControlEditor: () -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String) -> Unit,
    onResetProgress: () -> Unit,
    onSecretDevTrigger: () -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var nick by remember(profile.nickname) { mutableStateOf(profile.nickname) }
    var backupText by remember { mutableStateOf("") }
    var devTapCount by remember { mutableIntStateOf(0) }
    var showResetConfirm by remember { mutableStateOf(false) }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = MwNavyCard,
            title = { Text(tr(lang, "تأكيد إعادة التقدم", "Reset Progress?"), color = Color.White, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    tr(lang, "سيتم مسح جميع العملات والمشتريات والتقدم المحلي والبدء من جديد.", "This will erase your local coins, unlocks, and progress."),
                    color = Color(0xFFCBD5E1)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirm = false
                        onResetProgress()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MwCoral, contentColor = Color.White)
                ) {
                    Text(tr(lang, "نعم، إعادة", "Yes, Reset"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(tr(lang, "إلغاء", "Cancel"), color = Color(0xFFCBD5E1))
                }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "الإعدادات والحفظ المحلي", "Settings & Local Save"), profile, onBack)

        LazyColumn(
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // Prominent Secret Code Card for Unlimited MW Coins & Developer Console ("010203")
            item {
                SettingsCard(tr(lang, "الرمز السري للعملات غير المحدودة", "Secret Code — Unlimited Coins")) {
                    Text(
                        if (profile.unlimitedCoins) {
                            tr(lang, "الحالة: مفعّل — لديك عملات MW غير محدودة (∞)!", "Status: Active — Unlimited MW Coins (∞) enabled!")
                        } else {
                            tr(lang, "اضغط أدناه وأدخل الرمز السري (010203) لفتح عملات MW غير المحدودة ووحدة المطور.", "Tap below and enter the secret code (010203) to unlock unlimited MW Coins & dev tools.")
                        },
                        color = if (profile.unlimitedCoins) MwEmerald else Color(0xFFCBD5E1),
                        fontSize = 12.sp,
                        fontWeight = if (profile.unlimitedCoins) FontWeight.Bold else FontWeight.Normal
                    )
                    Button(
                        onClick = onSecretDevTrigger,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (profile.unlimitedCoins) MwEmerald else MwGold,
                            contentColor = MwNavyDeep
                        ),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("settings_secret_code_button")
                    ) {
                        Icon(Icons.Filled.Key, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (profile.unlimitedCoins) tr(lang, "فتح وحدة المطور (العملات ∞ مفعّلة)", "Open Developer Console (∞ Active)")
                            else tr(lang, "إدخال الرمز السري (010203)", "Enter Secret Code (010203)"),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Language & Nickname
            item {
                SettingsCard(tr(lang, "اللغة والاسم المستعار (آمن للأطفال)", "Language & Kid-Safe Nickname")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = lang == AppLanguage.AR,
                            onClick = { onLanguage(AppLanguage.AR) },
                            label = { Text("العربية (RTL)", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.height(48.dp)
                        )
                        FilterChip(
                            selected = lang == AppLanguage.EN,
                            onClick = { onLanguage(AppLanguage.EN) },
                            label = { Text("English (LTR)", fontWeight = FontWeight.Bold) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = nick,
                            onValueChange = { nick = it.take(16) },
                            singleLine = true,
                            label = { Text(tr(lang, "الاسم المستعار", "Nickname")) },
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = { onNickname(nick) }, modifier = Modifier.height(50.dp)) {
                            Text(tr(lang, "حفظ", "Save"))
                        }
                    }
                }
            }

            // Graphics & Lives
            item {
                SettingsCard(tr(lang, "الأداء والرسومات والأرواح", "Graphics & Default Lives")) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = profile.graphicsQuality == q,
                                onClick = { onGraphics(q) },
                                label = { Text(q.name, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${tr(lang, "الأرواح الافتراضية", "Default Lives")}: ${profile.defaultLives}", color = Color.White, fontSize = 13.sp, modifier = Modifier.width(170.dp))
                        Slider(
                            value = profile.defaultLives.toFloat(),
                            onValueChange = { onLives(it.toInt()) },
                            valueRange = 1f..9f,
                            steps = 7,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Audio controls
            item {
                SettingsCard(tr(lang, "الصوت والموسيقى", "Sound & Music")) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "مؤثرات الصوت", "SFX"), color = Color.White)
                        Switch(checked = profile.sfxEnabled, onCheckedChange = { onAudio(it, profile.musicEnabled, profile.sfxVolume, profile.musicVolume) })
                    }
                    Slider(
                        value = profile.sfxVolume,
                        onValueChange = { onAudio(profile.sfxEnabled, profile.musicEnabled, it, profile.musicVolume) },
                        valueRange = 0f..1f
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(tr(lang, "الموسيقى", "Music"), color = Color.White)
                        Switch(checked = profile.musicEnabled, onCheckedChange = { onAudio(profile.sfxEnabled, it, profile.sfxVolume, profile.musicVolume) })
                    }
                    Slider(
                        value = profile.musicVolume,
                        onValueChange = { onAudio(profile.sfxEnabled, profile.musicEnabled, profile.sfxVolume, it) },
                        valueRange = 0f..1f
                    )
                }
            }

            // Customizable Touch Controls
            item {
                SettingsCard(tr(lang, "التحكم باللمس", "Touch Controls")) {
                    Button(
                        onClick = onOpenControlEditor,
                        colors = ButtonDefaults.buttonColors(containerColor = MwCyan, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("open_control_editor")
                    ) {
                        Icon(Icons.Filled.TouchApp, null)
                        Spacer(Modifier.width(8.dp))
                        Text(tr(lang, "تخصيص مواقع وحجم وشفافية الأزرار", "Customize Button Position, Size & Opacity"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Local Backup & Privacy
            item {
                SettingsCard(tr(lang, "الحفظ المحلي والنسخة الاحتياطية والخصوصية", "Local Backup & Kids Privacy")) {
                    Text(
                        tr(
                            lang,
                            "تُحفظ البيانات محلياً على هذا الهاتف فقط (لا حسابات سحابية ولا إعلانات ولا مشتريات حقيقية). التقدم لا ينتقل لهاتف آخر تلقائياً؛ استخدم النسخ الاحتياطي أدناه. ملاحظة: البيانات المحلية يمكن التلاعب بها من مستخدم متقدم دون خادم موثوق.",
                            "Data stays locally on this device (no cloud accounts, no ads, no IAP). Progress does not transfer automatically; use local backup below."
                        ),
                        color = Color(0xFFCBD5E1), fontSize = 11.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                scope.launch {
                                    val json = onExportBackup()
                                    backupText = json
                                    clipboard.setText(AnnotatedString(json))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Save, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(lang, "تصدير/نسخ", "Export"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { if (backupText.isNotBlank()) onImportBackup(backupText) },
                            colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Filled.Restore, null, Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr(lang, "استرجاع", "Restore"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = { showResetConfirm = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MwCoral, contentColor = Color.White),
                            modifier = Modifier.height(48.dp).testTag("settings_reset_button")
                        ) {
                            Text(tr(lang, "إعادة", "Reset"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    OutlinedTextField(
                        value = backupText,
                        onValueChange = { backupText = it },
                        maxLines = 2,
                        label = { Text(tr(lang, "بيانات النسخة الاحتياطية JSON", "Backup JSON")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                devTapCount++
                                if (devTapCount >= 5) {
                                    devTapCount = 0
                                    onSecretDevTrigger()
                                }
                            }
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.Security, null, tint = MwEmerald, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Mini Warriors v1.0 • Schema v${profile.schemaVersion} • Kid-Safe Offline",
                            color = Color(0xFF94A3B8), fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MwNavyCard)
            .border(1.dp, MwNavyCardBorder, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = MwGold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        content()
    }
}

@Composable
fun DeveloperConsoleScreen(
    profile: PlayerProfile,
    onToggleUnlimitedCoins: () -> Unit,
    onUnlockAll: () -> Unit,
    onTestBoss: () -> Unit,
    onTestSeed: (Long) -> Unit,
    onResetNormal: () -> Unit,
    onBack: () -> Unit
) {
    val lang = profile.language
    BackHandler(onBack = onBack)
    var seedInput by remember { mutableStateOf("777") }

    Column(modifier = Modifier.fillMaxSize().background(MwNavyDeep)) {
        ScreenTopBar(tr(lang, "وحدة المطور — Developer Console", "Developer Console"), profile, onBack)

        LazyColumn(contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MwNavyCard)
                        .border(1.5.dp, MwGold, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.Build, null, tint = MwGold)
                        Text(tr(lang, "أدوات اختبار المطور مفعّلة", "Developer Test Tools Active"), color = MwGold, fontWeight = FontWeight.ExtraBold)
                    }
                    Text(
                        tr(
                            lang,
                            "تنويه أمني صريح: الرمز (010203) محفوظ كنص String داخل التطبيق للحفاظ على الصفر الأول، لكن أي رمز داخل ملف APK قابل للاستخراج الهندسي ولا يمثّل حماية أمنية حقيقية.",
                            "Security Note: Code \"010203\" is preserved as a String to retain its leading zero, but any code embedded in an APK can be inspected and is not strong security."
                        ),
                        color = Color(0xFFCBD5E1), fontSize = 11.sp
                    )
                    Button(
                        onClick = onToggleUnlimitedCoins,
                        colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(
                            if (profile.unlimitedCoins) tr(lang, "إيقاف العملات غير المحدودة", "Disable Unlimited Coins")
                            else tr(lang, "تفعيل عملات MW غير محدودة", "Enable Unlimited MW Coins"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onUnlockAll,
                        colors = ButtonDefaults.buttonColors(containerColor = MwEmerald, contentColor = MwNavyDeep),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("dev_unlock_all")
                    ) {
                        Text(tr(lang, "فتح جميع الشخصيات والأسلحة والمعدات والمرافقين والمظاهر", "Unlock All Heroes, Weapons, Gear, Pets & Skins"), fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = onTestBoss,
                        colors = ButtonDefaults.buttonColors(containerColor = MwOrange, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(tr(lang, "اختبار معركة الزعيم مباشرة", "Launch Boss Battle Test"), fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = seedInput,
                            onValueChange = { seedInput = it.filter(Char::isDigit).take(8) },
                            label = { Text("Seed") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onTestSeed(seedInput.toLongOrNull() ?: 777L) },
                            colors = ButtonDefaults.buttonColors(containerColor = MwCyan, contentColor = MwNavyDeep),
                            modifier = Modifier.height(50.dp)
                        ) {
                            Text(tr(lang, "اختبار المرحلة", "Test Seed"), fontWeight = FontWeight.Bold)
                        }
                    }
                    Button(
                        onClick = onResetNormal,
                        colors = ButtonDefaults.buttonColors(containerColor = MwCoral, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(tr(lang, "إعادة البيانات لحالتها الطبيعية للاختبار", "Reset Save to Normal"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AboutUsScreen(
    profile: PlayerProfile,
    onBack: () -> Unit
) {
    val lang = profile.language
    val context = LocalContext.current
    val fbUrl = stringResource(R.string.facebook_url)
    val noBrowserMsg = stringResource(R.string.error_no_browser)
    var linkError by remember { mutableStateOf<String?>(null) }

    BackHandler(onBack = onBack)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF132245), MwNavyDeep))
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ScreenTopBar(tr(lang, "من نحن — About Us", "About Us — من نحن"), profile, onBack)

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(MwNavyCard.copy(alpha = 0.92f))
                            .border(1.5.dp, MwGold.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_about_emblem_1797721174881),
                            contentDescription = "Mini Warriors Developer Emblem",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(120.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(2.dp, MwCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "MINI WARRIORS",
                                fontFamily = FredokaFontFamily,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = MwGold
                            )
                            Text(
                                text = "المحاربون الصغار",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "المطور: عبدالمجيد الصبياني",
                                color = MwCyan,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Developer: Abdulmajeed Al-Sabyani",
                                color = Color(0xFFE2E8F0),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Developed by Abdulmajeed Al-Sabyani",
                                color = MwGold,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(MwNavyCard.copy(alpha = 0.90f))
                            .border(1.5.dp, FacebookBlue.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "تواصل معنا – Contact Us",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = tr(
                                lang,
                                "تعمل هذه الصفحة بالكامل دون إنترنت. الضغط على زر Facebook أدناه يفتح الصفحة الرسمية في المتصفح (يتطلب إنترنت).",
                                "This page works completely offline. Tapping the Facebook button opens the official page in your browser (requires internet)."
                            ),
                            color = Color(0xFFCBD5E1),
                            fontSize = 12.sp,
                            textAlign = TextAlign.Center
                        )

                        Button(
                            onClick = {
                                val opened = runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fbUrl)).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                    context.startActivity(intent)
                                    true
                                }.getOrDefault(false)
                                linkError = if (!opened) noBrowserMsg else null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = FacebookBlue, contentColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(54.dp)
                                .testTag("about_facebook_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "f",
                                    color = FacebookBlue,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = tr(lang, "زيارة صفحتي على Facebook", "Visit Official Facebook Page"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                        }
                        linkError?.let {
                            Text(it, color = MwCoral, fontSize = 12.sp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.CheckCircle, null, tint = MwEmerald, modifier = Modifier.size(16.dp))
                            Text(
                                text = tr(lang, "لعبة آمنة للأطفال • صفر إعلانات • صفر مشتريات حقيقية", "Kid-Safe • Zero Ads • Zero Real-Money Purchases"),
                                color = MwEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
