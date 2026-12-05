package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundSynthesizer
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.model.AncientGlyph
import com.example.model.BUILD_COST_ACTIVATE_KNIGHT
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.KnightPiece
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.TerrainType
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
import com.example.ui.theme.Rose950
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeGoldTrim.copy(alpha = 0.65f), AncientShapes.Panel)
    ) {
        Image(
            painter = painterResource(id = gothicGoldArtDrawable()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.38f)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            ObsidianMatteDeep.copy(alpha = 0.86f),
                            ObsidianMatteDeep.copy(alpha = 0.62f),
                            ObsidianMatteDeep.copy(alpha = 0.86f)
                        )
                    )
                )
        )
        Text(
            text = "$reason — choose $remainingPicks resource${if (remainingPicks > 1) "s" else ""} from the bank:",
            fontFamily = CinzelFontFamily,
            color = Amber200,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { res ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.1.dp, res.borderColor.copy(alpha = 0.85f), AncientShapes.Button)
                    .clickable {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.pickGoldResource(res)
                    }
                    .testTag("gold_pick_${res.name.lowercase()}"),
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
                                listOf(
                                    Color(0xFF0A080C).copy(alpha = 0.56f),
                                    Color(0xFF0A080C).copy(alpha = 0.78f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    ResourceEmblem(resource = res, size = 24.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = res.displayName,
                        fontFamily = CinzelFontFamily,
                        color = Amber200,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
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
            craneDiscountActive = state.craneDiscountActive,
            metropolises = state.metropolises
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KnightActionsModalContent(
    state: AppUiState,
    focusedVertexId: Int?,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val haptics = rememberAncientHaptics()
    val canAct = state.isLocalPlayersTurn && state.hasRolled && !state.busy
    val freeSmith = state.smithUpgradesLeft > 0
    val politicsLv = p.cityImprovements[CityImprovementTrack.POLITICS] ?: 0
    val localPal = state.players.paletteFor(localPid)

    val ownedKnights = remember(state.knights, localPid, focusedVertexId, state.robberHex, state.isRobberLockedOut, state.board) {
        state.knights.entries
            .filter { it.value.owner == localPid }
            .sortedWith(
                compareByDescending<Map.Entry<Int, KnightPiece>> { it.key == focusedVertexId }
                    .thenByDescending { entry ->
                        !state.isRobberLockedOut && state.robberHex >= 0 &&
                            state.board.vertices.getOrNull(entry.key)?.hexes?.contains(state.robberHex) == true
                    }
                    .thenByDescending { it.value.strength }
                    .thenByDescending { it.value.isActive }
                    .thenBy { it.key }
            )
    }

    val myActiveStrength = ownedKnights.sumOf { if (it.value.isActive) it.value.strength else 0 }
    val totalActiveStrength = ExpansionRulesEngine.computeActiveKnightStrength(state.knights)
    val totalCities = state.buildings.values.count { it.type == BuildingType.CITY }
    val basicUsed = ownedKnights.count { it.value.strength == 1 }
    val strongUsed = ownedKnights.count { it.value.strength == 2 }
    val mightyUsed = ownedKnights.count { it.value.strength == 3 }

    val canRecruitTier = ExpansionRulesEngine.canRecruitBasicKnight(localPid, state.knights)
    val canAffordKnight = CatanRulesEngine.canAfford(p, BUILD_COST_KNIGHT)
    val validRecruitSpots = remember(state.board, state.buildings, state.roads, state.ships, state.knights, localPid) {
        ExpansionRulesEngine.getValidKnightPlacementVertices(
            localPid, state.board, state.buildings, state.roads, state.ships, state.knights
        )
    }
    val canRecruit = canAct && canRecruitTier && canAffordKnight && validRecruitSpots.isNotEmpty()
    val recruitLabel = when {
        state.isLocalPlayersTurn && !state.hasRolled -> stringResource(R.string.knights_recruit_button)
        !canRecruitTier -> stringResource(R.string.knights_recruit_maxed)
        !canAffordKnight -> stringResource(R.string.knights_recruit_need_cost)
        validRecruitSpots.isEmpty() -> stringResource(R.string.knights_recruit_no_spot)
        else -> stringResource(R.string.knights_recruit_button)
    }

    // 1. Garrison Summary Card
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairline, AncientShapes.Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.SHIELD,
                    tint = BronzeGoldTrim,
                    size = 15.dp,
                    contentDescription = null
                )
                Text(
                    text = stringResource(R.string.knights_garrison_header),
                    color = Amber300,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                    .padding(horizontal = 8.dp, vertical = 2.dp)
            ) {
                Text(
                    text = "${ownedKnights.size}/6 Deployed",
                    color = Slate200,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.knights_active_strength),
                    color = Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$myActiveStrength",
                    color = if (myActiveStrength > 0) Emerald400 else Slate200,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = "Island: $totalActiveStrength vs $totalCities Cities",
                    color = if (totalActiveStrength >= totalCities) Emerald400 else Rose400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val raidUrgent = state.barbarianPosition >= 5
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Small)
                    .background(if (raidUrgent) Rose950.copy(alpha = 0.65f) else ObsidianMatteRaised)
                    .border(
                        width = 1.dp,
                        color = if (raidUrgent) Rose400.copy(alpha = 0.7f) else BronzeHairlineDim,
                        shape = AncientShapes.Small
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = stringResource(R.string.knights_barbarian_progress),
                    color = if (raidUrgent) Color(0xFFFECDD3) else Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${state.barbarianPosition}/7",
                    color = if (raidUrgent) Rose400 else Amber300,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = if (raidUrgent) "Raid imminent!" else "${(7 - state.barbarianPosition).coerceAtLeast(0)} steps to raid",
                    color = if (raidUrgent) Color(0xFFFDA4AF) else Slate300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            text = stringResource(
                R.string.knights_reserves_summary,
                (2 - basicUsed).coerceAtLeast(0),
                (2 - strongUsed).coerceAtLeast(0),
                (2 - mightyUsed).coerceAtLeast(0)
            ),
            color = Slate300,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )

        if (freeSmith) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(Color(0xFF064E3B).copy(alpha = 0.72f))
                    .border(1.dp, Emerald400, AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.HELMET,
                    tint = Emerald400,
                    size = 14.dp,
                    contentDescription = null
                )
                Text(
                    text = stringResource(R.string.knights_smith_banner, state.smithUpgradesLeft),
                    color = Color(0xFFA7F3D0),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }

        if (state.isLocalPlayersTurn && !state.hasRolled) {
            Text(
                text = stringResource(R.string.knights_roll_first_hint),
                color = Amber200,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 2. Recruit Basic Knight CTA
    Button(
        onClick = {
            haptics.perform(TactilePulse.STONE_TAP)
            viewModel.startRecruitKnightFromModal()
        },
        enabled = canRecruit,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("knight_roster_recruit"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (canRecruit) BronzeGoldTrim else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Amber400,
            contentColor = Slate950,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.HELMET,
                tint = if (canRecruit) Slate950 else Slate400,
                size = 16.dp,
                contentDescription = null
            )
            Text(
                text = recruitLabel,
                fontWeight = FontWeight.Black,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }

    // 3. Owned Knights Roster
    if (ownedKnights.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.HELMET,
                tint = Slate400,
                size = 24.dp,
                contentDescription = null
            )
            Text(
                text = stringResource(R.string.knights_empty_title),
                color = Amber200,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = stringResource(R.string.knights_empty_body),
                color = Slate400,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
        }
        return
    }

    ownedKnights.forEach { (vid, knight) ->
        val isHighlighted = vid == state.highlightedKnightVertex || vid == focusedVertexId
        val adjHexes = remember(state.board, vid) {
            state.board.vertices.getOrNull(vid)?.hexes
                ?.mapNotNull { hid -> state.board.hexes.getOrNull(hid) }
                ?.filter { !it.isFog && it.terrain != TerrainType.SEA }
                ?: emptyList()
        }
        val touchesRobber = !state.isRobberLockedOut && state.robberHex >= 0 &&
            state.board.vertices.getOrNull(vid)?.hexes?.contains(state.robberHex) == true
        val canActivate = canAct && !knight.isActive && CatanRulesEngine.canAfford(p, BUILD_COST_ACTIVATE_KNIGHT)
        val canPromote = canAct &&
            ExpansionRulesEngine.canPromoteKnight(vid, localPid, p, state.knights, state.turnNumber) &&
            (freeSmith || CatanRulesEngine.canAfford(p, BUILD_COST_KNIGHT))
        val moveTargets = if (canAct && knight.canPerformAction(state.turnNumber)) {
            ExpansionRulesEngine.getValidKnightMoveVertices(
                fromVid = vid,
                pid = localPid,
                strength = knight.strength,
                board = state.board,
                buildings = state.buildings,
                roads = state.roads,
                knights = state.knights,
                ships = state.ships
            )
        } else emptyList()
        val canChaseRobber = canAct && ExpansionRulesEngine.canKnightChaseRobber(
            knightVid = vid,
            robberHex = state.robberHex,
            board = state.board,
            knights = state.knights,
            turnNumber = state.turnNumber,
            robberUnlocked = !state.isRobberLockedOut
        )

        val cardBorderColor = when {
            isHighlighted -> Amber400
            touchesRobber -> Rose400.copy(alpha = 0.85f)
            knight.isActive -> Emerald400.copy(alpha = 0.5f)
            else -> BronzeHairlineDim
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(if (isHighlighted) ObsidianMatteSelected.copy(alpha = 0.72f) else ObsidianMatteDeep)
                .border(width = if (isHighlighted) 1.5.dp else 1.dp, color = cardBorderColor, shape = AncientShapes.Panel)
                .testTag("knight_card_$vid")
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Card Header: Tier, Strength, Status, Locate button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.highlightKnightOnMap(vid, closeModal = false) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(if (knight.isActive) localPal.color.copy(alpha = 0.28f) else ObsidianMatteRaised)
                            .border(
                                width = 1.5.dp,
                                color = if (knight.isActive) Emerald400 else Slate400,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.HELMET,
                            tint = if (knight.isActive) Amber300 else Slate300,
                            size = 17.dp,
                            contentDescription = "${knight.tierName} Knight"
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "${knight.tierName} Knight",
                                color = Amber200,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteRaised)
                                    .border(1.dp, BronzeHairline, AncientShapes.Micro)
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = "Str ${knight.strength}",
                                    color = Amber300,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(AncientShapes.Micro)
                                    .background(
                                        if (knight.isActive) Color(0xFF064E3B) else ObsidianMatteRaised
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (knight.isActive) Emerald400 else BronzeHairlineDim,
                                        shape = AncientShapes.Micro
                                    )
                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        if (knight.isActive) R.string.knights_status_active else R.string.knights_status_inactive
                                    ),
                                    color = if (knight.isActive) Emerald400 else Slate300,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.4.sp
                                )
                            }
                            if (knight.isActive && knight.isActivatedThisTurn(state.turnNumber)) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteSelected)
                                        .border(1.dp, Amber400.copy(alpha = 0.7f), AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.knights_status_ready_next_turn),
                                        color = Amber200,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            if (knight.wasPromotedThisTurn(state.turnNumber)) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteRaised)
                                        .border(1.dp, Emerald400.copy(alpha = 0.55f), AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.knights_status_promoted),
                                        color = Emerald400,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            if (knight.hasActedThisTurn(state.turnNumber)) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteRaised)
                                        .border(1.dp, Slate400.copy(alpha = 0.5f), AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.knights_status_acted),
                                        color = Slate400,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            if (touchesRobber) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(Rose950)
                                        .border(1.dp, Rose400, AncientShapes.Micro)
                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.knights_robber_nearby),
                                        color = Color(0xFFFECDD3),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                    }
                }

                // Locate on Map button (48dp touch target)
                Box(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .widthIn(min = 48.dp)
                        .clip(AncientShapes.Small)
                        .background(if (isHighlighted) Color(0xFF1A3547) else ObsidianMatteRaised)
                        .border(
                            width = 1.dp,
                            color = if (isHighlighted) Color(0xFF7CB4CE) else BronzeHairline,
                            shape = AncientShapes.Small
                        )
                        .clickable { viewModel.highlightKnightOnMap(vid, closeModal = true) }
                        .semantics { contentDescription = "Locate ${knight.tierName} Knight on map" }
                        .testTag("knight_locate_$vid")
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.COMPASS,
                            tint = Color(0xFF7CB4CE),
                            size = 13.dp,
                            contentDescription = null
                        )
                        Text(
                            text = stringResource(R.string.knights_locate_button),
                            color = Color(0xFFC7DFEB),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Adjacent Hex Location Chips (Terrain + Number Tokens)
            if (adjHexes.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    adjHexes.forEach { hex ->
                        val isRobberHex = !state.isRobberLockedOut && state.robberHex >= 0 && hex.id == state.robberHex
                        val dotColor = hex.terrain.resource?.fillColor ?: when (hex.terrain) {
                            TerrainType.GOLD -> Amber400
                            TerrainType.DESERT -> Color(0xFFD6B98C)
                            TerrainType.LAKE -> Color(0xFF2FA4B8)
                            else -> Slate400
                        }
                        val terrainLabel = hex.terrain.resource?.displayName ?: when (hex.terrain) {
                            TerrainType.GOLD -> "Gold"
                            TerrainType.DESERT -> "Desert"
                            TerrainType.LAKE -> "Lake"
                            else -> "Land"
                        }
                        val isHotNumber = hex.number == 6 || hex.number == 8
                        Row(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(if (isRobberHex) Rose950.copy(alpha = 0.7f) else ObsidianMattePanel)
                                .border(
                                    width = 1.dp,
                                    color = if (isRobberHex) Rose400 else BronzeHairlineDim,
                                    shape = AncientShapes.Small
                                )
                                .padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                            Text(
                                text = terrainLabel,
                                color = Slate200,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (hex.number != null) {
                                Text(
                                    text = "${hex.number}",
                                    color = if (isHotNumber) Rose400 else Amber200,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            if (isRobberHex) {
                                Text(
                                    text = "Robber",
                                    color = Color(0xFFFDA4AF),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }

            // Action Grid Row 1: Activate & Upgrade (stay open in modal for rapid management)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.activateKnight(vid)
                    },
                    enabled = canActivate,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("knight_action_activate_$vid"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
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
                        text = stringResource(
                            if (knight.isActive) R.string.knights_action_already_active else R.string.knights_action_activate
                        ),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val promoteLabel = when {
                    knight.strength >= 3 -> "Max (Mighty)"
                    knight.wasPromotedThisTurn(state.turnNumber) -> "Promoted"
                    knight.strength == 2 && politicsLv < 3 -> "Needs Pol Lv 3"
                    freeSmith -> "Upgrade (Free)"
                    else -> "To ${if (knight.strength == 1) "Strong" else "Mighty"} (1W 1O)"
                }
                Button(
                    onClick = {
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.promoteKnight(vid)
                    },
                    enabled = canPromote,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("knight_action_promote_$vid"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, if (canPromote) Emerald400 else BronzeHairlineDim),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteRaised,
                        disabledContentColor = Slate400
                    )
                ) {
                    Text(
                        text = promoteLabel,
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Action Grid Row 2: Move & Chase Robber (transition directly to map targeting)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = {
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.startMoveKnight(vid)
                    },
                    enabled = moveTargets.isNotEmpty(),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("knight_action_move_$vid"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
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
                        text = when {
                            moveTargets.isNotEmpty() -> "${stringResource(R.string.knights_action_move)} (${moveTargets.size})"
                            knight.isActive && knight.isActivatedThisTurn(state.turnNumber) -> "Next Turn"
                            else -> stringResource(R.string.knights_action_move)
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Button(
                    onClick = {
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.chaseRobberWithKnight(vid)
                    },
                    enabled = canChaseRobber,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("knight_action_chase_$vid"),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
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
                        text = stringResource(R.string.knights_action_chase_robber),
                        fontWeight = FontWeight.Black,
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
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
    val faceUpVpCards = p.allVpProgressCards
    val indexedOrdinaryCards = p.progressCards.mapIndexedNotNull { idx, card ->
        if (card.isVictoryPoint) null else idx to card
    }
    val isOverLimit = indexedOrdinaryCards.size > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS

    Text(
        text = "Progress Cards are earned on City Gate rolls matching your City Improvement levels (max 4 ordinary cards in hand; Victory Point cards are revealed face up and exempt).",
        color = Slate300,
        fontSize = 11.5.sp,
        lineHeight = 16.sp
    )

    if (isOverLimit) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteSelected)
                .border(1.2.dp, Amber400, AncientShapes.Panel)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("progress_cards_over_limit_banner")
        ) {
            Text(
                text = stringResource(R.string.progress_cards_over_limit_banner, indexedOrdinaryCards.size),
                color = Amber200,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 15.5.sp
            )
        }
    }

    if (faceUpVpCards.isNotEmpty()) {
        Text(
            text = stringResource(R.string.progress_cards_faceup_vp_header),
            color = Amber300,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp,
            modifier = Modifier.testTag("progress_cards_vp_section_header")
        )
        faceUpVpCards.forEachIndexed { vpIdx, card ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Panel)
                    .background(ObsidianMatteSelected)
                    .border(1.2.dp, Amber400.copy(alpha = 0.85f), AncientShapes.Panel)
                    .testTag("faceup_vp_progress_card_$vpIdx")
            ) {
                Image(
                    painter = painterResource(id = gothicCommodityArtDrawable(card.deck.track.commodity)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .matchParentSize()
                        .alpha(0.30f)
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ObsidianMatteSelected.copy(alpha = 0.72f),
                                    ObsidianMatteDeep.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(AncientShapes.Small)
                            .background(card.deck.bgColor.copy(alpha = 0.90f))
                            .border(1.dp, Amber400, AncientShapes.Small),
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(glyph = card.glyph, tint = Amber300, size = 18.dp)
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
                                fontFamily = CinzelFontFamily,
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
                    Box(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep.copy(alpha = 0.92f))
                            .border(1.dp, Amber400, AncientShapes.Small)
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.progress_cards_vp_faceup_tag),
                            color = Amber300,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }

    Text(
        text = stringResource(R.string.progress_cards_hand_header, indexedOrdinaryCards.size),
        color = if (isOverLimit) Amber300 else Slate300,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp,
        modifier = Modifier.testTag("progress_cards_hand_section_header")
    )

    if (indexedOrdinaryCards.isEmpty()) {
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
                text = if (faceUpVpCards.isEmpty()) {
                    "You hold no Progress Cards yet. Upgrade Trade, Politics, or Science to draw cards!"
                } else {
                    "No ordinary Progress Cards in your secret hand (0/4). Your revealed Victory Point cards remain face up above."
                },
                color = Slate400,
                fontSize = 12.sp
            )
        }
        return
    }

    indexedOrdinaryCards.forEach { (idx, card) ->
        val playable = when {
            card == ProgressCardType.ALCHEMIST -> isMyTurn && !state.hasRolled && state.alchemistOverride == null
            card == ProgressCardType.BISHOP -> isMyTurn && state.hasRolled && !state.isRobberLockedOut
            else -> isMyTurn && state.hasRolled
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, card.deck.accentColor.copy(alpha = 0.65f), AncientShapes.Panel)
        ) {
            Image(
                painter = painterResource(id = gothicCommodityArtDrawable(card.deck.track.commodity)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.28f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ObsidianMatteDeep.copy(alpha = 0.68f),
                                ObsidianMatteDeep.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(AncientShapes.Small)
                        .background(card.deck.bgColor.copy(alpha = 0.90f))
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
                            fontFamily = CinzelFontFamily,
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
                Button(
                    onClick = {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.playProgressCard(idx)
                    },
                    enabled = playable,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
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
                        text = when {
                            card == ProgressCardType.ALCHEMIST && state.alchemistOverride != null -> "Dice Set"
                            card == ProgressCardType.ALCHEMIST && state.hasRolled -> "Pre-Roll"
                            card == ProgressCardType.BISHOP && state.isRobberLockedOut -> "Locked"
                            else -> "Play"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun ProgressCardOverflowModalContent(
    state: AppUiState,
    newlyDrawnCard: ProgressCardType?,
    isEndTurnCheck: Boolean,
    viewModel: GameViewModel
) {
    val p = state.players.getOrNull(state.localSeatId) ?: return
    val haptics = rememberAncientHaptics()
    val indexedOrdinary = p.progressCards.mapIndexedNotNull { idx, card ->
        if (card.isVictoryPoint) null else idx to card
    }
    // Highlight the most recently drawn copy of newlyDrawnCard (appended at end of progressCards)
    val newlyDrawnHandIndex = newlyDrawnCard?.let { target ->
        indexedOrdinary.lastOrNull { (_, c) -> c == target }?.first
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteSelected)
            .border(1.2.dp, Amber400, AncientShapes.Panel)
            .padding(12.dp)
            .testTag("progress_overflow_rule_banner")
    ) {
        Text(
            text = if (isEndTurnCheck) {
                stringResource(R.string.progress_overflow_end_turn_banner, indexedOrdinary.size)
            } else {
                stringResource(R.string.progress_overflow_off_turn_banner)
            },
            color = Amber200,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 16.5.sp
        )
    }

    indexedOrdinary.forEach { (idx, card) ->
        val isNewlyDrawn = idx == newlyDrawnHandIndex
        val returnLabel = stringResource(R.string.progress_overflow_return_button, card.deck.displayName)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(if (isNewlyDrawn) ObsidianMatteSelected else ObsidianMatteDeep)
                .border(
                    width = if (isNewlyDrawn) 1.5.dp else 1.dp,
                    color = if (isNewlyDrawn) Amber400 else card.deck.accentColor.copy(alpha = 0.7f),
                    shape = AncientShapes.Panel
                )
                .testTag("overflow_card_row_$idx")
        ) {
            Image(
                painter = painterResource(id = gothicCommodityArtDrawable(card.deck.track.commodity)),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.26f)
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                (if (isNewlyDrawn) ObsidianMatteSelected else ObsidianMatteDeep).copy(alpha = 0.72f),
                                ObsidianMatteDeep.copy(alpha = 0.92f)
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(AncientShapes.Small)
                            .background(card.deck.bgColor.copy(alpha = 0.90f))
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
                                fontFamily = CinzelFontFamily,
                                color = Slate100,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = card.deck.displayName.uppercase(),
                                color = card.deck.accentColor,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                            if (isNewlyDrawn) {
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Micro)
                                        .background(Amber400)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                        .testTag("overflow_new_badge_$idx")
                                ) {
                                    Text(
                                        text = stringResource(R.string.progress_overflow_new_badge),
                                        color = Slate950,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                        }
                        Text(
                            text = card.description,
                            color = Slate300,
                            fontSize = 11.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Button(
                    onClick = {
                        SoundSynthesizer.sfxStoneButtonClick()
                        haptics.perform(TactilePulse.STONE_TAP)
                        viewModel.returnOverflowProgressCard(idx)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .semantics {
                            contentDescription = "Return ${card.displayName} face down to the bottom of the ${card.deck.displayName} deck"
                        }
                        .testTag("return_overflow_card_$idx"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, card.deck.accentColor),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ObsidianMatteRaised,
                        contentColor = Slate100
                    )
                ) {
                    Text(
                        text = returnLabel,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        color = card.deck.accentColor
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
        text = "The Barbarians overwhelmed the realm! Because you contributed the fewest active Knights, choose one of your Cities to be reduced to a Settlement:",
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
            merchant = state.merchant,
            harbormasterOwner = state.harbormasterOwner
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

@Composable
fun BarbarianRewardDeckPickerModalContent(
    state: AppUiState,
    knightStrength: Int,
    barbarianStrength: Int,
    tiedDefenderNames: String,
    viewModel: GameViewModel
) {
    val haptics = rememberAncientHaptics()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.2.dp, Emerald400.copy(alpha = 0.85f), AncientShapes.Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.SHIELD,
                tint = Emerald400,
                size = 20.dp,
                contentDescription = "Realm defended"
            )
            Column {
                Text(
                    text = "REALM DEFENDED ($knightStrength vs $barbarianStrength)!",
                    color = Emerald400,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "Tied Top Defenders: $tiedDefenderNames",
                    color = Amber200,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = "Because defenders tied for the highest active Knight strength, no Defender of the Realm VP is awarded. Instead, choose which Progress Card deck to draw from:",
            color = Slate200,
            fontSize = 11.5.sp,
            lineHeight = 16.sp
        )
    }

    ProgressCardDeck.entries.forEach { deck ->
        val remaining = state.progressDecks[deck]?.size ?: 0
        val available = remaining > 0
        val glyph = when (deck) {
            ProgressCardDeck.TRADE -> AncientGlyph.BALANCE_SCALES
            ProgressCardDeck.POLITICS -> AncientGlyph.HELMET
            ProgressCardDeck.SCIENCE -> AncientGlyph.SCIENCE_GEAR
        }
        val subtitle = when (deck) {
            ProgressCardDeck.TRADE -> "Merchants, harbors, monopolies & commodity mastery"
            ProgressCardDeck.POLITICS -> "Knights, bishops, intrigue, diplomats & Constitution (+1 VP)"
            ProgressCardDeck.SCIENCE -> "Alchemist, crane, medicine, engineering & Printer (+1 VP)"
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(AncientShapes.Button)
                .background(if (available) ObsidianMatteRaised else ObsidianMatteDeep)
                .border(
                    width = if (available) 1.3.dp else 1.dp,
                    color = if (available) deck.accentColor else BronzeHairlineDim,
                    shape = AncientShapes.Button
                )
                .clickable(enabled = available) {
                    haptics.perform(TactilePulse.BRONZE_CONFIRM)
                    viewModel.confirmBarbarianRewardDeck(deck)
                }
                .testTag("barbarian_reward_deck_${deck.name.lowercase()}")
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteDeep)
                    .border(1.2.dp, if (available) deck.accentColor else BronzeHairlineDim, AncientShapes.Small),
                contentAlignment = Alignment.Center
            ) {
                AncientGlyphIcon(
                    glyph = glyph,
                    tint = if (available) deck.accentColor else Slate400,
                    size = 20.dp,
                    contentDescription = "${deck.displayName} Deck"
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "${deck.displayName.uppercase()} DECK",
                    color = if (available) deck.accentColor else Slate400,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = subtitle,
                    color = if (available) Slate200 else Slate400,
                    fontSize = 10.5.sp,
                    lineHeight = 14.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Micro)
                    .background(ObsidianMatteDeep)
                    .border(0.9.dp, if (available) deck.accentColor.copy(alpha = 0.8f) else BronzeHairlineDim, AncientShapes.Micro)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (available) "$remaining left" else "Empty",
                    color = if (available) Amber200 else Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

