package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.domain.MainlineMechanics
import com.example.domain.MajorStatus
import com.example.domain.PokeType
import com.example.ui.theme.DarkInk
import com.example.ui.theme.IbmPlexSansFontFamily
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalColorBlindTypes
import com.example.ui.theme.LocalDexColors
import com.example.ui.theme.MonoStatStyle
import com.example.ui.theme.ScannerCyan
import com.example.ui.theme.SensorCrimson
import com.example.ui.theme.SlateMuted
import com.example.ui.theme.TacticalAmber
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalEmerald
import com.example.ui.theme.TacticalPanel
import com.example.ui.theme.TacticalPanelHigh
import com.example.ui.theme.TacticalSurface

/**
 * Crisp DS Gen 4-5 double-beveled pixel window frame:
 * outer dark ink border, inner light bevel highlight, and flat hard offset drop shadow (zero blur).
 */
@Composable
fun TacticalPanelCard(
    modifier: Modifier = Modifier,
    borderColor: Color = TacticalBorder,
    backgroundColor: Color = TacticalSurface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalDexColors.current
    val shape = RoundedCornerShape(3.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val shift = if (onClick != null && pressed) 1.dp else 0.dp
    val shadowColor = palette.inkPrimary.copy(alpha = if (palette.isDark) 0.55f else 0.16f)
    val innerBevel = if (palette.isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f)
    val outerInk = if (borderColor == TacticalBorder) palette.inkPrimary.copy(alpha = if (palette.isDark) 0.72f else 0.42f) else borderColor

    Box(
        modifier = modifier
            .drawBehind {
                val shadowOffset = 2.dp.toPx()
                val cr = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                if (!pressed || onClick == null) {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(shadowOffset, shadowOffset),
                        size = size,
                        cornerRadius = cr
                    )
                }
            }
            .padding(start = shift, top = shift)
            .clip(shape)
            .background(backgroundColor)
            .border(1.5.dp, outerInk, shape)
            .drawBehind {
                val inset = 2.5.dp.toPx()
                drawRoundRect(
                    color = innerBevel,
                    topLeft = Offset(inset, inset),
                    size = Size((size.width - inset * 2f).coerceAtLeast(0f), (size.height - inset * 2f).coerceAtLeast(0f)),
                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = androidx.compose.material3.ripple(),
                        onClick = onClick
                    )
                } else Modifier
            )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            content = content
        )
    }
}

@Composable
fun SectionEyebrow(
    title: String,
    modifier: Modifier = Modifier,
    accent: Color = ScannerCyan,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(accent)
                .border(1.dp, LocalDexColors.current.inkPrimary.copy(alpha = 0.55f))
        )
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 10.5.sp),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        HorizontalDivider(
            modifier = Modifier.weight(1f),
            thickness = 1.5.dp,
            color = TacticalBorder
        )
        if (trailing != null) {
            trailing()
        }
    }
}

private fun colorBlindGlyph(type: PokeType): String = when (type) {
    PokeType.NORMAL -> "●"
    PokeType.FIRE -> "▲"
    PokeType.WATER -> "◆"
    PokeType.ELECTRIC -> "Z"
    PokeType.GRASS -> "♣"
    PokeType.ICE -> "*"
    PokeType.FIGHTING -> "■"
    PokeType.POISON -> "×"
    PokeType.GROUND -> "▼"
    PokeType.FLYING -> "△"
    PokeType.PSYCHIC -> "◎"
    PokeType.BUG -> "◈"
    PokeType.ROCK -> "⬟"
    PokeType.GHOST -> "◌"
    PokeType.DRAGON -> "⬡"
    PokeType.DARK -> "◐"
    PokeType.STEEL -> "□"
    PokeType.FAIRY -> "◇"
}

@Composable
fun TypeBadge(
    type: PokeType,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val cb = LocalColorBlindTypes.current
    val rawLabel = if (compact) type.shortName else type.displayName.uppercase()
    val display = if (cb) "${colorBlindGlyph(type)} $rawLabel" else rawLabel
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(type.color)
            .border(1.dp, Color.Black.copy(alpha = 0.35f), shape)
            .drawBehind {
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(1.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 1.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
            }
            .padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = display,
            fontFamily = IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (compact) 9.5.sp else 10.5.sp,
            letterSpacing = 0.5.sp,
            color = accessibleBadgeInk(type.color),
            maxLines = 1
        )
    }
}

