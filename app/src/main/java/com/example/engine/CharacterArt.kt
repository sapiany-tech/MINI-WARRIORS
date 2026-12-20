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
        weaponColor: Color = Color(0xFF22D3EE),
        leanAngle: Float = 0f,
        headLookY: Float = 0f,
        landSquash: Float = 0f,
        shootBlend: Float = 0f,
        reloadTimer: Float = 0f,
        dodgeProgress: Float = 0f,
        deathProgress: Float = 0f,
        capeWavePhase: Float = 0f,
        isJumping: Boolean = false
    ) {
        val look = lookForHero(hero.id)
        val armorPrimary = if (isHurt) Color.White else Color(if (skin != null && skin.tintPrimary != 0L) skin.tintPrimary else hero.primaryColor)
        val armorSecondary = Color(if (skin != null && skin.tintSecondary != 0L) skin.tintSecondary else hero.secondaryColor)
        val armorLight = Color(
            red = (armorPrimary.red * 1.18f + 0.08f).coerceIn(0f, 1f),
            green = (armorPrimary.green * 1.18f + 0.08f).coerceIn(0f, 1f),
            blue = (armorPrimary.blue * 1.18f + 0.08f).coerceIn(0f, 1f)
        )
        val armorDark = Color(
            red = (armorPrimary.red * 0.56f).coerceIn(0f, 1f),
            green = (armorPrimary.green * 0.56f).coerceIn(0f, 1f),
            blue = (armorPrimary.blue * 0.56f).coerceIn(0f, 1f)
        )
        val visorGlow = Color(hero.visorColor)

        val cx = x + width * 0.5f
        val pivotFootY = y + height
        val s = width / 46f

        // Articulated cycle phases
        val runPhase = time * 14.5f
        val walkSwing = when {
            isRunning -> sin(runPhase)
            isJumping -> 0.55f
            isFlying -> -0.35f + sin(time * 6f) * 0.08f
            else -> 0f
        }
        val backKneeBend = when {
            isRunning -> ((-sin(runPhase - 0.8f)).coerceAtLeast(0f)) * 18f
            isJumping -> 24f
            isFlying -> 18f
            else -> 0f
        }
        val frontKneeBend = when {
            isRunning -> ((sin(runPhase - 0.8f)).coerceAtLeast(0f)) * 18f
            isJumping -> 14f
            isFlying -> 10f
            else -> 0f
        }

        val breathe = if (deathProgress > 0f) 0f else sin(time * 3.6f) * height * 0.015f
        val squashX = 1f + landSquash * 0.55f + dodgeProgress * 0.14f
        val squashY = (1f - landSquash * 0.45f - dodgeProgress * 0.18f).coerceIn(0.65f, 1.32f)
        val bodyTiltDeg = (leanAngle * 52f) + (dodgeProgress * 22f) - (shootBlend * 3.5f) - (deathProgress * 88f)
        val alphaFade = (1f - (deathProgress - 0.55f).coerceAtLeast(0f) * 1.8f).coerceIn(0.18f, 1f)

        withTransform({
            if (facing < 0f) {
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(cx, pivotFootY))
            }
            if (deathProgress > 0f) {
                translate(left = 0f, top = deathProgress * 12f * s)
            }
            scale(scaleX = squashX, scaleY = squashY, pivot = Offset(cx, pivotFootY))
            rotate(degrees = bodyTiltDeg, pivot = Offset(cx, pivotFootY - 6f * s))
        }) {
            val top = y + breathe

            // Ground shadow
            if (!isFlying && deathProgress < 0.7f) {
                drawOval(
                    color = Color(0x4A000000).copy(alpha = 0.28f * alphaFade),
                    topLeft = Offset(x + width * 0.10f, y + height - 3f * s),
                    size = Size(width * 0.80f, 6.5f * s)
                )
            }

            // 1. Multi-point Dynamic Flowing Hero Cape behind shoulders
            val waveP = if (capeWavePhase != 0f) capeWavePhase else time * 7f
            val wind = if (isFlying || isRunning || dodgeProgress > 0f) 11f * s else 2.5f * s
            val w1 = sin(waveP) * 4.5f * s
            val w2 = sin(waveP - 1.3f) * 6.5f * s
            val capePath = Path().apply {
                moveTo(cx - 8f * s, top + 24f * s)
                cubicTo(
                    cx - 17f * s - wind * 0.5f, top + 31f * s + w1 * 0.4f,
                    cx - 21f * s - wind, top + 40f * s + w2 * 0.6f,
                    cx - 18f * s - wind * 1.1f, top + 49f * s + w2
                )
                lineTo(cx - 4f * s - wind * 0.35f, top + 46f * s + w1 * 0.5f)
                lineTo(cx - 1f * s, top + 40f * s)
                close()
            }
            drawPath(capePath, armorSecondary.copy(alpha = 0.92f * alphaFade))
            drawPath(capePath, armorLight.copy(alpha = 0.28f * alphaFade), style = Stroke(width = 1.2f * s))

            // 2. Twin Metallic Jetpack Thrusters behind back
            val jpLeft = cx - 17f * s
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFF1F5F9), Color(0xFF475569))),
                topLeft = Offset(jpLeft, top + 23f * s),
                size = Size(12.5f * s, 21f * s),
                cornerRadius = CornerRadius(4f * s),
                alpha = alphaFade
            )
            drawRoundRect(
                armorSecondary,
                Offset(jpLeft + 1f * s, top + 28f * s),
                Size(10.5f * s, 4f * s),
                CornerRadius(2f * s),
                alpha = alphaFade
            )
            if (isFlying) {
                val flameH = (18f + abs(sin(time * 32f)) * 12f) * s
                drawOval(Color(0xFFFF6B2B), Offset(jpLeft - 1f * s, top + 42f * s), Size(14.5f * s, flameH))
                drawOval(Color(0xFFFFF3B0), Offset(jpLeft + 3f * s, top + 42f * s), Size(6.5f * s, flameH * 0.68f))
                drawCircle(visorGlow.copy(alpha = 0.50f), 9f * s, Offset(jpLeft + 6f * s, top + 44f * s))
            }

            // 3. Back Arm (adds real pseudo-3D depth silhouette)
            val backArmSwing = walkSwing * 22f
            withTransform({
                rotate(degrees = backArmSwing, pivot = Offset(cx - 8f * s, top + 27f * s))
            }) {
                drawRoundRect(armorDark, Offset(cx - 10f * s, top + 26f * s), Size(6.5f * s, 11f * s), CornerRadius(3f * s), alpha = alphaFade)
                drawCircle(look.skinShade, 2.8f * s, Offset(cx - 6.8f * s, top + 38f * s), alpha = alphaFade)
            }

            // 4. Articulated Two-Segment Back Leg (Thigh + Shin + Boot)
            val hipY = top + 42f * s
            withTransform({
                rotate(degrees = -walkSwing * 26f, pivot = Offset(cx - 3.5f * s, hipY))
            }) {
                drawRoundRect(armorDark, Offset(cx - 7.5f * s, hipY), Size(8f * s, 9.5f * s), CornerRadius(3.5f * s), alpha = alphaFade)
                withTransform({
                    rotate(degrees = backKneeBend, pivot = Offset(cx - 3.5f * s, hipY + 8.5f * s))
                }) {
                    drawRoundRect(armorDark, Offset(cx - 7.2f * s, hipY + 8f * s), Size(7.4f * s, 8.5f * s), CornerRadius(3f * s), alpha = alphaFade)
                    drawRoundRect(armorSecondary, Offset(cx - 8f * s, hipY + 13.5f * s), Size(11.5f * s, 5.2f * s), CornerRadius(2.5f * s), alpha = alphaFade)
                }
            }

            // 5. Articulated Two-Segment Front Leg (Thigh + Shin + Armored Boot)
            withTransform({
                rotate(degrees = walkSwing * 28f, pivot = Offset(cx + 2.5f * s, hipY))
            }) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(armorLight, armorPrimary, armorDark)),
                    topLeft = Offset(cx - 1.5f * s, hipY),
                    size = Size(8.5f * s, 9.5f * s),
                    cornerRadius = CornerRadius(3.8f * s),
                    alpha = alphaFade
                )
                withTransform({
                    rotate(degrees = frontKneeBend, pivot = Offset(cx + 2.5f * s, hipY + 8.5f * s))
                }) {
                    drawRoundRect(armorPrimary, Offset(cx - 1.2f * s, hipY + 8f * s), Size(8f * s, 8.5f * s), CornerRadius(3.2f * s), alpha = alphaFade)
                    // Knee pad rim highlight
                    drawCircle(armorLight, 2.2f * s, Offset(cx + 5.2f * s, hipY + 9.2f * s), alpha = alphaFade)
                    drawRoundRect(armorSecondary, Offset(cx - 1.6f * s, hipY + 13.5f * s), Size(12.8f * s, 5.4f * s), CornerRadius(2.6f * s), alpha = alphaFade)
                }
            }

            // 6. Sculpted Human Torso with Cel-Shaded Armor Vest, Rim Highlight & Belt
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(armorLight, armorPrimary, armorDark),
                    start = Offset(cx - 10f * s, top + 24f * s),
                    end = Offset(cx + 12f * s, top + 45f * s)
                ),
                topLeft = Offset(cx - 11f * s, top + 24f * s),
                size = Size(22f * s, 21f * s),
                cornerRadius = CornerRadius(8f * s),
                alpha = alphaFade
            )
            // Rim light along front chest edge
            drawLine(
                color = Color.White.copy(alpha = 0.45f * alphaFade),
                start = Offset(cx + 9.5f * s, top + 27f * s),
                end = Offset(cx + 9.5f * s, top + 39f * s),
                strokeWidth = 1.6f * s
            )
            drawRoundRect(Color.White.copy(alpha = 0.30f * alphaFade), Offset(cx - 7f * s, top + 26f * s), Size(14f * s, 5.5f * s), CornerRadius(3f * s))
            drawCircle(Color(0xFFFFD166), 3.6f * s, Offset(cx + 1.5f * s, top + 33f * s), alpha = alphaFade)
            drawCircle(visorGlow, 2.0f * s, Offset(cx + 1.5f * s, top + 33f * s), alpha = alphaFade)
            // Utility belt
            drawRoundRect(Color(0xFF1E293B), Offset(cx - 11f * s, top + 40f * s), Size(22f * s, 4.5f * s), CornerRadius(2f * s), alpha = alphaFade)
            drawRoundRect(Color(0xFFFFB703), Offset(cx - 2f * s, top + 39.5f * s), Size(6f * s, 5.5f * s), CornerRadius(1.5f * s), alpha = alphaFade)

            // 7. Neck & Lifelike Head with Dynamic Head Tracking / Look Tilt
            drawRoundRect(look.skinShade, Offset(cx - 3.5f * s, top + 20f * s), Size(7f * s, 6f * s), CornerRadius(2f * s), alpha = alphaFade)
            val headTiltDeg = (headLookY * 22f) + (if (isHurt) -14f else 0f)
            withTransform({
                rotate(degrees = headTiltDeg, pivot = Offset(cx, top + 20f * s))
            }) {
                // Hair Back layer (for ponytail / braids / waves)
                if (look.hairStyle == 2) {
                    val tailWave = sin(waveP * 1.15f) * 3.5f * s
                    drawOval(look.hairColor, Offset(cx - 21f * s, top + 8f * s + tailWave), Size(15f * s, 10f * s), alpha = alphaFade)
                    drawOval(look.hairHighlight.copy(alpha = 0.6f * alphaFade), Offset(cx - 18f * s, top + 9f * s + tailWave), Size(7f * s, 4f * s))
                } else if (look.hairStyle == 5 || look.hairStyle == 4) {
                    drawRoundRect(look.hairColor, Offset(cx - 14f * s, top + 8f * s), Size(16f * s, 17f * s), CornerRadius(6f * s), alpha = alphaFade)
                }
                // Face oval with soft warm shading
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(look.skinTone, look.skinShade),
                        center = Offset(cx + 2.5f * s, top + 12f * s),
                        radius = 15.5f * s
                    ),
                    topLeft = Offset(cx - 11f * s, top + 2.5f * s),
                    size = Size(23f * s, 21f * s),
                    alpha = alphaFade
                )
                drawCircle(look.skinTone, 3.3f * s, Offset(cx - 10f * s, top + 13.5f * s), alpha = alphaFade)

                // Expressive Face
                drawOval(Color(0x55FF758F), Offset(cx + 6f * s, top + 15.5f * s), Size(5f * s, 2.8f * s), alpha = alphaFade)
                drawOval(Color(0x44FF758F), Offset(cx - 5f * s, top + 15.5f * s), Size(4f * s, 2.5f * s), alpha = alphaFade)
                if (deathProgress > 0.35f) {
                    // Closed faint eyes on defeat
                    drawLine(Color(0xFF1E293B), Offset(cx - 4f * s, top + 12.5f * s), Offset(cx + 1f * s, top + 12.5f * s), 1.8f * s)
                    drawLine(Color(0xFF1E293B), Offset(cx + 4.5f * s, top + 12.5f * s), Offset(cx + 9.5f * s, top + 12.5f * s), 1.8f * s)
                } else {
                    drawEye(cx - 1.5f * s, top + 12.5f * s, 3.2f * s, look.eyeColor)
                    drawEye(cx + 7.0f * s, top + 12.5f * s, 3.4f * s, look.eyeColor)
                }
                val browDip = if (shootBlend > 0.2f || isHurt) 1.6f * s else 0f
                drawLine(look.hairColor, Offset(cx - 4.5f * s, top + 8.3f * s), Offset(cx + 1.5f * s, top + 7.8f * s + browDip), strokeWidth = 2.0f * s)
                drawLine(look.hairColor, Offset(cx + 4.0f * s, top + 7.8f * s + browDip), Offset(cx + 10.0f * s, top + 8.5f * s), strokeWidth = 2.0f * s)
                drawCircle(look.skinShade.copy(alpha = 0.7f * alphaFade), 1.4f * s, Offset(cx + 3.8f * s, top + 15.0f * s))
                if (isHurt || deathProgress > 0.35f) {
                    drawOval(Color(0xFF7F1D1D), Offset(cx + 1.6f * s, top + 16.5f * s), Size(4.4f * s, 3.2f * s), alpha = alphaFade)
                } else {
                    drawArc(
                        color = Color(0xFF7F1D1D),
                        startAngle = 10f, sweepAngle = 160f, useCenter = false,
                        topLeft = Offset(cx + 0.2f * s, top + 15.8f * s),
                        size = Size(7.2f * s, 4.4f * s),
                        style = Stroke(width = 1.6f * s),
                        alpha = alphaFade
                    )
                }

                // Hair crown + comms headset
                drawHairCrown(cx, top, s, look)
                drawLine(armorSecondary, Offset(cx - 11f * s, top + 12f * s), Offset(cx - 5f * s, top + 17f * s), strokeWidth = 1.6f * s)
                drawCircle(visorGlow, 2.2f * s, Offset(cx - 10.5f * s, top + 12f * s))
            }

            // 8. Front Arm (Upper Arm + Forearm + Pauldron + Hand + Recoil/Reload Weapon)
            val recoilX = -shootBlend * 3.8f * s
            val reloadLift = if (reloadTimer > 0f) sin(reloadTimer * 18f) * 6f * s else 0f
            val armAngle = when {
                showWeapon -> -shootBlend * 8f - (if (reloadTimer > 0f) 24f else 0f)
                else -> -walkSwing * 22f
            }
            withTransform({
                rotate(degrees = armAngle, pivot = Offset(cx + 2f * s, top + 27.5f * s))
            }) {
                // Shoulder pauldron
                drawCircle(armorSecondary, 5.2f * s, Offset(cx + 1.8f * s, top + 27f * s), alpha = alphaFade)
                drawCircle(armorLight.copy(alpha = 0.45f * alphaFade), 2.4f * s, Offset(cx + 2.8f * s, top + 25.5f * s))
                // Upper + forearm
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(armorLight, armorPrimary)),
                    topLeft = Offset(cx - 1f * s + recoilX * 0.5f, top + 26.8f * s + reloadLift * 0.25f),
                    size = Size(16.5f * s, 7.2f * s),
                    cornerRadius = CornerRadius(3.5f * s),
                    alpha = alphaFade
                )
                drawCircle(look.skinTone, 3.3f * s, Offset(cx + 15.2f * s + recoilX, top + 30.2f * s + reloadLift * 0.25f), alpha = alphaFade)

                if (showWeapon) {
                    val wx = cx + 13f * s + recoilX
                    val wy = top + 26.8f * s + reloadLift * 0.35f
                    drawRoundRect(Color(0xFF0F172A), Offset(wx, wy), Size(15f * s, 7f * s), CornerRadius(2.5f * s), alpha = alphaFade)
                    drawRoundRect(weaponColor, Offset(wx + 6f * s, wy + 1.2f * s), Size(8.5f * s, 3.5f * s), CornerRadius(1.5f * s), alpha = alphaFade)
                    // Muzzle flash on shot!
                    if (shootBlend > 0.55f) {
                        drawCircle(weaponColor.copy(alpha = 0.85f), 8.5f * s * shootBlend, Offset(wx + 17f * s, wy + 3.5f * s))
                        drawCircle(Color.White, 4.2f * s * shootBlend, Offset(wx + 17f * s, wy + 3.5f * s))
                    } else {
                        drawCircle(weaponColor.copy(alpha = 0.65f * alphaFade), 2.8f * s, Offset(wx + 15.5f * s, wy + 3.5f * s))
                    }
                }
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
