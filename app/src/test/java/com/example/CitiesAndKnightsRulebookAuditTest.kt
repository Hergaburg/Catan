package com.example

import com.example.data.LocalSaveStore
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionAiEngine
import com.example.domain.ExpansionRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.BUILD_COST_ACTIVATE_KNIGHT
import com.example.model.BUILD_COST_KNIGHT
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.KnightPiece
import com.example.model.MetropolisClaim
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.TerrainType
import com.example.model.UiMode
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel
import java.io.File
import java.nio.file.Files
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CitiesAndKnightsRulebookAuditTest {

    private fun newCkBoard(seed: Int = 101) = BoardGenerator.generateBoard(
        config = BoardRandomizerConfig(),
        expansionMode = ExpansionMode.CITIES_AND_KNIGHTS,
        random = Random(seed)
    )

    @Suppress("UNCHECKED_CAST")
    private fun setVmState(vm: GameViewModel, transform: (AppUiState) -> AppUiState) {
        val field = GameViewModel::class.java.getDeclaredField("_state")
        field.isAccessible = true
        val flow = field.get(vm) as MutableStateFlow<AppUiState>
        flow.value = transform(flow.value)
    }

    private fun invokePrivateNoArg(vm: GameViewModel, methodName: String) {
        val m = GameViewModel::class.java.getDeclaredMethod(methodName)
        m.isAccessible = true
        m.invoke(vm)
    }

    private fun findRoadChain(board: com.example.model.GameBoard, length: Int): Pair<List<Int>, List<Int>> {
        // Returns (vertices[0..length], edges[0..length-1]) forming a simple land path
        val landEdges = board.edges.filter { it.edgeTerrain != com.example.model.EdgeTerrain.SEA }
        val adj = mutableMapOf<Int, MutableList<Pair<Int, Int>>>()
        landEdges.forEach { e ->
            adj.getOrPut(e.v1) { mutableListOf() }.add(e.v2 to e.id)
            adj.getOrPut(e.v2) { mutableListOf() }.add(e.v1 to e.id)
        }
        val pathV = mutableListOf<Int>()
        val pathE = mutableListOf<Int>()
        val usedV = mutableSetOf<Int>()

        fun dfs(cur: Int): Boolean {
            if (pathE.size == length) return true
            for ((next, eid) in adj[cur].orEmpty()) {
                if (next in usedV) continue
                usedV.add(next)
                pathV.add(next)
                pathE.add(eid)
                if (dfs(next)) return true
                pathE.removeAt(pathE.lastIndex)
                pathV.removeAt(pathV.lastIndex)
                usedV.remove(next)
            }
            return false
        }

        for (start in adj.keys) {
            usedV.clear()
            pathV.clear()
            pathE.clear()
            usedV.add(start)
            pathV.add(start)
            if (dfs(start)) return pathV.toList() to pathE.toList()
        }
        error("Could not find road chain of length $length")
    }

    // =========================================================================
    // 1. KNIGHT ACTIONS, STATES & SUPPLY LIMITS
    // =========================================================================

    @Test
    fun knightSupplyLimits_andBuildInactive_enforced() {
        val board = newCkBoard()
        val (verts, edges) = findRoadChain(board, 5)
        val roads = edges.associateWith { 0 }

        // Costs: Basic knight = 1 Wool + 1 Ore; Activate = 1 Grain
        assertEquals(mapOf(ResourceType.WOOL to 1, ResourceType.ORE to 1), BUILD_COST_KNIGHT)
        assertEquals(mapOf(ResourceType.GRAIN to 1), BUILD_COST_ACTIVATE_KNIGHT)

        // 2 Basic knights -> cannot recruit a 3rd Basic knight
        val twoBasic = mapOf(
            verts[0] to KnightPiece(owner = 0, strength = 1, isActive = false),
            verts[1] to KnightPiece(owner = 0, strength = 1, isActive = false)
        )
        assertFalse(ExpansionRulesEngine.canRecruitBasicKnight(0, twoBasic))
        assertTrue(
            ExpansionRulesEngine.getValidKnightPlacementVertices(0, board, emptyMap(), roads, emptyMap(), twoBasic).isEmpty()
        )

        // 2 Strong knights -> cannot promote a Basic knight to a 3rd Strong knight
        val playerWithFortress = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            cityImprovements = mapOf(CityImprovementTrack.POLITICS to 3)
        )
        val twoStrongPlusBasic = mapOf(
            verts[0] to KnightPiece(owner = 0, strength = 2, isActive = false),
            verts[1] to KnightPiece(owner = 0, strength = 2, isActive = false),
            verts[2] to KnightPiece(owner = 0, strength = 1, isActive = false)
        )
        assertFalse(
            ExpansionRulesEngine.canPromoteKnight(verts[2], 0, playerWithFortress, twoStrongPlusBasic, turnNumber = 5)
        )

        // 2 Mighty knights -> cannot promote a Strong knight to a 3rd Mighty knight
        val twoMightyPlusStrong = mapOf(
            verts[0] to KnightPiece(owner = 0, strength = 3, isActive = false),
            verts[1] to KnightPiece(owner = 0, strength = 3, isActive = false),
            verts[2] to KnightPiece(owner = 0, strength = 2, isActive = false)
        )
        assertFalse(
            ExpansionRulesEngine.canPromoteKnight(verts[2], 0, playerWithFortress, twoMightyPlusStrong, turnNumber = 5)
        )

        // Deserter tier selection respects 2-per-tier cap and falls back to lower tier
        assertEquals(1, ExpansionRulesEngine.pickAvailableKnightTier(0, desiredStrength = 2, knights = twoStrongPlusBasic))
        assertNull(
            ExpansionRulesEngine.pickAvailableKnightTier(
                0,
                desiredStrength = 3,
                knights = mapOf(
                    verts[0] to KnightPiece(0, 1),
                    verts[1] to KnightPiece(0, 1),
                    verts[2] to KnightPiece(0, 2),
                    verts[3] to KnightPiece(0, 2),
                    verts[4] to KnightPiece(0, 3),
                    verts[5] to KnightPiece(0, 3)
                )
            )
        )
    }

    @Test
    fun knightActivation_blocksSameTurnAction_andPromotionPreservesStateWithOnePerTurnLimit() {
        val board = newCkBoard()
        val (verts, edges) = findRoadChain(board, 3)
        val roads = edges.associateWith { 0 }

        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = false)

        val p0 = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.GRAIN to 5,
                ResourceType.WOOL to 5,
                ResourceType.ORE to 5,
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0
            ),
            cityImprovements = mapOf(CityImprovementTrack.POLITICS to 2)
        )
        val p1 = PlayerState(id = 1, name = "Freya", isHuman = false)

        setVmState(vm) {
            it.copy(
                board = board,
                players = listOf(p0, p1),
                phase = GamePhase.PLAY,
                currentPlayer = 0,
                turnNumber = 4,
                hasRolled = true,
                busy = false,
                firstBarbarianAttackResolved = true,
                robberHex = board.desertHexId,
                roads = roads,
                knights = mapOf(verts[0] to KnightPiece(owner = 0, strength = 1, isActive = false, builtTurn = 3)),
                uiMode = UiMode.IDLE
            )
        }

        // Activate on Turn 4 -> sets activatedTurn = 4 and blocks action on Turn 4
        vm.activateKnight(verts[0])
        val afterAct = vm.state.value.knights[verts[0]]!!
        assertTrue(afterAct.isActive)
        assertEquals(4, afterAct.activatedTurn)
        assertFalse(afterAct.canPerformAction(4))
        assertTrue(afterAct.canPerformAction(5))

        // Trying to start move on Turn 4 must be rejected
        vm.startMoveKnight(verts[0])
        assertEquals(UiMode.IDLE, vm.state.value.uiMode)

        // Promote Basic -> Strong on Turn 4: preserves isActive=true and activatedTurn=4, sets promotedTurn=4
        vm.promoteKnight(verts[0])
        val afterPromo = vm.state.value.knights[verts[0]]!!
        assertEquals(2, afterPromo.strength)
        assertTrue(afterPromo.isActive)
        assertEquals(4, afterPromo.activatedTurn)
        assertEquals(4, afterPromo.promotedTurn)

        // Even with Politics Lv 3 AND Smith free upgrades, same knight cannot promote a 2nd time on Turn 4
        setVmState(vm) { st ->
            st.copy(
                players = st.players.mapIndexed { idx, pl ->
                    if (idx == 0) pl.copy(cityImprovements = pl.cityImprovements + (CityImprovementTrack.POLITICS to 3)) else pl
                },
                smithUpgradesLeft = 2
            )
        }
        vm.promoteKnight(verts[0])
        assertEquals(2, vm.state.value.knights[verts[0]]!!.strength)

        // On Turn 5 without Politics Lv 3 -> cannot promote Strong -> Mighty
        setVmState(vm) { st ->
            st.copy(
                turnNumber = 5,
                smithUpgradesLeft = 0,
                players = st.players.mapIndexed { idx, pl ->
                    if (idx == 0) pl.copy(cityImprovements = pl.cityImprovements + (CityImprovementTrack.POLITICS to 2)) else pl
                }
            )
        }
        vm.promoteKnight(verts[0])
        assertEquals(2, vm.state.value.knights[verts[0]]!!.strength)

        // With Politics Lv 3 on Turn 5 -> promotes Strong -> Mighty and preserves isActive=true
        setVmState(vm) { st ->
            st.copy(
                players = st.players.mapIndexed { idx, pl ->
                    if (idx == 0) pl.copy(cityImprovements = pl.cityImprovements + (CityImprovementTrack.POLITICS to 3)) else pl
                }
            )
        }
        vm.promoteKnight(verts[0])
        val mighty = vm.state.value.knights[verts[0]]!!
        assertEquals(3, mighty.strength)
        assertTrue(mighty.isActive)
        assertEquals(5, mighty.promotedTurn)

        // Moving the Mighty knight on Turn 5 succeeds, deactivates it, and marks actedTurn=5
        vm.startMoveKnight(verts[0])
        assertEquals(UiMode.MOVE_KNIGHT_DEST, vm.state.value.uiMode)
        vm.onVertexTapped(verts[2])
        assertNull(vm.state.value.knights[verts[0]])
        val moved = vm.state.value.knights[verts[2]]!!
        assertFalse(moved.isActive)
        assertEquals(5, moved.actedTurn)
        assertFalse(moved.canPerformAction(5))
    }

    @Test
    fun enemyKnight_breaksLongestRoadAndBlocksBuilding_butOwnKnightPassesThroughAndDisplaces() {
        val board = newCkBoard()
        val (verts, edges) = findRoadChain(board, 4)
        // Player 0 owns a 4-road chain: verts[0] -e0- verts[1] -e1- verts[2] -e2- verts[3] -e3- verts[4]
        val roads = mapOf(
            edges[0] to 0,
            edges[1] to 0,
            edges[2] to 0,
            edges[3] to 0
        )

        // Enemy knight placed at verts[2] splits Player 0's 4-road chain into 2 + 2
        val knightsWithEnemy = mapOf(
            verts[0] to KnightPiece(owner = 0, strength = 2, isActive = true, activatedTurn = 1),
            verts[2] to KnightPiece(owner = 1, strength = 1, isActive = false, builtTurn = 1)
        )

        // 1. Enemy knight breaks Longest Road (4 -> 2)
        assertEquals(4, CatanRulesEngine.computeLongestRoad(0, board, emptyMap(), roads, emptyMap()))
        assertEquals(2, CatanRulesEngine.computeLongestRoad(0, board, emptyMap(), roads, knightsWithEnemy))
        assertEquals(2, ExpansionRulesEngine.computeLongestTradeRoutePath(0, board, emptyMap(), roads, emptyMap(), knightsWithEnemy).size)

        // 2. Enemy knight blocks building a road past verts[2] when Player 0 only built up to verts[2]
        val halfRoads = mapOf(edges[0] to 0, edges[1] to 0)
        val validNextRoads = CatanRulesEngine.getValidRoadEdges(0, null, board, emptyMap(), halfRoads, emptyMap(), knightsWithEnemy)
        assertFalse("Enemy knight at verts[2] must block building edge[2] past it", validNextRoads.contains(edges[2]))

        // 3. Player 0's active Strong knight at verts[0] can stop on verts[2] to displace weaker enemy knight,
        //    but opposing knights block passage along roads to verts[3] and verts[4]
        val moveDests = ExpansionRulesEngine.getValidKnightMoveVertices(
            fromVid = verts[0],
            pid = 0,
            strength = 2,
            board = board,
            buildings = emptyMap(),
            roads = roads,
            knights = knightsWithEnemy
        )
        assertTrue("Strong knight should be able to displace weaker enemy at verts[2]", moveDests.contains(verts[2]))
        assertFalse("Opposing knight at verts[2] must block passage to verts[3]", moveDests.contains(verts[3]))
        assertFalse("Opposing knight at verts[2] must block passage to verts[4]", moveDests.contains(verts[4]))

        // 4. Equal-strength enemy knight at verts[2]: CANNOT displace and CANNOT pass through to verts[3]
        val equalEnemy = mapOf(
            verts[0] to KnightPiece(owner = 0, strength = 2, isActive = true, activatedTurn = 1),
            verts[2] to KnightPiece(owner = 1, strength = 2, isActive = false, builtTurn = 1)
        )
        val equalDests = ExpansionRulesEngine.getValidKnightMoveVertices(
            fromVid = verts[0],
            pid = 0,
            strength = 2,
            board = board,
            buildings = emptyMap(),
            roads = roads,
            knights = equalEnemy
        )
        assertFalse("Cannot displace equal-strength enemy knight", equalDests.contains(verts[2]))
        assertFalse("Opposing equal-strength knight must block passage to verts[3]", equalDests.contains(verts[3]))

        // 5. Displacement retreat: enemy knight has a connected retreat road -> relocates there instead of disappearing
        val enemyRetreatEdge = board.vertices[verts[2]].edges.firstOrNull { eid -> eid !in edges }
        if (enemyRetreatEdge != null) {
            val retreatEdgeObj = board.edges[enemyRetreatEdge]
            val retreatVid = if (retreatEdgeObj.v1 == verts[2]) retreatEdgeObj.v2 else retreatEdgeObj.v1
            val roadsWithRetreat = roads + (enemyRetreatEdge to 1)
            val postMoveKnights = mapOf(verts[2] to KnightPiece(owner = 0, strength = 2, isActive = false, actedTurn = 5))
            val retreats = ExpansionRulesEngine.getValidKnightRetreatVertices(
                fromVid = verts[2],
                ownerId = 1,
                board = board,
                buildings = emptyMap(),
                roads = roadsWithRetreat,
                ships = emptyMap(),
                knights = postMoveKnights
            )
            assertTrue(retreats.contains(retreatVid))
        }
    }

    // =========================================================================
    // 2. BARBARIAN SHIP & ROBBER PRE-ATTACK LOCKOUT
    // =========================================================================

    @Test
    fun preFirstBarbarianAttack_locksRobberOffBoard_andUnlocksOnDesertAfterFirstRaid() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = false)

        val init = vm.state.value
        assertFalse(init.firstBarbarianAttackResolved)
        assertTrue(init.isRobberLockedOut)
        assertEquals(-1, init.robberHex)

        // Put a human player in PLAY phase with Bishop & an active knight adjacent to Desert
        val board = init.board
        val desertVid = board.hexes[board.desertHexId].vertices.first()
        val p0 = init.players[0].copy(
            progressCards = listOf(ProgressCardType.BISHOP)
        )
        setVmState(vm) {
            it.copy(
                phase = GamePhase.PLAY,
                currentPlayer = 0,
                turnNumber = 3,
                hasRolled = true,
                busy = false,
                players = listOf(p0) + it.players.drop(1),
                knights = mapOf(desertVid to KnightPiece(owner = 0, strength = 1, isActive = true, activatedTurn = 1)),
                uiMode = UiMode.IDLE
            )
        }

        // Bishop & Knight Robber chase MUST be blocked before first Barbarian attack
        vm.playProgressCard(0)
        assertEquals(UiMode.IDLE, vm.state.value.uiMode)
        assertEquals(listOf(ProgressCardType.BISHOP), vm.state.value.players[0].progressCards)

        assertFalse(
            ExpansionRulesEngine.canKnightChaseRobber(
                knightVid = desertVid,
                robberHex = vm.state.value.robberHex,
                board = board,
                knights = vm.state.value.knights,
                turnNumber = 3,
                robberUnlocked = !vm.state.value.isRobberLockedOut
            )
        )
        assertNull(
            ExpansionAiEngine.chooseKnightRobberChaseVertex(
                aiId = 0,
                robberHex = vm.state.value.robberHex,
                turnNumber = 3,
                difficulty = AiDifficulty.MASTER,
                barbarianPosition = 2,
                board = board,
                buildings = emptyMap(),
                knights = vm.state.value.knights,
                metropolises = emptyMap()
            )
        )

        // Persistence round-trip preserves off-board robberHex (-1), firstBarbarianAttackResolved=false,
        // and KnightPiece activatedTurn/promotedTurn
        val tmpDir: File = Files.createTempDirectory("ck_audit_save").toFile()
        try {
            val store = LocalSaveStore(tmpDir)
            setVmState(vm) { st ->
                st.copy(
                    knights = mapOf(
                        desertVid to KnightPiece(
                            owner = 0,
                            strength = 2,
                            isActive = true,
                            builtTurn = 1,
                            actedTurn = 2,
                            activatedTurn = 3,
                            promotedTurn = 3
                        )
                    )
                )
            }
            val saved = store.save("slot_1", "CK Audit", false, vm.state.value)
            assertNotNull(saved)
            val loaded = store.load("slot_1")!!
            assertFalse(loaded.firstBarbarianAttackResolved)
            assertEquals(-1, loaded.robberHex)
            val restoredK = loaded.knights[desertVid]!!
            assertEquals(3, restoredK.activatedTurn)
            assertEquals(3, restoredK.promotedTurn)
        } finally {
            tmpDir.deleteRecursively()
        }

        // Resolve first Barbarian attack -> track resets to 0, all knights deactivated,
        // Robber enters the Desert and unlocks!
        setVmState(vm) { it.copy(barbarianPosition = 7) }
        invokePrivateNoArg(vm, "deactivateAllKnightsAndResetBarbarians")
        val afterRaid = vm.state.value
        assertEquals(0, afterRaid.barbarianPosition)
        assertTrue(afterRaid.firstBarbarianAttackResolved)
        assertFalse(afterRaid.isRobberLockedOut)
        assertEquals(board.desertHexId, afterRaid.robberHex)
        assertTrue(afterRaid.knights.values.all { !it.isActive })

        // Now Bishop is allowed
        vm.playProgressCard(0)
        assertEquals(UiMode.MOVE_ROBBER, vm.state.value.uiMode)
    }

    @Test
    fun handLimitWithCityWalls_capsAtThreeWallsAndIgnoresSettlements() {
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.CITY),
            1 to Building(owner = 0, type = BuildingType.CITY),
            2 to Building(owner = 0, type = BuildingType.CITY),
            3 to Building(owner = 0, type = BuildingType.CITY),
            4 to Building(owner = 0, type = BuildingType.SETTLEMENT)
        )
        assertEquals(7, ExpansionRulesEngine.getHandLimit(0, buildings, emptySet()))
        assertEquals(9, ExpansionRulesEngine.getHandLimit(0, buildings, setOf(0)))
        assertEquals(13, ExpansionRulesEngine.getHandLimit(0, buildings, setOf(0, 1, 2)))
        // Even if 4 walls somehow existed, hand limit is strictly capped at 13 (max 3 walls)
        assertEquals(13, ExpansionRulesEngine.getHandLimit(0, buildings, setOf(0, 1, 2, 3)))
        // Downgraded settlement vertex does not count as a City Wall
        assertEquals(7, ExpansionRulesEngine.getHandLimit(0, buildings, setOf(4)))
    }

    // =========================================================================
    // 3 & 4. BARBARIAN PILLAGE, PRODUCTION, METROPOLISES, ALCHEMIST, SABOTEUR & LIMIT
    // =========================================================================

    @Test
    fun cityProduction_metropolisNonMetroCityRequirement_andStealingAtLevel5() {
        // Verify terrain -> commodity mapping for Cities:
        // Hills & Fields have null commodity (produce 2 Brick / 2 Grain);
        // Forest -> Paper, Pasture -> Cloth, Mountains -> Coin (1 res + 1 comm)
        assertNull(TerrainType.HILLS.commodity)
        assertNull(TerrainType.FIELDS.commodity)
        assertEquals(CommodityType.PAPER, TerrainType.FOREST.commodity)
        assertEquals(CommodityType.CLOTH, TerrainType.PASTURE.commodity)
        assertEquals(CommodityType.COIN, TerrainType.MOUNTAINS.commodity)

        val p0 = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            commodities = mapOf(CommodityType.CLOTH to 5, CommodityType.PAPER to 5, CommodityType.COIN to 5),
            cityImprovements = mapOf(
                CityImprovementTrack.TRADE to 3,
                CityImprovementTrack.SCIENCE to 3,
                CityImprovementTrack.POLITICS to 3
            )
        )
        val p1 = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            commodities = mapOf(CommodityType.CLOTH to 5),
            cityImprovements = mapOf(CityImprovementTrack.TRADE to 4)
        )

        // Player 0 has 1 City at vertex 10 -> can buy Trade Lv 4 and claim Trade Metropolis
        val buildingsOneCity = mapOf(
            10 to Building(owner = 0, type = BuildingType.CITY),
            20 to Building(owner = 1, type = BuildingType.CITY)
        )
        assertTrue(
            ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = 0,
                track = CityImprovementTrack.TRADE,
                player = p0,
                buildings = buildingsOneCity,
                craneDiscountActive = false,
                metropolises = emptyMap()
            )
        )
        val tradeMetro = ExpansionRulesEngine.evaluateMetropolisClaim(
            track = CityImprovementTrack.TRADE,
            pid = 0,
            newLevel = 4,
            players = listOf(p0.copy(cityImprovements = p0.cityImprovements + (CityImprovementTrack.TRADE to 4)), p1),
            buildings = buildingsOneCity,
            metropolises = emptyMap()
        )
        assertNotNull(tradeMetro)
        assertEquals(0, tradeMetro!!.ownerId)
        assertEquals(10, tradeMetro.vertexId)

        val metros = mapOf(CityImprovementTrack.TRADE to tradeMetro)

        // With only 1 City (now a Metropolis), Player 0 is immune to pillaging...
        assertTrue(ExpansionRulesEngine.getPillagableCities(0, buildingsOneCity, metros).isEmpty())
        // ...and CANNOT purchase Level 4 on Science (needs an open non-Metropolis city!)
        assertFalse(
            ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = 0,
                track = CityImprovementTrack.SCIENCE,
                player = p0,
                buildings = buildingsOneCity,
                craneDiscountActive = false,
                metropolises = metros
            )
        )
        // ...and evaluateMetropolisClaim never stacks a 2nd Metropolis onto vertex 10
        assertNull(
            ExpansionRulesEngine.evaluateMetropolisClaim(
                track = CityImprovementTrack.SCIENCE,
                pid = 0,
                newLevel = 4,
                players = listOf(p0.copy(cityImprovements = p0.cityImprovements + (CityImprovementTrack.SCIENCE to 4)), p1),
                buildings = buildingsOneCity,
                metropolises = metros
            )
        )

        // Rival reaching Lv 4 on Trade does NOT steal from Player 0 at Lv 4; reaching Lv 5 DOES steal!
        val p0At4 = p0.copy(cityImprovements = p0.cityImprovements + (CityImprovementTrack.TRADE to 4))
        assertNull(
            ExpansionRulesEngine.evaluateMetropolisClaim(
                track = CityImprovementTrack.TRADE,
                pid = 1,
                newLevel = 4,
                players = listOf(p0At4, p1),
                buildings = buildingsOneCity,
                metropolises = metros
            )
        )
        val stolen = ExpansionRulesEngine.evaluateMetropolisClaim(
            track = CityImprovementTrack.TRADE,
            pid = 1,
            newLevel = 5,
            players = listOf(p0At4, p1.copy(cityImprovements = mapOf(CityImprovementTrack.TRADE to 5))),
            buildings = buildingsOneCity,
            metropolises = metros
        )
        assertNotNull(stolen)
        assertEquals(1, stolen!!.ownerId)
        assertEquals(20, stolen.vertexId)

        // Pillaged player with 0 cities keeps city improvements but cannot buy new upgrades
        val buildingsNoCityForP0 = mapOf(10 to Building(owner = 0, type = BuildingType.SETTLEMENT))
        assertFalse(
            ExpansionRulesEngine.canUpgradeCityImprovement(
                pid = 0,
                track = CityImprovementTrack.POLITICS,
                player = p0,
                buildings = buildingsNoCityForP0,
                craneDiscountActive = false,
                metropolises = emptyMap()
            )
        )
    }

    @Test
    fun alchemistConsumesCardAndLocksModal_saboteurDropsHalfCombinedCards_andVpCardsExemptFromLimit() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = false, turnOrderOverride = listOf(0, 1, 2, 3))

        val decks = ExpansionRulesEngine.createProgressDecks()
        val initialSciSize = decks[ProgressCardDeck.SCIENCE]!!.size

        // Setup 3 players:
        // p0 (human, 4 VP): holds Alchemist, Saboteur, plus Printer & Constitution (face-up VP cards)
        // p1 (rival, 4 VP >= 4): 3 resources + 4 commodities = 7 cards -> Saboteur drops 7/2 = 3 cards
        // p2 (rival, 3 VP < 4): 6 resources -> unaffected by Saboteur
        val p0 = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            progressCards = listOf(ProgressCardType.ALCHEMIST, ProgressCardType.SABOTEUR),
            revealedVpProgressCards = listOf(ProgressCardType.PRINTER, ProgressCardType.CONSTITUTION)
        )
        val p1 = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(ResourceType.BRICK to 2, ResourceType.LUMBER to 1),
            commodities = mapOf(CommodityType.PAPER to 2, CommodityType.CLOTH to 2)
        )
        val p2 = PlayerState(
            id = 2,
            name = "Orin",
            isHuman = false,
            res = mapOf(ResourceType.ORE to 6)
        )
        // Buildings give VP: p0=2 (city)+2(revealed VP)=4; p1=4 (2 cities); p2=3 (city+settlement)
        val buildings = mapOf(
            0 to Building(0, BuildingType.CITY),
            2 to Building(1, BuildingType.CITY),
            4 to Building(1, BuildingType.CITY),
            6 to Building(2, BuildingType.CITY),
            8 to Building(2, BuildingType.SETTLEMENT)
        )

        // VP Progress cards do not count toward the 4 ordinary Progress Card hand limit
        val fourOrdinaryPlusTwoVp = p0.copy(
            progressCards = listOf(
                ProgressCardType.ALCHEMIST,
                ProgressCardType.CRANE,
                ProgressCardType.MINING,
                ProgressCardType.SMITH
            ),
            revealedVpProgressCards = listOf(ProgressCardType.PRINTER, ProgressCardType.CONSTITUTION)
        )
        assertEquals(4, fourOrdinaryPlusTwoVp.ordinaryProgressCards.size)
        assertEquals(2, fourOrdinaryPlusTwoVp.allVpProgressCards.size)

        setVmState(vm) {
            it.copy(
                phase = GamePhase.PLAY,
                currentPlayer = 0,
                turnNumber = 2,
                hasRolled = false,
                busy = false,
                players = listOf(p0, p1, p2),
                buildings = buildings,
                progressDecks = decks,
                uiMode = UiMode.IDLE
            )
        }

        // Play Alchemist pre-roll: consumes card, returns to bottom of Science deck, opens non-dismissible AlchemistDice modal
        vm.playProgressCard(0)
        assertEquals(ActiveModal.AlchemistDice, vm.state.value.activeModal)
        assertFalse(vm.state.value.players[0].progressCards.contains(ProgressCardType.ALCHEMIST))
        assertEquals(initialSciSize + 1, vm.state.value.progressDecks[ProgressCardDeck.SCIENCE]!!.size)
        assertEquals(ProgressCardType.ALCHEMIST, vm.state.value.progressDecks[ProgressCardDeck.SCIENCE]!!.first())

        // Modal cannot be accidentally dismissed before confirming dice
        vm.closeModal()
        assertEquals(ActiveModal.AlchemistDice, vm.state.value.activeModal)

        // Confirm Alchemist dice -> sets override and closes modal
        vm.confirmAlchemistDice(3, 5)
        assertEquals(3 to 5, vm.state.value.alchemistOverride)
        assertNull(vm.state.value.activeModal)

        // Simulate post-roll and play Saboteur (now at index 0)
        setVmState(vm) { it.copy(hasRolled = true) }
        vm.playProgressCard(0)

        // p1 (4 VP >= 4 VP, 7 combined cards) loses floor(7/2) = 3 cards -> 4 cards left
        assertEquals(4, vm.state.value.players[1].totalCards)
        // p2 (3 VP < 4 VP, 6 cards) is untouched
        assertEquals(6, vm.state.value.players[2].totalCards)
    }
}
