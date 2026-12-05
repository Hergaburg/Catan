package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AncientGlyph
import com.example.model.AwardClaimAnim
import com.example.model.AwardType
import com.example.model.CardDeltaPop
import com.example.model.CommodityType
import com.example.model.DiceOverlayState
import com.example.model.DiscardFanAnim
import com.example.model.EventDieFace
import com.example.model.FlyingResourceCardAnim
import com.example.model.FlyingStealCardAnim
import com.example.model.HudVpDeltaPop
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.paletteFor
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.Emerald500
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate950
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Circular forged-iron seal bearing a crisp gothic-engraved classic Catan resource silhouette
 * (Pine Tree, Stacked Bricks, Highland Sheep, Wheat Sheaf, Craggy Ore Peaks) for instant recognition.
 */
@Composable
fun ResourceEmblem(
    resource: ResourceType,
    size: Dp = 28.dp,
    modifier: Modifier = Modifier
) {
    val accent = gothicResourceAccent(resource)
    val rimStrokeWidth = if (size >= 24.dp) 1.35.dp else 1.05.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        Color(0xFF1A1522),
                        ObsidianMatteDeep
                    )
                )
            )
            .border(
                width = rimStrokeWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.96f),
                        BronzeHairlineBright.copy(alpha = 0.80f),
                        Color(0xFF2B2531)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawGothicResourceSilhouette(
                resource = resource,
                cx = cx,
                cy = cy,
                radius = r * 0.72f,
                accentColor = accent
            )
            drawArc(
                color = Color(0x40F5ECDF),
                startAngle = 205f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.86f, cy - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = (r * 0.09f).coerceIn(0.6f, 1.3f), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Circular forged-iron seal bearing a crisp gothic-engraved Cities & Knights commodity silhouette
 * (Velvet Cloth Bolt, Sovereign Coins, Wax-Sealed Parchment Scroll).
 */
@Composable
fun CommodityEmblem(
    commodity: CommodityType,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    val accent = gothicCommodityAccent(commodity)
    val rimStrokeWidth = if (size >= 22.dp) 1.3.dp else 1.0.dp
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.22f),
                        Color(0xFF1A1522),
                        ObsidianMatteDeep
                    )
                )
            )
            .border(
                width = rimStrokeWidth,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.95f),
                        BronzeHairlineBright.copy(alpha = 0.78f),
                        Color(0xFF2B2531)
                    )
                ),
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2f
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            drawGothicCommoditySilhouette(
                commodity = commodity,
                cx = cx,
                cy = cy,
                radius = r * 0.72f,
                accentColor = accent
            )
            drawArc(
                color = Color(0x40F5ECDF),
                startAngle = 205f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = Offset(cx - r * 0.86f, cy - r * 0.86f),
                size = Size(r * 1.72f, r * 1.72f),
                style = Stroke(width = (r * 0.09f).coerceIn(0.6f, 1.3f), cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Cities & Knights Event Die (Barbarian Ship or Trade / Politics / Science City Gate).
 */
@Composable
fun EventDieCanvas(
    face: EventDieFace,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val dieShape = CutCornerShape(size * 0.14f)
    val bgColor = when (face) {
        EventDieFace.BARBARIAN_SHIP -> Color(0xFF171316)
        EventDieFace.TRADE_GATE -> Color(0xFF2B200E)
        EventDieFace.POLITICS_GATE -> Color(0xFF132030)
        EventDieFace.SCIENCE_GATE -> Color(0xFF11261C)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(dieShape)
            .background(
                Brush.linearGradient(
                    listOf(bgColor.copy(alpha = 0.96f), ObsidianMatteDeep)
                )
            )
            .border(1.2.dp, face.accentColor.copy(alpha = 0.85f), dieShape),
        contentAlignment = Alignment.Center
    ) {
        AncientGlyphIcon(
            glyph = face.glyph,
            tint = face.accentColor,
            size = size * 0.58f
        )
    }
}

/**
 * Chamfered Resource Tablet for the Bottom Hand Dock with harbor trade badge & floating delta badges.
 */
@Composable
private fun rememberResourceHarvestGlowPulse(): Float {
    val glowTransition = rememberInfiniteTransition(label = "res_harvest_glow")
    val glowPulse by glowTransition.animateFloat(
        initialValue = 0.50f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(560, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "res_glow_pulse"
    )
    return glowPulse
}

@Composable
fun ResourceHandCard(
    resource: ResourceType,
    count: Int,
    tradeRate: Int,
    deltaPops: List<CardDeltaPop>,
    onClick: () -> Unit,
    onPositionedCenter: (Offset) -> Unit,
    harvestGlowCount: Int = 0,
    paceMultiplier: Float = 1.6f,
    compact: Boolean = false,
    minHeight: Dp = if (compact) 48.dp else 54.dp,
    emblemSize: Dp = if (compact) 17.dp else 21.dp,
    labelFontSize: TextUnit = if (compact) 7.sp else 8.sp,
    countFontSize: TextUnit = if (compact) 13.sp else 14.5.sp,
    badgeFontSize: TextUnit = if (compact) 6.5.sp else 7.5.sp,
    verticalPad: Dp = if (compact) 3.dp else 4.dp,
    useShortLabel: Boolean = compact,
    modifier: Modifier = Modifier
) {
    val hasRobbedPop = deltaPops.any { it.isRobbed }
    val hasGainPop = deltaPops.any { it.delta > 0 }
    val isGlowing = harvestGlowCount > 0
    val scaleAnim = remember { Animatable(1f) }
    val glowPulse = if (isGlowing) rememberResourceHarvestGlowPulse() else 1f
    val lastReportedCenter = remember { floatArrayOf(Float.NaN, Float.NaN) }

    LaunchedEffect(deltaPops.size) {
        if (deltaPops.isNotEmpty()) {
            val target = if (hasGainPop) 1.11f else 0.92f
            scaleAnim.animateTo(target, tween(180))
            scaleAnim.animateTo(1f, tween(320))
        }
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                val cx = pos.x + coords.size.width / 2f
                val cy = pos.y + coords.size.height / 2f
                if (lastReportedCenter[0].isNaN() ||
                    kotlin.math.abs(cx - lastReportedCenter[0]) > 1f ||
                    kotlin.math.abs(cy - lastReportedCenter[1]) > 1f
                ) {
                    lastReportedCenter[0] = cx
                    lastReportedCenter[1] = cy
                    onPositionedCenter(Offset(cx, cy))
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val borderColor = when {
            hasRobbedPop -> Rose400
            isGlowing -> Amber400.copy(alpha = glowPulse)
            count >= 2 -> resource.gradTop.copy(alpha = 0.88f)
            else -> BronzeHairline
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .alpha(if (count == 0 && !isGlowing) 0.52f else 1f)
                .clip(AncientShapes.Button)
                .background(ObsidianMattePanel)
                .border(
                    width = if (hasRobbedPop || isGlowing) 2.dp else if (count >= 2) 1.4.dp else 1.dp,
                    color = borderColor,
                    shape = AncientShapes.Button
                )
                .clickable(onClick = onClick)
                .testTag("res_card_${resource.name.lowercase()}"),
            contentAlignment = Alignment.Center
        ) {
            // Full-bleed gothic dark oil-painted biome artwork
            Image(
                painter = painterResource(id = gothicResourceArtDrawable(resource)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Smoked-obsidian vertical vignette scrim preserving painted richness while keeping text crisp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5209070D),
                                Color(0x8809070D),
                                Color(0xD809070D)
                            )
                        )
                    )
            )
            // Subtle resource-toned gothic glaze
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                resource.fillColor.copy(alpha = if (isGlowing) 0.24f else 0.11f),
                                Color.Transparent,
                                resource.gradBottom.copy(alpha = 0.22f)
                            )
                        )
                    )
            )
            if (isGlowing) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Amber400.copy(alpha = 0.22f * glowPulse))
                )
            }

            // Inner content padding
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        vertical = verticalPad,
                        horizontal = if (compact) 2.5.dp else 3.5.dp
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (tradeRate < 4) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteDeep.copy(alpha = 0.94f))
                            .border(0.9.dp, BronzeHairlineBright, AncientShapes.Micro)
                            .padding(horizontal = if (compact) 2.dp else 3.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = "$tradeRate:1",
                            color = Amber200,
                            fontSize = badgeFontSize,
                            fontWeight = FontWeight.Black,
                            lineHeight = badgeFontSize * 1.15f
                        )
                    }
                }

                if (isGlowing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .clip(AncientShapes.Micro)
                            .background(Emerald500)
                            .border(0.8.dp, Color(0xFFE6DDD0), AncientShapes.Micro)
                            .padding(horizontal = if (compact) 2.dp else 3.dp, vertical = 0.5.dp)
                    ) {
                        Text(
                            text = "+$harvestGlowCount",
                            color = Color.White,
                            fontSize = badgeFontSize,
                            fontWeight = FontWeight.Black,
                            lineHeight = badgeFontSize * 1.15f
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (minHeight >= 66.dp) 2.dp else 0.5.dp, Alignment.CenterVertically)
                ) {
                    // Forged-iron outer halo framing the circular gothic painted medallion
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(ObsidianMatteDeep.copy(alpha = 0.88f))
                            .border(0.9.dp, BronzeHairline.copy(alpha = 0.85f), CircleShape)
                            .padding(if (compact) 1.5.dp else 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        ResourceEmblem(resource = resource, size = emblemSize)
                    }
                    Text(
                        text = if (useShortLabel) resource.shortCode else resource.displayName.uppercase(),
                        fontFamily = CinzelFontFamily,
                        color = Amber200,
                        fontSize = labelFontSize,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (useShortLabel) 0.1.sp else 0.35.sp,
                        lineHeight = labelFontSize * 1.2f,
                        maxLines = 1
                    )
                    Text(
                        text = count.toString(),
                        color = InkEspresso,
                        fontSize = countFontSize,
                        fontWeight = FontWeight.Black,
                        lineHeight = countFontSize * 1.1f
                    )
                }
            }
        }

        // Floating +1 / -1 / STOLEN delta badges
        deltaPops.forEach { pop ->
            key(pop.id) {
                FloatingDeltaBadge(pop = pop, paceMultiplier = paceMultiplier)
            }
        }
    }
}

