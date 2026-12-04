package com.example.domain

import com.example.model.BoardEdge
import com.example.model.BoardMode
import com.example.model.BoardRandomizerConfig
import com.example.model.BoardVertex
import com.example.model.CX
import com.example.model.CY
import com.example.model.EdgeTerrain
import com.example.model.ExpansionMode
import com.example.model.FishingGroundAnchor
import com.example.model.GameBoard
import com.example.model.HEX_R
import com.example.model.HarborAnchor
import com.example.model.HarborType
import com.example.model.HexTile
import com.example.model.PointF2D
import com.example.model.SeafarersScenario
import com.example.model.TerrainType
import com.example.model.TradersVariantConfig
import com.example.model.VIEW_H
import com.example.model.VIEW_W
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

object BoardGenerator {

    // Axial coordinates in counter-clockwise spiral from outer corner inward (19 hexes)
    private val SPIRAL_COORDS = listOf(
        0 to -2, -1 to -1, -2 to 0, -2 to 1, -2 to 2, -1 to 2, 0 to 2, 1 to 1, 2 to 0, 2 to -1, 2 to -2, 1 to -2,
        0 to -1, -1 to 0, -1 to 1, 0 to 1, 1 to 0, 1 to -1, 0 to 0
    )

    // 37-hex axial radius-3 archipelago coordinates
    private val ARCHIPELAGO_COORDS: List<Pair<Int, Int>> = buildList {
        for (r in -3..3) {
            for (q in -3..3) {
                if (abs(q + r) <= 3) {
                    add(q to r)
                }
            }
        }
    }

    // Heading for New Shores: Mainland (Island 1: 15 hexes) + NE Gold Isle (Island 2: 3 hexes) + SE Gold Isle (Island 3: 3 hexes)
    private val NEW_SHORES_ISLAND_BY_COORD: Map<Pair<Int, Int>, Int> = mapOf(
        // Mainland (Island 1)
        (-1 to -2) to 1, (0 to -2) to 1,
        (-2 to -1) to 1, (-1 to -1) to 1, (0 to -1) to 1,
        (-3 to 0) to 1, (-2 to 0) to 1, (-1 to 0) to 1, (0 to 0) to 1,
        (-3 to 1) to 1, (-2 to 1) to 1, (-1 to 1) to 1,
        (-3 to 2) to 1, (-2 to 2) to 1, (-1 to 2) to 1,
        // NE Offshore Island (Island 2)
        (2 to -2) to 2, (3 to -2) to 2, (2 to -1) to 2,
        // SE Offshore Island (Island 3)
        (1 to 1) to 3, (2 to 1) to 3, (1 to 2) to 3
    )

    private val NEW_SHORES_GOLD_COORDS = setOf(3 to -2, 2 to 1)
    private val NEW_SHORES_DESERT_COORD = -1 to 0
    private val NEW_SHORES_PIRATE_COORD = 1 to 0

    // Four Islands: 4 distinct 5-hex islands separated by open straits (20 land hexes total)
    private val FOUR_ISLANDS_BY_COORD: Map<Pair<Int, Int>, Int> = mapOf(
        // NW Island (Island 1)
        (-1 to -2) to 1, (0 to -2) to 1, (-2 to -1) to 1, (-1 to -1) to 1, (-3 to 0) to 1,
        // NE Island (Island 2)
        (2 to -3) to 2, (3 to -3) to 2, (2 to -2) to 2, (3 to -2) to 2, (2 to -1) to 2,
        // SW Island (Island 3)
        (-3 to 2) to 3, (-2 to 2) to 3, (-3 to 3) to 3, (-2 to 3) to 3, (-1 to 2) to 3,
        // SE Island (Island 4)
        (1 to 1) to 4, (2 to 1) to 4, (1 to 2) to 4, (0 to 3) to 4, (3 to 0) to 4
    )

    private val FOUR_ISLANDS_GOLD_COORDS = setOf(3 to -3, 0 to 3)
    private val FOUR_ISLANDS_DESERT_COORD = -1 to -1
    private val FOUR_ISLANDS_PIRATE_COORD = 0 to 0

    // The Fog Islands: West Starting Island (8 hexes) + East Starting Island (8 hexes) + Central 9-hex Fog Bank
    private val FOG_ISLANDS_START_BY_COORD: Map<Pair<Int, Int>, Int> = mapOf(
        // West Starting Island (Island 1)
        (-2 to -1) to 1,
        (-3 to 0) to 1, (-2 to 0) to 1,
        (-3 to 1) to 1, (-2 to 1) to 1,
        (-3 to 2) to 1, (-2 to 2) to 1,
        (-3 to 3) to 1,
        // East Starting Island (Island 2 — symmetric mirror)
        (3 to -3) to 2,
        (2 to -2) to 2, (3 to -2) to 2,
        (2 to -1) to 2, (3 to -1) to 2,
        (2 to 0) to 2, (3 to 0) to 2,
        (2 to 1) to 2
    )
    private val FOG_ISLANDS_FOG_COORDS: Set<Pair<Int, Int>> = setOf(
        0 to -3, 1 to -3,
        0 to -2,
        0 to -1,
        0 to 0,
        0 to 1,
        0 to 2,
        -1 to 3, 0 to 3
    )
    private val FOG_ISLANDS_DESERT_COORD = -2 to 0
    private val FOG_ISLANDS_PIRATE_COORD = 1 to -1

    // Through the Desert: Mainland Homeland (11 hexes) + 3-hex Desert Band + Northern Oasis Strip (4 hexes) + 2 Offshore Isles
    private val THROUGH_DESERT_ISLAND_BY_COORD: Map<Pair<Int, Int>, Int> = mapOf(
        // Mainland Homeland (Island 1 — 11 resource hexes + 3 desert barrier hexes)
        (-2 to -1) to 1, (-1 to -1) to 1, (0 to -1) to 1,
        (-3 to 0) to 1, (-2 to 0) to 1, (-1 to 0) to 1, (0 to 0) to 1,
        (-3 to 1) to 1, (-2 to 1) to 1, (-1 to 1) to 1,
        (-3 to 2) to 1,
        // Great 3-Hex Desert Barrier (Island 1 — must cross overland or sail around!)
        (-1 to -2) to 1, (0 to -2) to 1, (1 to -2) to 1,
        // Northern Oasis Strip Beyond the Desert (Island 2 — +2 VP foreign discovery!)
        (0 to -3) to 2, (1 to -3) to 2, (2 to -3) to 2, (3 to -3) to 2,
        // SE Gold Isle (Island 3 — +2 VP)
        (2 to -1) to 3, (3 to -1) to 3, (2 to 0) to 3,
        // South Spice Isle (Island 4 — +2 VP)
        (-1 to 3) to 4, (0 to 3) to 4, (1 to 2) to 4
    )
    private val THROUGH_DESERT_DESERT_COORDS = setOf(-1 to -2, 0 to -2, 1 to -2)
    private val THROUGH_DESERT_GOLD_COORDS = setOf(2 to -3, 3 to -1)
    private val THROUGH_DESERT_PIRATE_COORD = 1 to 0

    // The Forgotten Tribe: Central Mainland (11 hexes) ringed by 4 outer Sanctuary Islets (2 hexes each)
    private val FORGOTTEN_TRIBE_ISLAND_BY_COORD: Map<Pair<Int, Int>, Int> = mapOf(
        // Central Mainland (Island 1)
        (-1 to -1) to 1, (0 to -1) to 1, (1 to -1) to 1,
        (-2 to 0) to 1, (-1 to 0) to 1, (0 to 0) to 1, (1 to 0) to 1, (2 to 0) to 1,
        (-1 to 1) to 1, (0 to 1) to 1, (1 to 1) to 1,
        // North Sanctuary Islet (Island 2)
        (0 to -3) to 2, (1 to -3) to 2,
        // NE Sanctuary Islet (Island 3)
        (3 to -3) to 3, (3 to -2) to 3,
        // South Sanctuary Islet (Island 4)
        (-1 to 3) to 4, (0 to 3) to 4,
        // SW Sanctuary Islet (Island 5)
        (-3 to 2) to 5, (-3 to 3) to 5
    )
    private val FORGOTTEN_TRIBE_GOLD_COORDS = setOf(1 to -3, 3 to -2, -1 to 3, -3 to 2)
    private val FORGOTTEN_TRIBE_DESERT_COORD = 0 to 0
    private val FORGOTTEN_TRIBE_PIRATE_COORD = -1 to -2

