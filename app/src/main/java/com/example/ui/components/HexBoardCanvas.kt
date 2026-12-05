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
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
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
import com.example.model.ResourceType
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
import kotlin.math.roundToInt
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
                        Color(0xFF132030),
                        Color(0xFF0A111C),
                        Color(0xFF04060B)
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
    val boardArt = rememberGothicBoardArtCache()

    // Render static cartography, oil-painted hexes, coastlines, and iron harbors at 1.0x inside a GPU RenderNode.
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
                            numberPaint = numberPaint,
                            terrainArtBitmaps = boardArt.terrainBitmaps,
                            fogArtBitmap = boardArt.fogBitmap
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
                    numberPaint = numberPaint,
                    terrainArtBitmaps = boardArt.terrainBitmaps,
                    fogArtBitmap = boardArt.fogBitmap
                )
            }
            drawHarbors(board, labelPaint, boardArt.resourceBitmaps)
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

                // Carved wooden road stick: angled bevel shadow, crisp outline, rich painted wood body & sunlit top ridge
                drawLine(
                    color = Color(0xFF1B120A).copy(alpha = shadowAlpha * 0.78f),
                    start = Offset(v1.x + shadowShiftX, v1.y + shadowShiftY),
                    end = Offset(v2.x + shadowShiftX, v2.y + shadowShiftY),
                    strokeWidth = 12.8f * shadowSpread,
                    cap = StrokeCap.Butt
                )
                drawLine(
                    color = pal.outline,
                    start = Offset(v1.x, v1.y - lift),
                    end = Offset(v2.x, v2.y - lift),
                    strokeWidth = 12.2f,
                    cap = StrokeCap.Butt
                )
                drawLine(
                    color = pal.dark,
                    start = Offset(v1.x, v1.y + 0.8f - lift),
                    end = Offset(v2.x, v2.y + 0.8f - lift),
                    strokeWidth = 9.4f,
                    cap = StrokeCap.Butt
                )
                drawLine(
                    color = pal.color,
                    start = Offset(v1.x, v1.y - 0.5f - lift),
                    end = Offset(v2.x, v2.y - 0.5f - lift),
                    strokeWidth = 7.6f,
                    cap = StrokeCap.Butt
                )
                val dx = v2.x - v1.x
                val dy = v2.y - v1.y
                val segLen = hypot(dx, dy).let { if (it == 0f) 1f else it }
                val nx = -dy / segLen * 3.4f
                val ny = dx / segLen * 3.4f
                // Moonlit forged bevel highlight along the road piece
                drawLine(
                    color = Color(0xFFE6DDD0).copy(alpha = if (isWhiteToken) 0.84f else 0.52f),
                    start = Offset(v1.x + dx * 0.06f, v1.y + dy * 0.06f - 2.1f - lift),
                    end = Offset(v2.x - dx * 0.06f, v2.y - dy * 0.06f - 2.1f - lift),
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
                            color = Color(0xFFA7CDE0).copy(alpha = 0.45f * (1f - t)),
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
                        color = Color(0xFF7CB4CE).copy(alpha = 0.88f),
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
                        UiMode.PLACE_KNIGHT, UiMode.MOVE_KNIGHT_DEST -> Color(0xFF7CB4CE)
                        UiMode.BUILD_CITY_WALL -> Color(0xFF34D399)
                        UiMode.INTRIGUE_REMOVE_KNIGHT, UiMode.DESERTER_PICK_KNIGHT -> Color(0xFFFB7185)
                        else -> Color(0xFFE6BE67)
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
                        isRouteShipHighlight -> Color(0xFF7CB4CE)
                        else -> Color(0xFFE6BE67)
                    }
                    val dotCol = when {
                        isRemoveHighlight -> Color(0xFFE11D48)
                        isRepairHighlight -> Color(0xFF10B981)
                        isRouteShipHighlight -> Color(0xFF4A7D96)
                        else -> Color(0xFFC99A3E)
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
                            uiMode == UiMode.PLACE_MERCHANT -> Color(0xFFD9A648)
                            uiMode == UiMode.INVENTOR_PICK_HEX_1 || uiMode == UiMode.INVENTOR_PICK_HEX_2 -> Color(0xFF34D399)
                            h.terrain == TerrainType.SEA -> Color(0xFF7CB4CE)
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
                        color = Color(0xFFE6BE67),
                        start = Offset(v1.x, v1.y),
                        end = Offset(v2.x, v2.y),
                        strokeWidth = 3.5f + 1.5f * pulseProgress,
                        cap = StrokeCap.Round
                    )
                }

                roadVertices.forEach { vid ->
                    val v = board.vertices[vid]
                    drawCircle(
                        color = Color(0xFFC99A3E).copy(alpha = 0.35f + 0.3f * pulseProgress),
                        radius = 10f + 4f * pulseProgress,
                        center = Offset(v.x, v.y)
                    )
                    drawCircle(
                        color = Color(0xFFEED9A4),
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
                            color = Color(0xFFC99A3E).copy(alpha = 0.9f - 0.3f * pulseProgress),
                            radius = rOuter,
                            center = Offset(v.x, v.y),
                            style = Stroke(width = 3f)
                        )
                        drawCircle(
                            color = Color(0xFFE6BE67),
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
    val seaChartInk = Color(0xFF6B819C)
    val ironFrameOuter = Color(0xFF1B1721)
    val ironFrameHighlight = Color(0xFF4F4559)
    val crimsonInlay = Color(0xFFA62434)
    val candlelightGold = Color(0xFFC9923C)
    val obsidianDisc = Color(0xFF18141E)

    // 1. Faint ghostly silver nautical rhumb lines over storm-black midnight sea
    for (i in 0 until 12) {
        val ang = Math.toRadians(i * 30.0)
        val cosA = cos(ang).toFloat()
        val sinA = sin(ang).toFloat()
        drawLine(
            color = seaChartInk.copy(alpha = 0.14f),
            start = Offset(CX + cosA * 185f, CY + sinA * 185f),
            end = Offset(CX + cosA * 460f, CY + sinA * 460f),
            strokeWidth = 1f
        )
    }

    // Concentric nocturnal chart survey rings
    drawCircle(
        color = seaChartInk.copy(alpha = 0.18f),
        radius = 278f,
        center = Offset(CX, CY),
        style = Stroke(
            width = 1.1f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
        )
    )
    drawCircle(
        color = seaChartInk.copy(alpha = 0.12f),
        radius = 318f,
        center = Offset(CX, CY),
        style = Stroke(width = 1.2f)
    )

    // Forged wrought-iron & blood-crimson gothic sea frame with corner brackets
    val pad = 5f
    val leftX = board.minX + pad
    val topY = board.minY + pad
    val rightX = board.maxX - pad
    val botY = board.maxY - pad
    val frameW = (rightX - leftX).coerceAtLeast(10f)
    val frameH = (botY - topY).coerceAtLeast(10f)
    drawRect(
        color = ironFrameOuter.copy(alpha = 0.94f),
        topLeft = Offset(leftX, topY),
        size = Size(frameW, frameH),
        style = Stroke(width = 7.0f)
    )
    drawRect(
        color = ironFrameHighlight.copy(alpha = 0.72f),
        topLeft = Offset(leftX + 3.4f, topY + 3.4f),
        size = Size((frameW - 6.8f).coerceAtLeast(6f), (frameH - 6.8f).coerceAtLeast(6f)),
        style = Stroke(width = 1.3f)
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
            moveTo(cx0, cy0 + dy * 24f)
            lineTo(cx0, cy0)
            lineTo(cx0 + dx * 24f, cy0)
            moveTo(cx0 + dx * 5.5f, cy0 + dy * 15f)
            lineTo(cx0 + dx * 5.5f, cy0 + dy * 5.5f)
            lineTo(cx0 + dx * 15f, cy0 + dy * 5.5f)
        }
        drawPath(
            path = bracket,
            color = crimsonInlay.copy(alpha = 0.92f),
            style = Stroke(width = 2.4f, cap = StrokeCap.Square)
        )
        drawCircle(
            color = candlelightGold.copy(alpha = 0.85f),
            radius = 2.4f,
            center = Offset(cx0 + dx * 5.5f, cy0 + dy * 5.5f)
        )
    }

    // Pale moonlit swells across the midnight storm sea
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
            color = Color(0xFF8CA6C4).copy(alpha = 0.24f),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round)
        )
        val waveSub = Path().apply {
            moveTo(wx - 15f, wy + 8f)
            quadraticTo(wx - 4f, wy + 3f, wx + 6f, wy + 8f)
            quadraticTo(wx + 14f, wy + 4f, wx + 20f, wy + 8f)
        }
        drawPath(
            path = waveSub,
            color = seaChartInk.copy(alpha = 0.20f),
            style = Stroke(width = 1.1f, cap = StrokeCap.Round)
        )
    }

    // Obsidian, Tarnished Iron & Blood-Crimson Gothic Compass Rose in bottom-left storm sea
    val cx = 78f
    val cy = 614f
    drawCircle(
        color = Color.Black.copy(alpha = 0.62f),
        radius = 32f,
        center = Offset(cx + 1.5f, cy + 2.8f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF282230), obsidianDisc, Color(0xFF0C090F)),
            center = Offset(cx - 5f, cy - 5f),
            radius = 32f
        ),
        radius = 30f,
        center = Offset(cx, cy)
    )
    drawCircle(
        color = ironFrameHighlight,
        radius = 30f,
        center = Offset(cx, cy),
        style = Stroke(width = 2.4f)
    )
    drawCircle(
        color = crimsonInlay.copy(alpha = 0.78f),
        radius = 25f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.1f)
    )
    for (t in 0 until 12) {
        val ang = Math.toRadians(t * 30.0)
        val cA = cos(ang).toFloat()
        val sA = sin(ang).toFloat()
        drawLine(
            color = ironFrameHighlight.copy(alpha = 0.75f),
            start = Offset(cx + cA * 24.5f, cy + sA * 24.5f),
            end = Offset(cx + cA * 29.5f, cy + sA * 29.5f),
            strokeWidth = 1.2f
        )
    }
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
    drawPath(diagStar, color = Color(0xFF564B61))
    val star = Path().apply {
        moveTo(cx, cy - 31f)
        lineTo(cx + 6.0f, cy - 6.0f)
        lineTo(cx + 31f, cy)
        lineTo(cx + 6.0f, cy + 6.0f)
        lineTo(cx, cy + 31f)
        lineTo(cx - 6.0f, cy + 6.0f)
        lineTo(cx - 31f, cy)
        lineTo(cx - 6.0f, cy - 6.0f)
        close()
    }
    drawPath(star, color = Color(0xFFC2B7AC))
    val northHalf = Path().apply {
        moveTo(cx, cy - 31f)
        lineTo(cx + 6.0f, cy - 6.0f)
        lineTo(cx, cy)
        close()
    }
    drawPath(northHalf, color = crimsonInlay)
    drawCircle(
        color = candlelightGold,
        radius = 3.6f,
        center = Offset(cx, cy)
    )
    drawContext.canvas.nativeCanvas.apply {
        labelPaint.color = android.graphics.Color.rgb(232, 222, 208)
        labelPaint.textSize = 11.5f
        drawText("N", cx, cy - 36f, labelPaint)
    }

    if (drawShorelines) {
        drawIslandCoastShorelines(board)
    }
}

