package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.SoundSynthesizer
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.model.AncientGlyph
import com.example.model.BUILD_COST_ACTIVATE_KNIGHT
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.ProgressCardType
import com.example.model.ResourceType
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
import com.example.ui.theme.Rose600
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

@Composable
fun GoldPickerModalContent(
    remainingPicks: Int,
    reason: String,
    viewModel: GameViewModel
) {
    val haptics = rememberAncientHaptics()
    Text(
        text = "$reason — choose $remainingPicks resource${if (remainingPicks > 1) "s" else ""} from the bank:",
        color = Amber200,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { res ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 66.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairline, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.pickGoldResource(res)
                    }
                    .testTag("gold_pick_${res.name.lowercase()}")
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ResourceEmblem(resource = res, size = 24.dp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = res.displayName,
                    color = Slate100,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun CityImprovementsModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val haptics = rememberAncientHaptics()
    val canAct = state.isLocalPlayersTurn && state.hasRolled && !state.busy

    // Commodities Owned Banner
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CommodityType.entries.forEach { comm ->
            val count = p.commodities[comm] ?: 0
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                CommodityEmblem(commodity = comm, size = 20.dp)
                Text(
                    text = "${comm.displayName}: $count",
                    color = if (count > 0) Slate100 else Slate400,
                    fontSize = 11.5.sp,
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
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    CityImprovementTrack.entries.forEach { track ->
        val level = p.cityImprovements[track] ?: 0
        val cost = ExpansionRulesEngine.getImprovementCost(level, state.craneDiscountActive)
        val canUpgrade = canAct && ExpansionRulesEngine.canUpgradeCityImprovement(
            pid = localPid,
            track = track,
            player = p,
            buildings = state.buildings,
            craneDiscountActive = state.craneDiscountActive
        )
        val metro = state.metropolises[track]
        val metroOwner = metro?.let { state.players.getOrNull(it.ownerId) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, track.accentColor.copy(alpha = 0.6f), AncientShapes.Panel)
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
                    AncientGlyphIcon(glyph = track.glyph, tint = track.accentColor, size = 18.dp)
                    Column {
                        Text(
                            text = "${track.displayName} (Lv $level / 5)",
                            color = Slate100,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "Lv 3: ${track.lv3PowerName} — ${track.lv3PowerDesc}",
                            color = if (level >= 3) track.accentColor else Slate400,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // 5-Step Level Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                for (step in 1..5) {
                    val unlocked = level >= step
                    val label = when (step) {
                        3 -> "3*"
                        4 -> "4M"
                        5 -> "5M"
                        else -> "$step"
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(22.dp)
                            .clip(AncientShapes.Micro)
                            .background(if (unlocked) track.accentColor else ObsidianMatteRaised)
                            .border(
                                width = 1.dp,
                                color = if (unlocked) track.accentColor else BronzeHairlineDim,
                                shape = AncientShapes.Micro
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (unlocked) Slate950 else Slate400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (metroOwner != null) {
                        "Metropolis (+2 VP): ${metroOwner.name}"
                    } else {
                        "Metropolis (+2 VP): First to Lv 4"
                    },
                    color = if (metroOwner?.id == localPid) Amber300 else Slate300,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Button(
                    onClick = {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.upgradeCityImprovement(track)
                    },
                    enabled = canUpgrade,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("upgrade_track_${track.name.lowercase()}"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, if (canUpgrade) track.accentColor else BronzeHairlineDim),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = track.accentColor,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteRaised,
                        disabledContentColor = Slate400
                    )
                ) {
                    Text(
                        text = if (level >= 5) "MAX" else "Upgrade ($cost ${track.commodity.shortCode})",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun KnightActionsModalContent(
    state: AppUiState,
    vertexId: Int,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val knight = state.knights[vertexId]
    if (knight == null || knight.owner != localPid) {
        Text("No controllable Knight at this intersection.", color = Slate400, fontSize = 12.sp)
        return
    }
    val haptics = rememberAncientHaptics()
    val canAct = state.isLocalPlayersTurn && state.hasRolled && !state.busy

    val canActivate = canAct && !knight.isActive && CatanRulesEngine.canAfford(p, BUILD_COST_ACTIVATE_KNIGHT)
    val freeSmith = state.smithUpgradesLeft > 0
    val canPromote = canAct &&
        ExpansionRulesEngine.canPromoteKnight(vertexId, localPid, p, state.knights, state.turnNumber, ignoreTurnLimit = freeSmith) &&
        (freeSmith || CatanRulesEngine.canAfford(p, BUILD_COST_KNIGHT))
    val moveTargets = if (canAct && knight.isActive && knight.actedTurn != state.turnNumber) {
        ExpansionRulesEngine.getValidKnightMoveVertices(
            fromVid = vertexId,
            pid = localPid,
            strength = knight.strength,
            board = state.board,
            buildings = state.buildings,
            roads = state.roads,
            knights = state.knights
        )
    } else emptyList()
    val canChaseRobber = canAct && ExpansionRulesEngine.canKnightChaseRobber(
        knightVid = vertexId,
        robberHex = state.robberHex,
        board = state.board,
        knights = state.knights,
        turnNumber = state.turnNumber
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "${knight.tierName} Knight (Strength ${knight.strength})",
            color = Amber300,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Black
        )
        Text(
            text = "Status: ${if (knight.isActive) "Active (Ready for Battle & Defense)" else "Inactive (Feed 1 Grain to Activate)"}",
            color = if (knight.isActive) Emerald400 else Slate300,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
        if (knight.actedTurn == state.turnNumber) {
            Text(
                text = "This Knight already performed a knight action this turn.",
                color = Slate400,
                fontSize = 10.5.sp
            )
        }
    }

    Button(
        onClick = {
            haptics.perform(TactilePulse.STONE_TAP)
            viewModel.activateKnight(vertexId)
        },
        enabled = canActivate,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("knight_action_activate"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (canActivate) Amber300 else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Amber400,
            contentColor = Slate950,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text(
            text = if (knight.isActive) "Already Active" else "Activate Knight (1 Grain)",
            fontWeight = FontWeight.Black,
            fontSize = 12.5.sp
        )
    }

    Button(
        onClick = {
            haptics.perform(TactilePulse.STONE_TAP)
            viewModel.promoteKnight(vertexId)
        },
        enabled = canPromote,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("knight_action_promote"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (canPromote) Emerald400 else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Emerald500,
            contentColor = Slate950,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        val promoteLabel = when {
            knight.strength >= 3 -> "Max Tier (Mighty Knight)"
            knight.strength == 2 && (p.cityImprovements[CityImprovementTrack.POLITICS] ?: 0) < 3 ->
                "Promote to Mighty (Requires Politics Lv 3)"
            freeSmith -> "Promote Knight (Free via Smith)"
            else -> "Promote to ${if (knight.strength == 1) "Strong" else "Mighty"} (1 Wool, 1 Ore)"
        }
        Text(text = promoteLabel, fontWeight = FontWeight.Black, fontSize = 12.sp)
    }

    Button(
        onClick = {
            haptics.perform(TactilePulse.STONE_TAP)
            viewModel.startMoveKnight(vertexId)
        },
        enabled = moveTargets.isNotEmpty(),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("knight_action_move"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (moveTargets.isNotEmpty()) BronzeHairlineBright else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = ObsidianMatteSelected,
            contentColor = Amber200,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text(
            text = if (moveTargets.isNotEmpty()) {
                "Move / Displace Along Road (Deactivates Knight)"
            } else {
                "Move / Displace (Needs Active Ready Knight & Road Path)"
            },
            fontWeight = FontWeight.Black,
            fontSize = 11.5.sp
        )
    }

    Button(
        onClick = {
            haptics.perform(TactilePulse.STONE_TAP)
            viewModel.chaseRobberWithKnight(vertexId)
        },
        enabled = canChaseRobber,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("knight_action_chase_robber"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (canChaseRobber) Rose400 else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Rose600,
            contentColor = Color.White,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text(
            text = if (canChaseRobber) {
                "Chase Away Robber (Deactivates Knight)"
            } else {
                "Chase Robber (Knight Must Border Robber & Be Active)"
            },
            fontWeight = FontWeight.Black,
            fontSize = 11.5.sp
        )
    }
}

@Composable
fun ProgressCardsModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val p = state.players.getOrNull(state.localSeatId) ?: return
    val haptics = rememberAncientHaptics()
    val isMyTurn = state.isLocalPlayersTurn && !state.busy

    Text(
        text = "Progress Cards are earned on City Gate rolls matching your City Improvement levels (max 4 non-VP cards in hand).",
        color = Slate300,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )

    if (p.progressCards.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "You hold no Progress Cards yet. Upgrade Trade, Politics, or Science to draw cards!",
                color = Slate400,
                fontSize = 12.sp
            )
        }
        return
    }

    p.progressCards.forEachIndexed { idx, card ->
        val playable = when {
            card.isVictoryPoint -> false
            card == ProgressCardType.ALCHEMIST -> isMyTurn && !state.hasRolled
            else -> isMyTurn && state.hasRolled
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, card.deck.accentColor.copy(alpha = 0.65f), AncientShapes.Panel)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(AncientShapes.Small)
                    .background(card.deck.bgColor)
                    .border(1.dp, card.deck.accentColor, AncientShapes.Small),
                contentAlignment = Alignment.Center
            ) {
                AncientGlyphIcon(glyph = card.glyph, tint = card.deck.accentColor, size = 18.dp)
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = card.displayName,
                        color = Slate100,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = card.deck.displayName.uppercase(),
                        color = card.deck.accentColor,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = card.description,
                    color = Slate300,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp
                )
            }
            if (card.isVictoryPoint) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteSelected)
                        .border(1.dp, Amber400, AncientShapes.Small)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text("+1 VP", color = Amber300, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            } else {
                Button(
                    onClick = {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.playProgressCard(idx)
                    },
                    enabled = playable,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .testTag("play_progress_card_$idx"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, if (playable) card.deck.accentColor else BronzeHairlineDim),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = card.deck.accentColor,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteRaised,
                        disabledContentColor = Slate400
                    )
                ) {
                    Text(
                        text = if (card == ProgressCardType.ALCHEMIST && state.hasRolled) "Pre-Roll" else "Play",
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun AlchemistDiceModalContent(viewModel: GameViewModel) {
    val haptics = rememberAncientHaptics()
    var whiteDie by remember { mutableIntStateOf(4) }
    var redDie by remember { mutableIntStateOf(2) }

    Text(
        text = "Choose the exact values of the White Die and Red Die (the Event Die still rolls randomly). Total: ${whiteDie + redDie}",
        color = Slate200,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )

    Text("WHITE DIE", color = Amber300, fontSize = 10.sp, fontWeight = FontWeight.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (v in 1..6) {
            val selected = whiteDie == v
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(AncientShapes.Button)
                    .background(if (selected) Amber400 else ObsidianMatteRaised)
                    .border(1.dp, if (selected) BronzeGoldTrim else BronzeHairlineDim, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        whiteDie = v
                    }
                    .testTag("alchemist_white_$v"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$v",
                    color = if (selected) Slate950 else Slate100,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }

    Text("RED DIE (CITY GATE NUMBER)", color = Rose400, fontSize = 10.sp, fontWeight = FontWeight.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (v in 1..6) {
            val selected = redDie == v
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .clip(AncientShapes.Button)
                    .background(if (selected) Rose600 else ObsidianMatteRaised)
                    .border(1.dp, if (selected) Rose400 else BronzeHairlineDim, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        redDie = v
                    }
                    .testTag("alchemist_red_$v"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$v",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }

    Button(
        onClick = { viewModel.confirmAlchemistDice(whiteDie, redDie) },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("alchemist_confirm_button"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, Emerald400),
        colors = ButtonDefaults.buttonColors(containerColor = Emerald500, contentColor = Slate950)
    ) {
        Text(
            text = "Roll Exact Total: ${whiteDie + redDie} ($whiteDie + $redDie)",
            fontWeight = FontWeight.Black,
            fontSize = 13.sp
        )
    }
}

@Composable
fun TradeMonopolyModalContent(viewModel: GameViewModel) {
    val haptics = rememberAncientHaptics()
    Text(
        text = "Name 1 Commodity — each rival with that commodity hands you 1 card:",
        color = Slate200,
        fontSize = 12.5.sp
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CommodityType.entries.forEach { comm ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 72.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.2.dp, comm.accentColor, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.pickTradeMonopolyCommodity(comm)
                    }
                    .testTag("trade_monopoly_${comm.name.lowercase()}")
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                CommodityEmblem(commodity = comm, size = 26.dp)
                Spacer(modifier = Modifier.height(5.dp))
                Text(comm.displayName, color = Slate100, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun ResourceMonopolyModalContent(viewModel: GameViewModel) {
    val haptics = rememberAncientHaptics()
    Text(
        text = "Name 1 Resource — each rival hands you up to 2 cards of that resource:",
        color = Slate200,
        fontSize = 12.5.sp
    )
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ResourceType.entries.forEach { res ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 66.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairline, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.pickResourceMonopolyResource(res)
                    }
                    .testTag("resource_monopoly_${res.name.lowercase()}")
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                ResourceEmblem(resource = res, size = 24.dp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(res.displayName, color = Slate100, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun BarbarianPillageModalContent(
    state: AppUiState,
    cityVertices: List<Int>,
    viewModel: GameViewModel
) {
    val haptics = rememberAncientHaptics()
    Text(
        text = "The Barbarians overwhelmed Catan! Because you contributed the fewest active Knights, choose one of your Cities to be reduced to a Settlement:",
        color = Rose400,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.Bold,
        lineHeight = 17.sp
    )
    cityVertices.forEachIndexed { idx, vid ->
        val v = state.board.vertices.getOrNull(vid)
        val adjDesc = v?.hexes?.mapNotNull { hid ->
            val h = state.board.hexes.getOrNull(hid)
            if (h != null && h.terrain.producesResourceOrGold) {
                val tName = h.terrain.resource?.displayName ?: "Gold"
                "$tName (${h.number ?: "-"})"
            } else null
        }?.joinToString(", ") ?: "City #$vid"
        val hasWall = vid in state.cityWalls

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(AncientShapes.Button)
                .background(ObsidianMatteRaised)
                .border(1.dp, Rose400.copy(alpha = 0.7f), AncientShapes.Button)
                .clickable {
                    haptics.perform(TactilePulse.HEAVY_IMPACT)
                    viewModel.confirmBarbarianPillage(vid)
                }
                .testTag("barbarian_pillage_city_$vid")
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "City ${idx + 1}" + if (hasWall) " (City Wall will be lost)" else "",
                    color = Slate100,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(text = adjDesc, color = Slate300, fontSize = 10.5.sp)
            }
            Text("Pillage", color = Rose400, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
fun BarbarianReportModalContent(
    summary: String,
    defended: Boolean,
    viewModel: GameViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(if (defended) Color(0xFF0A2E20) else Color(0xFF331117))
            .border(1.2.dp, if (defended) Emerald400 else Rose400, AncientShapes.Panel)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AncientGlyphIcon(
            glyph = if (defended) AncientGlyph.SHIELD else AncientGlyph.BARBARIAN,
            tint = if (defended) Emerald400 else Rose400,
            size = 24.dp
        )
        Text(
            text = summary,
            color = Slate100,
            fontSize = 12.5.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.SemiBold
        )
    }

    Button(
        onClick = { viewModel.closeModal() },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("barbarian_report_continue"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, BronzeGoldTrim),
        colors = ButtonDefaults.buttonColors(containerColor = Amber400, contentColor = Slate950)
    ) {
        Text("Continue Campaign", fontWeight = FontWeight.Black, fontSize = 13.sp)
    }
}

@Composable
fun SpyPickerModalContent(
    state: AppUiState,
    targetPlayerIds: List<Int>,
    viewModel: GameViewModel
) {
    Text(
        text = "Choose a rival to steal 1 Progress Card from:",
        color = Slate200,
        fontSize = 12.5.sp
    )
    targetPlayerIds.forEach { tid ->
        val tp = state.players.getOrNull(tid) ?: return@forEach
        val cardCount = tp.progressCards.count { !it.isVictoryPoint }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(AncientShapes.Button)
                .background(ObsidianMatteRaised)
                .border(1.dp, BronzeHairline, AncientShapes.Button)
                .clickable { viewModel.pickSpyTarget(tid) }
                .testTag("spy_target_$tid")
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tp.name, color = state.players.paletteFor(tid).light, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text("$cardCount Progress Card(s)", color = Amber300, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun MasterMerchantPickerModalContent(
    state: AppUiState,
    targetPlayerIds: List<Int>,
    viewModel: GameViewModel
) {
    Text(
        text = "Choose a leading rival (higher VP than you) to claim up to 2 cards from:",
        color = Slate200,
        fontSize = 12.5.sp
    )
    targetPlayerIds.forEach { tid ->
        val tp = state.players.getOrNull(tid) ?: return@forEach
        val vp = ExpansionRulesEngine.calcTotalVP(
            pid = tid,
            includeSecret = false,
            players = state.players,
            buildings = state.buildings,
            longestRoadOwner = state.longestRoadOwner,
            largestArmyOwner = state.largestArmyOwner,
            metropolises = state.metropolises,
            merchant = state.merchant
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(AncientShapes.Button)
                .background(ObsidianMatteRaised)
                .border(1.dp, BronzeHairline, AncientShapes.Button)
                .clickable { viewModel.pickMasterMerchantTarget(tid) }
                .testTag("master_merchant_target_$tid")
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tp.name, color = state.players.paletteFor(tid).light, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Text("$vp VP • ${tp.totalCards} cards", color = Amber300, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun CommercialHarborPickerModalContent(
    state: AppUiState,
    targetPlayerIds: List<Int>,
    viewModel: GameViewModel
) {
    val p = state.players.getOrNull(state.localSeatId) ?: return
    val haptics = rememberAncientHaptics()
    var selectedTarget by remember { mutableStateOf(targetPlayerIds.firstOrNull()) }
    var giveRes by remember { mutableStateOf(ResourceType.entries.firstOrNull { (p.res[it] ?: 0) > 0 }) }
    val targetPlayer = selectedTarget?.let { state.players.getOrNull(it) }
    val availableComms = CommodityType.entries.filter { (targetPlayer?.commodities?.get(it) ?: 0) > 0 }
    var takeComm by remember(selectedTarget) { mutableStateOf(availableComms.firstOrNull()) }

    Text(
        text = "Select a rival, 1 resource to give them, and 1 commodity to claim in return:",
        color = Slate200,
        fontSize = 12.sp
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        targetPlayerIds.forEach { tid ->
            val tp = state.players.getOrNull(tid) ?: return@forEach
            val active = selectedTarget == tid
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .clip(AncientShapes.Button)
                    .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                    .border(1.dp, if (active) BronzeHairlineBright else BronzeHairlineDim, AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        selectedTarget = tid
                    }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(tp.name, color = state.players.paletteFor(tid).light, fontSize = 12.sp, fontWeight = FontWeight.Black)
            }
        }
    }

    Text("GIVE 1 RESOURCE", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ResourceType.entries.forEach { res ->
            val owned = p.res[res] ?: 0
            val active = giveRes == res
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Button)
                    .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                    .border(1.dp, if (active) Amber300 else BronzeHairlineDim, AncientShapes.Button)
                    .clickable(enabled = owned > 0) {
                        SoundSynthesizer.sfxStoneButtonClick()
                        giveRes = res
                    }
                    .padding(vertical = 7.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ResourceEmblem(resource = res, size = 20.dp)
                Text("$owned", color = if (owned > 0) Slate100 else Slate400, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }

    Text("CLAIM 1 COMMODITY", color = Slate400, fontSize = 10.sp, fontWeight = FontWeight.Black)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CommodityType.entries.forEach { comm ->
            val rivalHas = targetPlayer?.commodities?.get(comm) ?: 0
            val active = takeComm == comm
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Button)
                    .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                    .border(1.dp, if (active) comm.accentColor else BronzeHairlineDim, AncientShapes.Button)
                    .clickable(enabled = rivalHas > 0) {
                        SoundSynthesizer.sfxStoneButtonClick()
                        takeComm = comm
                    }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CommodityEmblem(commodity = comm, size = 22.dp)
                Text("${comm.shortCode} ($rivalHas)", color = if (rivalHas > 0) Slate100 else Slate400, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
        }
    }

    val ready = selectedTarget != null && giveRes != null && takeComm != null
    Button(
        onClick = {
            if (selectedTarget != null && giveRes != null && takeComm != null) {
                viewModel.confirmCommercialHarbor(selectedTarget!!, giveRes!!, takeComm!!)
            }
        },
        enabled = ready,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("commercial_harbor_confirm"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (ready) Emerald400 else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Emerald500,
            contentColor = Slate950,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text("Complete Harbor Exchange", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
    }
}
