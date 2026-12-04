package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.BoardPieceAnim
import com.example.model.BoardPieceAnimKind
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CX
import com.example.model.CY
import com.example.model.CityImprovementTrack
import com.example.model.GameBoard
import com.example.model.GamePhase
import com.example.model.HexTile
import com.example.model.KnightPiece
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PIPS
import com.example.model.PlayerPalette
import com.example.model.PlayerState
import com.example.model.PointF2D
import com.example.model.TokenColor
import com.example.model.paletteFor
import com.example.model.RobberFlightAnim
import com.example.model.RobberLandingShockwave
import com.example.model.RolledHexHighlight
import com.example.model.ShipPiece
import com.example.model.TOKEN_LETTER
import com.example.model.TerrainType
import com.example.model.UiMode
import com.example.model.VIEW_H
import com.example.model.VIEW_W
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

data class BoardViewportTransform(
    val rootTopLeft: Offset = Offset.Zero,
    val canvasSize: Size = Size.Zero,
    val zoomScale: Float = 1f,
    val panOffset: Offset = Offset.Zero,
    val minX: Float = 0f,
    val minY: Float = 0f,
    val boardWUnits: Float = VIEW_W,
    val boardHUnits: Float = VIEW_H
) {
    fun svgToScreen(svgX: Float, svgY: Float): Offset {
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return rootTopLeft
        val baseScale = min(canvasSize.width / boardWUnits, canvasSize.height / boardHUnits)
        val totalScale = baseScale * zoomScale
        val boardW = boardWUnits * totalScale
        val boardH = boardHUnits * totalScale
        val originX = (canvasSize.width - boardW) / 2f + panOffset.x
        val originY = (canvasSize.height - boardH) / 2f + panOffset.y
        return Offset(
            x = rootTopLeft.x + originX + (svgX - minX) * totalScale,
            y = rootTopLeft.y + originY + (svgY - minY) * totalScale
        )
    }

    fun localToSvg(localOffset: Offset): Offset {
        if (canvasSize.width <= 0f || canvasSize.height <= 0f) return Offset.Zero
        val baseScale = min(canvasSize.width / boardWUnits, canvasSize.height / boardHUnits)
        val totalScale = baseScale * zoomScale
        val boardW = boardWUnits * totalScale
        val boardH = boardHUnits * totalScale
        val originX = (canvasSize.width - boardW) / 2f + panOffset.x
        val originY = (canvasSize.height - boardH) / 2f + panOffset.y
        return Offset(
            x = (localOffset.x - originX) / totalScale + minX,
            y = (localOffset.y - originY) / totalScale + minY
        )
    }
}