private fun DrawScope.drawIslandCoastShorelines(board: GameBoard) {
    val basaltShore = Color(0xFF28232E)
    val ironCoastTrim = Color(0xFF5A4E63)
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

        // Abyssal reef contour around the dark island cliffs
        val contourPath = expandLocal(if (board.expansionMode.hasSeafarers) 15f else 34f)
        drawPath(contourPath, color = Color(0xFF1A2C40).copy(alpha = 0.42f))
        drawPath(
            path = contourPath,
            color = Color(0xFF6B85A3).copy(alpha = 0.28f),
            style = Stroke(
                width = 1.3f,
                join = StrokeJoin.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )

        // Pale moonlit cold surf ring
        val surfPath = expandLocal(if (board.expansionMode.hasSeafarers) 8.5f else 17f)
        drawPath(surfPath, color = Color(0xFF243A52).copy(alpha = 0.46f))
        drawPath(
            path = surfPath,
            color = Color(0xFF9EB4CC).copy(alpha = 0.34f),
            style = Stroke(width = 1.5f, join = StrokeJoin.Round)
        )

        // Jagged basalt cliff edge & forged iron coastal border
        val beachFramePath = expandLocal(if (board.expansionMode.hasSeafarers) 4.4f else 8.2f)
        drawPath(beachFramePath, color = basaltShore)
        drawPath(
            path = beachFramePath,
            color = ironCoastTrim,
            style = Stroke(width = 2.2f, join = StrokeJoin.Round)
        )
    }
}