    private val TERRAIN_BAG = listOf(
        TerrainType.FOREST, TerrainType.FOREST, TerrainType.FOREST, TerrainType.FOREST,
        TerrainType.PASTURE, TerrainType.PASTURE, TerrainType.PASTURE, TerrainType.PASTURE,
        TerrainType.FIELDS, TerrainType.FIELDS, TerrainType.FIELDS, TerrainType.FIELDS,
        TerrainType.HILLS, TerrainType.HILLS, TerrainType.HILLS,
        TerrainType.MOUNTAINS, TerrainType.MOUNTAINS, TerrainType.MOUNTAINS,
        TerrainType.DESERT
    )

    internal val CLASSIC_TERRAINS = listOf(
        TerrainType.MOUNTAINS, TerrainType.PASTURE, TerrainType.FOREST, TerrainType.FIELDS,
        TerrainType.HILLS, TerrainType.PASTURE, TerrainType.HILLS,
        TerrainType.FIELDS, TerrainType.FOREST, TerrainType.MOUNTAINS, TerrainType.FOREST, TerrainType.FIELDS,
        TerrainType.HILLS, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.FOREST,
        TerrainType.MOUNTAINS, TerrainType.PASTURE, TerrainType.DESERT
    )

    private val NUMBER_TOKENS = listOf(2, 3, 3, 4, 4, 5, 5, 6, 6, 8, 8, 9, 9, 10, 10, 11, 11, 12)
    internal val SPIRAL_NUMBERS = listOf(5, 2, 6, 3, 8, 10, 9, 12, 11, 4, 8, 10, 9, 4, 5, 6, 3, 11)

    private val SEAFARERS_NUMBER_POOL = listOf(
        2, 3, 3, 4, 4, 4, 5, 5, 5, 6, 6, 8, 8, 9, 9, 9, 10, 10, 10, 11, 11, 12, 3, 11
    )

    internal val CLASSIC_HARBORS = listOf(
        HarborType.ANY, HarborType.WOOL, HarborType.ANY,
        HarborType.ORE, HarborType.GRAIN, HarborType.ANY,
        HarborType.BRICK, HarborType.LUMBER, HarborType.ANY
    )

    private val HARBOR_BAG = listOf(
        HarborType.ANY, HarborType.ANY, HarborType.ANY, HarborType.ANY,
        HarborType.BRICK, HarborType.LUMBER, HarborType.WOOL, HarborType.GRAIN, HarborType.ORE
    )

    fun generateBoard(mode: BoardMode, random: Random = Random.Default): GameBoard {
        return generateBoard(mode.toConfig(), ExpansionMode.BASE, SeafarersScenario.NEW_SHORES, random)
    }

    fun generateBoard(
        config: BoardRandomizerConfig,
        random: Random = Random.Default
    ): GameBoard {
        return generateBoard(config, ExpansionMode.BASE, SeafarersScenario.NEW_SHORES, random)
    }

    fun generateBoard(
        config: BoardRandomizerConfig,
        expansionMode: ExpansionMode,
        seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
        random: Random = Random.Default,
        tradersConfig: TradersVariantConfig = TradersVariantConfig()
    ): GameBoard {
        return if (expansionMode.hasSeafarers) {
            generateSeafarersBoard(config, expansionMode, seafarersScenario, random, tradersConfig)
        } else {
            generateClassicBoard(config, expansionMode, random, tradersConfig)
        }
    }

    private data class MutableVertex(
        val id: Int,
        val x: Float,
        val y: Float,
        val hexes: MutableList<Int> = mutableListOf(),
        val edges: MutableList<Int> = mutableListOf(),
        val neighbors: MutableList<Int> = mutableListOf(),
        var port: HarborType? = null
    )

    private data class MutableEdge(
        val id: Int,
        val v1: Int,
        val v2: Int,
        val hexes: MutableList<Int> = mutableListOf()
    )

    private data class MutableHex(
        val id: Int,
        val q: Int,
        val r: Int,
        val cx: Float,
        val cy: Float,
        val corners: List<PointF2D>,
        val vertices: MutableList<Int> = mutableListOf(),
        val edges: MutableList<Int> = mutableListOf(),
        val neighbors: MutableList<Int> = mutableListOf(),
        var terrain: TerrainType = TerrainType.DESERT,
        var number: Int? = null,
        var islandId: Int = 1,
        var isFog: Boolean = false
    ) {
        val isVisibleLand: Boolean
            get() = terrain.isLand && !isFog
    }

    private data class SeafarersScenarioSpec(
        val islandMap: Map<Pair<Int, Int>, Int>,
        val goldCoords: Set<Pair<Int, Int>>,
        val desertCoords: Set<Pair<Int, Int>>,
        val fogCoords: Set<Pair<Int, Int>>,
        val pirateCoord: Pair<Int, Int>
    )

    private fun buildScenarioSpec(
        scenario: SeafarersScenario,
        randomize: Boolean,
        random: Random
    ): SeafarersScenarioSpec {
        return when (scenario) {
            SeafarersScenario.NEW_SHORES -> SeafarersScenarioSpec(
                islandMap = NEW_SHORES_ISLAND_BY_COORD,
                goldCoords = NEW_SHORES_GOLD_COORDS,
                desertCoords = setOf(NEW_SHORES_DESERT_COORD),
                fogCoords = emptySet(),
                pirateCoord = NEW_SHORES_PIRATE_COORD
            )
            SeafarersScenario.FOUR_ISLANDS -> SeafarersScenarioSpec(
                islandMap = FOUR_ISLANDS_BY_COORD,
                goldCoords = FOUR_ISLANDS_GOLD_COORDS,
                desertCoords = setOf(FOUR_ISLANDS_DESERT_COORD),
                fogCoords = emptySet(),
                pirateCoord = FOUR_ISLANDS_PIRATE_COORD
            )
            SeafarersScenario.FOG_ISLANDS -> SeafarersScenarioSpec(
                islandMap = FOG_ISLANDS_START_BY_COORD,
                goldCoords = emptySet(),
                desertCoords = setOf(FOG_ISLANDS_DESERT_COORD),
                fogCoords = FOG_ISLANDS_FOG_COORDS,
                pirateCoord = FOG_ISLANDS_PIRATE_COORD
            )
            SeafarersScenario.THROUGH_THE_DESERT -> SeafarersScenarioSpec(
                islandMap = THROUGH_DESERT_ISLAND_BY_COORD,
                goldCoords = THROUGH_DESERT_GOLD_COORDS,
                desertCoords = THROUGH_DESERT_DESERT_COORDS,
                fogCoords = emptySet(),
                pirateCoord = THROUGH_DESERT_PIRATE_COORD
            )
            SeafarersScenario.FORGOTTEN_TRIBE -> SeafarersScenarioSpec(
                islandMap = FORGOTTEN_TRIBE_ISLAND_BY_COORD,
                goldCoords = FORGOTTEN_TRIBE_GOLD_COORDS,
                desertCoords = setOf(FORGOTTEN_TRIBE_DESERT_COORD),
                fogCoords = emptySet(),
                pirateCoord = FORGOTTEN_TRIBE_PIRATE_COORD
            )
            SeafarersScenario.NEW_WORLD -> buildNewWorldSpec(
                rng = if (randomize) random else Random(4207)
            )
        }
    }