@Composable
fun HexBoardCanvas(
    board: GameBoard,
    isPreview: Boolean,
    modifier: Modifier = Modifier,
    fillPreviewContainer: Boolean = false,
    phase: GamePhase = GamePhase.SETUP,
    currentPlayer: Int = 0,
    players: List<PlayerState> = emptyList(),
    localSeatId: Int = 0,
    uiMode: UiMode = UiMode.IDLE,
    setupLastSettlement: Int? = null,
    setupRouteIsShip: Boolean = false,
    roads: Map<Int, Int> = emptyMap(),
    buildings: Map<Int, Building> = emptyMap(),
    ships: Map<Int, ShipPiece> = emptyMap(),
    pirateHex: Int? = board.initialPirateHexId,
    knights: Map<Int, KnightPiece> = emptyMap(),
    cityWalls: Set<Int> = emptySet(),
    metropolises: Map<CityImprovementTrack, MetropolisClaim> = emptyMap(),
    merchant: MerchantPiece? = null,
    longestRoadOwner: Int? = null,
    largestArmyOwner: Int? = null,
    harbormasterOwner: Int? = null,
    selectedMoveShipEdge: Int? = null,
    selectedKnightVertex: Int? = null,
    inventorFirstHexId: Int? = null,
    damagedRoads: Set<Int> = emptySet(),
    pendingEarthquakePlayers: List<Int> = emptyList(),
    turnNumber: Int = 1,
    robberHex: Int = board.desertHexId,
    robberInFlight: Boolean = false,
    robberFlight: RobberFlightAnim? = null,
    robberShockwave: RobberLandingShockwave? = null,
    pirateInFlight: Boolean = false,
    pirateFlight: RobberFlightAnim? = null,
    pieceAnims: List<BoardPieceAnim> = emptyList(),
    rolledHighlight: RolledHexHighlight? = null,
    highlightedRoadEdges: Set<Int> = emptySet(),
    highlightedArmyOwner: Int? = null,
    highlightedKnightVertex: Int? = null,
    zoomScale: Float = 1f,
    panOffset: Offset = Offset.Zero,
    shakeOffsetPx: Offset = Offset.Zero,
    onTransformGesture: ((zoomChange: Float, panChange: Offset) -> Unit)? = null,
    onViewportChanged: ((BoardViewportTransform) -> Unit)? = null,
    onVertexTap: ((Int) -> Unit)? = null,
    onEdgeTap: ((Int) -> Unit)? = null,
    onHexTap: ((Int) -> Unit)? = null,
    onDoubleTapBoard: (() -> Unit)? = null
) {
    val bMinX = board.minX
    val bMinY = board.minY
    val bWUnits = (board.maxX - board.minX).coerceAtLeast(1f)
    val bHUnits = (board.maxY - board.minY).coerceAtLeast(1f)

    val validVertices = remember(
        board, uiMode, currentPlayer, phase, buildings, roads, ships, knights, cityWalls, selectedKnightVertex
    ) {
        if (isPreview) emptyList()
        else when (uiMode) {
            UiMode.SETUP_SETTLEMENT, UiMode.BUILD_SETTLEMENT ->
                CatanRulesEngine.getValidSettlementVertices(
                    pid = currentPlayer,
                    isSetup = phase == GamePhase.SETUP,
                    board = board,
                    buildings = buildings,
                    roads = roads,
                    ships = ships,
                    knights = knights
                )
            UiMode.BUILD_CITY ->
                CatanRulesEngine.getValidCityVertices(currentPlayer, buildings)
            UiMode.PLACE_KNIGHT ->
                ExpansionRulesEngine.getValidKnightPlacementVertices(
                    currentPlayer, board, buildings, roads, ships, knights
                )
            UiMode.MOVE_KNIGHT_DEST -> {
                val src = selectedKnightVertex
                val k = if (src != null) knights[src] else null
                if (src != null && k != null) {
                    ExpansionRulesEngine.getValidKnightMoveVertices(
                        src, currentPlayer, k.strength, board, buildings, roads, knights, ships
                    )
                } else emptyList()
            }
            UiMode.BUILD_CITY_WALL ->
                ExpansionRulesEngine.getValidCityWallVertices(currentPlayer, buildings, cityWalls)
            UiMode.INTRIGUE_REMOVE_KNIGHT ->
                ExpansionRulesEngine.getIntrigueTargetKnights(currentPlayer, board, roads, knights)
            UiMode.DESERTER_PICK_KNIGHT ->
                ExpansionRulesEngine.getDeserterTargetKnights(currentPlayer, knights)
            else -> emptyList()
        }
    }

    val routeEdgesInfo = remember(
        board, uiMode, currentPlayer, setupLastSettlement, setupRouteIsShip, players, buildings, roads, ships, knights, pirateHex, selectedMoveShipEdge, damagedRoads, pendingEarthquakePlayers, turnNumber
    ) {
        if (isPreview) emptyList<Int>() to false
        else when (uiMode) {
            UiMode.SETUP_ROAD -> {
                val roadE = CatanRulesEngine.getValidRoadEdges(
                    currentPlayer, setupLastSettlement, board, buildings, roads, ships, knights
                )
                val shipsLeft = players.getOrNull(currentPlayer)?.shipsLeft ?: 0
                val shipE = if (board.expansionMode.hasSeafarers && shipsLeft > 0) {
                    ExpansionRulesEngine.getValidShipEdges(
                        currentPlayer, setupLastSettlement, board, buildings, roads, ships, knights, pirateHex
                    )
                } else emptyList()
                val shipMode = when {
                    shipE.isNotEmpty() && (setupRouteIsShip || roadE.isEmpty()) -> true
                    else -> false
                }
                (if (shipMode) shipE else roadE) to shipMode
            }
            UiMode.BUILD_ROAD -> CatanRulesEngine.getValidRoadEdges(
                currentPlayer, null, board, buildings, roads, ships, knights, damagedRoads
            ) to false
            UiMode.FREE_ROAD -> {
                val roadE = CatanRulesEngine.getValidRoadEdges(
                    currentPlayer, null, board, buildings, roads, ships, knights, damagedRoads
                )
                val shipsLeft = players.getOrNull(currentPlayer)?.shipsLeft ?: 0
                val shipE = if (board.expansionMode.hasSeafarers && shipsLeft > 0) {
                    ExpansionRulesEngine.getValidShipEdges(
                        currentPlayer, null, board, buildings, roads, ships, knights, pirateHex
                    )
                } else emptyList()
                val shipMode = when {
                    shipE.isNotEmpty() && (setupRouteIsShip || roadE.isEmpty()) -> true
                    else -> false
                }
                (if (shipMode) shipE else roadE) to shipMode
            }
            UiMode.BUILD_SHIP, UiMode.FREE_SHIP_FISH -> ExpansionRulesEngine.getValidShipEdges(
                currentPlayer, null, board, buildings, roads, ships, knights, pirateHex
            ) to true
            UiMode.MOVE_SHIP_SELECT -> ExpansionRulesEngine.getMovableShipEdges(
                currentPlayer, turnNumber, board, buildings, ships, pirateHex
            ) to true
            UiMode.MOVE_SHIP_DEST -> {
                val fromE = selectedMoveShipEdge
                val dests = if (fromE != null) {
                    ExpansionRulesEngine.getValidMoveShipDestinations(
                        pid = currentPlayer,
                        sourceEdgeId = fromE,
                        board = board,
                        buildings = buildings,
                        roads = roads,
                        ships = ships,
                        knights = knights,
                        pirateHex = pirateHex
                    )
                } else emptyList()
                dests to true
            }
            UiMode.DIPLOMAT_REMOVE_ROAD -> ExpansionRulesEngine.getRemovableDiplomatRoads(
                board, buildings, roads
            ) to false
            UiMode.EARTHQUAKE_DAMAGE_ROAD -> {
                val eqPid = pendingEarthquakePlayers.firstOrNull()
                val edges = if (eqPid != null) {
                    TradersRulesEngine.getUndamagedRoadsForPlayer(eqPid, roads, damagedRoads)
                } else emptyList()
                edges to false
            }
            UiMode.REPAIR_DAMAGED_ROAD -> TradersRulesEngine.getDamagedRoadsForPlayer(
                currentPlayer, roads, damagedRoads
            ) to false
            else -> emptyList<Int>() to false
        }
    }
    val validEdges = routeEdgesInfo.first
    val isRouteShipHighlight = routeEdgesInfo.second

    val validHexes = remember(
        board, uiMode, robberHex, pirateHex, currentPlayer, players, buildings, ships,
        longestRoadOwner, largestArmyOwner, metropolises, merchant, harbormasterOwner, inventorFirstHexId
    ) {
        if (isPreview) emptyList()
        else when (uiMode) {
            UiMode.MOVE_ROBBER ->
                TradersRulesEngine.getValidRobberHexes(
                    moverId = currentPlayer,
                    currentRobberHex = robberHex,
                    board = board,
                    players = players,
                    buildings = buildings,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner,
                    metropolises = metropolises,
                    merchant = merchant,
                    harbormasterOwner = harbormasterOwner
                )
            UiMode.MOVE_ROBBER_OR_PIRATE ->
                TradersRulesEngine.getValidRobberHexes(
                    moverId = currentPlayer,
                    currentRobberHex = robberHex,
                    board = board,
                    players = players,
                    buildings = buildings,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner,
                    metropolises = metropolises,
                    merchant = merchant,
                    harbormasterOwner = harbormasterOwner
                ) + TradersRulesEngine.getValidPirateHexes(
                    moverId = currentPlayer,
                    currentPirateHex = pirateHex,
                    board = board,
                    players = players,
                    buildings = buildings,
                    ships = ships,
                    longestRoadOwner = longestRoadOwner,
                    largestArmyOwner = largestArmyOwner,
                    metropolises = metropolises,
                    merchant = merchant,
                    harbormasterOwner = harbormasterOwner
                )
            UiMode.PLACE_MERCHANT ->
                ExpansionRulesEngine.getValidMerchantHexes(currentPlayer, board, buildings)
            UiMode.INVENTOR_PICK_HEX_1, UiMode.INVENTOR_PICK_HEX_2 ->
                ExpansionRulesEngine.getValidInventorHexes(board).filter { it != inventorFirstHexId }
            else -> emptyList()
        }
    }

    val numberPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
    }
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
    }

    var currentTransform = remember { BoardViewportTransform() }

    val baseModifier = if (isPreview && !fillPreviewContainer) {
        modifier
            .fillMaxWidth()
            .aspectRatio(bWUnits / bHUnits)
    } else {
        modifier.fillMaxSize()
    }

    Box(
        modifier = baseModifier
            .clipToBounds()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF123158),
                        Color(0xFF0B203D),
                        Color(0xFF051124)
                    )
                )
            )
            .onGloballyPositioned { coords ->
                val size = Size(coords.size.width.toFloat(), coords.size.height.toFloat())
                val t = BoardViewportTransform(
                    rootTopLeft = coords.positionInRoot(),
                    canvasSize = size,
                    zoomScale = zoomScale,
                    panOffset = panOffset,
                    minX = bMinX,
                    minY = bMinY,
                    boardWUnits = bWUnits,
                    boardHUnits = bHUnits
                )
                currentTransform = t
                onViewportChanged?.invoke(t)
            }
            .then(
                if (!isPreview && onTransformGesture != null) {
                    Modifier.pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            onTransformGesture(zoom, pan)
                        }
                    }
                } else Modifier
            )
            .then(
                if (!isPreview) {
                    Modifier.pointerInput(
                        uiMode,
                        validVertices,
                        validEdges,
                        validHexes,
                        knights,
                        zoomScale,
                        panOffset,
                        bMinX,
                        bMinY,
                        bWUnits,
                        bHUnits
                    ) {
                        val idleDoubleTap: ((Offset) -> Unit)? =
                            if (uiMode == UiMode.IDLE && onDoubleTapBoard != null) {
                                { onDoubleTapBoard() }
                            } else {
                                null
                            }
                        detectTapGestures(
                            onDoubleTap = idleDoubleTap
                        ) { tapOffset ->
                            val t = BoardViewportTransform(
                                rootTopLeft = currentTransform.rootTopLeft,
                                canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                                zoomScale = zoomScale,
                                panOffset = panOffset,
                                minX = bMinX,
                                minY = bMinY,
                                boardWUnits = bWUnits,
                                boardHUnits = bHUnits
                            )
                            val svgPt = t.localToSvg(tapOffset)
                            val hitTol = if (board.expansionMode.hasSeafarers) 34f else 28f
                            when (uiMode) {
                                UiMode.SETUP_SETTLEMENT,
                                UiMode.BUILD_SETTLEMENT,
                                UiMode.BUILD_CITY,
                                UiMode.PLACE_KNIGHT,
                                UiMode.MOVE_KNIGHT_DEST,
                                UiMode.BUILD_CITY_WALL,
                                UiMode.INTRIGUE_REMOVE_KNIGHT,
                                UiMode.DESERTER_PICK_KNIGHT -> {
                                    val bestV = validVertices
                                        .map { vid -> board.vertices[vid] }
                                        .minByOrNull { v -> hypot(v.x - svgPt.x, v.y - svgPt.y) }
                                    if (bestV != null && hypot(bestV.x - svgPt.x, bestV.y - svgPt.y) <= hitTol) {
                                        onVertexTap?.invoke(bestV.id)
                                    }
                                }
                                UiMode.SETUP_ROAD,
                                UiMode.BUILD_ROAD,
                                UiMode.FREE_ROAD,
                                UiMode.BUILD_SHIP,
                                UiMode.FREE_SHIP_FISH,
                                UiMode.MOVE_SHIP_SELECT,
                                UiMode.MOVE_SHIP_DEST,
                                UiMode.DIPLOMAT_REMOVE_ROAD,
                                UiMode.EARTHQUAKE_DAMAGE_ROAD,
                                UiMode.REPAIR_DAMAGED_ROAD -> {
                                    val bestE = validEdges
                                        .map { eid -> board.edges[eid] }
                                        .minByOrNull { e ->
                                            val v1 = board.vertices[e.v1]
                                            val v2 = board.vertices[e.v2]
                                            val mx = (v1.x + v2.x) / 2f
                                            val my = (v1.y + v2.y) / 2f
                                            hypot(mx - svgPt.x, my - svgPt.y)
                                        }
                                    if (bestE != null) {
                                        val v1 = board.vertices[bestE.v1]
                                        val v2 = board.vertices[bestE.v2]
                                        val mx = (v1.x + v2.x) / 2f
                                        val my = (v1.y + v2.y) / 2f
                                        if (hypot(mx - svgPt.x, my - svgPt.y) <= hitTol) {
                                            onEdgeTap?.invoke(bestE.id)
                                        }
                                    }
                                }
                                UiMode.MOVE_ROBBER,
                                UiMode.MOVE_ROBBER_OR_PIRATE,
                                UiMode.PLACE_MERCHANT,
                                UiMode.INVENTOR_PICK_HEX_1,
                                UiMode.INVENTOR_PICK_HEX_2 -> {
                                    val bestH = validHexes
                                        .map { hid -> board.hexes[hid] }
                                        .minByOrNull { h -> hypot(h.cx - svgPt.x, h.cy - svgPt.y) }
                                    if (bestH != null && hypot(bestH.cx - svgPt.x, bestH.cy - svgPt.y) <= 46f) {
                                        onHexTap?.invoke(bestH.id)
                                    }
                                }
                                UiMode.IDLE -> {
                                    // Tap own Knight on board to open Knight Actions modal
                                    if (board.expansionMode.hasCitiesAndKnights && currentPlayer == localSeatId) {
                                        val tappedKnight = knights.entries
                                            .filter { it.value.owner == localSeatId }
                                            .map { it.key to board.vertices[it.key] }
                                            .minByOrNull { (_, v) -> hypot(v.x - svgPt.x, v.y - svgPt.y) }
                                        if (tappedKnight != null &&
                                            hypot(tappedKnight.second.x - svgPt.x, tappedKnight.second.y - svgPt.y) <= hitTol
                                        ) {
                                            onVertexTap?.invoke(tappedKnight.first)
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else Modifier
            )
    ) {
        // =====================================================================
        // LAYER 1: GPU-CACHED STATIC BOARD TERRAIN, WATER, COASTLINES & HARBORS
        // Isolated from animation clocks/flights so moving pieces never trigger
        // full procedural hex re-rasterization.
        // =====================================================================
        StaticBoardTerrainLayer(
            board = board,
            isPreview = isPreview,
            zoomScale = zoomScale,
            panOffset = panOffset,
            shakeOffsetPx = shakeOffsetPx,
            numberPaint = numberPaint,
            labelPaint = labelPaint
        )

        // =====================================================================
        // LAYER 2: LIGHTWEIGHT 60/120 FPS DYNAMIC PIECES, FLIGHTS & PULSE LAYER
        // =====================================================================
        if (!isPreview) {
            DynamicBoardOverlayLayer(
                board = board,
                players = players,
                uiMode = uiMode,
                validVertices = validVertices,
                validEdges = validEdges,
                isRouteShipHighlight = isRouteShipHighlight,
                validHexes = validHexes,
                roads = roads,
                damagedRoads = damagedRoads,
                buildings = buildings,
                ships = ships,
                knights = knights,
                cityWalls = cityWalls,
                metropolises = metropolises,
                merchant = merchant,
                robberHex = robberHex,
                robberInFlight = robberInFlight,
                robberFlight = robberFlight,
                robberShockwave = robberShockwave,
                pirateHex = pirateHex,
                pirateInFlight = pirateInFlight,
                pirateFlight = pirateFlight,
                pieceAnims = pieceAnims,
                rolledHighlight = rolledHighlight,
                highlightedRoadEdges = highlightedRoadEdges,
                highlightedArmyOwner = highlightedArmyOwner,
                highlightedKnightVertex = highlightedKnightVertex,
                zoomScale = zoomScale,
                panOffset = panOffset,
                shakeOffsetPx = shakeOffsetPx,
                labelPaint = labelPaint
            )
        }
    }
}

@Composable
private fun rememberBoardPulseState(): State<Float> {
    val infiniteTransition = rememberInfiniteTransition(label = "board_pulse")
    return infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "target_pulse"
    )
}

@Composable
private fun StaticBoardTerrainLayer(
    board: GameBoard,
    isPreview: Boolean,
    zoomScale: Float,
    panOffset: Offset,
    shakeOffsetPx: Offset,
    numberPaint: Paint,
    labelPaint: Paint
) {
    val bMinX = board.minX
    val bMinY = board.minY
    val bWUnits = (board.maxX - board.minX).coerceAtLeast(1f)
    val bHUnits = (board.maxY - board.minY).coerceAtLeast(1f)

    // Render static cartography, hexes, coastlines, and harbors at 1.0x inside a GPU RenderNode.
    // Zoom, pan, and shake are applied purely on the GPU layer transform (TransformOrigin.Center),
    // matching DynamicBoardOverlayLayer exactly while staying strictly clipped by the parent Box.
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = zoomScale
                scaleY = zoomScale
                translationX = panOffset.x + shakeOffsetPx.x
                translationY = panOffset.y + shakeOffsetPx.y
            }
    ) {
        val baseScale = min(size.width / bWUnits, size.height / bHUnits)
        val boardW = bWUnits * baseScale
        val boardH = bHUnits * baseScale
        val originX = (size.width - boardW) / 2f
        val originY = (size.height - boardH) / 2f

        withTransform({
            translate(left = originX, top = originY)
            scale(scaleX = baseScale, scaleY = baseScale, pivot = Offset.Zero)
            translate(left = -bMinX, top = -bMinY)
        }) {
            drawAncientCartographyAndRealmBorder(
                board = board,
                labelPaint = labelPaint,
                drawShorelines = !board.expansionMode.hasSeafarers
            )
            if (board.expansionMode.hasSeafarers) {
                board.hexes.forEach { hex ->
                    if (hex.isVisibleWater) {
                        drawPainterlyHex(
                            hex = hex,
                            isRobbed = false,
                            tokenLift = 0f,
                            numberPaint = numberPaint
                        )
                    }
                }
                drawIslandCoastShorelines(board)
            }
            board.hexes.forEach { hex ->
                if (board.expansionMode.hasSeafarers && hex.isVisibleWater) return@forEach
                drawPainterlyHex(
                    hex = hex,
                    isRobbed = false,
                    tokenLift = 0f,
                    numberPaint = numberPaint
                )
            }
            drawHarbors(board, labelPaint)
            if (board.fishingGrounds.isNotEmpty()) {
                drawFishingGrounds(board, numberPaint, labelPaint)
            }
            if (isPreview) {
                if (!board.tradersConfig.enableFishermen) {
                    val dh = board.hexes.getOrNull(board.desertHexId)
                    if (dh != null) drawRobberFigurine(dh.cx, dh.cy - 2f, 0.92f)
                }
                board.initialPirateHexId?.let { pHexId ->
                    val ph = board.hexes.getOrNull(pHexId)
                    if (ph != null) drawPirateFigurine(ph.cx, ph.cy, 0.92f)
                }
            }
        }
    }
}

@Composable
private fun DynamicBoardOverlayLayer(
    board: GameBoard,
    players: List<PlayerState>,
    uiMode: UiMode,
    validVertices: List<Int>,
    validEdges: List<Int>,
    isRouteShipHighlight: Boolean,
    validHexes: List<Int>,
    roads: Map<Int, Int>,
    damagedRoads: Set<Int>,
    buildings: Map<Int, Building>,
    ships: Map<Int, ShipPiece>,
    knights: Map<Int, KnightPiece>,
    cityWalls: Set<Int>,
    metropolises: Map<CityImprovementTrack, MetropolisClaim>,
    merchant: MerchantPiece?,
    robberHex: Int,
    robberInFlight: Boolean,
    robberFlight: RobberFlightAnim?,
    robberShockwave: RobberLandingShockwave?,
    pirateHex: Int?,
    pirateInFlight: Boolean,
    pirateFlight: RobberFlightAnim?,
    pieceAnims: List<BoardPieceAnim>,
    rolledHighlight: RolledHexHighlight?,
    highlightedRoadEdges: Set<Int>,
    highlightedArmyOwner: Int?,
    highlightedKnightVertex: Int?,
    zoomScale: Float,
    panOffset: Offset,
    shakeOffsetPx: Offset,
    labelPaint: Paint
) {
    // Only run the infinite pulse animation while interactive targets or highlights are on screen,
    // and read its State inside DrawScope so thinking on a turn triggers 0 Compose recompositions.
    val needsPulse = uiMode != UiMode.IDLE ||
        rolledHighlight != null ||
        highlightedRoadEdges.isNotEmpty() ||
        highlightedArmyOwner != null ||
        highlightedKnightVertex != null
    val pulseState: State<Float>? = if (needsPulse) rememberBoardPulseState() else null

    // Native 60/120 FPS vsynced Robber flight Animatable (read in Draw phase only — zero recomposition)
    val robberFlightProgress = remember { Animatable(0f) }
    LaunchedEffect(robberFlight?.id) {
        if (robberFlight != null) {
            robberFlightProgress.snapTo(0f)
            robberFlightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = robberFlight.durationMs.coerceAtLeast(120), easing = LinearEasing)
            )
        } else {
            robberFlightProgress.snapTo(0f)
        }
    }

    // Native 60/120 FPS vsynced Pirate flight Animatable
    val pirateFlightProgress = remember { Animatable(0f) }
    LaunchedEffect(pirateFlight?.id) {
        if (pirateFlight != null) {
            pirateFlightProgress.snapTo(0f)
            pirateFlightProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = pirateFlight.durationMs.coerceAtLeast(120), easing = LinearEasing)
            )
        } else {
            pirateFlightProgress.snapTo(0f)
        }
    }

    // Native 60/120 FPS smooth expanding landing shockwave Animatable
    val shockwaveProgress = remember { Animatable(0f) }
    LaunchedEffect(robberShockwave?.id) {
        if (robberShockwave != null) {
            shockwaveProgress.snapTo(0f)
            shockwaveProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = robberShockwave.durationMs.coerceAtLeast(180), easing = FastOutSlowInEasing)
            )
        } else {
            shockwaveProgress.snapTo(0f)
        }
    }

    // Smooth vsync clock driven ONLY while a physical tabletop piece drop/glide/flip is active
    var animClockMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(pieceAnims) {
        if (pieceAnims.isEmpty()) return@LaunchedEffect
        val endMs = pieceAnims.maxOf { it.createdAtMs + it.durationMs + 60L }
        while (System.currentTimeMillis() < endMs) {
            withFrameMillis {
                animClockMs = System.currentTimeMillis()
            }
        }
        animClockMs = System.currentTimeMillis()
    }

    val bMinX = board.minX
    val bMinY = board.minY
    val bWUnits = (board.maxX - board.minX).coerceAtLeast(1f)
    val bHUnits = (board.maxY - board.minY).coerceAtLeast(1f)

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val baseScale = min(size.width / bWUnits, size.height / bHUnits)
        val totalScale = baseScale * zoomScale
        val boardW = bWUnits * totalScale
        val boardH = bHUnits * totalScale
        val originX = (size.width - boardW) / 2f + panOffset.x + shakeOffsetPx.x
        val originY = (size.height - boardH) / 2f + panOffset.y + shakeOffsetPx.y

        clipRect {
            withTransform({
                translate(left = originX, top = originY)
                scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset.Zero)
                translate(left = -bMinX, top = -bMinY)
            }) {
            val pulseProgress = pulseState?.value ?: 0f
            val nowMs = animClockMs

            // 0. Robber & Pirate red hazard hex overlays (drawn here so moving them never rebuilds static terrain cache)
            val hazardHexIds = if (board.expansionMode.hasSeafarers && pirateHex != null) {
                listOf(robberHex, pirateHex)
            } else {
                listOf(robberHex)
            }
            hazardHexIds.forEach { hid ->
                val hex = board.hexes.getOrNull(hid)
                if (hex != null && !hex.isFog && hex.corners.size >= 3) {
                    val hPath = Path().apply {
                        moveTo(hex.corners[0].x, hex.corners[0].y)
                        for (i in 1 until hex.corners.size) {
                            lineTo(hex.corners[i].x, hex.corners[i].y)
                        }
                        close()
                    }
                    drawPath(path = hPath, color = Color(0xFFE11D48).copy(alpha = 0.24f))
                    drawPath(path = hPath, color = Color(0xFFFB7185), style = Stroke(width = 3.5f))
                }
            }

            fun activeAnimForEdge(eid: Int, vararg kinds: BoardPieceAnimKind): Pair<BoardPieceAnim, Float>? {
                val found = pieceAnims.lastOrNull { it.edgeId == eid && it.kind in kinds } ?: return null
                val elapsed = (nowMs - found.createdAtMs).coerceAtLeast(0L)
                if (elapsed >= found.durationMs) return null
                return found to (elapsed.toFloat() / found.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
            }
            fun activeAnimForVertex(vid: Int, vararg kinds: BoardPieceAnimKind): Pair<BoardPieceAnim, Float>? {
                val found = pieceAnims.lastOrNull { it.vertexId == vid && it.kind in kinds } ?: return null
                val elapsed = (nowMs - found.createdAtMs).coerceAtLeast(0L)
                if (elapsed >= found.durationMs) return null
                return found to (elapsed.toFloat() / found.durationMs.coerceAtLeast(1)).coerceIn(0f, 1f)
            }
            fun dropPhysics(t: Float): Pair<Float, Float> {
                return if (t < 0.72f) {
                    val u = t / 0.72f
                    val easeIn = u * u
                    val lift = (1f - easeIn) * 13f
                    val sc = 1f + (1f - easeIn) * 0.14f
                    lift to sc
                } else {
                    val u = (t - 0.72f) / 0.28f
                    val bounce = sin(u * PI).toFloat()
                    val lift = bounce * 2.2f
                    val sc = 1f + bounce * 0.03f
                    lift to sc
                }
            }

            // 1. Tactile Wooden Road Dowels (with physical drop-and-settle animation)
            roads.forEach { (eid, pid) ->
                val e = board.edges[eid]
                val v1 = board.vertices[e.v1]
                val v2 = board.vertices[e.v2]
                val pal = players.paletteFor(pid)
                val isWhiteToken = players.getOrNull(pid)?.tokenColor == TokenColor.WHITE
                val roadAnim = activeAnimForEdge(eid, BoardPieceAnimKind.ROAD_DROP)
                val (lift, _) = if (roadAnim != null) dropPhysics(roadAnim.second) else (0f to 1f)
                val shadowSpread = 1f + lift * 0.04f
                val shadowAlpha = (0.58f - lift * 0.018f).coerceIn(0.24f, 0.62f)
                val shadowShiftX = 1.8f + lift * 0.35f
                val shadowShiftY = 3.4f + lift * 0.55f

                drawLine(
                    color = Color.Black.copy(alpha = shadowAlpha),
                    start = Offset(v1.x + shadowShiftX, v1.y + shadowShiftY),
                    end = Offset(v2.x + shadowShiftX, v2.y + shadowShiftY),
                    strokeWidth = 13.5f * shadowSpread,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = pal.outline,
                    start = Offset(v1.x, v1.y - lift),
                    end = Offset(v2.x, v2.y - lift),
                    strokeWidth = 12.6f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = pal.dark,
                    start = Offset(v1.x, v1.y - lift),
                    end = Offset(v2.x, v2.y - lift),
                    strokeWidth = 9.8f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = pal.color,
                    start = Offset(v1.x, v1.y - 0.3f - lift),
                    end = Offset(v2.x, v2.y - 0.3f - lift),
                    strokeWidth = 7.4f,
                    cap = StrokeCap.Round
                )
                val dx = v2.x - v1.x
                val dy = v2.y - v1.y
                val segLen = hypot(dx, dy).let { if (it == 0f) 1f else it }
                val nx = -dy / segLen * 3.4f
                val ny = dx / segLen * 3.4f
                listOf(0.32f, 0.68f).forEach { frac ->
                    val px = v1.x + dx * frac
                    val py = v1.y + dy * frac - lift
                    drawLine(
                        color = Color(0xFF0E0A08).copy(alpha = 0.40f),
                        start = Offset(px - nx, py - ny),
                        end = Offset(px + nx, py + ny),
                        strokeWidth = 1.4f,
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = Color.White.copy(alpha = if (isWhiteToken) 0.95f else 0.72f),
                    start = Offset(v1.x, v1.y - 1.7f - lift),
                    end = Offset(v2.x, v2.y - 1.7f - lift),
                    strokeWidth = 1.9f,
                    cap = StrokeCap.Round
                )
                if (eid in damagedRoads) {
                    val mx = (v1.x + v2.x) / 2f
                    val my = (v1.y + v2.y) / 2f - lift
                    val crack = Path().apply {
                        moveTo(mx - nx * 1.9f - dx * 0.14f, my - ny * 1.9f - dy * 0.14f)
                        lineTo(mx + nx * 1.3f - dx * 0.04f, my + ny * 1.3f - dy * 0.04f)
                        lineTo(mx - nx * 1.4f + dx * 0.05f, my - ny * 1.4f + dy * 0.05f)
                        lineTo(mx + nx * 1.8f + dx * 0.14f, my + ny * 1.8f + dy * 0.14f)
                    }
                    drawCircle(
                        color = Color(0xFF450A0A).copy(alpha = 0.88f),
                        radius = 7.5f,
                        center = Offset(mx, my)
                    )
                    drawCircle(
                        color = Color(0xFFF97316),
                        radius = 7.5f,
                        center = Offset(mx, my),
                        style = Stroke(width = 1.6f)
                    )
                    drawPath(
                        path = crack,
                        color = Color(0xFFFEF08A),
                        style = Stroke(width = 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }

            // 2. Seafarers Wooden Ships (with drop-and-settle & smooth sea-lane glide)
            ships.forEach { (eid, ship) ->
                val e = board.edges.getOrNull(eid) ?: return@forEach
                val v1 = board.vertices[e.v1]
                val v2 = board.vertices[e.v2]
                val shipAnim = activeAnimForEdge(eid, BoardPieceAnimKind.SHIP_DROP, BoardPieceAnimKind.SHIP_GLIDE)
                if (shipAnim != null && shipAnim.first.kind == BoardPieceAnimKind.SHIP_GLIDE && shipAnim.first.fromEdgeId != null) {
                    val srcEdge = board.edges.getOrNull(shipAnim.first.fromEdgeId!!)
                    if (srcEdge != null) {
                        val sv1 = board.vertices[srcEdge.v1]
                        val sv2 = board.vertices[srcEdge.v2]
                        val smx = (sv1.x + sv2.x) / 2f
                        val smy = (sv1.y + sv2.y) / 2f
                        val dmx = (v1.x + v2.x) / 2f
                        val dmy = (v1.y + v2.y) / 2f
                        val t = shipAnim.second
                        val ease = 1f - (1f - t).pow(3)
                        val curX = smx + (dmx - smx) * ease
                        val curY = smy + (dmy - smy) * ease
                        val lift = sin(t * PI).toFloat() * 4.5f
                        drawLine(
                            color = Color(0xFFBAE6FD).copy(alpha = 0.45f * (1f - t)),
                            start = Offset(smx, smy + 4f),
                            end = Offset(curX, curY + 4f),
                            strokeWidth = 5f,
                            cap = StrokeCap.Round
                        )
                        drawShipPiece(
                            x1 = curX - (v2.x - v1.x) / 2f,
                            y1 = curY - (v2.y - v1.y) / 2f,
                            x2 = curX + (v2.x - v1.x) / 2f,
                            y2 = curY + (v2.y - v1.y) / 2f,
                            pal = players.paletteFor(ship.owner),
                            lift = lift
                        )
                    } else {
                        drawShipPiece(v1.x, v1.y, v2.x, v2.y, players.paletteFor(ship.owner))
                    }
                } else {
                    val (lift, _) = if (shipAnim != null) dropPhysics(shipAnim.second) else (0f to 1f)
                    drawShipPiece(v1.x, v1.y, v2.x, v2.y, players.paletteFor(ship.owner), lift = lift)
                }
            }

            // 3. City Walls + Buildings + Metropolises + Knights
            cityWalls.forEach { vid ->
                val owner = buildings[vid]?.owner ?: return@forEach
                val v = board.vertices.getOrNull(vid) ?: return@forEach
                val wallAnim = activeAnimForVertex(vid, BoardPieceAnimKind.CITY_WALL_DROP)
                val (lift, scale) = if (wallAnim != null) dropPhysics(wallAnim.second) else (0f to 1f)
                drawCityWallRing(v.x, v.y, players.paletteFor(owner), lift = lift, scale = scale)
            }

            buildings.forEach { (vid, b) ->
                val v = board.vertices[vid]
                val bAnim = activeAnimForVertex(vid, BoardPieceAnimKind.SETTLEMENT_DROP, BoardPieceAnimKind.CITY_DROP)
                val (lift, scale) = if (bAnim != null) dropPhysics(bAnim.second) else (0f to 1f)
                drawBuildingPiece(v.x, v.y, b, players.paletteFor(b.owner), lift = lift, scale = scale)
            }

            metropolises.forEach { (track, claim) ->
                val v = board.vertices.getOrNull(claim.vertexId) ?: return@forEach
                drawMetropolisSpire(v.x, v.y, track)
            }

            knights.forEach { (vid, knight) ->
                val v = board.vertices.getOrNull(vid) ?: return@forEach
                if (vid == highlightedKnightVertex) {
                    val beaconPulse = pulseProgress
                    val outerRadius = 22f + beaconPulse * 11f
                    val innerRadius = 17f + beaconPulse * 2.5f
                    drawCircle(
                        color = Color(0xFFFBBF24).copy(alpha = 0.24f - beaconPulse * 0.14f),
                        radius = outerRadius + 5f,
                        center = Offset(v.x, v.y)
                    )
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.92f - beaconPulse * 0.35f),
                        radius = outerRadius,
                        center = Offset(v.x, v.y),
                        style = Stroke(width = 3.2f)
                    )
                    drawCircle(
                        color = Color(0xFF38BDF8).copy(alpha = 0.88f),
                        radius = innerRadius,
                        center = Offset(v.x, v.y),
                        style = Stroke(width = 2.4f)
                    )
                }
                val kAnim = activeAnimForVertex(vid, BoardPieceAnimKind.KNIGHT_DROP, BoardPieceAnimKind.KNIGHT_FLIP)
                val kPal = players.paletteFor(knight.owner)
                if (kAnim != null && kAnim.first.kind == BoardPieceAnimKind.KNIGHT_FLIP) {
                    val t = kAnim.second
                    val flipCos = kotlin.math.abs(cos(t * PI).toFloat()).coerceAtLeast(0.10f)
                    val flipLift = sin(t * PI).toFloat() * 7.5f
                    drawKnightPiece(v.x, v.y, knight, kPal, labelPaint, lift = flipLift, flipScaleX = flipCos)
                } else {
                    val (lift, scale) = if (kAnim != null) dropPhysics(kAnim.second) else (0f to 1f)
                    drawKnightPiece(v.x, v.y, knight, kPal, labelPaint, lift = lift, scale = scale)
                }
            }

            // 4. Grounded 60/120 FPS Pawn Movement for Robber, Pirate & Merchant Figurines
            if (!robberInFlight) {
                val rh = board.hexes.getOrNull(robberHex)
                if (rh != null) {
                    val rx = if (rh.number != null) rh.cx + 22f else rh.cx
                    val ry = if (rh.number != null) rh.cy - 18f else rh.cy - 2f
                    drawRobberFigurine(rx, ry, 0.96f)
                }
            } else if (robberFlight != null) {
                val t = robberFlightProgress.value.coerceIn(0f, 1f)
                val e = if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f).pow(2) / 2f
                val groundX = robberFlight.fromX + (robberFlight.toX - robberFlight.fromX) * e
                val groundY = robberFlight.fromY + (robberFlight.toY - robberFlight.fromY) * e
                val arc = sin(t * PI).toFloat() * 44f
                val sc = 0.96f + sin(t * PI).toFloat() * 0.24f
                drawOval(
                    color = Color.Black.copy(alpha = (0.42f - (arc / 44f) * 0.20f).coerceIn(0.16f, 0.45f)),
                    topLeft = Offset(groundX - 14f + arc * 0.16f, groundY + 9f + arc * 0.12f),
                    size = Size(28f + arc * 0.22f, 10f + arc * 0.08f)
                )
                drawRobberFigurine(groundX, groundY - arc, sc, drawBaseShadow = false)
            }

            if (!pirateInFlight && pirateHex != null) {
                val ph = board.hexes.getOrNull(pirateHex)
                if (ph != null) {
                    drawPirateFigurine(ph.cx, ph.cy, 0.98f)
                }
            } else if (pirateFlight != null) {
                val t = pirateFlightProgress.value.coerceIn(0f, 1f)
                val e = if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f).pow(2) / 2f
                val groundX = pirateFlight.fromX + (pirateFlight.toX - pirateFlight.fromX) * e
                val groundY = pirateFlight.fromY + (pirateFlight.toY - pirateFlight.fromY) * e
                val arc = sin(t * PI).toFloat() * 40f
                val sc = 0.98f + sin(t * PI).toFloat() * 0.22f
                drawOval(
                    color = Color.Black.copy(alpha = (0.40f - (arc / 40f) * 0.18f).coerceIn(0.16f, 0.44f)),
                    topLeft = Offset(groundX - 15f + arc * 0.15f, groundY + 7f + arc * 0.12f),
                    size = Size(30f + arc * 0.22f, 10f + arc * 0.08f)
                )
                drawPirateFigurine(groundX, groundY - arc, sc, drawBaseShadow = false)
            }

            if (merchant != null) {
                val mh = board.hexes.getOrNull(merchant.hexId)
                if (mh != null) {
                    drawMerchantFigurine(mh.cx - 24f, mh.cy - 18f, players.paletteFor(merchant.ownerId))
                }
            }

            // 5. Interactive Pulsing Placement Targets
            val pulseScale = 1f + pulseProgress * 0.22f
            val pulseAlpha = 0.92f - pulseProgress * 0.37f

            when (uiMode) {
                UiMode.SETUP_SETTLEMENT,
                UiMode.BUILD_SETTLEMENT,
                UiMode.PLACE_KNIGHT,
                UiMode.MOVE_KNIGHT_DEST,
                UiMode.BUILD_CITY_WALL,
                UiMode.INTRIGUE_REMOVE_KNIGHT,
                UiMode.DESERTER_PICK_KNIGHT -> {
                    val ringCol = when (uiMode) {
                        UiMode.PLACE_KNIGHT, UiMode.MOVE_KNIGHT_DEST -> Color(0xFF38BDF8)
                        UiMode.BUILD_CITY_WALL -> Color(0xFF34D399)
                        UiMode.INTRIGUE_REMOVE_KNIGHT, UiMode.DESERTER_PICK_KNIGHT -> Color(0xFFFB7185)
                        else -> Color(0xFFFEF08A)
                    }
                    val fillCol = ringCol.copy(alpha = 0.32f * pulseAlpha)
                    validVertices.forEach { vid ->
                        val v = board.vertices[vid]
                        drawCircle(color = fillCol, radius = 16f * pulseScale, center = Offset(v.x, v.y))
                        drawCircle(
                            color = ringCol.copy(alpha = pulseAlpha),
                            radius = 16f * pulseScale,
                            center = Offset(v.x, v.y),
                            style = Stroke(width = 3f)
                        )
                        drawCircle(color = ringCol, radius = 5.5f, center = Offset(v.x, v.y))
                    }
                }
                UiMode.SETUP_ROAD,
                UiMode.BUILD_ROAD,
                UiMode.FREE_ROAD,
                UiMode.BUILD_SHIP,
                UiMode.FREE_SHIP_FISH,
                UiMode.MOVE_SHIP_SELECT,
                UiMode.MOVE_SHIP_DEST,
                UiMode.DIPLOMAT_REMOVE_ROAD,
                UiMode.EARTHQUAKE_DAMAGE_ROAD,
                UiMode.REPAIR_DAMAGED_ROAD -> {
                    val isRemoveHighlight = uiMode == UiMode.DIPLOMAT_REMOVE_ROAD || uiMode == UiMode.EARTHQUAKE_DAMAGE_ROAD
                    val isRepairHighlight = uiMode == UiMode.REPAIR_DAMAGED_ROAD
                    val edgeCol = when {
                        isRemoveHighlight -> Color(0xFFFB7185)
                        isRepairHighlight -> Color(0xFF34D399)
                        isRouteShipHighlight -> Color(0xFF38BDF8)
                        else -> Color(0xFFFDE047)
                    }
                    val dotCol = when {
                        isRemoveHighlight -> Color(0xFFE11D48)
                        isRepairHighlight -> Color(0xFF10B981)
                        isRouteShipHighlight -> Color(0xFF0EA5E9)
                        else -> Color(0xFFFBBF24)
                    }
                    validEdges.forEach { eid ->
                        val e = board.edges[eid]
                        val v1 = board.vertices[e.v1]
                        val v2 = board.vertices[e.v2]
                        val mx = (v1.x + v2.x) / 2f
                        val my = (v1.y + v2.y) / 2f
                        drawLine(
                            color = edgeCol.copy(alpha = 0.58f * pulseAlpha),
                            start = Offset(v1.x, v1.y),
                            end = Offset(v2.x, v2.y),
                            strokeWidth = 11f,
                            cap = StrokeCap.Round
                        )
                        drawCircle(color = dotCol, radius = 8f * pulseScale, center = Offset(mx, my))
                        drawCircle(
                            color = Color.White,
                            radius = 8f * pulseScale,
                            center = Offset(mx, my),
                            style = Stroke(width = 2f)
                        )
                    }
                }
                UiMode.BUILD_CITY -> {
                    validVertices.forEach { vid ->
                        val v = board.vertices[vid]
                        drawCircle(
                            color = Color(0xFFCC7147).copy(alpha = 0.38f * pulseAlpha),
                            radius = 18f * pulseScale,
                            center = Offset(v.x, v.y)
                        )
                        drawCircle(
                            color = Color(0xFFFAD8C4).copy(alpha = pulseAlpha),
                            radius = 18f * pulseScale,
                            center = Offset(v.x, v.y),
                            style = Stroke(width = 3.2f)
                        )
                        drawCircle(
                            color = Color(0xFFCC7147).copy(alpha = pulseAlpha),
                            radius = 12.5f * pulseScale,
                            center = Offset(v.x, v.y),
                            style = Stroke(width = 1.6f)
                        )
                    }
                }
                UiMode.MOVE_ROBBER,
                UiMode.MOVE_ROBBER_OR_PIRATE,
                UiMode.PLACE_MERCHANT,
                UiMode.INVENTOR_PICK_HEX_1,
                UiMode.INVENTOR_PICK_HEX_2 -> {
                    validHexes.forEach { hid ->
                        val h = board.hexes[hid]
                        val hexRingColor = when {
                            uiMode == UiMode.PLACE_MERCHANT -> Color(0xFFFBBF24)
                            uiMode == UiMode.INVENTOR_PICK_HEX_1 || uiMode == UiMode.INVENTOR_PICK_HEX_2 -> Color(0xFF34D399)
                            h.terrain == TerrainType.SEA -> Color(0xFF38BDF8)
                            else -> Color(0xFFFDA4AF)
                        }
                        drawCircle(
                            color = hexRingColor.copy(alpha = 0.28f * pulseAlpha),
                            radius = 26f * pulseScale,
                            center = Offset(h.cx, h.cy)
                        )
                        drawCircle(
                            color = hexRingColor.copy(alpha = pulseAlpha),
                            radius = 26f * pulseScale,
                            center = Offset(h.cx, h.cy),
                            style = Stroke(width = 3f)
                        )
                    }
                }
                UiMode.IDLE -> {}
            }

            // 6. Dedicated Tabletop FX Layer (Warm producing hex rim & blocked ring)
            if (rolledHighlight != null) {
                rolledHighlight.hexIds.forEach { hid ->
                    val h = board.hexes[hid]
                    val isBlocked = rolledHighlight.blockedHexIds.contains(hid)
                    val hexPath = buildPolygonPath(h.corners)
                    val tintColor = if (isBlocked) Color(0xFF881337) else Color(0xFFEAB308)
                    val strokeColor = if (isBlocked) Color(0xFFFDA4AF) else Color(0xFFFDE68A)

                    drawPath(
                        path = hexPath,
                        color = tintColor.copy(alpha = 0.10f + 0.10f * pulseProgress)
                    )
                    drawPath(
                        path = hexPath,
                        color = strokeColor.copy(alpha = 0.72f + 0.22f * pulseProgress),
                        style = Stroke(width = 3.2f + 1.4f * pulseProgress)
                    )
                    if (!isBlocked && h.number != null) {
                        // Subtle warm beacon ring around the producing number chit
                        drawCircle(
                            color = Color(0xFFFDE68A).copy(alpha = 0.35f + 0.35f * pulseProgress),
                            radius = 18.5f + 3f * pulseProgress,
                            center = Offset(h.cx, h.cy),
                            style = Stroke(width = 2.4f)
                        )
                    }
                    if (isBlocked) {
                        drawBlockedBadge(h.cx, h.cy - 33f, "BLOCKED", labelPaint)
                    }
                }

                rolledHighlight.buildingVertexIds.forEach { vid ->
                    val v = board.vertices[vid]
                    val b = buildings[vid] ?: return@forEach
                    val pal = players.paletteFor(b.owner)
                    drawCircle(
                        color = pal.color.copy(alpha = 0.22f),
                        radius = 15.5f + 3f * pulseProgress,
                        center = Offset(v.x, v.y)
                    )
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                        radius = 15.5f + 3f * pulseProgress,
                        center = Offset(v.x, v.y),
                        style = Stroke(width = 2.0f)
                    )
                }
            }

            if (robberShockwave != null) {
                val sw = shockwaveProgress.value.coerceIn(0f, 1f)
                val ringAlpha = (1f - sw).coerceIn(0f, 1f)
                val settleR = 18f + sw * 28f
                drawCircle(
                    color = Color(0xFF1C1410).copy(alpha = 0.30f * ringAlpha),
                    radius = settleR + 4f,
                    center = Offset(robberShockwave.cx, robberShockwave.cy)
                )
                drawCircle(
                    color = Color(0xFF9F1239).copy(alpha = 0.82f * ringAlpha),
                    radius = settleR,
                    center = Offset(robberShockwave.cx, robberShockwave.cy),
                    style = Stroke(width = 3.0f - 1.2f * sw)
                )
                drawBlockedBadge(robberShockwave.cx, robberShockwave.cy - 33f, "BLOCKED", labelPaint)
            }

            // 7. Longest Road Celebration Path Illumination
            if (highlightedRoadEdges.isNotEmpty()) {
                val roadVertices = mutableSetOf<Int>()
                highlightedRoadEdges.forEach { eid ->
                    val e = board.edges.getOrNull(eid) ?: return@forEach
                    val v1 = board.vertices[e.v1]
                    val v2 = board.vertices[e.v2]
                    roadVertices.add(e.v1)
                    roadVertices.add(e.v2)
                    val pid = roads[eid]
                    val playerColor = if (pid != null) players.paletteFor(pid).color else Color(0xFFFACC15)

                    drawLine(
                        color = Color(0xFFFACC15).copy(alpha = 0.45f + 0.35f * pulseProgress),
                        start = Offset(v1.x, v1.y),
                        end = Offset(v2.x, v2.y),
                        strokeWidth = 17f + 5f * pulseProgress,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = playerColor,
                        start = Offset(v1.x, v1.y),
                        end = Offset(v2.x, v2.y),
                        strokeWidth = 9.5f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color(0xFFFEF08A),
                        start = Offset(v1.x, v1.y),
                        end = Offset(v2.x, v2.y),
                        strokeWidth = 3.5f + 1.5f * pulseProgress,
                        cap = StrokeCap.Round
                    )
                }

                roadVertices.forEach { vid ->
                    val v = board.vertices[vid]
                    drawCircle(
                        color = Color(0xFFFACC15).copy(alpha = 0.35f + 0.3f * pulseProgress),
                        radius = 10f + 4f * pulseProgress,
                        center = Offset(v.x, v.y)
                    )
                    drawCircle(
                        color = Color(0xFFFEF9C3),
                        radius = 4.5f + 1.5f * pulseProgress,
                        center = Offset(v.x, v.y)
                    )
                }
            }

            // 8. Largest Army Celebration Chivalric Stronghold Aura
            if (highlightedArmyOwner != null) {
                val pal = players.paletteFor(highlightedArmyOwner)
                buildings.forEach { (vid, b) ->
                    if (b.owner == highlightedArmyOwner) {
                        val v = board.vertices[vid]
                        val rOuter = 20f + 12f * pulseProgress
                        val rInner = 15f + 6f * pulseProgress
                        drawCircle(
                            color = pal.color.copy(alpha = 0.28f * (1.2f - pulseProgress)),
                            radius = rOuter,
                            center = Offset(v.x, v.y)
                        )
                        drawCircle(
                            color = Color(0xFFFACC15).copy(alpha = 0.9f - 0.3f * pulseProgress),
                            radius = rOuter,
                            center = Offset(v.x, v.y),
                            style = Stroke(width = 3f)
                        )
                        drawCircle(
                            color = Color(0xFFFEF08A),
                            radius = rInner,
                            center = Offset(v.x, v.y),
                            style = Stroke(
                                width = 2.2f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), pulseProgress * 12f)
                            )
                        )
                        drawBlockedBadge(v.x, v.y - 25f, "ARMY +2", labelPaint)
                    }
                }
            }
            }
        }
    }
}

