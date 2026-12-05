package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundSynthesizer
import com.example.domain.ExpansionRulesEngine
import com.example.model.AncientGlyph
import com.example.model.BuildingType
import com.example.model.CityImprovementTierInfo
import com.example.model.CityImprovementTrack
import com.example.model.CommodityDeltaPop
import com.example.model.CommodityType
import com.example.model.MetropolisClaim
import com.example.model.PlayerHarvestSummary
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardRevealState
import com.example.model.ResourceType
import com.example.model.RollHarvestBannerState
import com.example.model.paletteFor
import com.example.ui.haptics.TactilePulse
import com.example.ui.haptics.rememberAncientHaptics
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.CinzelFontFamily
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel
import kotlin.math.roundToInt

/**
 * Slim floating non-blocking Roll Harvest Strip shown after non-7 dice rolls.
 * Displays the rolled dice badge inline with every Resource & Commodity earned by the local player
 * (or a compact single-line status note), optional C&K event note, and ultra-compact rival chips.
 * Tapping anywhere dismisses early.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RollHarvestBannerOverlay(
    banner: RollHarvestBannerState,
    players: List<PlayerState>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val localSummary = banner.localSummary
    val localHasHarvest = (localSummary?.totalCards ?: 0) > 0
    val borderAccent = when {
        localHasHarvest -> BronzeGoldTrim
        banner.aqueductReadyForLocal -> Emerald400
        banner.blockedByRobber -> Rose400
        else -> BronzeHairline
    }

    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .clickable(onClick = onDismiss)
            .testTag("roll_harvest_banner"),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel.copy(alpha = 0.94f),
        border = BorderStroke(1.1.dp, borderAccent),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianMatteSelected.copy(alpha = 0.90f),
                            ObsidianMattePanel.copy(alpha = 0.95f)
                        )
                    )
                )
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Primary Compact Strip: Rolled Dice Pill + Inline Local Gains (or 1-line status) + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteDeep)
                        .border(0.9.dp, BronzeHairlineBright, AncientShapes.Small)
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DieFaceCanvas(value = banner.die1, isRed = false, size = 12.dp)
                    if (banner.eventDie != null) {
                        Row(
                            modifier = Modifier
                                .clip(AncientShapes.Micro)
                                .background(Color(0xFF991B1B))
                                .border(0.8.dp, Color(0xFFFCA5A5), AncientShapes.Micro)
                                .padding(horizontal = 3.5.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.5.dp)
                        ) {
                            DieFaceCanvas(value = banner.die2, isRed = true, size = 11.dp)
                            Text(
                                text = stringResource(R.string.dice_label_red_value, banner.die2),
                                color = Color.White,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                        EventDieCanvas(face = banner.eventDie, size = 13.dp)
                    } else {
                        DieFaceCanvas(value = banner.die2, isRed = true, size = 12.dp)
                    }
                    Text(
                        text = "${banner.rollSum}",
                        color = Amber300,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                if (localHasHarvest && localSummary != null) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        ResourceType.entries.forEach { res ->
                            val qty = localSummary.resources[res] ?: 0
                            if (qty > 0) {
                                HarvestResourcePill(resource = res, count = qty)
                            }
                        }
                        CommodityType.entries.forEach { comm ->
                            val qty = localSummary.commodities[comm] ?: 0
                            if (qty > 0) {
                                HarvestCommodityPill(commodity = comm, count = qty)
                            }
                        }
                        if (localSummary.goldPicks > 0) {
                            HarvestGoldPill(picks = localSummary.goldPicks)
                        }
                        if (localSummary.fishTokensDrawn.isNotEmpty()) {
                            HarvestFishPill(tokens = localSummary.fishTokensDrawn)
                        }
                    }
                } else {
                    val statusColor = when {
                        banner.aqueductReadyForLocal -> Emerald400
                        banner.blockedByRobber -> Rose400
                        else -> Slate300
                    }
                    val statusGlyph = when {
                        banner.aqueductReadyForLocal -> AncientGlyph.SCIENCE_GEAR
                        banner.blockedByRobber -> AncientGlyph.ROBBER
                        else -> AncientGlyph.DICE
                    }
                    val statusMsg = when {
                        banner.aqueductReadyForLocal -> "Aqueduct: +1 free resource"
                        banner.blockedByRobber -> "Blocked by Robber"
                        else -> "No tiles hit"
                    }
                    Row(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AncientGlyphIcon(glyph = statusGlyph, tint = statusColor, size = 11.dp)
                        Text(
                            text = statusMsg,
                            color = statusColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                AncientGlyphIcon(
                    glyph = AncientGlyph.CLOSE,
                    tint = Slate400,
                    size = 11.dp,
                    contentDescription = "Dismiss harvest banner"
                )
            }

            // Optional slim Cities & Knights Event Die note
            if (!banner.eventNote.isNullOrBlank()) {
                val evTint = banner.eventDie?.accentColor ?: BronzeGoldTrim
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep.copy(alpha = 0.85f))
                        .border(0.7.dp, evTint.copy(alpha = 0.5f), AncientShapes.Micro)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = banner.eventDie?.glyph ?: AncientGlyph.DICE,
                        tint = evTint,
                        size = 10.dp
                    )
                    Text(
                        text = banner.eventNote,
                        color = Slate100,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Optional compact rival gains row
            if (banner.otherSummaries.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    banner.otherSummaries.forEach { rival ->
                        RivalHarvestMiniChip(summary = rival, players = players)
                    }
                }
            }
        }
    }
}

/**
 * Highlighted City Gate Progress Card Reveal Popup shown whenever the Red Die + Event Die
 * matches the local player's City Improvement track and draws a Progress Card.
 */
