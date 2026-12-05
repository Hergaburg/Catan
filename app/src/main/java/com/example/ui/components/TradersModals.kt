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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.AncientGlyph
import com.example.model.EventCardOverlayState
import com.example.model.FishActionType
import com.example.model.GamePhase
import com.example.model.ProgressCardDeck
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
import com.example.ui.theme.Emerald400
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal800
import com.example.ui.theme.SeaTeal900
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FishMarketModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val player = state.players.getOrNull(localPid) ?: return
    val isMyActiveTurn = state.isLocalPlayersTurn &&
        state.phase == GamePhase.PLAY &&
        state.hasRolled &&
        !state.busy
    val isCk = state.board.expansionMode.hasCitiesAndKnights
    val isSeafarers = state.board.expansionMode.hasSeafarers

    var selectedIndices by remember(player.fishTokens) { mutableStateOf(emptySet<Int>()) }
    val selectedSum = selectedIndices.sumOf { idx -> player.fishTokens.getOrNull(idx) ?: 0 }

    // Discrete Fish Token Hand Section with Moonlit Gothic Lake Backdrop
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, SeaTeal800, AncientShapes.Panel)
    ) {
        Image(
            painter = painterResource(id = gothicLakeArtDrawable()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .matchParentSize()
                .alpha(0.32f)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ObsidianMatteDeep.copy(alpha = 0.62f),
                            ObsidianMatteDeep.copy(alpha = 0.90f)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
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
                    AncientGlyphIcon(AncientGlyph.FISH, tint = SeaTeal400, size = 16.dp)
                    Text(
                        text = "Your Fish Tokens (${player.fishTokens.size} / ${TradersRulesEngine.MAX_FISH_TOKENS_PER_PLAYER})",
                        fontFamily = CinzelFontFamily,
                        color = SeaTeal200,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = "Pool: ${state.fishPool.size}",
                    color = Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

        if (player.fishTokens.isEmpty()) {
            Text(
                text = "No fish tokens in hand. Settle beside the Lake (2, 3, 11, 12) or coastal Fishing Grounds (4–6, 8–10).",
                color = Slate400,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        } else {
            Text(
                text = "Tap specific tokens to spend. Overpaying gives no change; spent tokens return to the pool.",
                color = Slate300,
                fontSize = 10.5.sp,
                lineHeight = 14.sp
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                player.fishTokens.forEachIndexed { idx, value ->
                    val isSelected = idx in selectedIndices
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(AncientShapes.Button)
                            .background(if (isSelected) SeaTeal900 else ObsidianMatteRaised)
                            .border(
                                width = if (isSelected) 1.6.dp else 1.dp,
                                color = if (isSelected) SeaTeal200 else SeaTeal800,
                                shape = AncientShapes.Button
                            )
                            .clickable(enabled = isMyActiveTurn) {
                                selectedIndices = if (isSelected) {
                                    selectedIndices - idx
                                } else {
                                    selectedIndices + idx
                                }
                            }
                            .testTag("fish_token_chip_$idx")
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.FISH,
                            tint = if (isSelected) SeaTeal200 else SeaTeal400,
                            size = 14.dp
                        )
                        Text(
                            text = if (value == 1) "1 Fish" else "$value Fish",
                            color = if (isSelected) Color.White else Slate100,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold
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
                    text = "Selected: $selectedSum fish (${selectedIndices.size} ${if (selectedIndices.size == 1) "token" else "tokens"})",
                    color = if (selectedSum > 0) Amber200 else Slate400,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.testTag("fish_selected_sum_text")
                )
                if (selectedIndices.isNotEmpty()) {
                    Text(
                        text = "Clear",
                        color = Rose400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .clickable { selectedIndices = emptySet() }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("fish_clear_selection")
                    )
                }
            }
        }
        }
    }

    // Old Boot Status & Passing Controls
    val oldBootHolderId = state.oldBootHolderId
    if (oldBootHolderId != null) {
        val holdsBoot = oldBootHolderId == localPid
        val bootHolderName = state.players.getOrNull(oldBootHolderId)?.name ?: "Player ${oldBootHolderId + 1}"
        val eligibleTargets = if (holdsBoot) {
            TradersRulesEngine.getEligibleOldBootTargets(
                holderId = localPid,
                players = state.players,
                buildings = state.buildings,
                longestRoadOwner = state.longestRoadOwner,
                largestArmyOwner = state.largestArmyOwner,
                metropolises = state.metropolises,
                merchant = state.merchant,
                harbormasterOwner = state.harbormasterOwner
            )
        } else {
            emptyList()
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.dp, if (holdsBoot) Rose400.copy(alpha = 0.75f) else BronzeHairlineDim, AncientShapes.Panel)
                .padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.OLD_BOOT,
                    tint = if (holdsBoot) Rose400 else Amber300,
                    size = 16.dp
                )
                Text(
                    text = if (holdsBoot) "You Hold the Old Boot" else "Old Boot: $bootHolderName",
                    color = if (holdsBoot) Rose400 else Amber200,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = if (holdsBoot) {
                    "Worth 0 fish (does not count toward 7-token cap). You need ${state.vpTarget + 1} VP to win — your VP total stays unchanged."
                } else {
                    "$bootHolderName needs ${state.vpTarget + 1} VP to win until they pass the Old Boot to a player with equal or higher visible VP."
                },
                color = Slate300,
                fontSize = 10.5.sp,
                lineHeight = 14.sp
            )
            if (holdsBoot) {
                if (eligibleTargets.isEmpty()) {
                    Text(
                        text = "No opponent currently has equal or more visible VP to receive the Old Boot.",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Pass Old Boot to an eligible rival (equal or higher visible VP):",
                        color = Amber200,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        eligibleTargets.forEach { tid ->
                            val rival = state.players[tid]
                            val rivalVisVp = ExpansionRulesEngine.calcTotalVP(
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
                            Button(
                                onClick = { viewModel.passOldBootToPlayer(tid) },
                                enabled = isMyActiveTurn,
                                shape = AncientShapes.Button,
                                border = BorderStroke(1.dp, Rose400),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ObsidianMatteRaised,
                                    contentColor = Slate100,
                                    disabledContainerColor = ObsidianMatteDeep,
                                    disabledContentColor = Slate400
                                ),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("pass_old_boot_$tid")
                            ) {
                                Text(
                                    text = "Give to ${rival.name} ($rivalVisVp VP)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // 5 Official Fish Market Actions
    val canSteal = state.players.any { it.id != localPid && it.totalCards > 0 }
    val canFreeRoad = player.roadsLeft > 0 && CatanRulesEngine.getValidRoadEdges(
        localPid, null, state.board, state.buildings, state.roads, state.ships, state.knights, state.damagedRoads
    ).isNotEmpty()
    val canFreeShip = isSeafarers && player.shipsLeft > 0 && ExpansionRulesEngine.getValidShipEdges(
        localPid, null, state.board, state.buildings, state.roads, state.ships, state.knights, state.pirateHex
    ).isNotEmpty()
    val canFreeCard = if (isCk) {
        ProgressCardDeck.entries.any { !state.progressDecks[it].isNullOrEmpty() }
    } else {
        state.devDeck.isNotEmpty()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = if (isMyActiveTurn) {
                "FISH MARKET ACTIONS"
            } else {
                "FISH MARKET ACTIONS (Available on your turn after rolling)"
            },
            color = Amber300,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.7.sp
        )

        FishActionType.entries.forEach { action ->
            val preconditionMet = when (action) {
                FishActionType.REMOVE_ROBBER -> state.robberHex >= 0
                FishActionType.STEAL_CARD -> canSteal
                FishActionType.TAKE_BANK_RESOURCE -> true
                FishActionType.FREE_ROAD_OR_SHIP -> canFreeRoad || canFreeShip
                FishActionType.FREE_DEV_OR_PROGRESS -> canFreeCard
            }
            val unavailableReason = when {
                !preconditionMet && action == FishActionType.REMOVE_ROBBER -> "Robber is already off the board"
                !preconditionMet && action == FishActionType.STEAL_CARD -> "No opponent holds cards to steal"
                !preconditionMet && action == FishActionType.FREE_ROAD_OR_SHIP -> {
                    if (TradersRulesEngine.hasDamagedRoad(localPid, state.roads, state.damagedRoads)) {
                        "Repair damaged road first"
                    } else {
                        "No valid Road or Ship site"
                    }
                }
                !preconditionMet && action == FishActionType.FREE_DEV_OR_PROGRESS -> "Card deck is empty"
                else -> null
            }
            val canExecute = isMyActiveTurn && preconditionMet && selectedSum >= action.cost
            val overpay = if (selectedSum > action.cost && canExecute) selectedSum - action.cost else 0

            val dynamicTitle = when (action) {
                FishActionType.FREE_ROAD_OR_SHIP -> if (isSeafarers) "Free Road or Ship" else "Free Road"
                FishActionType.FREE_DEV_OR_PROGRESS -> if (isCk) "Free Progress Card" else "Free Development Card"
                else -> action.title
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clip(AncientShapes.Button)
                    .background(if (canExecute) SeaTeal900.copy(alpha = 0.78f) else ObsidianMatteRaised)
                    .border(
                        width = if (canExecute) 1.4.dp else 1.dp,
                        color = if (canExecute) SeaTeal400 else BronzeHairlineDim,
                        shape = AncientShapes.Button
                    )
                    .clickable(enabled = canExecute) {
                        viewModel.spendFishAction(action, selectedIndices)
                    }
                    .testTag("fish_action_${action.cost}")
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(AncientShapes.Small)
                        .background(if (canExecute) SeaTeal400 else ObsidianMatteDeep)
                        .border(1.dp, if (canExecute) SeaTeal200 else BronzeHairlineDim, AncientShapes.Small),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${action.cost}",
                        color = if (canExecute) Slate950 else Slate300,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = dynamicTitle,
                        color = if (canExecute) Amber200 else Slate200,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = unavailableReason ?: action.subtitle,
                        color = if (unavailableReason != null) Rose400 else Slate300,
                        fontSize = 10.sp,
                        lineHeight = 13.5.sp
                    )
                    if (overpay > 0) {
                        Text(
                            text = "Overpaying by +$overpay fish (no change given)",
                            color = Amber300,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
                AncientGlyphIcon(
                    glyph = action.glyph,
                    tint = if (canExecute) SeaTeal200 else Slate400,
                    size = 18.dp
                )
            }
        }
    }
}

@Composable
fun FishStealPickerModalContent(
    state: AppUiState,
    targets: List<Int>,
    viewModel: GameViewModel
) {
    Text(
        text = "Spend 3 Fish — choose any opponent to steal 1 random resource or commodity from:",
        color = Slate300,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
    targets.forEach { tid ->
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
                .border(1.2.dp, SeaTeal400, AncientShapes.Button)
                .clickable { viewModel.confirmFishStealTarget(tid) }
                .testTag("fish_steal_target_$tid")
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tp.name,
                color = state.players.paletteFor(tid).light,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "${tp.totalCards} cards • $vp VP",
                color = Slate200,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun FishFreeRoadOrShipModalContent(
    viewModel: GameViewModel
) {
    Text(
        text = "Spend 5 Fish — choose whether to build 1 free Road or 1 free Ship:",
        color = Slate300,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { viewModel.chooseFishFreeRoadOrShip(asShip = false) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .testTag("fish_choose_road"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.2.dp, BronzeGoldTrim),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteSelected,
                contentColor = Amber200
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.ROAD, tint = BronzeGoldTrim, size = 18.dp)
                Text("Free Road", fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }
        Button(
            onClick = { viewModel.chooseFishFreeRoadOrShip(asShip = true) },
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 56.dp)
                .testTag("fish_choose_ship"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.2.dp, SeaTeal400),
            colors = ButtonDefaults.buttonColors(
                containerColor = SeaTeal900,
                contentColor = SeaTeal200
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.SHIP, tint = SeaTeal200, size = 18.dp)
                Text("Free Ship", fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun FishProgressDeckModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    Text(
        text = "Spend 7 Fish — choose a Cities & Knights Progress Card deck to draw from:",
        color = Slate300,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        ProgressCardDeck.entries.forEach { deck ->
            val remaining = state.progressDecks[deck]?.size ?: 0
            val enabled = remaining > 0
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .clip(AncientShapes.Button)
                    .background(if (enabled) ObsidianMatteSelected else ObsidianMatteDeep)
                    .border(
                        width = 1.2.dp,
                        color = if (enabled) deck.accentColor else BronzeHairlineDim,
                        shape = AncientShapes.Button
                    )
                    .clickable(enabled = enabled) { viewModel.chooseFishProgressDeck(deck) }
                    .testTag("fish_choose_deck_${deck.name.lowercase()}")
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AncientGlyphIcon(deck.track.glyph, tint = deck.accentColor, size = 18.dp)
                    Text(
                        text = "${deck.displayName} Deck",
                        color = if (enabled) Slate100 else Slate400,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Text(
                    text = "$remaining left",
                    color = if (enabled) deck.accentColor else Slate400,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
fun EventCardRevealOverlay(
    overlay: EventCardOverlayState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val num = overlay.card.number
    val isHot = num == 6 || num == 8
    val isSeven = num == 7
    val coinBg = when {
        isSeven -> Brush.radialGradient(listOf(Color(0xFF6B1020), Color(0xFF3E0812)))
        isHot -> Brush.radialGradient(listOf(Color(0xFFE7DEC9), Color(0xFFCBBBA0)))
        else -> Brush.radialGradient(listOf(Color(0xFFE5DCC6), Color(0xFFC4B69C)))
    }
    val coinText = when {
        isSeven -> Color(0xFFFDE68A)
        isHot -> Color(0xFF8C1420)
        else -> Color(0xFF1A1512)
    }
    val badgeBorder = when {
        isSeven -> Rose400
        isHot -> Color(0xFFA8202E)
        else -> BronzeGoldTrim
    }

    Surface(
        modifier = modifier
            .widthIn(max = 360.dp)
            .fillMaxWidth()
            .clickable { onDismiss() }
            .testTag("event_card_overlay"),
        shape = AncientShapes.Modal,
        color = ObsidianMattePanel.copy(alpha = 0.97f),
        border = BorderStroke(1.5.dp, badgeBorder),
        shadowElevation = 20.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_parchment_card_texture),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .matchParentSize()
                    .alpha(0.11f)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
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
                        AncientGlyphIcon(AncientGlyph.EVENT_CARD, tint = BronzeGoldTrim, size = 14.dp)
                        Text(
                            text = "${overlay.rollerName} drew Event Card",
                            color = Amber200,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = "Tap to close",
                        color = Slate400,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (overlay.newYearReshuffled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AncientShapes.Small)
                            .background(SeaTeal900.copy(alpha = 0.85f))
                            .border(1.dp, SeaTeal400, AncientShapes.Small)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AncientGlyphIcon(AncientGlyph.RESTART, tint = SeaTeal200, size = 12.dp)
                        Text(
                            text = "New Year drawn! Reshuffled all 36 cards + New Year.",
                            color = SeaTeal200,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Forged bone-ivory / blood-crimson event coin matching hex number tokens
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(coinBg)
                            .border(2.2.dp, badgeBorder, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = num.toString(),
                            fontFamily = CinzelFontFamily,
                            color = coinText,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black
                        )
                    }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = overlay.card.kind.glyph,
                            tint = badgeBorder,
                            size = 15.dp
                        )
                        Text(
                            text = overlay.card.kind.title,
                            fontFamily = CinzelFontFamily,
                            color = Slate100,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = overlay.eventOutcomeNote.ifBlank { overlay.card.kind.subtitle },
                        color = Slate200,
                        fontSize = 11.sp,
                        lineHeight = 14.5.sp
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (overlay.eventDie != null) {
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep)
                            .border(1.dp, overlay.eventDie.accentColor.copy(alpha = 0.8f), AncientShapes.Small)
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AncientGlyphIcon(overlay.eventDie.glyph, tint = overlay.eventDie.accentColor, size = 11.dp)
                        Text(
                            text = buildString {
                                append(overlay.eventDie.displayName)
                                overlay.redDie?.let { append(" • Red $it") }
                            },
                            color = overlay.eventDie.accentColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }
                Text(
                    text = "${overlay.cardsRemainingBeforeNewYear} before New Year",
                    color = Emerald400,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        }
    }
}