private fun buildPolygonPath(points: List<PointF2D>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points[0].x, points[0].y)
    for (i in 1 until points.size) {
        path.lineTo(points[i].x, points[i].y)
    }
    path.close()
    return path
}

private fun expandCoastPolygon(points: List<PointF2D>, offset: Float): Path {
    val expanded = points.map { p ->
        val dx = p.x - CX
        val dy = p.y - CY
        val len = hypot(dx, dy).let { if (it == 0f) 1f else it }
        PointF2D(
            x = p.x + (dx / len) * offset,
            y = p.y + (dy / len) * offset
        )
    }
    return buildPolygonPath(expanded)
}

private fun DrawScope.drawAncientCartographyAndRealmBorder(
    board: GameBoard,
    labelPaint: Paint,
    drawShorelines: Boolean = true
) {
    val oceanChartLine = Color(0xFF5A94CC)
    val copperTrim = Color(0xFFCC7147)
    val copperBright = Color(0xFFE3946E)
    val copperDeep = Color(0xFF8C4627)

    // 1. Subtle radiating nautical rhumb / meridian lines across the deep dark ocean
    for (i in 0 until 12) {
        val ang = Math.toRadians(i * 30.0)
        val cosA = cos(ang).toFloat()
        val sinA = sin(ang).toFloat()
        drawLine(
            color = oceanChartLine.copy(alpha = 0.12f),
            start = Offset(CX + cosA * 185f, CY + sinA * 185f),
            end = Offset(CX + cosA * 460f, CY + sinA * 460f),
            strokeWidth = 1f
        )
    }

    // Concentric nautical chart survey rings
    drawCircle(
        color = oceanChartLine.copy(alpha = 0.16f),
        radius = 278f,
        center = Offset(CX, CY),
        style = Stroke(
            width = 1.1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
        )
    )
    drawCircle(
        color = oceanChartLine.copy(alpha = 0.13f),
        radius = 318f,
        center = Offset(CX, CY),
        style = Stroke(width = 1.2f)
    )

    // Outer hammered copper nautical border & stepped corner brackets
    val pad = 5f
    val leftX = board.minX + pad
    val topY = board.minY + pad
    val rightX = board.maxX - pad
    val botY = board.maxY - pad
    drawRect(
        color = copperTrim.copy(alpha = 0.36f),
        topLeft = Offset(leftX, topY),
        size = Size((rightX - leftX).coerceAtLeast(10f), (botY - topY).coerceAtLeast(10f)),
        style = Stroke(width = 1.5f)
    )
    drawRect(
        color = copperBright.copy(alpha = 0.22f),
        topLeft = Offset(leftX + 4f, topY + 4f),
        size = Size((rightX - leftX - 8f).coerceAtLeast(10f), (botY - topY - 8f).coerceAtLeast(10f)),
        style = Stroke(width = 0.8f)
    )
    val corners = listOf(
        Triple(leftX, topY, 1f to 1f),
        Triple(rightX, topY, -1f to 1f),
        Triple(leftX, botY, 1f to -1f),
        Triple(rightX, botY, -1f to -1f)
    )
    corners.forEach { (cx0, cy0, dir) ->
        val (dx, dy) = dir
        val bracket = Path().apply {
            moveTo(cx0, cy0 + dy * 20f)
            lineTo(cx0, cy0)
            lineTo(cx0 + dx * 20f, cy0)
            moveTo(cx0 + dx * 4f, cy0 + dy * 13f)
            lineTo(cx0 + dx * 4f, cy0 + dy * 4f)
            lineTo(cx0 + dx * 13f, cy0 + dy * 4f)
        }
        drawPath(
            path = bracket,
            color = copperBright.copy(alpha = 0.62f),
            style = Stroke(width = 2.0f, cap = StrokeCap.Square)
        )
    }

    // Subtle deep-sea ocean wave crests in the outer water margins
    val waveSpots = listOf(
        102f to 112f, 646f to 122f, 650f to 575f,
        174f to 632f, 588f to 68f, 92f to 360f, 668f to 350f
    )
    waveSpots.forEach { (wx, wy) ->
        val wavePath = Path().apply {
            moveTo(wx - 24f, wy + 2f)
            quadraticTo(wx - 12f, wy - 5f, wx, wy + 2f)
            quadraticTo(wx + 12f, wy - 5f, wx + 24f, wy + 2f)
        }
        drawPath(
            path = wavePath,
            color = oceanChartLine.copy(alpha = 0.28f),
            style = Stroke(width = 1.4f, cap = StrokeCap.Round)
        )
        val waveSub = Path().apply {
            moveTo(wx - 15f, wy + 8f)
            quadraticTo(wx - 4f, wy + 3f, wx + 6f, wy + 8f)
            quadraticTo(wx + 14f, wy + 4f, wx + 20f, wy + 8f)
        }
        drawPath(
            path = waveSub,
            color = oceanChartLine.copy(alpha = 0.18f),
            style = Stroke(width = 1.1f, cap = StrokeCap.Round)
        )
    }

    // Hammered Copper Nautical Compass Rose in bottom-left ocean margin
    val cx = 78f
    val cy = 614f
    drawCircle(
        color = Color(0xFF040D1C).copy(alpha = 0.62f),
        radius = 31f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = copperTrim.copy(alpha = 0.85f),
        radius = 29f,
        center = Offset(cx, cy),
        style = Stroke(width = 2f)
    )
    drawCircle(
        color = oceanChartLine.copy(alpha = 0.45f),
        radius = 23f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.1f)
    )
    for (t in 0 until 12) {
        val ang = Math.toRadians(t * 30.0)
        val cA = cos(ang).toFloat()
        val sA = sin(ang).toFloat()
        drawLine(
            color = copperBright.copy(alpha = 0.52f),
            start = Offset(cx + cA * 23f, cy + sA * 23f),
            end = Offset(cx + cA * 29f, cy + sA * 29f),
            strokeWidth = 1.2f
        )
    }
    // Minor diagonal compass rays
    val diagStar = Path().apply {
        val d = 19f
        val inner = 5f
        moveTo(cx - d * 0.7f, cy - d * 0.7f)
        lineTo(cx, cy - inner)
        lineTo(cx + d * 0.7f, cy - d * 0.7f)
        lineTo(cx + inner, cy)
        lineTo(cx + d * 0.7f, cy + d * 0.7f)
        lineTo(cx, cy + inner)
        lineTo(cx - d * 0.7f, cy + d * 0.7f)
        lineTo(cx - inner, cy)
        close()
    }
    drawPath(diagStar, color = copperDeep.copy(alpha = 0.65f))
    // Cardinal copper compass star
    val star = Path().apply {
        moveTo(cx, cy - 33f)
        lineTo(cx + 6.2f, cy - 6.2f)
        lineTo(cx + 33f, cy)
        lineTo(cx + 6.2f, cy + 6.2f)
        lineTo(cx, cy + 33f)
        lineTo(cx - 6.2f, cy + 6.2f)
        lineTo(cx - 33f, cy)
        lineTo(cx - 6.2f, cy - 6.2f)
        close()
    }
    drawPath(star, color = copperTrim.copy(alpha = 0.88f))
    val northHalf = Path().apply {
        moveTo(cx, cy - 33f)
        lineTo(cx + 6.2f, cy - 6.2f)
        lineTo(cx, cy)
        close()
    }
    drawPath(northHalf, color = Color(0xFFF4C4AB).copy(alpha = 0.96f))
    drawCircle(
        color = Color(0xFF0A1D37),
        radius = 3.5f,
        center = Offset(cx, cy)
    )
    drawContext.canvas.nativeCanvas.apply {
        labelPaint.color = android.graphics.Color.argb(235, 244, 196, 171)
        labelPaint.textSize = 11.5f
        drawText("N", cx, cy - 37f, labelPaint)
    }

    if (drawShorelines) {
        drawIslandCoastShorelines(board)
    }
}