@Composable
fun ProgressCardRevealOverlay(
    reveal: ProgressCardRevealState,
    onDismiss: () -> Unit,
    onViewCards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val card = reveal.card
    val deck = card.deck
    val track = deck.track
    val scaleAnim = remember(reveal.id) { Animatable(0.86f) }

    LaunchedEffect(reveal.id) {
        scaleAnim.animateTo(1f, tween(240, easing = FastOutSlowInEasing))
    }

    val cardTopColor = when (deck) {
        ProgressCardDeck.TRADE -> Color(0xFF6B3A08)
        ProgressCardDeck.POLITICS -> Color(0xFF103F66)
        ProgressCardDeck.SCIENCE -> Color(0xFF0A523B)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090706).copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp)
            .testTag("progress_card_reveal_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 580.dp
        val cardFaceContent: @Composable (Modifier) -> Unit = { faceMod ->
            Box(
                modifier = faceMod
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteDeep)
                    .border(1.6.dp, BronzeGoldTrim, AncientShapes.Button)
            ) {
                Image(
                    painter = painterResource(id = gothicCommodityArtDrawable(track.commodity)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.56f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    cardTopColor.copy(alpha = 0.54f),
                                    Color(0xBB0A0810),
                                    Color(0xEC09070D)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = if (isLandscape) 10.dp else 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 6.dp else 8.dp)
                ) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep.copy(alpha = 0.85f))
                        .border(0.9.dp, deck.accentColor, AncientShapes.Micro)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = stringResource(
                            R.string.progress_reveal_deck_badge,
                            deck.displayName.uppercase()
                        ),
                        color = deck.accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(if (isLandscape) 44.dp else 54.dp)
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteDeep.copy(alpha = 0.88f))
                        .border(1.5.dp, deck.accentColor, AncientShapes.Small),
                    contentAlignment = Alignment.Center
                ) {
                    AncientGlyphIcon(
                        glyph = card.glyph,
                        tint = deck.accentColor,
                        size = if (isLandscape) 26.dp else 32.dp,
                        contentDescription = card.displayName
                    )
                }

                Text(
                    text = card.displayName.uppercase(),
                    fontFamily = CinzelFontFamily,
                    color = Color.White,
                    fontSize = if (isLandscape) 14.5.sp else 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp,
                    textAlign = TextAlign.Center
                )

                if (card.isVictoryPoint) {
                    Box(
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .background(Amber400)
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.progress_reveal_vp_faceup_badge),
                            color = Slate950,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.4.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Text(
                    text = card.description,
                    color = Slate200,
                    fontSize = if (isLandscape) 11.5.sp else 12.sp,
                    fontWeight = FontWeight.Medium,
                    lineHeight = if (isLandscape) 15.5.sp else 16.5.sp,
                    textAlign = TextAlign.Center
                )

                if (reveal.holdsOverLimitAfterDraw && !isLandscape) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep.copy(alpha = 0.92f))
                            .border(1.dp, Amber400, AncientShapes.Small)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("progress_reveal_over_limit_banner")
                    ) {
                        Text(
                            text = stringResource(R.string.progress_reveal_over_limit_note),
                            color = Amber200,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 14.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                }
            }
        }

        val triggerPillContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteDeep)
                    .border(1.dp, deck.accentColor.copy(alpha = 0.75f), AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val customTrigger = reveal.customTriggerLabel
                if (customTrigger != null) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.SHIELD,
                        tint = Emerald400,
                        size = 16.dp,
                        contentDescription = "Barbarian defense reward"
                    )
                    Text(
                        text = customTrigger,
                        color = Slate100,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                } else {
                    EventDieCanvas(face = reveal.eventDie, size = 18.dp)
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .background(Color(0xFF991B1B))
                            .border(0.8.dp, Color(0xFFFCA5A5), AncientShapes.Micro)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        DieFaceCanvas(value = reveal.redDie, isRed = true, size = 12.dp)
                        Text(
                            text = stringResource(R.string.dice_label_red_value, reveal.redDie),
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = stringResource(
                            R.string.progress_reveal_trigger,
                            reveal.eventDie.displayName,
                            reveal.redDie,
                            track.displayName,
                            reveal.playerTrackLevel
                        ),
                        color = Slate100,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2
                    )
                }
            }
        }

        val actionRowContent: @Composable () -> Unit = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised)
                        .border(1.dp, BronzeHairlineBright, AncientShapes.Button)
                        .clickable(onClick = onViewCards)
                        .testTag("btn_reveal_view_cards")
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.progress_reveal_view_cards),
                        color = Amber200,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(Amber400)
                        .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                        .clickable(onClick = onDismiss)
                        .testTag("btn_reveal_got_it")
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.progress_reveal_got_it),
                        color = Slate950,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }

        Surface(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 580.dp else 330.dp)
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
            border = BorderStroke(1.8.dp, deck.accentColor),
            shadowElevation = 24.dp
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(ObsidianMatteSelected, ObsidianMatteDeep)
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    cardFaceContent(Modifier.weight(1f))
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = reveal.customHeaderLabel ?: stringResource(R.string.progress_reveal_header),
                            fontFamily = CinzelFontFamily,
                            color = Amber300,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp,
                            textAlign = TextAlign.Center
                        )
                        triggerPillContent()
                        if (reveal.holdsOverLimitAfterDraw) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(AncientShapes.Small)
                                    .background(ObsidianMatteDeep.copy(alpha = 0.92f))
                                    .border(1.dp, Amber400, AncientShapes.Small)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("progress_reveal_over_limit_banner")
                            ) {
                                Text(
                                    text = stringResource(R.string.progress_reveal_over_limit_note),
                                    color = Amber200,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 13.5.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                        actionRowContent()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    ObsidianMatteSelected,
                                    ObsidianMatteDeep
                                )
                            )
                        )
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = reveal.customHeaderLabel ?: stringResource(R.string.progress_reveal_header),
                        fontFamily = CinzelFontFamily,
                        color = Amber300,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        textAlign = TextAlign.Center
                    )
                    triggerPillContent()
                    cardFaceContent(Modifier.fillMaxWidth())
                    actionRowContent()
                }
            }
        }
    }
}