@Composable
private fun FloatingDeltaBadge(
    pop: CardDeltaPop,
    paceMultiplier: Float = 1.6f
) {
    val progress = remember { Animatable(0f) }
    val animMs = (1850f * paceMultiplier).roundToInt().coerceIn(1700, 3000)
    LaunchedEffect(pop.id) {
        progress.animateTo(1f, tween(animMs, easing = FastOutSlowInEasing))
    }
    val yOffsetDp = (-6f - 28f * progress.value).dp
    val alpha = when {
        progress.value < 0.15f -> progress.value / 0.15f
        progress.value > 0.78f -> (1f - progress.value) / 0.22f
        else -> 1f
    }.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .offset(y = yOffsetDp)
            .alpha(alpha)
            .clip(AncientShapes.Small)
            .background(if (pop.delta > 0) Emerald500 else Rose600)
            .border(
                width = 1.dp,
                color = if (pop.delta > 0) BronzeGoldTrim else Color(0xFFFECDD3),
                shape = AncientShapes.Small
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = pop.label,
            color = if (pop.delta > 0) Slate950 else Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * Carved wooden ivory / crimson tabletop die face with recessed pips and subtle top bevel.
 */
@Composable
fun DieFaceCanvas(
    value: Int,
    isRed: Boolean,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val dieShape = RoundedCornerShape(size * 0.16f)
    val bgBrush = if (isRed) {
        Brush.linearGradient(
            colors = listOf(Color(0xFF9C1B30), Color(0xFF731020), Color(0xFF4B0914))
        )
    } else {
        Brush.linearGradient(
            colors = listOf(Color(0xFFE7DEC9), Color(0xFFD2C5AB), Color(0xFFB7A689))
        )
    }
    val borderColor = if (isRed) Color(0xFFC06875) else Color(0xFF6B5F51)
    val pipColor = if (isRed) Color(0xFFF2E8D5) else Color(0xFF191412)
    val pipRimColor = if (isRed) Color(0xFF3B060F) else Color(0xFFF3EBDC)

    Box(
        modifier = modifier
            .size(size)
            .clip(dieShape)
            .background(bgBrush)
            .border(1.2.dp, borderColor, dieShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Subtle inner wood bevel highlight along top-left
            drawRoundRect(
                color = Color.White.copy(alpha = if (isRed) 0.14f else 0.34f),
                topLeft = Offset(this.size.width * 0.06f, this.size.height * 0.06f),
                size = Size(this.size.width * 0.88f, this.size.height * 0.88f),
                cornerRadius = CornerRadius(this.size.minDimension * 0.13f, this.size.minDimension * 0.13f),
                style = Stroke(width = (this.size.minDimension * 0.025f).coerceAtLeast(0.8f))
            )

            val coords: List<Pair<Float, Float>> = when (value) {
                1 -> listOf(0.50f to 0.50f)
                2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
                3 -> listOf(0.28f to 0.28f, 0.50f to 0.50f, 0.72f to 0.72f)
                4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
                5 -> listOf(
                    0.28f to 0.28f,
                    0.72f to 0.28f,
                    0.50f to 0.50f,
                    0.28f to 0.72f,
                    0.72f to 0.72f
                )
                6 -> listOf(
                    0.28f to 0.24f,
                    0.72f to 0.24f,
                    0.28f to 0.50f,
                    0.72f to 0.50f,
                    0.28f to 0.76f,
                    0.72f to 0.76f
                )
                else -> listOf(0.50f to 0.50f)
            }
            val r = this.size.minDimension * 0.102f
            coords.forEach { (nx, ny) ->
                val center = Offset(this.size.width * nx, this.size.height * ny)
                // Recessed carved pip rim
                drawCircle(
                    color = pipRimColor.copy(alpha = 0.55f),
                    radius = r * 1.12f,
                    center = Offset(center.x + r * 0.12f, center.y + r * 0.14f)
                )
                drawCircle(
                    color = pipColor,
                    radius = r,
                    center = center
                )
            }
        }
    }
}

/**
 * Centered Carved Walnut & Forest-Felt Tabletop Dice Tray Overlay.
 */
@Composable
fun WalnutDiceTrayOverlay(
    overlay: DiceOverlayState,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "dice_tumble")
    val tumbleAngle by infiniteTransition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(145, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tumble_deg"
    )

    // Brief tactile drop-and-settle bounce when dice come to rest on the felt tray
    val settleScale = remember { Animatable(1f) }
    LaunchedEffect(overlay.isRolling, overlay.die1, overlay.die2) {
        if (!overlay.isRolling) {
            settleScale.snapTo(1.09f)
            settleScale.animateTo(0.97f, tween(75, easing = FastOutSlowInEasing))
            settleScale.animateTo(1.0f, tween(95, easing = FastOutSlowInEasing))
        } else {
            settleScale.snapTo(1.03f)
        }
    }

    // Organic slight resting rotations so landed dice feel hand-rolled on felt
    val restAngle1 = ((overlay.die1 * 3 + overlay.die2) % 7 - 3) * 2.2f - 2.0f
    val restAngle2 = ((overlay.die2 * 5 + overlay.die1) % 7 - 3) * 2.1f + 2.4f
    val restAngle3 = ((overlay.die1 + overlay.die2) % 5 - 2) * 2.0f

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0E0B09).copy(alpha = 0.62f))
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val isCompactHeight = maxHeight < 420.dp
        Surface(
            modifier = Modifier.widthIn(max = if (isCompactHeight) 326.dp else 306.dp),
            shape = AncientShapes.Modal,
            color = ObsidianMattePanel,
            border = BorderStroke(1.6.dp, BronzeHairlineBright),
            shadowElevation = 24.dp
        ) {
            Column(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF221F26),
                                Color(0xFF141218),
                                Color(0xFF0C0A0F)
                            )
                        )
                    )
                    .padding(
                        horizontal = if (isCompactHeight) 14.dp else 18.dp,
                        vertical = if (isCompactHeight) 10.dp else 14.dp
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (overlay.isHuman && overlay.rollerName.equals("You", ignoreCase = true)) "YOU ARE ROLLING..." else "${overlay.rollerName.uppercase()} ROLLS...",
                    fontFamily = CinzelFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (isCompactHeight) 10.5.sp else 11.5.sp,
                    color = Amber200,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(if (isCompactHeight) 6.dp else 10.dp))

                // Recessed Smoked Crimson-Obsidian Velvet Dice Tray Basin
                val hasEventDie = overlay.eventDie != null
                val dieSz = when {
                    isCompactHeight && hasEventDie -> 44.dp
                    isCompactHeight -> 50.dp
                    hasEventDie -> 54.dp
                    else -> 62.dp
                }
                val dieGap = when {
                    isCompactHeight && hasEventDie -> 10.dp
                    isCompactHeight -> 16.dp
                    hasEventDie -> 12.dp
                    else -> 20.dp
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Panel)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFF2D1018),
                                    Color(0xFF19090E),
                                    Color(0xFF0C0508)
                                )
                            )
                        )
                        .border(1.4.dp, BronzeHairline, AncientShapes.Panel)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                vertical = when {
                                    isCompactHeight -> 10.dp
                                    hasEventDie -> 14.dp
                                    else -> 18.dp
                                },
                                horizontal = 10.dp
                            ),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val rot1 = if (overlay.isRolling) tumbleAngle else restAngle1
                        val rot2 = if (overlay.isRolling) -tumbleAngle * 1.15f else restAngle2
                        val rot3 = if (overlay.isRolling) tumbleAngle * 0.9f else restAngle3
                        val dieScale = settleScale.value

                        // 1. Yellow / Standard Die
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    rotationZ = rot1
                                    scaleX = dieScale
                                    scaleY = dieScale
                                    shadowElevation = if (overlay.isRolling) 12f else 6f
                                }
                            ) {
                                DieFaceCanvas(
                                    value = overlay.die1,
                                    isRed = false,
                                    size = dieSz
                                )
                            }
                            if (hasEventDie) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep.copy(alpha = 0.85f))
                                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.dice_label_yellow),
                                        color = Slate300,
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(dieGap))

                        // 2. Red Die (Prominently framed & labeled in Cities & Knights)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .then(
                                        if (hasEventDie) {
                                            Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF7F1D1D).copy(alpha = 0.42f))
                                                .border(1.4.dp, Color(0xFFF87171), RoundedCornerShape(10.dp))
                                                .padding(3.dp)
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .graphicsLayer {
                                        rotationZ = rot2
                                        scaleX = dieScale
                                        scaleY = dieScale
                                        shadowElevation = if (overlay.isRolling) 12f else 6f
                                    }
                            ) {
                                DieFaceCanvas(
                                    value = overlay.die2,
                                    isRed = true,
                                    size = dieSz
                                )
                            }
                            if (hasEventDie) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(Color(0xFF991B1B))
                                        .border(1.dp, Color(0xFFFCA5A5), AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (overlay.isRolling) {
                                            stringResource(R.string.dice_label_red)
                                        } else {
                                            stringResource(R.string.dice_label_red_value, overlay.die2)
                                        },
                                        color = Color.White,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }
                        }

                        // 3. Event Die (Cities & Knights)
                        if (overlay.eventDie != null) {
                            Spacer(modifier = Modifier.width(dieGap))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        rotationZ = rot3
                                        scaleX = dieScale
                                        scaleY = dieScale
                                        shadowElevation = if (overlay.isRolling) 12f else 6f
                                    }
                                ) {
                                    EventDieCanvas(
                                        face = overlay.eventDie,
                                        size = dieSz
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep.copy(alpha = 0.92f))
                                        .border(
                                            0.9.dp,
                                            if (overlay.isRolling) BronzeHairlineDim else overlay.eventDie.accentColor,
                                            AncientShapes.Micro
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (overlay.isRolling) {
                                            stringResource(R.string.dice_label_event)
                                        } else {
                                            overlay.eventDie.shortLabel
                                        },
                                        color = if (overlay.isRolling) Slate300 else overlay.eventDie.accentColor,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 0.6.sp
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                val slabBg = when {
                    overlay.isSeven -> Color(0xFF3A1018)
                    overlay.isHot -> Color(0xFF231D1A)
                    else -> ObsidianMatteDeep
                }
                val slabBorder = when {
                    overlay.isSeven -> Color(0xFFC95A69)
                    overlay.isHot -> BronzeHairlineBright
                    else -> BronzeHairlineDim
                }
                val slabTextCol = if (overlay.isSeven) Color(0xFFFECDD3) else Amber200

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(slabBg)
                        .border(1.dp, slabBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = overlay.glyph,
                        tint = if (overlay.isSeven) Rose400 else BronzeGoldTrim,
                        size = 14.dp
                    )
                    Text(
                        text = overlay.resultText,
                        color = slabTextCol,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.5.sp,
                        textAlign = TextAlign.Center
                    )
                }

                if (!overlay.isRolling && !overlay.cityGateMatchNote.isNullOrBlank()) {
                    val gateTint = overlay.eventDie?.accentColor ?: BronzeGoldTrim
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianMatteDeep.copy(alpha = 0.94f))
                            .border(1.2.dp, gateTint, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = overlay.eventDie?.glyph ?: AncientGlyph.SCROLL,
                            tint = gateTint,
                            size = 13.dp
                        )
                        Text(
                            text = overlay.cityGateMatchNote,
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.4.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

/**
 * Global FX Overlay for Flying Resource Cards, 3D Flipping Stolen Cards, Robber Vignette, Banner,
 * Longest Road & Largest Army Heraldic Celebrations, and HUD +2/-2 VP Popups.
 */
@Composable
fun GlobalFxOverlay(
    boardTransform: BoardViewportTransform,
    hudPlayerCenters: Map<Int, Offset>,
    handCardCenters: Map<ResourceType, Offset>,
    commodityCardCenters: Map<CommodityType, Offset> = emptyMap(),
    flyingResourceCards: List<FlyingResourceCardAnim>,
    flyingStealCard: FlyingStealCardAnim?,
    robberVignetteActive: Boolean,
    robberBannerText: String?,
    players: List<PlayerState> = emptyList(),
    localSeatId: Int = 0,
    awardClaimAnim: AwardClaimAnim? = null,
    hudVpDeltaPops: List<HudVpDeltaPop> = emptyList(),
    discardFanAnim: DiscardFanAnim? = null,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val screenCenter = Offset(
            x = constraints.maxWidth / 2f,
            y = constraints.maxHeight / 2f
        )

        // 1. Subtle Tabletop Shadow-Umber Vignette on Robber / 7
        if (robberVignetteActive) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1.0f to Color(0xFF5C151F).copy(alpha = 0.30f)
                        )
                    )
            )
        }

        // 2. Flying Resource & Commodity Production Cards
        flyingResourceCards.forEach { card ->
            key(card.id) {
                val fromScreen = boardTransform.svgToScreen(card.fromSvgX, card.fromSvgY)
                val toScreen = if (card.targetPlayerId == localSeatId) {
                    when {
                        card.commodity != null -> {
                            commodityCardCenters[card.commodity]
                                ?: hudPlayerCenters[localSeatId]
                                ?: Offset(fromScreen.x, fromScreen.y + 260f)
                        }
                        card.resource != null -> {
                            handCardCenters[card.resource]
                                ?: hudPlayerCenters[localSeatId]
                                ?: Offset(fromScreen.x, fromScreen.y + 300f)
                        }
                        else -> hudPlayerCenters[localSeatId] ?: Offset(fromScreen.x, fromScreen.y + 300f)
                    }
                } else {
                    hudPlayerCenters[card.targetPlayerId] ?: Offset(fromScreen.x, 80f)
                }
                FlyingResourceCardItem(
                    anim = card,
                    fromScreen = fromScreen,
                    toScreen = toScreen
                )
            }
        }

        // 3. Stolen Resource Card Flight
        if (flyingStealCard != null) {
            key(flyingStealCard.id) {
                val fromScreen = if (flyingStealCard.victimId == localSeatId) {
                    handCardCenters[flyingStealCard.resource] ?: hudPlayerCenters[localSeatId] ?: Offset(200f, 600f)
                } else {
                    hudPlayerCenters[flyingStealCard.victimId] ?: Offset(200f, 80f)
                }
                val toScreen = if (flyingStealCard.thiefId == localSeatId) {
                    handCardCenters[flyingStealCard.resource] ?: hudPlayerCenters[localSeatId] ?: Offset(200f, 600f)
                } else {
                    hudPlayerCenters[flyingStealCard.thiefId] ?: Offset(200f, 80f)
                }
                FlyingStealCardItem(
                    anim = flyingStealCard,
                    fromScreen = fromScreen,
                    toScreen = toScreen,
                    localSeatId = localSeatId
                )
            }
        }

        // 4. Robber Theft Alert Banner (Chamfered Obsidian Slab)
        if (robberBannerText != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-36).dp)
                    .padding(horizontal = 20.dp)
                    .clip(AncientShapes.Panel)
                    .background(ObsidianMattePanel)
                    .border(1.4.dp, Rose500, AncientShapes.Panel)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.ROBBER,
                    tint = Rose400,
                    size = 18.dp
                )
                Text(
                    text = robberBannerText,
                    color = Color(0xFFFECDD3),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center
                )
            }
        }

        // 5. Longest Road & Largest Army Heraldic Celebration Plaque & Flying Trophy Medallion
        if (awardClaimAnim != null) {
            key(awardClaimAnim.id) {
                val targetHudCenter = hudPlayerCenters[awardClaimAnim.winnerId]
                    ?: Offset(screenCenter.x, 76f)
                val previousHudCenter = awardClaimAnim.previousOwnerId?.let { hudPlayerCenters[it] }
                AwardClaimOverlayItem(
                    anim = awardClaimAnim,
                    players = players,
                    screenCenter = screenCenter,
                    targetHudCenter = targetHudCenter,
                    previousHudCenter = previousHudCenter
                )
            }
        }

        // 6. Floating +2 VP / -2 VP Delta Badges over Player HUD Score Cards
        hudVpDeltaPops.forEach { pop ->
            key(pop.id) {
                val anchor = hudPlayerCenters[pop.playerId] ?: Offset(screenCenter.x, 76f)
                FloatingHudVpDeltaItem(pop = pop, anchorScreen = anchor)
            }
        }

        // 7. Physical Cardstock Discard Fan (when discarding half your hand on a 7)
        if (discardFanAnim != null) {
            key(discardFanAnim.id) {
                DiscardCardFanItem(
                    anim = discardFanAnim,
                    origin = Offset(
                        x = constraints.maxWidth / 2f,
                        y = constraints.maxHeight * 0.84f
                    )
                )
            }
        }
    }
}