    /**
     * Generates a fresh randomized New World archipelago with 3–4 separated islands
     * (20–21 total land hexes), 2 Gold Fields, 1 Desert, and a central Pirate strait.
     */
    private fun buildNewWorldSpec(rng: Random): SeafarersScenarioSpec {
        val coordSet = ARCHIPELAGO_COORDS.toSet()
        val dirs = listOf(1 to 0, 1 to -1, 0 to -1, -1 to 0, -1 to 1, 0 to 1)
        fun neighborsOf(c: Pair<Int, Int>): List<Pair<Int, Int>> =
            dirs.map { (dq, dr) -> (c.first + dq) to (c.second + dr) }.filter { it in coordSet }

        // Pick 3 well-separated seed anchors from opposing rim sectors
        val sectorSeeds = listOf(
            listOf(-3 to 1, -3 to 2, -2 to -1, -3 to 0),
            listOf(2 to -3, 3 to -3, 3 to -2, 2 to -2),
            listOf(1 to 2, 0 to 3, 2 to 1, -1 to 3)
        )
        val islandMap = mutableMapOf<Pair<Int, Int>, Int>()
        val targetSizes = listOf(9, 6, 5) // 20 total land hexes across 3 distinct islands

        sectorSeeds.forEachIndexed { idx, pool ->
            val islandId = idx + 1
            val targetSize = targetSizes[idx]
            val seed = pool.shuffled(rng).firstOrNull { cand ->
                cand !in islandMap && neighborsOf(cand).none { it in islandMap }
            } ?: return@forEachIndexed
            val members = mutableListOf(seed)
            islandMap[seed] = islandId

            var attempts = 0
            while (members.size < targetSize && attempts < 40) {
                attempts++
                val frontier = members.flatMap { neighborsOf(it) }
                    .distinct()
                    .filter { cand ->
                        cand !in islandMap &&
                            neighborsOf(cand).none { n -> islandMap[n] != null && islandMap[n] != islandId }
                    }
                if (frontier.isEmpty()) break
                val next = frontier[rng.nextInt(frontier.size)]
                islandMap[next] = islandId
                members.add(next)
            }
        }

        val landCoords = islandMap.keys.toList()
        val goldCandidates = landCoords.filter { (islandMap[it] ?: 1) > 1 }.shuffled(rng)
        val goldCoords = goldCandidates.take(2).toSet()
        val desertCoord = landCoords
            .filter { it !in goldCoords && islandMap[it] == 1 }
            .shuffled(rng)
            .firstOrNull() ?: landCoords.first()
        val seaCoords = ARCHIPELAGO_COORDS.filter { it !in islandMap }
        val pirateCoord = seaCoords
            .minByOrNull { (q, r) -> abs(q) + abs(r) + abs(q + r) }
            ?: (0 to 0)

        return SeafarersScenarioSpec(
            islandMap = islandMap,
            goldCoords = goldCoords,
            desertCoords = setOf(desertCoord),
            fogCoords = emptySet(),
            pirateCoord = pirateCoord
        )
    }

    private data class CoastalEdgeInfo(
        val edge: MutableEdge,
        val mx: Float,
        val my: Float,
        val ang: Float
    )

    private fun generateClassicBoard(
        config: BoardRandomizerConfig,
        expansionMode: ExpansionMode,
        random: Random,
        tradersConfig: TradersVariantConfig = TradersVariantConfig()
    ): GameBoard {
        val hexes = SPIRAL_COORDS.mapIndexed { id, (q, r) ->
            val cx = CX + HEX_R * sqrt(3f) * (q + r / 2f)
            val cy = CY + HEX_R * 1.5f * r
            MutableHex(id = id, q = q, r = r, cx = cx, cy = cy, corners = hexCorners(cx, cy), islandId = 1)
        }

        val (vertices, edges) = buildGraph(hexes)

        val coastalEdges = edges.filter { it.hexes.size == 1 }.map { e ->
            val a = vertices[e.v1]
            val b = vertices[e.v2]
            val mx = (a.x + b.x) / 2f
            val my = (a.y + b.y) / 2f
            CoastalEdgeInfo(edge = e, mx = mx, my = my, ang = atan2(my - CY, mx - CX))
        }.sortedBy { it.ang }

        val harborSlots = listOf(0, 3, 7, 10, 13, 17, 20, 23, 27)
        val coastLoop = traceCoastLoop(coastalEdges.map { it.edge }, vertices)

        val rawTerrains = if (config.randomizeHexes) TERRAIN_BAG.shuffled(random) else CLASSIC_TERRAINS
        val terrains = if (tradersConfig.enableFishermen) {
            rawTerrains.map { if (it == TerrainType.DESERT) TerrainType.LAKE else it }
        } else {
            rawTerrains
        }
        hexes.forEachIndexed { idx, h ->
            h.terrain = terrains[idx]
            h.number = null
        }

        val assignedNumbers = computeNumbersForTerrains(
            terrains = terrains,
            neighborsByHex = hexes.map { it.neighbors },
            randomizeNumbers = config.randomizeNumbers,
            preventAdjacentHotNumbers = config.preventAdjacentHotNumbers,
            random = random
        )
        hexes.forEachIndexed { idx, h -> h.number = assignedNumbers[idx] }

        val portTypes = if (config.randomizePorts) HARBOR_BAG.shuffled(random) else CLASSIC_HARBORS
        val harbors = harborSlots.mapIndexed { i, slotIdx ->
            val ce = coastalEdges[slotIdx % coastalEdges.size]
            val vx = ce.mx - CX
            val vy = ce.my - CY
            val len = hypot(vx, vy).let { if (it == 0f) 1f else it }
            val type = portTypes[i]
            vertices[ce.edge.v1].port = type
            vertices[ce.edge.v2].port = type
            HarborAnchor(
                edgeId = ce.edge.id,
                v1 = ce.edge.v1,
                v2 = ce.edge.v2,
                mx = ce.mx,
                my = ce.my,
                dx = ce.mx + (vx / len) * 44f,
                dy = ce.my + (vy / len) * 44f,
                type = type
            )
        }

        val fishingGrounds = if (tradersConfig.enableFishermen) {
            placeClassicFishingGrounds(
                coastalEdges = coastalEdges,
                randomize = config.randomizeNumbers || config.randomizePorts,
                random = random
            )
        } else {
            emptyList()
        }

        val desertHexId = hexes.firstOrNull { it.terrain == TerrainType.DESERT || it.terrain == TerrainType.LAKE }?.id ?: 18
        val immutableVertices = vertices.map { it.toImmutable() }
        val (minX, maxX, minY, maxY) = computeTightBoardBounds(
            vertices = immutableVertices,
            harbors = harbors,
            fishingGrounds = fishingGrounds,
            isSeafarers = false
        )

        return GameBoard(
            hexes = hexes.map { it.toImmutable() },
            vertices = immutableVertices,
            edges = edges.map { e ->
                val edgeTerrain = if (e.hexes.size == 1) EdgeTerrain.COASTAL else EdgeTerrain.LAND
                BoardEdge(id = e.id, v1 = e.v1, v2 = e.v2, hexes = e.hexes.toList(), edgeTerrain = edgeTerrain)
            },
            harbors = harbors,
            coastLoop = coastLoop,
            desertHexId = desertHexId,
            mode = config.matchedPreset,
            randomizerConfig = config,
            expansionMode = expansionMode,
            seafarersScenario = SeafarersScenario.NEW_SHORES,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            islandCoastLoops = if (coastLoop.isNotEmpty()) listOf(coastLoop) else emptyList(),
            initialPirateHexId = null,
            fishingGrounds = fishingGrounds,
            tradersConfig = tradersConfig
        )
    }