@Composable
private fun HarvestResourcePill(
    resource: ResourceType,
    count: Int
) {
    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(
                Brush.horizontalGradient(
                    colors = listOf(resource.gradMid, resource.gradBottom)
                )
            )
            .border(0.9.dp, BronzeGoldTrim.copy(alpha = 0.85f), AncientShapes.Micro)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        ResourceEmblem(resource = resource, size = 13.dp)
        Text(
            text = "+$count ${resource.displayName}",
            color = Color.White,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun HarvestCommodityPill(
    commodity: CommodityType,
    count: Int
) {
    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(commodity.bgColor)
            .border(1.dp, commodity.accentColor, AncientShapes.Micro)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        CommodityEmblem(commodity = commodity, size = 13.dp)
        Text(
            text = "+$count ${commodity.displayName}",
            color = commodity.accentColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun HarvestGoldPill(picks: Int) {
    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(Color(0xFF422006))
            .border(1.dp, Amber400, AncientShapes.Micro)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        AncientGlyphIcon(glyph = AncientGlyph.GOLD_COIN, tint = Amber300, size = 12.dp)
        Text(
            text = "+$picks Gold",
            color = Amber200,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun HarvestFishPill(tokens: List<Int>) {
    val fishTotal = tokens.sum()
    val label = if (tokens.size > 1) "+$fishTotal Fish (${tokens.size})" else "+$fishTotal Fish"
    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(Color(0xFF0A3A40))
            .border(1.dp, Color(0xFF14B8A6), AncientShapes.Micro)
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        AncientGlyphIcon(glyph = AncientGlyph.FISH, tint = Color(0xFF5EEAD4), size = 12.dp)
        Text(
            text = label,
            color = Color(0xFFCCFBF1),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun RivalHarvestMiniChip(
    summary: PlayerHarvestSummary,
    players: List<PlayerState>
) {
    val pal = players.paletteFor(summary.playerId)
    val parts = buildList {
        ResourceType.entries.forEach { res ->
            val n = summary.resources[res] ?: 0
            if (n > 0) add("+$n ${res.displayName}")
        }
        CommodityType.entries.forEach { comm ->
            val n = summary.commodities[comm] ?: 0
            if (n > 0) add("+$n ${comm.displayName}")
        }
        if (summary.goldPicks > 0) add("+${summary.goldPicks} Gold")
        if (summary.fishTokensDrawn.isNotEmpty()) add("+${summary.fishTokensDrawn.size} Fish")
    }
    Row(
        modifier = Modifier
            .clip(AncientShapes.Micro)
            .background(ObsidianMatteDeep.copy(alpha = 0.88f))
            .border(0.7.dp, BronzeHairlineDim, AncientShapes.Micro)
            .padding(horizontal = 5.dp, vertical = 1.5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(pal.color)
                .border(0.7.dp, pal.outline, CircleShape)
        )
        Text(
            text = "${summary.playerName}: ${parts.joinToString(", ")}",
            color = Slate300,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Dual-purpose Cities & Knights Dock Strip showing live Cloth / Coin / Paper commodity balances,
 * synchronized harvest glow + floating +1 pops, AND 5-pip City Improvement track progress with
 * Metropolis crowns and upgrade-ready indicators.
 */
@Composable
private fun rememberCkDockGlowPulse(): Float {
    val infiniteTransition = rememberInfiniteTransition(label = "ck_dock_glow")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(580, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ck_glow_alpha"
    )
    return pulseAlpha
}

private fun commodityCardGradient(commodity: CommodityType): Triple<Color, Color, Color> = when (commodity) {
    CommodityType.CLOTH -> Triple(Color(0xFF78410A), Color(0xFF4A2506), Color(0xFF211003))
    CommodityType.COIN -> Triple(Color(0xFF155382), Color(0xFF0C314E), Color(0xFF071A2B))
    CommodityType.PAPER -> Triple(Color(0xFF0F6449), Color(0xFF073E2D), Color(0xFF041F17))
}

@Composable
fun CityImprovementTrackDockStrip(
    state: AppUiState,
    player: PlayerState,
    canAct: Boolean,
    commodityDeltaPops: List<CommodityDeltaPop>,
    harvestGlowCommodities: Map<CommodityType, Int>,
    paceMultiplier: Float,
    onOpenTrack: (CityImprovementTrack) -> Unit,
    onCommodityCardPositioned: (CommodityType, Offset) -> Unit,
    compact: Boolean = false,
    cardMinHeight: Dp = if (compact) 44.dp else 48.dp,
    emblemSize: Dp = if (compact) 15.dp else 21.dp,
    countFontSize: TextUnit = if (compact) 12.5.sp else 14.5.sp,
    modifier: Modifier = Modifier
) {
    val anyGlowing = harvestGlowCommodities.values.any { it > 0 }
    val pulseAlpha = if (anyGlowing) rememberCkDockGlowPulse() else 1f
    val commTradeRate = ExpansionRulesEngine.getCommodityTradeRate(
        pid = player.id,
        player = player,
        board = state.board,
        buildings = state.buildings
    )

    // 3 Slim Horizontal Chamfered Commodity Cards (Cloth, Coin, Paper)
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CityImprovementTrack.entries.forEach { track ->
            val comm = track.commodity
            val qty = player.commodities[comm] ?: 0
            val level = player.cityImprovements[track] ?: 0
            val ownsMetro = state.metropolises[track]?.ownerId == player.id
            val canUpgrade = canAct && ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = player.id,
                track = track,
                player = player,
                buildings = state.buildings,
                craneDiscountActive = state.craneDiscountActive,
                metropolises = state.metropolises
            )
            val pops = commodityDeltaPops.filter { it.commodity == comm }
            val glowGain = harvestGlowCommodities[comm] ?: 0

            CommodityHandCard(
                track = track,
                commodity = comm,
                count = qty,
                tradeRate = commTradeRate,
                level = level,
                ownsMetropolis = ownsMetro,
                canUpgrade = canUpgrade,
                deltaPops = pops,
                harvestGlowCount = glowGain,
                pulseAlpha = pulseAlpha,
                paceMultiplier = paceMultiplier,
                compact = compact,
                cardMinHeight = cardMinHeight,
                emblemSize = emblemSize,
                countFontSize = countFontSize,
                onClick = { onOpenTrack(track) },
                onPositionedCenter = { center ->
                    onCommodityCardPositioned(comm, center)
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CommodityHandCard(
    track: CityImprovementTrack,
    commodity: CommodityType,
    count: Int,
    tradeRate: Int,
    level: Int,
    ownsMetropolis: Boolean,
    canUpgrade: Boolean,
    deltaPops: List<CommodityDeltaPop>,
    harvestGlowCount: Int,
    pulseAlpha: Float,
    paceMultiplier: Float,
    compact: Boolean,
    cardMinHeight: Dp,
    emblemSize: Dp,
    countFontSize: TextUnit,
    onClick: () -> Unit,
    onPositionedCenter: (Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val isGlowing = harvestGlowCount > 0
    val hasRobbedPop = deltaPops.any { it.isRobbed }
    val scaleAnim = remember { Animatable(1f) }
    val lastCenter = remember(commodity) { floatArrayOf(Float.NaN, Float.NaN) }
    val (gradTop, gradMid, gradBottom) = remember(commodity) { commodityCardGradient(commodity) }
    val heldBrush = remember(commodity) {
        Brush.verticalGradient(colors = listOf(gradTop, gradMid, gradBottom))
    }
    val emptyBrush = remember(commodity) {
        Brush.verticalGradient(colors = listOf(gradMid.copy(alpha = 0.52f), ObsidianMatteDeep))
    }

    LaunchedEffect(deltaPops.size) {
        if (deltaPops.isNotEmpty()) {
            val isGain = deltaPops.any { it.delta > 0 }
            scaleAnim.animateTo(if (isGain) 1.09f else 0.94f, tween(175))
            scaleAnim.animateTo(1f, tween(300))
        }
    }

    val borderColor = when {
        hasRobbedPop -> Rose400
        isGlowing -> BronzeGoldTrim.copy(alpha = pulseAlpha)
        canUpgrade -> BronzeGoldTrim
        count >= 2 -> BronzeHairlineBright
        count == 1 -> commodity.accentColor.copy(alpha = 0.88f)
        level > 0 || ownsMetropolis -> commodity.accentColor.copy(alpha = 0.42f)
        else -> BronzeHairlineDim
    }
    val borderWidth = when {
        hasRobbedPop || isGlowing -> 1.8.dp
        canUpgrade -> 1.5.dp
        count >= 2 -> 1.3.dp
        count == 1 -> 1.1.dp
        else -> 1.dp
    }
    val cardBgBrush = when {
        isGlowing -> Brush.verticalGradient(
            colors = listOf(
                Amber400.copy(alpha = 0.24f * pulseAlpha + 0.10f),
                gradTop,
                gradBottom
            )
        )
        count > 0 -> heldBrush
        else -> emptyBrush
    }

    val a11yDescription = buildString {
        append("${commodity.displayName} commodity, $count in hand, ")
        append("${track.displayName} track level $level of 5")
        if (ownsMetropolis) append(", Metropolis owned")
        if (canUpgrade) append(", upgrade available")
        if (tradeRate < 4) append(", bank trade rate $tradeRate to 1")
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
                if (lastCenter[0].isNaN() ||
                    kotlin.math.abs(cx - lastCenter[0]) > 1f ||
                    kotlin.math.abs(cy - lastCenter[1]) > 1f
                ) {
                    lastCenter[0] = cx
                    lastCenter[1] = cy
                    onPositionedCenter(Offset(cx, cy))
                }
            },
        contentAlignment = Alignment.TopCenter
    ) {
        val commArtId = gothicCommodityArtDrawable(commodity)
        val commAccent = gothicCommodityAccent(commodity)
        if (compact) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = cardMinHeight)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteDeep)
                    .border(
                        width = borderWidth,
                        color = borderColor,
                        shape = AncientShapes.Button
                    )
                    .semantics { contentDescription = a11yDescription }
                    .clickable(onClick = onClick)
                    .testTag("comm_chip_${commodity.name.lowercase()}")
            ) {
                Image(
                    painter = painterResource(id = commArtId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(if (count == 0 && !isGlowing) 0.48f else 0.90f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x6C09070D),
                                    Color(0x9E09070D),
                                    Color(0xDD09070D)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    commAccent.copy(alpha = if (isGlowing) 0.24f else 0.11f),
                                    Color.Transparent,
                                    gradBottom.copy(alpha = 0.24f)
                                )
                            )
                        )
                )
                if (isGlowing) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Amber400.copy(alpha = 0.20f * pulseAlpha))
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.5.dp, vertical = 3.5.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
                ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.alpha(if (count == 0 && !isGlowing) 0.55f else 1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        CommodityEmblem(commodity = commodity, size = emblemSize)
                        Text(
                            text = count.toString(),
                            color = Color.White,
                            fontSize = countFontSize,
                            fontWeight = FontWeight.Black,
                            lineHeight = countFontSize * 1.08f
                        )
                    }
                    when {
                        isGlowing -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(Emerald500)
                                    .border(0.7.dp, BronzeGoldTrim, AncientShapes.Micro)
                                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "+$harvestGlowCount",
                                    color = Slate950,
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 8.sp
                                )
                            }
                        }
                        canUpgrade -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(Amber400)
                                    .border(0.7.dp, BronzeGoldTrim, AncientShapes.Micro)
                                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.commodity_upgrade_badge),
                                    color = Slate950,
                                    fontSize = 6.5.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 8.sp
                                )
                            }
                        }
                        ownsMetropolis -> {
                            AncientGlyphIcon(
                                glyph = AncientGlyph.CROWN,
                                tint = Amber300,
                                size = 9.dp,
                                contentDescription = "${track.displayName} Metropolis owned"
                            )
                        }
                        tradeRate < 4 -> {
                            Text(
                                text = "$tradeRate:1",
                                color = Amber300,
                                fontSize = 6.5.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 8.sp
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (level > 0 || ownsMetropolis || canUpgrade) 0.96f else 0.72f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "L$level",
                        color = if (level > 0) track.accentColor else Slate400,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 8.sp,
                        maxLines = 1
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (step in 1..5) {
                            val filled = level >= step
                            val isMilestone = step == 3 || step == 4
                            Box(
                                modifier = Modifier
                                    .size(
                                        width = if (step == 3) 4.5.dp else 3.5.dp,
                                        height = if (isMilestone) 4.5.dp else 3.5.dp
                                    )
                                    .clip(AncientShapes.Micro)
                                    .background(
                                        when {
                                            filled && step >= 4 && ownsMetropolis -> Amber400
                                            filled -> track.accentColor
                                            else -> ObsidianMatteDeep.copy(alpha = 0.85f)
                                        }
                                    )
                            )
                        }
                    }
                }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = cardMinHeight)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteDeep)
                    .border(
                        width = borderWidth,
                        color = borderColor,
                        shape = AncientShapes.Button
                    )
                    .semantics { contentDescription = a11yDescription }
                    .clickable(onClick = onClick)
                    .testTag("comm_chip_${commodity.name.lowercase()}")
            ) {
                Image(
                    painter = painterResource(id = commArtId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(if (count == 0 && !isGlowing) 0.48f else 0.92f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x6409070D),
                                    Color(0x9C09070D),
                                    Color(0xDC09070D)
                                )
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    commAccent.copy(alpha = if (isGlowing) 0.24f else 0.12f),
                                    Color.Transparent,
                                    gradBottom.copy(alpha = 0.26f)
                                )
                            )
                        )
                )
                if (isGlowing) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(Amber400.copy(alpha = 0.20f * pulseAlpha))
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left: Forged-iron gothic Commodity Seal
                    Box(
                        modifier = Modifier.alpha(if (count == 0 && !isGlowing) 0.56f else 1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CommodityEmblem(commodity = commodity, size = emblemSize)
                    }

                    // Right: Two-line Horizontal Readout (Top: Name + Count + Status Badge; Bottom: Track Level + 5 Pips)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.alpha(if (count == 0 && !isGlowing) 0.62f else 1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = count.toString(),
                                    color = Color(0xFFF3ECE2),
                                    fontSize = countFontSize,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = countFontSize * 1.05f
                                )
                                Text(
                                    text = commodity.displayName.uppercase(),
                                    fontFamily = CinzelFontFamily,
                                    color = if (count > 0 || isGlowing) Amber200 else commAccent,
                                    fontSize = 7.8.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.35.sp,
                                    lineHeight = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                    // Priority status badge: Harvest +N > Upgrade UP > Metropolis Crown > Port Rate
                    when {
                        isGlowing -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(Emerald500)
                                    .border(0.8.dp, BronzeGoldTrim, AncientShapes.Micro)
                                    .padding(horizontal = 3.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "+$harvestGlowCount",
                                    color = Slate950,
                                    fontSize = 7.5.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                        canUpgrade -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(Amber400)
                                    .border(0.8.dp, BronzeGoldTrim, AncientShapes.Micro)
                                    .padding(horizontal = 3.5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.commodity_upgrade_badge),
                                    color = Slate950,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 9.sp
                                )
                            }
                        }
                        ownsMetropolis -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(0.8.dp, BronzeGoldTrim, AncientShapes.Micro)
                                    .padding(horizontal = 2.dp, vertical = 1.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.CROWN,
                                    tint = Amber300,
                                    size = 8.5.dp,
                                    contentDescription = "${track.displayName} Metropolis owned"
                                )
                            }
                        }
                        tradeRate < 4 -> {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(0.8.dp, BronzeHairlineBright, AncientShapes.Micro)
                                    .padding(horizontal = 2.5.dp, vertical = 0.5.dp)
                            ) {
                                Text(
                                    text = "$tradeRate:1",
                                    color = Amber300,
                                    fontSize = 7.sp,
                                    fontWeight = FontWeight.Black,
                                    lineHeight = 8.5.sp
                                )
                            }
                        }
                    }
                }

                // Bottom Line: Compact City Improvement Track Level + 5 Milestone Pips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(if (level > 0 || ownsMetropolis || canUpgrade) 0.96f else 0.72f),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.commodity_track_level_short, track.shortCode, level),
                        color = if (level > 0) track.accentColor else Slate400,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        lineHeight = 9.sp,
                        maxLines = 1
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (step in 1..5) {
                            val filled = level >= step
                            val isMilestone = step == 3 || step == 4
                            Box(
                                modifier = Modifier
                                    .size(
                                        width = if (step == 3) 5.5.dp else 4.5.dp,
                                        height = if (isMilestone) 5.dp else 4.dp
                                    )
                                    .clip(AncientShapes.Micro)
                                    .background(
                                        when {
                                            filled && step >= 4 && ownsMetropolis -> Amber400
                                            filled -> track.accentColor
                                            else -> ObsidianMatteDeep.copy(alpha = 0.85f)
                                        }
                                    )
                                    .border(
                                        width = 0.5.dp,
                                        color = if (filled) track.accentColor else BronzeHairlineDim,
                                        shape = AncientShapes.Micro
                                    )
                            )
                        }
                    }
                }
            }
            }
        }
        }

        // Floating +1 / -1 / STOLEN delta badges above this commodity card
        deltaPops.forEach { pop ->
            key(pop.id) {
                FloatingCommodityDeltaBadge(
                    pop = pop,
                    paceMultiplier = paceMultiplier
                )
            }
        }
    }
}

