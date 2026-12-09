package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import com.example.R
import com.example.audio.SoundSynthesizer
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AncientGlyph
import com.example.model.BUILD_COST_CITY
import com.example.model.BUILD_COST_CITY_MEDICINE
import com.example.model.BUILD_COST_CITY_WALL
import com.example.model.BUILD_COST_DEV
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BUILD_COST_ROAD
import com.example.model.BUILD_COST_SETTLEMENT
import com.example.model.BUILD_COST_SHIP
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.GamePhase
import com.example.model.PlayMode
import com.example.model.PlayerState
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.UiMode
import com.example.model.paletteFor
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.BoardInspectCard
import com.example.ui.components.BoardViewportTransform
import com.example.ui.components.PlayerSpotlightBanner
import com.example.ui.components.SettlementPreviewCard
import com.example.ui.components.CityImprovementTrackDockStrip
import com.example.ui.components.CommodityEmblem
import com.example.ui.components.CompactAiTradeOfferBar
import com.example.ui.components.EventCardRevealOverlay
import com.example.ui.components.GameModalHost
import com.example.ui.components.GlobalFxOverlay
import com.example.ui.components.HexBoardCanvas
import com.example.ui.components.HudPlayerCityTrackBadges
import com.example.ui.components.LanInGameStatusBar
import com.example.ui.components.MultiplayerTurnTimerStrip
import com.example.ui.components.OpponentCardAlertOverlay
import com.example.ui.components.PassAndPlayHandoffOverlay
import com.example.ui.components.ProgressCardRevealOverlay
import com.example.ui.components.ResourceEmblem
import com.example.ui.components.ResourceHandCard
import com.example.ui.components.RollHarvestBannerOverlay
import com.example.ui.components.WalnutDiceTrayOverlay
import com.example.ui.haptics.TactilePulse
import com.example.ui.haptics.rememberAncientHaptics
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal800
import com.example.ui.theme.SeaTeal900
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose950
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
import kotlin.math.roundToInt

@Composable
fun GameScreen(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var boardTransform by remember { mutableStateOf(BoardViewportTransform()) }
    val cameraScope = rememberCoroutineScope()
    var cameraAnimJob by remember { mutableStateOf<Job?>(null) }
    val hudPlayerCenters = remember { mutableStateMapOf<Int, Offset>() }
    val handCardCenters = remember { mutableStateMapOf<ResourceType, Offset>() }
    val commodityCardCenters = remember { mutableStateMapOf<CommodityType, Offset>() }

    val boardWUnits = (state.board.maxX - state.board.minX).coerceAtLeast(1f)
    val boardHUnits = (state.board.maxY - state.board.minY).coerceAtLeast(1f)
    val boardAspectRatio = boardWUnits / boardHUnits

    val fillViewportScale = remember(boardTransform.canvasSize, boardWUnits, boardHUnits) {
        computeFillViewportScale(
            canvasSize = boardTransform.canvasSize,
            boardWUnits = boardWUnits,
            boardHUnits = boardHUnits
        )
    }

    // Reset camera cleanly whenever a new match board or expansion loads
    LaunchedEffect(state.board.expansionMode, state.board.hexes.size, state.board.minX, state.board.maxX) {
        cameraAnimJob?.cancel()
        zoomScale = 1f
        panOffset = Offset.Zero
    }

    BackHandler {
        val cancellableModes = setOf(
            UiMode.BUILD_ROAD, UiMode.BUILD_SETTLEMENT, UiMode.BUILD_CITY,
            UiMode.BUILD_SHIP, UiMode.MOVE_SHIP_SELECT, UiMode.MOVE_SHIP_DEST,
            UiMode.PLACE_KNIGHT, UiMode.MOVE_KNIGHT_DEST, UiMode.BUILD_CITY_WALL,
            UiMode.REPAIR_DAMAGED_ROAD
        )
        if (state.opponentCardAlert != null) {
            viewModel.dismissOpponentCardAlert()
        } else if (state.activeEventOverlay != null) {
            viewModel.dismissEventCardOverlay()
        } else if (state.activeModal != null) {
            viewModel.closeModal()
        } else if (state.progressCardReveal != null) {
            viewModel.dismissProgressCardReveal()
        } else if (state.uiMode in cancellableModes) {
            viewModel.cancelBuildMode()
        } else {
            viewModel.openModal(ActiveModal.Menu)
        }
    }

    val haptics = rememberAncientHaptics()
    LaunchedEffect(state.hapticEvent?.id) {
        state.hapticEvent?.let { haptics.perform(it.pulse) }
    }

    LaunchedEffect(boardTransform.canvasSize, zoomScale, boardWUnits, boardHUnits) {
        val clamped = clampBoardPanOffset(
            panOffset = panOffset,
            canvasSize = boardTransform.canvasSize,
            boardWUnits = boardWUnits,
            boardHUnits = boardHUnits,
            zoomScale = zoomScale
        )
        if (clamped != panOffset) panOffset = clamped
    }

    val animateCameraTo: (Float, Offset) -> Unit = { targetScale, targetPan ->
        val safeScale = targetScale.coerceIn(1f, 2.8f)
        val safePan = clampBoardPanOffset(
            panOffset = targetPan,
            canvasSize = boardTransform.canvasSize,
            boardWUnits = boardWUnits,
            boardHUnits = boardHUnits,
            zoomScale = safeScale
        )
        cameraAnimJob?.cancel()
        val startScale = zoomScale
        val startPan = panOffset
        cameraAnimJob = cameraScope.launch {
            animate(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing)
            ) { progress, _ ->
                zoomScale = startScale + (safeScale - startScale) * progress
                panOffset = Offset(
                    x = startPan.x + (safePan.x - startPan.x) * progress,
                    y = startPan.y + (safePan.y - startPan.y) * progress
                )
            }
        }
    }

    val toggleFitFillViewport: () -> Unit = {
        SoundSynthesizer.sfxStoneButtonClick()
        haptics.perform(TactilePulse.STONE_TAP)
        if (zoomScale > 1.05f) {
            animateCameraTo(1f, Offset.Zero)
        } else {
            val targetFill = if (fillViewportScale >= 1.10f) fillViewportScale else 1.45f
            animateCameraTo(targetFill, Offset.Zero)
        }
    }

    val handleTransformGesture: (Float, Offset) -> Unit = { zoomChange, panChange ->
        cameraAnimJob?.cancel()
        val newScale = (zoomScale * zoomChange).coerceIn(1f, 2.8f)
        zoomScale = newScale
        panOffset = clampBoardPanOffset(
            panOffset = panOffset + panChange,
            canvasSize = boardTransform.canvasSize,
            boardWUnits = boardWUnits,
            boardHUnits = boardHUnits,
            zoomScale = newScale
        )
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
    ) {
        val layoutProfile = remember(
            maxWidth,
            maxHeight,
            state.board.expansionMode,
            state.players.size,
            state.playMode.isLan,
            boardAspectRatio
        ) {
            computeMatchLayoutProfile(
                availableWidth = maxWidth,
                availableHeight = maxHeight,
                expansionMode = state.board.expansionMode,
                playerCount = state.players.size,
                isLan = state.playMode.isLan,
                boardAspectRatio = boardAspectRatio
            )
        }

        if (layoutProfile.isLandscape) {
            LandscapeGameLayout(
                layoutProfile = layoutProfile,
                state = state,
                viewModel = viewModel,
                zoomScale = zoomScale,
                panOffset = panOffset,
                fillViewportScale = fillViewportScale,
                boardTransform = boardTransform,
                onTransformGesture = handleTransformGesture,
                onZoomChange = animateCameraTo,
                onToggleFitFill = toggleFitFillViewport,
                onViewportChanged = { boardTransform = it },
                onPlayerChipPositioned = { pid, center -> hudPlayerCenters[pid] = center },
                onResourceCardPositioned = { res, center -> handCardCenters[res] = center },
                onCommodityCardPositioned = { comm, center -> commodityCardCenters[comm] = center }
            )
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // =================================================================
                // 1. ADAPTIVE TOP HUD
                // =================================================================
                TopGameHud(
                    state = state,
                    viewModel = viewModel,
                    layoutProfile = layoutProfile,
                    onPlayerChipPositioned = { pid, center ->
                        hudPlayerCenters[pid] = center
                    }
                )

                if (state.playMode.isLan) {
                    LanInGameStatusBar(state = state, viewModel = viewModel)
                }
                if (state.turnTimer.active) {
                    MultiplayerTurnTimerStrip(state = state)
                }

                // =================================================================
                // 2. INTERACTIVE ZOOMABLE / PANNABLE HEX ISLAND BOARD
                // =================================================================
                GameBoardStage(
                    state = state,
                    viewModel = viewModel,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    fillViewportScale = fillViewportScale,
                    boardTransform = boardTransform,
                    onTransformGesture = handleTransformGesture,
                    onZoomChange = animateCameraTo,
                    onToggleFitFill = toggleFitFillViewport,
                    onViewportChanged = { boardTransform = it },
                    isLandscape = false,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )

                // =================================================================
                // 3. ADAPTIVE BOTTOM PLAYER INVENTORY & ACTION DOCK
                // =================================================================
                BottomPlayerDock(
                    state = state,
                    viewModel = viewModel,
                    layoutProfile = layoutProfile,
                    shakeOffsetX = 0f,
                    onResourceCardPositioned = { res, center ->
                        handCardCenters[res] = center
                    },
                    onCommodityCardPositioned = { comm, center ->
                        commodityCardCenters[comm] = center
                    }
                )
            }
        }

        // =====================================================================
        // 4. GLOBAL FX LAYER (ROBBER VIGNETTE, BANNER, FLYING CARDS, AWARDS)
        // =====================================================================
        GlobalFxOverlay(
            boardTransform = boardTransform,
            hudPlayerCenters = hudPlayerCenters,
            handCardCenters = handCardCenters,
            commodityCardCenters = commodityCardCenters,
            flyingResourceCards = state.flyingResourceCards,
            flyingStealCard = state.flyingStealCard,
            robberVignetteActive = state.robberVignetteActive,
            robberBannerText = state.robberBannerText,
            players = state.players,
            localSeatId = state.localSeatId,
            awardClaimAnim = state.awardClaimAnim,
            hudVpDeltaPops = state.hudVpDeltaPops,
            discardFanAnim = state.discardFanAnim
        )

        // =====================================================================
        // 4b. CITY GATE PROGRESS CARD REVEAL POPUP
        // =====================================================================
        val cardReveal = state.progressCardReveal
        if (cardReveal != null &&
            state.diceOverlay == null &&
            state.activeModal == null &&
            state.handoffCurtain == null
        ) {
            ProgressCardRevealOverlay(
                reveal = cardReveal,
                onDismiss = { viewModel.dismissProgressCardReveal() },
                onViewCards = { viewModel.openProgressCardsFromReveal() }
            )
        }

        // =====================================================================
        // 4c. OPPONENT CARD PLAYED ON YOU ALERT OVERLAY
        // =====================================================================
        val opponentAlert = state.opponentCardAlert
        if (opponentAlert != null && state.handoffCurtain == null) {
            OpponentCardAlertOverlay(
                alert = opponentAlert,
                onDismiss = { viewModel.dismissOpponentCardAlert() }
            )
        }

        // =====================================================================
        // 4d. CATAN EVENT CARD REVEAL OVERLAY
        // =====================================================================
        val eventOverlay = state.activeEventOverlay
        if (eventOverlay != null &&
            state.activeModal == null &&
            state.handoffCurtain == null
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(top = 62.dp, start = 14.dp, end = 14.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                EventCardRevealOverlay(
                    overlay = eventOverlay,
                    onDismiss = { viewModel.dismissEventCardOverlay() }
                )
            }
        }

        // =====================================================================
        // 5. MODAL CONTAINER
        // =====================================================================
        GameModalHost(state = state, viewModel = viewModel)

        // =====================================================================
        // 6. PASS & PLAY PRIVACY HANDOFF CURTAIN (ABOVE HAND & MODALS)
        // =====================================================================
        if (state.handoffCurtain != null) {
            PassAndPlayHandoffOverlay(
                state = state,
                onReveal = { viewModel.dismissHandoffCurtain() }
            )
        }
    }
}