    private fun generateSeafarersBoard(
        config: BoardRandomizerConfig,
        expansionMode: ExpansionMode,
        scenario: SeafarersScenario,
        random: Random,
        tradersConfig: TradersVariantConfig = TradersVariantConfig()
    ): GameBoard {
        val spec = buildScenarioSpec(scenario, randomize = config.randomizeHexes, random = random)

        val hexes = ARCHIPELAGO_COORDS.mapIndexed { id, (q, r) ->
            val cx = CX + HEX_R * sqrt(3f) * (q + r / 2f)
            val cy = CY + HEX_R * 1.5f * r
            val coord = q to r
            val isFog = coord in spec.fogCoords
            val islandId = when {
                isFog -> 3 // Central Fog Archipelago awards +2 VP Foreign Discovery when settled!
                else -> spec.islandMap[coord] ?: 0
            }
            MutableHex(
                id = id,
                q = q,
                r = r,
                cx = cx,
                cy = cy,
                corners = hexCorners(cx, cy),
                terrain = TerrainType.SEA,
                number = null,
                islandId = islandId,
                isFog = isFog
            )
        }

        val (vertices, edges) = buildGraph(hexes)

        // Assign visible land terrains + hidden Fog Bank terrains
        val resourceSlots = mutableListOf<MutableHex>()
        val fogSlots = mutableListOf<MutableHex>()
        hexes.forEach { h ->
            val coord = h.q to h.r
            when {
                h.isFog -> fogSlots.add(h)
                h.islandId == 0 -> h.terrain = TerrainType.SEA
                coord in spec.goldCoords -> h.terrain = TerrainType.GOLD
                coord in spec.desertCoords -> h.terrain = TerrainType.DESERT
                else -> resourceSlots.add(h)
            }
        }

        val resourceBag = buildSeafarersResourceBag(resourceSlots.size)
        val assignedRes = if (config.randomizeHexes) resourceBag.shuffled(random) else resourceBag
        resourceSlots.forEachIndexed { idx, h -> h.terrain = assignedRes[idx] }

        // Populate hidden Fog Bank tiles (2 Gold + 5 varied resources + 2 open sea tiles!)
        if (fogSlots.isNotEmpty()) {
            val fogTerrainBag = listOf(
                TerrainType.GOLD, TerrainType.GOLD,
                TerrainType.FOREST, TerrainType.HILLS, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.MOUNTAINS,
                TerrainType.SEA, TerrainType.SEA
            )
            val assignedFog = fogTerrainBag.take(fogSlots.size).shuffled(random)
            fogSlots.forEachIndexed { idx, h ->
                h.terrain = assignedFog[idx]
                if (h.terrain.isWater) {
                    h.islandId = 0
                }
            }
        }

        // Assign number tokens to all resource + gold hexes (including hidden land fog tiles)
        val assignedNumbers = computeSeafarersNumbers(
            hexes = hexes,
            randomizeNumbers = config.randomizeNumbers,
            preventAdjacentHotNumbers = config.preventAdjacentHotNumbers,
            random = random
        )
        hexes.forEachIndexed { idx, h -> h.number = assignedNumbers[idx] }

        // If Fishermen of Catan is enabled, replace the primary Desert hex with the Lake hex
        if (tradersConfig.enableFishermen) {
            val desertToReplace = hexes.firstOrNull { !it.isFog && it.terrain == TerrainType.DESERT }
            if (desertToReplace != null) {
                desertToReplace.terrain = TerrainType.LAKE
                desertToReplace.number = null
            }
        }

        val desertHexId = hexes.firstOrNull { !it.isFog && (it.terrain == TerrainType.DESERT || it.terrain == TerrainType.LAKE) }?.id
            ?: hexes.firstOrNull { !it.isFog && it.terrain.isLand }?.id ?: 0
        val pirateHexId = hexes.firstOrNull { !it.isFog && (it.q to it.r) == spec.pirateCoord && it.terrain.isWater }?.id
            ?: hexes.firstOrNull { !it.isFog && it.terrain.isWater }?.id

        // Classify edge terrains respecting Fog of War (unrevealed fog hexes are navigable by sea until discovered)
        val builtEdges = classifySeafarersEdges(edges, hexes)

        // Build per-island coast loops for visible land islands
        val islandLoops = computeVisibleIslandCoastLoops(hexes, edges, vertices)

        // Place 9 well-spaced harbors along visible coastlines (both inner sea bays & outer ocean rim)
        val harbors = placeSeafarersHarbors(
            hexes = hexes,
            vertices = vertices,
            edges = builtEdges,
            pirateHexId = pirateHexId,
            portTypes = if (config.randomizePorts) HARBOR_BAG.shuffled(random) else CLASSIC_HARBORS,
            preferredEdgeIds = null
        )

        val fishingGrounds = if (tradersConfig.enableFishermen) {
            placeSeafarersFishingGrounds(
                hexes = hexes,
                vertices = vertices,
                edges = builtEdges,
                harbors = harbors,
                pirateHexId = pirateHexId,
                numbers = if (config.randomizeNumbers || config.randomizePorts) {
                    TradersRulesEngine.FISHING_GROUND_NUMBERS.shuffled(random)
                } else {
                    TradersRulesEngine.FISHING_GROUND_NUMBERS
                },
                preferredEdgeIds = null
            )
        } else {
            emptyList()
        }

        // Tight dynamic viewport bounds covering all 37 hexes, outer harbors & fishing grounds cleanly
        val immutableVertices = vertices.map { it.toImmutable() }
        val (minX, maxX, minY, maxY) = computeTightBoardBounds(
            vertices = immutableVertices,
            harbors = harbors,
            fishingGrounds = fishingGrounds,
            isSeafarers = true
        )

        return GameBoard(
            hexes = hexes.map { it.toImmutable() },
            vertices = immutableVertices,
            edges = builtEdges,
            harbors = harbors,
            coastLoop = islandLoops.firstOrNull() ?: emptyList(),
            desertHexId = desertHexId,
            mode = config.matchedPreset,
            randomizerConfig = config,
            expansionMode = expansionMode,
            seafarersScenario = scenario,
            minX = minX,
            maxX = maxX,
            minY = minY,
            maxY = maxY,
            islandCoastLoops = islandLoops,
            initialPirateHexId = pirateHexId,
            fishingGrounds = fishingGrounds,
            tradersConfig = tradersConfig
        )
    }

    /**
     * Recalculates Seafarers edge terrain classifications and visible island coast loops
     * after any Fog hex is revealed during gameplay.
     */
    fun recomputeSeafarersTopology(board: GameBoard): GameBoard {
        if (!board.expansionMode.hasSeafarers) return board
        val updatedEdges = board.edges.map { e ->
            val visibleLandCount = e.hexes.count { hid -> board.hexes[hid].isVisibleLand }
            val edgeTerrain = when {
                visibleLandCount == 2 -> EdgeTerrain.LAND
                visibleLandCount == 1 -> EdgeTerrain.COASTAL
                else -> EdgeTerrain.SEA
            }
            if (edgeTerrain == e.edgeTerrain) e else e.copy(edgeTerrain = edgeTerrain)
        }
        val mVertices = board.vertices.map { MutableVertex(it.id, it.x, it.y) }
        val mEdges = updatedEdges.map { e -> MutableEdge(e.id, e.v1, e.v2, e.hexes.toMutableList()) }
        val islandIds = board.hexes
            .filter { it.isVisibleLand && it.islandId > 0 }
            .map { it.islandId }
            .distinct()
            .sorted()
        val loops = islandIds.flatMap { iid ->
            val coastEdges = mEdges.filter { e ->
                val inIsland = e.hexes.count { hid ->
                    val h = board.hexes[hid]
                    h.isVisibleLand && h.islandId == iid
                }
                inIsland == 1
            }
            traceAllCoastLoops(coastEdges, mVertices)
        }
        return board.copy(
            edges = updatedEdges,
            coastLoop = loops.firstOrNull() ?: board.coastLoop,
            islandCoastLoops = loops
        )
    }

    private fun classifySeafarersEdges(
        edges: List<MutableEdge>,
        hexes: List<MutableHex>
    ): List<BoardEdge> = edges.map { e ->
        val visibleLandCount = e.hexes.count { hid -> !hexes[hid].isFog && hexes[hid].terrain.isLand }
        val edgeTerrain = when {
            visibleLandCount == 2 -> EdgeTerrain.LAND
            visibleLandCount == 1 -> EdgeTerrain.COASTAL
            else -> EdgeTerrain.SEA
        }
        BoardEdge(id = e.id, v1 = e.v1, v2 = e.v2, hexes = e.hexes.toList(), edgeTerrain = edgeTerrain)
    }

    private fun computeVisibleIslandCoastLoops(
        hexes: List<MutableHex>,
        edges: List<MutableEdge>,
        vertices: List<MutableVertex>
    ): List<List<PointF2D>> {
        val islandIds = hexes
            .filter { !it.isFog && it.terrain.isLand && it.islandId > 0 }
            .map { it.islandId }
            .distinct()
            .sorted()
        return islandIds.flatMap { iid ->
            val islandCoastEdges = edges.filter { e ->
                val inIsland = e.hexes.count { hid ->
                    val h = hexes[hid]
                    !h.isFog && h.terrain.isLand && h.islandId == iid
                }
                inIsland == 1
            }
            traceAllCoastLoops(islandCoastEdges, vertices)
        }
    }