@Composable
private fun AwardClaimOverlayItem(
    anim: AwardClaimAnim,
    players: List<PlayerState>,
    screenCenter: Offset,
    targetHudCenter: Offset,
    previousHudCenter: Offset?
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(anim.id) {
        progress.animateTo(1f, tween(anim.durationMs, easing = LinearEasing))
    }

    val infiniteTransition = rememberInfiniteTransition(label = "award_sunburst")
    val rayAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sunburst_deg"
    )
    val shimmerPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "award_shimmer"
    )

    val t = progress.value
    val pal = players.paletteFor(anim.winnerId)
    val prevPal = anim.previousOwnerId?.let { players.paletteFor(it) }
    val isRoad = anim.awardType == AwardType.LONGEST_ROAD

    // Phase 1 (0.00 -> 0.72): Center Heraldic Award Plaque with sunburst rays & stolen seal trail
    // Phase 2 (0.64 -> 1.00): Flying Golden Trophy Medallion curves into winner's HUD card
    if (t < 0.72f) {
        val plaqueAlpha = when {
            t < 0.10f -> (t / 0.10f).coerceIn(0f, 1f)
            t > 0.60f -> ((0.72f - t) / 0.12f).coerceIn(0f, 1f)
            else -> 1f
        }
        val plaqueScale = when {
            t < 0.10f -> 0.65f + 0.45f * (t / 0.10f)
            t < 0.17f -> 1.10f - 0.10f * ((t - 0.10f) / 0.07f)
            t > 0.60f -> 1f - 0.25f * ((t - 0.60f) / 0.12f)
            else -> 1f
        }

        // Optional stolen trophy trail flying from previous owner's HUD card into the center plaque
        if (previousHudCenter != null && t < 0.28f) {
            val st = (t / 0.28f).coerceIn(0f, 1f)
            val se = 1f - (1f - st).pow(3)
            val inv = 1f - se
            val ctrlX = (previousHudCenter.x + screenCenter.x) / 2f
            val ctrlY = min(previousHudCenter.y, screenCenter.y) - 60f
            val sx = inv * inv * previousHudCenter.x + 2f * inv * se * ctrlX + se * se * screenCenter.x
            val sy = inv * inv * previousHudCenter.y + 2f * inv * se * ctrlY + se * se * screenCenter.y
            val density = LocalDensity.current
            val halfPx = with(density) { 22.dp.toPx() }
            Box(
                modifier = Modifier
                    .offset { IntOffset((sx - halfPx).roundToInt(), (sy - halfPx).roundToInt()) }
                    .size(44.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteSelected)
                    .border(1.5.dp, BronzeGoldTrim, AncientShapes.Button),
                contentAlignment = Alignment.Center
            ) {
                AwardEmblemCanvas(awardType = anim.awardType, size = 26.dp)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFF59E0B).copy(alpha = 0.22f * plaqueAlpha),
                            ObsidianMatteDeep.copy(alpha = 0.62f * plaqueAlpha),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Rotating golden sunburst rays behind the plaque
            Canvas(
                modifier = Modifier
                    .size(310.dp)
                    .graphicsLayer {
                        alpha = plaqueAlpha
                        scaleX = plaqueScale
                        scaleY = plaqueScale
                    }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val maxR = size.minDimension / 2f
                rotate(degrees = rayAngle, pivot = Offset(cx, cy)) {
                    for (i in 0 until 12) {
                        val a1 = (i * 30f - 8f) * (PI.toFloat() / 180f)
                        val a2 = (i * 30f + 8f) * (PI.toFloat() / 180f)
                        val rayPath = Path().apply {
                            moveTo(cx, cy)
                            lineTo(cx + cos(a1) * maxR, cy + sin(a1) * maxR)
                            lineTo(cx + cos(a2) * maxR, cy + sin(a2) * maxR)
                            close()
                        }
                        drawPath(
                            path = rayPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFF4C4AB).copy(alpha = 0.36f),
                                    Color(0xFFCC7147).copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = maxR
                            )
                        )
                    }
                }
                val ringR = maxR * (0.48f + 0.36f * shimmerPulse)
                drawCircle(
                    color = BronzeGoldTrim.copy(alpha = 0.42f * (1f - shimmerPulse)),
                    radius = ringR,
                    center = Offset(cx, cy),
                    style = Stroke(width = 3f)
                )
            }

            // Center Matte Obsidian & Hairline Gold Award Plaque
            Surface(
                modifier = Modifier
                    .widthIn(max = 315.dp)
                    .padding(horizontal = 20.dp)
                    .graphicsLayer {
                        alpha = plaqueAlpha
                        scaleX = plaqueScale
                        scaleY = plaqueScale
                    },
                shape = AncientShapes.Modal,
                color = ObsidianMattePanel,
                border = BorderStroke(1.6.dp, BronzeGoldTrim),
                shadowElevation = 24.dp
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Top Heraldic Ribbon
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteSelected)
                            .border(1.dp, BronzeHairlineBright, AncientShapes.Small)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = if (anim.previousOwnerName != null) AncientGlyph.SWORD else AncientGlyph.CROWN,
                            tint = BronzeGoldTrim,
                            size = 12.dp
                        )
                        Text(
                            text = if (anim.previousOwnerName != null) "SPECIAL AWARD WRESTED" else "SPECIAL AWARD CLAIMED",
                            color = Amber200,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Custom Illustrated Medallion Seal
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .scale(1f + 0.05f * shimmerPulse)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = if (isRoad) {
                                        listOf(Color(0xFFF4C4AB), Color(0xFFCC7147), Color(0xFF6B321C))
                                    } else {
                                        listOf(Color(0xFFFECDD3), Color(0xFFE11D48), Color(0xFF881337))
                                    }
                                )
                            )
                            .border(2.dp, BronzeGoldTrim, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AwardEmblemCanvas(awardType = anim.awardType, size = 48.dp)
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Award Title
                    Text(
                        text = anim.awardType.title,
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 19.sp,
                        color = BronzeGoldTrim,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    // Winner Crest Slab
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Button)
                            .background(ObsidianMatteDeep)
                            .border(1.2.dp, pal.color, AncientShapes.Button)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(pal.color)
                                .border(1.dp, Color.White, CircleShape)
                        )
                        Text(
                            text = "${anim.winnerName.uppercase()} • ${anim.metricLabel.uppercase()}",
                            color = Color.White,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // +VP Bronze Slab
                    val awardVpValue = if (anim.awardType == AwardType.DEFENDER_OF_CATAN) 1 else 2
                    Box(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(Amber400)
                            .border(1.dp, BronzeGoldTrim, AncientShapes.Small)
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (awardVpValue == 1) "+1 VICTORY POINT" else "+2 VICTORY POINTS",
                            color = Slate950,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                    }

                    // Stolen from previous owner callout
                    if (anim.previousOwnerName != null) {
                        Spacer(modifier = Modifier.height(7.dp))
                        Row(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(Rose950)
                                .border(1.dp, Rose400.copy(alpha = 0.7f), AncientShapes.Small)
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (prevPal != null) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(prevPal.color)
                                )
                            }
                            Text(
                                text = "Wrested from ${anim.previousOwnerName} (-2 VP)",
                                color = Color(0xFFFECDD3),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }

    // Phase 2 (0.64 -> 1.00): Flying Golden Award Medallion arcs from center to winner's Top HUD card
    if (t >= 0.64f) {
        val ft = ((t - 0.64f) / 0.36f).coerceIn(0f, 1f)
        val fe = 1f - (1f - ft).pow(3)
        val inv = 1f - fe
        val ctrlX = (screenCenter.x + targetHudCenter.x) / 2f +
                if (targetHudCenter.x < screenCenter.x) -45f else 45f
        val ctrlY = min(screenCenter.y, targetHudCenter.y) - 55f
        val fx = inv * inv * screenCenter.x + 2f * inv * fe * ctrlX + fe * fe * targetHudCenter.x
        val fy = inv * inv * screenCenter.y + 2f * inv * fe * ctrlY + fe * fe * targetHudCenter.y
        val fScale = 1.15f - 0.50f * fe + sin(ft * PI).toFloat() * 0.22f
        val fAlpha = if (ft > 0.88f) ((1f - ft) / 0.12f).coerceIn(0f, 1f) else 1f
        val density = LocalDensity.current
        val halfW = with(density) { 58.dp.toPx() }
        val halfH = with(density) { 22.dp.toPx() }

        Row(
            modifier = Modifier
                .offset { IntOffset((fx - halfW).roundToInt(), (fy - halfH).roundToInt()) }
                .graphicsLayer {
                    scaleX = fScale
                    scaleY = fScale
                    alpha = fAlpha
                }
                .clip(AncientShapes.Button)
                .background(ObsidianMatteSelected)
                .border(1.4.dp, BronzeGoldTrim, AncientShapes.Button)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AwardEmblemCanvas(awardType = anim.awardType, size = 24.dp)
            Text(
                text = if (anim.awardType == AwardType.DEFENDER_OF_CATAN) "+1 VP" else "+2 VP",
                color = BronzeGoldTrim,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

/**
 * Custom Canvas Heraldic Artwork for Longest Road (Winding Royal Causeway & Crown)
 * and Largest Army (Crossed Broadswords & Chivalric Heater Shield).
 */
@Composable
fun AwardEmblemCanvas(
    awardType: AwardType,
    size: Dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 48f
        val sy = this.size.height / 48f

        when (awardType) {
            AwardType.LONGEST_ROAD -> {
                val roadOuter = Path().apply {
                    moveTo(9f * sx, 41f * sy)
                    quadraticTo(14f * sx, 29f * sy, 24f * sx, 26f * sy)
                    quadraticTo(33f * sx, 23f * sy, 28f * sx, 13f * sy)
                    lineTo(21f * sx, 13f * sy)
                    quadraticTo(25f * sx, 20f * sy, 17f * sx, 24f * sy)
                    quadraticTo(8f * sx, 28f * sy, 24f * sx, 41f * sy)
                    close()
                }
                drawPath(roadOuter, color = Color(0xFF2B1C12))
                drawPath(
                    path = roadOuter,
                    color = Color(0xFFD8B05E),
                    style = Stroke(width = 1.6f * sx)
                )

                val centerLine = Path().apply {
                    moveTo(16.5f * sx, 39f * sy)
                    quadraticTo(13f * sx, 29f * sy, 21f * sx, 25f * sy)
                    quadraticTo(29f * sx, 21f * sy, 24.5f * sx, 14f * sy)
                }
                drawPath(
                    path = centerLine,
                    color = Color(0xFFE6BE67),
                    style = Stroke(width = 2.4f * sx, cap = StrokeCap.Round)
                )

                val crown = Path().apply {
                    moveTo(15f * sx, 12f * sy)
                    lineTo(13f * sx, 5f * sy)
                    lineTo(19.5f * sx, 9f * sy)
                    lineTo(24f * sx, 3.5f * sy)
                    lineTo(28.5f * sx, 9f * sy)
                    lineTo(35f * sx, 5f * sy)
                    lineTo(33f * sx, 12f * sy)
                    close()
                }
                drawPath(crown, color = Color(0xFFC99A3E))
                drawPath(crown, color = Color(0xFFF0DFB8), style = Stroke(width = 1.1f * sx))

                drawCircle(
                    color = Color(0xFFE8D5A8),
                    radius = 2.6f * sx,
                    center = Offset(11f * sx, 33f * sy)
                )
                drawCircle(
                    color = Color(0xFFE8D5A8),
                    radius = 2.3f * sx,
                    center = Offset(34f * sx, 23f * sy)
                )
            }

            AwardType.LARGEST_ARMY -> {
                drawLine(
                    color = Color(0xFFC8CED6),
                    start = Offset(9f * sx, 39f * sy),
                    end = Offset(39f * sx, 9f * sy),
                    strokeWidth = 3.2f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFC99A3E),
                    start = Offset(11f * sx, 31f * sy),
                    end = Offset(17f * sx, 37f * sy),
                    strokeWidth = 2.6f * sx,
                    cap = StrokeCap.Round
                )

                drawLine(
                    color = Color(0xFFC8CED6),
                    start = Offset(39f * sx, 39f * sy),
                    end = Offset(9f * sx, 9f * sy),
                    strokeWidth = 3.2f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFC99A3E),
                    start = Offset(31f * sx, 37f * sy),
                    end = Offset(37f * sx, 31f * sy),
                    strokeWidth = 2.6f * sx,
                    cap = StrokeCap.Round
                )

                val shield = Path().apply {
                    moveTo(15f * sx, 13f * sy)
                    lineTo(33f * sx, 13f * sy)
                    lineTo(33f * sx, 25f * sy)
                    quadraticTo(33f * sx, 35f * sy, 24f * sx, 40f * sy)
                    quadraticTo(15f * sx, 35f * sy, 15f * sx, 25f * sy)
                    close()
                }
                drawPath(
                    path = shield,
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFFA8182C), Color(0xFF660C18))
                    )
                )
                drawPath(
                    path = shield,
                    color = Color(0xFFD8B05E),
                    style = Stroke(width = 2.2f * sx)
                )

                drawLine(
                    color = Color(0xFFE8D09A),
                    start = Offset(24f * sx, 16f * sy),
                    end = Offset(24f * sx, 35f * sy),
                    strokeWidth = 2.4f * sx,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color(0xFFE8D09A),
                    start = Offset(18f * sx, 23f * sy),
                    end = Offset(30f * sx, 23f * sy),
                    strokeWidth = 2.4f * sx,
                    cap = StrokeCap.Round
                )
            }

            AwardType.METROPOLIS -> {
                val spire = Path().apply {
                    moveTo(9f * sx, 40f * sy)
                    lineTo(9f * sx, 21f * sy)
                    lineTo(15f * sx, 14f * sy)
                    lineTo(20f * sx, 21f * sy)
                    lineTo(24f * sx, 7f * sy)
                    lineTo(28f * sx, 21f * sy)
                    lineTo(33f * sx, 14f * sy)
                    lineTo(39f * sx, 21f * sy)
                    lineTo(39f * sx, 40f * sy)
                    close()
                }
                drawPath(
                    path = spire,
                    brush = Brush.verticalGradient(listOf(Color(0xFFD9A648), Color(0xFF916724)))
                )
                drawPath(spire, color = Color(0xFFF0DFB8), style = Stroke(width = 1.6f * sx))
            }

            AwardType.DEFENDER_OF_CATAN -> {
                val shield = Path().apply {
                    moveTo(12f * sx, 10f * sy)
                    lineTo(36f * sx, 10f * sy)
                    lineTo(36f * sx, 25f * sy)
                    quadraticTo(36f * sx, 36f * sy, 24f * sx, 42f * sy)
                    quadraticTo(12f * sx, 36f * sy, 12f * sx, 25f * sy)
                    close()
                }
                drawPath(
                    path = shield,
                    brush = Brush.verticalGradient(listOf(Color(0xFF477894), Color(0xFF233F52)))
                )
                drawPath(shield, color = Color(0xFFD8B05E), style = Stroke(width = 2.2f * sx))
                drawCircle(Color(0xFFE8D09A), radius = 5.5f * sx, center = Offset(24f * sx, 23f * sy))
            }

            AwardType.FOREIGN_ISLAND -> {
                val hull = Path().apply {
                    moveTo(8f * sx, 31f * sy)
                    lineTo(40f * sx, 31f * sy)
                    lineTo(34f * sx, 39f * sy)
                    lineTo(14f * sx, 39f * sy)
                    close()
                }
                drawPath(hull, color = Color(0xFF3E291D))
                drawPath(hull, color = Color(0xFFD8B05E), style = Stroke(width = 1.6f * sx))
                val sail = Path().apply {
                    moveTo(23f * sx, 9f * sy)
                    lineTo(36f * sx, 28f * sy)
                    lineTo(23f * sx, 28f * sy)
                    close()
                }
                drawPath(sail, color = Color(0xFFDCD1BC))
                drawPath(sail, color = Color(0xFFB3863B), style = Stroke(width = 1.4f * sx))
            }

            AwardType.HARBORMASTER -> {
                // Forged nautical anchor in moonlit sea-steel and tarnished brass
                drawCircle(
                    color = Color(0xFF5FA2B3),
                    radius = 5f * sx,
                    center = Offset(24f * sx, 12f * sy),
                    style = Stroke(width = 2.6f * sx)
                )
                drawLine(
                    color = Color(0xFFD8B05E),
                    start = Offset(24f * sx, 17f * sy),
                    end = Offset(24f * sx, 38f * sy),
                    strokeWidth = 3f * sx
                )
                drawLine(
                    color = Color(0xFFD8B05E),
                    start = Offset(15f * sx, 22f * sy),
                    end = Offset(33f * sx, 22f * sy),
                    strokeWidth = 2.6f * sx
                )
                val flukes = Path().apply {
                    moveTo(12f * sx, 30f * sy)
                    quadraticTo(14f * sx, 40f * sy, 24f * sx, 40f * sy)
                    quadraticTo(34f * sx, 40f * sy, 36f * sx, 30f * sy)
                }
                drawPath(flukes, color = Color(0xFF5FA2B3), style = Stroke(width = 3f * sx))
            }
        }
    }
}