private fun DrawScope.drawHarbors(
    board: GameBoard,
    labelPaint: Paint,
    resourceArtBitmaps: Map<ResourceType, ImageBitmap> = emptyMap()
) {
    val isSea = board.expansionMode.hasSeafarers
    val badgeScale = if (isSea) 0.88f else 1.0f
    board.harbors.forEach { hb ->
        val v1 = board.vertices[hb.v1]
        val v2 = board.vertices[hb.v2]

        // Forged-iron & blackened-timber trestle piers anchoring each gothic harbor to its two coastal vertices
        listOf(v1, v2).forEach { v ->
            val dx = v.x - hb.dx
            val dy = v.y - hb.dy
            val dist = hypot(dx, dy).coerceAtLeast(1f)
            val nx = -dy / dist
            val ny = dx / dist
            val railOffset = if (isSea) 2.2f else 2.7f

            // Drop shadow beneath iron pier into midnight sea
            drawLine(
                color = Color.Black.copy(alpha = 0.56f),
                start = Offset(hb.dx + 1.2f, hb.dy + 2.2f),
                end = Offset(v.x + 1.2f, v.y + 2.2f),
                strokeWidth = if (isSea) 7.4f else 8.8f,
                cap = StrokeCap.Round
            )
            // Darkened iron-and-charred-oak pier beam
            drawLine(
                color = Color(0xFF1A1520),
                start = Offset(hb.dx, hb.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 5.4f else 6.5f,
                cap = StrokeCap.Butt
            )
            // Forged iron twin guard rails along pier edges
            drawLine(
                color = Color(0xFF6B5D75),
                start = Offset(hb.dx + nx * railOffset, hb.dy + ny * railOffset),
                end = Offset(v.x + nx * railOffset, v.y + ny * railOffset),
                strokeWidth = 1.15f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF473D50),
                start = Offset(hb.dx - nx * railOffset, hb.dy - ny * railOffset),
                end = Offset(v.x - nx * railOffset, v.y - ny * railOffset),
                strokeWidth = 1.15f,
                cap = StrokeCap.Round
            )
            // Timber plank cross-ties across the trestle
            drawLine(
                color = Color(0xFF83738D).copy(alpha = 0.62f),
                start = Offset(hb.dx, hb.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 2.5f else 3.0f,
                cap = StrokeCap.Butt,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.4f, 4.0f), 0f)
            )
            // Coastal iron mooring bollard + warm crimson dock lantern beacon
            val lanternX = hb.dx + dx * 0.78f
            val lanternY = hb.dy + dy * 0.78f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x99D93B4E), Color(0x33A62434), Color.Transparent),
                    center = Offset(lanternX, lanternY),
                    radius = 7.5f
                ),
                radius = 7.5f,
                center = Offset(lanternX, lanternY)
            )
            drawCircle(
                color = Color(0xFF28212E),
                radius = 2.7f,
                center = Offset(lanternX, lanternY)
            )
            drawCircle(
                color = Color(0xFF8F7F99),
                radius = 2.7f,
                center = Offset(lanternX, lanternY),
                style = Stroke(width = 0.7f)
            )
            drawCircle(
                color = Color(0xFFF3C27A),
                radius = 1.15f,
                center = Offset(lanternX, lanternY)
            )
        }

        withTransform({
            scale(scaleX = badgeScale, scaleY = badgeScale, pivot = Offset(hb.dx, hb.dy))
        }) {
            val radius = 22.8f
            val medallionPath = Path().apply {
                addOval(
                    Rect(
                        left = hb.dx - radius,
                        top = hb.dy - radius,
                        right = hb.dx + radius,
                        bottom = hb.dy + radius
                    )
                )
            }
            val res = hb.type.resource
            val paintedArt = res?.let { resourceArtBitmaps[it] }
            val sealRingColor = res?.let { gothicResourceAccent(it) } ?: Color(0xFFB8293A)

            // Deep obsidian shadow under iron harbor medallion
            drawCircle(
                color = Color.Black.copy(alpha = 0.72f),
                radius = radius + 1.4f,
                center = Offset(hb.dx + 1.6f, hb.dy + 3.2f)
            )

            // Medallion interior: painted gothic biome artwork for 2:1 harbors, crimson gothic compass seal for 3:1
            clipPath(medallionPath) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF2C2433), Color(0xFF17121D), Color(0xFF0A080E)),
                        center = Offset(hb.dx - 4f, hb.dy - 5f),
                        radius = radius + 3f
                    ),
                    radius = radius,
                    center = Offset(hb.dx, hb.dy)
                )

                if (paintedArt != null) {
                    val artSide = (radius * 2f).roundToInt()
                    drawImage(
                        image = paintedArt,
                        srcOffset = IntOffset.Zero,
                        srcSize = IntSize(paintedArt.width, paintedArt.height),
                        dstOffset = IntOffset((hb.dx - radius).roundToInt(), (hb.dy - radius).roundToInt()),
                        dstSize = IntSize(artSide, artSide),
                        alpha = 0.88f,
                        filterQuality = FilterQuality.Medium
                    )
                    // Smoked obsidian top-to-bottom vignette so the dark galleon, Catan icon & ratio text pop effortlessly
                    drawRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color(0x4C09070D),
                            0.46f to Color(0x6E0A080F),
                            0.60f to Color(0xCE09070D),
                            1.0f to Color(0xEC08060B),
                            startY = hb.dy - radius,
                            endY = hb.dy + radius
                        ),
                        topLeft = Offset(hb.dx - radius, hb.dy - radius),
                        size = Size(radius * 2f, radius * 2f)
                    )
                } else {
                    // 3:1 Gothic crimson-wax & compass starburst crest
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF5A1622), Color(0xFF280B12), Color(0xFF0E0911)),
                            center = Offset(hb.dx, hb.dy - 3f),
                            radius = radius
                        ),
                        radius = radius,
                        center = Offset(hb.dx, hb.dy)
                    )
                    for (deg in 0 until 360 step 45) {
                        val rad = deg * (PI / 180.0)
                        val innerR = 4.5f
                        val outerR = if (deg % 90 == 0) 17.5f else 12.5f
                        drawLine(
                            color = Color(0xFFD4A04A).copy(alpha = if (deg % 90 == 0) 0.36f else 0.22f),
                            start = Offset(hb.dx + cos(rad).toFloat() * innerR, hb.dy + sin(rad).toFloat() * innerR),
                            end = Offset(hb.dx + cos(rad).toFloat() * outerR, hb.dy + sin(rad).toFloat() * outerR),
                            strokeWidth = if (deg % 90 == 0) 1.3f else 0.9f
                        )
                    }
                }

                // Bottom dark obsidian nameplate for guaranteed 2:1 / 3:1 & resource icon legibility
                drawRect(
                    color = Color(0xCC09070D),
                    topLeft = Offset(hb.dx - radius, hb.dy - 2.5f),
                    size = Size(radius * 2f, radius + 3f)
                )
                drawLine(
                    color = sealRingColor.copy(alpha = 0.80f),
                    start = Offset(hb.dx - radius + 3f, hb.dy - 2.5f),
                    end = Offset(hb.dx + radius - 3f, hb.dy - 2.5f),
                    strokeWidth = 1.0f
                )
            }

            // Forged tarnished-iron bezel + colored resource/crimson inner rim + 8 iron rivets
            drawCircle(
                color = Color(0xFF4C4257),
                radius = radius + 0.6f,
                center = Offset(hb.dx, hb.dy),
                style = Stroke(width = 3.2f)
            )
            drawCircle(
                color = sealRingColor,
                radius = radius - 1.1f,
                center = Offset(hb.dx, hb.dy),
                style = Stroke(width = 1.8f)
            )
            for (i in 0 until 8) {
                val angle = i * (PI / 4.0) + (PI / 8.0)
                val rx = hb.dx + cos(angle).toFloat() * (radius + 0.3f)
                val ry = hb.dy + sin(angle).toFloat() * (radius + 0.3f)
                drawCircle(color = Color(0xFFB5A798), radius = 0.95f, center = Offset(rx, ry))
            }

            // Dark Gothic Galleon silhouette sailing across the upper arch of the medallion
            val sailAccent = sealRingColor
            // Subtle moonlit keel water ripple
            drawLine(
                color = Color(0xFF9EB4CC).copy(alpha = 0.45f),
                start = Offset(hb.dx - 11.5f, hb.dy - 4.5f),
                end = Offset(hb.dx + 11.5f, hb.dy - 4.5f),
                strokeWidth = 0.9f,
                cap = StrokeCap.Round
            )
            // Mainmast & foremast
            drawLine(
                color = Color(0xFFA8998B),
                start = Offset(hb.dx - 0.5f, hb.dy - 19.2f),
                end = Offset(hb.dx - 0.5f, hb.dy - 8.2f),
                strokeWidth = 1.45f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF8C7E74),
                start = Offset(hb.dx + 5.0f, hb.dy - 15.8f),
                end = Offset(hb.dx + 5.0f, hb.dy - 8.2f),
                strokeWidth = 1.05f,
                cap = StrokeCap.Round
            )
            // Masthead gothic crimson pennant
            val pennant = Path().apply {
                moveTo(hb.dx - 0.5f, hb.dy - 19.2f)
                lineTo(hb.dx - 5.2f, hb.dy - 17.8f)
                lineTo(hb.dx - 0.5f, hb.dy - 16.7f)
                close()
            }
            drawPath(pennant, color = Color(0xFFD93B4E))
            // Billowing shadowed ash-parchment main square sail
            val mainSail = Path().apply {
                moveTo(hb.dx - 0.5f, hb.dy - 17.8f)
                quadraticTo(hb.dx + 7.2f, hb.dy - 13.6f, hb.dx + 5.8f, hb.dy - 9.2f)
                lineTo(hb.dx - 0.8f, hb.dy - 9.2f)
                close()
            }
            drawPath(mainSail, color = Color(0xFFD6CBC0))
            drawPath(mainSail, color = Color(0xFF1F1824), style = Stroke(width = 0.85f, join = StrokeJoin.Round))
            // Dark billowing fore-jib sail tinted with resource/crimson heraldry
            val jibSail = Path().apply {
                moveTo(hb.dx - 1.4f, hb.dy - 16.5f)
                quadraticTo(hb.dx - 6.8f, hb.dy - 12.8f, hb.dx - 9.0f, hb.dy - 9.3f)
                lineTo(hb.dx - 1.4f, hb.dy - 9.3f)
                close()
            }
            drawPath(jibSail, color = sailAccent)
            drawPath(jibSail, color = Color(0xFF140F18), style = Stroke(width = 0.8f, join = StrokeJoin.Round))
            // High-sterned dark gothic caravel hull with iron trim & stern castle
            val boatHull = Path().apply {
                moveTo(hb.dx - 11.2f, hb.dy - 9.0f)
                lineTo(hb.dx - 8.2f, hb.dy - 8.4f)
                lineTo(hb.dx + 6.4f, hb.dy - 8.4f)
                lineTo(hb.dx + 9.8f, hb.dy - 10.2f)
                lineTo(hb.dx + 10.6f, hb.dy - 8.0f)
                lineTo(hb.dx + 7.2f, hb.dy - 5.2f)
                lineTo(hb.dx - 7.4f, hb.dy - 5.2f)
                close()
            }
            drawPath(boatHull, color = Color(0xFF1B1520))
            drawPath(boatHull, color = Color(0xFF9C8D9E), style = Stroke(width = 0.9f, join = StrokeJoin.Round))
            // Tiny amber stern lantern dot on the gothic ship
            drawCircle(color = Color(0xFFF3C27A), radius = 1.0f, center = Offset(hb.dx + 8.6f, hb.dy - 8.7f))

            if (res != null) {
                // Crisp forged-iron classic Catan resource seal on left of nameplate + 2:1 ratio on right
                val iconCx = hb.dx - 8.8f
                val iconCy = hb.dy + 8.2f
                drawCircle(color = Color(0xFF120E18), radius = 7.4f, center = Offset(iconCx, iconCy))
                drawCircle(color = sealRingColor, radius = 7.4f, center = Offset(iconCx, iconCy), style = Stroke(width = 1.15f))
                drawGothicResourceSilhouette(resource = res, cx = iconCx, cy = iconCy, radius = 5.4f)

                drawContext.canvas.nativeCanvas.apply {
                    labelPaint.color = android.graphics.Color.rgb(245, 237, 227)
                    labelPaint.textSize = 10.8f
                    drawText(hb.type.ratioLabel, hb.dx + 7.4f, hb.dy + 7.6f, labelPaint)

                    labelPaint.color = android.graphics.Color.rgb(232, 196, 128)
                    labelPaint.textSize = 6.6f
                    drawText(res.shortCode, hb.dx + 7.4f, hb.dy + 15.6f, labelPaint)
                }
            } else {
                drawContext.canvas.nativeCanvas.apply {
                    labelPaint.color = android.graphics.Color.rgb(245, 237, 227)
                    labelPaint.textSize = 11.4f
                    drawText(hb.type.ratioLabel, hb.dx, hb.dy + 6.4f, labelPaint)

                    labelPaint.color = android.graphics.Color.rgb(240, 100, 116)
                    labelPaint.textSize = 10.6f
                    drawText(hb.type.subLabel, hb.dx, hb.dy + 16.2f, labelPaint)
                }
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

        // Forged dark-iron fishing pier pilings anchoring the shoal to its 2 coastal vertices
        listOf(v1, v2).forEach { v ->
            drawLine(
                color = Color(0xFF12161E),
                start = Offset(fg.dx, fg.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 5.2f else 6.2f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = Color(0xFF6B8599).copy(alpha = 0.72f),
                start = Offset(fg.dx, fg.dy),
                end = Offset(v.x, v.y),
                strokeWidth = if (isSea) 2.2f else 2.6f,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.0f, 3.5f), 0f)
            )
        }

        withTransform({
            scale(scaleX = badgeScale, scaleY = badgeScale, pivot = Offset(fg.dx, fg.dy))
        }) {
            // Subtle moonlit abyssal-water ripple halo
            drawCircle(
                color = Color(0xFF1C4252).copy(alpha = 0.28f),
                radius = 25.5f,
                center = Offset(fg.dx, fg.dy)
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.65f),
                radius = 21.8f,
                center = Offset(fg.dx + 1.2f, fg.dy + 2.8f)
            )
            // Smoked obsidian & deep moonlit-teal gothic fishing medallion
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF22333D), Color(0xFF131E26), Color(0xFF0A0F14)),
                    center = Offset(fg.dx - 4f, fg.dy - 5f),
                    radius = 23f
                ),
                radius = 20.5f,
                center = Offset(fg.dx, fg.dy)
            )
            val isHot = fg.number == 6 || fg.number == 8
            drawCircle(
                color = if (isHot) Color(0xFFC92C3D) else Color(0xFF597A8A),
                radius = 20.5f,
                center = Offset(fg.dx, fg.dy),
                style = Stroke(width = 2.8f)
            )
            drawCircle(
                color = Color(0xFF8CAAB8).copy(alpha = 0.34f),
                radius = 17.2f,
                center = Offset(fg.dx, fg.dy),
                style = Stroke(width = 0.9f)
            )

            // Tarnished silver leaping fish silhouette above the roll number
            val fx = fg.dx
            val fy = fg.dy - 9.2f
            val fishBody = Path().apply {
                moveTo(fx - 8.5f, fy)
                quadraticTo(fx - 1.5f, fy - 5.0f, fx + 6.5f, fy)
                quadraticTo(fx - 1.5f, fy + 5.0f, fx - 8.5f, fy)
                close()
            }
            drawPath(fishBody, color = Color(0xFF9EB4C2))
            val fishTail = Path().apply {
                moveTo(fx + 5.6f, fy)
                lineTo(fx + 10.2f, fy - 3.8f)
                lineTo(fx + 10.2f, fy + 3.8f)
                close()
            }
            drawPath(fishTail, color = Color(0xFF7B94A4))
            drawCircle(
                color = Color(0xFF0A0F14),
                radius = 1.1f,
                center = Offset(fx - 4.5f, fy - 0.8f)
            )

            drawContext.canvas.nativeCanvas.apply {
                numberPaint.color = if (isHot) {
                    android.graphics.Color.rgb(240, 88, 104)
                } else {
                    android.graphics.Color.rgb(242, 234, 224)
                }
                numberPaint.textSize = 14.5f
                drawText(fg.number.toString(), fg.dx, fg.dy + 9.2f, numberPaint)

                labelPaint.color = android.graphics.Color.rgb(218, 184, 120)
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
    numberPaint: Paint,
    terrainArtBitmaps: Map<TerrainType, ImageBitmap> = emptyMap(),
    fogArtBitmap: ImageBitmap? = null
) {
    val hexPath = buildPolygonPath(hex.corners)
    val cx = hex.cx
    val cy = hex.cy

    fun computeHexImageBounds(): Pair<IntOffset, IntSize> {
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (pt in hex.corners) {
            if (pt.x < minX) minX = pt.x
            if (pt.x > maxX) maxX = pt.x
            if (pt.y < minY) minY = pt.y
            if (pt.y > maxY) maxY = pt.y
        }
        val pad = 4f
        val dstLeft = (minX - pad).roundToInt()
        val dstTop = (minY - pad).roundToInt()
        val dstW = ((maxX - minX) + pad * 2f).roundToInt().coerceAtLeast(1)
        val dstH = ((maxY - minY) + pad * 2f).roundToInt().coerceAtLeast(1)
        return IntOffset(dstLeft, dstTop) to IntSize(dstW, dstH)
    }

    fun drawClippedBitmapWithVariation(bmp: ImageBitmap) {
        val (dstOffset, dstSize) = computeHexImageBounds()
        val bw = bmp.width
        val bh = bmp.height
        val cropInsetX = ((hex.id * 7) % 3) * (bw / 32)
        val cropInsetY = ((hex.id * 5) % 3) * (bh / 32)
        val srcW = (bw - bw / 14).coerceAtLeast(1)
        val srcH = (bh - bh / 14).coerceAtLeast(1)
        val srcX = cropInsetX.coerceIn(0, (bw - srcW).coerceAtLeast(0))
        val srcY = cropInsetY.coerceIn(0, (bh - srcH).coerceAtLeast(0))
        val flipX = (hex.id % 2 == 1)

        if (flipX) {
            withTransform({
                scale(scaleX = -1f, scaleY = 1f, pivot = Offset(cx, cy))
            }) {
                drawImage(
                    image = bmp,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(srcW, srcH),
                    dstOffset = dstOffset,
                    dstSize = dstSize,
                    filterQuality = FilterQuality.Medium
                )
            }
        } else {
            drawImage(
                image = bmp,
                srcOffset = IntOffset(srcX, srcY),
                srcSize = IntSize(srcW, srcH),
                dstOffset = dstOffset,
                dstSize = dstSize,
                filterQuality = FilterQuality.Medium
            )
        }
    }

    // Uncharted Fog Islands hex: oil-painted storm mist shroud + forged-iron compass ? seal
    if (hex.isFog) {
        clipPath(hexPath) {
            drawPath(
                path = hexPath,
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF283142), Color(0xFF171E2B), Color(0xFF0B0F17)),
                    center = Offset(cx - 8f, cy - 10f),
                    radius = 64f
                )
            )
            if (fogArtBitmap != null) {
                drawClippedBitmapWithVariation(fogArtBitmap)
                drawPath(
                    path = hexPath,
                    brush = Brush.radialGradient(
                        0.0f to Color(0x360A0912),
                        0.68f to Color(0x280A0912),
                        1.0f to Color(0x7408070E),
                        center = Offset(cx, cy),
                        radius = 64f
                    )
                )
            }
            // Forged-iron compass seal for uncharted fog
            drawCircle(
                color = Color.Black.copy(alpha = 0.62f),
                radius = 18.5f,
                center = Offset(cx + 1.2f, cy + 2.4f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF2C2538), Color(0xFF15111D), Color(0xFF0B0910)),
                    center = Offset(cx - 3f, cy - 4f),
                    radius = 20f
                ),
                radius = 17.5f,
                center = Offset(cx, cy)
            )
            drawCircle(
                color = Color(0xFF8C7BA8),
                radius = 17.5f,
                center = Offset(cx, cy),
                style = Stroke(width = 2.0f)
            )
            drawCircle(
                color = Color(0xFFD4B57E).copy(alpha = 0.65f),
                radius = 14.5f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.0f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.5f, 2.5f), 0f))
            )
            drawContext.canvas.nativeCanvas.apply {
                numberPaint.color = android.graphics.Color.rgb(240, 228, 206)
                numberPaint.textSize = 19.5f
                drawText("?", cx, cy + 6.8f, numberPaint)
            }
        }
        drawPath(
            path = hexPath,
            color = Color(0xFF7B6F99).copy(alpha = 0.60f),
            style = Stroke(
                width = 2.2f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
            )
        )
        return
    }

    // Soft directional shadow beneath land & lake hex tiles so tiles feel seated on the gothic board
    if (hex.terrain != TerrainType.SEA) {
        withTransform({ translate(left = 2.0f, top = 3.2f) }) {
            drawPath(path = hexPath, color = Color.Black.copy(alpha = 0.34f))
        }
    }

    // Brooding nocturnal Gothic Dark Fantasy terrain palettes (fallback & biome harmony)
    val gradColors = when (hex.terrain) {
        TerrainType.FOREST -> listOf(Color(0xFF1F402C), Color(0xFF13291C), Color(0xFF0A1710))
        TerrainType.HILLS -> listOf(Color(0xFF703329), Color(0xFF4E211B), Color(0xFF31130F))
        TerrainType.PASTURE -> listOf(Color(0xFF43592D), Color(0xFF2D3E1E), Color(0xFF1B2611))
        TerrainType.FIELDS -> listOf(Color(0xFF826528), Color(0xFF5D4619), Color(0xFF3A2A0D))
        TerrainType.MOUNTAINS -> listOf(Color(0xFF434A59), Color(0xFF292E38), Color(0xFF161921))
        TerrainType.DESERT -> listOf(Color(0xFF5C5042), Color(0xFF40372C), Color(0xFF28221B))
        TerrainType.GOLD -> listOf(Color(0xFF6B4F16), Color(0xFF42300E), Color(0xFF211708))
        TerrainType.SEA -> listOf(Color(0xFF132233), Color(0xFF0A131F), Color(0xFF050A12))
        TerrainType.LAKE -> listOf(Color(0xFF163542), Color(0xFF0D212B), Color(0xFF07131A))
    }

    val paintedBitmap = terrainArtBitmaps[hex.terrain]
    val terrainAccent = gothicTerrainAccent(hex.terrain)

    clipPath(hexPath) {
        drawPath(
            path = hexPath,
            brush = Brush.linearGradient(
                colors = gradColors,
                start = Offset(cx - 54f, cy - 54f),
                end = Offset(cx + 54f, cy + 54f)
            )
        )

        if (paintedBitmap != null) {
            drawClippedBitmapWithVariation(paintedBitmap)

            // Signature biome color harmony glaze so classic Catan terrain colors read instantaneously
            val biomeTint = when (hex.terrain) {
                TerrainType.FOREST -> Color(0xFF16522E).copy(alpha = 0.20f)
                TerrainType.HILLS -> Color(0xFFA63422).copy(alpha = 0.19f)
                TerrainType.PASTURE -> Color(0xFF567D2C).copy(alpha = 0.21f)
                TerrainType.FIELDS -> Color(0xFFBA8B1E).copy(alpha = 0.18f)
                TerrainType.MOUNTAINS -> Color(0xFF3A465C).copy(alpha = 0.16f)
                TerrainType.DESERT -> Color(0xFF6B5A42).copy(alpha = 0.16f)
                TerrainType.GOLD -> Color(0xFFC9921C).copy(alpha = 0.18f)
                TerrainType.LAKE -> Color(0xFF174A5E).copy(alpha = 0.16f)
                TerrainType.SEA -> Color.Transparent
            }
            if (biomeTint != Color.Transparent) {
                drawPath(path = hexPath, color = biomeTint)
            }

            // Subtle gothic obsidian radial vignette so number coins, roads & pieces stay razor sharp
            drawPath(
                path = hexPath,
                brush = Brush.radialGradient(
                    0.0f to Color(0x3A07060B),
                    0.36f to Color(0x1C07060B),
                    0.74f to Color(0x2807060B),
                    1.0f to Color(0x6E07060B),
                    center = Offset(cx, cy),
                    radius = 64f
                )
            )

            // Lake medallion overlay displaying 2 • 3 • 11 • 12 + silver leaping fish on top of the painted gothic lake
            if (hex.terrain == TerrainType.LAKE) {
                drawCircle(color = Color.Black.copy(alpha = 0.62f), radius = 24.5f, center = Offset(cx + 1.2f, cy + 2.4f))
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF20323D), Color(0xFF111C24), Color(0xFF0A0F14)),
                        center = Offset(cx - 4f, cy - 5f),
                        radius = 25f
                    ),
                    radius = 23.2f,
                    center = Offset(cx, cy)
                )
                drawCircle(color = Color(0xFF62B8CC), radius = 23.2f, center = Offset(cx, cy), style = Stroke(width = 2.1f))
                drawCircle(color = Color(0xFFD4A04A).copy(alpha = 0.55f), radius = 20.0f, center = Offset(cx, cy), style = Stroke(width = 0.9f))
                drawContext.canvas.nativeCanvas.apply {
                    numberPaint.color = android.graphics.Color.rgb(242, 234, 224)
                    numberPaint.textSize = 9.8f
                    drawText("2 • 3", cx, cy - 7.0f, numberPaint)
                    drawText("11 • 12", cx, cy + 15.8f, numberPaint)
                }
                drawGothicTerrainSilhouette(TerrainType.LAKE, cx, cy + 2.5f, radius = 8.2f)
            }
        } else if (hex.terrain == TerrainType.SEA) {
            // Ghostly pale silver-moonlit wave crests over storm-black sea
            listOf(-18f to -16f, 16f to -8f, -10f to 16f, 18f to 22f).forEach { (wx, wy) ->
                val wave = Path().apply {
                    moveTo(cx + wx - 14f, cy + wy)
                    quadraticTo(cx + wx - 7f, cy + wy - 3.6f, cx + wx, cy + wy)
                    quadraticTo(cx + wx + 7f, cy + wy - 3.6f, cx + wx + 14f, cy + wy)
                }
                drawPath(wave, color = Color(0xFF9EB4CC).copy(alpha = 0.22f), style = Stroke(width = 1.4f, cap = StrokeCap.Round))
            }
        }

        // Biome-accented gothic forged-iron inner bevel so every terrain reads instantly at any zoom
        drawPath(
            path = hexPath,
            color = if (hex.terrain == TerrainType.SEA) {
                Color(0xFF4E6B8A).copy(alpha = 0.22f)
            } else {
                terrainAccent.copy(alpha = 0.64f)
            },
            style = Stroke(width = if (hex.terrain == TerrainType.SEA) 1.3f else 3.2f)
        )
    }

    // Deep pitch-obsidian tile seam between hexes
    drawPath(
        path = hexPath,
        color = if (hex.terrain == TerrainType.SEA) Color(0xFF0A1421).copy(alpha = 0.68f) else Color(0xFF09070C),
        style = Stroke(width = if (hex.terrain == TerrainType.SEA) 1.3f else 2.2f)
    )

    // Persistent blood-crimson hazard tint on robbed hex
    if (isRobbed) {
        drawPath(
            path = hexPath,
            color = Color(0xFF9E1C2B).copy(alpha = 0.32f)
        )
        drawPath(
            path = hexPath,
            color = Color(0xFFE85664),
            style = Stroke(width = 3.5f)
        )
    }

    // Desert hex without a number chit: subtle recessed gothic desert seal at lower center for instant clarity
    if (hex.terrain == TerrainType.DESERT && hex.number == null) {
        val sealY = cy + 24f
        drawCircle(color = Color.Black.copy(alpha = 0.55f), radius = 10.2f, center = Offset(cx + 1f, sealY + 1.5f))
        drawCircle(color = Color(0xFF141019), radius = 9.6f, center = Offset(cx, sealY))
        drawCircle(color = terrainAccent.copy(alpha = 0.85f), radius = 9.6f, center = Offset(cx, sealY), style = Stroke(width = 1.5f))
        drawGothicTerrainSilhouette(TerrainType.DESERT, cx, sealY, radius = 6.6f)
    }

    // Burnished Bone-Ivory & Forged-Iron Gothic Number Coin + Stamped Classic Catan Terrain Micro-Seal
    val num = hex.number
    if (num != null) {
        val isHot = num == 6 || num == 8
        val liftPx = tokenLift * 4.2f
        val tokenCy = cy - 2.0f - liftPx
        val tokenR = 20.6f + tokenLift * 1.4f

        // Grounded coin drop shadow
        drawCircle(
            color = Color.Black.copy(alpha = (0.72f - tokenLift * 0.16f).coerceIn(0.32f, 0.74f)),
            radius = tokenR + 2.2f + tokenLift * 1.6f,
            center = Offset(cx + 1.8f + tokenLift * 1.6f, cy + 1.4f + tokenLift * 2.2f)
        )

        // Outer dark forged-iron coin collar
        drawCircle(
            color = Color(0xFF17121E),
            radius = tokenR + 1.4f,
            center = Offset(cx, tokenCy)
        )

        // Inner burnished bone-ivory metallic face (high contrast against dark oil-painted hexes)
        if (isRobbed) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4A1822), Color(0xFF2B0E15), Color(0xFF19070B)),
                    center = Offset(cx - 4f, tokenCy - 4f),
                    radius = tokenR + 4f
                ),
                radius = tokenR - 1.4f,
                center = Offset(cx, tokenCy)
            )
        } else {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (tokenLift > 0.05f) {
                        listOf(Color(0xFFFBF3E2), Color(0xFFE7D7BA), Color(0xFFC5AE89))
                    } else {
                        listOf(Color(0xFFEFE6D6), Color(0xFFD6C7AE), Color(0xFFAE9C82))
                    },
                    center = Offset(cx - 5.5f, tokenCy - 6.0f),
                    radius = tokenR + 5f
                ),
                radius = tokenR - 1.4f,
                center = Offset(cx, tokenCy)
            )
        }

        // Forged metallic rim & engraved inner ring
        val ringStroke = when {
            isRobbed -> Color(0xFFE85664)
            tokenLift > 0.05f -> Color(0xFFE2B454)
            isHot -> Color(0xFFBA2436)
            else -> Color(0xFF5D5069)
        }
        drawCircle(
            color = ringStroke,
            radius = tokenR + 0.4f,
            center = Offset(cx, tokenCy),
            style = Stroke(width = if (isRobbed || tokenLift > 0.05f) 2.7f else 2.2f)
        )
        drawCircle(
            color = if (isRobbed) Color(0x55FF8896) else Color(0xFF3E3347).copy(alpha = 0.55f),
            radius = tokenR - 3.0f,
            center = Offset(cx, tokenCy),
            style = Stroke(width = 0.9f)
        )
        // Four tiny forged iron compass rivets around the gothic coin rim
        for (i in 0 until 4) {
            val angle = i * (PI / 2.0) + (PI / 4.0)
            val rx = cx + cos(angle).toFloat() * (tokenR - 0.1f)
            val ry = tokenCy + sin(angle).toFloat() * (tokenR - 0.1f)
            drawCircle(color = Color(0xFFE2D4C0).copy(alpha = 0.78f), radius = 0.85f, center = Offset(rx, ry))
        }

        val tokenLetter = TOKEN_LETTER[num] ?: ""
        drawContext.canvas.nativeCanvas.apply {
            val inkColor = when {
                isRobbed -> android.graphics.Color.rgb(252, 132, 144)
                isHot -> android.graphics.Color.rgb(176, 22, 40)
                else -> android.graphics.Color.rgb(22, 17, 28)
            }
            if (tokenLetter.isNotEmpty()) {
                numberPaint.color = inkColor
                numberPaint.textSize = 6.4f
                drawText(tokenLetter, cx, tokenCy - 10.6f, numberPaint)
            }
            numberPaint.color = inkColor
            numberPaint.textSize = if (isHot) 18.6f else 16.6f
            drawText(num.toString(), cx, tokenCy + 4.8f, numberPaint)
        }

        // Probability pips
        val pipCount = PIPS[num] ?: 0
        val spacing = 4.3f
        val startX = cx - ((pipCount - 1) * spacing) / 2f
        val pipColor = when {
            isRobbed -> Color(0xFFFC8490)
            isHot -> Color(0xFFB01628)
            else -> Color(0xFF362D3E)
        }
        for (p in 0 until pipCount) {
            drawCircle(
                color = pipColor,
                radius = 1.45f,
                center = Offset(startX + p * spacing, tokenCy + 11.4f)
            )
        }

        // Stamped Classic Catan Terrain Micro-Seal tucked on the lower coin bezel for instant recognition
        val sealR = 8.4f
        val sealCy = tokenCy + tokenR + 2.8f
        drawCircle(
            color = Color.Black.copy(alpha = 0.64f),
            radius = sealR + 1.0f,
            center = Offset(cx + 0.8f, sealCy + 1.5f)
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF241E2C), Color(0xFF100C15)),
                center = Offset(cx - 2f, sealCy - 2f),
                radius = sealR + 2f
            ),
            radius = sealR,
            center = Offset(cx, sealCy)
        )
        drawCircle(
            color = terrainAccent,
            radius = sealR,
            center = Offset(cx, sealCy),
            style = Stroke(width = 1.45f)
        )
        drawGothicTerrainSilhouette(
            terrain = hex.terrain,
            cx = cx,
            cy = sealCy,
            radius = 5.9f
        )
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
        // Gothic Steep-Pitched Manor Settlement Piece (vivid player hue + dark iron trim + candlelit lancet arch)
        val houseSilhouette = Path().apply {
            moveTo(x - 10.8f, y + 9.4f)
            lineTo(x - 10.8f, y - 1.2f)
            lineTo(x - 1.8f, y - 13.0f)
            lineTo(x + 7.2f, y - 10.2f)
            lineTo(x + 11.8f, y - 2.4f)
            lineTo(x + 11.8f, y + 7.4f)
            lineTo(x + 3.2f, y + 9.4f)
            close()
        }
        drawPath(
            path = houseSilhouette,
            color = outlineInk,
            style = Stroke(width = 5.4f, join = StrokeJoin.Round)
        )
        val frontFace = Path().apply {
            moveTo(x - 10.8f, y + 9.4f)
            lineTo(x - 10.8f, y - 1.2f)
            lineTo(x - 1.8f, y - 13.0f)
            lineTo(x + 3.2f, y - 1.2f)
            lineTo(x + 3.2f, y + 9.4f)
            close()
        }
        drawPath(frontFace, color = pal.color)
        val roofSlope = Path().apply {
            moveTo(x - 1.8f, y - 13.0f)
            lineTo(x + 7.2f, y - 10.2f)
            lineTo(x + 11.8f, y - 2.4f)
            lineTo(x + 3.2f, y - 1.2f)
            close()
        }
        drawPath(roofSlope, color = pal.light)
        val sideWall = Path().apply {
            moveTo(x + 3.2f, y - 1.2f)
            lineTo(x + 11.8f, y - 2.4f)
            lineTo(x + 11.8f, y + 7.4f)
            lineTo(x + 3.2f, y + 9.4f)
            close()
        }
        drawPath(sideWall, color = pal.roof)
        // Gothic arched candlelit doorway/window on front facade
        val lancet = Path().apply {
            moveTo(x - 5.4f, y + 6.4f)
            lineTo(x - 5.4f, y + 1.4f)
            quadraticTo(x - 3.6f, y - 1.8f, x - 1.8f, y + 1.4f)
            lineTo(x - 1.8f, y + 6.4f)
            close()
        }
        drawPath(lancet, color = Color(0xFF1A121C))
        drawPath(lancet, color = Color(0xFFF6D28B).copy(alpha = 0.85f), style = Stroke(width = 0.9f))
        // Crisp tarnished-iron contour & corner bevel
        drawPath(houseSilhouette, color = pal.dark, style = Stroke(width = 1.5f, join = StrokeJoin.Round))
        drawLine(
            color = pal.dark.copy(alpha = 0.78f),
            start = Offset(x + 3.2f, y - 1.2f),
            end = Offset(x + 3.2f, y + 9.4f),
            strokeWidth = 1.25f
        )
        // Moonlit forged ridge highlight
        val ridgeHighlight = Path().apply {
            moveTo(x - 10.0f, y - 1.4f)
            lineTo(x - 1.8f, y - 12.1f)
            lineTo(x + 6.8f, y - 9.5f)
        }
        drawPath(
            path = ridgeHighlight,
            color = Color(0xFFF2EAE0).copy(alpha = 0.84f),
            style = Stroke(width = 1.5f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    } else {
        // Gothic Citadel Keep City Piece (Steep Spire Tower + Lower Hall + Twin Candlelit Lancet Windows)
        val citySilhouette = Path().apply {
            moveTo(x - 14.8f, y + 10.0f)
            lineTo(x - 14.8f, y - 10.8f)
            lineTo(x - 8.0f, y - 21.4f)
            lineTo(x + 0.2f, y - 18.6f)
            lineTo(x + 4.4f, y - 10.2f)
            lineTo(x + 4.4f, y - 4.6f)
            lineTo(x + 11.4f, y - 7.4f)
            lineTo(x + 15.8f, y - 1.0f)
            lineTo(x + 15.8f, y + 8.0f)
            lineTo(x + 7.8f, y + 10.0f)
            close()
        }
        drawPath(
            path = citySilhouette,
            color = outlineInk,
            style = Stroke(width = 5.6f, join = StrokeJoin.Round)
        )
        drawPath(citySilhouette, color = pal.color)
        val towerRoof = Path().apply {
            moveTo(x - 8.0f, y - 21.4f)
            lineTo(x + 0.2f, y - 18.6f)
            lineTo(x + 4.4f, y - 10.2f)
            lineTo(x - 2.8f, y - 10.8f)
            close()
        }
        drawPath(towerRoof, color = pal.light)
        val towerSide = Path().apply {
            moveTo(x - 2.8f, y - 10.8f)
            lineTo(x + 4.4f, y - 10.2f)
            lineTo(x + 4.4f, y + 10.0f)
            lineTo(x - 2.8f, y + 10.0f)
            close()
        }
        drawPath(towerSide, color = pal.roof)
        val wingRoof = Path().apply {
            moveTo(x + 4.4f, y - 4.6f)
            lineTo(x + 11.4f, y - 7.4f)
            lineTo(x + 15.8f, y - 1.0f)
            lineTo(x + 7.8f, y - 0.6f)
            close()
        }
        drawPath(wingRoof, color = pal.light)
        val wingSide = Path().apply {
            moveTo(x + 7.8f, y - 0.6f)
            lineTo(x + 15.8f, y - 1.0f)
            lineTo(x + 15.8f, y + 8.0f)
            lineTo(x + 7.8f, y + 10.0f)
            close()
        }
        drawPath(wingSide, color = pal.roof)
        // Twin candlelit gothic lancet windows on keep tower
        listOf(-10.8f to -5.4f, -6.8f to -5.4f).forEach { (wx, wy) ->
            drawRoundRect(
                color = Color(0xFF19121D),
                topLeft = Offset(x + wx, y + wy),
                size = Size(2.4f, 6.2f),
                cornerRadius = CornerRadius(1.2f, 1.2f)
            )
            drawLine(
                color = Color(0xFFF6D28B).copy(alpha = 0.88f),
                start = Offset(x + wx + 1.2f, y + wy + 1.1f),
                end = Offset(x + wx + 1.2f, y + wy + 5.1f),
                strokeWidth = 1.0f,
                cap = StrokeCap.Round
            )
        }
        // Crisp contour & vertical masonry seam lines
        drawPath(citySilhouette, color = pal.dark, style = Stroke(width = 1.55f, join = StrokeJoin.Round))
        drawLine(pal.dark.copy(alpha = 0.78f), Offset(x - 2.8f, y - 10.8f), Offset(x - 2.8f, y + 10.0f), 1.25f)
        drawLine(pal.dark.copy(alpha = 0.78f), Offset(x + 7.8f, y - 0.6f), Offset(x + 7.8f, y + 10.0f), 1.25f)
        // Moonlit forged-iron spire highlights
        val crownHighlight = Path().apply {
            moveTo(x - 14.0f, y - 10.8f)
            lineTo(x - 8.0f, y - 20.4f)
            lineTo(x - 0.1f, y - 17.8f)
            moveTo(x + 4.8f, y - 4.6f)
            lineTo(x + 11.2f, y - 6.6f)
            lineTo(x + 15.0f, y - 1.3f)
        }
        drawPath(
            path = crownHighlight,
            color = Color(0xFFF0E6D8).copy(alpha = 0.76f),
            style = Stroke(width = 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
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
            // Deep obsidian shadow cast beneath the hooded figure
            drawOval(
                color = Color.Black.copy(alpha = 0.72f),
                topLeft = Offset(-14f, 9.8f),
                size = Size(29.5f, 10.2f)
            )
        }
        // Gothic Hooded Obsidian & Blood-Crimson Robber Pawn
        // Blackened forged-iron base flange
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF4B4254), Color(0xFF221D28), Color(0xFF0E0B12))
            ),
            topLeft = Offset(-12.4f, 7.6f),
            size = Size(24.8f, 8.8f)
        )
        drawOval(
            color = Color(0xFF09070C),
            topLeft = Offset(-12.4f, 7.6f),
            size = Size(24.8f, 8.8f),
            style = Stroke(width = 1.6f)
        )
        // Draped gothic cloak body
        val cloakBody = Path().apply {
            moveTo(-10.8f, 11.0f)
            quadraticTo(-9.0f, -0.5f, -5.8f, -8.2f)
            lineTo(5.8f, -8.2f)
            quadraticTo(9.0f, -0.5f, 10.8f, 11.0f)
            close()
        }
        drawPath(
            path = cloakBody,
            brush = Brush.horizontalGradient(
                listOf(Color(0xFF3E3547), Color(0xFF1B1622), Color(0xFF0B080F))
            )
        )
        drawPath(cloakBody, color = Color(0xFF09070C), style = Stroke(width = 1.6f, join = StrokeJoin.Round))

        // Blood-crimson mantle collar trim
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(Color(0xFFC92C3D), Color(0xFF8C1624), Color(0xFF470B13))
            ),
            topLeft = Offset(-7.2f, -10.2f),
            size = Size(14.4f, 4.8f)
        )
        drawOval(
            color = Color(0xFF09070C),
            topLeft = Offset(-7.2f, -10.2f),
            size = Size(14.4f, 4.8f),
            style = Stroke(width = 1.1f)
        )

        // Pointed gothic hood cowl & shadowed interior face
        val hoodCowl = Path().apply {
            moveTo(0f, -25.2f)
            quadraticTo(8.8f, -20.5f, 7.6f, -10.2f)
            lineTo(-7.6f, -10.2f)
            quadraticTo(-8.8f, -20.5f, 0f, -25.2f)
            close()
        }
        drawPath(
            path = hoodCowl,
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF473E52), Color(0xFF1F1A26), Color(0xFF0C0910)),
                center = Offset(-2.4f, -18.5f),
                radius = 12f
            )
        )
        drawPath(hoodCowl, color = Color(0xFF09070C), style = Stroke(width = 1.5f, join = StrokeJoin.Round))
        // Pitch-black hood shadow recess + faint moonlight rim
        drawOval(
            color = Color(0xFF050407),
            topLeft = Offset(-3.8f, -19.2f),
            size = Size(7.6f, 8.6f)
        )
        drawLine(
            color = Color(0xFFDAD0C5).copy(alpha = 0.34f),
            start = Offset(-5.6f, 6.2f),
            end = Offset(-3.2f, -5.2f),
            strokeWidth = 1.6f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFDAD0C5).copy(alpha = 0.42f),
            start = Offset(-0.6f, -24.2f),
            end = Offset(-5.4f, -15.4f),
            strokeWidth = 1.3f,
            cap = StrokeCap.Round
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
    // Moonlit silver-slate sea lane wake
    drawLine(
        color = Color(0xFF9EB4CC).copy(alpha = 0.36f),
        start = Offset(x1, y1),
        end = Offset(x2, y2),
        strokeWidth = 5.6f,
        cap = StrokeCap.Round,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f)
    )
    // Grounded drop shadow beneath dark-timber gothic galleon
    drawOval(
        color = Color.Black.copy(alpha = (0.56f - lift * 0.018f).coerceIn(0.22f, 0.58f)),
        topLeft = Offset(mx - 12.5f + 1.8f + lift * 0.2f, my + 4.5f + lift * 0.14f),
        size = Size(25f + lift * 0.25f, 8.0f)
    )
    val sy = my - lift
    // High-sterned charred-oak & iron gothic galleon hull
    val hull = Path().apply {
        moveTo(mx - 13.0f, sy + 1.5f)
        lineTo(mx - 9.0f, sy + 2.2f)
        lineTo(mx + 8.5f, sy + 2.2f)
        lineTo(mx + 12.6f, sy - 0.5f)
        lineTo(mx + 9.2f, sy + 7.8f)
        lineTo(mx - 9.0f, sy + 7.8f)
        close()
    }
    drawPath(hull, color = Color(0xFF0A080E), style = Stroke(width = 4.4f, join = StrokeJoin.Round))
    drawPath(hull, color = Color(0xFF281F2E))
    drawPath(hull, color = Color(0xFFA899B2), style = Stroke(width = 1.15f, join = StrokeJoin.Round))
    // Tiny warm lantern dot on stern castle
    drawCircle(color = Color(0xFFF4C578), radius = 1.25f, center = Offset(mx + 10.6f, sy + 1.2f))

    // Forged mast & billowing player-colored gothic sail
    drawLine(Color(0xFF0A080E), Offset(mx - 0.5f, sy + 2f), Offset(mx - 0.5f, sy - 14.5f), strokeWidth = 3.2f)
    drawLine(Color(0xFFC2B4C9), Offset(mx - 0.5f, sy + 2f), Offset(mx - 0.5f, sy - 14.5f), strokeWidth = 1.3f)
    val sail = Path().apply {
        moveTo(mx - 0.5f, sy - 13.8f)
        quadraticTo(mx + 11.5f, sy - 7.5f, mx + 10.8f, sy + 0.8f)
        lineTo(mx - 0.5f, sy + 0.8f)
        close()
    }
    drawPath(sail, color = pal.outline, style = Stroke(width = 3.2f, join = StrokeJoin.Round))
    drawPath(sail, color = pal.color)
    drawPath(sail, color = Color(0xFFF2EAE0).copy(alpha = 0.82f), style = Stroke(width = 1.1f, join = StrokeJoin.Round))
    // Tiny heraldic masthead pennant
    val pennant = Path().apply {
        moveTo(mx - 0.5f, sy - 14.5f)
        lineTo(mx - 6.2f, sy - 12.8f)
        lineTo(mx - 0.5f, sy - 11.4f)
        close()
    }
    drawPath(pennant, color = pal.light)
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
                color = Color.Black.copy(alpha = 0.62f),
                topLeft = Offset(-16.5f, 6.5f),
                size = Size(34f, 10.5f)
            )
        }
        // Sinister black-iron dreadnought hull with crimson waterline bevel
        val hull = Path().apply {
            moveTo(-17.5f, 1.2f)
            lineTo(-12.5f, 2.2f)
            lineTo(12.0f, 2.2f)
            lineTo(17.2f, -1.6f)
            lineTo(12.5f, 10.2f)
            lineTo(-12.0f, 10.2f)
            close()
        }
        drawPath(hull, color = Color(0xFF08060B), style = Stroke(width = 4.0f, join = StrokeJoin.Round))
        drawPath(hull, color = Color(0xFF19131F))
        drawPath(hull, color = Color(0xFFD93B4E), style = Stroke(width = 1.65f, join = StrokeJoin.Round))
        drawCircle(color = Color(0xFFF5B962), radius = 1.5f, center = Offset(14.5f, 0.8f))

        // Tall iron mast & crimson-black tattered mainsail
        drawLine(Color(0xFF0A080E), Offset(-1f, 2.2f), Offset(-1f, -20f), strokeWidth = 3.6f)
        drawLine(Color(0xFF8C7D94), Offset(-1f, 2.2f), Offset(-1f, -20f), strokeWidth = 1.3f)
        val sail = Path().apply {
            moveTo(-1f, -18.5f)
            quadraticTo(16f, -12.5f, 14f, -1.2f)
            lineTo(-1f, -2.5f)
            close()
        }
        drawPath(sail, color = Color(0xFF7F1222))
        drawPath(sail, color = Color(0xFFF2B6BE), style = Stroke(width = 1.25f, join = StrokeJoin.Round))
        // Crossed bone-ivory cutlasses emblem
        drawLine(Color(0xFFF5ECE0), Offset(3.0f, -13.2f), Offset(9.4f, -6.8f), strokeWidth = 1.7f, cap = StrokeCap.Round)
        drawLine(Color(0xFFF5ECE0), Offset(9.4f, -13.2f), Offset(3.0f, -6.8f), strokeWidth = 1.7f, cap = StrokeCap.Round)
        // Crimson masthead streamer
        val flag = Path().apply {
            moveTo(-1f, -20.0f)
            lineTo(-9.5f, -17.6f)
            lineTo(-1f, -15.6f)
            close()
        }
        drawPath(flag, color = Color(0xFFD93B4E))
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
        color = Color.Black.copy(alpha = (0.55f - lift * 0.015f).coerceIn(0.20f, 0.56f)),
        radius = 23.0f * scale,
        center = Offset(x + 1.8f + lift * 0.18f, y + 3.2f + lift * 0.12f),
        style = Stroke(width = 5.4f)
    )
    val wy = y + 1f - lift
    val r = 21.8f * scale
    // Dark obsidian stone bastion base ring
    drawCircle(
        color = Color(0xFF0D0A12),
        radius = r,
        center = Offset(x, wy),
        style = Stroke(width = 6.2f)
    )
    drawCircle(
        color = Color(0xFF473E52),
        radius = r,
        center = Offset(x, wy),
        style = Stroke(width = 3.6f)
    )
    // 8 gothic battlements / merlons around the bastion perimeter
    for (i in 0 until 8) {
        val angle = i * (PI / 4.0)
        val bx = x + cos(angle).toFloat() * (r + 1.2f)
        val by = wy + sin(angle).toFloat() * (r + 1.2f)
        drawCircle(color = Color(0xFF0D0A12), radius = 3.1f * scale, center = Offset(bx, by))
        drawCircle(color = Color(0xFFB3A6BA), radius = 2.0f * scale, center = Offset(bx, by))
    }
    // Vivid player-colored inner heraldic band
    drawCircle(
        color = pal.color,
        radius = 18.2f * scale,
        center = Offset(x, wy),
        style = Stroke(width = 2.0f)
    )
}

