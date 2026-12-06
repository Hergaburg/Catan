package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AncientGlyph
import com.example.model.CommodityType
import com.example.model.OpponentCardAlertState
import com.example.model.ProgressCardDeck
import com.example.model.ResourceType
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.Emerald400
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose500
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Violet400
import com.example.ui.theme.Violet800
import com.example.ui.theme.Violet900

/**
 * Prominent dramatic overlay shown whenever an AI opponent plays a Development Card
 * or Cities & Knights Progress Card directly targeting or affecting the local player.
 * Pauses the AI turn until acknowledged so card effects are never missed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OpponentCardAlertOverlay(
    alert: OpponentCardAlertState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scaleAnim = remember(alert.id) { Animatable(0.82f) }
    LaunchedEffect(alert.id) {
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.72f,
                stiffness = Spring.StiffnessMedium
            )
        )
    }

    val cardAccentColor = alert.progressDeck?.accentColor ?: Violet400
    val cardTopColor = when (alert.progressDeck) {
        ProgressCardDeck.TRADE -> Color(0xFF6B3A08)
        ProgressCardDeck.POLITICS -> Color(0xFF103F66)
        ProgressCardDeck.SCIENCE -> Color(0xFF0A523B)
        null -> Violet800
    }
    val cardMidColor = alert.progressDeck?.bgColor ?: Violet900
    val categoryLabel = alert.progressDeck?.let { deck ->
        stringResource(R.string.opponent_card_alert_progress_badge, deck.displayName.uppercase())
    } ?: stringResource(R.string.opponent_card_alert_dev_badge)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    0.0f to Color(0xFF17110D).copy(alpha = 0.80f),
                    0.75f to Color(0xFF0B0807).copy(alpha = 0.86f),
                    1.0f to Color(0xFF241214).copy(alpha = 0.90f)
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
            .testTag("opponent_card_alert_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 580.dp

        val attackerHeaderPill: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(Rose950.copy(alpha = 0.92f))
                    .border(1.1.dp, Rose400, AncientShapes.Small)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(alert.actorTokenColor.color)
                        .border(1.1.dp, alert.actorTokenColor.outline, CircleShape)
                )
                Text(
                    text = stringResource(
                        R.string.opponent_card_alert_header,
                        alert.actorName.uppercase()
                    ),
                    fontFamily = CinzelFontFamily,
                    color = Color(0xFFFECDD3),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        val playedCardShowcase: @Composable (Modifier) -> Unit = { cardMod ->
            Column(
                modifier = cardMod
                    .clip(AncientShapes.Button)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(cardTopColor, cardMidColor, ObsidianMatteDeep)
                        )
                    )
                    .border(1.6.dp, BronzeGoldTrim, AncientShapes.Button)
                    .padding(horizontal = 14.dp, vertical = if (isLandscape) 10.dp else 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(if (isLandscape) 5.dp else 7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep.copy(alpha = 0.88f))
                        .border(0.9.dp, cardAccentColor, AncientShapes.Micro)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = categoryLabel,
                        color = cardAccentColor,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (isLandscape) 42.dp else 50.dp)
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteDeep.copy(alpha = 0.9f))
                        .border(1.5.dp, cardAccentColor, AncientShapes.Small),
                    contentAlignment = Alignment.Center
                ) {
                    AncientGlyphIcon(
                        glyph = alert.cardGlyph,
                        tint = cardAccentColor,
                        size = if (isLandscape) 25.dp else 30.dp,
                        contentDescription = alert.cardTitle
                    )
                }

                Text(
                    text = alert.cardTitle.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Color.White,
                    fontSize = if (isLandscape) 14.5.sp else 16.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = alert.cardDescription,
                    color = Slate200,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 15.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        val impactBreakdownBox: @Composable () -> Unit = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(Rose950.copy(alpha = 0.72f))
                    .border(1.2.dp, Rose500.copy(alpha = 0.85f), AncientShapes.Small)
                    .padding(horizontal = 12.dp, vertical = if (isLandscape) 8.dp else 10.dp)
                    .testTag("opponent_card_alert_impact_box"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = stringResource(R.string.opponent_card_alert_impact_header),
                    color = Rose400,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp
                )

                Text(
                    text = alert.impactSummary,
                    color = Slate100,
                    fontSize = if (isLandscape) 12.sp else 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center
                )

                val hasPills = alert.lostResources.isNotEmpty() ||
                    alert.lostCommodities.isNotEmpty() ||
                    alert.gainedResources.isNotEmpty() ||
                    alert.stolenProgressCard != null ||
                    !alert.boardImpactLabel.isNullOrBlank()

                if (hasPills) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ResourceType.entries.forEach { res ->
                            val qty = alert.lostResources[res] ?: 0
                            if (qty > 0) {
                                AlertResourceDeltaPill(resource = res, delta = -qty)
                            }
                        }
                        CommodityType.entries.forEach { comm ->
                            val qty = alert.lostCommodities[comm] ?: 0
                            if (qty > 0) {
                                AlertCommodityDeltaPill(commodity = comm, delta = -qty)
                            }
                        }
                        ResourceType.entries.forEach { res ->
                            val qty = alert.gainedResources[res] ?: 0
                            if (qty > 0) {
                                AlertResourceDeltaPill(resource = res, delta = qty)
                            }
                        }
                        val stolenCard = alert.stolenProgressCard
                        if (stolenCard != null) {
                            Row(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(1.dp, Rose400, AncientShapes.Micro)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = stolenCard.glyph,
                                    tint = stolenCard.deck.accentColor,
                                    size = 13.dp
                                )
                                Text(
                                    text = stringResource(
                                        R.string.opponent_card_alert_stolen_card,
                                        stolenCard.displayName,
                                        stolenCard.deck.displayName
                                    ),
                                    color = Color(0xFFFECDD3),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        if (!alert.boardImpactLabel.isNullOrBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(1.dp, Amber400, AncientShapes.Micro)
                                    .padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = alert.cardGlyph,
                                    tint = Amber300,
                                    size = 13.dp
                                )
                                Text(
                                    text = alert.boardImpactLabel,
                                    color = Amber200,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        val dismissButton: @Composable () -> Unit = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(AncientShapes.Button)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(Rose600, Color(0xFFB91C1C))
                        )
                    )
                    .border(1.2.dp, Rose400, AncientShapes.Button)
                    .clickable(onClick = onDismiss)
                    .testTag("btn_opponent_card_alert_dismiss")
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.opponent_card_alert_dismiss),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }
        }

        Surface(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 600.dp else 344.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    val s = scaleAnim.value
                    scaleX = s
                    scaleY = s
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            shape = AncientShapes.Panel,
            color = ObsidianMattePanel,
            border = BorderStroke(2.dp, Rose500),
            shadowElevation = 24.dp
        ) {
            val bgBrush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF2B1015),
                    ObsidianMatteSelected,
                    ObsidianMatteDeep
                )
            )
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .background(bgBrush)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    playedCardShowcase(Modifier.weight(0.95f))
                    Column(
                        modifier = Modifier.weight(1.05f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        attackerHeaderPill()
                        impactBreakdownBox()
                        dismissButton()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .background(bgBrush)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    attackerHeaderPill()
                    playedCardShowcase(Modifier.fillMaxWidth())
                    impactBreakdownBox()
                    dismissButton()
                }
            }
        }
    }
}

@Composable
private fun AlertResourceDeltaPill(
    resource: ResourceType,
    delta: Int
) {
    val isLoss = delta < 0
    val borderColor = if (isLoss) Rose400 else Emerald400
    val textColor = if (isLoss) Color(0xFFFECDD3) else Color(0xFFD1FAE5)
    val prefix = if (isLoss) "" else "+"

    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(ObsidianMatteDeep)
            .border(1.dp, borderColor, AncientShapes.Micro)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ResourceEmblem(resource = resource, size = 14.dp)
        Text(
            text = "$prefix$delta ${resource.displayName}",
            color = textColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun AlertCommodityDeltaPill(
    commodity: CommodityType,
    delta: Int
) {
    val isLoss = delta < 0
    val borderColor = if (isLoss) Rose400 else Emerald400
    val textColor = if (isLoss) Color(0xFFFECDD3) else Color(0xFFD1FAE5)
    val prefix = if (isLoss) "" else "+"

    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(commodity.bgColor)
            .border(1.dp, borderColor, AncientShapes.Micro)
            .padding(horizontal = 7.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        CommodityEmblem(commodity = commodity, size = 14.dp)
        Text(
            text = "$prefix$delta ${commodity.displayName}",
            color = textColor,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}