@Composable
private fun FloatingHudVpDeltaItem(
    pop: HudVpDeltaPop,
    anchorScreen: Offset
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(pop.id) {
        progress.animateTo(1f, tween(2400, easing = FastOutSlowInEasing))
    }

    val density = LocalDensity.current
    val baseLiftPx = with(density) { 10.dp.toPx() }
    val travelLiftPx = with(density) { 28.dp.toPx() }
    val halfW = with(density) { 46.dp.toPx() }
    val halfH = with(density) { 14.dp.toPx() }
    val isGain = pop.deltaVp > 0

    Row(
        modifier = Modifier
            .graphicsLayer {
                val t = progress.value
                val floatOffsetPx = baseLiftPx + travelLiftPx * t
                translationX = anchorScreen.x - halfW
                translationY = anchorScreen.y + floatOffsetPx - halfH
                alpha = when {
                    t < 0.12f -> (t / 0.12f).coerceIn(0f, 1f)
                    t > 0.78f -> ((1f - t) / 0.22f).coerceIn(0f, 1f)
                    else -> 1f
                }
                val sc = when {
                    t < 0.16f -> 0.7f + 0.45f * (t / 0.16f)
                    t < 0.28f -> 1.15f - 0.15f * ((t - 0.16f) / 0.12f)
                    else -> 1f
                }
                scaleX = sc
                scaleY = sc
            }
            .clip(AncientShapes.Small)
            .background(if (isGain) Amber400 else Rose600)
            .border(
                width = 1.dp,
                color = if (isGain) BronzeGoldTrim else Color(0xFFFECDD3),
                shape = AncientShapes.Small
            )
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        pop.glyph?.let { g ->
            AncientGlyphIcon(
                glyph = g,
                tint = if (isGain) Slate950 else Color.White,
                size = 11.dp
            )
        }
        Text(
            text = pop.label,
            color = if (isGain) Slate950 else Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun FlyingResourceCardItem(
    anim: FlyingResourceCardAnim,
    fromScreen: Offset,
    toScreen: Offset
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(anim.id) {
        progress.animateTo(1f, tween(anim.durationMs, easing = LinearEasing))
    }

    val isCommodity = anim.commodity != null
    val arcSpread = if (isCommodity) 36f else 24f
    val ctrlX = (fromScreen.x + toScreen.x) / 2f + if (fromScreen.x < toScreen.x) -arcSpread else arcSpread
    val ctrlY = min(fromScreen.y, toScreen.y) - (if (isCommodity) 86f else 64f)
    val density = LocalDensity.current
    val halfW = with(density) { 29.dp.toPx() }
    val halfH = with(density) { 36.dp.toPx() }

    val comm = anim.commodity
    val res = anim.resource

    if (comm != null) {
        val commAccent = gothicCommodityAccent(comm)
        Box(
            modifier = Modifier
                .size(width = 58.dp, height = 72.dp)
                .graphicsLayer {
                    val t = progress.value
                    val e = 1f - (1f - t).pow(3)
                    val inv = 1f - e
                    val x = inv * inv * fromScreen.x + 2f * inv * e * ctrlX + e * e * toScreen.x
                    val y = inv * inv * fromScreen.y + 2f * inv * e * ctrlY + e * e * toScreen.y
                    val sinPi = sin(t * PI).toFloat()
                    val sc = 0.68f + sinPi * 0.46f + (1f - sinPi) * 0.24f
                    translationX = x - halfW
                    translationY = y - halfH
                    scaleX = sc
                    scaleY = sc
                    alpha = if (t > 0.88f) ((1f - t) / 0.12f).coerceIn(0f, 1f) else 1f
                    shadowElevation = 10f
                }
                .clip(AncientShapes.Button)
                .background(ObsidianMatteDeep)
                .border(1.6.dp, commAccent.copy(alpha = 0.90f), AncientShapes.Button),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = gothicCommodityArtDrawable(comm)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5809070D),
                                Color(0xA409070D),
                                Color(0xDA09070D)
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "COMMODITY",
                    fontFamily = CinzelFontFamily,
                    color = BronzeGoldTrim,
                    fontSize = 5.8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.35.sp
                )
                CommodityEmblem(commodity = comm, size = 27.dp)
                Text(
                    text = comm.displayName.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Amber200,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.25.sp
                )
            }
        }
    } else if (res != null) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 70.dp)
                .graphicsLayer {
                    val t = progress.value
                    val e = 1f - (1f - t).pow(3)
                    val inv = 1f - e
                    val x = inv * inv * fromScreen.x + 2f * inv * e * ctrlX + e * e * toScreen.x
                    val y = inv * inv * fromScreen.y + 2f * inv * e * ctrlY + e * e * toScreen.y
                    val sinPi = sin(t * PI).toFloat()
                    val sc = 0.68f + sinPi * 0.46f + (1f - sinPi) * 0.24f
                    translationX = x - halfW
                    translationY = y - halfH
                    scaleX = sc
                    scaleY = sc
                    alpha = if (t > 0.88f) ((1f - t) / 0.12f).coerceIn(0f, 1f) else 1f
                    shadowElevation = 8f
                }
                .clip(AncientShapes.Button)
                .background(ObsidianMatteDeep)
                .border(1.5.dp, res.gradTop.copy(alpha = 0.85f), AncientShapes.Button),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = gothicResourceArtDrawable(res)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5509070D),
                                Color(0x9E09070D),
                                Color(0xD209070D)
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                ResourceEmblem(resource = res, size = 28.dp)
                Text(
                    text = res.displayName.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Amber200,
                    fontSize = 7.8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.25.sp
                )
            }
        }
    }
}