@Composable
internal fun GameBoardStage(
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
    isLandscape: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAncientHaptics()
    val verticalSafeMod = if (isLandscape) {
        Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical))
    } else {
        Modifier
    }

    Box(
        modifier = modifier.clipToBounds()
    ) {
        HexBoardCanvas(
            board = state.board,
            isPreview = false,
            phase = state.phase,
            currentPlayer = state.currentPlayer,
            players = state.players,
            localSeatId = state.localSeatId,
            uiMode = state.uiMode,
            setupLastSettlement = state.setupLastSettlement,
            setupRouteIsShip = state.setupRouteIsShip,
            roads = state.roads,
            damagedRoads = state.damagedRoads,
            pendingEarthquakePlayers = state.pendingEarthquakePlayers,
            buildings = state.buildings,
            ships = state.ships,
            pirateHex = state.pirateHex,
            knights = state.knights,
            cityWalls = state.cityWalls,
            metropolises = state.metropolises,
            merchant = state.merchant,
            longestRoadOwner = state.longestRoadOwner,
            largestArmyOwner = state.largestArmyOwner,
            harbormasterOwner = state.harbormasterOwner,
            selectedMoveShipEdge = state.selectedMoveShipEdge,
            selectedKnightVertex = state.selectedKnightVertex,
            inventorFirstHexId = state.inventorFirstHexId,
            turnNumber = state.turnNumber,
            robberHex = state.robberHex,
            robberInFlight = state.robberInFlight,
            robberFlight = state.robberFlight,
            pirateInFlight = state.pirateInFlight,
            pirateFlight = state.pirateFlight,
            robberShockwave = state.robberShockwave,
            pieceAnims = state.pieceAnims,
            rolledHighlight = state.rolledHighlight,
            highlightedRoadEdges = state.highlightedRoadEdges,
            highlightedArmyOwner = state.highlightedArmyOwner,
            highlightedKnightVertex = state.highlightedKnightVertex,
            previewedVertexId = state.previewedVertexId,
            inspectTarget = state.inspectTarget,
            spotlightPlayerId = state.spotlightPlayerId,
            zoomScale = zoomScale,
            panOffset = panOffset,
            shakeOffsetPx = Offset.Zero,
            onTransformGesture = onTransformGesture,
            onViewportChanged = onViewportChanged,
            onVertexTap = { viewModel.onBoardVertexTapInteractive(it) },
            onEdgeTap = { viewModel.onEdgeTapped(it) },
            onHexTap = { viewModel.onHexTapped(it) },
            onInspectHex = { viewModel.inspectHex(it) },
            onInspectHarbor = { viewModel.inspectHarbor(it) },
            onClearInspection = { viewModel.clearBoardInspection() },
            onDoubleTapBoard = onToggleFitFill,
            modifier = Modifier.testTag("game_board_canvas")
        )

        // Prompt Banner (Setup / Placement / Expansion / Robber Mode)
        val isRound2City = state.phase == GamePhase.SETUP &&
            state.setupIdx >= state.players.size &&
            state.board.expansionMode.hasCitiesAndKnights

        val routeToggleChoices = remember(
            state.board, state.uiMode, state.currentPlayer, state.setupLastSettlement,
            state.players, state.buildings, state.roads, state.ships, state.knights, state.pirateHex,
            state.damagedRoads
        ) {
            if (!state.board.expansionMode.hasSeafarers ||
                (state.uiMode != UiMode.SETUP_ROAD && state.uiMode != UiMode.FREE_ROAD)
            ) {
                false to false
            } else {
                val anchor = if (state.uiMode == UiMode.SETUP_ROAD) state.setupLastSettlement else null
                val hasRoad = CatanRulesEngine.getValidRoadEdges(
                    state.currentPlayer, anchor, state.board, state.buildings, state.roads, state.ships, state.knights,
                    state.damagedRoads
                ).isNotEmpty()
                val shipsLeft = state.players.getOrNull(state.currentPlayer)?.shipsLeft ?: 0
                val hasShip = shipsLeft > 0 && ExpansionRulesEngine.getValidShipEdges(
                    state.currentPlayer, anchor, state.board, state.buildings, state.roads, state.ships, state.knights, state.pirateHex
                ).isNotEmpty()
                hasRoad to hasShip
            }
        }
        val showRoutePieceToggle = routeToggleChoices.first && routeToggleChoices.second
        val effectiveShipMode = routeToggleChoices.second && (state.setupRouteIsShip || !routeToggleChoices.first)

        val promptText = when (state.uiMode) {
            UiMode.SETUP_SETTLEMENT -> if (isRound2City) {
                "Tap a glowing corner to place your starting City"
            } else {
                "Tap a glowing corner to place your Settlement"
            }
            UiMode.SETUP_ROAD -> when {
                showRoutePieceToggle && effectiveShipMode -> "Place starting Ship"
                showRoutePieceToggle -> "Place starting Road"
                effectiveShipMode -> "Tap a glowing coastal edge to launch a Ship"
                else -> "Tap a glowing edge next to your Settlement for a Road"
            }
            UiMode.BUILD_SETTLEMENT -> "Tap a glowing intersection to build a Settlement"
            UiMode.BUILD_ROAD -> "Tap a glowing edge to build a Road"
            UiMode.FREE_ROAD -> when {
                showRoutePieceToggle && effectiveShipMode -> "Free Ship (${state.freeRoadsLeft} left)"
                showRoutePieceToggle -> "Free Road (${state.freeRoadsLeft} left)"
                effectiveShipMode -> "Tap a sea/coastal edge for a free Ship (${state.freeRoadsLeft} left)"
                else -> "Tap a glowing edge for a free route (${state.freeRoadsLeft} left)"
            }
            UiMode.BUILD_CITY -> "Tap one of your Settlements to upgrade to a City"
            UiMode.MOVE_ROBBER -> "Tap any highlighted land hex to move the Robber"
            UiMode.MOVE_ROBBER_OR_PIRATE -> "Tap a land hex (Robber) or sea hex (Pirate)"
            UiMode.BUILD_SHIP -> "Tap a highlighted sea/coastal edge to build a Ship"
            UiMode.MOVE_SHIP_SELECT -> "Tap one of your open Ships to sail it"
            UiMode.MOVE_SHIP_DEST -> "Tap a highlighted sea edge to sail your Ship"
            UiMode.PLACE_KNIGHT -> "Tap a glowing intersection to recruit a Basic Knight"
            UiMode.MOVE_KNIGHT_DEST -> "Tap a glowing intersection to move your Knight"
            UiMode.BUILD_CITY_WALL -> "Tap one of your Cities to fortify with a City Wall"
            UiMode.PLACE_MERCHANT -> "Tap an adjacent hex to place the Merchant (+1 VP)"
            UiMode.INVENTOR_PICK_HEX_1 -> "Inventor: tap first hex to swap its number token"
            UiMode.INVENTOR_PICK_HEX_2 -> "Inventor: tap second hex to complete swap"
            UiMode.DIPLOMAT_REMOVE_ROAD -> "Diplomat: tap an open road edge to remove"
            UiMode.INTRIGUE_REMOVE_KNIGHT -> "Intrigue: tap an opposing Knight to displace"
            UiMode.DESERTER_PICK_KNIGHT -> "Deserter: tap an opposing Knight to desert"
            UiMode.EARTHQUAKE_DAMAGE_ROAD -> "Earthquake! Tap one of your roads to mark it Damaged"
            UiMode.REPAIR_DAMAGED_ROAD -> "Tap your damaged road to repair (1 Lumber + 1 Brick)"
            UiMode.FREE_SHIP_FISH -> "Fish Market: tap a sea/coastal edge for a free Ship"
            UiMode.IDLE -> null
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(verticalSafeMod)
        ) {
            if (promptText != null) {
                val canCancel = state.uiMode in setOf(
                    UiMode.BUILD_SETTLEMENT,
                    UiMode.BUILD_ROAD,
                    UiMode.REPAIR_DAMAGED_ROAD,
                    UiMode.BUILD_CITY,
                    UiMode.BUILD_SHIP,
                    UiMode.MOVE_SHIP_SELECT,
                    UiMode.MOVE_SHIP_DEST,
                    UiMode.PLACE_KNIGHT,
                    UiMode.MOVE_KNIGHT_DEST,
                    UiMode.BUILD_CITY_WALL
                )
                val promptBorderColor = if (showRoutePieceToggle && effectiveShipMode) {
                    Color(0xFF7CB4CE)
                } else {
                    BronzeHairlineBright
                }
                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp, start = 8.dp, end = 8.dp)
                        .clip(AncientShapes.Panel)
                        .background(ObsidianMattePanel.copy(alpha = 0.95f))
                        .border(1.dp, promptBorderColor, AncientShapes.Panel)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = promptText,
                        color = if (showRoutePieceToggle && effectiveShipMode) Color(0xFFC7DFEB) else Amber200,
                        fontSize = if (isLandscape) 11.sp else 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (showRoutePieceToggle) {
                        Row(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteDeep)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .padding(2.dp),
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val roadActive = !effectiveShipMode
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(if (roadActive) ObsidianMatteSelected else Color.Transparent)
                                    .border(
                                        width = if (roadActive) 1.dp else 0.dp,
                                        color = if (roadActive) Amber400 else Color.Transparent,
                                        shape = AncientShapes.Micro
                                    )
                                    .clickable { viewModel.setSetupRouteIsShip(false) }
                                    .testTag("btn_route_mode_road")
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.ROAD,
                                    tint = if (roadActive) Amber300 else Slate400,
                                    size = 12.dp,
                                    contentDescription = "Place Road"
                                )
                                Text(
                                    text = "Road",
                                    color = if (roadActive) Amber200 else Slate400,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 32.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(if (effectiveShipMode) Color(0xFF1A3547) else Color.Transparent)
                                    .border(
                                        width = if (effectiveShipMode) 1.dp else 0.dp,
                                        color = if (effectiveShipMode) Color(0xFF7CB4CE) else Color.Transparent,
                                        shape = AncientShapes.Micro
                                    )
                                    .clickable { viewModel.setSetupRouteIsShip(true) }
                                    .testTag("btn_route_mode_ship")
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.SHIP,
                                    tint = if (effectiveShipMode) Color(0xFF7CB4CE) else Slate400,
                                    size = 12.dp,
                                    contentDescription = "Place Ship"
                                )
                                Text(
                                    text = "Ship",
                                    color = if (effectiveShipMode) Color(0xFFC7DFEB) else Slate400,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                    if (canCancel) {
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(Rose600)
                                .border(1.dp, Rose400, AncientShapes.Small)
                                .clickable { viewModel.cancelBuildMode() }
                                .testTag("cancel_mode_button")
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            } else {
                val locatedVid = state.highlightedKnightVertex
                val locatedKnight = if (locatedVid != null && state.activeModal == null) state.knights[locatedVid] else null
                if (locatedVid != null && locatedKnight != null) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 8.dp, end = 8.dp)
                            .clip(AncientShapes.Panel)
                            .background(ObsidianMattePanel.copy(alpha = 0.96f))
                            .border(1.5.dp, Color(0xFF7CB4CE), AncientShapes.Panel)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.COMPASS,
                            tint = Color(0xFF7CB4CE),
                            size = 14.dp,
                            contentDescription = null
                        )
                        Text(
                            text = stringResource(
                                R.string.knights_locating_banner,
                                locatedKnight.tierName,
                                locatedKnight.strength
                            ),
                            color = Color(0xFFC7DFEB),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteSelected)
                                .border(1.dp, BronzeGoldTrim, AncientShapes.Small)
                                .clickable {
                                    viewModel.openModal(ActiveModal.KnightActions(focusedVertexId = locatedVid))
                                }
                                .testTag("locate_knight_reopen_button")
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.knights_open_command),
                                color = Amber200,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .widthIn(min = 48.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .clickable { viewModel.clearKnightHighlight() }
                                .testTag("locate_knight_dismiss_button")
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.knights_done_locating),
                                color = Slate200,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else if (state.spotlightPlayerId != null && state.activeModal == null) {
                    PlayerSpotlightBanner(
                        state = state,
                        playerId = state.spotlightPlayerId,
                        onOpenVpChart = {
                            viewModel.clearPlayerSpotlight()
                            viewModel.openModal(ActiveModal.VictoryPoints)
                        },
                        onDismiss = { viewModel.clearPlayerSpotlight() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 8.dp, end = 8.dp)
                    )
                } else if (state.inspectTarget != null && state.activeModal == null) {
                    BoardInspectCard(
                        state = state,
                        target = state.inspectTarget,
                        onDismiss = { viewModel.clearBoardInspection() },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 6.dp, start = 8.dp, end = 8.dp)
                    )
                }
            }

            // Setup / Build Settlement Pip-Sum & Yield Preview Bar (Tap-to-Preview -> Confirm)
            val previewVid = state.previewedVertexId
            if (previewVid != null &&
                (state.uiMode == UiMode.SETUP_SETTLEMENT || state.uiMode == UiMode.BUILD_SETTLEMENT) &&
                state.activeModal == null
            ) {
                SettlementPreviewCard(
                    state = state,
                    vertexId = previewVid,
                    isRound2City = isRound2City,
                    onConfirm = { viewModel.confirmPreviewedVertex() },
                    onCancel = { viewModel.clearVertexPreview() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                )
            }

            // Active Outgoing Human Trade Offer Pill
            val outgoingOffer = state.activeHumanTradeOffer
            if (outgoingOffer != null && outgoingOffer.proposerId == state.localSeatId && state.activeModal == null) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = if (promptText != null) 42.dp else 6.dp, end = 8.dp)
                        .clip(AncientShapes.Panel)
                        .background(ObsidianMattePanel.copy(alpha = 0.96f))
                        .border(1.dp, Amber300, AncientShapes.Panel)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Trade Offer Sent...",
                            color = Amber200,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Withdraw",
                            color = Rose400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(AncientShapes.Micro)
                                .background(ObsidianMatteDeep)
                                .border(0.8.dp, Rose400.copy(alpha = 0.6f), AncientShapes.Micro)
                                .clickable { viewModel.cancelHumanTradeOffer() }
                                .testTag("hud_withdraw_human_trade_button")
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        outgoingOffer.give.forEach { (res, qty) ->
                            if (qty > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    ResourceEmblem(resource = res, size = 14.dp)
                                    Text("${qty}x ${res.shortCode}", color = Amber200, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        outgoingOffer.giveComm.forEach { (comm, qty) ->
                            if (qty > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    CommodityEmblem(commodity = comm, size = 14.dp)
                                    Text("${qty}x ${comm.displayName}", color = comm.accentColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Text("↔", color = BronzeGoldTrim, fontSize = 10.sp, fontWeight = FontWeight.Black)
                        outgoingOffer.want.forEach { (res, qty) ->
                            if (qty > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    ResourceEmblem(resource = res, size = 14.dp)
                                    Text("${qty}x ${res.shortCode}", color = Emerald400, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        outgoingOffer.wantComm.forEach { (comm, qty) ->
                            if (qty > 0) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    CommodityEmblem(commodity = comm, size = 14.dp)
                                    Text("${qty}x ${comm.displayName}", color = comm.accentColor, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Contextual Undo Placement Pill (Bottom-Left)
            val undoAvailable = state.canUndo &&
                !state.busy &&
                state.isLocalPlayersTurn &&
                state.phase != GamePhase.GAMEOVER &&
                state.activeModal == null &&
                state.pendingAiTradeOffer == null
            AnimatedVisibility(
                visible = undoAvailable,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                val undoText = when {
                    state.lastUndoLabel != null && state.undoCount > 1 -> stringResource(
                        R.string.undo_action_with_count,
                        state.lastUndoLabel,
                        state.undoCount
                    )
                    state.lastUndoLabel != null -> stringResource(
                        R.string.undo_action_label,
                        state.lastUndoLabel
                    )
                    else -> stringResource(R.string.undo_generic)
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMattePanel.copy(alpha = 0.95f))
                        .border(
                            width = 1.dp,
                            color = BronzeHairlineBright,
                            shape = AncientShapes.Button
                        )
                        .clickable { viewModel.undoLastAction() }
                        .testTag("btn_undo_action")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.UNDO,
                        tint = BronzeGoldTrim,
                        size = 16.dp,
                        contentDescription = undoText
                    )
                    Text(
                        text = undoText,
                        color = Amber200,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Smart Fit/Fill & Zoom Pill (Bottom-Right)
            val isZoomed = zoomScale > 1.02f
            val canOfferFill = fillViewportScale >= 1.10f
            val showViewportPill = (isZoomed || canOfferFill) &&
                state.pendingAiTradeOffer == null &&
                state.activeModal == null
            AnimatedVisibility(
                visible = showViewportPill,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { it / 2 },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
            ) {
                if (!isZoomed) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(AncientShapes.Button)
                            .background(ObsidianMattePanel.copy(alpha = 0.90f))
                            .border(1.dp, BronzeHairline, AncientShapes.Button)
                            .clickable(onClick = onToggleFitFill)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Zoom map to fill screen"
                            }
                            .testTag("btn_viewport_fill")
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.PLUS,
                            tint = BronzeGoldTrim,
                            size = 13.dp
                        )
                        Text(
                            text = stringResource(R.string.board_viewport_fill),
                            color = Amber200,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 44.dp)
                            .clip(AncientShapes.Button)
                            .background(ObsidianMattePanel.copy(alpha = 0.94f))
                            .border(1.dp, BronzeHairline, AncientShapes.Button)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ZoomControlButton(
                            glyph = AncientGlyph.MINUS,
                            contentDescription = "Zoom out",
                            onClick = {
                                SoundSynthesizer.sfxStoneButtonClick()
                                haptics.perform(TactilePulse.STONE_TAP)
                                val next = (zoomScale - 0.35f).coerceAtLeast(1f)
                                onZoomChange(next, if (next <= 1.02f) Offset.Zero else panOffset)
                            },
                            tag = "btn_zoom_out"
                        )
                        Box(
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .clickable {
                                    SoundSynthesizer.sfxStoneButtonClick()
                                    haptics.perform(TactilePulse.STONE_TAP)
                                    onZoomChange(1f, Offset.Zero)
                                }
                                .semantics(mergeDescendants = true) {
                                    contentDescription = "Reset map to fit entire island"
                                }
                                .testTag("btn_zoom_reset")
                                .padding(horizontal = 9.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${stringResource(R.string.board_viewport_fit)} (${"%.1f".format(zoomScale)}x)",
                                color = Amber200,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        ZoomControlButton(
                            glyph = AncientGlyph.PLUS,
                            contentDescription = "Zoom in",
                            onClick = {
                                SoundSynthesizer.sfxStoneButtonClick()
                                haptics.perform(TactilePulse.STONE_TAP)
                                onZoomChange((zoomScale + 0.35f).coerceAtMost(2.8f), panOffset)
                            },
                            tag = "btn_zoom_in"
                        )
                    }
                }
            }

            // Single Top-Center Priority Slot: Slim Roll Harvest Strip
            val harvestBanner = state.rollHarvestBanner
            AnimatedVisibility(
                visible = harvestBanner != null &&
                    promptText == null &&
                    state.diceOverlay == null &&
                    state.activeModal == null,
                enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { -it / 2 },
                exit = fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 2 },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 6.dp, start = 8.dp, end = 8.dp)
            ) {
                if (harvestBanner != null) {
                    RollHarvestBannerOverlay(
                        banner = harvestBanner,
                        players = state.players,
                        onDismiss = { viewModel.dismissRollHarvestBanner() }
                    )
                }
            }

            // Compact Floating AI Trade Offer Bar
            val pendingAiOffer = state.pendingAiTradeOffer
            if (pendingAiOffer != null && state.activeModal == null) {
                CompactAiTradeOfferBar(
                    broadcast = pendingAiOffer,
                    players = state.players,
                    onAccept = { viewModel.acceptAiTableTradeBroadcast(pendingAiOffer) },
                    onCounter = { viewModel.openCounterForPendingAiTrade() },
                    onPass = { viewModel.passAiTableTradeOffer() },
                    onMute = { viewModel.muteAiTradeOffersAndPass() },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }

        // Centered Obsidian & Hairline Bronze Stone Dice Basin
        if (state.diceOverlay != null) {
            WalnutDiceTrayOverlay(overlay = state.diceOverlay)
        }
    }
}

@Composable
private fun ZoomControlButton(
    glyph: AncientGlyph,
    contentDescription: String,
    onClick: () -> Unit,
    tag: String
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(AncientShapes.Small)
            .background(ObsidianMatteRaised)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        AncientGlyphIcon(
            glyph = glyph,
            tint = Amber200,
            size = 15.dp,
            contentDescription = contentDescription
        )
    }
}

@Composable
private fun TopGameHud(
    state: AppUiState,
    viewModel: GameViewModel,
    layoutProfile: MatchLayoutProfile,
    onPlayerChipPositioned: (Int, Offset) -> Unit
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianMatteDeep)
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = layoutProfile.hudOuterPadH, vertical = layoutProfile.hudOuterPadV),
            verticalArrangement = Arrangement.spacedBy(layoutProfile.hudRowGap)
        ) {
            // Top Utility Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = layoutProfile.hudButtonMinHeight)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteSelected)
                            .border(1.dp, BronzeHairline, AncientShapes.Small)
                            .padding(horizontal = 8.dp, vertical = layoutProfile.turnBadgePadV),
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
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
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
                        text = "Pace: ${state.aiSpeed.label}",
                        minHeight = layoutProfile.hudButtonMinHeight,
                        horizontalPad = layoutProfile.hudButtonPadH,
                        glyphSize = layoutProfile.hudButtonGlyphSize,
                        fontSize = layoutProfile.hudButtonFontSize,
                        onClick = { viewModel.toggleAiSpeed() },
                        tag = "btn_speed"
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
            }

            // Player Score Slabs (single row for 3-4p or wide screens; balanced 2-row grid for 5-6p narrow Portrait)
            val orderedPlayers = remember(state.players, state.turnOrder) {
                if (state.turnOrder.size == state.players.size) {
                    state.turnOrder.mapNotNull { pid -> state.players.getOrNull(pid) }
                } else {
                    state.players
                }
            }
            if (layoutProfile.portraitPlayerGridRows == 2 && orderedPlayers.size >= 5) {
                val splitIdx = (orderedPlayers.size + 1) / 2
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(layoutProfile.hudRowGap)
                ) {
                    listOf(orderedPlayers.take(splitIdx), orderedPlayers.drop(splitIdx)).forEach { rowPlayers ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowPlayers.forEach { p ->
                                PlayerScoreSlab(
                                    player = p,
                                    state = state,
                                    layoutProfile = layoutProfile,
                                    onClick = { viewModel.togglePlayerSpotlight(p.id) },
                                    onPositionedCenter = { center -> onPlayerChipPositioned(p.id, center) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    orderedPlayers.forEach { p ->
                        PlayerScoreSlab(
                            player = p,
                            state = state,
                            layoutProfile = layoutProfile,
                            onClick = { viewModel.togglePlayerSpotlight(p.id) },
                            onPositionedCenter = { center -> onPlayerChipPositioned(p.id, center) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Barbarian Fleet Track Strip (Cities & Knights only)
            if (state.board.expansionMode.hasCitiesAndKnights) {
                BarbarianRaidStrip(
                    state = state,
                    compact = false,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Streamlined Event Ticker Bar (tappable shortcut into the Activity Log)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(ObsidianMattePanel)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                    .clickable { viewModel.openModal(ActiveModal.Log) }
                    .testTag("hud_event_ticker")
                    .padding(horizontal = 8.dp, vertical = layoutProfile.tickerPadV),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // Bottom hairline bronze separator between HUD and map
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(BronzeHairlineDim)
        )
    }
}

@Composable
internal fun PlayerScoreSlab(
    player: PlayerState,
    state: AppUiState,
    onClick: () -> Unit,
    onPositionedCenter: (Offset) -> Unit,
    layoutProfile: MatchLayoutProfile? = null,
    modifier: Modifier = Modifier
) {
    val pal = state.players.paletteFor(player.id)
    val active = player.id == state.currentPlayer && state.phase != GamePhase.GAMEOVER
    val pulsed = state.hudPulsePlayerId == player.id
    val vp = ExpansionRulesEngine.calcTotalVP(
        pid = player.id,
        includeSecret = player.id == state.localSeatId || state.phase == GamePhase.GAMEOVER,
        players = state.players,
        buildings = state.buildings,
        longestRoadOwner = state.longestRoadOwner,
        largestArmyOwner = state.largestArmyOwner,
        metropolises = state.metropolises,
        merchant = state.merchant,
        harbormasterOwner = state.harbormasterOwner
    )
    val hasHarbormaster = state.harbormasterOwner == player.id
    val hasOldBoot = state.oldBootHolderId == player.id
    val isSpotlighted = state.spotlightPlayerId == player.id
    val borderColor = when {
        isSpotlighted -> Amber300
        pulsed -> BronzeGoldTrim
        active -> BronzeHairlineBright
        else -> BronzeHairlineDim
    }
    val cardBg = if (active || isSpotlighted) ObsidianMatteSelected else ObsidianMattePanel
    val padH = layoutProfile?.playerSlabPadH ?: 5.dp
    val padV = layoutProfile?.playerSlabPadV ?: 2.5.dp
    val nameFontSize = layoutProfile?.playerNameFontSize ?: 10.5.sp
    val vpFontSize = layoutProfile?.playerVpFontSize ?: 10.5.sp
    val statFontSize = layoutProfile?.playerStatFontSize ?: 9.sp
    val statGlyphSize = layoutProfile?.playerStatGlyphSize ?: 9.5.dp
    val rowSpacing = if (layoutProfile?.densityTier == MatchDensityTier.SPACIOUS) 3.dp else 1.5.dp

    Column(
        modifier = modifier
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                onPositionedCenter(
                    Offset(pos.x + coords.size.width / 2f, pos.y + coords.size.height / 2f)
                )
            }
            .clip(AncientShapes.Button)
            .background(cardBg)
            .border(
                width = if (active || pulsed) 1.3.dp else 1.dp,
                color = borderColor,
                shape = AncientShapes.Button
            )
            .clickable(onClick = onClick)
            .testTag("hud_player_card_${player.id}")
            .padding(horizontal = padH, vertical = padV),
        verticalArrangement = Arrangement.spacedBy(rowSpacing, Alignment.CenterVertically)
    ) {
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
                        .size(if (layoutProfile?.densityTier == MatchDensityTier.SPACIOUS) 9.dp else 8.dp)
                        .clip(CircleShape)
                        .background(pal.color)
                        .border(1.dp, pal.outline, CircleShape)
                )
                Text(
                    text = player.name,
                    color = Slate100,
                    fontSize = nameFontSize,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (hasOldBoot) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.OLD_BOOT,
                        tint = Rose400,
                        size = statGlyphSize + 1.dp,
                        contentDescription = "Holds Old Boot (+1 VP needed to win)"
                    )
                }
                Text(
                    text = if (hasOldBoot) "$vp/${state.vpTarget + 1}" else "$vp VP",
                    color = if (hasOldBoot) Rose400 else Amber300,
                    fontSize = vpFontSize,
                    fontWeight = FontWeight.Black
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.CARDS,
                    tint = Slate400,
                    size = statGlyphSize
                )
                Text(
                    text = "${player.totalCards}",
                    color = Slate400,
                    fontSize = statFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                AncientGlyphIcon(
                    glyph = AncientGlyph.SCROLL,
                    tint = Slate400,
                    size = statGlyphSize
                )
                val cardDeckCount = if (state.board.expansionMode.hasCitiesAndKnights) {
                    player.ordinaryProgressCards.size
                } else {
                    player.dev.size + player.newDev.size
                }
                Text(
                    text = "$cardDeckCount",
                    color = if (state.board.expansionMode.hasCitiesAndKnights &&
                        cardDeckCount > ExpansionRulesEngine.MAX_ORDINARY_PROGRESS_CARDS
                    ) Amber300 else Slate400,
                    fontSize = statFontSize,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                val faceUpVpCount = player.allVpProgressCards.size
                if (state.board.expansionMode.hasCitiesAndKnights && faceUpVpCount > 0) {
                    Row(
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteDeep)
                            .border(0.7.dp, Amber400.copy(alpha = 0.8f), AncientShapes.Micro)
                            .padding(horizontal = 3.dp, vertical = 0.5.dp)
                            .testTag("hud_faceup_vp_badge_${player.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.TROPHY,
                            tint = Amber300,
                            size = statGlyphSize - 1.dp,
                            contentDescription = "Face-up Victory Point Progress Cards"
                        )
                        Text(
                            text = "+$faceUpVpCount",
                            color = Amber200,
                            fontSize = statFontSize,
                            fontWeight = FontWeight.Black,
                            maxLines = 1
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                val hasLongestRoad = state.longestRoadOwner == player.id
                val hasLargestArmy = state.largestArmyOwner == player.id
                Row(
                    modifier = if (hasLongestRoad) {
                        Modifier
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteDeep)
                            .border(0.8.dp, BronzeHairlineBright, AncientShapes.Micro)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    } else {
                        Modifier
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.ROAD,
                        tint = if (hasLongestRoad) BronzeGoldTrim else Slate400,
                        size = statGlyphSize
                    )
                    Text(
                        text = "${player.longestRoadLen}",
                        color = if (hasLongestRoad) Amber200 else Slate300,
                        fontSize = statFontSize,
                        fontWeight = if (hasLongestRoad) FontWeight.Black else FontWeight.Bold,
                        maxLines = 1
                    )
                }
                Row(
                    modifier = if (hasLargestArmy) {
                        Modifier
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteDeep)
                            .border(0.8.dp, BronzeHairlineBright, AncientShapes.Micro)
                            .padding(horizontal = 3.dp, vertical = 1.dp)
                    } else {
                        Modifier
                    },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val knightStat = if (state.board.expansionMode.hasCitiesAndKnights) {
                        ExpansionRulesEngine.computePlayerActiveKnightStrength(player.id, state.knights)
                    } else {
                        player.knights
                    }
                    AncientGlyphIcon(
                        glyph = if (state.board.expansionMode.hasCitiesAndKnights) AncientGlyph.SHIELD else AncientGlyph.SWORD,
                        tint = if (hasLargestArmy || (state.board.expansionMode.hasCitiesAndKnights && knightStat > 0)) BronzeGoldTrim else Slate400,
                        size = statGlyphSize
                    )
                    Text(
                        text = "$knightStat",
                        color = if (hasLargestArmy) Amber200 else Slate300,
                        fontSize = statFontSize,
                        fontWeight = if (hasLargestArmy) FontWeight.Black else FontWeight.Bold,
                        maxLines = 1
                    )
                }
                if (state.tradersConfig.enableHarbormaster) {
                    val hPts = TradersRulesEngine.calcHarborPoints(player.id, state.board, state.buildings)
                    Row(
                        modifier = if (hasHarbormaster) {
                            Modifier
                                .clip(AncientShapes.Micro)
                                .background(SeaTeal900)
                                .border(0.8.dp, SeaTeal400, AncientShapes.Micro)
                                .padding(horizontal = 3.dp, vertical = 1.dp)
                        } else {
                            Modifier
                        },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.HARBOR_PORT,
                            tint = if (hasHarbormaster) SeaTeal200 else Slate400,
                            size = statGlyphSize
                        )
                        Text(
                            text = "$hPts",
                            color = if (hasHarbormaster) SeaTeal200 else Slate300,
                            fontSize = statFontSize,
                            fontWeight = if (hasHarbormaster) FontWeight.Black else FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
                if (state.tradersConfig.enableFishermen) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.FISH,
                            tint = if (player.fishTokens.isNotEmpty()) SeaTeal400 else Slate400,
                            size = statGlyphSize
                        )
                        Text(
                            text = "${player.fishTokens.size}",
                            color = if (player.fishTokens.isNotEmpty()) SeaTeal200 else Slate400,
                            fontSize = statFontSize,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        if (state.board.expansionMode.hasCitiesAndKnights) {
            HudPlayerCityTrackBadges(
                player = player,
                metropolises = state.metropolises
            )
        }
    }
}

@Composable
internal fun BarbarianRaidStrip(
    state: AppUiState,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val barbStr = ExpansionRulesEngine.computeBarbarianStrength(state.buildings)
    val knightStr = ExpansionRulesEngine.computeActiveKnightStrength(state.knights)
    val defended = knightStr >= barbStr
    val danger = state.barbarianPosition >= 5 && !defended

    if (compact) {
        Column(
            modifier = modifier
                .clip(AncientShapes.Small)
                .background(if (danger) Rose950.copy(alpha = 0.72f) else ObsidianMattePanel)
                .border(1.dp, if (danger) Rose400 else BronzeHairlineDim, AncientShapes.Small)
                .padding(horizontal = 6.dp, vertical = 3.dp)
                .testTag("barbarian_track_hud"),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.BARBARIAN,
                        tint = if (danger) Rose400 else BronzeGoldTrim,
                        size = 11.dp
                    )
                    Text(
                        text = "RAID ${state.barbarianPosition}/7",
                        color = if (danger) Color(0xFFFECDD3) else Amber200,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.SHIELD,
                        tint = if (defended) Emerald400 else Rose400,
                        size = 10.dp
                    )
                    Text(
                        text = "$knightStr vs $barbStr",
                        color = if (defended) Emerald400 else Color(0xFFFECDD3),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                for (step in 1..7) {
                    val filled = step <= state.barbarianPosition
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.5.dp)
                            .clip(AncientShapes.Micro)
                            .background(
                                when {
                                    filled && step >= 6 -> Rose400
                                    filled -> Amber400
                                    else -> ObsidianMatteDeep
                                }
                            )
                            .border(0.6.dp, BronzeHairlineDim, AncientShapes.Micro)
                    )
                }
            }
        }
    } else {
        Row(
            modifier = modifier
                .clip(AncientShapes.Small)
                .background(if (danger) Rose950.copy(alpha = 0.72f) else ObsidianMattePanel)
                .border(1.dp, if (danger) Rose400 else BronzeHairlineDim, AncientShapes.Small)
                .padding(horizontal = 8.dp, vertical = 2.dp)
                .testTag("barbarian_track_hud"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.BARBARIAN,
                    tint = if (danger) Rose400 else BronzeGoldTrim,
                    size = 12.dp
                )
                Text(
                    text = "RAID ${state.barbarianPosition}/7",
                    color = if (danger) Color(0xFFFECDD3) else Amber200,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    for (step in 1..7) {
                        val filled = step <= state.barbarianPosition
                        Box(
                            modifier = Modifier
                                .size(width = 9.dp, height = 5.dp)
                                .clip(AncientShapes.Micro)
                                .background(
                                    when {
                                        filled && step >= 6 -> Rose400
                                        filled -> Amber400
                                        else -> ObsidianMatteDeep
                                    }
                                )
                                .border(0.6.dp, BronzeHairlineDim, AncientShapes.Micro)
                        )
                    }
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.SHIELD,
                    tint = if (defended) Emerald400 else Rose400,
                    size = 11.dp
                )
                Text(
                    text = "Knights $knightStr vs Cities $barbStr",
                    color = if (defended) Emerald400 else Color(0xFFFECDD3),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
internal fun HudSlabButton(
    onClick: () -> Unit,
    tag: String,
    glyph: AncientGlyph? = null,
    glyphTint: Color = Slate200,
    text: String? = null,
    textColor: Color = Slate200,
    contentDescription: String? = null,
    minHeight: Dp = 27.dp,
    horizontalPad: Dp = 6.dp,
    glyphSize: Dp = 13.dp,
    fontSize: TextUnit = 11.sp
) {
    Row(
        modifier = Modifier
            .heightIn(min = minHeight)
            .clip(AncientShapes.Small)
            .background(ObsidianMatteRaised)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = horizontalPad, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (glyph != null) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = glyphTint,
                size = glyphSize,
                contentDescription = contentDescription
            )
        }
        if (text != null) {
            Text(
                text = text,
                color = textColor,
                fontSize = fontSize,
                fontWeight = FontWeight.ExtraBold
            )
        }
    }
}

@Composable
private fun BottomPlayerDock(
    state: AppUiState,
    viewModel: GameViewModel,
    layoutProfile: MatchLayoutProfile,
    shakeOffsetX: Float,
    onResourceCardPositioned: (ResourceType, Offset) -> Unit,
    onCommodityCardPositioned: (CommodityType, Offset) -> Unit
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val localPal = state.players.paletteFor(localPid)
    val isSeafarers = state.board.expansionMode.hasSeafarers
    val isCK = state.board.expansionMode.hasCitiesAndKnights
    val total = p.totalCards
    val handLimit = ExpansionRulesEngine.getHandLimit(localPid, state.buildings, state.cityWalls)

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
        modifier = Modifier
            .fillMaxWidth()
            .offset { IntOffset(shakeOffsetX.roundToInt(), 0) },
        color = ObsidianMatteDeep,
        border = BorderStroke(1.dp, BronzeHairline),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = layoutProfile.dockOuterPadH, vertical = layoutProfile.dockOuterPadV),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = layoutProfile.dockMaxContentWidth)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(layoutProfile.dockSectionGap)
            ) {
                // 1. Hand Summary Strip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (layoutProfile.densityTier == MatchDensityTier.SPACIOUS) 10.dp else 9.dp)
                                .clip(CircleShape)
                                .background(localPal.color)
                                .border(1.dp, localPal.outline, CircleShape)
                        )
                        Text(
                            text = if (p.name.equals("You", ignoreCase = true)) "YOUR HAND" else "${p.name.uppercase()}'S HAND",
                            color = Amber300,
                            fontSize = layoutProfile.handHeaderFontSize,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.9.sp
                        )
                        val risk = total > handLimit
                        Box(
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(if (risk) Rose950 else ObsidianMatteRaised)
                                .border(
                                    width = 1.dp,
                                    color = if (risk) Rose400 else BronzeHairlineDim,
                                    shape = AncientShapes.Small
                                )
                                .padding(horizontal = 8.dp, vertical = 2.5.dp)
                        ) {
                            Text(
                                text = if (risk) "$total/$handLimit • Robber Risk!" else "$total/$handLimit",
                                color = if (risk) Color(0xFFFECDD3) else Slate200,
                                fontSize = layoutProfile.handChipFontSize,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AncientGlyphIcon(AncientGlyph.ROAD, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                                Text("${p.roadsLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                            }
                            if (isSeafarers) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    AncientGlyphIcon(AncientGlyph.SHIP, tint = Color(0xFF7CB4CE), size = layoutProfile.handCounterGlyphSize)
                                    Text("${p.shipsLeft}", color = Slate300, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AncientGlyphIcon(AncientGlyph.SETTLEMENT, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                                Text("${p.settlementsLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                AncientGlyphIcon(AncientGlyph.CITY, tint = Slate400, size = layoutProfile.handCounterGlyphSize)
                                Text("${p.citiesLeft}", color = Slate400, fontSize = layoutProfile.handChipFontSize, fontWeight = FontWeight.Bold)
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
                                .padding(horizontal = 9.dp, vertical = 3.dp),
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
                }

                // 1b. Cities & Knights Commodities + Live City Improvement Track Pips Strip
                if (isCK) {
                    CityImprovementTrackDockStrip(
                        state = state,
                        player = p,
                        canAct = canAct,
                        commodityDeltaPops = state.commodityDeltaPops,
                        harvestGlowCommodities = state.harvestGlowCommodities,
                        paceMultiplier = state.aiSpeed.multiplier,
                        cardMinHeight = layoutProfile.commodityCardMinHeight,
                        emblemSize = layoutProfile.commodityEmblemSize,
                        countFontSize = layoutProfile.commodityCountFontSize,
                        onOpenTrack = { track ->
                            viewModel.openModal(ActiveModal.CityImprovements(initialTrack = track))
                        },
                        onCommodityCardPositioned = onCommodityCardPositioned
                    )
                }

                // 2. 5 Chamfered Resource Tablets (adaptively scaled by MatchLayoutProfile)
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

                // 3. Adaptive Action Controls Grid
                if (layoutProfile.useTwoRowPortraitActions) {
                    // ROOMY 2-ROW HERO ACTION GRID (Base Game & Spacious/Balanced Seafarers-only):
                    // Row 1: Prominent Roll Dice / End Turn CTA + Trade + Dev Cards
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                    ) {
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
                                height = layoutProfile.primaryCtaHeight,
                                glyphSize = layoutProfile.primaryCtaGlyphSize,
                                fontSize = layoutProfile.primaryCtaFontSize,
                                onClick = { viewModel.rollDiceAction() },
                                tag = "act_roll_button",
                                modifier = Modifier.weight(1.85f)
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
                                height = layoutProfile.primaryCtaHeight,
                                glyphSize = layoutProfile.primaryCtaGlyphSize,
                                fontSize = layoutProfile.primaryCtaFontSize,
                                onClick = { viewModel.endTurnAction() },
                                tag = "act_end_button",
                                modifier = Modifier.weight(1.85f)
                            )
                        }

                        DockActionButton(
                            glyph = AncientGlyph.BALANCE_SCALES,
                            label = "Trade",
                            enabled = canAct,
                            highlighted = false,
                            bgColor = TerracottaDark,
                            borderColor = TerracottaBronze.copy(alpha = 0.7f),
                            glyphTint = BronzeGoldTrim,
                            height = layoutProfile.primaryCtaHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            onClick = { viewModel.openModal(ActiveModal.Trade()) },
                            tag = "act_trade_button",
                            modifier = Modifier.weight(1.05f)
                        )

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
                            height = layoutProfile.primaryCtaHeight,
                            glyphSize = layoutProfile.actionButtonGlyphSize,
                            fontSize = layoutProfile.actionButtonFontSize,
                            onClick = { viewModel.openModal(ActiveModal.DevCards) },
                            tag = "act_dev_button",
                            modifier = Modifier.weight(1.1f)
                        )
                    }

                    // Row 2: Generous Build & Sail Row
                    val buildRowFontSize = if (isSeafarers) 11.sp else layoutProfile.actionButtonFontSize
                    val buildRowGlyphSize = if (isSeafarers) 13.5.dp else layoutProfile.actionButtonGlyphSize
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
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = buildRowGlyphSize,
                                fontSize = buildRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.REPAIR_DAMAGED_ROAD) },
                                tag = "act_repair_road_button",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            DockActionButton(
                                glyph = AncientGlyph.ROAD,
                                label = "Road",
                                enabled = canRoad,
                                highlighted = state.uiMode == UiMode.BUILD_ROAD,
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = buildRowGlyphSize,
                                fontSize = buildRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.BUILD_ROAD) },
                                tag = "act_road_button",
                                modifier = Modifier.weight(1f)
                            )
                        }
                        DockActionButton(
                            glyph = AncientGlyph.SETTLEMENT,
                            label = "Settle",
                            enabled = canSettle,
                            highlighted = state.uiMode == UiMode.BUILD_SETTLEMENT,
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = buildRowGlyphSize,
                            fontSize = buildRowFontSize,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SETTLEMENT) },
                            tag = "act_settle_button",
                            modifier = Modifier.weight(1f)
                        )
                        DockActionButton(
                            glyph = AncientGlyph.CITY,
                            label = "City",
                            enabled = canCity,
                            highlighted = state.uiMode == UiMode.BUILD_CITY,
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = buildRowGlyphSize,
                            fontSize = buildRowFontSize,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_CITY) },
                            tag = "act_city_button",
                            modifier = Modifier.weight(1f)
                        )
                        if (isSeafarers) {
                            DockActionButton(
                                glyph = AncientGlyph.SHIP,
                                label = "Ship",
                                enabled = canShip,
                                highlighted = state.uiMode == UiMode.BUILD_SHIP,
                                glyphTint = Color(0xFF7CB4CE),
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = buildRowGlyphSize,
                                fontSize = buildRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SHIP) },
                                tag = "act_ship_button",
                                modifier = Modifier.weight(1f)
                            )
                            DockActionButton(
                                glyph = AncientGlyph.COMPASS,
                                label = "Sail",
                                enabled = canSailShip,
                                highlighted = state.uiMode == UiMode.MOVE_SHIP_SELECT || state.uiMode == UiMode.MOVE_SHIP_DEST,
                                glyphTint = Color(0xFF7CB4CE),
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = buildRowGlyphSize,
                                fontSize = buildRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.MOVE_SHIP_SELECT) },
                                tag = "act_sail_ship_button",
                                modifier = Modifier.weight(1f)
                            )
                        } else if (hasFishermen) {
                            DockActionButton(
                                glyph = AncientGlyph.FISH,
                                label = "Fish",
                                enabled = canOpenFishMarket,
                                highlighted = p.fishTokens.sum() >= 2 && canAct,
                                bgColor = SeaTeal900,
                                borderColor = SeaTeal400,
                                glyphTint = SeaTeal200,
                                badgeText = "${p.fishTokens.size}",
                                badgeBgColor = SeaTeal800,
                                badgeTextColor = Color.White,
                                badgeBorderColor = SeaTeal200,
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = buildRowGlyphSize,
                                fontSize = buildRowFontSize,
                                onClick = { viewModel.openModal(ActiveModal.FishMarket) },
                                tag = "act_fish_market_button",
                                modifier = Modifier.weight(1.1f)
                            )
                        }
                    }
                    if (isSeafarers && hasFishermen) {
                        DockActionButton(
                            glyph = AncientGlyph.FISH,
                            label = if (state.oldBootHolderId == localPid) "Fish Market • Old Boot" else "Fish Market",
                            enabled = canOpenFishMarket,
                            highlighted = p.fishTokens.sum() >= 2 && canAct,
                            bgColor = SeaTeal900,
                            borderColor = if (state.oldBootHolderId == localPid) Rose400 else SeaTeal400,
                            glyphTint = SeaTeal200,
                            badgeText = "${p.fishTokens.size}/7",
                            badgeBgColor = SeaTeal800,
                            badgeTextColor = Color.White,
                            badgeBorderColor = SeaTeal200,
                            height = (layoutProfile.actionButtonHeight - 6.dp).coerceAtLeast(42.dp),
                            glyphSize = buildRowGlyphSize,
                            fontSize = buildRowFontSize,
                            onClick = { viewModel.openModal(ActiveModal.FishMarket) },
                            tag = "act_fish_market_button",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    // STANDARD MULTI-EXPANSION / COMPACT ACTION ROWS (scaled via layoutProfile)
                    val stdRowFontSize = if (layoutProfile.densityTier == MatchDensityTier.COMPACT) 10.sp else 10.5.sp
                    val stdCtaFontSize = if (layoutProfile.densityTier == MatchDensityTier.COMPACT) 10.5.sp else 11.sp
                    val stdRowGlyphSize = if (layoutProfile.densityTier == MatchDensityTier.COMPACT) 12.5.dp else 13.5.dp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                    ) {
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
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize + 1.dp,
                                fontSize = stdCtaFontSize,
                                onClick = { viewModel.rollDiceAction() },
                                tag = "act_roll_button",
                                modifier = Modifier.weight(1.65f)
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
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize + 1.dp,
                                fontSize = stdCtaFontSize,
                                onClick = { viewModel.endTurnAction() },
                                tag = "act_end_button",
                                modifier = Modifier.weight(1.65f)
                            )
                        }

                        if (hasDamagedRoad) {
                            DockActionButton(
                                glyph = AncientGlyph.WRENCH,
                                label = "Repair",
                                enabled = canRepairRoad,
                                highlighted = state.uiMode == UiMode.REPAIR_DAMAGED_ROAD || canRepairRoad,
                                bgColor = Rose950,
                                borderColor = Rose400,
                                glyphTint = Rose400,
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize,
                                fontSize = stdRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.REPAIR_DAMAGED_ROAD) },
                                tag = "act_repair_road_button",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            DockActionButton(
                                glyph = AncientGlyph.ROAD,
                                label = "Road",
                                enabled = canRoad,
                                highlighted = state.uiMode == UiMode.BUILD_ROAD,
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize,
                                fontSize = stdRowFontSize,
                                onClick = { viewModel.toggleBuildMode(UiMode.BUILD_ROAD) },
                                tag = "act_road_button",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        DockActionButton(
                            glyph = AncientGlyph.SETTLEMENT,
                            label = "Settle",
                            enabled = canSettle,
                            highlighted = state.uiMode == UiMode.BUILD_SETTLEMENT,
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = stdRowGlyphSize,
                            fontSize = stdRowFontSize,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SETTLEMENT) },
                            tag = "act_settle_button",
                            modifier = Modifier.weight(1f)
                        )

                        DockActionButton(
                            glyph = AncientGlyph.CITY,
                            label = "City",
                            enabled = canCity,
                            highlighted = state.uiMode == UiMode.BUILD_CITY,
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = stdRowGlyphSize,
                            fontSize = stdRowFontSize,
                            onClick = { viewModel.toggleBuildMode(UiMode.BUILD_CITY) },
                            tag = "act_city_button",
                            modifier = Modifier.weight(1f)
                        )

                        DockActionButton(
                            glyph = AncientGlyph.BALANCE_SCALES,
                            label = "Trade",
                            enabled = canAct,
                            highlighted = false,
                            bgColor = TerracottaDark,
                            borderColor = TerracottaBronze.copy(alpha = 0.7f),
                            glyphTint = BronzeGoldTrim,
                            height = layoutProfile.actionButtonHeight,
                            glyphSize = stdRowGlyphSize,
                            fontSize = stdRowFontSize,
                            onClick = { viewModel.openModal(ActiveModal.Trade()) },
                            tag = "act_trade_button",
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
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize,
                                fontSize = stdRowFontSize,
                                onClick = { viewModel.openModal(ActiveModal.ProgressCards) },
                                tag = "act_progress_cards_button",
                                modifier = Modifier.weight(1.25f)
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
                                height = layoutProfile.actionButtonHeight,
                                glyphSize = stdRowGlyphSize,
                                fontSize = stdRowFontSize,
                                onClick = { viewModel.openModal(ActiveModal.DevCards) },
                                tag = "act_dev_button",
                                modifier = Modifier.weight(1.2f)
                            )
                        }
                    }

                    // 4. Expansion Controls Row (Seafarers, Cities & Knights & Fishermen)
                    if (isSeafarers || isCK || hasFishermen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(layoutProfile.actionButtonGap)
                        ) {
                            if (isSeafarers) {
                                DockActionButton(
                                    glyph = AncientGlyph.SHIP,
                                    label = "Ship",
                                    enabled = canShip,
                                    highlighted = state.uiMode == UiMode.BUILD_SHIP,
                                    glyphTint = Color(0xFF7CB4CE),
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = { viewModel.toggleBuildMode(UiMode.BUILD_SHIP) },
                                    tag = "act_ship_button",
                                    modifier = Modifier.weight(1f)
                                )
                                DockActionButton(
                                    glyph = AncientGlyph.COMPASS,
                                    label = "Sail",
                                    enabled = canSailShip,
                                    highlighted = state.uiMode == UiMode.MOVE_SHIP_SELECT || state.uiMode == UiMode.MOVE_SHIP_DEST,
                                    glyphTint = Color(0xFF7CB4CE),
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = { viewModel.toggleBuildMode(UiMode.MOVE_SHIP_SELECT) },
                                    tag = "act_sail_ship_button",
                                    modifier = Modifier.weight(1f)
                                )
                            }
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
                                        height = layoutProfile.actionButtonHeight,
                                        glyphSize = stdRowGlyphSize,
                                        fontSize = stdRowFontSize,
                                        onClick = { viewModel.playProgressCard(alchemistIdx) },
                                        tag = "act_alchemist_button",
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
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
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = {
                                        if (knightModeActive) {
                                            viewModel.cancelBuildMode()
                                        } else {
                                            viewModel.openModal(ActiveModal.KnightActions(focusedVertexId = null))
                                        }
                                    },
                                    tag = "act_knight_button",
                                    modifier = Modifier.weight(1.25f)
                                )
                                DockActionButton(
                                    glyph = AncientGlyph.CITY_WALL,
                                    label = "Wall",
                                    enabled = canCityWall,
                                    highlighted = state.uiMode == UiMode.BUILD_CITY_WALL,
                                    glyphTint = Emerald400,
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = { viewModel.toggleBuildMode(UiMode.BUILD_CITY_WALL) },
                                    tag = "act_wall_button",
                                    modifier = Modifier.weight(1f)
                                )
                                DockActionButton(
                                    glyph = AncientGlyph.METROPOLIS,
                                    label = "Cities",
                                    enabled = myTurn && state.uiMode !in blockingModes,
                                    highlighted = false,
                                    bgColor = ObsidianMatteSelected,
                                    borderColor = BronzeHairlineBright,
                                    glyphTint = BronzeGoldTrim,
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = { viewModel.openModal(ActiveModal.CityImprovements()) },
                                    tag = "act_cities_track_button",
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                            if (hasFishermen) {
                                DockActionButton(
                                    glyph = AncientGlyph.FISH,
                                    label = "Fish",
                                    enabled = canOpenFishMarket,
                                    highlighted = p.fishTokens.sum() >= 2 && canAct,
                                    bgColor = SeaTeal900,
                                    borderColor = if (state.oldBootHolderId == localPid) Rose400 else SeaTeal400,
                                    glyphTint = SeaTeal200,
                                    badgeText = "${p.fishTokens.size}",
                                    badgeBgColor = SeaTeal800,
                                    badgeTextColor = Color.White,
                                    badgeBorderColor = SeaTeal200,
                                    height = layoutProfile.actionButtonHeight,
                                    glyphSize = stdRowGlyphSize,
                                    fontSize = stdRowFontSize,
                                    onClick = { viewModel.openModal(ActiveModal.FishMarket) },
                                    tag = "act_fish_market_button",
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun DockActionButton(
    glyph: AncientGlyph,
    label: String,
    enabled: Boolean,
    highlighted: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    bgColor: Color = ObsidianMatteRaised,
    borderColor: Color = BronzeHairlineDim,
    textColor: Color = Slate100,
    glyphTint: Color = BronzeGoldTrim,
    badgeText: String? = null,
    badgeBgColor: Color = ObsidianMatteDeep,
    badgeTextColor: Color = Slate100,
    badgeBorderColor: Color = BronzeHairline,
    contentDescriptionOverride: String? = null,
    height: Dp = 40.dp,
    glyphSize: Dp? = null,
    fontSize: TextUnit? = null,
    compact: Boolean = false
) {
    val isActiveBuildToggle = highlighted && bgColor == ObsidianMatteRaised
    val finalBg = if (isActiveBuildToggle) Amber400 else bgColor
    val finalBorder = if (highlighted) BronzeGoldTrim else borderColor
    val finalTextColor = if (isActiveBuildToggle) Slate950 else textColor
    val finalGlyphTint = if (isActiveBuildToggle) Slate950 else glyphTint
    val hasBadge = !badgeText.isNullOrEmpty()
    val resolvedGlyphSize = glyphSize ?: if (compact) 11.5.dp else 13.dp
    val resolvedFontSize = fontSize ?: if (compact) 9.5.sp else 10.5.sp

    Box(
        modifier = modifier
            .height(height)
            .alpha(if (enabled) 1f else 0.42f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .clip(AncientShapes.Button)
                .background(finalBg)
                .border(
                    width = 1.dp,
                    color = finalBorder,
                    shape = AncientShapes.Button
                )
                .clickable(enabled = enabled, onClick = onClick)
                .then(
                    if (contentDescriptionOverride != null) {
                        Modifier.semantics(mergeDescendants = true) {
                            contentDescription = contentDescriptionOverride
                        }
                    } else {
                        Modifier
                    }
                )
                .testTag(tag)
                .padding(
                    start = if (hasBadge || compact) 3.dp else 5.dp,
                    end = if (hasBadge || compact) 3.dp else 5.dp,
                    top = if (hasBadge) 3.dp else 0.dp
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = finalGlyphTint,
                size = resolvedGlyphSize
            )
            Spacer(modifier = Modifier.width(if (hasBadge || compact) 3.dp else 4.dp))
            Text(
                text = label,
                color = finalTextColor,
                fontSize = resolvedFontSize,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (hasBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-3).dp)
                    .background(badgeBgColor, CircleShape)
                    .border(width = 0.85.dp, color = badgeBorderColor, shape = CircleShape)
                    .padding(horizontal = 4.dp, vertical = 1.dp)
                    .then(
                        if (contentDescriptionOverride != null) {
                            Modifier.clearAndSetSemantics {}
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText.orEmpty(),
                    color = badgeTextColor,
                    fontSize = 8.5.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