    private fun placeSeafarersHarbors(
        hexes: List<MutableHex>,
        vertices: List<MutableVertex>,
        edges: List<BoardEdge>,
        pirateHexId: Int?,
        portTypes: List<HarborType>,
        preferredEdgeIds: List<Int>?
    ): List<HarborAnchor> {
        fun computeAnchorForEdge(edge: BoardEdge, type: HarborType): HarborAnchor {
            val v1 = vertices[edge.v1]
            val v2 = vertices[edge.v2]
            val mx = (v1.x + v2.x) / 2f
            val my = (v1.y + v2.y) / 2f
            val seaHex = edge.hexes.map { hexes[it] }.firstOrNull { !it.isFog && it.terrain.isWater }
            val (dx, dy) = if (seaHex != null) {
                // Push cleanly into the adjacent sea hex so medallion sits in open water
                mx + (seaHex.cx - mx) * 0.50f to my + (seaHex.cy - my) * 0.50f
            } else {
                // Outer rim coastal edge: push outward away from the adjacent land hex center
                val landHex = edge.hexes.map { hexes[it] }.firstOrNull { !it.isFog && it.terrain.isLand }
                val vx = if (landHex != null) mx - landHex.cx else mx - CX
                val vy = if (landHex != null) my - landHex.cy else my - CY
                val len = hypot(vx, vy).let { if (it == 0f) 1f else it }
                (mx + (vx / len) * 38f) to (my + (vy / len) * 38f)
            }
            vertices[edge.v1].port = type
            vertices[edge.v2].port = type
            return HarborAnchor(
                edgeId = edge.id,
                v1 = edge.v1,
                v2 = edge.v2,
                mx = mx,
                my = my,
                dx = dx,
                dy = dy,
                type = type
            )
        }

        if (!preferredEdgeIds.isNullOrEmpty()) {
            return preferredEdgeIds.mapIndexedNotNull { idx, eid ->
                val edge = edges.getOrNull(eid) ?: return@mapIndexedNotNull null
                computeAnchorForEdge(edge, portTypes[idx % portTypes.size])
            }
        }

        // Gather all valid coastal edges (touching visible land, NOT touching Fog or starting Pirate sea hex)
        data class HarborCandidate(
            val edge: BoardEdge,
            val seaHexId: Int?,
            val dx: Float,
            val dy: Float,
            val angle: Float,
            val islandId: Int
        )

        val candidates = edges.mapNotNull { e ->
            if (e.edgeTerrain != EdgeTerrain.COASTAL) return@mapNotNull null
            if (e.hexes.any { hid -> hexes[hid].isFog }) return@mapNotNull null
            val landHex = e.hexes.map { hexes[it] }.firstOrNull { !it.isFog && it.terrain.isLand }
                ?: return@mapNotNull null
            val seaHex = e.hexes.map { hexes[it] }.firstOrNull { !it.isFog && it.terrain.isWater }
            if (seaHex != null && seaHex.id == pirateHexId) return@mapNotNull null

            val v1 = vertices[e.v1]
            val v2 = vertices[e.v2]
            val mx = (v1.x + v2.x) / 2f
            val my = (v1.y + v2.y) / 2f
            val (dx, dy) = if (seaHex != null) {
                mx + (seaHex.cx - mx) * 0.50f to my + (seaHex.cy - my) * 0.50f
            } else {
                val vx = mx - landHex.cx
                val vy = my - landHex.cy
                val len = hypot(vx, vy).let { if (it == 0f) 1f else it }
                (mx + (vx / len) * 38f) to (my + (vy / len) * 38f)
            }
            HarborCandidate(
                edge = e,
                seaHexId = seaHex?.id,
                dx = dx,
                dy = dy,
                angle = atan2(my - CY, mx - CX),
                islandId = landHex.islandId
            )
        }.sortedBy { it.angle }

        val targetHarborCount = minOf(9, portTypes.size)
        val chosen = mutableListOf<HarborCandidate>()
        val usedVertices = mutableSetOf<Int>()
        val usedSeaHexes = mutableSetOf<Int>()

        fun canPick(c: HarborCandidate, minSpacing: Float): Boolean {
            if (c.edge.v1 in usedVertices || c.edge.v2 in usedVertices) return false
            if (c.seaHexId != null && c.seaHexId in usedSeaHexes) return false
            if (chosen.any { hypot(it.dx - c.dx, it.dy - c.dy) < minSpacing }) return false
            return true
        }

        fun pickCandidate(c: HarborCandidate) {
            chosen.add(c)
            usedVertices.add(c.edge.v1)
            usedVertices.add(c.edge.v2)
            c.seaHexId?.let { usedSeaHexes.add(it) }
        }

        // First pass: evenly stride around the archipelago with generous 58-unit spacing
        if (candidates.isNotEmpty()) {
            val step = max(1, candidates.size / targetHarborCount)
            var cursor = 0
            var guard = 0
            while (chosen.size < targetHarborCount && guard < candidates.size * 2) {
                guard++
                val cand = candidates[cursor % candidates.size]
                if (canPick(cand, minSpacing = 58f)) {
                    pickCandidate(cand)
                    cursor += step
                } else {
                    cursor += 1
                }
            }
            // Fallback pass if tight bays prevented all 9 harbors at 58f spacing
            if (chosen.size < targetHarborCount) {
                for (cand in candidates) {
                    if (chosen.size >= targetHarborCount) break
                    if (canPick(cand, minSpacing = 44f)) {
                        pickCandidate(cand)
                    }
                }
            }
        }

        return chosen.mapIndexed { idx, cand ->
            computeAnchorForEdge(cand.edge, portTypes[idx % portTypes.size])
        }
    }

    private fun placeClassicFishingGrounds(
        coastalEdges: List<CoastalEdgeInfo>,
        randomize: Boolean,
        random: Random,
        preferredEdgeIds: List<Int>? = null,
        preferredNumbers: List<Int>? = null
    ): List<FishingGroundAnchor> {
        if (coastalEdges.isEmpty()) return emptyList()
        val numbers = when {
            !preferredNumbers.isNullOrEmpty() && preferredNumbers.size == 6 -> preferredNumbers
            randomize -> TradersRulesEngine.FISHING_GROUND_NUMBERS.shuffled(random)
            else -> TradersRulesEngine.FISHING_GROUND_NUMBERS
        }
        // 6 evenly-spaced non-harbor perimeter slots (harbors occupy 0, 3, 7, 10, 13, 17, 20, 23, 27)
        val defaultSlots = listOf(1, 5, 11, 15, 21, 25)
        val selectedEdges = if (!preferredEdgeIds.isNullOrEmpty() && preferredEdgeIds.size == 6) {
            val byId = coastalEdges.associateBy { it.edge.id }
            preferredEdgeIds.mapIndexed { idx, eid ->
                byId[eid] ?: coastalEdges[defaultSlots[idx] % coastalEdges.size]
            }
        } else {
            defaultSlots.map { slot -> coastalEdges[slot % coastalEdges.size] }
        }
        return selectedEdges.mapIndexed { idx, ce ->
            val vx = ce.mx - CX
            val vy = ce.my - CY
            val len = hypot(vx, vy).let { if (it == 0f) 1f else it }
            FishingGroundAnchor(
                edgeId = ce.edge.id,
                v1 = ce.edge.v1,
                v2 = ce.edge.v2,
                mx = ce.mx,
                my = ce.my,
                dx = ce.mx + (vx / len) * 41f,
                dy = ce.my + (vy / len) * 41f,
                number = numbers[idx % numbers.size]
            )
        }
    }

    private fun placeSeafarersFishingGrounds(
        hexes: List<MutableHex>,
        vertices: List<MutableVertex>,
        edges: List<BoardEdge>,
        harbors: List<HarborAnchor>,
        pirateHexId: Int?,
        numbers: List<Int>,
        preferredEdgeIds: List<Int>?
    ): List<FishingGroundAnchor> {
        val harborEdgeSet = harbors.map { it.edgeId }.toSet()
        val edgeById = edges.associateBy { it.id }

        fun makeAnchor(edge: BoardEdge, num: Int): FishingGroundAnchor {
            val a = vertices[edge.v1]
            val b = vertices[edge.v2]
            val mx = (a.x + b.x) / 2f
            val my = (a.y + b.y) / 2f
            val landHex = edge.hexes.firstOrNull { hexes[it].isVisibleLand }?.let { hexes[it] }
            val seaHex = edge.hexes.firstOrNull { !hexes[it].isVisibleLand }?.let { hexes[it] }
            val (dirX, dirY) = when {
                seaHex != null -> (seaHex.cx - mx) to (seaHex.cy - my)
                landHex != null -> (mx - landHex.cx) to (my - landHex.cy)
                else -> (mx - CX) to (my - CY)
            }
            val len = hypot(dirX, dirY).let { if (it == 0f) 1f else it }
            val dist = if (seaHex != null) 30f else 36f
            return FishingGroundAnchor(
                edgeId = edge.id,
                v1 = edge.v1,
                v2 = edge.v2,
                mx = mx,
                my = my,
                dx = mx + (dirX / len) * dist,
                dy = my + (dirY / len) * dist,
                number = num
            )
        }

        if (!preferredEdgeIds.isNullOrEmpty() && preferredEdgeIds.size == 6) {
            val restored = preferredEdgeIds.mapIndexedNotNull { idx, eid ->
                val e = edgeById[eid] ?: return@mapIndexedNotNull null
                makeAnchor(e, numbers[idx % numbers.size])
            }
            if (restored.size == 6) return restored
        }

        val candidates = edges.filter { e ->
            e.edgeTerrain == EdgeTerrain.COASTAL &&
                e.id !in harborEdgeSet &&
                e.hexes.none { hexes[it].isFog } &&
                (pirateHexId == null || pirateHexId !in e.hexes)
        }.map { e -> makeAnchor(e, 0) }

        if (candidates.isEmpty()) return emptyList()
        val chosen = mutableListOf<FishingGroundAnchor>()
        val usedEdgeIds = mutableSetOf<Int>()

        repeat(6) { idx ->
            val best = candidates
                .filter { it.edgeId !in usedEdgeIds }
                .maxByOrNull { cand ->
                    val minHarborDist = harbors.minOfOrNull { hb -> hypot(cand.dx - hb.dx, cand.dy - hb.dy) } ?: 999f
                    val minFgDist = chosen.minOfOrNull { fg -> hypot(cand.dx - fg.dx, cand.dy - fg.dy) } ?: 999f
                    val outerBonus = if (edgeById[cand.edgeId]?.hexes?.size == 1) 14f else 0f
                    minOf(minHarborDist, minFgDist) + outerBonus
                } ?: return@repeat
            usedEdgeIds.add(best.edgeId)
            chosen.add(best.copy(number = numbers[idx % numbers.size]))
        }
        return chosen
    }