@Composable
private fun FlyingStealCardItem(
    anim: FlyingStealCardAnim,
    fromScreen: Offset,
    toScreen: Offset,
    localSeatId: Int
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(anim.id) {
        progress.animateTo(1f, tween(anim.durationMs, easing = LinearEasing))
    }

    val ctrlX = (fromScreen.x + toScreen.x) / 2f
    val ctrlY = min(fromScreen.y, toScreen.y) - 90f
    val density = LocalDensity.current
    val halfW = with(density) { 34.dp.toPx() }
    val halfH = with(density) { 44.dp.toPx() }
    val showResourceFront by remember(anim.id, anim.showFace, anim.victimId, localSeatId) {
        androidx.compose.runtime.derivedStateOf {
            anim.showFace && (anim.victimId == localSeatId || progress.value > 0.35f)
        }
    }

    Box(
        modifier = Modifier
            .size(width = 68.dp, height = 88.dp)
            .graphicsLayer {
                val t = progress.value
                val e = 1f - (1f - t).pow(3)
                val inv = 1f - e
                val x = inv * inv * fromScreen.x + 2f * inv * e * ctrlX + e * e * toScreen.x
                val y = inv * inv * fromScreen.y + 2f * inv * e * ctrlY + e * e * toScreen.y
                val sc = 0.8f + sin(t * PI).toFloat() * 0.45f
                translationX = x - halfW
                translationY = y - halfH
                scaleX = sc
                scaleY = sc
            }
            .clip(AncientShapes.Button)
            .background(ObsidianMatteDeep)
            .border(
                width = 1.5.dp,
                color = if (showResourceFront) anim.resource.gradTop.copy(alpha = 0.88f) else Rose600.copy(alpha = 0.85f),
                shape = AncientShapes.Button
            ),
        contentAlignment = Alignment.Center
    ) {
        if (showResourceFront) {
            Image(
                painter = painterResource(id = gothicResourceArtDrawable(anim.resource)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5209070D),
                                Color(0x9C09070D),
                                Color(0xD609070D)
                            )
                        )
                    )
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ResourceEmblem(resource = anim.resource, size = 32.dp)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = anim.resource.displayName.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Amber200,
                    fontSize = 8.6.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.3.sp
                )
            }
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_parchment_card_texture),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xB809070D),
                                Color(0xCC180A10),
                                Color(0xDC09070D)
                            )
                        )
                    )
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.ROBBER,
                    tint = BronzeGoldTrim,
                    size = 24.dp
                )
                Text(
                    text = "STOLEN",
                    fontFamily = CinzelFontFamily,
                    color = Amber300,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

/**
 * Tactile tabletop discard fan: miniature resource cards fan gently out of the bottom hand dock
 * and drift back toward the supply pile before fading away.
 */
@Composable
private fun DiscardCardFanItem(
    anim: DiscardFanAnim,
    origin: Offset
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(anim.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = anim.durationMs, easing = FastOutSlowInEasing)
        )
    }
    val cards = remember(anim.id) {
        anim.resources.take(5).ifEmpty { listOf(ResourceType.LUMBER, ResourceType.BRICK, ResourceType.GRAIN) }
    }
    val count = cards.size
    val density = LocalDensity.current
    val halfW = with(density) { 26.dp.toPx() }
    val halfH = with(density) { 35.dp.toPx() }
    val liftPx = with(density) { 126.dp.toPx() }
    val spreadPx = with(density) { 46.dp.toPx() }

    cards.forEachIndexed { idx, res ->
        val centered = idx - (count - 1) / 2f
        val delayFrac = (idx * 0.06f).coerceAtMost(0.24f)

        Box(
            modifier = Modifier
                .size(width = 52.dp, height = 70.dp)
                .graphicsLayer {
                    val localT = ((progress.value - delayFrac) / (1f - delayFrac)).coerceIn(0f, 1f)
                    val x = origin.x + centered * spreadPx * (0.45f + localT * 0.75f)
                    val y = origin.y - liftPx * localT + (centered * centered) * 6f
                    val rot = centered * (8f + localT * 10f)
                    val alphaVal = when {
                        localT < 0.14f -> localT / 0.14f
                        localT > 0.68f -> ((1f - localT) / 0.32f).coerceIn(0f, 1f)
                        else -> 1f
                    }
                    val sc = 0.88f + (1f - localT) * 0.14f
                    translationX = x - halfW
                    translationY = y - halfH
                    rotationZ = rot
                    scaleX = sc
                    scaleY = sc
                    alpha = alphaVal
                    shadowElevation = 8f
                }
                .clip(AncientShapes.Button)
                .background(ObsidianMatteDeep)
                .border(1.3.dp, res.gradTop.copy(alpha = 0.82f), AncientShapes.Button),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = gothicResourceArtDrawable(res)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x5A09070D),
                                Color(0xA409070D),
                                Color(0xD809070D)
                            )
                        )
                    )
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ResourceEmblem(resource = res, size = 24.dp)
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = res.displayName.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Amber200,
                    fontSize = 7.3.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.2.sp,
                    maxLines = 1
                )
            }
        }
    }
}