@Composable
private fun FloatingCommodityDeltaBadge(
    pop: CommodityDeltaPop,
    paceMultiplier: Float
) {
    val progress = remember { Animatable(0f) }
    val animMs = (1850f * paceMultiplier).roundToInt().coerceIn(1700, 3000)
    LaunchedEffect(pop.id) {
        progress.animateTo(1f, tween(animMs, easing = FastOutSlowInEasing))
    }
    val yOffsetDp = (-8f - 28f * progress.value).dp
    val alpha = when {
        progress.value < 0.14f -> progress.value / 0.14f
        progress.value > 0.78f -> (1f - progress.value) / 0.22f
        else -> 1f
    }.coerceIn(0f, 1f)

    Box(
        modifier = Modifier
            .offset(y = yOffsetDp)
            .alpha(alpha)
            .clip(AncientShapes.Small)
            .background(if (pop.delta > 0) pop.commodity.accentColor else Rose600)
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
 * Compact 3-track Cities & Knights improvement readout rendered inside each Top HUD player card
 * so players can monitor everyone's Trade / Politics / Science progress and Metropolis race.
 */
@Composable
fun HudPlayerCityTrackBadges(
    player: PlayerState,
    metropolises: Map<CityImprovementTrack, MetropolisClaim>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CityImprovementTrack.entries.forEach { track ->
            val lv = player.cityImprovements[track] ?: 0
            val ownsMetro = metropolises[track]?.ownerId == player.id
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Micro)
                    .background(if (ownsMetro) Color(0xFF3A280A) else ObsidianMatteDeep.copy(alpha = 0.85f))
                    .border(
                        width = 0.7.dp,
                        color = when {
                            ownsMetro -> Amber400
                            lv > 0 -> track.accentColor.copy(alpha = 0.55f)
                            else -> BronzeHairlineDim.copy(alpha = 0.5f)
                        },
                        shape = AncientShapes.Micro
                    )
                    .padding(horizontal = 3.dp, vertical = 1.5.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AncientGlyphIcon(
                    glyph = if (ownsMetro) AncientGlyph.CROWN else track.glyph,
                    tint = if (ownsMetro) Amber300 else if (lv > 0) track.accentColor else Slate400,
                    size = 8.dp
                )
                Spacer(modifier = Modifier.size(2.dp))
                Text(
                    text = "$lv",
                    color = if (ownsMetro) Amber200 else if (lv > 0) Slate100 else Slate400,
                    fontSize = 8.5.sp,
                    fontWeight = if (lv > 0 || ownsMetro) FontWeight.Black else FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * Detailed 5-Tier City Improvement Flipchart Modal for Cities & Knights.
 * Displays owned commodities, interactive 3-track tabs (Trade / Politics / Science),
 * commodity harvest reminder, Red-Die City Gate trigger numbers, Level 3 special abilities,
 * and Level 4-5 Metropolis rules with live ownership status.
 */
@Composable
fun CityImprovementFlipchartModalContent(
    state: AppUiState,
    initialTrack: CityImprovementTrack?,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val player = state.players.getOrNull(localPid) ?: return
    val haptics = rememberAncientHaptics()
    val canAct = state.isLocalPlayersTurn && state.hasRolled && !state.busy
    var selectedTrack by remember(initialTrack) {
        mutableStateOf(initialTrack ?: CityImprovementTrack.TRADE)
    }

    val hasCity = remember(state.buildings, localPid) {
        state.buildings.values.any { it.owner == localPid && it.type == BuildingType.CITY }
    }

    // 1. Owned Commodities Summary Strip
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CommodityType.entries.forEach { comm ->
            val count = player.commodities[comm] ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CommodityEmblem(commodity = comm, size = 19.dp)
                Text(
                    text = "${comm.displayName}: $count",
                    color = if (count > 0) comm.accentColor else Slate400,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }

    if (state.craneDiscountActive) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Small)
                .background(Color(0xFF0A2E20))
                .border(1.dp, Emerald400, AncientShapes.Small)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AncientGlyphIcon(AncientGlyph.SCIENCE_GEAR, tint = Emerald400, size = 14.dp)
            Text(
                text = "Crane Active: Next City Improvement costs 1 fewer commodity (min 1).",
                color = Emerald400,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 2. Interactive 3-Track Flipchart Tabs
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CityImprovementTrack.entries.forEach { track ->
            val isSelected = selectedTrack == track
            val lv = player.cityImprovements[track] ?: 0
            val metroOwnerId = state.metropolises[track]?.ownerId
            val canUpgradeTrack = canAct && ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = localPid,
                track = track,
                player = player,
                buildings = state.buildings,
                craneDiscountActive = state.craneDiscountActive,
                metropolises = state.metropolises
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 56.dp)
                    .clip(AncientShapes.Button)
                    .background(if (isSelected) ObsidianMatteSelected else ObsidianMatteDeep)
                    .border(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) track.accentColor else BronzeHairlineDim,
                        shape = AncientShapes.Button
                    )
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        selectedTrack = track
                    }
                    .testTag("flipchart_tab_${track.name.lowercase()}"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = gothicCommodityArtDrawable(track.commodity)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(if (isSelected) 0.34f else 0.18f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ObsidianMatteDeep.copy(alpha = if (isSelected) 0.54f else 0.74f),
                                    ObsidianMatteDeep.copy(alpha = if (isSelected) 0.78f else 0.90f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AncientGlyphIcon(glyph = track.glyph, tint = track.accentColor, size = 14.dp)
                        Text(
                            text = track.displayName,
                            color = if (isSelected) Slate100 else Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Lv $lv/5",
                            color = if (lv > 0) track.accentColor else Slate400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (metroOwnerId == localPid) {
                            AncientGlyphIcon(glyph = AncientGlyph.CROWN, tint = Amber300, size = 10.dp)
                        } else if (canUpgradeTrack) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Emerald400)
                            )
                        }
                    }
                }
            }
        }
    }

    // 3. Selected Track Overview Header (Current Title, Red-Die Trigger, Commodity Source & Metropolis)
    val level = player.cityImprovements[selectedTrack] ?: 0
    val nextCost = ExpansionRulesEngine.getImprovementCost(level, state.craneDiscountActive)
    val ownedComm = player.commodities[selectedTrack.commodity] ?: 0
    val canUpgrade = canAct && ExpansionRulesEngine.canUpgradeCityImprovement(
        pid = localPid,
        track = selectedTrack,
        player = player,
        buildings = state.buildings,
        craneDiscountActive = state.craneDiscountActive,
        metropolises = state.metropolises
    )
    val metro = state.metropolises[selectedTrack]
    val metroOwner = metro?.let { state.players.getOrNull(it.ownerId) }
    val metroOwnerLv = metroOwner?.cityImprovements?.get(selectedTrack) ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.2.dp, selectedTrack.accentColor.copy(alpha = 0.72f), AncientShapes.Panel)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                AncientGlyphIcon(glyph = selectedTrack.glyph, tint = selectedTrack.accentColor, size = 20.dp)
                Column {
                    Text(
                        text = "${selectedTrack.displayName} Calendar • Lv $level/5",
                        fontFamily = CinzelFontFamily,
                        color = Slate100,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "Current Rank: ${selectedTrack.currentTitle(level)}",
                        color = selectedTrack.accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Current Active Red-Die City Gate Trigger Pill
            val triggerText = if (level == 0) "No Gate Roll" else "Red 1–${level + 1}"
            Row(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(if (level > 0) Color(0xFF42151C) else ObsidianMatteRaised)
                    .border(
                        width = 1.dp,
                        color = if (level > 0) Color(0xFFDF7C8B) else BronzeHairlineDim,
                        shape = AncientShapes.Small
                    )
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (level > 0) {
                    DieFaceCanvas(value = (level + 1).coerceAtMost(6), isRed = true, size = 13.dp)
                }
                Text(
                    text = triggerText,
                    color = if (level > 0) Color(0xFFFECDD3) else Slate400,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }

        // Commodity Source Reminder
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CommodityEmblem(commodity = selectedTrack.commodity, size = 15.dp)
            Text(
                text = selectedTrack.commoditySourceDesc,
                color = Slate300,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium
            )
        }

        // Live Metropolis Status Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Micro)
                .background(if (metroOwner?.id == localPid) Color(0xFF3A280A) else ObsidianMatteRaised)
                .border(
                    width = 0.8.dp,
                    color = if (metroOwner?.id == localPid) Amber400 else BronzeHairlineDim,
                    shape = AncientShapes.Micro
                )
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.METROPOLIS,
                tint = if (metroOwner?.id == localPid) Amber300 else BronzeGoldTrim,
                size = 13.dp
            )
            val metroDesc = when {
                metroOwner == null -> "Metropolis (+2 VP & Pillage Immune): Unclaimed — first to Lv 4 wins it."
                metroOwner.id == localPid -> "You hold the ${selectedTrack.displayName} Metropolis (+2 VP, immune to Barbarians)!"
                metroOwnerLv < 5 -> "Held by ${metroOwner.name} (Lv $metroOwnerLv) — reach Lv 5 to steal it (+2 VP)!"
                else -> "Locked by ${metroOwner.name} at Lv 5 (+2 VP)."
            }
            Text(
                text = metroDesc,
                color = if (metroOwner?.id == localPid) Amber200 else Slate200,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 4. Full 5-Tier Flipchart Calendar Stack (Levels 1..5)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        selectedTrack.tiers.forEach { tier ->
            FlipchartTierCard(
                track = selectedTrack,
                tier = tier,
                currentLevel = level,
                craneDiscountActive = state.craneDiscountActive
            )
        }
    }

    val needsOpenCityForMetro = level + 1 >= 4 &&
        ExpansionRulesEngine.getPillagableCities(localPid, state.buildings, state.metropolises).isEmpty()
    val disabledReason = when {
        level >= 5 -> "This city track is at maximum level."
        !hasCity -> "Build at least 1 City on the island before upgrading city improvements."
        needsOpenCityForMetro -> "Build an open (non-Metropolis) City before upgrading to Level ${level + 1}."
        !state.isLocalPlayersTurn -> "Wait for your turn to upgrade city improvements."
        !state.hasRolled -> "Roll the dice first before upgrading this turn."
        ownedComm < nextCost -> "Need ${nextCost - ownedComm} more ${selectedTrack.commodity.displayName} (have $ownedComm / $nextCost)."
        else -> null
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Button(
            onClick = {
                SoundSynthesizer.sfxStoneButtonClick()
                haptics.perform(TactilePulse.STONE_TAP)
                viewModel.upgradeCityImprovement(selectedTrack)
            },
            enabled = canUpgrade,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("upgrade_track_${selectedTrack.name.lowercase()}"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.2.dp, if (canUpgrade) selectedTrack.accentColor else BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = selectedTrack.accentColor,
                contentColor = Slate950,
                disabledContainerColor = ObsidianMatteRaised,
                disabledContentColor = Slate400
            )
        ) {
            val nextTierTitle = selectedTrack.tierInfo(level + 1)?.title
            val label = if (level >= 5) {
                "${selectedTrack.displayName} MAXED (Lv 5/5)"
            } else {
                "Upgrade to Lv ${level + 1}: $nextTierTitle ($nextCost ${selectedTrack.commodity.displayName})"
            }
            Text(
                text = label,
                fontWeight = FontWeight.Black,
                fontSize = 12.sp
            )
        }

        if (disabledReason != null) {
            Text(
                text = disabledReason,
                color = Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@Composable
private fun FlipchartTierCard(
    track: CityImprovementTrack,
    tier: CityImprovementTierInfo,
    currentLevel: Int,
    craneDiscountActive: Boolean
) {
    val isOwned = currentLevel >= tier.level
    val isNext = currentLevel + 1 == tier.level
    val tierCost = if (isNext) {
        ExpansionRulesEngine.getImprovementCost(currentLevel, craneDiscountActive)
    } else {
        tier.level
    }
    val hasCraneSavings = isNext && craneDiscountActive && tierCost < tier.level

    val bgColor = when {
        isOwned -> ObsidianMatteSelected
        isNext -> ObsidianMattePanel
        else -> ObsidianMatteDeep.copy(alpha = 0.78f)
    }
    val borderColor = when {
        isOwned -> track.accentColor.copy(alpha = 0.85f)
        isNext -> BronzeGoldTrim
        else -> BronzeHairlineDim.copy(alpha = 0.55f)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isOwned || isNext) 1f else 0.74f)
            .clip(AncientShapes.Button)
            .background(bgColor)
            .border(
                width = if (isNext || isOwned) 1.2.dp else 0.9.dp,
                color = borderColor,
                shape = AncientShapes.Button
            )
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left: Level Badge + Historical Building Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(if (isOwned) track.accentColor else ObsidianMatteRaised)
                        .border(0.8.dp, if (isOwned) track.accentColor else BronzeHairlineDim, AncientShapes.Micro)
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "LV ${tier.level}",
                        color = if (isOwned) Slate950 else Slate200,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = tier.title,
                    color = if (isOwned || isNext) Slate100 else Slate300,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Right: Status + Red-Die Range + Cost
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(Color(0xFF3E141B))
                        .border(0.7.dp, Color(0xFFDF7C8B).copy(alpha = 0.7f), AncientShapes.Micro)
                        .padding(horizontal = 5.dp, vertical = 1.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    DieFaceCanvas(value = tier.redDieMax, isRed = true, size = 10.dp)
                    Text(
                        text = tier.redDieRangeLabel,
                        color = Color(0xFFFECDD3),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }

                when {
                    isOwned -> {
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Micro)
                                .background(Emerald500.copy(alpha = 0.22f))
                                .border(0.8.dp, Emerald400, AncientShapes.Micro)
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = "OWNED",
                                color = Emerald400,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier
                                .clip(AncientShapes.Micro)
                                .background(if (isNext) Color(0xFF3A280A) else ObsidianMatteRaised)
                                .border(
                                    width = 0.8.dp,
                                    color = if (isNext) Amber400 else BronzeHairlineDim,
                                    shape = AncientShapes.Micro
                                )
                                .padding(horizontal = 5.dp, vertical = 1.5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            CommodityEmblem(commodity = track.commodity, size = 11.dp)
                            Text(
                                text = if (hasCraneSavings) "$tierCost (Crane)" else "$tierCost ${track.commodity.shortCode}",
                                color = if (isNext) Amber200 else Slate300,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        // Special Milestone Badge (Lv 3 Ability or Lv 4-5 Metropolis)
        if (tier.specialBadge != null) {
            val isMetroTier = tier.level >= 4
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AncientGlyphIcon(
                    glyph = if (isMetroTier) AncientGlyph.CROWN else track.glyph,
                    tint = if (isMetroTier) Amber300 else track.accentColor,
                    size = 11.dp
                )
                Text(
                    text = tier.specialBadge.uppercase(),
                    color = if (isMetroTier) Amber300 else track.accentColor,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Text(
            text = tier.summary,
            color = if (isOwned || isNext) Slate200 else Slate400,
            fontSize = 10.sp,
            lineHeight = 13.5.sp
        )
    }
}

/**
 * Compact, non-blocking floating AI Trade Offer Bar docked cleanly above the Bottom Hand Dock.
 * Keeps the entire island map and the player's resource cards visible while providing instant
 * Accept, Counter, Pass, and one-tap Mute controls.
 */
@Composable
fun CompactAiTradeOfferBar(
    broadcast: com.example.model.AiTableTradeBroadcast,
    players: List<PlayerState>,
    onAccept: () -> Unit,
    onCounter: () -> Unit,
    onPass: () -> Unit,
    onMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pal = players.paletteFor(broadcast.proposerId)
    val isCritical = broadcast.priority == com.example.model.AiTableOfferPriority.CRITICAL_BUILD
    val borderAccent = if (isCritical) Amber400 else BronzeGoldTrim

    Surface(
        modifier = modifier
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .testTag("compact_ai_trade_offer_bar"),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel.copy(alpha = 0.97f),
        border = BorderStroke(1.5.dp, borderAccent),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianMatteSelected.copy(alpha = 0.95f),
                            ObsidianMattePanel.copy(alpha = 0.98f)
                        )
                    )
                )
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // 1. Header: Proposer color dot + name + badge + one-tap Mute button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(pal.color)
                            .border(1.dp, pal.outline, CircleShape)
                    )
                    Text(
                        text = "${broadcast.proposerName} offers a trade",
                        fontFamily = CinzelFontFamily,
                        color = Slate100,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isCritical) {
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Micro)
                                .background(Color(0xFF422006))
                                .border(0.8.dp, Amber400, AncientShapes.Micro)
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Text(
                                text = "KEY BUILD",
                                color = Amber300,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep)
                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                        .clickable(onClick = onMute)
                        .testTag("ai_offer_bar_mute_button")
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "Mute Offers",
                        color = Slate300,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // 2. Trade Equation Strip: You Give <-> You Get
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteDeep)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // You Give (what proposer requests)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "GIVE",
                        color = Rose400,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    CompactBundleIcons(
                        bundle = broadcast.proposerRequests,
                        commBundle = broadcast.proposerRequestsComm
                    )
                }

                AncientGlyphIcon(
                    glyph = AncientGlyph.BALANCE_SCALES,
                    tint = BronzeGoldTrim,
                    size = 15.dp
                )

                // You Get (what proposer offers)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Spacer(modifier = Modifier.weight(1f, fill = false))
                    Text(
                        text = "GET",
                        color = Emerald400,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    CompactBundleIcons(
                        bundle = broadcast.proposerOffers,
                        commBundle = broadcast.proposerOffersComm
                    )
                }
            }

            if (broadcast.aiAcceptorName != null) {
                Text(
                    text = "${broadcast.aiAcceptorName} will accept if you pass.",
                    color = Slate400,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 3. Quick Action Buttons: Pass, Counter, Accept (all >= 48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onPass,
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_offer_bar_pass_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, BronzeHairline),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianMatteRaised,
                        contentColor = Slate200
                    )
                ) {
                    Text(
                        text = "Pass",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    )
                }

                Button(
                    onClick = onCounter,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_offer_bar_counter_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, BronzeHairlineBright),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianMatteSelected,
                        contentColor = Amber200
                    )
                ) {
                    Text(
                        text = "Counter",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    )
                }

                Button(
                    onClick = onAccept,
                    modifier = Modifier
                        .weight(1.15f)
                        .heightIn(min = 48.dp)
                        .testTag("ai_offer_bar_accept_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, Emerald400),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Slate950
                    )
                ) {
                    Text(
                        text = "Accept",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CompactBundleIcons(
    bundle: Map<ResourceType, Int>,
    commBundle: Map<CommodityType, Int> = emptyMap()
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ResourceType.entries.forEach { res ->
            val qty = bundle[res] ?: 0
            if (qty > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ResourceEmblem(resource = res, size = 18.dp)
                    Text(
                        text = "${qty}x ${res.displayName}",
                        color = Slate100,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
        CommodityType.entries.forEach { comm ->
            val qty = commBundle[comm] ?: 0
            if (qty > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CommodityEmblem(commodity = comm, size = 18.dp)
                    Text(
                        text = "${qty}x ${comm.displayName}",
                        color = comm.accentColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