private fun DrawScope.drawIslandCoastShorelines(board: GameBoard) {
    val copperTrim = Color(0xFFB56947)
    // Deep-Sea Coastal Bathymetry & Hammered Copper Island Shorelines
    val loopsToDraw = if (board.islandCoastLoops.isNotEmpty()) {
        board.islandCoastLoops
    } else if (board.coastLoop.isNotEmpty()) {
        listOf(board.coastLoop)
    } else emptyList()

    loopsToDraw.forEach { loop ->
        if (loop.size < 3) return@forEach
        val lcx = loop.map { it.x }.average().toFloat()
        val lcy = loop.map { it.y }.average().toFloat()
        fun expandLocal(offset: Float): Path {
            val pts = loop.map { p ->
                val dx = p.x - lcx
                val dy = p.y - lcy
                val len = hypot(dx, dy).let { if (it == 0f) 1f else it }
                PointF2D(p.x + (dx / len) * offset, p.y + (dy / len) * offset)
            }
            return buildPolygonPath(pts)
        }

        val contourPath = expandLocal(if (board.expansionMode.hasSeafarers) 14f else 36f)
        drawPath(contourPath, color = Color(0xFF184470).copy(alpha = 0.36f))
        drawPath(
            path = contourPath,
            color = Color(0xFF66A3D9).copy(alpha = 0.28f),
            style = Stroke(
                width = 1.4f,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )

        val plinthPath = expandLocal(if (board.expansionMode.hasSeafarers) 8f else 18f)
        drawPath(plinthPath, color = Color(0xFF1F5888).copy(alpha = 0.56f))
        drawPath(
            path = plinthPath,
            color = Color(0xFF8CC4EC).copy(alpha = 0.36f),
            style = Stroke(width = 1.7f, join = StrokeJoin.Round)
        )

        val stoneFramePath = expandLocal(if (board.expansionMode.hasSeafarers) 4.2f else 8f)
        drawPath(stoneFramePath, color = Color(0xFF1E1612))
        drawPath(
            path = stoneFramePath,
            color = copperTrim,
            style = Stroke(width = 2.6f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawHarbors(board: GameBoard, labelPaint: Paint) {
    val isSea = board.expansionMode.hasSeafarers
    val badgeScale = if (isSea) 0.88f else 1.0f
    board.harbors.forEach { hb ->
        val v1 = board.vertices[hb.v1]
        val v2 = board.vertices[hb.v2]
        // Carved stone/wood dock piers connecting the trade harbor to its 2 coastal corners
        listOf(v1, v2).forEach { v ->
            drawLine(
                color = Color(0xFF2B2118),
                start = Offset(hb.dx, hb.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 5.6f else 6.8f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFFC9B38C),
                start = Offset(hb.dx, hb.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 2.7f else 3.2f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 3f), 0f)
            )
        }

        withTransform({
            scale(scaleX = badgeScale, scaleY = badgeScale, pivot = Offset(hb.dx, hb.dy))
        }) {
            // Ancient Bronze-Rimmed Trade Harbor Seal Medallion
            drawCircle(
                color = Color(0xFF2B1D10).copy(alpha = 0.46f),
                radius = 22.5f,
                center = Offset(hb.dx + 1.2f, hb.dy + 3f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFCF6E6), Color(0xFFEBD9B3), Color(0xFFC3A675)),
                    center = Offset(hb.dx - 4f, hb.dy - 5f),
                    radius = 24f
                ),
                radius = 21.5f,
                center = Offset(hb.dx, hb.dy)
            )
            val sealRingColor = if (hb.type.resource != null) hb.type.badgeFill else Color(0xFFA85430)
            drawCircle(
                color = sealRingColor,
                radius = 21.5f,
                center = Offset(hb.dx, hb.dy),
                style = Stroke(width = 3.2f)
            )
            drawCircle(
                color = Color(0xFFCC7147).copy(alpha = 0.48f),
                radius = 18.2f,
                center = Offset(hb.dx, hb.dy),
                style = Stroke(width = 0.9f)
            )

            // Miniature Classical Columned Agora / Temple Pediment silhouette
            val roofColor = hb.type.resource?.fillColor ?: Color(0xFFB3322D)
            val pediment = Path().apply {
                moveTo(hb.dx, hb.dy - 17.5f)
                lineTo(hb.dx + 9.5f, hb.dy - 12f)
                lineTo(hb.dx - 9.5f, hb.dy - 12f)
                close()
            }
            drawPath(pediment, color = roofColor)
            drawPath(pediment, color = Color(0xFF2B1D10), style = Stroke(width = 0.9f, join = StrokeJoin.Round))
            drawRect(
                color = Color(0xFF5C4226),
                topLeft = Offset(hb.dx - 8.5f, hb.dy - 6.8f),
                size = Size(17f, 2f)
            )
            listOf(-5.6f, 0f, 5.6f).forEach { colX ->
                drawLine(
                    color = Color(0xFF4A351E),
                    start = Offset(hb.dx + colX, hb.dy - 11.8f),
                    end = Offset(hb.dx + colX, hb.dy - 6.8f),
                    strokeWidth = 2.1f,
                    cap = StrokeCap.Butt
                )
            }

            drawContext.canvas.nativeCanvas.apply {
                labelPaint.color = android.graphics.Color.rgb(32, 23, 15)
                labelPaint.textSize = 11f
                drawText(hb.type.ratioLabel, hb.dx, hb.dy + 4.5f, labelPaint)

                val subCol = if (hb.type.resource != null) {
                    android.graphics.Color.rgb(92, 48, 18)
                } else {
                    android.graphics.Color.rgb(166, 36, 32)
                }
                labelPaint.color = subCol
                labelPaint.textSize = if (hb.type.resource == null) 10.5f else 7.2f
                drawText(hb.type.subLabel, hb.dx, hb.dy + 14.8f, labelPaint)
            }
        }
    }
}

private fun DrawScope.drawFishingGrounds(
    board: GameBoard,
    numberPaint: Paint,
    labelPaint: Paint
) {
    if (board.fishingGrounds.isEmpty()) return
    val isSea = board.expansionMode.hasSeafarers
    val badgeScale = if (isSea) 0.88f else 1.0f
    board.fishingGrounds.forEach { fg ->
        val v1 = board.vertices.getOrNull(fg.v1) ?: return@forEach
        val v2 = board.vertices.getOrNull(fg.v2) ?: return@forEach

        // Weathered fishing-pier pilings anchoring the shoal to its 2 coastal vertices
        listOf(v1, v2).forEach { v ->
            drawLine(
                color = Color(0xFF102A33),
                start = Offset(fg.dx, fg.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 5.2f else 6.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF5EEAD4).copy(alpha = 0.72f),
                start = Offset(fg.dx, fg.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 2.2f else 2.6f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.5f, 3.5f), 0f)
            )
        }

        withTransform({
            scale(scaleX = badgeScale, scaleY = badgeScale, pivot = Offset(fg.dx, fg.dy))
        }) {
            // Soft shoal water ripple halo
            drawCircle(
                color = Color(0xFF0E7490).copy(alpha = 0.28f),
                radius = 25.5f,
                center = Offset(fg.dx, fg.dy)
            )
            drawCircle(
                color = Color(0xFF061B24).copy(alpha = 0.52f),
                radius = 21.8f,
                center = Offset(fg.dx + 1.1f, fg.dy + 2.8f)
            )
            // Sea-glass teal & parchment fishing medallion
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFECFEFF), Color(0xFFCFFAFE), Color(0xFF5FA8B8)),
                    center = Offset(fg.dx - 4f, fg.dy - 5f),
                    radius = 23f
                ),
                radius = 20.5f,
                center = Offset(fg.dx, fg.dy)
            )
            val isHot = fg.number == 6 || fg.number == 8
            drawCircle(
                color = if (isHot) Color(0xFFB91C1C) else Color(0xFF0F766E),
                radius = 20.5f,
                center = Offset(fg.dx, fg.dy),
                style = Stroke(width = 3.0f)
            )
            drawCircle(
                color = Color(0xFF14B8A6).copy(alpha = 0.45f),
                radius = 17.2f,
                center = Offset(fg.dx, fg.dy),
                style = Stroke(width = 0.9f)
            )

            // Miniature leaping fish silhouette above the roll number
            val fx = fg.dx
            val fy = fg.dy - 9.2f
            val fishBody = Path().apply {
                moveTo(fx - 8.5f, fy)
                quadraticTo(fx - 1.5f, fy - 5.2f, fx + 6.5f, fy)
                quadraticTo(fx - 1.5f, fy + 5.2f, fx - 8.5f, fy)
                close()
            }
            drawPath(fishBody, color = Color(0xFF0F766E))
            val fishTail = Path().apply {
                moveTo(fx + 5.6f, fy)
                lineTo(fx + 10.2f, fy - 4.0f)
                lineTo(fx + 10.2f, fy + 4.0f)
                close()
            }
            drawPath(fishTail, color = Color(0xFF0D9488))
            drawCircle(
                color = Color(0xFFECFEFF),
                radius = 1.1f,
                center = Offset(fx - 4.5f, fy - 0.8f)
            )

            drawContext.canvas.nativeCanvas.apply {
                numberPaint.color = if (isHot) {
                    android.graphics.Color.rgb(185, 28, 28)
                } else {
                    android.graphics.Color.rgb(15, 42, 52)
                }
                numberPaint.textSize = 14.5f
                drawText(fg.number.toString(), fg.dx, fg.dy + 9.2f, numberPaint)

                labelPaint.color = android.graphics.Color.rgb(15, 118, 110)
                labelPaint.textSize = 6.2f
                drawText("FISH", fg.dx, fg.dy + 16.0f, labelPaint)
            }
        }
    }
}

