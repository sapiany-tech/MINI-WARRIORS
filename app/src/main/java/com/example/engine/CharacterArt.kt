package com.example.engine

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.example.data.model.CompanionType
import com.example.data.model.HeroDef
import com.example.data.model.SkinDef
import com.example.data.model.WeaponBehavior
import com.example.data.model.WeaponDef
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rich Pixar/cartoon-inspired illustrated anatomy renderer for:
 * - All 8 human heroes (unique skin tone, hair style, facial expressions, eyes, smile, armor, cape, jetpack & active weapon)
 * - All 5 lifelike animal companions (Fox, Baby Dragon, Falcon/Bird, Sea Turtle, Hover Robot)
 * - All 8 distinct weapon silhouettes
 */
object CharacterArt {

    private data class HumanLook(
        val skinTone: Color,
        val skinShade: Color,
        val hairColor: Color,
        val hairHighlight: Color,
        val eyeColor: Color,
        val hairStyle: Int // 0=spiky, 1=swoop, 2=ponytail, 3=buzz, 4=braids, 5=waves, 6=sleek, 7=quiff
    )

    private fun lookForHero(heroId: String): HumanLook = when (heroId) {
        "blaze" -> HumanLook(Color(0xFFF3C6A5), Color(0xFFD69A72), Color(0xFF4A2511), Color(0xFF7B4323), Color(0xFF0EA5E9), 0)
        "flash" -> HumanLook(Color(0xFFE5A97C), Color(0xFFC28154), Color(0xFF231815), Color(0xFF4A3730), Color(0xFF854D0E), 7)
        "sky" -> HumanLook(Color(0xFFF7D1BA), Color(0xFFDAA78B), Color(0xFF1E293B), Color(0xFF475569), Color(0xFF0284C7), 2)
        "titan" -> HumanLook(Color(0xFFBA7C56), Color(0xFF935A39), Color(0xFF1C1917), Color(0xFF44403C), Color(0xFF16A34A), 3)
        "eagle" -> HumanLook(Color(0xFFEFBE98), Color(0xFFCF966B), Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFF7C3AED), 1)
        "nova" -> HumanLook(Color(0xFFF8D6C3), Color(0xFFDFAD93), Color(0xFF581C87), Color(0xFFA855F7), Color(0xFFEC4899), 5)
        "frost" -> HumanLook(Color(0xFFF5D8CA), Color(0xFFD7B1A0), Color(0xFFE2E8F0), Color(0xFFFFFFFF), Color(0xFF06B6D4), 6)
        "rocket" -> HumanLook(Color(0xFFD79B71), Color(0xFFB3744C), Color(0xFF292524), Color(0xFF57534E), Color(0xFFFF6B2B), 4)
        else -> HumanLook(Color(0xFFF3C6A5), Color(0xFFD69A72), Color(0xFF3F2305), Color(0xFF6B3D12), Color(0xFF0EA5E9), 0)
    }

    fun DrawScope.drawIllustratedHuman(
        hero: HeroDef,
        skin: SkinDef?,
        x: Float,
        y: Float,
        width: Float,
        height: Float,
        facing: Float = 1f,
        time: Float = 0f,
        isRunning: Boolean = false,
        isFlying: Boolean = false,
        isHurt: Boolean = false,
        showWeapon: Boolean = false,
        weaponColor: Color = Color(0xFF22D3EE)
    ) {
        val look = lookForHero(hero.id)
        val armorPrimary = if (isHurt) Color.White else Color(if (skin != null && skin.tintPrimary != 0L) skin.tintPrimary else hero.primaryColor)
        val armorSecondary = Color(if (skin != null && skin.tintSecondary != 0L) skin.tintSecondary else hero.secondaryColor)
        val armorDark = Color(
            red = (armorPrimary.red * 0.65f).coerceIn(0f, 1f),
            green = (armorPrimary.green * 0.65f).coerceIn(0f, 1f),
            blue = (armorPrimary.blue * 0.65f).coerceIn(0f, 1f)
        )
        val visorGlow = Color(hero.visorColor)

        val cx = x + width * 0.5f
        val walkSwing = if (isRunning) sin(time * 16f) * 0.24f else 0f
        val breathe = sin(time * 3.5f) * height * 0.015f

        withTransform({
            if (facing < 0f) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(cx, y + height * 0.5f))
            }
        }) {
            val top = y + breathe
            val s = width / 46f

            // Ground shadow
            if (!isFlying) {
                drawOval(
                    color = Color(0x44000000),
                    topLeft = Offset(x + width * 0.14f, y + height - 3f * s),
                    size = Size(width * 0.72f, 6f * s)
                )
            }

            // 1. Flowing Hero Cape / Scarf behind shoulders
            val capeWave = sin(time * 7f) * 5f * s + (if (isRunning || isFlying) 8f * s else 2f * s)
            val capePath = Path().apply {
                moveTo(cx - 8f * s, top + 24f * s)
                quadraticTo(cx - 18f * s - capeWave * 0.5f, top + 38f * s, cx - 15f * s - capeWave, top + 48f * s)
                lineTo(cx - 2f * s, top + 42f * s)
                close()
            }
            drawPath(capePath, armorSecondary.copy(alpha = 0.9f))

            // 2. Twin Metallic Jetpack Thrusters behind back
            val jpLeft = cx - 16f * s
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF64748B))),
                topLeft = Offset(jpLeft, top + 24f * s),
                size = Size(12f * s, 21f * s),
                cornerRadius = CornerRadius(4f * s)
            )
            drawRoundRect(armorSecondary, Offset(jpLeft + 1f * s, top + 29f * s), Size(10f * s, 4f * s), CornerRadius(2f * s))
            if (isFlying) {
                val flameH = (16f + abs(sin(time * 28f)) * 10f) * s
                drawOval(Color(0xFFFF6B2B), Offset(jpLeft - 1f * s, top + 42f * s), Size(14f * s, flameH))
                drawOval(Color(0xFFFFF3B0), Offset(jpLeft + 3f * s, top + 42f * s), Size(6f * s, flameH * 0.65f))
                drawCircle(visorGlow.copy(alpha = 0.45f), 8f * s, Offset(jpLeft + 6f * s, top + 44f * s))
            }

            // 3. Articulated Legs + Armored Boots
            val legPivotY = top + 44f * s
            val backLegOffset = -walkSwing * 14f * s
            val frontLegOffset = walkSwing * 14f * s
            // Back leg
            drawRoundRect(armorDark, Offset(cx - 8f * s + backLegOffset, legPivotY), Size(8.5f * s, 15f * s), CornerRadius(4f * s))
            drawRoundRect(armorSecondary, Offset(cx - 9f * s + backLegOffset, legPivotY + 11f * s), Size(12f * s, 6f * s), CornerRadius(3f * s))
            // Front leg
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(armorPrimary, armorDark)),
                topLeft = Offset(cx - 1f * s + frontLegOffset, legPivotY),
                size = Size(9f * s, 15f * s),
                cornerRadius = CornerRadius(4f * s)
            )
            drawRoundRect(armorSecondary, Offset(cx - 1.5f * s + frontLegOffset, legPivotY + 11f * s), Size(13f * s, 6f * s), CornerRadius(3f * s))

            // 4. Sculpted Human Torso with Cel-Shaded Armor Vest & Belt
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(armorPrimary, armorDark)),
                topLeft = Offset(cx - 11f * s, top + 24f * s),
                size = Size(22f * s, 21f * s),
                cornerRadius = CornerRadius(8f * s)
            )
            // Metallic chest emblem plate
            drawRoundRect(Color.White.copy(alpha = 0.35f), Offset(cx - 7f * s, top + 26f * s), Size(14f * s, 6f * s), CornerRadius(3f * s))
            drawCircle(Color(0xFFFFD166), 3.6f * s, Offset(cx + 1f * s, top + 33f * s))
            drawCircle(visorGlow, 2.0f * s, Offset(cx + 1f * s, top + 33f * s))
            // Utility belt
            drawRoundRect(Color(0xFF1E293B), Offset(cx - 11f * s, top + 40f * s), Size(22f * s, 4.5f * s), CornerRadius(2f * s))
            drawRoundRect(Color(0xFFFFB703), Offset(cx - 2f * s, top + 39.5f * s), Size(6f * s, 5.5f * s), CornerRadius(1.5f * s))

            // 5. Neck & Lifelike Human Head with Soft Skin Shading
            drawRoundRect(look.skinShade, Offset(cx - 3.5f * s, top + 20f * s), Size(7f * s, 6f * s), CornerRadius(2f * s))
            // Hair Back layer (for ponytail / braids / waves)
            if (look.hairStyle == 2) {
                val tailWave = sin(time * 8f) * 3f * s
                drawOval(look.hairColor, Offset(cx - 20f * s, top + 8f * s + tailWave), Size(14f * s, 10f * s))
                drawOval(look.hairHighlight.copy(alpha = 0.6f), Offset(cx - 17f * s, top + 9f * s + tailWave), Size(7f * s, 4f * s))
            } else if (look.hairStyle == 5 || look.hairStyle == 4) {
                drawRoundRect(look.hairColor, Offset(cx - 14f * s, top + 8f * s), Size(16f * s, 17f * s), CornerRadius(6f * s))
            }
            // Face oval
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(look.skinTone, look.skinShade),
                    center = Offset(cx + 2f * s, top + 12f * s),
                    radius = 15f * s
                ),
                topLeft = Offset(cx - 11f * s, top + 2.5f * s),
                size = Size(23f * s, 21f * s)
            )
            // Ear
            drawCircle(look.skinTone, 3.3f * s, Offset(cx - 10f * s, top + 13.5f * s))

            // 6. Expressive Human Face (Eyebrows, Detailed Eyes w/ Catchlights, Blush, Nose, Cheerful Smile!)
            // Blush cheeks
            drawOval(Color(0x55FF758F), Offset(cx + 6f * s, top + 15.5f * s), Size(5f * s, 2.8f * s))
            drawOval(Color(0x44FF758F), Offset(cx - 5f * s, top + 15.5f * s), Size(4f * s, 2.5f * s))
            // Left & Right Eyes (slightly 3/4 view toward facing direction)
            drawEye(cx - 1.5f * s, top + 12.5f * s, 3.2f * s, look.eyeColor)
            drawEye(cx + 7.0f * s, top + 12.5f * s, 3.4f * s, look.eyeColor)
            // Eyebrows
            drawLine(look.hairColor, Offset(cx - 4.5f * s, top + 8.3f * s), Offset(cx + 1.5f * s, top + 7.8f * s), strokeWidth = 2.0f * s)
            drawLine(look.hairColor, Offset(cx + 4.0f * s, top + 7.8f * s), Offset(cx + 10.0f * s, top + 8.5f * s), strokeWidth = 2.0f * s)
            // Cute small nose
            drawCircle(look.skinShade.copy(alpha = 0.7f), 1.4f * s, Offset(cx + 3.8f * s, top + 15.0f * s))
            // Joyful open smile
            drawArc(
                color = Color(0xFF7F1D1D),
                startAngle = 10f, sweepAngle = 160f, useCenter = false,
                topLeft = Offset(cx + 0.2f * s, top + 15.8f * s),
                size = Size(7.2f * s, 4.4f * s),
                style = Stroke(width = 1.6f * s)
            )

            // 7. Styled Human Hair on Top + Highlight Lock
            drawHairCrown(cx, top, s, look)

            // Tiny sleek hero comms headset / visor band
            drawLine(armorSecondary, Offset(cx - 11f * s, top + 12f * s), Offset(cx - 5f * s, top + 17f * s), strokeWidth = 1.6f * s)
            drawCircle(visorGlow, 2.2f * s, Offset(cx - 10.5f * s, top + 12f * s))

            // 8. Front Arm, Shoulder Pauldron, Hand & Held Weapon!
            val armSwing = -walkSwing * 10f * s
            drawCircle(armorSecondary, 5.0f * s, Offset(cx + 2f * s, top + 27f * s))
            drawRoundRect(
                color = armorPrimary,
                topLeft = Offset(cx - 1f * s, top + 27f * s + armSwing * 0.2f),
                size = Size(16f * s, 7.2f * s),
                cornerRadius = CornerRadius(3.5f * s)
            )
            // Hand
            drawCircle(look.skinTone, 3.3f * s, Offset(cx + 15f * s, top + 30.5f * s + armSwing * 0.2f))

            if (showWeapon) {
                drawRoundRect(Color(0xFF1E293B), Offset(cx + 13f * s, top + 27.5f * s), Size(14f * s, 6.5f * s), CornerRadius(2.5f * s))
                drawRoundRect(weaponColor, Offset(cx + 19f * s, top + 28.5f * s), Size(8f * s, 3.5f * s), CornerRadius(1.5f * s))
                drawCircle(weaponColor.copy(alpha = 0.7f), 3.0f * s, Offset(cx + 27.5f * s, top + 30.2f * s))
            }
        }
    }

    private fun DrawScope.drawEye(cx: Float, cy: Float, r: Float, irisColor: Color) {
        drawOval(Color.White, Offset(cx - r, cy - r * 1.15f), Size(r * 2f, r * 2.25f))
        drawCircle(irisColor, r * 0.68f, Offset(cx + r * 0.16f, cy))
        drawCircle(Color(0xFF0F172A), r * 0.36f, Offset(cx + r * 0.22f, cy))
        drawCircle(Color.White, r * 0.26f, Offset(cx - r * 0.14f, cy - r * 0.36f))
    }

    private fun DrawScope.drawHairCrown(cx: Float, top: Float, s: Float, look: HumanLook) {
        val crown = Path().apply {
            moveTo(cx - 12f * s, top + 11f * s)
            when (look.hairStyle) {
                0, 7 -> { // Athletic spiky / quiff
                    lineTo(cx - 13f * s, top + 2f * s)
                    lineTo(cx - 6f * s, top - 2f * s)
                    lineTo(cx - 2f * s, top + 2f * s)
                    lineTo(cx + 5f * s, top - 3f * s)
                    lineTo(cx + 10f * s, top + 1f * s)
                    lineTo(cx + 13f * s, top + 7f * s)
                }
                else -> { // Smooth rounded hair swoop
                    quadraticTo(cx - 11f * s, top - 2f * s, cx + 2f * s, top - 1f * s)
                    quadraticTo(cx + 13f * s, top + 0f * s, cx + 13f * s, top + 8.5f * s)
                }
            }
            quadraticTo(cx + 2f * s, top + 5.5f * s, cx - 12f * s, top + 11f * s)
            close()
        }
        drawPath(crown, look.hairColor)
        // Soft glossy hair highlight arc
        drawOval(
            color = look.hairHighlight.copy(alpha = 0.55f),
            topLeft = Offset(cx - 6f * s, top + 1.5f * s),
            size = Size(11f * s, 3.2f * s)
        )
    }

    /**
     * Lifelike adorable animal companion renderer used BOTH on Companions screen cards AND live in-game!
     */
    fun DrawScope.drawAnimalCompanion(
        type: CompanionType,
        cx: Float,
        cy: Float,
        size: Float,
        time: Float = 0f
    ) {
        val s = size / 44f
        val bob = sin(time * 5f) * 2.5f * s

        when (type) {
            CompanionType.FOX -> {
                val tailWag = sin(time * 9f) * 5f * s
                // Fluffy bushy orange tail with cream tip
                drawOval(Color(0xFFEA580C), Offset(cx - 22f * s, cy - 2f * s + bob + tailWag * 0.4f), Size(20f * s, 12f * s))
                drawOval(Color(0xFFFFF7ED), Offset(cx - 24f * s, cy + bob + tailWag * 0.5f), Size(8f * s, 8f * s))
                // Body
                drawOval(Color(0xFFF97316), Offset(cx - 9f * s, cy + 2f * s + bob), Size(20f * s, 14f * s))
                drawOval(Color(0xFFFFF7ED), Offset(cx - 2f * s, cy + 5f * s + bob), Size(11f * s, 10f * s))
                // Pointed Fox Ears with dark tips
                val leftEar = Path().apply {
                    moveTo(cx - 3f * s, cy - 6f * s + bob); lineTo(cx - 7f * s, cy - 19f * s + bob); lineTo(cx + 3f * s, cy - 9f * s + bob); close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + 4f * s, cy - 8f * s + bob); lineTo(cx + 10f * s, cy - 20f * s + bob); lineTo(cx + 12f * s, cy - 5f * s + bob); close()
                }
                drawPath(leftEar, Color(0xFFF97316))
                drawPath(rightEar, Color(0xFFF97316))
                drawCircle(Color(0xFF1C1917), 2.1f * s, Offset(cx - 6.5f * s, cy - 17.5f * s + bob))
                drawCircle(Color(0xFF1C1917), 2.1f * s, Offset(cx + 9.5f * s, cy - 18.5f * s + bob))
                // Head + white fluffy cheeks
                drawOval(Color(0xFFF97316), Offset(cx - 5f * s, cy - 10f * s + bob), Size(20f * s, 15f * s))
                drawOval(Color(0xFFFFF7ED), Offset(cx - 4f * s, cy - 3f * s + bob), Size(19f * s, 8f * s))
                // Snout & delicate black nose
                drawCircle(Color(0xFF0F172A), 2.4f * s, Offset(cx + 15f * s, cy - 1f * s + bob))
                // Expressive eyes
                drawEye(cx + 2f * s, cy - 4.5f * s + bob, 2.5f * s, Color(0xFFD97706))
                drawEye(cx + 10f * s, cy - 4.5f * s + bob, 2.5f * s, Color(0xFFD97706))
                // Paws
                drawRoundRect(Color(0xFF1C1917), Offset(cx - 6f * s, cy + 13f * s + bob), Size(5f * s, 5f * s), CornerRadius(2f * s))
                drawRoundRect(Color(0xFF1C1917), Offset(cx + 5f * s, cy + 13f * s + bob), Size(5f * s, 5f * s), CornerRadius(2f * s))
            }

            CompanionType.BABY_DRAGON -> {
                val flap = sin(time * 14f) * 8f * s
                // Flapping scaly wings
                val wing = Path().apply {
                    moveTo(cx - 3f * s, cy - 2f * s + bob)
                    lineTo(cx - 18f * s, cy - 16f * s + bob + flap)
                    lineTo(cx - 12f * s, cy + 4f * s + bob + flap * 0.4f)
                    close()
                }
                drawPath(wing, Color(0xFF10B981))
                drawPath(wing, Color(0xFF34D399), style = Stroke(width = 1.6f * s))
                // Curved tail
                drawOval(Color(0xFF059669), Offset(cx - 20f * s, cy + 5f * s + bob), Size(16f * s, 7f * s))
                // Body & warm belly scales
                drawOval(Color(0xFF10B981), Offset(cx - 10f * s, cy - 2f * s + bob), Size(20f * s, 18f * s))
                drawOval(Color(0xFFFEF08A), Offset(cx - 2f * s, cy + 3f * s + bob), Size(10f * s, 12f * s))
                // Head & horns
                drawOval(Color(0xFF10B981), Offset(cx - 2f * s, cy - 14f * s + bob), Size(18f * s, 14f * s))
                drawCircle(Color(0xFFFFD166), 2.8f * s, Offset(cx + 1f * s, cy - 14f * s + bob))
                drawCircle(Color(0xFFFFD166), 2.8f * s, Offset(cx + 7f * s, cy - 15f * s + bob))
                // Cute dragon snout & tiny flame puff
                drawOval(Color(0xFF34D399), Offset(cx + 10f * s, cy - 9f * s + bob), Size(9f * s, 7f * s))
                drawCircle(Color(0xFFFF6B2B), (2.5f + abs(sin(time * 10f)) * 2f) * s, Offset(cx + 21f * s, cy - 5.5f * s + bob))
                drawEye(cx + 4f * s, cy - 8f * s + bob, 2.7f * s, Color(0xFF0284C7))
                drawEye(cx + 11f * s, cy - 8f * s + bob, 2.6f * s, Color(0xFF0284C7))
            }

            CompanionType.ROBO_BIRD -> {
                val flap = sin(time * 16f) * 9f * s
                // Sweeping feathered falcon wings
                val topWing = Path().apply {
                    moveTo(cx - 4f * s, cy + bob)
                    lineTo(cx - 20f * s, cy - 15f * s + bob + flap)
                    lineTo(cx - 4f * s, cy - 7f * s + bob)
                    close()
                }
                val farWing = Path().apply {
                    moveTo(cx + 3f * s, cy - 1f * s + bob)
                    lineTo(cx + 19f * s, cy - 16f * s + bob - flap * 0.7f)
                    lineTo(cx + 9f * s, cy - 5f * s + bob)
                    close()
                }
                drawPath(farWing, Color(0xFF0284C7))
                drawPath(topWing, Color(0xFF38BDF8))
                // Tail feathers
                drawOval(Color(0xFF1D4ED8), Offset(cx - 19f * s, cy + 2f * s + bob), Size(14f * s, 6f * s))
                // Sleek bird body & cream chest
                drawOval(Color(0xFF0EA5E9), Offset(cx - 9f * s, cy - 4f * s + bob), Size(20f * s, 13f * s))
                drawOval(Color(0xFFF8FAFC), Offset(cx - 1f * s, cy + bob), Size(11f * s, 9f * s))
                // Head & curved golden beak
                drawCircle(Color(0xFF0284C7), 7.5f * s, Offset(cx + 8f * s, cy - 5f * s + bob))
                val beak = Path().apply {
                    moveTo(cx + 14f * s, cy - 7f * s + bob)
                    lineTo(cx + 22f * s, cy - 3.5f * s + bob)
                    lineTo(cx + 14f * s, cy - 1.5f * s + bob)
                    close()
                }
                drawPath(beak, Color(0xFFFFB703))
                drawEye(cx + 10f * s, cy - 6.5f * s + bob, 2.3f * s, Color(0xFFFFD166))
            }

            CompanionType.TURTLE -> {
                // Flippers/legs
                drawOval(Color(0xFF4ADE80), Offset(cx - 14f * s, cy + 7f * s + bob), Size(9f * s, 6f * s))
                drawOval(Color(0xFF4ADE80), Offset(cx + 4f * s, cy + 7f * s + bob), Size(10f * s, 6f * s))
                // Hexagonal-patterned detailed dome shell
                drawArc(
                    brush = Brush.verticalGradient(listOf(Color(0xFF92400E), Color(0xFF78350F))),
                    startAngle = 180f, sweepAngle = 180f, useCenter = true,
                    topLeft = Offset(cx - 16f * s, cy - 10f * s + bob),
                    size = Size(30f * s, 26f * s)
                )
                drawArc(
                    color = Color(0xFFFACC15),
                    startAngle = 180f, sweepAngle = 180f, useCenter = false,
                    topLeft = Offset(cx - 16f * s, cy - 10f * s + bob),
                    size = Size(30f * s, 26f * s),
                    style = Stroke(width = 2.0f * s)
                )
                // Shell scute lines
                drawLine(Color(0xFFFDE68A).copy(alpha = 0.7f), Offset(cx - 1f * s, cy - 10f * s + bob), Offset(cx - 1f * s, cy + 3f * s + bob), 1.6f * s)
                drawOval(Color(0x44FDE68A), Offset(cx - 9f * s, cy - 6f * s + bob), Size(16f * s, 8f * s))
                // Happy friendly turtle head
                drawCircle(Color(0xFF22C55E), 7.5f * s, Offset(cx + 15f * s, cy + 1f * s + bob))
                drawEye(cx + 17f * s, cy - 1f * s + bob, 2.3f * s, Color(0xFF0F172A))
                drawArc(Color(0xFF14532D), 10f, 150f, false, Offset(cx + 13.5f * s, cy + 2f * s + bob), Size(6f * s, 3f * s), style = Stroke(1.3f * s))
            }

            CompanionType.ROBOT -> {
                // Hover glow beam
                drawOval(Color(0x8822D3EE), Offset(cx - 8f * s, cy + 12f * s + bob), Size(16f * s, 7f * s))
                // Antenna
                drawLine(Color(0xFF94A3B8), Offset(cx, cy - 12f * s + bob), Offset(cx, cy - 20f * s + bob), 2.2f * s)
                drawCircle(Color(0xFF22D3EE), 3.0f * s, Offset(cx, cy - 21f * s + bob))
                // Glossy metallic body
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF8FAFC), Color(0xFF94A3B8))),
                    topLeft = Offset(cx - 14f * s, cy - 12f * s + bob),
                    size = Size(28f * s, 25f * s)
                )
                // Dark glass face screen
                drawRoundRect(Color(0xFF0F172A), Offset(cx - 10f * s, cy - 6f * s + bob), Size(20f * s, 11f * s), CornerRadius(5f * s))
                // Glowing friendly curved eyes
                drawCircle(Color(0xFF22D3EE), 2.8f * s, Offset(cx - 4f * s, cy - 1f * s + bob))
                drawCircle(Color(0xFF22D3EE), 2.8f * s, Offset(cx + 4f * s, cy - 1f * s + bob))
                drawCircle(Color.White, 1.1f * s, Offset(cx - 4.7f * s, cy - 1.8f * s + bob))
                drawCircle(Color.White, 1.1f * s, Offset(cx + 3.3f * s, cy - 1.8f * s + bob))
            }
        }
    }

    fun DrawScope.drawWeaponSilhouette(weapon: WeaponDef, width: Float, height: Float) {
        val c = Color(weapon.color)
        val cy = height * 0.5f
        val bodyH = when (weapon.behavior) {
            WeaponBehavior.PLASMA_ORB, WeaponBehavior.SHOCK_ARC -> height * 0.44f
            WeaponBehavior.LASER_BEAM -> height * 0.24f
            else -> height * 0.34f
        }
        drawRoundRect(Color(0xFF334155), Offset(width * 0.14f, cy - bodyH * 0.5f), Size(width * 0.58f, bodyH), CornerRadius(6f))
        drawRoundRect(Color(0xFF1E293B), Offset(width * 0.22f, cy + bodyH * 0.3f), Size(width * 0.14f, height * 0.30f), CornerRadius(4f))
        drawRoundRect(c, Offset(width * 0.36f, cy - bodyH * 0.26f), Size(width * 0.44f, bodyH * 0.52f), CornerRadius(5f))
        drawCircle(c.copy(alpha = 0.55f), bodyH * 0.45f, Offset(width * 0.84f, cy))
    }
}
