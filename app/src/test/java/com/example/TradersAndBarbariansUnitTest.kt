package com.example

import com.example.data.LocalSaveStore
import com.example.domain.AiStrategyEngine
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionAiEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.BoardMode
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.DevCardType
import com.example.model.EventCardKind
import com.example.model.ExpansionMode
import com.example.model.FishActionType
import com.example.model.GamePhase
import com.example.model.KnightPiece
import com.example.model.MetropolisClaim
import com.example.model.CityImprovementTrack
import com.example.model.PlayerState
import com.example.model.ResourceType
import com.example.model.SeafarersScenario
import com.example.model.ShipPiece
import com.example.model.TerrainType
import com.example.model.TradersVariantConfig
import com.example.model.UiMode
import com.example.network.LanLobbySnapshot
import com.example.network.LanProtocol
import com.example.viewmodel.GameViewModel
import java.nio.file.Files
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TradersAndBarbariansUnitTest {

    // =========================================================================
    // 1. HARBORMASTER RULES & EDGE CASES
    // =========================================================================
    @Test
    fun harbormaster_increasesWinTargetByOneAcrossAllModes() {
        val off = TradersVariantConfig(enableHarbormaster = false)
        val on = TradersVariantConfig(enableHarbormaster = true)

        assertEquals(10, TradersRulesEngine.defaultVpTarget(ExpansionMode.BASE, off))
        assertEquals(11, TradersRulesEngine.defaultVpTarget(ExpansionMode.BASE, on))

        assertEquals(13, TradersRulesEngine.defaultVpTarget(ExpansionMode.SEAFARERS, off))
        assertEquals(14, TradersRulesEngine.defaultVpTarget(ExpansionMode.SEAFARERS, on))

        assertEquals(13, TradersRulesEngine.defaultVpTarget(ExpansionMode.CITIES_AND_KNIGHTS, off))
        assertEquals(14, TradersRulesEngine.defaultVpTarget(ExpansionMode.CITIES_AND_KNIGHTS, on))

        assertEquals(14, TradersRulesEngine.defaultVpTarget(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, off))
        assertEquals(15, TradersRulesEngine.defaultVpTarget(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, on))
    }

    @Test
    fun harbormaster_countsPointsStrictlyTransfersAndRecalculatesOnPillage() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        val harborVerts = board.vertices.filter { it.port != null }.map { it.id }
        val nonHarborVert = board.vertices.first { it.port == null }.id
        assertTrue(harborVerts.size >= 6)

        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Freya", isHuman = false),
            PlayerState(id = 2, name = "Orin", isHuman = false)
        )

        // Player 0: 1 Harbor Settlement (1 pt) + 1 Non-Harbor City (0 harbor pts) -> 1 pt (< 3, unclaimed)
        val b1 = mapOf(
            harborVerts[0] to Building(owner = 0, type = BuildingType.SETTLEMENT),
            nonHarborVert to Building(owner = 0, type = BuildingType.CITY)
        )
        assertEquals(1, TradersRulesEngine.calcHarborPoints(0, board, b1))
        assertNull(TradersRulesEngine.evaluateHarbormaster(players, board, b1, currentOwner = null))

        // Player 0 upgrades harbor settlement to City (2 pts) + adds another harbor settlement (1 pt) = 3 pts -> claims Harbormaster!
        val b2 = mapOf(
            harborVerts[0] to Building(owner = 0, type = BuildingType.CITY),
            harborVerts[1] to Building(owner = 0, type = BuildingType.SETTLEMENT)
        )
        assertEquals(3, TradersRulesEngine.calcHarborPoints(0, board, b2))
        val holder1 = TradersRulesEngine.evaluateHarbormaster(players, board, b2, currentOwner = null)
        assertEquals(0, holder1)

        // Confirm +2 VP awarded in calcTotalVP
        val vpWithHarbormaster = ExpansionRulesEngine.calcTotalVP(
            pid = 0,
            includeSecret = true,
            players = players,
            buildings = b2,
            longestRoadOwner = null,
            largestArmyOwner = null,
            metropolises = emptyMap(),
            merchant = null,
            harbormasterOwner = holder1
        )
        assertEquals(5, vpWithHarbormaster) // 1 city (2) + 1 settlement (1) + Harbormaster (2)

        // Player 1 ties at 3 Harbor Points -> MUST NOT transfer on a tie!
        val b3 = b2 + mapOf(
            harborVerts[2] to Building(owner = 1, type = BuildingType.CITY),
            harborVerts[3] to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )
        assertEquals(3, TradersRulesEngine.calcHarborPoints(1, board, b3))
        assertEquals(0, TradersRulesEngine.evaluateHarbormaster(players, board, b3, currentOwner = 0))

        // Player 1 reaches 4 Harbor Points (strictly > 3) -> steals Harbormaster!
        val b4 = b3 + (harborVerts[3] to Building(owner = 1, type = BuildingType.CITY))
        assertEquals(4, TradersRulesEngine.calcHarborPoints(1, board, b4))
        assertEquals(1, TradersRulesEngine.evaluateHarbormaster(players, board, b4, currentOwner = 0))

        // C&K Barbarian Pillage Case A: Player 1 loses one harbor city (4 -> 3 pts), ties Player 0 (3 pts) -> Player 1 keeps it
        val bPillagedTie = b4 + (harborVerts[3] to Building(owner = 1, type = BuildingType.SETTLEMENT))
        assertEquals(3, TradersRulesEngine.calcHarborPoints(1, board, bPillagedTie))
        assertEquals(1, TradersRulesEngine.evaluateHarbormaster(players, board, bPillagedTie, currentOwner = 1))

        // C&K Barbarian Pillage Case B: Player 1 loses second harbor city (3 -> 2 pts < 3) while Player 0 still has 3 pts -> transfers to Player 0!
        val bPillagedReassign = bPillagedTie + (harborVerts[2] to Building(owner = 1, type = BuildingType.SETTLEMENT))
        assertEquals(2, TradersRulesEngine.calcHarborPoints(1, board, bPillagedReassign))
        assertEquals(0, TradersRulesEngine.evaluateHarbormaster(players, board, bPillagedReassign, currentOwner = 1))

        // C&K Barbarian Pillage Case C: Player 0 also pillaged down to 2 pts -> no one has 3+, returns to bank (null)!
        val bPillagedBank = bPillagedReassign + (harborVerts[0] to Building(owner = 0, type = BuildingType.SETTLEMENT))
        assertEquals(2, TradersRulesEngine.calcHarborPoints(0, board, bPillagedBank))
        assertNull(TradersRulesEngine.evaluateHarbormaster(players, board, bPillagedBank, currentOwner = 0))

        // Metropolis city on harbor still counts as 2 Harbor Points
        val metropolises = mapOf(
            CityImprovementTrack.TRADE to MetropolisClaim(
                track = CityImprovementTrack.TRADE,
                ownerId = 0,
                vertexId = harborVerts[0]
            )
        )
        val bMetro = mapOf(
            harborVerts[0] to Building(owner = 0, type = BuildingType.CITY),
            harborVerts[1] to Building(owner = 0, type = BuildingType.SETTLEMENT)
        )
        assertEquals(3, TradersRulesEngine.calcHarborPoints(0, board, bMetro))
        val vpWithMetroAndHm = ExpansionRulesEngine.calcTotalVP(
            pid = 0,
            includeSecret = true,
            players = players,
            buildings = bMetro,
            longestRoadOwner = null,
            largestArmyOwner = null,
            metropolises = metropolises,
            merchant = null,
            harbormasterOwner = 0
        )
        assertEquals(7, vpWithMetroAndHm) // City(2) + Settle(1) + Metropolis(2) + Harbormaster(2)
    }

    // =========================================================================
    // 2. CATAN EVENT CARDS RULES & EDGE CASES
    // =========================================================================
    @Test
    fun eventDeck_matchesExact2d6DistributionAndNewYearAntiCountingPosition() {
        val baseCards = TradersRulesEngine.buildStandard36EventCards()
        assertEquals(36, baseCards.size)
        val countsByNumber = baseCards.groupingBy { it.number }.eachCount()
        assertEquals(
            mapOf(
                2 to 1,
                3 to 2,
                4 to 3,
                5 to 4,
                6 to 5,
                7 to 6,
                8 to 5,
                9 to 4,
                10 to 3,
                11 to 2,
                12 to 1
            ),
            countsByNumber
        )
        assertTrue(baseCards.none { it.kind == EventCardKind.NEW_YEAR })

        val deck = TradersRulesEngine.createShuffledEventDeck(Random(77))
        assertEquals(37, deck.size)
        // Top 31 playable cards (indices 0..30), New Year at index 31, bottom 5 untouched (indices 32..36)
        assertEquals(EventCardKind.NEW_YEAR, deck[31].kind)
        assertEquals(31, TradersRulesEngine.cardsBeforeNewYear(deck))

        // Draw all 31 cards before New Year — none should trigger reshuffle
        var curDeck = deck
        val bottom5Ids = deck.subList(32, 37).map { it.id }.toSet()
        val drawnBeforeReshuffle = mutableSetOf<String>()
        repeat(31) {
            val draw = TradersRulesEngine.drawNextEventCard(curDeck, Random(100 + it))
            assertFalse("Should not reshuffle before New Year at draw #$it", draw.reshuffledNewYear)
            assertTrue(draw.card.kind != EventCardKind.NEW_YEAR)
            drawnBeforeReshuffle.add(draw.card.id)
            curDeck = draw.remainingDeck
        }
        // Bottom 5 cards must NEVER have been drawn before New Year!
        assertTrue(drawnBeforeReshuffle.intersect(bottom5Ids).isEmpty())
        assertEquals(EventCardKind.NEW_YEAR, curDeck.first().kind)
        assertEquals(6, curDeck.size) // New Year + untouched 5

        // Next draw hits New Year -> immediately reshuffles all 36 + New Year and draws a fresh playable card!
        val reshuffleDraw = TradersRulesEngine.drawNextEventCard(curDeck, Random(999))
        assertTrue(reshuffleDraw.reshuffledNewYear)
        assertTrue(reshuffleDraw.card.kind != EventCardKind.NEW_YEAR)
        assertEquals(36, reshuffleDraw.remainingDeck.size) // 37 - 1 newly drawn
        assertEquals(EventCardKind.NEW_YEAR, reshuffleDraw.remainingDeck[30].kind)
    }

    @Test
    fun eventCards_tournamentAndConflictUseActiveKnightStrengthInCkVsPlayedKnightsInBase() {
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true, knights = 4),
            PlayerState(id = 1, name = "Freya", isHuman = false, knights = 1),
            PlayerState(id = 2, name = "Orin", isHuman = false, knights = 0)
        )
        // In C&K: Player 0 has 1 Mighty Knight (str 3) INACTIVE (active str 0);
        // Player 1 has 1 Strong Knight (str 2) ACTIVE (active str 2).
        val knights = mapOf(
            10 to KnightPiece(owner = 0, strength = 3, isActive = false),
            20 to KnightPiece(owner = 1, strength = 2, isActive = true)
        )

        // Base Game -> Player 0 leads with 4 played Knight dev cards
        assertEquals(
            listOf(0),
            TradersRulesEngine.getKnightStrengthLeaders(players, knights, isCitiesAndKnights = false)
        )
        // Cities & Knights -> Player 1 leads with 2 active knight strength (Player 0's inactive knight counts 0)
        assertEquals(
            listOf(1),
            TradersRulesEngine.getKnightStrengthLeaders(players, knights, isCitiesAndKnights = true)
        )
    }

    @Test
    fun earthquake_damagedRoadStillCountsForLongestRoadButBlocksNewRoadBuilding() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        // Build a continuous chain of 5 land edges for Player 0
        val startVertex = board.vertices.first { it.edges.size >= 2 }.id
        val chainEdges = mutableListOf<Int>()
        val visitedVerts = mutableSetOf(startVertex)
        var curV = startVertex
        while (chainEdges.size < 5) {
            val nextEdge = board.vertices[curV].edges.firstOrNull { eid ->
                eid !in chainEdges && board.edges[eid].let { e ->
                    val other = if (e.v1 == curV) e.v2 else e.v1
                    other !in visitedVerts
                }
            } ?: break
            chainEdges.add(nextEdge)
            val e = board.edges[nextEdge]
            curV = if (e.v1 == curV) e.v2 else e.v1
            visitedVerts.add(curV)
        }
        assertEquals(5, chainEdges.size)
        val roads = chainEdges.associateWith { 0 }
        val buildings = mapOf(startVertex to Building(owner = 0, type = BuildingType.SETTLEMENT))

        // Before Earthquake: player can build new roads and has Longest Road = 5
        assertEquals(5, CatanRulesEngine.computeLongestRoad(0, board, buildings, roads))
        val validBefore = CatanRulesEngine.getValidRoadEdges(
            pid = 0,
            anchorVertex = null,
            board = board,
            buildings = buildings,
            roads = roads,
            damagedRoads = emptySet()
        )
        assertTrue(validBefore.isNotEmpty())

        // After Earthquake: mark middle road as damaged
        val damaged = setOf(chainEdges[2])
        assertTrue(TradersRulesEngine.hasDamagedRoad(0, roads, damaged))

        // Damaged road STILL counts toward Longest Road (still 5!)
        assertEquals(5, CatanRulesEngine.computeLongestRoad(0, board, buildings, roads))
        assertEquals(5, ExpansionRulesEngine.computeLongestTradeRoute(0, board, buildings, roads, emptyMap(), emptyMap()))

        // Damaged road BLOCKS building any new roads until repaired!
        val validWhileDamaged = CatanRulesEngine.getValidRoadEdges(
            pid = 0,
            anchorVertex = null,
            board = board,
            buildings = buildings,
            roads = roads,
            damagedRoads = damaged
        )
        assertTrue("Player with a damaged road must not be able to build new roads", validWhileDamaged.isEmpty())
    }

    // =========================================================================
    // 3. FISHERMEN OF CATAN RULES & EDGE CASES
    // =========================================================================
    @Test
    fun fishermen_boardReplacesDesertWithLakeAndPlacesSixFishingGrounds() {
        val cfg = TradersVariantConfig(enableFishermen = true)
        listOf(
            ExpansionMode.BASE,
            ExpansionMode.SEAFARERS,
            ExpansionMode.CITIES_AND_KNIGHTS
        ).forEach { mode ->
            val board = BoardGenerator.generateBoard(
                config = BoardMode.BALANCED.toConfig(),
                expansionMode = mode,
                seafarersScenario = SeafarersScenario.NEW_SHORES,
                tradersConfig = cfg,
                random = Random(303 + mode.ordinal)
            )
            // Lake replaces Desert
            assertEquals("No Desert should remain in $mode with Fishermen", 0, board.hexes.count { it.terrain == TerrainType.DESERT })
            val lakes = board.hexes.filter { it.terrain == TerrainType.LAKE }
            assertEquals("Expected 1 Lake hex in $mode", 1, lakes.size)
            assertFalse("Robber must not be allowed on Lake", lakes.first().terrain.isRobberAllowed)

            // 6 coastal Fishing Grounds with exact numbers 4, 5, 6, 8, 9, 10
            assertEquals("Expected 6 Fishing Grounds in $mode", 6, board.fishingGrounds.size)
            assertEquals(
                listOf(4, 5, 6, 8, 9, 10),
                board.fishingGrounds.map { it.number }.sorted()
            )
            // Fishing Grounds must not overlap Harbors
            val harborEdges = board.harbors.map { it.edgeId }.toSet()
            assertTrue(board.fishingGrounds.none { it.edgeId in harborEdges })
        }
    }

    @Test
    fun fishermen_lakeProducesOn2_3_11_12AndFishingGroundProducesOnAssignedNumber() {
        val cfg = TradersVariantConfig(enableFishermen = true)
        val board = BoardGenerator.generateBoard(
            config = BoardMode.CLASSIC.toConfig(),
            expansionMode = ExpansionMode.BASE,
            tradersConfig = cfg,
            random = Random(515)
        )
        val lakeHex = board.hexes.first { it.terrain == TerrainType.LAKE }
        val lakeVertex = lakeHex.vertices.first()
        val fg = board.fishingGrounds.first()
        val fgVertex = fg.v1

        val buildings = mapOf(
            lakeVertex to Building(owner = 0, type = BuildingType.SETTLEMENT),
            fgVertex to Building(owner = 1, type = BuildingType.CITY)
        )

        // Lake produces on 2, 3, 11, 12 (1 token for settlement) and NOT on 4..10
        listOf(2, 3, 11, 12).forEach { roll ->
            val draws = TradersRulesEngine.computeFishDrawsForRoll(roll, board, buildings)
            assertEquals("Lake should yield 1 fish draw on $roll", 1, draws[0])
        }
        assertNull(TradersRulesEngine.computeFishDrawsForRoll(7, board, buildings)[0])

        // Fishing Ground produces 2 tokens for a City on its exact roll number
        val fgDraws = TradersRulesEngine.computeFishDrawsForRoll(fg.number, board, buildings)
        assertEquals(2, fgDraws[1])
    }

    @Test
    fun fishermen_discretePoolComposition_sevenTokenCapExcludesOldBoot_noChangeOnSpend() {
        val pool = TradersRulesEngine.createShuffledFishPool(Random(123))
        assertEquals(30, pool.size)
        assertEquals(11, pool.count { it == 1 })
        assertEquals(10, pool.count { it == 2 })
        assertEquals(8, pool.count { it == 3 })
        assertEquals(1, pool.count { it == TradersRulesEngine.OLD_BOOT_TOKEN })

        // Drawing Old Boot sets oldBootHolderId and does NOT consume a slot in the 7-token fish cap
        val handAt6 = listOf(1, 2, 1, 3, 2, 1)
        val testPool = listOf(TradersRulesEngine.OLD_BOOT_TOKEN, 3, 2) // drawn from back: 2, 3, then Boot
        val drawResult = TradersRulesEngine.drawFishTokensForPlayer(
            playerId = 0,
            drawCount = 3,
            currentHand = handAt6,
            currentPool = testPool,
            currentOldBootHolder = null
        )
        // 1st draw -> 2 (hand hits cap of 7); 2nd draw -> skipped because at 7-token cap!
        assertEquals(7, drawResult.updatedHand.size)
        assertEquals(listOf(1, 2, 1, 3, 2, 1, 2), drawResult.updatedHand)

        // Now verify Old Boot is STILL kept separately and doesn't count toward 7-token cap when drawn at 6 tokens
        val bootFirstPool = listOf(2, 3, TradersRulesEngine.OLD_BOOT_TOKEN) // last element is Boot
        val drawWithBoot = TradersRulesEngine.drawFishTokensForPlayer(
            playerId = 0,
            drawCount = 2,
            currentHand = handAt6,
            currentPool = bootFirstPool,
            currentOldBootHolder = null
        )
        assertTrue(drawWithBoot.drewOldBoot)
        assertEquals(0, drawWithBoot.updatedOldBootHolder)
        // Still drew the 3-fish token to reach 7 fish tokens PLUS holding the Old Boot!
        assertEquals(7, drawWithBoot.updatedHand.size)
        assertEquals(3, drawWithBoot.updatedHand.last())
        assertTrue(drawWithBoot.updatedHand.none { it == TradersRulesEngine.OLD_BOOT_TOKEN })

        // Discrete manual spend with NO CHANGE: hand [2, 3, 1], spend indices {0, 1} = 5 fish for 4-fish action
        val hand = listOf(2, 3, 1)
        val underpay = TradersRulesEngine.spendDiscreteFishTokens(
            hand = hand,
            selectedIndices = setOf(0, 2), // 2 + 1 = 3 < 4
            requiredCost = FishActionType.TAKE_BANK_RESOURCE.cost,
            fishPool = listOf(1, 1),
            random = Random(5)
        )
        assertNull("Underpaying must be rejected", underpay)

        val overpay = TradersRulesEngine.spendDiscreteFishTokens(
            hand = hand,
            selectedIndices = setOf(0, 1), // 2 + 3 = 5 >= 4 (wasted 1!)
            requiredCost = FishActionType.TAKE_BANK_RESOURCE.cost,
            fishPool = listOf(1, 1),
            random = Random(5)
        )
        assertNotNull(overpay)
        assertEquals(5, overpay!!.totalSpentValue)
        assertEquals(1, overpay.wastedOverpay)
        assertEquals(listOf(1), overpay.remainingHand) // NO change token returned!
        assertEquals(4, overpay.updatedPool.size) // original 2 + spent [2, 3] reshuffled into pool
        assertEquals(listOf(1, 1, 2, 3), overpay.updatedPool.sorted())
    }

    @Test
    fun fishermen_oldBootRaisesOnlyHoldersTargetWithoutSubtractingVpAndPassesByVisibleVp() {
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true, dev = listOf(DevCardType.VP, DevCardType.VP)), // 2 hidden VP
            PlayerState(id = 1, name = "Freya", isHuman = false),
            PlayerState(id = 2, name = "Orin", isHuman = false)
        )
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.CITY),        // P0 visible = 2, total = 4
            5 to Building(owner = 1, type = BuildingType.CITY),        // P1 visible = 2
            10 to Building(owner = 2, type = BuildingType.SETTLEMENT)  // P2 visible = 1
        )

        // Old Boot does NOT subtract 1 from Player 0's VP total (stays 4 total / 2 visible)
        val p0Total = ExpansionRulesEngine.calcTotalVP(0, true, players, buildings, null, null, emptyMap(), null, null)
        val p0Visible = ExpansionRulesEngine.calcTotalVP(0, false, players, buildings, null, null, emptyMap(), null, null)
        assertEquals(4, p0Total)
        assertEquals(2, p0Visible)

        // Instead, effective VP target is +1 ONLY for Player 0 (holder)
        assertEquals(11, TradersRulesEngine.effectiveVpTarget(baseVpTarget = 10, pid = 0, oldBootHolderId = 0))
        assertEquals(10, TradersRulesEngine.effectiveVpTarget(baseVpTarget = 10, pid = 1, oldBootHolderId = 0))

        // Eligible Old Boot pass targets use VISIBLE VP (excludes Player 0's 2 hidden VP cards):
        // Player 1 has 2 visible VP (>= P0's 2 visible VP -> eligible!), Player 2 has 1 (< 2 -> not eligible)
        val eligible = TradersRulesEngine.getEligibleOldBootTargets(
            holderId = 0,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            metropolises = emptyMap(),
            merchant = null,
            harbormasterOwner = null
        )
        assertEquals(listOf(1), eligible)
    }

    @Test
    fun fishermen_robberStartsOffBoardAndCannotBePlacedOnLake() {
        val vm = GameViewModel()
        vm.toggleFishermen()
        assertTrue(vm.state.value.tradersConfig.enableFishermen)

        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val st = vm.state.value
        assertEquals(-1, st.robberHex)

        // AI robber choice must never pick the Lake hex
        val lakeId = st.board.hexes.first { it.terrain == TerrainType.LAKE }.id
        val chosenRobberHex = AiStrategyEngine.chooseRobberHex(
            aiId = 1,
            difficulty = AiDifficulty.HARD,
            board = st.board,
            buildings = mapOf(st.board.hexes[lakeId].vertices.first() to Building(owner = 0, type = BuildingType.CITY)),
            players = st.players,
            robberHex = -1,
            longestRoadOwner = null,
            largestArmyOwner = null,
            vpTarget = st.vpTarget
        )
        assertTrue("AI must never place Robber on the Lake", chosenRobberHex != lakeId)
        assertTrue(st.board.hexes[chosenRobberHex].terrain.isRobberAllowed)
    }

    // =========================================================================
    // 4. VIEWMODEL TOGGLES, SAVE/LOAD & LAN MASKING ROUND-TRIP
    // =========================================================================
    @Test
    fun tradersVariants_saveLoadAndLanMaskingPreserveAllState() {
        val tempDir = Files.createTempDirectory("catan_traders_save_test").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.toggleHarbormaster()
            vm1.toggleEventCards()
            vm1.toggleFishermen()
            vm1.toggleFriendlyRobber()

            assertEquals(11, vm1.state.value.vpTarget) // Base 10 + 1 Harbormaster
            assertTrue(vm1.state.value.tradersConfig.enableFriendlyRobber)
            assertTrue("Friendly Robber" in vm1.state.value.tradersConfig.activeLabels())
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            val started = vm1.state.value
            assertEquals(-1, started.robberHex)
            assertEquals(37, started.eventDeck.size)
            assertEquals(30, started.fishPool.size)
            assertEquals(6, started.board.fishingGrounds.size)

            // Save to local slot and reload into a fresh ViewModel
            assertTrue(vm1.saveGameToSlot("slot_1", "Traders Match"))
            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.loadSavedGame("slot_1"))

            val loaded = vm2.state.value
            assertEquals(started.tradersConfig, loaded.tradersConfig)
            assertTrue(loaded.tradersConfig.enableFriendlyRobber)
            assertEquals(11, loaded.vpTarget)
            assertEquals(-1, loaded.robberHex)
            assertEquals(started.eventDeck, loaded.eventDeck)
            assertEquals(started.fishPool, loaded.fishPool)
            assertEquals(started.board.fishingGrounds, loaded.board.fishingGrounds)

            // LAN lobby round-trip preserves enableFriendlyRobber
            val lobbyJson = LanProtocol.encodeLobbyState(
                LanLobbySnapshot(
                    hostName = "Host",
                    expansionMode = ExpansionMode.BASE,
                    seafarersScenario = SeafarersScenario.NEW_SHORES,
                    playerCount = 4,
                    vpTarget = 11,
                    aiDifficulty = AiDifficulty.MEDIUM,
                    aiSpeed = loaded.aiSpeed,
                    tradersConfig = started.tradersConfig,
                    randomizerConfig = started.randomizerConfig,
                    seats = emptyList(),
                    previewBoard = started.board
                )
            )
            val decodedLobby = LanProtocol.parseEnvelope(lobbyJson)?.let {
                @Suppress("UNCHECKED_CAST")
                LanProtocol.decodeLobbyMap(it["lobby"] as? Map<String, Any?>)
            }
            assertNotNull(decodedLobby)
            assertEquals(started.tradersConfig, decodedLobby!!.tradersConfig)
            assertTrue(decodedLobby.tradersConfig.enableFriendlyRobber)

            // LAN snapshot masking: masks opponents' discrete fish token values as 0 while keeping counts & local values
            val stateWithFish = loaded.copy(
                players = loaded.players.mapIndexed { idx, p ->
                    when (idx) {
                        0 -> p.copy(fishTokens = listOf(1, 3))
                        1 -> p.copy(fishTokens = listOf(2, 2, 3))
                        else -> p
                    }
                },
                oldBootHolderId = 1
            )
            val maskedForSeat0 = LanProtocol.maskStateForRecipient(stateWithFish, recipientSeatId = 0)
            assertEquals(listOf(1, 3), maskedForSeat0.players[0].fishTokens)
            assertEquals(listOf(0, 0, 0), maskedForSeat0.players[1].fishTokens)
            assertEquals(1, maskedForSeat0.oldBootHolderId)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    // =========================================================================
    // 5. FRIENDLY ROBBER VARIANT RULES & EDGE CASES
    // =========================================================================
    @Test
    fun friendlyRobber_baseGameBlocksProtectedOpponentAndUnlocksAt3Vp() {
        val board = BoardGenerator.generateBoard(
            config = BoardRandomizerConfig(),
            expansionMode = ExpansionMode.BASE,
            tradersConfig = TradersVariantConfig(enableFriendlyRobber = true)
        )
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Rival", isHuman = false, res = mapOf(ResourceType.LUMBER to 2))
        )
        val landHexes = board.hexes.filter { it.isVisibleLand && it.terrain != TerrainType.DESERT }
        val targetHex = landHexes.first()
        val otherHex = landHexes.first { h -> h.id != targetHex.id && h.vertices.none { it in targetHex.vertices } }
        val thirdHex = landHexes.first { h ->
            h.id != targetHex.id && h.id != otherHex.id &&
                h.vertices.none { it in targetHex.vertices || it in otherHex.vertices }
        }

        // Rival starts at 2 visible VP (2 settlements)
        val v1 = targetHex.vertices[0]
        val v2 = targetHex.vertices[2]
        val twoVpBuildings = mapOf(
            v1 to Building(owner = 1, type = BuildingType.SETTLEMENT),
            v2 to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )

        assertTrue(TradersRulesEngine.isPlayerProtectedByFriendlyRobber(1, board, players, twoVpBuildings))
        val legalWhileProtected = TradersRulesEngine.getValidRobberHexes(
            moverId = 0,
            currentRobberHex = board.desertHexId,
            board = board,
            players = players,
            buildings = twoVpBuildings
        )
        assertFalse("Hex bordering <=2 VP opponent must be illegal", targetHex.id in legalWhileProtected)
        assertTrue("Uncontested hex remains legal", otherHex.id in legalWhileProtected)
        assertTrue(
            "Protected opponent cannot be stolen from",
            CatanRulesEngine.getStealTargets(targetHex.id, 0, board, twoVpBuildings, players).isEmpty()
        )

        // Rival builds a 3rd settlement -> 3 visible VP unlocks robber targeting and stealing
        val threeVpBuildings = twoVpBuildings + (thirdHex.vertices[0] to Building(owner = 1, type = BuildingType.SETTLEMENT))
        assertFalse(TradersRulesEngine.isPlayerProtectedByFriendlyRobber(1, board, players, threeVpBuildings))
        val legalOnceUnlocked = TradersRulesEngine.getValidRobberHexes(
            moverId = 0,
            currentRobberHex = board.desertHexId,
            board = board,
            players = players,
            buildings = threeVpBuildings
        )
        assertTrue("Hex bordering 3 VP opponent must unlock", targetHex.id in legalOnceUnlocked)
        assertEquals(listOf(1), CatanRulesEngine.getStealTargets(targetHex.id, 0, board, threeVpBuildings, players))
    }

    @Test
    fun friendlyRobber_hiddenBaseVpDevCardsDoNotRemoveProtection() {
        val board = BoardGenerator.generateBoard(
            config = BoardRandomizerConfig(),
            expansionMode = ExpansionMode.BASE,
            tradersConfig = TradersVariantConfig(enableFriendlyRobber = true)
        )
        val landHex = board.hexes.first { it.isVisibleLand && it.terrain != TerrainType.DESERT }
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(
                id = 1,
                name = "Rival",
                isHuman = false,
                dev = listOf(DevCardType.VP, DevCardType.VP) // +2 hidden VP (4 total, 2 visible)
            )
        )
        val buildings = mapOf(
            landHex.vertices[0] to Building(owner = 1, type = BuildingType.SETTLEMENT),
            landHex.vertices[2] to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )

        // Secret VP dev cards do NOT remove protection
        assertTrue(TradersRulesEngine.isPlayerProtectedByFriendlyRobber(1, board, players, buildings))
        val legal = TradersRulesEngine.getValidRobberHexes(0, board.desertHexId, board, players, buildings)
        assertFalse(landHex.id in legal)

        // Face-up VP (Longest Road = +2 visible VP -> 4 visible VP) DOES remove protection
        assertFalse(
            TradersRulesEngine.isPlayerProtectedByFriendlyRobber(
                pid = 1,
                board = board,
                players = players,
                buildings = buildings,
                longestRoadOwner = 1
            )
        )
        val legalWithRoad = TradersRulesEngine.getValidRobberHexes(
            moverId = 0,
            currentRobberHex = board.desertHexId,
            board = board,
            players = players,
            buildings = buildings,
            longestRoadOwner = 1
        )
        assertTrue(landHex.id in legalWithRoad)
    }

    @Test
    fun friendlyRobber_citiesAndKnightsUses3VpThreshold() {
        assertEquals(2, TradersRulesEngine.friendlyRobberThreshold(ExpansionMode.BASE))
        assertEquals(2, TradersRulesEngine.friendlyRobberThreshold(ExpansionMode.SEAFARERS))
        assertEquals(3, TradersRulesEngine.friendlyRobberThreshold(ExpansionMode.CITIES_AND_KNIGHTS))
        assertEquals(3, TradersRulesEngine.friendlyRobberThreshold(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS))

        val board = BoardGenerator.generateBoard(
            config = BoardRandomizerConfig(),
            expansionMode = ExpansionMode.CITIES_AND_KNIGHTS,
            tradersConfig = TradersVariantConfig(enableFriendlyRobber = true)
        )
        val landHex = board.hexes.first { it.isVisibleLand && it.terrain != TerrainType.DESERT }
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Rival", isHuman = false)
        )
        // Starting C&K setup: 1 Settlement + 1 City = 3 visible VP -> still protected!
        val threeVpBuildings = mapOf(
            landHex.vertices[0] to Building(owner = 1, type = BuildingType.SETTLEMENT),
            landHex.vertices[2] to Building(owner = 1, type = BuildingType.CITY)
        )
        assertTrue(TradersRulesEngine.isPlayerProtectedByFriendlyRobber(1, board, players, threeVpBuildings))
        assertFalse(
            landHex.id in TradersRulesEngine.getValidRobberHexes(0, board.desertHexId, board, players, threeVpBuildings)
        )

        // 4 visible VP unlocks targeting in C&K
        val fourVpBuildings = threeVpBuildings + (landHex.vertices[4] to Building(owner = 1, type = BuildingType.SETTLEMENT))
        assertFalse(TradersRulesEngine.isPlayerProtectedByFriendlyRobber(1, board, players, fourVpBuildings))
        assertTrue(
            landHex.id in TradersRulesEngine.getValidRobberHexes(0, board.desertHexId, board, players, fourVpBuildings)
        )
    }

    @Test
    fun friendlyRobber_seafarersPirateRespectsProtectedShipOwners() {
        val board = BoardGenerator.generateBoard(
            config = BoardRandomizerConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.NEW_SHORES,
            tradersConfig = TradersVariantConfig(enableFriendlyRobber = true)
        )
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Rival", isHuman = false, res = mapOf(ResourceType.ORE to 1))
        )
        val seaEdge = board.edges.first { e ->
            e.hexes.any { hid -> board.hexes[hid].isVisibleWater && hid != board.initialPirateHexId }
        }
        val targetSeaHexId = seaEdge.hexes.first { hid ->
            board.hexes[hid].isVisibleWater && hid != board.initialPirateHexId
        }
        val ships = mapOf(seaEdge.id to ShipPiece(owner = 1, builtTurn = 1))
        val landVerts = board.hexes.first { it.isVisibleLand }.vertices

        // Rival at 2 visible VP: sea hex adjacent to their ship is illegal and cannot steal
        val twoVpBuildings = mapOf(
            landVerts[0] to Building(owner = 1, type = BuildingType.SETTLEMENT),
            landVerts[2] to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )
        val legalSeaProtected = TradersRulesEngine.getValidPirateHexes(
            moverId = 0,
            currentPirateHex = board.initialPirateHexId,
            board = board,
            players = players,
            buildings = twoVpBuildings,
            ships = ships
        )
        assertFalse("Pirate cannot target sea hex bordering protected opponent's ship", targetSeaHexId in legalSeaProtected)
        assertTrue(
            "Pirate cannot steal from protected opponent",
            ExpansionRulesEngine.getPirateStealTargets(
                hexId = targetSeaHexId,
                thiefId = 0,
                board = board,
                ships = ships,
                players = players,
                buildings = twoVpBuildings
            ).isEmpty()
        )

        // Rival reaches 3 visible VP: sea hex unlocks and rival is stealable
        val threeVpBuildings = twoVpBuildings + (landVerts[4] to Building(owner = 1, type = BuildingType.SETTLEMENT))
        val legalSeaUnlocked = TradersRulesEngine.getValidPirateHexes(
            moverId = 0,
            currentPirateHex = board.initialPirateHexId,
            board = board,
            players = players,
            buildings = threeVpBuildings,
            ships = ships
        )
        assertTrue("Pirate unlocks sea hex once opponent reaches 3 visible VP", targetSeaHexId in legalSeaUnlocked)
        assertEquals(
            listOf(1),
            ExpansionRulesEngine.getPirateStealTargets(
                hexId = targetSeaHexId,
                thiefId = 0,
                board = board,
                ships = ships,
                players = players,
                buildings = threeVpBuildings
            )
        )
    }

    @Test
    fun friendlyRobber_noValidHexFallbackResolvesCleanlyWithoutSoftLock() {
        // Case 1: Base board with Desert — when every non-desert hex touches a protected rival, fallback allows Desert
        val baseBoard = BoardGenerator.generateBoard(
            config = BoardRandomizerConfig(),
            expansionMode = ExpansionMode.BASE,
            tradersConfig = TradersVariantConfig(enableFriendlyRobber = true)
        )
        val desertId = baseBoard.desertHexId
        val nonDesertHex = baseBoard.hexes.first { it.isVisibleLand && it.id != desertId }
        val basePlayers = (0..18).map { idx ->
            PlayerState(id = idx, name = "P$idx", isHuman = idx == 0)
        }
        // Place one 1-VP protected opponent settlement on every land hex (including Desert)
        val allBlockedBuildings = mutableMapOf<Int, Building>()
        var rivalId = 1
        for (h in baseBoard.hexes) {
            if (h.isVisibleLand) {
                val alreadyBlocked = h.vertices.any { v -> allBlockedBuildings[v] != null }
                if (!alreadyBlocked) {
                    val v = h.vertices.firstOrNull { it !in allBlockedBuildings }
                    if (v != null && rivalId < basePlayers.size) {
                        allBlockedBuildings[v] = Building(owner = rivalId, type = BuildingType.SETTLEMENT)
                        rivalId++
                    }
                }
            }
        }
        val fallbackFromNonDesert = TradersRulesEngine.getValidRobberHexes(
            moverId = 0,
            currentRobberHex = nonDesertHex.id,
            board = baseBoard,
            players = basePlayers,
            buildings = allBlockedBuildings
        )
        assertTrue(
            "When even the Desert borders a protected opponent, no legal hex exists and Robber stays put",
            fallbackFromNonDesert.isEmpty()
        )

        // When robber is ALREADY on Desert, no legal hex remains at all -> empty list & AI returns null
        val fallbackFromDesert = TradersRulesEngine.getValidRobberHexes(
            moverId = 0,
            currentRobberHex = desertId,
            board = baseBoard,
            players = basePlayers,
            buildings = allBlockedBuildings
        )
        assertTrue(fallbackFromDesert.isEmpty())
        assertNull(
            AiStrategyEngine.chooseRobberHexOrNull(
                aiId = 0,
                robberHex = desertId,
                vpTarget = 10,
                difficulty = AiDifficulty.HARD,
                board = baseBoard,
                buildings = allBlockedBuildings,
                players = basePlayers,
                longestRoadOwner = null,
                largestArmyOwner = null
            )
        )
        assertNull(
            ExpansionAiEngine.chooseRobberOrPirateTarget(
                aiId = 0,
                robberHex = desertId,
                pirateHex = null,
                vpTarget = 10,
                difficulty = AiDifficulty.HARD,
                board = baseBoard,
                buildings = allBlockedBuildings,
                ships = emptyMap(),
                players = basePlayers,
                longestRoadOwner = null,
                largestArmyOwner = null
            )
        )

        // Case 2: Fishermen (Lake replaces Desert) — no valid hex exists; playing a Knight leaves Robber in place and robs no one
        val vm = GameViewModel()
        vm.toggleFishermen()
        vm.toggleFriendlyRobber()
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val st = vm.state.value
        val fishBoard = st.board
        val fishBlockedBuildings = mutableMapOf<Int, Building>()
        val extraPlayers = (0..18).map { idx ->
            st.players.getOrNull(idx) ?: PlayerState(id = idx, name = "Rival $idx", isHuman = false)
        }.toMutableList()
        extraPlayers[0] = extraPlayers[0].copy(isHuman = true, dev = listOf(DevCardType.KNIGHT))
        extraPlayers[1] = extraPlayers[1].copy(
            res = ResourceType.entries.associateWith { if (it == ResourceType.ORE) 3 else 0 }
        )
        var nextProtectedPid = 1
        for (h in fishBoard.hexes) {
            if (h.isVisibleLand && h.terrain.isRobberAllowed) {
                val v = h.vertices.firstOrNull { it !in fishBlockedBuildings }
                if (v != null && nextProtectedPid < extraPlayers.size) {
                    fishBlockedBuildings[v] = Building(owner = nextProtectedPid, type = BuildingType.SETTLEMENT)
                    nextProtectedPid++
                }
            }
        }
        // Inject playable main-phase state via reflection on _state so we verify enterRobberMoveOrSkip end-to-end
        val stateField = GameViewModel::class.java.getDeclaredField("_state")
        stateField.isAccessible = true
        @Suppress("UNCHECKED_CAST")
        val mutableFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val originalRobberHex = st.robberHex
        mutableFlow.value = st.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            hasRolled = true,
            uiMode = UiMode.IDLE,
            players = extraPlayers,
            buildings = fishBlockedBuildings
        )

        vm.playDevCard(0)
        val afterKnight = vm.state.value
        assertEquals("Should return to IDLE without soft-locking", UiMode.IDLE, afterKnight.uiMode)
        assertEquals("Robber must stay on its original hex", originalRobberHex, afterKnight.robberHex)
        assertEquals("No cards may be stolen when Robber stays put", 3, afterKnight.players[1].totalResources)
        assertEquals("Mover must not receive any stolen card", 0, afterKnight.players[0].totalResources)
        assertTrue(
            "Should log Friendly Robber stay-put message",
            afterKnight.log.any { it.msg == "Friendly Robber: no valid hex available — Robber stays put and no one is robbed." }
        )
    }
}