private fun DrawScope.drawPainterlyHex(
    hex: HexTile,
    isRobbed: Boolean,
    tokenLift: Float = 0f,
    numberPaint: Paint
) {
    val hexPath = buildPolygonPath(hex.corners)
    val cx = hex.cx
    val cy = hex.cy

    // Uncharted Fog Islands hex: misty cloud-veiled sea bank with vintage cartographic ? seal
    if (hex.isFog) {
        clipPath(hexPath) {
            drawPath(
                path = hexPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF475C75), Color(0xFF283A52), Color(0xFF172538)),
                    center = Offset(cx - 8f, cy - 10f),
                    radius = 64f
                )
            )
            // Soft drifting mist banks across the uncharted tile
            val mistPuffs = listOf(
                Triple(-22f, -14f, 18f),
                Triple(16f, -18f, 15f),
                Triple(-14f, 16f, 20f),
                Triple(20f, 12f, 17f),
                Triple(0f, 0f, 22f)
            )
            mistPuffs.forEach { (ox, oy, rad) ->
                drawCircle(
                    color = Color(0xFFCBD5E1).copy(alpha = 0.16f),
                    radius = rad,
                    center = Offset(cx + ox, cy + oy)
                )
            }
            // Subtle parchment-tinted uncharted compass emblem
            drawCircle(
                color = Color(0xFF0F1B2B).copy(alpha = 0.55f),
                radius = 16f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFFC2A06C).copy(alpha = 0.65f),
                radius = 16f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 3f), 0f))
            )
            drawContext.canvas.nativeCanvas.apply {
                numberPaint.color = android.graphics.Color.argb(225, 226, 211, 178)
                numberPaint.textSize = 20f
                drawText("?", cx, cy + 7f, numberPaint)
            }
        }
        drawPath(
            path = hexPath,
            color = Color(0xFF7B93B2).copy(alpha = 0.55f),
            style = Stroke(
                width = 1.6f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            )
        )
        return
    }

    // Soft directional tabletop shadow beneath land hex tiles so cardboard tiles feel seated on the table
    if (hex.terrain != TerrainType.SEA) {
        withTransform({ translate(left = 2.0f, top = 3.2f) }) {
            drawPath(path = hexPath, color = Color.Black.copy(alpha = 0.26f))
        }
    }

    // Earthy, softly desaturated tabletop Catan terrain palettes so bright player pieces pop cleanly
    val gradColors = when (hex.terrain) {
        TerrainType.FOREST -> listOf(Color(0xFF2B5C3B), Color(0xFF1E442A), Color(0xFF132C1B))
        TerrainType.HILLS -> listOf(Color(0xFFB36D4D), Color(0xFF8E4F36), Color(0xFF643423))
        TerrainType.PASTURE -> listOf(Color(0xFF7EA352), Color(0xFF5D7F38), Color(0xFF3F5924))
        TerrainType.FIELDS -> listOf(Color(0xFFCBB05A), Color(0xFFA98C3A), Color(0xFF7D6423))
        TerrainType.MOUNTAINS -> listOf(Color(0xFF5E6B78), Color(0xFF424D59), Color(0xFF2A313B))
        TerrainType.DESERT -> listOf(Color(0xFFD6C296), Color(0xFFB89E6F), Color(0xFF8F764C))
        TerrainType.GOLD -> listOf(Color(0xFFFACC15), Color(0xFFCA8A04), Color(0xFF854D0E))
        TerrainType.SEA -> listOf(Color(0xFF16416E), Color(0xFF0E2B4B), Color(0xFF091B32))
        TerrainType.LAKE -> listOf(Color(0xFF2FA4B8), Color(0xFF1D6E82), Color(0xFF114656))
    }

    clipPath(hexPath) {
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = gradColors,
                start = Offset(cx - 54f, cy - 54f),
                end = Offset(cx + 54f, cy + 54f)
            )
        )

        when (hex.terrain) {
            TerrainType.FOREST -> {
                val ridge = Path().apply {
                    moveTo(cx - 60f, cy + 12f)
                    quadraticTo(cx - 20f, cy - 20f, cx + 18f, cy + 6f)
                    quadraticTo(cx + 40f, cy + 20f, cx + 62f, cy + 2f)
                    lineTo(cx + 62f, cy + 60f)
                    lineTo(cx - 60f, cy + 60f)
                    close()
                }
                drawPath(ridge, color = Color(0xFF0D331B).copy(alpha = 0.65f))
                val trees = listOf(
                    Triple(-26f, -16f, 0.9f),
                    Triple(24f, -18f, 0.85f),
                    Triple(-34f, 8f, 1.05f),
                    Triple(30f, 6f, 1.0f),
                    Triple(-16f, 28f, 0.95f),
                    Triple(18f, 26f, 0.95f),
                    Triple(0f, -30f, 0.82f)
                )
                trees.forEach { (ox, oy, sc) ->
                    val x = cx + ox
                    val y = cy + oy
                    drawOval(
                        color = Color(0xFF061A0E).copy(alpha = 0.45f),
                        topLeft = Offset(x - 10f * sc, y + 12f * sc - 3.5f * sc),
                        size = Size(20f * sc, 7f * sc)
                    )
                    drawRect(
                        color = Color(0xFF5C3317),
                        topLeft = Offset(x - 2f * sc, y + 5f * sc),
                        size = Size(4f * sc, 6.5f * sc)
                    )
                    val lowCanopy = Path().apply {
                        moveTo(x, y - 14f * sc)
                        lineTo(x - 10f * sc, y + 7f * sc)
                        lineTo(x + 10f * sc, y + 7f * sc)
                        close()
                    }
                    drawPath(lowCanopy, color = Color(0xFF1C5C36))
                    val litHalf = Path().apply {
                        moveTo(x, y - 14f * sc)
                        lineTo(x - 10f * sc, y + 7f * sc)
                        lineTo(x, y + 7f * sc)
                        close()
                    }
                    drawPath(litHalf, color = Color(0xFF2C7D48))
                    val topCanopy = Path().apply {
                        moveTo(x, y - 19f * sc)
                        lineTo(x - 7.5f * sc, y - 1f * sc)
                        lineTo(x + 7.5f * sc, y - 1f * sc)
                        close()
                    }
                    drawPath(topCanopy, color = Color(0xFF246E3E))
                }
                // Stacked timber logs in clearing
                drawRoundRect(
                    color = Color(0xFF78350F),
                    topLeft = Offset(cx - 10f, cy + 31f),
                    size = Size(20f, 5f),
                    cornerRadius = CornerRadius(2f, 2f)
                )
                drawCircle(Color(0xFFFDE68A), radius = 2.2f, center = Offset(cx + 9.5f, cy + 33.5f))
            }

            TerrainType.HILLS -> {
                val mesa1 = Path().apply {
                    moveTo(cx - 60f, cy - 8f)
                    quadraticTo(cx - 22f, cy - 36f, cx + 16f, cy - 14f)
                    quadraticTo(cx + 38f, cy - 28f, cx + 60f, cy - 6f)
                    lineTo(cx + 60f, cy + 60f)
                    lineTo(cx - 60f, cy + 60f)
                    close()
                }
                drawPath(mesa1, color = Color(0xFF7A412C).copy(alpha = 0.65f))
                val mesa2 = Path().apply {
                    moveTo(cx - 58f, cy + 12f)
                    quadraticTo(cx - 14f, cy - 12f, cx + 26f, cy + 10f)
                    quadraticTo(cx + 44f, cy + 20f, cx + 60f, cy + 14f)
                    lineTo(cx + 60f, cy + 60f)
                    lineTo(cx - 58f, cy + 60f)
                    close()
                }
                drawPath(mesa2, color = Color(0xFF96553B).copy(alpha = 0.72f))
                // Catan clay pit brick stacks & terraced quarry lines
                val strataColor = Color(0xFFE6BE9A).copy(alpha = 0.42f)
                drawLine(strataColor, Offset(cx - 42f, cy - 14f), Offset(cx - 18f, cy - 14f), 2.2f, StrokeCap.Round)
                drawLine(strataColor, Offset(cx + 8f, cy - 22f), Offset(cx + 28f, cy - 22f), 2.2f, StrokeCap.Round)
                drawLine(strataColor, Offset(cx - 32f, cy + 22f), Offset(cx - 4f, cy + 22f), 2.2f, StrokeCap.Round)
                drawLine(strataColor, Offset(cx + 6f, cy + 28f), Offset(cx + 28f, cy + 28f), 2.2f, StrokeCap.Round)
                // Clay bricks stacked by the quarry (earthy sienna tone distinct from Red pieces)
                listOf(-26f to 24f, -15f to 24f, -20.5f to 19.5f, 20f to -17f, 29f to -17f).forEach { (bx, by) ->
                    drawRoundRect(
                        color = Color(0xFF6B3522),
                        topLeft = Offset(cx + bx, cy + by),
                        size = Size(9f, 4.2f),
                        cornerRadius = CornerRadius(1f, 1f)
                    )
                    drawRoundRect(
                        color = Color(0xFFE2B496).copy(alpha = 0.55f),
                        topLeft = Offset(cx + bx, cy + by),
                        size = Size(9f, 4.2f),
                        cornerRadius = CornerRadius(1f, 1f),
                        style = Stroke(width = 0.8f)
                    )
                }
            }

            TerrainType.PASTURE -> {
                val hill = Path().apply {
                    moveTo(cx - 60f, cy + 4f)
                    quadraticTo(cx - 18f, cy - 22f, cx + 24f, cy + 2f)
                    quadraticTo(cx + 42f, cy + 14f, cx + 60f, cy - 4f)
                    lineTo(cx + 60f, cy + 60f)
                    lineTo(cx - 60f, cy + 60f)
                    close()
                }
                drawPath(hill, color = Color(0xFF4D7C0F).copy(alpha = 0.55f))
                val fence = Path().apply {
                    moveTo(cx - 44f, cy + 18f)
                    quadraticTo(cx, cy + 6f, cx + 44f, cy + 20f)
                }
                drawPath(fence, color = Color(0xFF78350F).copy(alpha = 0.65f), style = Stroke(width = 1.8f))
                val sheepCoords = listOf(-24f to -18f, 22f to -16f, -26f to 20f, 24f to 22f, 0f to -29f)
                sheepCoords.forEach { (ox, oy) ->
                    val x = cx + ox
                    val y = cy + oy
                    drawOval(
                        color = Color(0xFF1A2E05).copy(alpha = 0.35f),
                        topLeft = Offset(x - 6f, y + 3f - 2.2f),
                        size = Size(12f, 4.4f)
                    )
                    drawCircle(Color(0xFFE2E0D5), radius = 4.2f, center = Offset(x - 2f, y))
                    drawCircle(Color(0xFFECEAE0), radius = 3.8f, center = Offset(x + 2.5f, y - 0.5f))
                    drawCircle(Color(0xFF292018), radius = 2.1f, center = Offset(x - 5.3f, y - 0.8f))
                }
            }

            TerrainType.FIELDS -> {
                for (row in -34..36 step 9) {
                    val furrow = Path().apply {
                        moveTo(cx - 54f, cy + row)
                        quadraticTo(cx - 12f, cy + row - 7f, cx + 18f, cy + row + 4f)
                        quadraticTo(cx + 37f, cy + row + 10f, cx + 56f, cy + row - 2f)
                    }
                    val col = if (row % 18 == 0) Color(0xFFE5D18A) else Color(0xFF8C6E29)
                    drawPath(furrow, color = col.copy(alpha = 0.45f), style = Stroke(width = 2.2f))
                }
                val sheaves = listOf(-24f to -18f, 25f to -14f, -22f to 22f, 24f to 20f)
                sheaves.forEach { (ox, oy) ->
                    val x = cx + ox
                    val y = cy + oy
                    drawOval(
                        color = Color(0xFF5C4212).copy(alpha = 0.32f),
                        topLeft = Offset(x - 7f, y + 5f - 2.5f),
                        size = Size(14f, 5f)
                    )
                    val sheaf = Path().apply {
                        moveTo(x - 5f, y + 4f)
                        quadraticTo(x, y - 8f, x + 5f, y + 4f)
                        close()
                    }
                    drawPath(sheaf, color = Color(0xFFE2C96B))
                    drawPath(sheaf, color = Color(0xFF8A6B21), style = Stroke(width = 1f))
                    // Tie band across wheat sheaf
                    drawLine(
                        color = Color(0xFF755215),
                        start = Offset(x - 3.6f, y),
                        end = Offset(x + 3.6f, y),
                        strokeWidth = 1.3f
                    )
                }
            }

            TerrainType.MOUNTAINS -> {
                data class Peak(val ox: Float, val oy: Float, val w: Float, val ht: Float)
                val peaks = listOf(
                    Peak(-18f, 12f, 25f, 43f),
                    Peak(19f, 14f, 23f, 39f),
                    Peak(0f, 25f, 27f, 41f)
                )
                peaks.forEach { (ox, oy, w, ht) ->
                    val x = cx + ox
                    val y = cy + oy
                    val fullPeak = Path().apply {
                        moveTo(x, y - ht)
                        lineTo(x - w, y)
                        lineTo(x + w, y)
                        close()
                    }
                    drawPath(fullPeak, color = Color(0xFF2B3440))
                    val leftSlope = Path().apply {
                        moveTo(x, y - ht)
                        lineTo(x - w, y)
                        lineTo(x, y)
                        close()
                    }
                    drawPath(leftSlope, color = Color(0xFF4D5866))
                    val snowCap = Path().apply {
                        moveTo(x, y - ht)
                        lineTo(x - w * 0.36f, y - ht * 0.62f)
                        lineTo(x, y - ht * 0.54f)
                        lineTo(x + w * 0.34f, y - ht * 0.65f)
                        close()
                    }
                    drawPath(snowCap, color = Color(0xFFB8C4D0))
                }
            }

            TerrainType.DESERT -> {
                val dune = Path().apply {
                    moveTo(cx - 58f, cy + 6f)
                    quadraticTo(cx - 16f, cy - 16f, cx + 18f, cy + 6f)
                    quadraticTo(cx + 38f, cy + 16f, cx + 58f, cy - 2f)
                    lineTo(cx + 58f, cy + 58f)
                    lineTo(cx - 58f, cy + 58f)
                    close()
                }
                drawPath(dune, color = Color(0xFFB48442).copy(alpha = 0.38f))

                // Sun-baked ancient sandstone ruins & weathered obelisk
                // Shadow cast across desert sand
                val obeliskShadow = Path().apply {
                    moveTo(cx + 15f, cy + 20f)
                    lineTo(cx + 36f, cy + 12f)
                    lineTo(cx + 32f, cy + 22f)
                    lineTo(cx + 12f, cy + 23f)
                    close()
                }
                drawPath(obeliskShadow, color = Color(0xFF5C4020).copy(alpha = 0.35f))
                // Weathered sandstone obelisk
                val obeliskLeft = Path().apply {
                    moveTo(cx + 12f, cy + 22f)
                    lineTo(cx + 14.5f, cy - 12f)
                    lineTo(cx + 17.5f, cy - 17f)
                    lineTo(cx + 17.5f, cy + 22f)
                    close()
                }
                drawPath(obeliskLeft, color = Color(0xFFE6D2A8))
                val obeliskRight = Path().apply {
                    moveTo(cx + 17.5f, cy - 17f)
                    lineTo(cx + 20.5f, cy - 12f)
                    lineTo(cx + 23f, cy + 22f)
                    lineTo(cx + 17.5f, cy + 22f)
                    close()
                }
                drawPath(obeliskRight, color = Color(0xFF9E7B48))
                // Small ruined temple arch / broken stone pillars on the left dune
                drawRect(
                    color = Color(0xFFB59462),
                    topLeft = Offset(cx - 28f, cy + 8f),
                    size = Size(5f, 16f)
                )
                drawRect(
                    color = Color(0xFF9C7B4C),
                    topLeft = Offset(cx - 17f, cy + 12f),
                    size = Size(5f, 12f)
                )
                drawRoundRect(
                    color = Color(0xFFD9C194),
                    topLeft = Offset(cx - 31f, cy + 23f),
                    size = Size(22f, 4f),
                    cornerRadius = CornerRadius(1.5f, 1.5f)
                )
            }
            TerrainType.GOLD -> {
                // Shimmering Gold River Valley with alluvial turquoise stream & glinting gold nuggets
                val river = Path().apply {
                    moveTo(cx - 52f, cy - 18f)
                    quadraticTo(cx - 12f, cy - 30f, cx + 6f, cy)
                    quadraticTo(cx + 24f, cy + 28f, cx + 52f, cy + 16f)
                }
                drawPath(river, color = Color(0xFF0EA5E9).copy(alpha = 0.55f), style = Stroke(width = 16f, cap = StrokeCap.Round))
                drawPath(river, color = Color(0xFF7DD3FC).copy(alpha = 0.72f), style = Stroke(width = 7f, cap = StrokeCap.Round))
                listOf(-26f to 16f, 24f to -18f, -14f to -28f, 28f to 22f, -32f to -4f).forEach { (gx, gy) ->
                    drawCircle(Color(0xFFFEF08A), radius = 4.2f, center = Offset(cx + gx, cy + gy))
                    drawCircle(Color(0xFF92400E), radius = 4.2f, center = Offset(cx + gx, cy + gy), style = Stroke(width = 1.1f))
                }
            }

            TerrainType.SEA -> {
                // Gentle deep-water wave crests
                listOf(-18f to -16f, 16f to -8f, -10f to 16f, 18f to 22f).forEach { (wx, wy) ->
                    val wave = Path().apply {
                        moveTo(cx + wx - 14f, cy + wy)
                        quadraticTo(cx + wx - 7f, cy + wy - 4f, cx + wx, cy + wy)
                        quadraticTo(cx + wx + 7f, cy + wy - 4f, cx + wx + 14f, cy + wy)
                    }
                    drawPath(wave, color = Color(0xFF7DD3FC).copy(alpha = 0.28f), style = Stroke(width = 1.5f, cap = StrokeCap.Round))
                }
            }

            TerrainType.LAKE -> {
                // Sandy shore ring around inland fishing lake
                drawCircle(
                    color = Color(0xFFD9C295).copy(alpha = 0.55f),
                    radius = 45f,
                    center = Offset(cx, cy),
                    style = Stroke(width = 10f)
                )
                drawCircle(
                    color = Color(0xFF165B6D),
                    radius = 39f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color(0xFF3CC1D6).copy(alpha = 0.35f),
                    radius = 30f,
                    center = Offset(cx, cy)
                )
                // Sparkling teal water ripples
                listOf(-14f to -18f, 14f to -14f, -16f to 16f, 12f to 18f).forEach { (wx, wy) ->
                    val ripple = Path().apply {
                        moveTo(cx + wx - 9f, cy + wy)
                        quadraticTo(cx + wx, cy + wy - 3f, cx + wx + 9f, cy + wy)
                    }
                    drawPath(ripple, color = Color(0xFFBAE6FD).copy(alpha = 0.50f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
                }
                // Carved Lake Medallion displaying 2 • 3 • 11 • 12
                drawCircle(color = Color(0xFF0B2530).copy(alpha = 0.88f), radius = 23f, center = Offset(cx, cy))
                drawCircle(color = Color(0xFFE6C88A), radius = 23f, center = Offset(cx, cy), style = Stroke(width = 1.8f))
                drawContext.canvas.nativeCanvas.apply {
                    numberPaint.color = android.graphics.Color.parseColor("#E0F7FA")
                    numberPaint.textSize = 10.5f
                    drawText("2 • 3", cx, cy - 5.5f, numberPaint)
                    drawText("11 • 12", cx, cy + 14.5f, numberPaint)
                }
                // Center tiny leaping fish silhouette
                val fishBody = Path().apply {
                    moveTo(cx - 7f, cy + 2f)
                    quadraticTo(cx, cy - 3.5f, cx + 6f, cy + 2f)
                    quadraticTo(cx, cy + 6.5f, cx - 7f, cy + 2f)
                    close()
                }
                drawPath(fishBody, color = Color(0xFF7DD3FC))
                val tail = Path().apply {
                    moveTo(cx - 6.5f, cy + 2f)
                    lineTo(cx - 11f, cy - 1.5f)
                    lineTo(cx - 11f, cy + 5.5f)
                    close()
                }
                drawPath(tail, color = Color(0xFF7DD3FC))
            }
        }

        // Subtle inner frame around land hexes (softer on sea)
        drawPath(
            path = hexPath,
            color = if (hex.terrain == TerrainType.SEA) Color(0xFF38BDF8).copy(alpha = 0.16f) else Color(0xFFD9C398).copy(alpha = 0.38f),
            style = Stroke(width = if (hex.terrain == TerrainType.SEA) 1.4f else 3.2f)
        )
    }

    // Receding outer hex border so player roads & ships remain the clear focal layer
    drawPath(
        path = hexPath,
        color = if (hex.terrain == TerrainType.SEA) Color(0xFF1E3A5F).copy(alpha = 0.72f) else Color(0xFF3E2B19),
        style = Stroke(width = if (hex.terrain == TerrainType.SEA) 1.4f else 2.0f)
    )

    // Persistent red hazard tint on robbed hex
    if (isRobbed) {
        drawPath(
            path = hexPath,
            color = Color(0xFFE11D48).copy(alpha = 0.24f)
        )
        drawPath(
            path = hexPath,
            color = Color(0xFFFB7185),
            style = Stroke(width = 3.5f)
        )
    }

    // Authentic Catan Cardboard Number Token (gently lifts with expanded shadow when rolled!)
    val num = hex.number
    if (num != null) {
        val isHot = num == 6 || num == 8
        val liftPx = tokenLift * 4.2f
        val tokenCy = cy - liftPx
        val tokenR = 20.5f + tokenLift * 1.4f
        // Directional tabletop drop shadow (shifts slightly down-right and softens as chit lifts)
        drawCircle(
            color = Color.Black.copy(alpha = (0.48f - tokenLift * 0.14f).coerceIn(0.24f, 0.50f)),
            radius = tokenR + 1.2f + tokenLift * 1.6f,
            center = Offset(cx + 1.8f + tokenLift * 1.6f, cy + 3.0f + tokenLift * 2.2f)
        )
        if (isRobbed) {
            drawCircle(
                color = Color(0xFFF5E0DC),
                radius = tokenR,
                center = Offset(cx, tokenCy)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (tokenLift > 0.05f) {
                        listOf(Color(0xFFFFFEF8), Color(0xFFFAF0D2), Color(0xFFE5C88B))
                    } else {
                        listOf(Color(0xFFFFFDF5), Color(0xFFF6E7C1), Color(0xFFDCC08A))
                    },
                    center = Offset(cx - 5f, tokenCy - 5f),
                    radius = 25f
                ),
                radius = tokenR,
                center = Offset(cx, tokenCy)
            )
        }
        val ringStroke = when {
            isRobbed -> Color(0xFF9F1239)
            tokenLift > 0.05f -> Color(0xFFD97706)
            isHot -> Color(0xFFB91C1C)
            else -> Color(0xFF8C5E2A)
        }
        drawCircle(
            color = ringStroke,
            radius = tokenR,
            center = Offset(cx, tokenCy),
            style = Stroke(width = if (isRobbed || tokenLift > 0.05f) 2.8f else 2.2f)
        )
        // Subtle inner cardboard bevel rim
        drawCircle(
            color = ringStroke.copy(alpha = 0.35f),
            radius = tokenR - 3.0f,
            center = Offset(cx, tokenCy),
            style = Stroke(width = 0.8f)
        )

        val tokenLetter = TOKEN_LETTER[num] ?: ""
        drawContext.canvas.nativeCanvas.apply {
            val inkColor = if (isHot || isRobbed) {
                android.graphics.Color.rgb(190, 18, 60)
            } else {
                android.graphics.Color.rgb(28, 25, 23)
            }
            if (tokenLetter.isNotEmpty()) {
                numberPaint.color = inkColor
                numberPaint.textSize = 6.8f
                drawText(tokenLetter, cx, tokenCy - 10.5f, numberPaint)
            }
            numberPaint.color = inkColor
            numberPaint.textSize = if (isHot) 18.5f else 16.5f
            drawText(num.toString(), cx, tokenCy + 5.2f, numberPaint)
        }

        // Probability pips
        val pipCount = PIPS[num] ?: 0
        val spacing = 4.5f
        val startX = cx - ((pipCount - 1) * spacing) / 2f
        val pipColor = if (isHot || isRobbed) Color(0xFFBE123C) else Color(0xFF443322)
        for (p in 0 until pipCount) {
            drawCircle(
                color = pipColor,
                radius = 1.55f,
                center = Offset(startX + p * spacing, tokenCy + 12.6f)
            )
        }
    }
}

