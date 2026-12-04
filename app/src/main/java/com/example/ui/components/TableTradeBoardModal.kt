package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundSynthesizer
import com.example.domain.CatanRulesEngine
import com.example.model.AncientGlyph
import com.example.model.HumanTradeDecision
import com.example.model.HumanTradeOffer
import com.example.model.PlayMode
import com.example.model.RIVAL_PERSONAS
import com.example.model.RivalTradeDecision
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
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.delay

/**
 * Shared Whole-Table Trade Board used in:
 * 1) Pass & Play (for both human-initiated and AI-initiated trades — fast shared screen, no privacy handoffs).
 * 2) Wi-Fi LAN (live proposer dashboard showing every human & AI response in real time so proposer picks the partner).
 */
@Composable
internal fun TableTradeBoardModalContent(
    state: AppUiState,
    offer: HumanTradeOffer,
    viewModel: GameViewModel,
    isLandscape: Boolean = false
) {
    val proposer = state.players.getOrNull(offer.proposerId) ?: return
    val proposerPal = state.players.paletteFor(offer.proposerId)
    val proposerPersona = if (offer.isAiInitiated) RIVAL_PERSONAS[offer.proposerId] else null
    val haptics = rememberAncientHaptics()
    val isPassAndPlay = state.playMode == PlayMode.PASS_AND_PLAY
    val canProposerSeal = !offer.isAiInitiated && (isPassAndPlay || offer.proposerId == state.localSeatId)

    val summaryPanel: @Composable () -> Unit = {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.2.dp, proposerPal.color.copy(alpha = 0.85f), AncientShapes.Panel)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (proposerPersona != null) {
                    AncientGlyphIcon(
                        glyph = proposerPersona.crestGlyph,
                        tint = proposerPal.light,
                        size = 17.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(proposerPal.color)
                            .border(1.2.dp, proposerPal.outline, CircleShape)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (offer.isAiInitiated) {
                            "${proposer.name} (AI) offers the table"
                        } else {
                            "${proposer.name} offers the whole table"
                        },
                        color = Slate100,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (offer.isAiInitiated) {
                            "If multiple players are willing, lowest visible VP wins."
                        } else {
                            "Everyone marks Willing or Declines — ${proposer.name} picks the partner."
                        },
                        color = Amber200.copy(alpha = 0.88f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 13.sp
                    )
                }
            }

            if (offer.isAiInitiated && offer.proclamation.isNotBlank()) {
                Text(
                    text = "\"${offer.proclamation}\"",
                    color = Slate100,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteSelected)
                    .border(1.dp, BronzeHairline, AncientShapes.Button)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${proposer.name.uppercase()} GIVES",
                        color = Amber300,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    TradeBundleBadgesRow(
                        resources = offer.give,
                        commodities = offer.giveComm,
                        textColor = Amber200
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(BronzeHairlineDim)
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "${proposer.name.uppercase()} REQUESTS",
                        color = Emerald400,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.6.sp
                    )
                    TradeBundleBadgesRow(
                        resources = offer.want,
                        commodities = offer.wantComm,
                        textColor = Emerald400
                    )
                }
            }

            if (state.tradeFeedbackMsg.isNotEmpty()) {
                Text(
                    text = state.tradeFeedbackMsg,
                    color = Rose400,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (offer.isAiInitiated) {
                Button(
                    onClick = { viewModel.muteAiTradeOffersAndPass() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("ai_table_mute_pass_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, BronzeHairline),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianMatteRaised,
                        contentColor = Slate300
                    )
                ) {
                    Text("Mute AI Offers & Pass All", fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                }
            } else if (canProposerSeal) {
                Button(
                    onClick = {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.cancelHumanTradeOffer()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("withdraw_human_trade_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, Rose400.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianMatteRaised,
                        contentColor = Rose400
                    )
                ) {
                    Text("Withdraw Table Offer", fontWeight = FontWeight.Black, fontSize = 12.sp)
                }
            }
        }
    }

    val responsesPanel: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Text(
                text = "TABLE RESPONSES (${offer.targetPlayerIds.size} SEATS)",
                color = Amber300,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.7.sp
            )

            offer.targetPlayerIds.forEach { targetId ->
                val seat = state.players.getOrNull(targetId) ?: return@forEach
                val pal = state.players.paletteFor(targetId)
                val decision = offer.responses[targetId] ?: HumanTradeDecision.PENDING
                val aiProposal = offer.aiProposals[targetId]
                val isDisconnected = state.playMode == PlayMode.LAN_HOST && targetId in state.lanState.disconnectedSeatIds

                val statusLabel = when {
                    isDisconnected -> "OFFLINE"
                    decision.isWilling -> "WILLING"
                    decision == HumanTradeDecision.COUNTER -> "COUNTER-OFFER"
                    decision == HumanTradeDecision.DECLINED -> "DECLINED"
                    else -> "WAITING"
                }
                val statusColor = when {
                    isDisconnected -> Slate400
                    decision.isWilling -> Emerald400
                    decision == HumanTradeDecision.COUNTER -> Amber300
                    decision == HumanTradeDecision.DECLINED -> Rose400
                    else -> Amber200
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Panel)
                        .background(ObsidianMatteDeep)
                        .border(
                            width = if (decision.isWilling || decision == HumanTradeDecision.COUNTER) 1.3.dp else 1.dp,
                            color = statusColor.copy(alpha = if (decision == HumanTradeDecision.DECLINED) 0.45f else 0.85f),
                            shape = AncientShapes.Panel
                        )
                        .testTag("table_trade_seat_row_$targetId")
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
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
                            if (!seat.isHuman) {
                                val persona = RIVAL_PERSONAS[targetId]
                                AncientGlyphIcon(
                                    glyph = persona?.crestGlyph ?: AncientGlyph.CROWN,
                                    tint = pal.light,
                                    size = 14.dp
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(pal.color)
                                        .border(1.dp, pal.outline, CircleShape)
                                )
                            }
                            Text(
                                text = seat.name,
                                color = Slate100,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteRaised)
                                    .border(0.7.dp, BronzeHairlineDim, AncientShapes.Micro)
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = if (seat.isHuman) "HUMAN" else "AI",
                                    color = Slate300,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Text(
                            text = statusLabel,
                            color = statusColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.5.sp
                        )
                    }

                    // AI Persona flavor quote & counter-offer terms
                    if (!seat.isHuman && aiProposal != null) {
                        if (aiProposal.dialogue.isNotBlank()) {
                            Text(
                                text = "\"${aiProposal.dialogue}\"",
                                color = Slate300,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        if (aiProposal.decision == RivalTradeDecision.COUNTER) {
                            val counterGive = CatanRulesEngine.formatTradeBundle(aiProposal.playerGives, aiProposal.playerGivesComm)
                            val counterGet = CatanRulesEngine.formatTradeBundle(aiProposal.playerReceives, aiProposal.playerReceivesComm)
                            Text(
                                text = "Counter: ${proposer.name} gives $counterGive ↔ gets $counterGet",
                                color = Amber200,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Pass & Play inline Willing / Decline buttons for each human seat (no privacy handoff)
                    if (isPassAndPlay && seat.isHuman) {
                        val locked = offer.isAiInitiated && decision != HumanTradeDecision.PENDING
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.respondToHumanTrade(accept = false, explicitResponderId = targetId)
                                },
                                enabled = !locked,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("table_seat_decline_$targetId"),
                                shape = AncientShapes.Button,
                                border = BorderStroke(
                                    width = if (decision == HumanTradeDecision.DECLINED) 1.4.dp else 1.dp,
                                    color = if (decision == HumanTradeDecision.DECLINED) Rose400 else BronzeHairlineDim
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (decision == HumanTradeDecision.DECLINED) ObsidianMatteSelected else ObsidianMatteRaised,
                                    contentColor = if (decision == HumanTradeDecision.DECLINED) Rose400 else Slate300,
                                    disabledContainerColor = ObsidianMatteRaised.copy(alpha = 0.6f),
                                    disabledContentColor = Slate400
                                )
                            ) {
                                Text(
                                    text = if (decision == HumanTradeDecision.DECLINED) "Declined" else "Decline",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp
                                )
                            }
                            Button(
                                onClick = {
                                    viewModel.respondToHumanTrade(accept = true, explicitResponderId = targetId)
                                },
                                enabled = !locked,
                                modifier = Modifier
                                    .weight(1.2f)
                                    .heightIn(min = 48.dp)
                                    .testTag("table_seat_willing_$targetId"),
                                shape = AncientShapes.Button,
                                border = BorderStroke(
                                    width = if (decision.isWilling) 1.4.dp else 1.dp,
                                    color = if (decision.isWilling) Emerald400 else BronzeHairlineBright
                                ),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (decision.isWilling) Emerald500 else ObsidianMatteRaised,
                                    contentColor = if (decision.isWilling) Slate950 else Amber200,
                                    disabledContainerColor = ObsidianMatteRaised.copy(alpha = 0.6f),
                                    disabledContentColor = Slate400
                                )
                            ) {
                                Text(
                                    text = if (decision.isWilling) "Willing ✓" else "Mark Willing",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }

                    // Proposer final-selection CTA for any willing partner (human or AI) or AI counter-offer
                    if (canProposerSeal && decision.isWilling) {
                        Button(
                            onClick = {
                                viewModel.selectTableTradePartner(partnerId = targetId, acceptAiCounter = false)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("table_trade_select_$targetId"),
                            shape = AncientShapes.Button,
                            border = BorderStroke(1.2.dp, Emerald400),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald500,
                                contentColor = Slate950
                            )
                        ) {
                            Text(
                                text = "Trade with ${seat.name}",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                        }
                    } else if (canProposerSeal && decision == HumanTradeDecision.COUNTER && aiProposal != null) {
                        Button(
                            onClick = {
                                viewModel.selectTableTradePartner(partnerId = targetId, acceptAiCounter = true)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("table_trade_counter_$targetId"),
                            shape = AncientShapes.Button,
                            border = BorderStroke(1.2.dp, BronzeGoldTrim),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Amber400,
                                contentColor = Slate950
                            )
                        ) {
                            Text(
                                text = "Accept ${seat.name}'s Counter-Offer",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (isLandscape) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(modifier = Modifier.weight(0.44f)) { summaryPanel() }
            Box(modifier = Modifier.weight(0.56f)) { responsesPanel() }
        }
    } else {
        summaryPanel()
        responsesPanel()
    }
}

/**
 * Per-seat incoming table trade prompt shown on individual devices in Wi-Fi LAN mode
 * for both human-initiated and AI-initiated whole-table offers.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun HumanTradeResponseModalContent(
    state: AppUiState,
    offer: HumanTradeOffer,
    responderId: Int,
    viewModel: GameViewModel,
    isLandscape: Boolean = false
) {
    val responder = state.players.getOrNull(responderId) ?: return
    val proposerName = state.players.getOrNull(offer.proposerId)?.name ?: "Player ${offer.proposerId + 1}"
    val proposerPal = state.players.paletteFor(offer.proposerId)
    val proposerPersona = if (offer.isAiInitiated) RIVAL_PERSONAS[offer.proposerId] else null
    val haptics = rememberAncientHaptics()
    val canAfford = CatanRulesEngine.canAffordBundle(responder, offer.want, offer.wantComm)
    val includesCommodities = offer.giveComm.values.any { it > 0 } || offer.wantComm.values.any { it > 0 }

    // Live countdown for LAN AI-initiated offers so players see the safety timer
    var remainingSec by remember(offer.id, offer.expiresAtMillis) {
        val exp = offer.expiresAtMillis
        mutableLongStateOf(if (exp != null) ((exp - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L) else -1L)
    }
    LaunchedEffect(offer.id, offer.expiresAtMillis) {
        val exp = offer.expiresAtMillis ?: return@LaunchedEffect
        while (true) {
            val left = ((exp - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSec = left
            if (left <= 0L) break
            delay(500L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.2.dp, proposerPal.color.copy(alpha = 0.85f), AncientShapes.Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (proposerPersona != null) {
                    AncientGlyphIcon(
                        glyph = proposerPersona.crestGlyph,
                        tint = proposerPal.light,
                        size = 16.dp
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(proposerPal.color)
                            .border(1.2.dp, proposerPal.outline, CircleShape)
                    )
                }
                Column {
                    Text(
                        text = if (offer.isAiInitiated) {
                            "$proposerName (AI) offers the table"
                        } else {
                            "$proposerName offers the whole table"
                        },
                        color = Slate100,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = if (offer.isAiInitiated) {
                            "Responding as ${responder.name} • Lowest visible VP wins ties"
                        } else {
                            "Responding as ${responder.name} • $proposerName picks among willing players"
                        },
                        color = Slate400,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (remainingSec >= 0L) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteSelected)
                        .border(1.dp, Amber300, AncientShapes.Micro)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${remainingSec}s",
                        color = Amber200,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (offer.isAiInitiated && offer.proclamation.isNotBlank()) {
            Text(
                text = "\"${offer.proclamation}\"",
                color = Slate100,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        val bundleBlock: @Composable () -> Unit = {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteSelected)
                        .border(1.dp, BronzeHairline, AncientShapes.Button)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YOU RECEIVE", color = Emerald400, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                        TradeBundleBadgesRow(resources = offer.give, commodities = offer.giveComm, textColor = Emerald400)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YOU GIVE", color = Amber300, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                        TradeBundleBadgesRow(resources = offer.want, commodities = offer.wantComm, textColor = Amber200)
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteSelected)
                        .border(1.dp, BronzeHairline, AncientShapes.Button)
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YOU RECEIVE", color = Emerald400, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                        TradeBundleBadgesRow(resources = offer.give, commodities = offer.giveComm, textColor = Emerald400)
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(BronzeHairlineDim))
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("YOU GIVE", color = Amber300, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp)
                        TradeBundleBadgesRow(resources = offer.want, commodities = offer.wantComm, textColor = Amber200)
                    }
                }
            }
        }
        bundleBlock()

        // Transparent live table response badges for all seats
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            offer.targetPlayerIds.forEach { tid ->
                val seat = state.players.getOrNull(tid) ?: return@forEach
                val dec = offer.responses[tid] ?: HumanTradeDecision.PENDING
                val decColor = when {
                    dec.isWilling -> Emerald400
                    dec == HumanTradeDecision.COUNTER -> Amber300
                    dec == HumanTradeDecision.DECLINED -> Rose400
                    else -> Slate400
                }
                val decShort = when {
                    dec.isWilling -> "Willing"
                    dec == HumanTradeDecision.COUNTER -> "Counter"
                    dec == HumanTradeDecision.DECLINED -> "Declined"
                    else -> "Waiting"
                }
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteRaised)
                        .border(0.8.dp, decColor.copy(alpha = 0.65f), AncientShapes.Micro)
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = seat.name,
                        color = Slate100,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = decShort,
                        color = decColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        if (!canAfford) {
            Text(
                text = if (includesCommodities) {
                    "You do not currently hold all requested resources & commodities."
                } else {
                    "You do not currently hold all requested resources."
                },
                color = Rose400,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Button(
            onClick = {
                SoundSynthesizer.sfxStoneButtonClick()
                haptics.perform(TactilePulse.STONE_TAP)
                viewModel.respondToHumanTrade(accept = false)
            },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("human_trade_decline_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, Rose400.copy(alpha = 0.7f)),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteRaised,
                contentColor = Rose400
            )
        ) {
            Text(if (offer.isAiInitiated) "Pass" else "Decline", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
        }
        Button(
            onClick = {
                SoundSynthesizer.sfxBronzeLatch()
                haptics.perform(TactilePulse.BRONZE_CONFIRM)
                viewModel.respondToHumanTrade(accept = true)
            },
            enabled = canAfford,
            modifier = Modifier
                .weight(1.3f)
                .heightIn(min = 48.dp)
                .testTag("human_trade_accept_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, if (canAfford) Emerald400 else BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald500,
                contentColor = Slate950,
                disabledContainerColor = ObsidianMatteRaised,
                disabledContentColor = Slate400
            )
        ) {
            Text("Mark Willing", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
        }
    }

    if (offer.isAiInitiated) {
        Button(
            onClick = { viewModel.muteAiTradeOffersAndPass() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("lan_ai_trade_mute_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteRaised,
                contentColor = Slate300
            )
        ) {
            Text("Mute AI Offers & Pass", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
        }
    }
}