private fun accessibleBadgeInk(bg: Color): Color {
    // WCAG relative luminance threshold where dark charcoal beats white
    val r = if (bg.red <= 0.03928f) bg.red / 12.92f else Math.pow(((bg.red + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val g = if (bg.green <= 0.03928f) bg.green / 12.92f else Math.pow(((bg.green + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val b = if (bg.blue <= 0.03928f) bg.blue / 12.92f else Math.pow(((bg.blue + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    val lum = 0.2126f * r + 0.7152f * g + 0.0722f * b
    return if (lum > 0.179f) Color(0xFF1A1815) else Color.White
}

@Composable
fun SelectableTypeChip(
    type: PokeType,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) type.color else type.color.copy(alpha = 0.12f))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) Color.Black.copy(alpha = 0.48f) else type.color.copy(alpha = 0.5f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = if (compact) type.shortName else type.displayName.uppercase(),
            fontFamily = IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.5.sp,
            letterSpacing = 0.4.sp,
            color = if (selected) accessibleBadgeInk(type.color) else type.color,
            maxLines = 1
        )
    }
}

@Composable
fun StatusBadge(
    status: MajorStatus,
    modifier: Modifier = Modifier
) {
    if (status == MajorStatus.NONE) return
    val bg = when (status) {
        MajorStatus.BURN -> Color(0xFFEA580C)
        MajorStatus.PARALYSIS -> Color(0xFFCA8A04)
        MajorStatus.POISON, MajorStatus.TOXIC -> Color(0xFF9333EA)
        MajorStatus.SLEEP -> Color(0xFF64748B)
        MajorStatus.FREEZE -> Color(0xFF0891B2)
        MajorStatus.NONE -> TacticalEmerald
    }
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, Color.Black.copy(alpha = 0.35f), shape)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.code,
            fontFamily = IbmPlexSansFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = accessibleBadgeInk(bg)
        )
    }
}

@Composable
fun MultiplierPill(
    multiplier: Double,
    modifier: Modifier = Modifier
) {
    val bg: Color
    val fg: Color
    val palette = LocalDexColors.current
    when {
        multiplier == 0.0 -> {
            bg = palette.panelHigh
            fg = palette.inkSecondary
        }
        multiplier >= 4.0 -> {
            bg = palette.crimsonContainer
            fg = palette.crimson
        }
        multiplier >= 2.0 -> {
            bg = palette.amberContainer
            fg = palette.amber
        }
        multiplier <= 0.25 -> {
            bg = palette.emeraldContainer
            fg = palette.emerald
        }
        multiplier <= 0.5 -> {
            bg = palette.cyanContainer
            fg = palette.cyan
        }
        else -> {
            bg = palette.panel
            fg = palette.inkMuted
        }
    }
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, fg.copy(alpha = 0.45f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = MainlineMechanics.formatMultiplier(multiplier),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = fg
        )
    }
}

@Composable
fun StatBarRow(
    label: String,
    baseValue: Int,
    calculatedValue: Int,
    barColor: Color,
    modifier: Modifier = Modifier,
    maxForBar: Float = 200f,
    natureTag: String? = null
) {
    val ratio = (baseValue / maxForBar).coerceIn(0.04f, 1f)
    val animatedRatio by animateFloatAsState(
        targetValue = ratio,
        animationSpec = tween(durationMillis = 180),
        label = "stat_bar_$label"
    )
    val frameColor = LocalDexColors.current.inkPrimary.copy(alpha = 0.45f)
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.width(50.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = SlateMuted
            )
            if (natureTag != null) {
                Text(
                    text = natureTag,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (natureTag == "+") TacticalEmerald else SensorCrimson
                )
            }
        }
        Text(
            text = baseValue.toString().padStart(3, ' '),
            style = MonoStatStyle.copy(fontSize = 12.5.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
            textAlign = TextAlign.End
        )
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(10.dp)
                .background(TacticalPanel)
                .border(1.dp, frameColor)
        ) {
            val segments = 16
            val gap = 1.5.dp.toPx()
            val innerW = (size.width - 2.dp.toPx()).coerceAtLeast(1f)
            val innerH = (size.height - 2.dp.toPx()).coerceAtLeast(1f)
            val segW = ((innerW - gap * (segments - 1)) / segments).coerceAtLeast(1f)
            val filledSegments = (animatedRatio * segments).toInt().coerceIn(if (baseValue > 0) 1 else 0, segments)
            val startX = 1.dp.toPx()
            val startY = 1.dp.toPx()
            for (i in 0 until filledSegments) {
                val x = startX + i * (segW + gap)
                drawRect(
                    color = barColor,
                    topLeft = Offset(x, startY),
                    size = Size(segW, innerH)
                )
                drawRect(
                    color = Color.White.copy(alpha = 0.28f),
                    topLeft = Offset(x, startY),
                    size = Size(segW, (innerH * 0.34f).coerceAtLeast(1f))
                )
            }
        }
        Text(
            text = calculatedValue.toString(),
            style = MonoStatStyle,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(38.dp),
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun TacticalHpBar(
    currentHp: Int,
    maxHp: Int,
    modifier: Modifier = Modifier,
    previewMinHp: Int? = null,
    previewMaxHp: Int? = null,
    height: Dp = 10.dp
) {
    val safeMax = maxHp.coerceAtLeast(1)
    val frac = (currentHp.toFloat() / safeMax).coerceIn(0f, 1f)
    val animatedFracState = animateFloatAsState(
        targetValue = frac,
        animationSpec = tween(durationMillis = 180),
        label = "hp_bar"
    )
    val trailFracState = animateFloatAsState(
        targetValue = frac,
        animationSpec = if (frac < animatedFracState.value) tween(durationMillis = 480, delayMillis = 140) else tween(durationMillis = 120),
        label = "hp_trail"
    )
    val barColor = when {
        frac > 0.5f -> TacticalEmerald
        frac > 0.22f -> TacticalAmber
        else -> SensorCrimson
    }
    val crimsonColor = SensorCrimson.copy(alpha = 0.55f)
    val amberColor = TacticalAmber
    val amberPreviewColor = TacticalAmber.copy(alpha = 0.65f)
    val ghostHighFrac = previewMaxHp?.let { (it.toFloat() / safeMax).coerceIn(0f, frac) }
    val ghostLowFrac = previewMinHp?.let { (it.toFloat() / safeMax).coerceIn(0f, frac) }
    val frameColor = LocalDexColors.current.inkPrimary.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(TacticalPanelHigh)
            .border(1.5.dp, frameColor)
            .padding(1.dp)
            .drawBehind {
                val curAnim = animatedFracState.value
                val curTrail = trailFracState.value
                val w = size.width
                val h = size.height
                if (ghostHighFrac != null) {
                    drawRect(color = crimsonColor, size = Size(w * curAnim, h))
                    drawRect(color = amberPreviewColor, size = Size(w * ghostHighFrac, h))
                    drawRect(color = barColor, size = Size(w * (ghostLowFrac ?: 0f), h))
                } else {
                    if (curTrail > curAnim + 0.005f) {
                        drawRect(color = amberColor, size = Size(w * curTrail, h))
                    }
                    val fillW = w * curAnim
                    if (fillW > 0f) {
                        drawRect(color = barColor, size = Size(fillW, h))
                        drawRect(
                            color = Color.White.copy(alpha = 0.28f),
                            topLeft = Offset.Zero,
                            size = Size(fillW, (h * 0.34f).coerceAtLeast(1f))
                        )
                    }
                }
            }
    ) {}
}

@Composable
fun PokemonArtwork(
    url: String,
    contentDescription: String,
    size: Dp,
    modifier: Modifier = Modifier,
    accentColor: Color = ScannerCyan
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val bucketPx = remember(size, density) {
        with(density) { (size.toPx() * 1.1f).toInt().coerceIn(48, 512) }
    }
    val imageRequest = remember(url, bucketPx) {
        ImageRequest.Builder(context)
            .data(url)
            .size(bucketPx, bucketPx)
            .precision(Precision.INEXACT)
            .memoryCacheKey("${url}_$bucketPx")
            .crossfade(false)
            .build()
    }
    val tickColor = accentColor.copy(alpha = 0.55f)
    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val w = this.size.width
                val h = this.size.height
                val shadowW = w * 0.56f
                val shadowH = h * 0.11f
                val shadowLeft = (w - shadowW) * 0.5f
                val shadowTop = h * 0.80f
                val tick = (w * 0.09f).coerceAtLeast(3f)
                val sw = 1.5.dp.toPx()
                onDrawBehind {
                    // Grounded flat pixel elliptical shadow (no gradient glow)
                    drawOval(
                        color = Color.Black.copy(alpha = 0.18f),
                        topLeft = Offset(shadowLeft, shadowTop),
                        size = Size(shadowW, shadowH)
                    )
                    // Subtle corner frame ticks like a DS Dex viewport
                    drawLine(tickColor, Offset(0f, 0f), Offset(tick, 0f), sw)
                    drawLine(tickColor, Offset(0f, 0f), Offset(0f, tick), sw)
                    drawLine(tickColor, Offset(w, 0f), Offset(w - tick, 0f), sw)
                    drawLine(tickColor, Offset(w, 0f), Offset(w, tick), sw)
                    drawLine(tickColor, Offset(0f, h), Offset(tick, h), sw)
                    drawLine(tickColor, Offset(0f, h), Offset(0f, h - tick), sw)
                    drawLine(tickColor, Offset(w, h), Offset(w - tick, h), sw)
                    drawLine(tickColor, Offset(w, h), Offset(w, h - tick), sw)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        AsyncImage(
            model = imageRequest,
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.05f)
        )
    }
}

@Composable
fun TacticalPillButton(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentColor: Color = ScannerCyan
) {
    val palette = LocalDexColors.current
    val shape = RoundedCornerShape(3.dp)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(if (selected) accentColor else TacticalSurface)
            .border(
                width = 1.5.dp,
                color = if (selected) palette.inkPrimary.copy(alpha = 0.65f) else TacticalBorder,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) DarkInk else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier, size: Dp = 7.dp) {
    Box(
        modifier = modifier
            .size(size)
            .background(color)
            .border(1.dp, Color.Black.copy(alpha = 0.4f))
    )
}