private fun DrawScope.drawBuildingPiece(
    x: Float,
    y: Float,
    b: Building,
    pal: PlayerPalette,
    lift: Float = 0f,
    scale: Float = 1f
) {
    val outlineInk = pal.outline
    val shadowRx = (if (b.type == BuildingType.CITY) 18f else 14f) * (1f + lift * 0.015f)
    val shadowAlpha = (0.60f - lift * 0.022f).coerceIn(0.24f, 0.62f)
    drawOval(
        color = Color.Black.copy(alpha = shadowAlpha),
        topLeft = Offset(x - shadowRx + 2.0f + lift * 0.22f, y + 6.5f + lift * 0.14f),
        size = Size(shadowRx * 2f, 11f + lift * 0.12f)
    )
    withTransform({
        translate(left = x, top = y - lift)
        if (scale != 1f) {
            scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
        }
        translate(left = -x, top = -y)
    }) {
    if (b.type == BuildingType.SETTLEMENT) {
        // Ancient Pediment Shrine / Villa Settlement Piece with stepped stone plinth & bold obsidian outline
        val templePath = Path().apply {
            moveTo(x - 11.5f, y + 10.5f)
            lineTo(x - 11.5f, y + 7.8f)
            lineTo(x - 9.8f, y + 7.8f)
            lineTo(x - 9.8f, y - 1.5f)
            lineTo(x - 11.8f, y - 1.5f)
            lineTo(x, y - 13.2f)
            lineTo(x + 11.8f, y - 1.5f)
            lineTo(x + 9.8f, y - 1.5f)
            lineTo(x + 9.8f, y + 7.8f)
            lineTo(x + 11.5f, y + 7.8f)
            lineTo(x + 11.5f, y + 10.5f)
            close()
        }
        // Thick outer obsidian stroke drawn BEFORE fill for crisp terrain separation
        drawPath(
            path = templePath,
            color = outlineInk,
            style = Stroke(width = 5.4f, join = StrokeJoin.Round)
        )
        drawPath(templePath, color = pal.color)
        // Shaded right half & pediment slope for carved 3D relief
        val rightShade = Path().apply {
            moveTo(x, y - 13.2f)
            lineTo(x + 11.8f, y - 1.5f)
            lineTo(x + 9.8f, y - 1.5f)
            lineTo(x + 9.8f, y + 7.8f)
            lineTo(x + 11.5f, y + 7.8f)
            lineTo(x + 11.5f, y + 10.5f)
            lineTo(x + 1.0f, y + 10.5f)
            lineTo(x + 1.0f, y - 1.5f)
            close()
        }
        drawPath(rightShade, color = pal.roof)
        // Crisp inner carved bevel
        drawPath(templePath, color = pal.dark, style = Stroke(width = 1.4f, join = StrokeJoin.Round))
        // Bright classical pediment eaves highlight
        val eaveLine = Path().apply {
            moveTo(x - 10.6f, y - 1.6f)
            lineTo(x, y - 12.2f)
            lineTo(x + 10.6f, y - 1.6f)
        }
        drawPath(
            path = eaveLine,
            color = Color.White.copy(alpha = 0.92f),
            style = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Carved twin temple column recesses on front facade
        listOf(-4.4f, 1.8f).forEach { colOffset ->
            drawRoundRect(
                color = outlineInk.copy(alpha = 0.72f),
                topLeft = Offset(x + colOffset, y + 0.6f),
                size = Size(2.6f, 6.8f),
                cornerRadius = CornerRadius(1.1f, 1.1f)
            )
        }
    } else {
        // Grand Tiered Ancient Acropolis / Ziggurat Citadel City Piece
        val citadelSilhouette = Path().apply {
            moveTo(x - 15.5f, y + 10.5f)
            lineTo(x - 15.5f, y - 7.5f)
            lineTo(x - 12.5f, y - 7.5f)
            lineTo(x - 12.5f, y - 14.5f)
            lineTo(x - 9.5f, y - 14.5f)
            lineTo(x - 9.5f, y - 20.5f)
            lineTo(x - 3.5f, y - 20.5f)
            lineTo(x - 3.5f, y - 14.5f)
            lineTo(x - 0.5f, y - 14.5f)
            lineTo(x - 0.5f, y - 7.5f)
            lineTo(x + 1.5f, y - 7.5f)
            lineTo(x + 1.5f, y - 3.2f)
            lineTo(x + 8.5f, y - 8.5f)
            lineTo(x + 15.5f, y - 3.2f)
            lineTo(x + 15.5f, y + 10.5f)
            close()
        }
        // Thick exterior obsidian outline so City pops sharply off every hex
        drawPath(
            path = citadelSilhouette,
            color = outlineInk,
            style = Stroke(width = 5.8f, join = StrokeJoin.Round)
        )
        drawPath(citadelSilhouette, color = pal.color)

        // 3D bevel shading on the right colonnaded temple hall
        val hallShade = Path().apply {
            moveTo(x + 1.5f, y - 3.2f)
            lineTo(x + 15.5f, y - 3.2f)
            lineTo(x + 15.5f, y + 10.5f)
            lineTo(x + 1.5f, y + 10.5f)
            close()
        }
        drawPath(hallShade, color = pal.roof)

        // Classical pediment roof on the right acropolis hall
        val hallPediment = Path().apply {
            moveTo(x + 1.5f, y - 3.2f)
            lineTo(x + 8.5f, y - 8.5f)
            lineTo(x + 15.5f, y - 3.2f)
            close()
        }
        drawPath(hallPediment, color = pal.light.copy(alpha = 0.65f))
        drawPath(hallPediment, color = outlineInk, style = Stroke(width = 1.5f, join = StrokeJoin.Round))

        drawPath(
            path = citadelSilhouette,
            color = pal.dark,
            style = Stroke(width = 1.5f, join = StrokeJoin.Round)
        )
        // Bright specular stepped ziggurat & pediment roof highlights
        val crownHighlight = Path().apply {
            moveTo(x - 9.2f, y - 19.7f)
            lineTo(x - 3.8f, y - 19.7f)
            moveTo(x - 12.1f, y - 13.7f)
            lineTo(x - 0.9f, y - 13.7f)
            moveTo(x + 2.2f, y - 3.5f)
            lineTo(x + 8.5f, y - 7.8f)
            lineTo(x + 14.8f, y - 3.5f)
        }
        drawPath(
            path = crownHighlight,
            color = Color.White.copy(alpha = 0.92f),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Ziggurat sanctuary arch + twin colonnade arches on right hall
        drawRoundRect(
            color = outlineInk.copy(alpha = 0.8f),
            topLeft = Offset(x - 8.5f, y - 6.2f),
            size = Size(4.2f, 6.0f),
            cornerRadius = CornerRadius(2.1f, 2.1f)
        )
        listOf(4.2f, 9.8f).forEach { archX ->
            drawRoundRect(
                color = outlineInk.copy(alpha = 0.74f),
                topLeft = Offset(x + archX, y + 1.2f),
                size = Size(3.2f, 5.8f),
                cornerRadius = CornerRadius(1.6f, 1.6f)
            )
        }
    }
    }
}

private fun DrawScope.drawRobberFigurine(
    x: Float,
    y: Float,
    scale: Float,
    drawBaseShadow: Boolean = true
) {
    withTransform({
        translate(left = x, top = y)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        if (drawBaseShadow) {
            // Grounded directional tabletop shadow
            drawOval(
                color = Color.Black.copy(alpha = 0.54f),
                topLeft = Offset(-13.5f, 10.0f),
                size = Size(29f, 10f)
            )
        }
        // Stepped carved basalt & burnished bronze plinth base
        drawOval(
            color = Color(0xFF211C18),
            topLeft = Offset(-12.5f, 8.2f),
            size = Size(25f, 8.6f)
        )
        drawOval(
            color = Color(0xFFCC7147),
            topLeft = Offset(-12.5f, 8.2f),
            size = Size(25f, 8.6f),
            style = Stroke(width = 1.6f)
        )
        // Faceted dark obsidian sentinel monolith torso
        val monolithBody = Path().apply {
            moveTo(-10.5f, 11.2f)
            lineTo(-7.2f, -6.5f)
            lineTo(-4.8f, -9.2f)
            lineTo(4.8f, -9.2f)
            lineTo(7.2f, -6.5f)
            lineTo(10.5f, 11.2f)
            close()
        }
        drawPath(
            path = monolithBody,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF4A4038), Color(0xFF221C18), Color(0xFF0D0A08))
            )
        )
        drawPath(monolithBody, color = Color(0xFFCC7147), style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Burnished copper ceremonial collar band
        drawRoundRect(
            color = Color(0xFFCC7147),
            topLeft = Offset(-6.4f, -10.8f),
            size = Size(12.8f, 3.6f),
            cornerRadius = CornerRadius(1.6f, 1.6f)
        )
        drawRoundRect(
            color = Color(0xFFF4C4AB),
            topLeft = Offset(-6.4f, -10.8f),
            size = Size(12.8f, 3.6f),
            cornerRadius = CornerRadius(1.6f, 1.6f),
            style = Stroke(width = 0.9f)
        )

        // Hooded carved obsidian sentinel crest head
        val crestHead = Path().apply {
            moveTo(0f, -23.5f)
            lineTo(7.6f, -15.2f)
            lineTo(5.8f, -10.4f)
            lineTo(-5.8f, -10.4f)
            lineTo(-7.6f, -15.2f)
            close()
        }
        drawPath(
            path = crestHead,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF544940), Color(0xFF241E1A), Color(0xFF0D0A08)),
                start = Offset(-6f, -22f),
                end = Offset(7f, -10f)
            )
        )
        drawPath(crestHead, color = Color(0xFFE3946E), style = Stroke(width = 1.4f, join = StrokeJoin.Round))

        // Glowing vermilion-gold sentinel ember sigil
        val sigil = Path().apply {
            moveTo(0f, -18.5f)
            lineTo(2.4f, -15.5f)
            lineTo(0f, -12.5f)
            lineTo(-2.4f, -15.5f)
            close()
        }
        drawPath(sigil, color = Color(0xFFE86F68))
        drawCircle(
            color = Color(0xFFFFF1C1),
            radius = 1.1f,
            center = Offset(0f, -15.5f)
        )
    }
}