    /**
     * Rebuilds an exact GameBoard from saved hex terrains, number tokens, harbor types,
     * optional Fog states, optional harbor edge IDs, and optional Traders & Barbarians Fishermen data.
     */
    fun buildBoardFromSavedLayout(
        terrains: List<TerrainType>,
        numbers: List<Int?>,
        portTypes: List<HarborType>,
        config: BoardRandomizerConfig,
        expansionMode: ExpansionMode = ExpansionMode.BASE,
        seafarersScenario: SeafarersScenario = SeafarersScenario.NEW_SHORES,
        hexIsFog: List<Boolean>? = null,
        harborEdgeIds: List<Int>? = null,
        tradersConfig: TradersVariantConfig = TradersVariantConfig(),
        fishingGroundEdgeIds: List<Int>? = null,
        fishingGroundNumbers: List<Int>? = null
    ): GameBoard {
        val base = generateBoard(
            config = BoardMode.CLASSIC.toConfig(),
            expansionMode = expansionMode,
            seafarersScenario = seafarersScenario,
            random = Random(1),
            tradersConfig = tradersConfig
        )
        if (terrains.size != base.hexes.size || numbers.size != base.hexes.size) {
            return base
        }

        val initialUpdatedHexes = base.hexes.mapIndexed { idx, hex ->
            val fog = hexIsFog?.getOrNull(idx) ?: false
            hex.copy(
                terrain = terrains[idx],
                number = numbers[idx],
                isFog = fog
            )
        }

        // Recompute islandIds dynamically for NEW_WORLD (where island shapes vary per match)
        val updatedHexes = if (expansionMode.hasSeafarers && seafarersScenario == SeafarersScenario.NEW_WORLD) {
            assignConnectedIslandIds(initialUpdatedHexes)
        } else if (expansionMode.hasSeafarers && seafarersScenario == SeafarersScenario.FOG_ISLANDS) {
            initialUpdatedHexes.map { h ->
                val coord = h.q to h.r
                val iid = when {
                    h.terrain.isWater -> 0
                    coord in FOG_ISLANDS_FOG_COORDS -> 3
                    else -> FOG_ISLANDS_START_BY_COORD[coord] ?: h.islandId
                }
                h.copy(islandId = iid)
            }
        } else {
            initialUpdatedHexes
        }

        val mHexes = updatedHexes.map { h ->
            MutableHex(
                id = h.id, q = h.q, r = h.r, cx = h.cx, cy = h.cy,
                corners = h.corners, vertices = h.vertices.toMutableList(),
                edges = h.edges.toMutableList(), neighbors = h.neighbors.toMutableList(),
                terrain = h.terrain, number = h.number, islandId = h.islandId, isFog = h.isFog
            )
        }
        val mVertices = base.vertices.map { v ->
            MutableVertex(v.id, v.x, v.y, v.hexes.toMutableList(), v.edges.toMutableList(), v.neighbors.toMutableList(), null)
        }
        val mEdges = base.edges.map { e ->
            MutableEdge(e.id, e.v1, e.v2, e.hexes.toMutableList())
        }

        val updatedEdges = if (expansionMode.hasSeafarers) {
            classifySeafarersEdges(mEdges, mHexes)
        } else {
            base.edges
        }

        val updatedHarbors = if (expansionMode.hasSeafarers && !harborEdgeIds.isNullOrEmpty()) {
            placeSeafarersHarbors(
                hexes = mHexes,
                vertices = mVertices,
                edges = updatedEdges,
                pirateHexId = base.initialPirateHexId,
                portTypes = portTypes.ifEmpty { CLASSIC_HARBORS },
                preferredEdgeIds = harborEdgeIds
            )
        } else {
            val portByVertex = mutableMapOf<Int, HarborType>()
            val mapped = base.harbors.mapIndexed { idx, harbor ->
                val type = portTypes.getOrElse(idx) { harbor.type }
                portByVertex[harbor.v1] = type
                portByVertex[harbor.v2] = type
                harbor.copy(type = type)
            }
            mVertices.forEach { v -> v.port = portByVertex[v.id] }
            mapped
        }

        val updatedFishingGrounds = if (tradersConfig.enableFishermen) {
            if (expansionMode.hasSeafarers) {
                placeSeafarersFishingGrounds(
                    hexes = mHexes,
                    vertices = mVertices,
                    edges = updatedEdges,
                    harbors = updatedHarbors,
                    pirateHexId = base.initialPirateHexId,
                    numbers = fishingGroundNumbers?.takeIf { it.size == 6 } ?: TradersRulesEngine.FISHING_GROUND_NUMBERS,
                    preferredEdgeIds = fishingGroundEdgeIds
                )
            } else {
                val coastalEdges = mEdges.filter { it.hexes.size == 1 }.map { e ->
                    val a = mVertices[e.v1]
                    val b = mVertices[e.v2]
                    val mx = (a.x + b.x) / 2f
                    val my = (a.y + b.y) / 2f
                    CoastalEdgeInfo(edge = e, mx = mx, my = my, ang = atan2(my - CY, mx - CX))
                }.sortedBy { it.ang }
                placeClassicFishingGrounds(
                    coastalEdges = coastalEdges,
                    randomize = false,
                    random = Random(1),
                    preferredEdgeIds = fishingGroundEdgeIds,
                    preferredNumbers = fishingGroundNumbers
                )
            }
        } else {
            emptyList()
        }

        val updatedVertices = mVertices.map { it.toImmutable() }
        val desertHexId = updatedHexes.firstOrNull { !it.isFog && (it.terrain == TerrainType.DESERT || it.terrain == TerrainType.LAKE) }?.id
            ?: updatedHexes.firstOrNull { !it.isFog && it.terrain.isLand }?.id ?: 0

        val restored = base.copy(
            hexes = updatedHexes,
            vertices = updatedVertices,
            edges = updatedEdges,
            harbors = updatedHarbors,
            desertHexId = desertHexId,
            mode = config.matchedPreset,
            randomizerConfig = config,
            expansionMode = expansionMode,
            seafarersScenario = seafarersScenario,
            fishingGrounds = updatedFishingGrounds,
            tradersConfig = tradersConfig
        )
        val (minX, maxX, minY, maxY) = computeTightBoardBounds(
            vertices = updatedVertices,
            harbors = updatedHarbors,
            fishingGrounds = updatedFishingGrounds,
            isSeafarers = expansionMode.hasSeafarers
        )
        return if (expansionMode.hasSeafarers) {
            recomputeSeafarersTopology(restored).copy(
                minX = minX,
                maxX = maxX,
                minY = minY,
                maxY = maxY
            )
        } else {
            restored.copy(
                minX = minX,
                maxX = maxX,
                minY = minY,
                maxY = maxY
            )
        }
    }

    private data class TightBounds(
        val minX: Float,
        val maxX: Float,
        val minY: Float,
        val maxY: Float
    )

