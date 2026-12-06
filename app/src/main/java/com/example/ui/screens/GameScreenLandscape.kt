package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AncientGlyph
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_CITY_MEDICINE
import com.example.model.BUILD_COST_CITY_WALL
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.GamePhase
import com.example.model.PlayMode
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.UiMode
import com.example.model.paletteFor
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.BoardViewportTransform
import com.example.ui.components.CityImprovementTrackDockStrip
import com.example.ui.components.LanInGameStatusBar
import com.example.ui.components.MultiplayerTurnTimerStrip
import com.example.ui.components.ResourceHandCard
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
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose950
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal800
import com.example.ui.theme.SeaTeal900
import com.example.ui.theme.Sky200
import com.example.ui.theme.Sky400
import com.example.ui.theme.Sky800
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.ui.theme.TerracottaBronze
import com.example.ui.theme.TerracottaDark
import com.example.ui.theme.Violet400
import com.example.ui.theme.Violet800
import com.example.ui.theme.Violet900
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

/**
 * Landscape 3-column game layout tailored for phones held sideways and tablets:
 * Left Telemetry & Utility Rail | Center Full-Height Interactive Board | Right Hand & Command Rail.
 */
@Composable
internal fun LandscapeGameLayout(
    layoutProfile: MatchLayoutProfile,
    state: AppUiState,
    viewModel: GameViewModel,
    zoomScale: Float,
    panOffset: Offset,
    fillViewportScale: Float,
    boardTransform: BoardViewportTransform,
    onTransformGesture: (Float, Offset) -> Unit,
    onZoomChange: (Float, Offset) -> Unit,
    onToggleFitFill: () -> Unit,
    onViewportChanged: (BoardViewportTransform) -> Unit,
    onPlayerChipPositioned: (Int, Offset) -> Unit,
    onResourceCardPositioned: (ResourceType, Offset) -> Unit,
    onCommodityCardPositioned: (CommodityType, Offset) -> Unit
) {
    Row(modifier = Modifier.fillMaxSize()) {
        // 1. LEFT RAIL: Adaptive Telemetry, Utilities, Player Score Stack, Barbarians & Ticker
        LandscapeLeftTelemetryRail(
            layoutProfile = layoutProfile,
            state = state,
            viewModel = viewModel,
            onPlayerChipPositioned = onPlayerChipPositioned,
            modifier = Modifier
                .width(layoutProfile.landscapeLeftRailWidth)
                .fillMaxHeight()
        )

        // Hairline Bronze Vertical Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(BronzeHairlineDim)
        )

        // 2. CENTER FULL-HEIGHT HEX BOARD STAGE (widened dynamically in lighter & wide-board modes)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            if (state.playMode.isLan) {
                LanInGameStatusBar(state = state, viewModel = viewModel)
            }
            if (state.turnTimer.active) {
                MultiplayerTurnTimerStrip(state = state)
            }
            GameBoardStage(
                state = state,
                viewModel = viewModel,
                zoomScale = zoomScale,
                panOffset = panOffset,
                fillViewportScale = fillViewportScale,
                boardTransform = boardTransform,
                onTransformGesture = onTransformGesture,
                onZoomChange = onZoomChange,
                onToggleFitFill = onToggleFitFill,
                onViewportChanged = onViewportChanged,
                isLandscape = true,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }

        // Hairline Bronze Vertical Divider
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .background(BronzeHairline)
        )

        // 3. RIGHT RAIL: Adaptive Hand Summary, Scaled Cards, Build/Action Grid & Pinned Primary CTA
        LandscapeRightCommandRail(
            layoutProfile = layoutProfile,
            state = state,
            viewModel = viewModel,
            onResourceCardPositioned = onResourceCardPositioned,
            onCommodityCardPositioned = onCommodityCardPositioned,
            modifier = Modifier
                .width(layoutProfile.landscapeRightRailWidth)
                .fillMaxHeight()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LandscapeLeftTelemetryRail(
    layoutProfile: MatchLayoutProfile,
    state: AppUiState,
    viewModel: GameViewModel,
    onPlayerChipPositioned: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val cur = state.players.getOrNull(state.currentPlayer)
    val turnBadgeText = when (state.phase) {
        GamePhase.SETUP -> {
            val round = if (state.setupIdx < state.players.size) "R1" else "R2"
            "Setup $round • ${cur?.name ?: "You"}"
        }
        GamePhase.GAMEOVER -> "Match Complete"
        GamePhase.PLAY -> "T${state.turnNumber} • ${cur?.name ?: "You"}"
    }
    val orderedPlayers = remember(state.players, state.turnOrder) {
        if (state.turnOrder.size == state.players.size) {
            state.turnOrder.mapNotNull { pid -> state.players.getOrNull(pid) }
        } else {
            state.players
        }
    }
    val hasCK = state.board.expansionMode.hasCitiesAndKnights
    val slabMinHeight = when {
        layoutProfile.landscapeRailDistributeVertically && !hasCK && orderedPlayers.size <= 3 -> 64.dp
        layoutProfile.landscapeRailDistributeVertically && !hasCK && orderedPlayers.size == 4 -> 54.dp
        layoutProfile.densityTier == MatchDensityTier.SPACIOUS -> 50.dp
        else -> 0.dp
    }

    Column(
        modifier = modifier
            .background(ObsidianMatteDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Start + WindowInsetsSides.Vertical))
            .padding(horizontal = layoutProfile.hudOuterPadH, vertical = layoutProfile.hudOuterPadV),
        verticalArrangement = Arrangement.spacedBy(layoutProfile.hudRowGap)
    ) {
        // Turn Indicator + Menu Shortcut Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = layoutProfile.hudButtonMinHeight)
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteSelected)
                    .border(1.dp, BronzeHairline, AncientShapes.Small)
                    .padding(horizontal = 7.dp, vertical = layoutProfile.turnBadgePadV),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = turnBadgeText,
                    color = Amber200,
                    fontSize = layoutProfile.turnBadgeFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            HudSlabButton(
                glyph = AncientGlyph.MENU,
                glyphTint = BronzeGoldTrim,
                contentDescription = "Open menu",
                minHeight = layoutProfile.hudButtonMinHeight,
                horizontalPad = layoutProfile.hudButtonPadH,
                glyphSize = layoutProfile.hudButtonGlyphSize,
                fontSize = layoutProfile.hudButtonFontSize,
                onClick = { viewModel.openModal(ActiveModal.Menu) },
                tag = "btn_menu"
            )
        }

        // Adaptive Utility Actions Flow
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            HudSlabButton(
                glyph = if (state.soundEnabled) AncientGlyph.SOUND_ON else AncientGlyph.SOUND_OFF,
                glyphTint = if (state.soundEnabled) BronzeGoldTrim else Slate400,
                contentDescription = if (state.soundEnabled) "Mute sound" else "Enable sound",
                minHeight = layoutProfile.hudButtonMinHeight,
                horizontalPad = layoutProfile.hudButtonPadH,
                glyphSize = layoutProfile.hudButtonGlyphSize,
                fontSize = layoutProfile.hudButtonFontSize,
                onClick = { viewModel.toggleSound() },
                tag = "btn_sound"
            )
            HudSlabButton(
                text = state.aiSpeed.label,
                minHeight = layoutProfile.hudButtonMinHeight,
                horizontalPad = layoutProfile.hudButtonPadH,
                glyphSize = layoutProfile.hudButtonGlyphSize,
                fontSize = layoutProfile.hudButtonFontSize,
                onClick = { viewModel.toggleAiSpeed() },
                tag = "btn_speed"
            )
            HudSlabButton(
                glyph = AncientGlyph.TROPHY,
                glyphTint = BronzeGoldTrim,
                text = "VP",
                textColor = Amber200,
                minHeight = layoutProfile.hudButtonMinHeight,
                horizontalPad = layoutProfile.hudButtonPadH,
                glyphSize = layoutProfile.hudButtonGlyphSize,
                fontSize = layoutProfile.hudButtonFontSize,
                onClick = { viewModel.openModal(ActiveModal.VictoryPoints) },
                tag = "btn_vp_summary"
            )
            HudSlabButton(
                glyph = AncientGlyph.SCROLL,
                glyphTint = Slate300,
                text = "Log",
                minHeight = layoutProfile.hudButtonMinHeight,
                horizontalPad = layoutProfile.hudButtonPadH,
                glyphSize = layoutProfile.hudButtonGlyphSize,
                fontSize = layoutProfile.hudButtonFontSize,
                onClick = { viewModel.openModal(ActiveModal.Log) },
                tag = "btn_log"
            )
            if (state.playMode == PlayMode.SOLO && state.aiTradeOffersMuted) {
                HudSlabButton(
                    text = "Offers: Off",
                    textColor = Rose400,
                    minHeight = layoutProfile.hudButtonMinHeight,
                    horizontalPad = layoutProfile.hudButtonPadH,
                    glyphSize = layoutProfile.hudButtonGlyphSize,
                    fontSize = layoutProfile.hudButtonFontSize,
                    onClick = { viewModel.toggleAiTradeOffersMuted() },
                    tag = "btn_unmute_ai_trades"
                )
            }
        }

        // Scrollable Vertical Stack of Player Score Slabs (scales comfortably to eliminate dead void)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(layoutProfile.hudRowGap)
        ) {
            orderedPlayers.forEach { player ->
                PlayerScoreSlab(
                    player = player,
                    state = state,
                    layoutProfile = layoutProfile,
                    onClick = { viewModel.openModal(ActiveModal.VictoryPoints) },
                    onPositionedCenter = { center -> onPlayerChipPositioned(player.id, center) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (slabMinHeight > 0.dp) Modifier.heightIn(min = slabMinHeight) else Modifier)
                )
            }
        }

        // Anchored Bottom: C&K Barbarian Track + Tappable Event Ticker
        if (hasCK) {
            BarbarianRaidStrip(
                state = state,
                compact = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Small)
                .background(ObsidianMattePanel)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                .clickable { viewModel.openModal(ActiveModal.Log) }
                .testTag("hud_event_ticker")
                .padding(horizontal = 7.dp, vertical = layoutProfile.tickerPadV),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            state.eventTickerGlyph?.let { glyph ->
                AncientGlyphIcon(
                    glyph = glyph,
                    tint = BronzeGoldTrim,
                    size = layoutProfile.playerStatGlyphSize + 1.5.dp
                )
            }
            Text(
                text = state.eventTicker,
                color = Slate300,
                fontSize = layoutProfile.tickerFontSize,
                lineHeight = layoutProfile.tickerFontSize * 1.25f,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LandscapeRightCommandRail(
    layoutProfile: MatchLayoutProfile,
    state: AppUiState,
    viewModel: GameViewModel,
    onResourceCardPositioned: (ResourceType, Offset) -> Unit,
    onCommodityCardPositioned: (CommodityType, Offset) -> Unit,
    modifier: Modifier = Modifier
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val localPal = state.players.paletteFor(localPid)
    val isSeafarers = state.board.expansionMode.hasSeafarers
    val isCK = state.board.expansionMode.hasCitiesAndKnights
    val total = p.totalCards
    val handLimit = ExpansionRulesEngine.getHandLimit(localPid, state.buildings, state.cityWalls)
    val risk = total > handLimit

    val blockingModes = setOf(
        UiMode.MOVE_ROBBER, UiMode.MOVE_ROBBER_OR_PIRATE, UiMode.PLACE_MERCHANT,
        UiMode.INVENTOR_PICK_HEX_1, UiMode.INVENTOR_PICK_HEX_2,
        UiMode.DIPLOMAT_REMOVE_ROAD, UiMode.INTRIGUE_REMOVE_KNIGHT, UiMode.DESERTER_PICK_KNIGHT,
        UiMode.EARTHQUAKE_DAMAGE_ROAD, UiMode.FREE_SHIP_FISH
    )
    val myTurn = state.phase == GamePhase.PLAY && state.isLocalPlayersTurn && !state.busy
    val canAct = myTurn && state.hasRolled && state.uiMode !in blockingModes &&
        state.freeRoadsLeft == 0 && state.freeShipsFishLeft == 0

    val hasDamagedRoad = TradersRulesEngine.hasDamagedRoad(localPid, state.roads, state.damagedRoads)
    val canRepairRoad = canAct && hasDamagedRoad && CatanRulesEngine.canAfford(p, BUILD_COST_ROAD)
    val canRoad = canAct && !hasDamagedRoad && p.roadsLeft > 0 &&
        CatanRulesEngine.canAfford(p, BUILD_COST_ROAD) &&
        CatanRulesEngine.getValidRoadEdges(
            localPid, null, state.board, state.buildings, state.roads, state.ships, state.knights, state.damagedRoads
        ).isNotEmpty()
    val hasFishermen = state.tradersConfig.enableFishermen
    val hasEventCards = state.tradersConfig.enableEventCards
    val canOpenFishMarket = hasFishermen && state.phase == GamePhase.PLAY &&
        state.uiMode !in blockingModes && !state.busy &&
        state.freeRoadsLeft == 0 && state.freeShipsFishLeft == 0

    val canSettle = canAct && p.settlementsLeft > 0 &&
        CatanRulesEngine.canAfford(p, BUILD_COST_SETTLEMENT) &&
        CatanRulesEngine.getValidSettlementVertices(localPid, false, state.board, state.buildings, state.roads, state.ships, state.knights).isNotEmpty()

    val cityCost = if (state.medicineDiscountActive) BUILD_COST_CITY_MEDICINE else BUILD_COST_CITY
    val canCity = canAct && p.citiesLeft > 0 &&
        CatanRulesEngine.canAfford(p, cityCost) &&
        CatanRulesEngine.getValidCityVertices(localPid, state.buildings).isNotEmpty()

    val canShip = isSeafarers && canAct && p.shipsLeft > 0 &&
        CatanRulesEngine.canAfford(p, BUILD_COST_SHIP) &&
        ExpansionRulesEngine.getValidShipEdges(localPid, null, state.board, state.buildings, state.roads, state.ships, state.knights, state.pirateHex).isNotEmpty()

    val canSailShip = isSeafarers && canAct && !state.shipMovedThisTurn &&
        ExpansionRulesEngine.getMovableShipEdges(localPid, state.turnNumber, state.board, state.buildings, state.ships, state.pirateHex).isNotEmpty()

    val myKnightsCount = if (isCK) state.knights.values.count { it.owner == localPid } else 0
    val canOpenKnights = isCK && myTurn && state.uiMode !in blockingModes && state.freeRoadsLeft == 0
    val hasSmithUpgradePending = isCK && canAct && state.smithUpgradesLeft > 0 &&
        state.knights.values.any { it.owner == localPid && it.strength < 3 }

    val canCityWall = isCK && canAct &&
        (state.engineerFreeWallActive || CatanRulesEngine.canAfford(p, BUILD_COST_CITY_WALL)) &&
        ExpansionRulesEngine.getValidCityWallVertices(localPid, state.buildings, state.cityWalls).isNotEmpty()

    val alchemistIdx = p.progressCards.indexOf(ProgressCardType.ALCHEMIST)
    val hasAlchemistPreRoll = isCK && myTurn && !state.hasRolled &&
        state.alchemistOverride == null &&
        alchemistIdx != -1

    val canBuyDev = !isCK && canAct && state.devDeck.isNotEmpty() && CatanRulesEngine.canAfford(p, BUILD_COST_DEV)
    val playableDevs = p.dev.count { it != DevCardType.VP }
    val canOpenDev = if (isCK) {
        myTurn && state.uiMode !in blockingModes && state.freeRoadsLeft == 0
    } else {
        myTurn && state.uiMode !in blockingModes && state.freeRoadsLeft == 0 &&
            (canBuyDev || playableDevs > 0 || (p.dev.size + p.newDev.size) > 0)
    }

    Surface(
        modifier = modifier,
        color = ObsidianMatteDeep,
        border = BorderStroke(0.dp, Color.Transparent),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.End + WindowInsetsSides.Vertical))
                .padding(horizontal = layoutProfile.dockOuterPadH, vertical = layoutProfile.dockOuterPadV),
            verticalArrangement = Arrangement.spacedBy(layoutProfile.dockSectionGap)
        ) {
            // 1. Adaptive Hand Summary & Details Header
            Column(verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (layoutProfile.densityTier == MatchDensityTier.SPACIOUS) 9.dp else 8.dp)
                                .clip(CircleShape)
                                .background(localPal.color)
                                .border(1.dp, localPal.outline, CircleShape)
                        )
                        Text(
                            text = if (p.name.equals("You", ignoreCase = true)) "HAND" else p.name.uppercase(),
                            color = Amber300,
                            fontSize = layoutProfile.handHeaderFontSize,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(if (risk) Rose950 else ObsidianMatteRaised)
                                .border(
                                    width = 1.dp,
                                    color = if (risk) Rose400 else BronzeHairlineDim,
                                    shape = AncientShapes.Small
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = if (risk) "$total/$handLimit!" else "$total/$handLimit",
                                color = if (risk) Color(0xFFFECDD3) else Slate200,
                                fontSize = layoutProfile.handChipFontSize,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .heightIn(min = if (layoutProfile.densityTier == MatchDensityTier.SPACIOUS) 30.dp else 26.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteRaised)
                            .border(1.dp, BronzeHairline, AncientShapes.Small)
                            .clickable { viewModel.openModal(ActiveModal.Details) }
                            .testTag("btn_inventory_details")
                            .padding(horizontal = 7.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Details",
                            color = Amber200,
                            fontSize = layoutProfile.handHeaderFontSize,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Piece Stock Counters Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AncientGlyphIcon(AncientGlyph.ROAD, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                        Text("${p.roadsLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                    }
                    if (isSeafarers) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            AncientGlyphIcon(AncientGlyph.SHIP, tint = Color(0xFF7CB4CE), size = layoutProfile.handCounterGlyphSize)
                            Text("${p.shipsLeft}", color = Slate300, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AncientGlyphIcon(AncientGlyph.SETTLEMENT, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                        Text("${p.settlementsLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AncientGlyphIcon(AncientGlyph.CITY, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                        Text("${p.citiesLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Scrollable Middle Section: Scaled Resource Hand + Commodities + Action Grid
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = if (layoutProfile.landscapeRailDistributeVertically) {
                    Arrangement.spacedBy(layoutProfile.dockSectionGap, Alignment.CenterVertically)
                } else {
                    Arrangement.spacedBy(layoutProfile.dockSectionGap)
                }
            ) {
                // 5 Adaptive Resource Cards in a Single Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(layoutProfile.resourceCardGap)
                ) {
                    ResourceType.entries.forEach { res ->
                        val count = p.res[res] ?: 0
                        val rate = ExpansionRulesEngine.getEffectiveResourceTradeRate(
                            localPid, res, state.board, state.buildings, state.merchant
                        )
                        val pops = state.cardDeltaPops.filter { it.resource == res }
                        ResourceHandCard(
                            resource = res,
                            count = count,
                            tradeRate = rate,
                            deltaPops = pops,
                            harvestGlowCount = state.harvestGlowResources[res] ?: 0,
                            paceMultiplier = state.aiSpeed.multiplier,
                            compact = true,
                            minHeight = layoutProfile.resourceCardMinHeight,
                            emblemSize = layoutProfile.resourceEmblemSize,
                            labelFontSize = layoutProfile.resourceLabelFontSize,
                            countFontSize = layoutProfile.resourceCountFontSize,
                            badgeFontSize = layoutProfile.resourceBadgeFontSize,
                            verticalPad = layoutProfile.resourceCardPadV,
                            useShortLabel = layoutProfile.resourceCardShortLabel,
                            onClick = {
                                if (canAct && count >= 1) {
                                    viewModel.openModal(ActiveModal.Trade(preselectedGive = res))
                                } else {
                                    viewModel.openModal(ActiveModal.Details)
                                }
                            },
                            onPositionedCenter = { center ->
                                onResourceCardPositioned(res, center)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Cities & Knights Adaptive Commodities & Track Strip
                if (isCK) {
                    CityImprovementTrackDockStrip(
                        state = state,
                        player = p,
                        canAct = canAct,
                        commodityDeltaPops = state.commodityDeltaPops,
                        harvestGlowCommodities = state.harvestGlowCommodities,
                        paceMultiplier = state.aiSpeed.multiplier,
                        compact = true,
                        cardMinHeight = layoutProfile.commodityCardMinHeight,
                        emblemSize = layoutProfile.commodityEmblemSize,
                        countFontSize = layoutProfile.commodityCountFontSize,
                        onOpenTrack = { track ->
                            viewModel.openModal(ActiveModal.CityImprovements(initialTrack = track))
                        },
                        onCommodityCardPositioned = onCommodityCardPositioned
                    )
                }

                // Core Build Row (Road, Settle, City)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                ) {
                    if (hasDamagedRoad) {
                        DockActionButton(
                            glyph = AncientGlyph.WRENCH,
                            label = "Repair",
                            enabled = canRepairRoad,
                            highlighted = state.uiMode == UiMode.REPAIR_DAMAGED_ROAD || canRepairRoad,
                            bgColor = Rose950,
                            borderColor = Rose400,
                            glyphTint = Rose400,
                            onClick = { viewModel.toggleBuildMode(UiMode.REPAIR_DAMAGED_ROAD) },
                            tag = "act_repair_road_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        DockActionButton(
                            glyph = AncientGlyph.ROAD,
                            label = "Road",
                            enabled = canRoad,
                            highlighted = state.uiMode == UiMode.BUILD_ROAD,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_ROAD) },
                            tag = "act_road_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DockActionButton(
                        glyph = AncientGlyph.SETTLEMENT,
                        label = "Settle",
                        enabled = canSettle,
                        highlighted = state.uiMode == UiMode.BUILD_SETTLEMENT,
                        onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SETTLEMENT) },
                        tag = "act_settle_button",
                        height = layoutProfile.actionButtonHeight,
                        glyphSize = layoutProfile.actionButtonGlyphSize,
                        fontSize = layoutProfile.actionButtonFontSize,
                        compact = layoutProfile.actionButtonCompact,
                        modifier = Modifier.weight(1f)
                    )
                    DockActionButton(
                        glyph = AncientGlyph.CITY,
                        label = "City",
                        enabled = canCity,
                        highlighted = state.uiMode == UiMode.BUILD_CITY,
                        onClick = { viewModel.toggleBuildMode(UiMode.BUILD_CITY) },
                        tag = "act_city_button",
                        height = layoutProfile.actionButtonHeight,
                        glyphSize = layoutProfile.actionButtonGlyphSize,
                        fontSize = layoutProfile.actionButtonFontSize,
                        compact = layoutProfile.actionButtonCompact,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Trade + Cards/Dev Row (2 Wide Columns for Badge Readability)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                ) {
                    DockActionButton(
                        glyph = AncientGlyph.BALANCE_SCALES,
                        label = "Trade",
                        enabled = canAct,
                        highlighted = false,
                        bgColor = TerracottaDark,
                        borderColor = TerracottaBronze.copy(alpha = 0.7f),
                        glyphTint = BronzeGoldTrim,
                        onClick = { viewModel.openModal(ActiveModal.Trade()) },
                        tag = "act_trade_button",
                        height = layoutProfile.actionButtonHeight,
                        glyphSize = layoutProfile.actionButtonGlyphSize,
                        fontSize = layoutProfile.actionButtonFontSize,
                        compact = layoutProfile.actionButtonCompact,
                        modifier = Modifier.weight(1f)
                    )

                    if (isCK) {
                        val ordinaryCount = p.ordinaryProgressCards.size
                        val overHandLimit = ordinaryCount > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS
                        DockActionButton(
                            glyph = AncientGlyph.SCROLL,
                            label = stringResource(R.string.progress_cards_dock_short_label),
                            enabled = canOpenDev,
                            highlighted = overHandLimit,
                            bgColor = if (overHandLimit) ObsidianMatteSelected else Violet900,
                            borderColor = if (overHandLimit) Amber400 else Violet400.copy(alpha = 0.55f),
                            glyphTint = if (overHandLimit) Amber300 else Violet400,
                            badgeText = stringResource(R.string.progress_cards_dock_count_badge, ordinaryCount),
                            badgeBgColor = if (overHandLimit) Amber400 else Violet800,
                            badgeTextColor = if (overHandLimit) Slate950 else Slate100,
                            badgeBorderColor = if (overHandLimit) BronzeGoldTrim else Violet400,
                            contentDescriptionOverride = stringResource(R.string.progress_cards_dock_cd, ordinaryCount),
                            onClick = { viewModel.openModal(ActiveModal.ProgressCards) },
                            tag = "act_progress_cards_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1.1f)
                        )
                    } else {
                        val devCount = p.dev.size + p.newDev.size
                        DockActionButton(
                            glyph = AncientGlyph.SCROLL,
                            label = stringResource(R.string.dev_cards_dock_short_label),
                            enabled = canOpenDev,
                            highlighted = false,
                            bgColor = Violet900,
                            borderColor = Violet400.copy(alpha = 0.55f),
                            glyphTint = Violet400,
                            badgeText = "$devCount",
                            badgeBgColor = Violet800,
                            badgeTextColor = Slate100,
                            badgeBorderColor = Violet400,
                            contentDescriptionOverride = stringResource(R.string.dev_cards_dock_cd, devCount),
                            onClick = { viewModel.openModal(ActiveModal.DevCards) },
                            tag = "act_dev_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1.1f)
                        )
                    }
                }

                // Fishermen of Catan — Fish Market & Old Boot CTA
                if (hasFishermen) {
                    DockActionButton(
                        glyph = AncientGlyph.FISH,
                        label = if (state.oldBootHolderId == localPid) "Fish • Old Boot" else "Fish Market",
                        enabled = canOpenFishMarket,
                        highlighted = p.fishTokens.sum() >= 2 && canAct,
                        bgColor = SeaTeal900,
                        borderColor = if (state.oldBootHolderId == localPid) Rose400 else SeaTeal400,
                        glyphTint = SeaTeal200,
                        badgeText = "${p.fishTokens.size}/7",
                        badgeBgColor = SeaTeal800,
                        badgeTextColor = Color.White,
                        badgeBorderColor = SeaTeal200,
                        onClick = { viewModel.openModal(ActiveModal.FishMarket) },
                        tag = "act_fish_market_button",
                        height = layoutProfile.actionButtonHeight,
                        glyphSize = layoutProfile.actionButtonGlyphSize,
                        fontSize = layoutProfile.actionButtonFontSize,
                        compact = layoutProfile.actionButtonCompact,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                // Seafarers Row (Ship & Sail)
                if (isSeafarers) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                    ) {
                        DockActionButton(
                            glyph = AncientGlyph.SHIP,
                            label = "Ship",
                            enabled = canShip,
                            highlighted = state.uiMode == UiMode.BUILD_SHIP,
                            glyphTint = Color(0xFF7CB4CE),
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SHIP) },
                            tag = "act_ship_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1f)
                        )
                        DockActionButton(
                            glyph = AncientGlyph.COMPASS,
                            label = "Sail",
                            enabled = canSailShip,
                            highlighted = state.uiMode == UiMode.MOVE_SHIP_SELECT || state.uiMode == UiMode.MOVE_SHIP_DEST,
                            glyphTint = Color(0xFF7CB4CE),
                            onClick = { viewModel.toggleBuildMode(UiMode.MOVE_SHIP_SELECT) },
                            tag = "act_sail_ship_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Cities & Knights Action Rows
                if (isCK) {
                    if (hasAlchemistPreRoll) {
                        DockActionButton(
                            glyph = AncientGlyph.SCIENCE_GEAR,
                            label = "Alchemist",
                            enabled = true,
                            highlighted = true,
                            bgColor = Color(0xFF0E3323),
                            borderColor = Emerald400,
                            glyphTint = Emerald400,
                            onClick = { viewModel.playProgressCard(alchemistIdx) },
                            tag = "act_alchemist_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                    ) {
                        val knightModeActive = state.uiMode == UiMode.PLACE_KNIGHT || state.uiMode == UiMode.MOVE_KNIGHT_DEST
                        DockActionButton(
                            glyph = AncientGlyph.HELMET,
                            label = if (myKnightsCount > 0) {
                                stringResource(R.string.knights_dock_plural_label)
                            } else {
                                stringResource(R.string.knights_dock_singular_label)
                            },
                            enabled = canOpenKnights,
                            highlighted = knightModeActive || hasSmithUpgradePending,
                            bgColor = if (myKnightsCount > 0) ObsidianMatteSelected else ObsidianMatteRaised,
                            borderColor = if (knightModeActive || hasSmithUpgradePending) Sky400 else BronzeHairline,
                            glyphTint = Sky400,
                            badgeText = if (myKnightsCount > 0) "$myKnightsCount" else null,
                            badgeBgColor = Sky800,
                            badgeTextColor = Sky200,
                            badgeBorderColor = Sky400,
                            contentDescriptionOverride = if (myKnightsCount > 0) {
                                stringResource(R.string.knights_dock_cd, myKnightsCount)
                            } else {
                                stringResource(R.string.knights_dock_empty_cd)
                            },
                            onClick = {
                                if (knightModeActive) {
                                    viewModel.cancelBuildMode()
                                } else {
                                    viewModel.openModal(ActiveModal.KnightActions(focusedVertexId = null))
                                }
                            },
                            tag = "act_knight_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1.25f)
                        )
                        DockActionButton(
                            glyph = AncientGlyph.CITY_WALL,
                            label = "Wall",
                            enabled = canCityWall,
                            highlighted = state.uiMode == UiMode.BUILD_CITY_WALL,
                            glyphTint = Emerald400,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_CITY_WALL) },
                            tag = "act_wall_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(0.85f)
                        )
                        DockActionButton(
                            glyph = AncientGlyph.METROPOLIS,
                            label = "Cities",
                            enabled = myTurn && state.uiMode !in blockingModes,
                            highlighted = false,
                            bgColor = ObsidianMatteSelected,
                            borderColor = BronzeHairlineBright,
                            glyphTint = BronzeGoldTrim,
                            onClick = { viewModel.openModal(ActiveModal.CityImprovements()) },
                            tag = "act_cities_track_button",
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            compact = layoutProfile.actionButtonCompact,
                            modifier = Modifier.weight(1.05f)
                        )
                    }
                }
            }

            // 3. Pinned Bottom Primary Turn CTA (Thumb-Friendly Full-Width)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BronzeHairlineDim)
            )
            if (!state.hasRolled && myTurn) {
                DockActionButton(
                    glyph = if (hasEventCards) AncientGlyph.EVENT_CARD else AncientGlyph.DICE,
                    label = if (hasEventCards) "Draw Event" else "Roll Dice",
                    enabled = true,
                    highlighted = true,
                    bgColor = Amber400,
                    borderColor = BronzeGoldTrim,
                    textColor = Slate950,
                    glyphTint = Slate950,
                    onClick = { viewModel.rollDiceAction() },
                    tag = "act_roll_button",
                    height = layoutProfile.primaryCtaHeight,
                    glyphSize = layoutProfile.primaryCtaGlyphSize,
                    fontSize = layoutProfile.primaryCtaFontSize,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                DockActionButton(
                    glyph = AncientGlyph.END_TURN,
                    label = "End Turn",
                    enabled = canAct,
                    highlighted = canAct,
                    bgColor = Emerald500,
                    borderColor = Emerald400,
                    textColor = Slate950,
                    glyphTint = Slate950,
                    onClick = { viewModel.endTurnAction() },
                    tag = "act_end_button",
                    height = layoutProfile.primaryCtaHeight,
                    glyphSize = layoutProfile.primaryCtaGlyphSize,
                    fontSize = layoutProfile.primaryCtaFontSize,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