private fun DrawScope.drawBlockedBadge(cx: Float, cy: Float, text: String, labelPaint: Paint) {
    drawRoundRect(
        color = Color(0xFF9F1239),
        topLeft = Offset(cx - 44f, cy - 11f),
        size = Size(88f, 22f),
        cornerRadius = CornerRadius(11f, 11f)
    )
    drawRoundRect(
        color = Color(0xFFFDA4AF),
        topLeft = Offset(cx - 44f, cy - 11f),
        size = Size(88f, 22f),
        cornerRadius = CornerRadius(11f, 11f),
        style = Stroke(width = 1.6f)
    )
    drawContext.canvas.nativeCanvas.apply {
        labelPaint.color = android.graphics.Color.rgb(255, 241, 242)
        labelPaint.textSize = 10.5f
        drawText(text, cx, cy + 4f, labelPaint)
    }
}

private fun DrawScope.drawShipPiece(
    x1: Float,
    y1: Float,
    x2: Float,
    y2: Float,
    pal: PlayerPalette,
    lift: Float = 0f
) {
    val mx = (x1 + x2) / 2f
    val my = (y1 + y2) / 2f
    // Subtle wake line along the sea lane
    drawLine(
        color = Color(0xFF7DD3FC).copy(alpha = 0.42f),
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = 6.5f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
    )
    // Directional tabletop drop shadow beneath wooden boat hull
    drawOval(
        color = Color.Black.copy(alpha = (0.48f - lift * 0.018f).coerceIn(0.20f, 0.50f)),
        topLeft = Offset(mx - 11.5f + 1.8f + lift * 0.2f, my + 4.5f + lift * 0.14f),
        size = Size(23f + lift * 0.25f, 7.5f)
    )
    val sy = my - lift
    // Ship hull silhouette centered on edge
    val hull = Path().apply {
        moveTo(mx - 12f, sy + 2f)
        lineTo(mx + 12f, sy + 2f)
        lineTo(mx + 8.5f, sy + 7.5f)
        lineTo(mx - 8.5f, sy + 7.5f)
        close()
    }
    drawPath(hull, color = Color(0xFF0E0A08), style = Stroke(width = 4.2f, join = StrokeJoin.Round))
    drawPath(hull, color = Color(0xFF78350F))
    drawPath(hull, color = Color(0xFFFDE68A), style = Stroke(width = 1.1f))

    // Mast & player-colored triangular sail
    drawLine(Color(0xFF0E0A08), Offset(mx, sy + 2f), Offset(mx, sy - 13f), strokeWidth = 3f)
    drawLine(Color(0xFFFDE68A), Offset(mx, sy + 2f), Offset(mx, sy - 13f), strokeWidth = 1.4f)
    val sail = Path().apply {
        moveTo(mx, sy - 13f)
        lineTo(mx + 11f, sy + 0.5f)
        lineTo(mx, sy + 0.5f)
        close()
    }
    drawPath(sail, color = pal.outline, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
    drawPath(sail, color = pal.color)
    drawPath(sail, color = Color.White.copy(alpha = 0.85f), style = Stroke(width = 1.1f))
}

private fun DrawScope.drawPirateFigurine(
    x: Float,
    y: Float,
    scale: Float,
    drawBaseShadow: Boolean = true
) {
    withTransform({
        translate(left = x, top = y)
        scale(scaleX = scale, scaleY = scale, pivot = Offset.Zero)
    }) {
        if (drawBaseShadow) {
            drawOval(
                color = Color.Black.copy(alpha = 0.52f),
                topLeft = Offset(-15f, 6.8f),
                size = Size(32f, 10f)
            )
        }
        val hull = Path().apply {
            moveTo(-16f, 2f)
            lineTo(16f, 2f)
            lineTo(11f, 10f)
            lineTo(-11f, 10f)
            close()
        }
        drawPath(hull, color = Color(0xFF111827))
        drawPath(hull, color = Color(0xFFFB7185), style = Stroke(width = 1.8f, join = StrokeJoin.Round))
        drawLine(Color(0xFF1F2937), Offset(0f, 2f), Offset(0f, -18f), strokeWidth = 3.2f)
        val flag = Path().apply {
            moveTo(0f, -17f)
            lineTo(15f, -10f)
            lineTo(0f, -3f)
            close()
        }
        drawPath(flag, color = Color(0xFF9F1239))
        drawPath(flag, color = Color(0xFFFECDD3), style = Stroke(width = 1.2f))
        // Crossed silver cutlasses mark
        drawLine(Color.White, Offset(3.5f, -12.5f), Offset(8.5f, -7.5f), strokeWidth = 1.5f)
        drawLine(Color.White, Offset(8.5f, -12.5f), Offset(3.5f, -7.5f), strokeWidth = 1.5f)
    }
}

private fun DrawScope.drawCityWallRing(
    x: Float,
    y: Float,
    pal: PlayerPalette,
    lift: Float = 0f,
    scale: Float = 1f
) {
    drawCircle(
        color = Color.Black.copy(alpha = (0.45f - lift * 0.015f).coerceIn(0.18f, 0.45f)),
        radius = 22.5f * scale,
        center = Offset(x + 1.8f + lift * 0.18f, y + 3.2f + lift * 0.12f),
        style = Stroke(width = 5.0f)
    )
    val wy = y + 1f - lift
    drawCircle(
        color = Color(0xFF0E0A08),
        radius = 21.5f * scale,
        center = Offset(x, wy),
        style = Stroke(width = 5.5f)
    )
    drawCircle(
        color = Color(0xFFD6C7B2),
        radius = 21.5f * scale,
        center = Offset(x, wy),
        style = Stroke(width = 3.2f)
    )
    drawCircle(
        color = pal.color,
        radius = 18.5f * scale,
        center = Offset(x, wy),
        style = Stroke(width = 1.6f)
    )
}

private fun DrawScope.drawMetropolisSpire(x: Float, y: Float, track: CityImprovementTrack) {
    val crown = Path().apply {
        moveTo(x - 11f, y - 16f)
        lineTo(x - 11f, y - 24f)
        lineTo(x - 5.5f, y - 20f)
        lineTo(x, y - 30f)
        lineTo(x + 5.5f, y - 20f)
        lineTo(x + 11f, y - 24f)
        lineTo(x + 11f, y - 16f)
        close()
    }
    drawPath(crown, color = Color(0xFF0E0A08), style = Stroke(width = 4.2f, join = StrokeJoin.Round))
    drawPath(crown, color = track.accentColor)
    drawPath(crown, color = Color(0xFFFFFBEB), style = Stroke(width = 1.4f, join = StrokeJoin.Round))
}

private fun DrawScope.drawKnightPiece(
    x: Float,
    y: Float,
    knight: KnightPiece,
    pal: PlayerPalette,
    labelPaint: Paint,
    lift: Float = 0f,
    scale: Float = 1f,
    flipScaleX: Float = 1f
) {
    // Grounded directional shadow under the wooden knight disk
    drawOval(
        color = Color.Black.copy(alpha = (0.50f - lift * 0.02f).coerceIn(0.20f, 0.52f)),
        topLeft = Offset(x - 13.5f + 1.8f + lift * 0.22f, y - 8f + 5.5f + lift * 0.16f),
        size = Size(27f, 22f)
    )
    withTransform({
        translate(left = x, top = y - lift)
        scale(scaleX = scale * flipScaleX, scaleY = scale, pivot = Offset.Zero)
        translate(left = -x, top = -y)
    }) {
        if (knight.isActive) {
            drawCircle(
                color = Color(0xFFFACC15).copy(alpha = 0.28f),
                radius = 17.0f,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = 16.0f,
                center = Offset(x, y),
                style = Stroke(width = 2.2f)
            )
        }
        // High-contrast outer bezel
        drawCircle(color = pal.outline, radius = 13.5f, center = Offset(x, y))
        drawCircle(
            color = if (knight.isActive) pal.color else pal.dark,
            radius = 11.2f,
            center = Offset(x, y)
        )
        drawCircle(
            color = if (knight.isActive) Color(0xFFFFFBEB) else Color(0xFF94A3B8),
            radius = 11.2f,
            center = Offset(x, y),
            style = Stroke(width = 1.6f)
        )
        drawContext.canvas.nativeCanvas.apply {
            val isLightFill = knight.isActive && pal.color == TokenColor.WHITE.color
            labelPaint.color = if (isLightFill) android.graphics.Color.rgb(30, 41, 59) else android.graphics.Color.WHITE
            labelPaint.textSize = 12f
            drawText(knight.strength.toString(), x, y + 4.3f, labelPaint)
        }
    }
}

private fun DrawScope.drawMerchantFigurine(x: Float, y: Float, pal: PlayerPalette) {
    val cone = Path().apply {
        moveTo(x, y - 14f)
        lineTo(x + 9f, y + 8f)
        lineTo(x - 9f, y + 8f)
        close()
    }
    drawPath(cone, color = Color(0xFF0E0A08), style = Stroke(width = 4f, join = StrokeJoin.Round))
    drawPath(cone, color = Color(0xFFF59E0B))
    drawPath(cone, color = Color(0xFFFFFBEB), style = Stroke(width = 1.2f))
    drawCircle(color = pal.color, radius = 4.2f, center = Offset(x, y - 14f))
    drawCircle(color = Color.White, radius = 4.2f, center = Offset(x, y - 14f), style = Stroke(width = 1.1f))
}