private fun DrawScope.drawMetropolisSpire(x: Float, y: Float, track: CityImprovementTrack) {
    // Tall gothic cathedral-spire crown above the city keep
    val crown = Path().apply {
        moveTo(x - 12.2f, y - 16.5f)
        lineTo(x - 11.4f, y - 26.8f)
        lineTo(x - 6.2f, y - 21.6f)
        lineTo(x, y - 34.5f)
        lineTo(x + 6.2f, y - 21.6f)
        lineTo(x + 11.4f, y - 26.8f)
        lineTo(x + 12.2f, y - 16.5f)
        close()
    }
    drawPath(crown, color = Color(0xFF0B0810), style = Stroke(width = 4.6f, join = StrokeJoin.Round))
    drawPath(crown, color = track.accentColor)
    drawPath(crown, color = Color(0xFFF6ECD8), style = Stroke(width = 1.45f, join = StrokeJoin.Round))
    // Jewel crest at the base of the central spire
    drawCircle(color = Color(0xFF140F1C), radius = 3.0f, center = Offset(x, y - 21.2f))
    drawCircle(color = Color(0xFFFFF3C4), radius = 1.6f, center = Offset(x, y - 21.2f))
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
    // Grounded directional shadow under the gothic knight shield token
    drawOval(
        color = Color.Black.copy(alpha = (0.58f - lift * 0.02f).coerceIn(0.22f, 0.60f)),
        topLeft = Offset(x - 14.0f + 1.8f + lift * 0.22f, y - 7.5f + 5.5f + lift * 0.16f),
        size = Size(28f, 22f)
    )
    withTransform({
        translate(left = x, top = y - lift)
        scale(scaleX = scale * flipScaleX, scaleY = scale, pivot = Offset.Zero)
        translate(left = -x, top = -y)
    }) {
        // Molten antique-gold battle aura when knight is active
        if (knight.isActive) {
            drawCircle(
                color = Color(0xFFEAB308).copy(alpha = 0.26f),
                radius = 18.2f,
                center = Offset(x, y)
            )
            drawCircle(
                color = Color(0xFFF5CA52),
                radius = 16.8f,
                center = Offset(x, y),
                style = Stroke(width = 2.2f)
            )
        }
        // Pointed gothic helm crest crowning the knight medallion
        val helmCrest = Path().apply {
            moveTo(x - 5.5f, y - 11.0f)
            lineTo(x, y - 17.8f)
            lineTo(x + 5.5f, y - 11.0f)
            close()
        }
        drawPath(helmCrest, color = Color(0xFF0A080E), style = Stroke(width = 3.0f, join = StrokeJoin.Round))
        drawPath(helmCrest, color = if (knight.isActive) Color(0xFFE6BE67) else Color(0xFF6B6075))

        // Forged dark-iron riveted shield medallion with vivid player core
        drawCircle(color = pal.outline, radius = 14.0f, center = Offset(x, y))
        drawCircle(
            color = if (knight.isActive) pal.color else pal.dark,
            radius = 11.4f,
            center = Offset(x, y)
        )
        drawCircle(
            color = if (knight.isActive) Color(0xFFF6E7C4) else Color(0xFF867C91),
            radius = 11.4f,
            center = Offset(x, y),
            style = Stroke(width = 1.8f)
        )
        // Four tiny shield rivets
        for (i in 0 until 4) {
            val angle = i * (PI / 2.0) + (PI / 4.0)
            drawCircle(
                color = if (knight.isActive) Color(0xFFFBF3E0) else Color(0xFF9C92A8),
                radius = 0.9f,
                center = Offset(x + cos(angle).toFloat() * 12.6f, y + sin(angle).toFloat() * 12.6f)
            )
        }
        drawContext.canvas.nativeCanvas.apply {
            val isLightFill = knight.isActive && pal.color == TokenColor.WHITE.color
            labelPaint.color = if (isLightFill) android.graphics.Color.rgb(24, 19, 30) else android.graphics.Color.WHITE
            labelPaint.textSize = 12.2f
            drawText(knight.strength.toString(), x, y + 4.4f, labelPaint)
        }
    }
}

