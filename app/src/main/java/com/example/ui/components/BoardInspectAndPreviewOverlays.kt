package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.model.AncientGlyph
import com.example.model.BoardInspectTarget
import com.example.model.BuildingType
import com.example.model.GamePhase
import com.example.model.HarborType
import com.example.model.PIPS
import com.example.model.TerrainType
import com.example.model.paletteFor
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.Emerald400
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose950
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal800
import com.example.ui.theme.Sky200
import com.example.ui.theme.Sky800
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState

/**
 * Helper to compute the total pip score of a vertex from its adjacent visible land hexes.
 */
fun computeVertexPipSum(state: AppUiState, vertexId: Int): Int {
    val v = state.board.vertices.getOrNull(vertexId) ?: return 0
    return v.hexes.sumOf { hid ->
        val h = state.board.hexes.getOrNull(hid)
        if (h != null && h.isVisibleLand) h.number?.let { PIPS[it] ?: 0 } ?: 0 else 0
    }
}

/**
 * Helper to compute a player's total weighted pip production per roll across all their buildings.
 */
fun computePlayerWeightedPips(state: AppUiState, playerId: Int): Int {
    var total = 0
    state.buildings.forEach { (vid, building) ->
        if (building.owner == playerId) {
            val weight = if (building.type == BuildingType.CITY) 2 else 1
            total += computeVertexPipSum(state, vid) * weight
        }
    }
    return total
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettlementPreviewCard(
    state: AppUiState,
    vertexId: Int,
    isRound2City: Boolean,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val vertex = state.board.vertices.getOrNull(vertexId) ?: return
    val adjacentHexes = vertex.hexes.mapNotNull { state.board.hexes.getOrNull(it) }.filter { it.isVisibleLand }
    val totalPips = adjacentHexes.sumOf { h -> h.number?.let { PIPS[it] ?: 0 } ?: 0 }
    val expectedPct = ((totalPips * 100f) / 36f).let { String.format("%.0f%%", it) }
    val titleLabel = when {
        state.phase == GamePhase.SETUP && isRound2City -> "STARTING CITY PREVIEW"
        state.phase == GamePhase.SETUP -> "SETUP SETTLEMENT PREVIEW"
        else -> "SETTLEMENT YIELD PREVIEW"
    }
    val pipBadgeColor = when {
        totalPips >= 11 -> Amber300
        totalPips >= 7 -> Emerald400
        else -> Slate300
    }

    Surface(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("settlement_preview_card"),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel.copy(alpha = 0.97f),
        border = BorderStroke(1.3.dp, BronzeHairlineBright),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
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
                    AncientGlyphIcon(
                        glyph = if (isRound2City) AncientGlyph.CITY else AncientGlyph.SETTLEMENT,
                        tint = BronzeGoldTrim,
                        size = 14.dp
                    )
                    Text(
                        text = titleLabel,
                        color = Amber200,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteDeep)
                        .border(1.dp, pipBadgeColor.copy(alpha = 0.7f), AncientShapes.Small)
                        .padding(horizontal = 7.dp, vertical = 2.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$totalPips PIPS",
                        color = pipBadgeColor,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "• $expectedPct/roll",
                        color = Slate400,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Adjacent Hex Yield Chips + Harbor Chip
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                adjacentHexes.forEach { hex ->
                    val pips = hex.number?.let { PIPS[it] ?: 0 } ?: 0
                    val isHot = hex.number == 6 || hex.number == 8
                    val swatchColor = hex.terrain.resource?.fillColor ?: when (hex.terrain) {
                        TerrainType.GOLD -> Amber400
                        TerrainType.LAKE -> SeaTeal300Color
                        else -> Slate400
                    }
                    val yieldLabel = when {
                        hex.terrain.resource != null -> hex.terrain.resource.displayName
                        hex.terrain == TerrainType.GOLD -> "Gold (Any)"
                        hex.terrain == TerrainType.LAKE -> "Lake Fish"
                        else -> hex.terrain.displayName
                    }
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep)
                            .border(
                                width = 1.dp,
                                color = if (isHot) Rose400.copy(alpha = 0.65f) else BronzeHairlineDim,
                                shape = AncientShapes.Small
                            )
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                        )
                        Text(
                            text = yieldLabel,
                            color = Slate100,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        if (hex.number != null) {
                            Text(
                                text = "#${hex.number}",
                                color = if (isHot) Rose400 else Amber200,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "•".repeat(pips.coerceAtLeast(1)),
                                color = if (isHot) Rose400 else BronzeGoldTrim,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else if (hex.terrain == TerrainType.LAKE) {
                            Text(
                                text = "2/3/11/12",
                                color = SeaTeal200,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                vertex.port?.let { port ->
                    val portText = if (port == HarborType.ANY) "3:1 Harbor" else "2:1 ${port.resource?.displayName} Port"
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(SeaTeal800)
                            .border(1.dp, SeaTeal400, AncientShapes.Small)
                            .padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.HARBOR_PORT,
                            tint = SeaTeal200,
                            size = 11.dp
                        )
                        Text(
                            text = portText,
                            color = SeaTeal200,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            // Action Row: Helper note + Cancel + Confirm Place
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap corner again or confirm",
                    color = Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(AncientShapes.Button)
                            .background(ObsidianMatteRaised)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                            .clickable(onClick = onCancel)
                            .testTag("cancel_vertex_preview_button")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Button(
                        onClick = onConfirm,
                        shape = AncientShapes.Button,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, BronzeGoldTrim),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber400,
                            contentColor = Slate950
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("confirm_vertex_preview_button")
                    ) {
                        Text(
                            text = if (isRound2City) "Place City" else "Place Here",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

private val SeaTeal300Color = Color(0xFF4FB3B3)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BoardInspectCard(
    state: AppUiState,
    target: BoardInspectTarget,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("board_inspect_card"),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, BronzeHairlineBright),
        shadowElevation = 8.dp
    ) {
        when (target) {
            is BoardInspectTarget.Hex -> {
                val hex = state.board.hexes.getOrNull(target.hexId) ?: return@Surface
                val isRobber = state.robberHex == hex.id
                val isPirate = state.pirateHex == hex.id
                val isMerchant = state.merchant?.hexId == hex.id
                val num = hex.number
                val pips = num?.let { PIPS[it] ?: 0 } ?: 0
                val rolledTimes = num?.let { state.rollCounts[it] ?: 0 } ?: 0
                val isHot = num == 6 || num == 8
                val swatch = hex.terrain.resource?.fillColor ?: when (hex.terrain) {
                    TerrainType.GOLD -> Amber400
                    TerrainType.LAKE -> SeaTeal300Color
                    TerrainType.SEA -> Sky200
                    else -> Slate400
                }
                val titleText = if (hex.isFog) {
                    "Uncharted Fog Sea"
                } else {
                    val resName = hex.terrain.resource?.displayName
                    if (resName != null) "${hex.terrain.displayName} • $resName" else hex.terrain.displayName
                }

                // Adjacent buildings
                val ownerYields = linkedMapOf<Int, Int>()
                if (!hex.isFog) {
                    hex.vertices.forEach { vid ->
                        val b = state.buildings[vid] ?: return@forEach
                        val amt = if (b.type == BuildingType.CITY) 2 else 1
                        ownerYields[b.owner] = (ownerYields[b.owner] ?: 0) + amt
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(swatch)
                                    .border(1.dp, BronzeGoldTrim, CircleShape)
                            )
                            Text(
                                text = titleText,
                                color = Slate100,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteDeep)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .clickable(onClick = onDismiss)
                                .testTag("close_board_inspect_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            AncientGlyphIcon(
                                glyph = AncientGlyph.CLOSE,
                                tint = Slate300,
                                size = 12.dp,
                                contentDescription = "Dismiss hex inspector"
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!hex.isFog && num != null) {
                            val pct = String.format("%.1f%%", (pips * 100f) / 36f)
                            InspectMetaPill(
                                text = "Token #$num • $pips/36 ($pct)",
                                textColor = if (isHot) Rose400 else Amber200,
                                borderColor = if (isHot) Rose400.copy(alpha = 0.6f) else BronzeHairline
                            )
                            InspectMetaPill(
                                text = "Rolled ${rolledTimes}×",
                                textColor = Slate200,
                                borderColor = BronzeHairlineDim
                            )
                        } else if (!hex.isFog && hex.terrain == TerrainType.LAKE) {
                            InspectMetaPill(
                                text = "Produces Fish on 2, 3, 11, 12",
                                textColor = SeaTeal200,
                                borderColor = SeaTeal400
                            )
                        } else if (hex.isFog) {
                            InspectMetaPill(
                                text = "Sail or build adjacent to explore",
                                textColor = Sky200,
                                borderColor = Sky800
                            )
                        }

                        if (!hex.isFog && state.board.expansionMode.hasCitiesAndKnights) {
                            hex.terrain.commodity?.let { comm ->
                                InspectMetaPill(
                                    text = "Cities yield ${comm.displayName}",
                                    textColor = Amber200,
                                    borderColor = BronzeHairlineDim
                                )
                            }
                        }
                        if (isRobber) {
                            InspectMetaPill(
                                text = "Robber Blocking",
                                textColor = Rose400,
                                borderColor = Rose400,
                                bgColor = Rose950
                            )
                        }
                        if (isPirate) {
                            InspectMetaPill(
                                text = "Pirate Present",
                                textColor = Sky200,
                                borderColor = Sky200.copy(alpha = 0.6f),
                                bgColor = Sky800
                            )
                        }
                        if (isMerchant) {
                            val mOwner = state.merchant.let { state.players.getOrNull(it.ownerId)?.name } ?: "Merchant"
                            InspectMetaPill(
                                text = "Merchant ($mOwner • 2:1)",
                                textColor = Amber200,
                                borderColor = BronzeGoldTrim
                            )
                        }
                    }

                    if (!hex.isFog && hex.isVisibleLand) {
                        if (ownerYields.isEmpty()) {
                            Text(
                                text = "No adjacent settlements or cities yet.",
                                color = Slate400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Yield on hit:",
                                    color = Slate400,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                ownerYields.forEach { (pid, amt) ->
                                    val pl = state.players.getOrNull(pid) ?: return@forEach
                                    val pal = state.players.paletteFor(pid)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(pal.color)
                                        )
                                        Text(
                                            text = "${pl.name} (+$amt)",
                                            color = Slate200,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            is BoardInspectTarget.Harbor -> {
                val harbor = state.board.harbors.firstOrNull { it.edgeId == target.edgeId } ?: return@Surface
                val harborTitle = if (harbor.type == HarborType.ANY) {
                    "3:1 Generic Harbor"
                } else {
                    "2:1 ${harbor.type.resource?.displayName} Harbor"
                }
                val harborRule = if (harbor.type == HarborType.ANY) {
                    "Trade any 3 identical resources for 1 resource of your choice."
                } else {
                    "Trade 2 ${harbor.type.resource?.displayName} for any 1 resource from the bank."
                }
                val owners = listOfNotNull(
                    state.buildings[harbor.v1]?.owner,
                    state.buildings[harbor.v2]?.owner
                ).distinct()

                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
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
                            AncientGlyphIcon(
                                glyph = AncientGlyph.HARBOR_PORT,
                                tint = SeaTeal200,
                                size = 14.dp
                            )
                            Text(
                                text = harborTitle,
                                color = Slate100,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteDeep)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .clickable(onClick = onDismiss)
                                .testTag("close_board_inspect_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            AncientGlyphIcon(
                                glyph = AncientGlyph.CLOSE,
                                tint = Slate300,
                                size = 12.dp,
                                contentDescription = "Dismiss harbor inspector"
                            )
                        }
                    }
                    Text(
                        text = harborRule,
                        color = Slate300,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp
                    )
                    if (owners.isEmpty()) {
                        Text(
                            text = "Unclaimed • Build on either pier vertex to unlock.",
                            color = Amber200,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Controlled by:",
                                color = Slate400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            owners.forEach { pid ->
                                val pl = state.players.getOrNull(pid) ?: return@forEach
                                val pal = state.players.paletteFor(pid)
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(pal.color)
                                    )
                                    Text(
                                        text = pl.name,
                                        color = Slate100,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerSpotlightBanner(
    state: AppUiState,
    playerId: Int,
    onOpenVpChart: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val player = state.players.getOrNull(playerId) ?: return
    val pal = state.players.paletteFor(playerId)
    val includeSecret = playerId == state.localSeatId || state.phase == GamePhase.GAMEOVER
    val vp = ExpansionRulesEngine.calcTotalVP(
        pid = playerId,
        includeSecret = includeSecret,
        players = state.players,
        buildings = state.buildings,
        longestRoadOwner = state.longestRoadOwner,
        largestArmyOwner = state.largestArmyOwner,
        metropolises = state.metropolises,
        merchant = state.merchant,
        harbormasterOwner = state.harbormasterOwner
    )
    val weightedPips = computePlayerWeightedPips(state, playerId)
    val ports = CatanRulesEngine.getPlayerPorts(playerId, state.board, state.buildings)
    val portsText = if (ports.isEmpty()) "None" else ports.joinToString(", ") {
        if (it == HarborType.ANY) "3:1" else "2:1 ${it.resource?.shortCode ?: ""}"
    }

    Surface(
        modifier = modifier
            .widthIn(max = 460.dp)
            .fillMaxWidth()
            .testTag("player_spotlight_banner"),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel.copy(alpha = 0.96f),
        border = BorderStroke(1.3.dp, BronzeGoldTrim),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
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
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(pal.color)
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    )
                    Text(
                        text = "${player.name} Spotlight",
                        color = Slate100,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "• $vp/${state.vpTarget} VP",
                        color = Amber200,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 30.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteSelected)
                            .border(1.dp, BronzeHairline, AncientShapes.Small)
                            .clickable(onClick = onOpenVpChart)
                            .testTag("spotlight_open_vp_button")
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "VP Chart",
                            color = Amber200,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                            .clickable(onClick = onDismiss)
                            .testTag("close_player_spotlight_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.CLOSE,
                            tint = Slate300,
                            size = 12.dp,
                            contentDescription = "Dismiss player spotlight"
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                InspectMetaPill(
                    text = "$weightedPips Pips/Roll",
                    textColor = Amber200,
                    borderColor = BronzeHairline
                )
                InspectMetaPill(
                    text = "Road ${player.longestRoadLen}",
                    textColor = if (state.longestRoadOwner == playerId) Amber300 else Slate200,
                    borderColor = if (state.longestRoadOwner == playerId) BronzeGoldTrim else BronzeHairlineDim
                )
                if (!state.board.expansionMode.hasCitiesAndKnights) {
                    InspectMetaPill(
                        text = "Army ${player.knights}",
                        textColor = if (state.largestArmyOwner == playerId) Amber300 else Slate200,
                        borderColor = if (state.largestArmyOwner == playerId) BronzeGoldTrim else BronzeHairlineDim
                    )
                }
                InspectMetaPill(
                    text = "Ports: $portsText",
                    textColor = if (ports.isNotEmpty()) SeaTeal200 else Slate400,
                    borderColor = if (ports.isNotEmpty()) SeaTeal400 else BronzeHairlineDim
                )
            }
        }
    }
}

@Composable
private fun InspectMetaPill(
    text: String,
    textColor: Color,
    borderColor: Color,
    bgColor: Color = ObsidianMatteDeep
) {
    Box(
        modifier = Modifier
            .clip(AncientShapes.Small)
            .background(bgColor)
            .border(1.dp, borderColor, AncientShapes.Small)
            .padding(horizontal = 6.5.dp, vertical = 2.5.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