    private fun computeTightBoardBounds(
        vertices: List<BoardVertex>,
        harbors: List<HarborAnchor>,
        fishingGrounds: List<FishingGroundAnchor> = emptyList(),
        isSeafarers: Boolean
    ): TightBounds {
        // Tight clearance: harbor & fishing ground outer radius + glow is ~24-26f (21-22f Seafarers); vertex rings + halo ~16-18f.
        val vertexPad = if (isSeafarers) 16f else 18f
        val harborMargin = if (isSeafarers) 22f else 26f
        val minX = minOf(
            (vertices.minOfOrNull { it.x } ?: 0f) - vertexPad,
            (harbors.minOfOrNull { it.dx - harborMargin } ?: Float.MAX_VALUE),
            (fishingGrounds.minOfOrNull { it.dx - harborMargin } ?: Float.MAX_VALUE)
        )
        val maxX = maxOf(
            (vertices.maxOfOrNull { it.x } ?: VIEW_W) + vertexPad,
            (harbors.maxOfOrNull { it.dx + harborMargin } ?: Float.MIN_VALUE),
            (fishingGrounds.maxOfOrNull { it.dx + harborMargin } ?: Float.MIN_VALUE)
        )
        val minY = minOf(
            (vertices.minOfOrNull { it.y } ?: 0f) - vertexPad,
            (harbors.minOfOrNull { it.dy - harborMargin } ?: Float.MAX_VALUE),
            (fishingGrounds.minOfOrNull { it.dy - harborMargin } ?: Float.MAX_VALUE)
        )
        val maxY = maxOf(
            (vertices.maxOfOrNull { it.y } ?: VIEW_H) + vertexPad,
            (harbors.maxOfOrNull { it.dy + harborMargin } ?: Float.MIN_VALUE),
            (fishingGrounds.maxOfOrNull { it.dy + harborMargin } ?: Float.MIN_VALUE)
        )
        return TightBounds(minX = minX, maxX = maxX, minY = minY, maxY = maxY)
    }