private fun DrawScope.drawMerchantFigurine(x: Float, y: Float, pal: PlayerPalette) {
    // Grounded shadow beneath hooded gothic merchant
    drawOval(
        color = Color.Black.copy(alpha = 0.56f),
        topLeft = Offset(x - 10.5f, y + 5.2f),
        size = Size(21f, 7.5f)
    )
    // Flowing dark obsidian & antique-gold guild cloak
    val cloak = Path().apply {
        moveTo(x, y - 14.5f)
        lineTo(x + 9.5f, y + 8.5f)
        lineTo(x - 9.5f, y + 8.5f)
        close()
    }
    drawPath(cloak, color = Color(0xFF0A080E), style = Stroke(width = 4.2f, join = StrokeJoin.Round))
    drawPath(cloak, color = Color(0xFF281D2E))
    // Gold-embroidered guild stole down center of cloak
    drawLine(
        color = Color(0xFFE6B655),
        start = Offset(x, y - 9.5f),
        end = Offset(x, y + 7.5f),
        strokeWidth = 2.8f,
        cap = StrokeCap.Round
    )
    drawPath(cloak, color = Color(0xFFD9A854), style = Stroke(width = 1.35f, join = StrokeJoin.Round))
    // Player-colored hooded crown crest
    drawCircle(color = Color(0xFF0A080E), radius = 5.4f, center = Offset(x, y - 14.0f))
    drawCircle(color = pal.color, radius = 4.2f, center = Offset(x, y - 14.0f))
    drawCircle(color = Color(0xFFF6E7C4), radius = 4.2f, center = Offset(x, y - 14.0f), style = Stroke(width = 1.1f))
    // Warm flickering lantern glow at the merchant's right hand
    drawCircle(color = Color(0xFFF5B942).copy(alpha = 0.35f), radius = 5.2f, center = Offset(x + 8.5f, y - 0.5f))
    drawCircle(color = Color(0xFFFFE6A3), radius = 2.0f, center = Offset(x + 8.5f, y - 0.5f))
}

