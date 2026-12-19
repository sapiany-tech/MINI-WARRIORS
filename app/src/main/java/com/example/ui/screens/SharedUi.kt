package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppLanguage
import com.example.data.model.HeroDef
import com.example.data.model.PlayerProfile
import com.example.data.model.Rarity
import com.example.data.model.SkinDef
import com.example.ui.i18n.tr
import com.example.ui.theme.MwCyan
import com.example.ui.theme.MwGold
import com.example.ui.theme.MwNavyCard
import com.example.ui.theme.MwNavyCardBorder
import com.example.ui.theme.MwNavyDeep

@Composable
fun ScreenTopBar(
    title: String,
    profile: PlayerProfile,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .background(MwNavyCard, CircleShape)
                    .border(1.dp, MwNavyCardBorder, CircleShape)
                    .testTag("back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = tr(profile.language, "رجوع", "Back"),
                    tint = Color.White
                )
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )
        }
        CurrencyLevelPill(profile = profile)
    }
}

@Composable
fun CurrencyLevelPill(profile: PlayerProfile, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50.dp))
            .background(MwNavyCard.copy(alpha = 0.92f))
            .border(1.dp, MwGold.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Star, contentDescription = null, tint = MwCyan, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = "Lv.${profile.level}",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Box(modifier = Modifier.width(1.dp).height(16.dp).background(MwNavyCardBorder))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = MwGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(
                text = if (profile.unlimitedCoins) "∞" else "${profile.coins}",
                color = MwGold,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun RarityChip(rarity: Rarity, lang: AppLanguage) {
    val c = rarity.color()
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = c.copy(alpha = 0.18f),
        border = androidx.compose.foundation.BorderStroke(1.dp, c.copy(alpha = 0.65f))
    ) {
        Text(
            text = tr(lang, rarity.labelAr, rarity.labelEn),
            color = c,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun HeroAvatarPreview(
    hero: HeroDef,
    skin: SkinDef? = null,
    size: Dp = 64.dp
) {
    val primary = Color(if (skin != null && skin.tintPrimary != 0L) skin.tintPrimary else hero.primaryColor)
    val secondary = Color(if (skin != null && skin.tintSecondary != 0L) skin.tintSecondary else hero.secondaryColor)
    val visor = Color(hero.visorColor)

    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        // Soft radial glow
        drawCircle(
            brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.35f), Color.Transparent)),
            radius = w * 0.48f
        )
        // Jetpack wing hints
        drawRoundRect(secondary, Offset(w * 0.12f, h * 0.40f), Size(w * 0.18f, h * 0.34f), CornerRadius(w * 0.08f))
        drawRoundRect(secondary, Offset(w * 0.70f, h * 0.40f), Size(w * 0.18f, h * 0.34f), CornerRadius(w * 0.08f))
        // Body
        drawRoundRect(primary, Offset(w * 0.25f, h * 0.44f), Size(w * 0.50f, h * 0.42f), CornerRadius(w * 0.16f))
        // Helmet
        drawCircle(primary, w * 0.28f, Offset(w * 0.50f, h * 0.34f))
        // Glowing visor
        drawRoundRect(visor, Offset(w * 0.32f, h * 0.26f), Size(w * 0.36f, h * 0.17f), CornerRadius(w * 0.07f))
        // Star crest
        drawCircle(Color(0xFFFFD166), w * 0.06f, Offset(w * 0.50f, h * 0.11f))
    }
}

@Composable
fun StatBarRow(label: String, fraction: Float, color: Color, valueText: String) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = Color(0xFFCBD5E1), fontSize = 11.sp)
            Text(valueText, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MwNavyDeep)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(color)
            )
        }
    }
}

@Composable
fun DevPinDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Boolean
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MwNavyCard,
        title = {
            Text(
                tr(lang, "رمز وحدة المطور", "Developer Console Code"),
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr(
                        lang,
                        "أدخل الرمز السري لفتح أدوات الاختبار (يُعالج كنص String للحفاظ على الصفر الأول).",
                        "Enter code to open testing tools (handled as String to preserve leading zero)."
                    ),
                    color = Color(0xFFCBD5E1),
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = {
                        // Keep exact string characters (digits only, preserving leading zeros!)
                        pin = it.filter { ch -> ch.isDigit() }.take(8)
                        error = false
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    label = { Text(tr(lang, "الرمز", "Code")) },
                    isError = error,
                    modifier = Modifier.fillMaxWidth().testTag("dev_pin_input")
                )
                if (error) {
                    Text(
                        tr(lang, "رمز غير صحيح", "Invalid code"),
                        color = Color(0xFFFF4D6D),
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (!onSubmit(pin)) error = true },
                colors = ButtonDefaults.buttonColors(containerColor = MwGold, contentColor = MwNavyDeep),
                modifier = Modifier.testTag("dev_pin_submit")
            ) {
                Text(tr(lang, "دخول", "Enter"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr(lang, "إلغاء", "Cancel"), color = Color(0xFFCBD5E1))
            }
        }
    )
}