    private fun assignConnectedIslandIds(hexes: List<HexTile>): List<HexTile> {
        val islandByHex = IntArray(hexes.size) { 0 }
        var nextIsland = 1
        for (h in hexes) {
            if (!h.terrain.isLand || islandByHex[h.id] != 0) continue
            val queue = ArrayDeque<Int>()
            queue.add(h.id)
            islandByHex[h.id] = nextIsland
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                hexes[cur].neighbors.forEach { nid ->
                    if (hexes[nid].terrain.isLand && islandByHex[nid] == 0) {
                        islandByHex[nid] = nextIsland
                        queue.add(nid)
                    }
                }
            }
            nextIsland++
        }
        return hexes.map { h -> h.copy(islandId = islandByHex[h.id]) }
    }

    /**
     * Layer-preserving update: updates ONLY the terrain hex layer (and swaps the displaced
     * number token if the desert/lake moved) while preserving harbors, fishing grounds, and existing numbers.
     */
    fun updateHexLayer(
        board: GameBoard,
        config: BoardRandomizerConfig,
        random: Random = Random.Default
    ): GameBoard {
        if (board.expansionMode.hasSeafarers) {
            return generateSeafarersBoard(
                config,
                board.expansionMode,
                board.seafarersScenario,
                random,
                board.tradersConfig
            )
        }
        val rawTerrains = if (config.randomizeHexes) {
            TERRAIN_BAG.shuffled(random)
        } else {
            CLASSIC_TERRAINS
        }
        val newTerrains = if (board.tradersConfig.enableFishermen) {
            rawTerrains.map { if (it == TerrainType.DESERT) TerrainType.LAKE else it }
        } else {
            rawTerrains
        }
        val oldDesertId = board.desertHexId
        val newDesertId = newTerrains.indexOfFirst { it == TerrainType.DESERT || it == TerrainType.LAKE }.takeIf { it >= 0 } ?: 18
        val neighborsByHex = board.hexes.map { it.neighbors }

        val newNumbers: List<Int?> = if (!config.randomizeNumbers) {
            computeNumbersForTerrains(
                terrains = newTerrains,
                neighborsByHex = neighborsByHex,
                randomizeNumbers = false,
                preventAdjacentHotNumbers = config.preventAdjacentHotNumbers,
                random = random
            )
        } else {
            val preserved = board.hexes.map { it.number }.toMutableList()
            if (newDesertId != oldDesertId) {
                val displacedToken = preserved[newDesertId]
                preserved[newDesertId] = null
                preserved[oldDesertId] = displacedToken
            }
            if (config.preventAdjacentHotNumbers && hasAdjacentHotNumbers(preserved, neighborsByHex)) {
                computeNumbersForTerrains(
                    terrains = newTerrains,
                    neighborsByHex = neighborsByHex,
                    randomizeNumbers = true,
                    preventAdjacentHotNumbers = true,
                    random = random
                )
            } else {
                preserved
            }
        }

        val updatedHexes = board.hexes.mapIndexed { idx, hex ->
            hex.copy(terrain = newTerrains[idx], number = newNumbers[idx])
        }

        return board.copy(
            hexes = updatedHexes,
            desertHexId = newDesertId,
            mode = config.matchedPreset,
            randomizerConfig = config
        )
    }

    /**
     * Layer-preserving update: updates ONLY the number tokens while preserving terrains & harbors.
     */
    fun updateNumberLayer(
        board: GameBoard,
        config: BoardRandomizerConfig,
        random: Random = Random.Default
    ): GameBoard {
        if (board.expansionMode.hasSeafarers) {
            val tempHexes = board.hexes.map {
                MutableHex(
                    id = it.id, q = it.q, r = it.r, cx = it.cx, cy = it.cy,
                    corners = it.corners, neighbors = it.neighbors.toMutableList(),
                    terrain = it.terrain, number = it.number, islandId = it.islandId, isFog = it.isFog
                )
            }
            val nums = computeSeafarersNumbers(
                hexes = tempHexes,
                randomizeNumbers = config.randomizeNumbers,
                preventAdjacentHotNumbers = config.preventAdjacentHotNumbers,
                random = random
            )
            return board.copy(
                hexes = board.hexes.mapIndexed { idx, hex -> hex.copy(number = nums[idx]) },
                mode = config.matchedPreset,
                randomizerConfig = config
            )
        }
        val terrains = board.hexes.map { it.terrain }
        val neighborsByHex = board.hexes.map { it.neighbors }
        val assignedNumbers = computeNumbersForTerrains(
            terrains = terrains,
            neighborsByHex = neighborsByHex,
            randomizeNumbers = config.randomizeNumbers,
            preventAdjacentHotNumbers = config.preventAdjacentHotNumbers,
            random = random
        )
        val updatedHexes = board.hexes.mapIndexed { idx, hex ->
            hex.copy(number = assignedNumbers[idx])
        }
        return board.copy(
            hexes = updatedHexes,
            mode = config.matchedPreset,
            randomizerConfig = config
        )
    }

    /**
     * Layer-preserving update: updates ONLY the coastal harbors and vertex ports while
     * preserving terrains and number tokens.
     */
    fun updatePortLayer(
        board: GameBoard,
        config: BoardRandomizerConfig,
        random: Random = Random.Default
    ): GameBoard {
        val portTypes = if (config.randomizePorts) {
            HARBOR_BAG.shuffled(random)
        } else {
            CLASSIC_HARBORS
        }

        val updatedHarbors = board.harbors.mapIndexed { idx, harbor ->
            harbor.copy(type = portTypes[idx % portTypes.size])
        }

        val portByVertex = mutableMapOf<Int, HarborType>()
        updatedHarbors.forEach { h ->
            portByVertex[h.v1] = h.type
            portByVertex[h.v2] = h.type
        }

        val updatedVertices = board.vertices.map { v ->
            v.copy(port = portByVertex[v.id])
        }

        return board.copy(
            vertices = updatedVertices,
            harbors = updatedHarbors,
            mode = config.matchedPreset,
            randomizerConfig = config
        )
    }

    private fun hexCorners(cx: Float, cy: Float): List<PointF2D> = (0 until 6).map { i ->
        val ang = Math.toRadians(60.0 * i - 30.0)
        PointF2D(
            x = cx + (HEX_R * cos(ang)).toFloat(),
            y = cy + (HEX_R * sin(ang)).toFloat()
        )
    }

    private fun buildGraph(hexes: List<MutableHex>): Pair<List<MutableVertex>, List<MutableEdge>> {
        val vMap = mutableMapOf<String, MutableVertex>()
        val vertices = mutableListOf<MutableVertex>()

        fun getVertex(x: Float, y: Float): MutableVertex {
            val key = "${x.roundToInt()},${y.roundToInt()}"
            return vMap.getOrPut(key) {
                val v = MutableVertex(id = vertices.size, x = x, y = y)
                vertices.add(v)
                v
            }
        }

        val eMap = mutableMapOf<String, MutableEdge>()
        val edges = mutableListOf<MutableEdge>()

        fun getEdge(v1: MutableVertex, v2: MutableVertex): MutableEdge {
            val a = minOf(v1.id, v2.id)
            val b = maxOf(v1.id, v2.id)
            val key = "$a-$b"
            return eMap.getOrPut(key) {
                val e = MutableEdge(id = edges.size, v1 = a, v2 = b)
                edges.add(e)
                v1.edges.add(e.id)
                v2.edges.add(e.id)
                v1.neighbors.add(v2.id)
                v2.neighbors.add(v1.id)
                e
            }
        }

        hexes.forEach { h ->
            val hVerts = h.corners.map { c -> getVertex(c.x, c.y) }
            hVerts.forEach { v ->
                h.vertices.add(v.id)
                if (!v.hexes.contains(h.id)) v.hexes.add(h.id)
            }
            for (i in 0 until 6) {
                val e = getEdge(hVerts[i], hVerts[(i + 1) % 6])
                h.edges.add(e.id)
                if (!e.hexes.contains(h.id)) e.hexes.add(h.id)
            }
        }

        hexes.forEach { h ->
            val adj = linkedSetOf<Int>()
            h.edges.forEach { eid ->
                edges[eid].hexes.forEach { oh ->
                    if (oh != h.id) adj.add(oh)
                }
            }
            h.neighbors.addAll(adj)
        }
        return vertices to edges
    }

    private fun traceCoastLoop(
        coastalEdges: List<MutableEdge>,
        vertices: List<MutableVertex>
    ): List<PointF2D> {
        if (coastalEdges.isEmpty()) return emptyList()
        val coastAdj = mutableMapOf<Int, MutableList<Int>>()
        coastalEdges.forEach { edge ->
            coastAdj.getOrPut(edge.v1) { mutableListOf() }.add(edge.v2)
            coastAdj.getOrPut(edge.v2) { mutableListOf() }.add(edge.v1)
        }
        val coastLoop = mutableListOf<PointF2D>()
        val startV = coastalEdges[0].v1
        var curr = startV
        var prev = -1
        for (i in coastalEdges.indices) {
            val v = vertices[curr]
            coastLoop.add(PointF2D(v.x, v.y))
            val nexts = coastAdj[curr] ?: emptyList()
            val nxt = nexts.firstOrNull { it != prev }
            if (nxt == null || nxt == startV) break
            prev = curr
            curr = nxt
        }
        return coastLoop
    }

    private fun traceAllCoastLoops(
        coastalEdges: List<MutableEdge>,
        vertices: List<MutableVertex>
    ): List<List<PointF2D>> {
        if (coastalEdges.isEmpty()) return emptyList()
        val remaining = coastalEdges.toMutableList()
        val loops = mutableListOf<List<PointF2D>>()
        while (remaining.isNotEmpty()) {
            val seed = remaining.removeAt(0)
            val adj = mutableMapOf<Int, MutableList<MutableEdge>>()
            adj.getOrPut(seed.v1) { mutableListOf() }.add(seed)
            adj.getOrPut(seed.v2) { mutableListOf() }.add(seed)
            remaining.forEach { e ->
                adj.getOrPut(e.v1) { mutableListOf() }.add(e)
                adj.getOrPut(e.v2) { mutableListOf() }.add(e)
            }
            val usedEdges = mutableSetOf(seed.id)
            val loop = mutableListOf<PointF2D>()
            val startV = seed.v1
            loop.add(PointF2D(vertices[startV].x, vertices[startV].y))
            var curr = seed.v2
            var guard = 0
            while (curr != startV && guard < coastalEdges.size + 2) {
                guard++
                loop.add(PointF2D(vertices[curr].x, vertices[curr].y))
                val nextEdge = adj[curr]?.firstOrNull { it.id !in usedEdges } ?: break
                usedEdges.add(nextEdge.id)
                remaining.removeAll { it.id == nextEdge.id }
                curr = if (nextEdge.v1 == curr) nextEdge.v2 else nextEdge.v1
            }
            if (loop.size >= 3) loops.add(loop)
        }
        return loops
    }

    private fun buildSeafarersResourceBag(count: Int): List<TerrainType> {
        val basePattern = listOf(
            TerrainType.FOREST, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.HILLS, TerrainType.MOUNTAINS,
            TerrainType.FOREST, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.HILLS, TerrainType.MOUNTAINS,
            TerrainType.FOREST, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.HILLS, TerrainType.MOUNTAINS,
            TerrainType.FOREST, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.HILLS, TerrainType.MOUNTAINS,
            TerrainType.FOREST, TerrainType.PASTURE, TerrainType.FIELDS, TerrainType.HILLS, TerrainType.MOUNTAINS
        )
        return basePattern.take(count)
    }

    private fun computeSeafarersNumbers(
        hexes: List<MutableHex>,
        randomizeNumbers: Boolean,
        preventAdjacentHotNumbers: Boolean,
        random: Random
    ): List<Int?> {
        val result = MutableList<Int?>(hexes.size) { null }
        val numberedIndices = hexes.indices.filter { hexes[it].terrain.producesResourceOrGold }
        val pool = SEAFARERS_NUMBER_POOL.take(numberedIndices.size)
        val neighborsByHex = hexes.map { it.neighbors }

        if (!randomizeNumbers) {
            numberedIndices.forEachIndexed { i, hexIdx -> result[hexIdx] = pool[i % pool.size] }
            return result
        }

        if (!preventAdjacentHotNumbers) {
            val shuffled = pool.shuffled(random)
            numberedIndices.forEachIndexed { i, hexIdx -> result[hexIdx] = shuffled[i] }
            return result
        }

        var tries = 0
        while (tries < 250) {
            tries++
            val shuffled = pool.shuffled(random)
            numberedIndices.forEachIndexed { i, hexIdx -> result[hexIdx] = shuffled[i] }
            if (!hasAdjacentHotNumbers(result, neighborsByHex)) {
                return result
            }
        }

        numberedIndices.forEachIndexed { i, hexIdx -> result[hexIdx] = pool[i % pool.size] }
        return result
    }

    private fun computeNumbersForTerrains(
        terrains: List<TerrainType>,
        neighborsByHex: List<List<Int>>,
        randomizeNumbers: Boolean,
        preventAdjacentHotNumbers: Boolean,
        random: Random
    ): List<Int?> {
        val result = MutableList<Int?>(terrains.size) { null }
        val nonDesertIndices = terrains.indices.filter { terrains[it].producesResourceOrGold }

        if (!randomizeNumbers) {
            nonDesertIndices.forEachIndexed { i, hexIdx ->
                result[hexIdx] = SPIRAL_NUMBERS[i % SPIRAL_NUMBERS.size]
            }
            return result
        }

        if (!preventAdjacentHotNumbers) {
            val shuffled = NUMBER_TOKENS.shuffled(random)
            nonDesertIndices.forEachIndexed { i, hexIdx ->
                result[hexIdx] = shuffled[i % shuffled.size]
            }
            return result
        }

        var tries = 0
        while (tries < 250) {
            tries++
            val shuffled = NUMBER_TOKENS.shuffled(random)
            nonDesertIndices.forEachIndexed { i, hexIdx ->
                result[hexIdx] = shuffled[i % shuffled.size]
            }
            if (!hasAdjacentHotNumbers(result, neighborsByHex)) {
                return result
            }
        }

        nonDesertIndices.forEachIndexed { i, hexIdx ->
            result[hexIdx] = SPIRAL_NUMBERS[i % SPIRAL_NUMBERS.size]
        }
        return result
    }

    private fun hasAdjacentHotNumbers(
        numbers: List<Int?>,
        neighborsByHex: List<List<Int>>
    ): Boolean {
        for (idx in numbers.indices) {
            val n = numbers[idx]
            if (n == 6 || n == 8) {
                for (nid in neighborsByHex[idx]) {
                    val adj = numbers[nid]
                    if (adj == 6 || adj == 8) return true
                }
            }
        }
        return false
    }

    private fun MutableHex.toImmutable(): HexTile = HexTile(
        id = id,
        q = q,
        r = r,
        cx = cx,
        cy = cy,
        corners = corners,
        vertices = vertices.toList(),
        edges = edges.toList(),
        neighbors = neighbors.toList(),
        terrain = terrain,
        number = number,
        islandId = islandId,
        isFog = isFog
    )

    private fun MutableVertex.toImmutable(): BoardVertex = BoardVertex(
        id = id,
        x = x,
        y = y,
        hexes = hexes.toList(),
        edges = edges.toList(),
        neighbors = neighbors.toList(),
        port = port
    )
}

