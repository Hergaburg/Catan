package com.example

import com.example.audio.SoundSynthesizer
import kotlinx.coroutines.launch
import com.example.domain.AiPlannedAction
import com.example.domain.AiStrategyEngine
import com.example.domain.AiTacticalContext
import com.example.domain.BoardGenerator
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionAiEngine
import com.example.domain.ExpansionRulesEngine
import com.example.domain.RivalPersonaAiEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.AiTableOfferPriority
import com.example.model.AiTurnTableOfferCandidate
import com.example.model.BoardMode
import com.example.model.BoardRandomizerConfig
import com.example.model.Building
import com.example.model.BuildingType
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.EdgeTerrain
import com.example.model.EventDieFace
import com.example.model.DevCardType
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.KnightPiece
import com.example.model.LanStatus
import com.example.model.MerchantPiece
import com.example.model.MetropolisClaim
import com.example.model.PlayMode
import com.example.model.PlayerHarvestSummary
import com.example.model.PlayerState
import com.example.model.ProgressCardDeck
import com.example.model.ProgressCardType
import com.example.model.ResourceType
import com.example.model.RivalTradeDecision
import com.example.model.SeafarersScenario
import com.example.model.ShipPiece
import com.example.model.TerrainType
import com.example.model.TokenColor
import com.example.network.LanProtocol
import com.example.ui.haptics.TactilePulse
import com.example.viewmodel.GameViewModel
import kotlin.math.abs
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun boardGeometryAndBalancedRandomizer_areValid() {
        val board = BoardGenerator.generateBoard(BoardMode.BALANCED)
        assertEquals(19, board.hexes.size)
        assertEquals(54, board.vertices.size)
        assertEquals(72, board.edges.size)
        assertEquals(9, board.harbors.size)
        assertEquals(1, board.hexes.count { it.terrain == TerrainType.DESERT })

        // Verify no red 6 or 8 touches another 6 or 8 in BALANCED mode
        val hotHexes = board.hexes.filter { it.number == 6 || it.number == 8 }
        assertEquals(4, hotHexes.size)
        hotHexes.forEach { h ->
            h.neighbors.forEach { nid ->
                val neighborNum = board.hexes[nid].number
                assertFalse(neighborNum == 6 || neighborNum == 8)
            }
        }
    }

    @Test
    fun boardRandomizer_allEightLayerCombinations_produceValidBoards() {
        val booleans = listOf(false, true)
        var seed = 100
        for (randHexes in booleans) {
            for (randNumbers in booleans) {
                for (randPorts in booleans) {
                    val hotOptions = if (randNumbers) listOf(true, false) else listOf(true)
                    for (preventHot in hotOptions) {
                        val config = BoardRandomizerConfig(
                            randomizeHexes = randHexes,
                            randomizeNumbers = randNumbers,
                            randomizePorts = randPorts,
                            preventAdjacentHotNumbers = preventHot
                        )
                        val board = BoardGenerator.generateBoard(config, Random(seed++))

                        assertEquals(19, board.hexes.size)
                        assertEquals(54, board.vertices.size)
                        assertEquals(72, board.edges.size)
                        assertEquals(9, board.harbors.size)
                        assertEquals(config, board.randomizerConfig)

                        val deserts = board.hexes.filter { it.terrain == TerrainType.DESERT }
                        assertEquals(1, deserts.size)
                        assertNull(deserts.first().number)
                        assertEquals(deserts.first().id, board.desertHexId)

                        val numberedHexes = board.hexes.filter { it.terrain != TerrainType.DESERT }
                        assertEquals(18, numberedHexes.size)
                        assertTrue(numberedHexes.all { it.number != null })

                        // Classic layer checks when disabled
                        if (!randHexes) {
                            assertEquals(BoardGenerator.CLASSIC_TERRAINS, board.hexes.map { it.terrain })
                        }
                        if (!randNumbers) {
                            val expectedSpiral = numberedHexes.map { it.number }
                            assertEquals(BoardGenerator.SPIRAL_NUMBERS, expectedSpiral)
                        }
                        if (!randPorts) {
                            assertEquals(BoardGenerator.CLASSIC_HARBORS, board.harbors.map { it.type })
                        }

                        // Balanced hot-number check when enabled
                        if (randNumbers && preventHot) {
                            board.hexes.filter { it.number == 6 || it.number == 8 }.forEach { h ->
                                h.neighbors.forEach { nid ->
                                    val neighborNum = board.hexes[nid].number
                                    assertFalse(
                                        "Adjacent 6/8 found for $config",
                                        neighborNum == 6 || neighborNum == 8
                                    )
                                }
                            }
                        }

                        // Vertex port bindings always match harbor anchors
                        board.harbors.forEach { harbor ->
                            assertEquals(harbor.type, board.vertices[harbor.v1].port)
                            assertEquals(harbor.type, board.vertices[harbor.v2].port)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun layerPreservingUpdates_onlyModifyTargetedLayer() {
        val initialConfig = BoardMode.BALANCED.toConfig()
        val initialBoard = BoardGenerator.generateBoard(initialConfig, Random(42))

        // 1. Toggle Ports OFF -> only harbors & vertex ports change; hex terrains & numbers are untouched
        val portsOffConfig = initialConfig.copy(randomizePorts = false)
        val afterPortsOff = BoardGenerator.updatePortLayer(initialBoard, portsOffConfig, Random(43))
        assertEquals(initialBoard.hexes.map { it.terrain }, afterPortsOff.hexes.map { it.terrain })
        assertEquals(initialBoard.hexes.map { it.number }, afterPortsOff.hexes.map { it.number })
        assertEquals(BoardGenerator.CLASSIC_HARBORS, afterPortsOff.harbors.map { it.type })
        afterPortsOff.harbors.forEach { h ->
            assertEquals(h.type, afterPortsOff.vertices[h.v1].port)
            assertEquals(h.type, afterPortsOff.vertices[h.v2].port)
        }

        // 2. Toggle Numbers OFF -> only numbers change to A-R spiral; terrains & harbors are untouched
        val numbersOffConfig = portsOffConfig.copy(randomizeNumbers = false)
        val afterNumbersOff = BoardGenerator.updateNumberLayer(afterPortsOff, numbersOffConfig, Random(44))
        assertEquals(afterPortsOff.hexes.map { it.terrain }, afterNumbersOff.hexes.map { it.terrain })
        assertEquals(afterPortsOff.harbors, afterNumbersOff.harbors)
        val nonDesertNumbers = afterNumbersOff.hexes
            .filter { it.terrain != TerrainType.DESERT }
            .map { it.number }
        assertEquals(BoardGenerator.SPIRAL_NUMBERS, nonDesertNumbers)

        // 3. Toggle Hexes OFF while Ports remain ON (from a fresh board) -> harbors stay untouched
        val hexesOffConfig = initialConfig.copy(randomizeHexes = false)
        val afterHexesOff = BoardGenerator.updateHexLayer(initialBoard, hexesOffConfig, Random(45))
        assertEquals(BoardGenerator.CLASSIC_TERRAINS, afterHexesOff.hexes.map { it.terrain })
        assertEquals(initialBoard.harbors, afterHexesOff.harbors)
        assertNull(afterHexesOff.hexes[afterHexesOff.desertHexId].number)
    }

    @Test
    fun presetMatchingAndViewModelToggles_staySynchronized() {
        // Every preset round-trips through toConfig() -> matchedPreset
        BoardMode.entries.forEach { preset ->
            assertEquals(preset, preset.toConfig().matchedPreset)
        }

        val vm = GameViewModel()
        assertEquals(BoardMode.BALANCED, vm.state.value.randomizerConfig.matchedPreset)

        // Toggle Ports off -> custom mix (matchedPreset == null), hexes & numbers preserved in previewBoard
        val previewBeforePortToggle = vm.state.value.previewBoard
        vm.toggleRandomizePorts()
        val afterPortToggle = vm.state.value
        assertFalse(afterPortToggle.randomizerConfig.randomizePorts)
        assertNull(afterPortToggle.randomizerConfig.matchedPreset)
        assertEquals(previewBeforePortToggle.hexes, afterPortToggle.previewBoard.hexes)
        assertEquals(BoardGenerator.CLASSIC_HARBORS, afterPortToggle.previewBoard.harbors.map { it.type })

        // Toggle Ports back on -> matches BALANCED again
        vm.toggleRandomizePorts()
        assertEquals(BoardMode.BALANCED, vm.state.value.randomizerConfig.matchedPreset)

        // Toggle preventAdjacentHotNumbers off -> matches PURE preset
        vm.togglePreventAdjacentHotNumbers()
        assertEquals(BoardMode.PURE, vm.state.value.randomizerConfig.matchedPreset)

        // Switch to CLASSIC -> all 3 toggles false, rerollPreview is a no-op
        vm.setBoardMode(BoardMode.CLASSIC)
        val classicState = vm.state.value
        assertFalse(classicState.randomizerConfig.hasAnyRandomization)
        assertEquals(BoardMode.CLASSIC, classicState.randomizerConfig.matchedPreset)
        val classicPreview = classicState.previewBoard
        vm.rerollPreview()
        assertEquals(classicPreview, vm.state.value.previewBoard)

        // Starting a match with usePreviewBoard = true uses that exact preview board
        vm.startNewMatch(usePreviewBoard = true)
        assertEquals(classicPreview, vm.state.value.board)
    }

    @Test
    fun longestRoadAndDistanceRule_areCalculatedAccurately() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        val buildings = mapOf(0 to Building(owner = 0, type = BuildingType.SETTLEMENT))
        val validVerts = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            isSetup = true,
            board = board,
            buildings = buildings,
            roads = emptyMap()
        )
        // Vertex 0 and its immediate neighbors cannot be settled
        assertFalse(validVerts.contains(0))
        board.vertices[0].neighbors.forEach { neighborId ->
            assertFalse(validVerts.contains(neighborId))
        }
        assertTrue(validVerts.isNotEmpty())
    }

    @Test
    fun customAmountAiTrading_acceptsMultiQuantityAndBundles() {
        val freya = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 3,
                ResourceType.GRAIN to 1,
                ResourceType.ORE to 2
            )
        )

        // 1) 2:1 offer for Freya's last Grain (she only has 1 Grain, so 1:1 would be declined, but 2:1 is accepted)
        val (partner1To1LastCopy, _) = CatanRulesEngine.evaluateAiTradePartner(
            giveMap = mapOf(ResourceType.BRICK to 1),
            getMap = mapOf(ResourceType.GRAIN to 1),
            candidates = listOf(freya)
        )
        assertNull(partner1To1LastCopy)

        val (partner2To1LastCopy, _) = CatanRulesEngine.evaluateAiTradePartner(
            giveMap = mapOf(ResourceType.BRICK to 1, ResourceType.LUMBER to 1),
            getMap = mapOf(ResourceType.GRAIN to 1),
            candidates = listOf(freya)
        )
        assertNotNull(partner2To1LastCopy)
        assertEquals(1, partner2To1LastCopy?.id)

        // 2) Multi-card trade: 2 Brick + 1 Lumber -> 2 Wool + 1 Ore
        val (partnerMultiBundle, _) = CatanRulesEngine.evaluateAiTradePartner(
            giveMap = mapOf(ResourceType.BRICK to 2, ResourceType.LUMBER to 1),
            getMap = mapOf(ResourceType.WOOL to 2, ResourceType.ORE to 1),
            candidates = listOf(freya)
        )
        assertNotNull(partnerMultiBundle)
    }

    @Test
    fun openTableAiTradeGeneration_andAiToAiTableAcceptance_workAccurately() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.SETTLEMENT),
            10 to Building(owner = 1, type = BuildingType.SETTLEMENT),
            20 to Building(owner = 2, type = BuildingType.SETTLEMENT)
        )

        // Freya (id=1) has 2 Grain, 2 Ore, and 2 surplus Wool -> missing 1 Ore for a City upgrade (2 Grain + 3 Ore)
        val freya = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 2
            )
        )
        // Orin (id=2) has 3 Ore (surplus) and 0 Wool (needs Wool)
        val orin = PlayerState(
            id = 2,
            name = "Orin",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 1,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 3
            )
        )
        val human = PlayerState(id = 0, name = "You", isHuman = true)
        val players = listOf(human, freya, orin)

        val tableOffer = CatanRulesEngine.computeAiTurnTableOffer(
            ai = freya,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            devDeckNotEmpty = true
        )
        assertNotNull("Expected Freya to broadcast a table trade offer for her City upgrade", tableOffer)
        val (offers, requests) = tableOffer!!
        assertEquals(mapOf(ResourceType.WOOL to 1), offers)
        assertEquals(mapOf(ResourceType.ORE to 1), requests)

        // Orin should be evaluated as a willing AI-to-AI table partner
        val aiAcceptor = CatanRulesEngine.evaluateOtherAiTableAcceptance(
            proposerId = 1,
            proposerOffers = offers,
            proposerRequests = requests,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            vpTarget = 10
        )
        assertNotNull("Expected Orin to accept Freya's open-table trade offer", aiAcceptor)
        assertEquals(2, aiAcceptor?.id)
    }

    @Test
    fun undoAction_revertsSetupSettlementAndCannotUndoAfterTrade() {
        val vm = GameViewModel()
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val initialState = vm.state.value
        assertFalse(initialState.canUndo)

        // Place first setup settlement
        val validVerts = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            isSetup = true,
            board = initialState.board,
            buildings = initialState.buildings,
            roads = initialState.roads
        )
        val firstV = validVerts.first()
        vm.onVertexTapped(firstV)

        val afterSettlement = vm.state.value
        assertTrue(afterSettlement.canUndo)
        assertEquals("Setup Settlement", afterSettlement.lastUndoLabel)
        assertTrue(afterSettlement.buildings.containsKey(firstV))
        assertEquals(com.example.model.UiMode.SETUP_ROAD, afterSettlement.uiMode)
        assertEquals(4, afterSettlement.players[0].settlementsLeft)

        // Undo the setup settlement
        vm.undoLastAction()

        val afterUndo = vm.state.value
        assertFalse(afterUndo.canUndo)
        assertNull(afterUndo.lastUndoLabel)
        assertFalse(afterUndo.buildings.containsKey(firstV))
        assertEquals(com.example.model.UiMode.SETUP_SETTLEMENT, afterUndo.uiMode)
        assertEquals(5, afterUndo.players[0].settlementsLeft)
    }

    @Test
    fun soundSynthesizer_allAncientThemeBuffersAreValidAndNonSilent() {
        val rng = Random(2026)
        val uiBuffers = mapOf(
            "stoneButtonClick" to SoundSynthesizer.synthesizeStoneButtonClick(rng),
            "bronzeLatch" to SoundSynthesizer.synthesizeBronzeLatch(rng),
            "stoneLayerSlide" to SoundSynthesizer.synthesizeStoneLayerSlide(rng),
            "boardStoneGrind" to SoundSynthesizer.synthesizeBoardStoneGrind(rng),
            "modalOpen" to SoundSynthesizer.synthesizeModalSlide(opening = true, rng = rng),
            "modalClose" to SoundSynthesizer.synthesizeModalSlide(opening = false, rng = rng),
            "undo" to SoundSynthesizer.synthesizeUndo(rng),
            "turnEnd" to SoundSynthesizer.synthesizeTurnEnd(rng)
        )
        val foleyBuffers = mapOf(
            "diceBoneTick" to SoundSynthesizer.synthesizeDiceBoneTick(rng),
            "diceSettle" to SoundSynthesizer.synthesizeDiceSettle(rng),
            "bronzeCoins2" to SoundSynthesizer.synthesizeBronzeCoins(coinCount = 2, rng = rng),
            "bronzeCoins3" to SoundSynthesizer.synthesizeBronzeCoins(coinCount = 3, rng = rng),
            "goldCoins" to SoundSynthesizer.synthesizeGoldCoins(rng),
            "tradeRejected" to SoundSynthesizer.synthesizeTradeRejected(rng),
            "incomingTradeKnock" to SoundSynthesizer.synthesizeIncomingTradeKnock(rng),
            "devCardScroll" to SoundSynthesizer.synthesizeDevCardScroll(rng),
            "discardFan" to SoundSynthesizer.synthesizeDiscardFan(rng),
            "yourTurnCue" to SoundSynthesizer.synthesizeYourTurnCue(rng),
            "buildRoad" to SoundSynthesizer.synthesizeBuildRoad(rng),
            "buildSettlement" to SoundSynthesizer.synthesizeBuildSettlement(rng),
            "buildCity" to SoundSynthesizer.synthesizeBuildCity(rng),
            "buildShip" to SoundSynthesizer.synthesizeBuildShip(rng),
            "moveShip" to SoundSynthesizer.synthesizeMoveShip(rng),
            "knightAction" to SoundSynthesizer.synthesizeKnightAction(rng),
            "knightFlip" to SoundSynthesizer.synthesizeKnightFlip(rng),
            "cityImprovementFlip" to SoundSynthesizer.synthesizeCityImprovementFlip(rng),
            "barbarianAdvance" to SoundSynthesizer.synthesizeBarbarianAdvance(rng),
            "robberSlam" to SoundSynthesizer.synthesizeRobberSlam(rng),
            "stolenBad" to SoundSynthesizer.synthesizeStolenBad(rng)
        )
        val stingerBuffers = mapOf(
            "startMatch" to SoundSynthesizer.synthesizeStartMatch(rng),
            "barbarianHorn" to SoundSynthesizer.synthesizeBarbarianHorn(rng),
            "awardClaim" to SoundSynthesizer.synthesizeAwardClaim(rng),
            "victory" to SoundSynthesizer.synthesizeVictory(rng)
        )

        // Tier 1: Ultra-subtle muted wooden tabletop UI (45 ms – 320 ms)
        uiBuffers.forEach { (name, pcm) ->
            assertTrue("$name UI buffer too short (${pcm.size})", pcm.size >= 1980)
            assertTrue("$name UI buffer too long (${pcm.size})", pcm.size <= 14112)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("$name buffer is unexpectedly silent (peak=$peak)", peak > 800)
            assertTrue("$name buffer clipped (peak=$peak)", peak < 32700)
        }

        // Tier 2: Grounded wooden/cardstock tabletop gameplay foley (45 ms – 450 ms)
        foleyBuffers.forEach { (name, pcm) ->
            assertTrue("$name foley buffer too short (${pcm.size})", pcm.size >= 1980)
            assertTrue("$name foley buffer too long (${pcm.size})", pcm.size <= 20000)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("$name buffer is unexpectedly silent (peak=$peak)", peak > 1400)
            assertTrue("$name buffer clipped (peak=$peak)", peak < 32700)
        }

        // Tier 3: Calm warm milestone stingers (320 ms – 1.20 s)
        stingerBuffers.forEach { (name, pcm) ->
            assertTrue("$name stinger buffer too short (${pcm.size})", pcm.size >= 14000)
            assertTrue("$name stinger buffer too long (${pcm.size})", pcm.size <= 52920)
            val peak = pcm.maxOf { abs(it.toInt()) }
            assertTrue("$name buffer is unexpectedly silent (peak=$peak)", peak > 2500)
            assertTrue("$name buffer clipped (peak=$peak)", peak < 32700)
        }

        // Victory cadence should be meaningfully longer than a subtle UI tap
        assertTrue(stingerBuffers.getValue("victory").size > uiBuffers.getValue("stoneButtonClick").size * 10)
    }

    @Test
    fun soundSynthesizer_cooldownGatesRapidDuplicateCues() {
        SoundSynthesizer.resetCooldownsForTest()
        assertTrue(SoundSynthesizer.shouldAllowTrigger("test_cue", cooldownMs = 100L, nowMs = 1000L))
        assertFalse(SoundSynthesizer.shouldAllowTrigger("test_cue", cooldownMs = 100L, nowMs = 1045L))
        assertTrue(SoundSynthesizer.shouldAllowTrigger("other_cue", cooldownMs = 100L, nowMs = 1045L))
        assertTrue(SoundSynthesizer.shouldAllowTrigger("test_cue", cooldownMs = 100L, nowMs = 1105L))
        SoundSynthesizer.resetCooldownsForTest()
    }

    @Test
    fun gameViewModel_emitsExpectedHapticPulsesForThemedInteractions() {
        val vm = GameViewModel()
        assertNull(vm.state.value.hapticEvent)

        vm.toggleRandomizeHexes()
        val hexToggleEvent = vm.state.value.hapticEvent
        assertNotNull(hexToggleEvent)
        assertEquals(TactilePulse.STONE_TAP, hexToggleEvent?.pulse)

        vm.rerollPreview()
        val rerollEvent = vm.state.value.hapticEvent
        assertNotNull(rerollEvent)
        assertEquals(TactilePulse.HEAVY_IMPACT, rerollEvent?.pulse)
        assertTrue(rerollEvent!!.id > hexToggleEvent!!.id)

        vm.openModal(ActiveModal.Rules)
        assertEquals(TactilePulse.STONE_TAP, vm.state.value.hapticEvent?.pulse)

        vm.closeModal()
        assertEquals(TactilePulse.STONE_TAP, vm.state.value.hapticEvent?.pulse)

        vm.startNewMatch(usePreviewBoard = true)
        assertEquals(TactilePulse.BRONZE_CONFIRM, vm.state.value.hapticEvent?.pulse)
    }

    @Test
    fun ancientUiGlyphsAndLogs_containZeroEmojis() {
        val emojiRegex = Regex("[\\u2600-\\u27BF\\uFE0F]|\\p{So}")
        fun assertNoEmoji(label: String, text: String) {
            assertFalse("Unexpected emoji in $label: $text", emojiRegex.containsMatchIn(text))
        }

        // Verify all enum models map to valid AncientGlyph entries and have emoji-free labels
        BoardMode.entries.forEach { mode ->
            assertNotNull(mode.glyph)
            assertNoEmoji("BoardMode.${mode.name}.title", mode.title)
            assertNoEmoji("BoardMode.${mode.name}.subtitle", mode.subtitle)
        }
        com.example.model.DevCardType.entries.forEach { card ->
            assertNotNull(card.glyph)
            assertNoEmoji("DevCardType.${card.name}.displayName", card.displayName)
            assertNoEmoji("DevCardType.${card.name}.description", card.description)
        }
        com.example.model.AwardType.entries.forEach { award ->
            assertNotNull(award.glyph)
            assertNoEmoji("AwardType.${award.name}.title", award.title)
        }

        // Verify ViewModel initial state and match start logs/ticker are emoji-free and carry glyphs
        val vm = GameViewModel()
        assertNoEmoji("initial eventTicker", vm.state.value.eventTicker)
        assertNotNull(vm.state.value.eventTickerGlyph)

        vm.startNewMatch(usePreviewBoard = true)
        val started = vm.state.value
        assertNoEmoji("started eventTicker", started.eventTicker)
        assertTrue(started.log.isNotEmpty())
        started.log.forEachIndexed { idx, entry ->
            assertNoEmoji("log[$idx]", entry.msg)
            assertNotNull("log[$idx] missing glyph", entry.glyph)
        }

        // Verify AI name pool and playstyle metadata are emoji-free and title-free
        assertTrue(com.example.model.AI_NAME_POOL.size >= 12)
        com.example.model.AI_NAME_POOL.forEach { aiName ->
            assertNoEmoji("AI_NAME_POOL.$aiName", aiName)
        }
        assertEquals(3, com.example.model.RIVAL_PERSONAS.size)
        com.example.model.RIVAL_PERSONAS.values.forEach { persona ->
            assertEquals("", persona.title)
            assertEquals("", persona.faction)
            assertNoEmoji("RivalPersona.${persona.name}.temperament", persona.temperament)
            assertTrue(persona.preferredResources.isNotEmpty())
        }
    }

    @Test
    fun startNewMatch_randomizesAiNamesWithoutTitles() {
        val vm = GameViewModel()
        val observedNameSets = mutableSetOf<List<String>>()
        val pool = com.example.model.AI_NAME_POOL.toSet()

        repeat(24) {
            vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            val players = vm.state.value.players
            assertEquals("You", players[0].name)
            val aiNames = players.drop(1).map { it.name }
            assertEquals(3, aiNames.size)
            assertEquals(3, aiNames.toSet().size)
            aiNames.forEach { name ->
                assertTrue("AI name '$name' not in AI_NAME_POOL", name in pool)
            }
            observedNameSets.add(aiNames)
        }
        assertTrue(
            "Expected randomized AI names across matches, but only saw $observedNameSets",
            observedNameSets.size > 1
        )
    }

    @Test
    fun tradeNegotiation_aiCounterOffersMakeSenseAndSupportHumanCounters() {
        val human = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.BRICK to 2,
                ResourceType.LUMBER to 2,
                ResourceType.WOOL to 1,
                ResourceType.GRAIN to 1,
                ResourceType.ORE to 0
            )
        )
        // Rival 1 ("Soren") holds NO Ore at all -> must REJECT an Ore request rather than offering random Lumber
        val soren = PlayerState(
            id = 1,
            name = "Soren",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 3,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        // Rival 2 ("Nora") holds 1 Ore (what human asked for) and already has 3 Lumber (what human offered),
        // while lacking Brick/Grain that the human holds -> should COUNTER anchored to Ore, asking for something she needs
        val nora = PlayerState(
            id = 2,
            name = "Nora",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 3,
                ResourceType.WOOL to 1,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 1
            )
        )
        val players = listOf(human, soren, nora)
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.SETTLEMENT),
            10 to Building(owner = 1, type = BuildingType.SETTLEMENT),
            20 to Building(owner = 2, type = BuildingType.SETTLEMENT)
        )

        val round = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = mapOf(ResourceType.LUMBER to 1),
            playerRequests = mapOf(ResourceType.ORE to 1),
            vpTarget = 10,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MEDIUM
        )

        val sorenResp = round.responses.first { it.rivalId == 1 }
        assertEquals("Soren", sorenResp.rivalName)
        assertEquals("", sorenResp.rivalTitle)
        assertEquals(RivalTradeDecision.REJECT, sorenResp.decision)

        val noraResp = round.responses.first { it.rivalId == 2 }
        assertEquals("Nora", noraResp.rivalName)
        assertEquals("", noraResp.rivalTitle)
        assertEquals(RivalTradeDecision.COUNTER, noraResp.decision)
        // Counter-offer MUST still give the Ore the human actually asked for
        assertEquals(mapOf(ResourceType.ORE to 1), noraResp.playerReceives)
        // Counter-offer MUST be affordable, disjoint, and different from the rejected 1 Lumber offer
        assertTrue(CatanRulesEngine.canAfford(human, noraResp.playerGives))
        assertTrue(noraResp.playerGives.keys.intersect(noraResp.playerReceives.keys).isEmpty())
        assertTrue(noraResp.playerGives != mapOf(ResourceType.LUMBER to 1))

        // Human sends a direct counter-offer back to Nora offering 1 Brick (which Nora lacks & prefers) for 1 Ore -> ACCEPTED
        val humanCounterAccept = RivalPersonaAiEngine.evaluateHumanCounterToRival(
            rivalId = 2,
            playerGives = mapOf(ResourceType.BRICK to 1),
            playerRequests = mapOf(ResourceType.ORE to 1),
            vpTarget = 10,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MEDIUM
        )
        assertEquals("Nora", humanCounterAccept.rivalName)
        assertEquals(RivalTradeDecision.ACCEPT, humanCounterAccept.decision)

        // Incoming AI table broadcast uses live randomized names and supports human counter-offer evaluation
        val broadcast = RivalPersonaAiEngine.generateAiTurnTableTradeBroadcast(
            broadcastId = 1L,
            proposerId = 2,
            proposerOffers = mapOf(ResourceType.LUMBER to 1),
            proposerRequests = mapOf(ResourceType.GRAIN to 1),
            aiAcceptorId = null,
            players = players
        )
        assertEquals("Nora", broadcast.proposerName)
        assertEquals("", broadcast.proposerTitle)
        assertEquals("Soren", broadcast.tableReactions.first().rivalName)

        val counterToBroadcast = RivalPersonaAiEngine.evaluateHumanCounterToRival(
            rivalId = 2,
            playerGives = mapOf(ResourceType.GRAIN to 1),
            playerRequests = mapOf(ResourceType.ORE to 1),
            vpTarget = 10,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MEDIUM,
            broadcastContext = broadcast
        )
        assertEquals(RivalTradeDecision.ACCEPT, counterToBroadcast.decision)
    }

    @Test
    fun startNewMatch_randomizesTurnOrderAndBuildsSnakeDraftSetup() {
        val vm = GameViewModel()
        val observedOrders = mutableSetOf<List<Int>>()

        repeat(24) {
            vm.startNewMatch(usePreviewBoard = true)
            val st = vm.state.value
            assertEquals(4, st.turnOrder.size)
            assertEquals(setOf(0, 1, 2, 3), st.turnOrder.toSet())
            assertEquals(st.turnOrder + st.turnOrder.reversed(), st.setupOrder)
            assertEquals(st.turnOrder.first(), st.currentPlayer)
            assertTrue(st.players[0].isHuman)
            observedOrders.add(st.turnOrder)
        }
        assertTrue(
            "Expected randomized turn order across matches, but only saw $observedOrders",
            observedOrders.size > 1
        )

        // Verify AI-first match start initializes currentPlayer and UiMode properly
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(2, 0, 3, 1))
        val aiFirst = vm.state.value
        assertEquals(listOf(2, 0, 3, 1), aiFirst.turnOrder)
        assertEquals(listOf(2, 0, 3, 1, 1, 3, 0, 2), aiFirst.setupOrder)
        assertEquals(2, aiFirst.currentPlayer)
        assertEquals(com.example.model.UiMode.IDLE, aiFirst.uiMode)
    }

    @Test
    fun aiDifficulty_locksDuringPlayAndScalesStrategyAcrossTiers() {
        // 1. Setup selection locks once match starts and all labels are emoji-free
        val emojiRegex = Regex("[\\u2600-\\u27BF\\uFE0F]|\\p{So}")
        AiDifficulty.entries.forEach { diff ->
            assertFalse(emojiRegex.containsMatchIn(diff.label))
            assertFalse(emojiRegex.containsMatchIn(diff.title))
            assertFalse(emojiRegex.containsMatchIn(diff.description))
        }

        val vm = GameViewModel()
        assertEquals(AiDifficulty.MEDIUM, vm.state.value.aiDifficulty)
        vm.setAiDifficulty(AiDifficulty.MASTER)
        assertEquals(AiDifficulty.MASTER, vm.state.value.aiDifficulty)

        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        assertEquals(AiDifficulty.MASTER, vm.state.value.activeAiDifficulty)

        // Attempting to change difficulty mid-match must be ignored (locked during play)
        vm.setAiDifficulty(AiDifficulty.EASY)
        assertEquals(AiDifficulty.MASTER, vm.state.value.activeAiDifficulty)
        assertEquals(AiDifficulty.MASTER, vm.state.value.aiDifficulty)

        // 2. Trade diplomacy strictness: Easy accepts fair 1:1 where Master embargoes a leader at vpTarget - 3
        val human = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.BRICK to 2,
                ResourceType.LUMBER to 2,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        val freya = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 1,
                ResourceType.ORE to 2
            )
        )
        // Human has 7 visible VP (3 cities + 1 settlement = 7 VP, i.e., vpTarget - 3 on 10 VP target)
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.CITY),
            2 to Building(owner = 0, type = BuildingType.CITY),
            4 to Building(owner = 0, type = BuildingType.CITY),
            6 to Building(owner = 0, type = BuildingType.SETTLEMENT),
            20 to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )
        val players = listOf(human, freya)

        val easyRound = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = mapOf(ResourceType.LUMBER to 1),
            playerRequests = mapOf(ResourceType.WOOL to 1),
            vpTarget = 10,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.EASY
        )
        val masterRound = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = mapOf(ResourceType.LUMBER to 1),
            playerRequests = mapOf(ResourceType.WOOL to 1),
            vpTarget = 10,
            players = players,
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MASTER
        )
        assertEquals(RivalTradeDecision.ACCEPT, easyRound.responses.first().decision)
        assertEquals(RivalTradeDecision.REJECT, masterRound.responses.first().decision)

        // 3. Smart 7-roll discard on Master preserves City cards (2 Grain + 3 Ore) and drops Wool/Lumber excess
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        val masterAi = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 1,
                ResourceType.LUMBER to 2,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 3
            )
        )
        val discarded = AiStrategyEngine.chooseSevenDiscard(
            player = masterAi,
            difficulty = AiDifficulty.MASTER,
            board = board,
            buildings = mapOf(20 to Building(owner = 1, type = BuildingType.SETTLEMENT)),
            roads = emptyMap(),
            devDeckNotEmpty = true,
            rng = Random(42)
        )
        assertEquals(5, discarded.values.sum())
        val remaining = CatanRulesEngine.spendResources(masterAi.res, discarded)
        assertEquals(2, remaining[ResourceType.GRAIN])
        assertEquals(3, remaining[ResourceType.ORE])

        // 4. Hard/Master Year of Plenty picks the exact missing City resources
        val nearlyCity = masterAi.copy(
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 1
            )
        )
        val (yop1, yop2) = AiStrategyEngine.chooseYearOfPlentyResources(
            ai = nearlyCity,
            difficulty = AiDifficulty.HARD,
            board = board,
            buildings = mapOf(20 to Building(owner = 1, type = BuildingType.SETTLEMENT)),
            roads = emptyMap(),
            devDeckNotEmpty = true
        )
        assertEquals(ResourceType.ORE, yop1)
        assertEquals(ResourceType.ORE, yop2)
    }

    @Test
    fun localSaveAndAutoSave_roundTripsFullMatchStateAcrossRestarts() {
        val tempDir = java.nio.file.Files.createTempDirectory("catan_saves_test").toFile()
        try {
            // 1. Start a match with custom settings and build initial setup state
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setPlayerCount(4)
            vm1.setAiDifficulty(AiDifficulty.HARD)
            vm1.setVpTarget(12)
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

            val beforeSave = vm1.state.value
            val validVertex = CatanRulesEngine.getValidSettlementVertices(
                pid = 0,
                isSetup = true,
                board = beforeSave.board,
                buildings = beforeSave.buildings,
                roads = beforeSave.roads
            ).first()
            vm1.onVertexTapped(validVertex)

            // Simulate closing/backgrounding the app -> autoSaveNow()
            assertTrue(vm1.autoSaveNow())
            // Also save manually to Slot 1
            assertTrue(vm1.saveGameToSlot("slot_1", "Save Slot 1"))

            val savedSnapshot = vm1.state.value
            assertEquals(2, savedSnapshot.savedSlots.size)
            assertTrue(savedSnapshot.savedSlots.any { it.slotId == com.example.data.LocalSaveStore.SLOT_AUTOSAVE && it.isAutoSave })
            assertTrue(savedSnapshot.savedSlots.any { it.slotId == "slot_1" && !it.isAutoSave })

            // 2. Simulate full cold app restart with a brand-new ViewModel attached to the same directory
            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertFalse(vm2.state.value.isInGame)
            assertEquals(2, vm2.state.value.savedSlots.size)

            assertTrue(vm2.resumeAutoSave())
            val restored = vm2.state.value
            assertTrue(restored.isInGame)
            assertEquals(AiDifficulty.HARD, restored.activeAiDifficulty)
            assertEquals(12, restored.vpTarget)
            assertEquals(savedSnapshot.turnOrder, restored.turnOrder)
            assertEquals(savedSnapshot.setupOrder, restored.setupOrder)
            assertEquals(savedSnapshot.setupLastSettlement, restored.setupLastSettlement)
            assertEquals(com.example.model.UiMode.SETUP_ROAD, restored.uiMode)
            assertEquals(savedSnapshot.players.map { it.name }, restored.players.map { it.name })
            assertEquals(savedSnapshot.buildings, restored.buildings)
            assertEquals(savedSnapshot.roads, restored.roads)
            assertEquals(savedSnapshot.robberHex, restored.robberHex)
            assertEquals(
                savedSnapshot.board.hexes.map { it.terrain to it.number },
                restored.board.hexes.map { it.terrain to it.number }
            )
            assertEquals(
                savedSnapshot.board.harbors.map { it.type },
                restored.board.harbors.map { it.type }
            )

            // 3. Delete manual slot and verify cleanup
            vm2.deleteSavedGame("slot_1")
            assertEquals(1, vm2.state.value.savedSlots.size)
            assertFalse(vm2.loadSavedGame("slot_1"))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun seafarersBoardGenerator_buildsValidArchipelagosForBothScenarios() {
        val config = BoardMode.BALANCED.toConfig()
        SeafarersScenario.entries.forEach { scenario ->
            val board = BoardGenerator.generateBoard(
                config = config,
                expansionMode = ExpansionMode.SEAFARERS,
                seafarersScenario = scenario,
                random = Random(901 + scenario.ordinal)
            )
            assertEquals(37, board.hexes.size)
            assertEquals(ExpansionMode.SEAFARERS, board.expansionMode)
            assertEquals(scenario, board.seafarersScenario)
            assertTrue("Expected SEA hexes in $scenario", board.hexes.any { it.terrain == TerrainType.SEA })
            assertTrue("Expected GOLD hexes in $scenario", board.hexes.any { it.terrain == TerrainType.GOLD })
            assertNotNull("Expected initialPirateHexId in $scenario", board.initialPirateHexId)
            assertEquals(TerrainType.SEA, board.hexes[board.initialPirateHexId!!].terrain)
            assertTrue("Expected multiple islands in $scenario", board.hexes.filter { it.terrain.isLand }.map { it.islandId }.toSet().size >= 2)
            assertTrue("Expected SEA edges", board.edges.any { it.edgeTerrain == EdgeTerrain.SEA })
            assertTrue("Expected COASTAL edges", board.edges.any { it.edgeTerrain == EdgeTerrain.COASTAL })
            assertTrue("Expected LAND edges", board.edges.any { it.edgeTerrain == EdgeTerrain.LAND })
            assertTrue(board.maxX > board.minX && board.maxY > board.minY)
        }
    }

    @Test
    fun seafarersRules_shipsPirateTradeRouteAndForeignIslandWorkAccurately() {
        val board = BoardGenerator.generateBoard(
            config = BoardMode.CLASSIC.toConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.NEW_SHORES,
            random = Random(404)
        )
        // Find a coastal vertex touching a land hex and a coastal edge
        val coastalEdge = board.edges.first { it.edgeTerrain == EdgeTerrain.COASTAL }
        val coastalVertex = coastalEdge.v1
        val buildings = mapOf(coastalVertex to Building(owner = 0, type = BuildingType.SETTLEMENT))

        // Valid ship edges from coastal settlement include that coastal edge
        val validShips = ExpansionRulesEngine.getValidShipEdges(
            pid = 0,
            anchorVertex = null,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            ships = emptyMap(),
            knights = emptyMap(),
            pirateHex = null
        )
        assertTrue(validShips.contains(coastalEdge.id))

        // Placing the Pirate on the adjacent Sea hex blocks building a ship on that coastal edge
        val adjSeaHex = coastalEdge.hexes.first { board.hexes[it].terrain == TerrainType.SEA }
        val blockedShips = ExpansionRulesEngine.getValidShipEdges(
            pid = 0,
            anchorVertex = null,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            ships = emptyMap(),
            knights = emptyMap(),
            pirateHex = adjSeaHex
        )
        assertFalse(blockedShips.contains(coastalEdge.id))

        // Open ship built on an earlier turn is movable; ship built on the same turn is NOT movable
        val shipsEarlier = mapOf(coastalEdge.id to ShipPiece(owner = 0, builtTurn = 1))
        assertTrue(
            ExpansionRulesEngine.getMovableShipEdges(0, turnNumber = 2, board, buildings, shipsEarlier, pirateHex = null)
                .contains(coastalEdge.id)
        )
        assertFalse(
            ExpansionRulesEngine.getMovableShipEdges(0, turnNumber = 1, board, buildings, shipsEarlier, pirateHex = null)
                .contains(coastalEdge.id)
        )

        // Combined Road + Ship Longest Trade Route transitions cleanly through own settlement at coastalVertex
        val adjLandEdge = board.vertices[coastalVertex].edges.firstOrNull { eid ->
            eid != coastalEdge.id && board.edges[eid].edgeTerrain != EdgeTerrain.SEA
        }
        if (adjLandEdge != null) {
            val routeWithBuilding = ExpansionRulesEngine.computeLongestTradeRoute(
                pid = 0,
                board = board,
                buildings = buildings,
                roads = mapOf(adjLandEdge to 0),
                ships = shipsEarlier,
                knights = emptyMap()
            )
            assertEquals(2, routeWithBuilding)

            // Without own building at the transition vertex, road cannot seamlessly continue into ship
            val routeWithoutBuilding = ExpansionRulesEngine.computeLongestTradeRoute(
                pid = 0,
                board = board,
                buildings = emptyMap(),
                roads = mapOf(adjLandEdge to 0),
                ships = shipsEarlier,
                knights = emptyMap()
            )
            assertEquals(1, routeWithoutBuilding)
        }

        // Foreign island discovery grants island ID when settling an island != homeIslandId
        val foreignHex = board.hexes.first { it.terrain.isLand && it.islandId != 1 }
        val playerHome1 = PlayerState(id = 0, name = "You", isHuman = true, homeIslandId = 1, claimedIslands = setOf(1))
        val discovered = ExpansionRulesEngine.detectForeignIslandDiscovery(
            vid = foreignHex.vertices.first(),
            player = playerHome1,
            board = board
        )
        assertEquals(foreignHex.islandId, discovered)
    }

    @Test
    fun citiesAndKnightsRules_gatesBarbariansKnightsWallsMetropolisAndVp() {
        // 1. City Gate trigger table: redDie <= level + 1 (if level > 0)
        assertFalse(ExpansionRulesEngine.doesCityGateTrigger(redDie = 1, improvementLevel = 0))
        assertTrue(ExpansionRulesEngine.doesCityGateTrigger(redDie = 2, improvementLevel = 1))
        assertFalse(ExpansionRulesEngine.doesCityGateTrigger(redDie = 3, improvementLevel = 1))
        assertTrue(ExpansionRulesEngine.doesCityGateTrigger(redDie = 6, improvementLevel = 5))

        // 2. Barbarian strength vs Active Knight strength
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.CITY),
            4 to Building(owner = 1, type = BuildingType.CITY),
            8 to Building(owner = 0, type = BuildingType.SETTLEMENT)
        )
        val knights = mapOf(
            2 to KnightPiece(owner = 0, strength = 2, isActive = true, actedTurn = 1),
            6 to KnightPiece(owner = 1, strength = 1, isActive = false, actedTurn = 1)
        )
        assertEquals(2, ExpansionRulesEngine.computeBarbarianStrength(buildings))
        assertEquals(2, ExpansionRulesEngine.computeActiveKnightStrength(knights))
        assertEquals(2, ExpansionRulesEngine.computePlayerActiveKnightStrength(0, knights))
        assertEquals(0, ExpansionRulesEngine.computePlayerActiveKnightStrength(1, knights))

        // 3. Mighty Knight promotion requires Politics Lv 3 (Fortress)
        val playerPol2 = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            cityImprovements = mapOf(
                CityImprovementTrack.TRADE to 0,
                CityImprovementTrack.POLITICS to 2,
                CityImprovementTrack.SCIENCE to 0
            )
        )
        val playerPol3 = playerPol2.copy(
            cityImprovements = playerPol2.cityImprovements + (CityImprovementTrack.POLITICS to 3)
        )
        assertFalse(ExpansionRulesEngine.canPromoteKnight(2, 0, playerPol2, knights, turnNumber = 2))
        assertTrue(ExpansionRulesEngine.canPromoteKnight(2, 0, playerPol3, knights, turnNumber = 2))

        // 4. City Wall raises 7-roll discard hand limit by +2 per walled city
        assertEquals(7, ExpansionRulesEngine.getHandLimit(0, buildings, emptySet()))
        assertEquals(9, ExpansionRulesEngine.getHandLimit(0, buildings, setOf(0)))

        // 5. Improvement cost & Crane discount
        assertEquals(1, ExpansionRulesEngine.getImprovementCost(0, craneDiscountActive = false))
        assertEquals(4, ExpansionRulesEngine.getImprovementCost(3, craneDiscountActive = false))
        assertEquals(3, ExpansionRulesEngine.getImprovementCost(3, craneDiscountActive = true))
        assertEquals(1, ExpansionRulesEngine.getImprovementCost(0, craneDiscountActive = true))

        // 6. Metropolis claim at Lv 4 and overtake at Lv 5
        val p0 = playerPol3.copy(cityImprovements = mapOf(CityImprovementTrack.TRADE to 4, CityImprovementTrack.POLITICS to 3, CityImprovementTrack.SCIENCE to 0))
        val p1 = PlayerState(id = 1, name = "Freya", isHuman = false, cityImprovements = mapOf(CityImprovementTrack.TRADE to 5, CityImprovementTrack.POLITICS to 0, CityImprovementTrack.SCIENCE to 0))
        val metro4 = ExpansionRulesEngine.evaluateMetropolisClaim(
            CityImprovementTrack.TRADE, 0, 4, listOf(p0, p1), buildings, emptyMap()
        )
        assertNotNull(metro4)
        assertEquals(0, metro4?.ownerId)

        val metro5Overtake = ExpansionRulesEngine.evaluateMetropolisClaim(
            CityImprovementTrack.TRADE, 1, 5, listOf(p0, p1), buildings, mapOf(CityImprovementTrack.TRADE to metro4!!)
        )
        assertNotNull(metro5Overtake)
        assertEquals(1, metro5Overtake?.ownerId)

        // 7. Progress decks & unified calcTotalVP
        val decks = ExpansionRulesEngine.createProgressDecks(Random(77))
        assertEquals(3, decks.size)
        ProgressCardDeck.entries.forEach { deck ->
            assertTrue(decks[deck]?.isNotEmpty() == true)
        }

        val decoratedP0 = p0.copy(
            defenderVp = 1,
            foreignIslandVp = 2,
            progressCards = listOf(ProgressCardType.CONSTITUTION)
        )
        val totalVp = ExpansionRulesEngine.calcTotalVP(
            pid = 0,
            includeSecret = true,
            players = listOf(decoratedP0, p1),
            buildings = buildings,
            longestRoadOwner = 0,
            largestArmyOwner = null,
            metropolises = mapOf(CityImprovementTrack.TRADE to metro4),
            merchant = MerchantPiece(ownerId = 0, hexId = 0)
        )
        // 1 City (2) + 1 Settlement (1) + Longest Road (2) + Metropolis (2) + Merchant (1) + Defender (1) + Island (2) + Constitution (1) = 12 VP
        assertEquals(12, totalVp)
    }

    @Test
    fun setupExpansionMode_autoAdjustsVpTargetsAndExpansionEnumsAreEmojiFree() {
        val emojiRegex = Regex("[\\u2600-\\u27BF\\uFE0F]|\\p{So}")
        ExpansionMode.entries.forEach { m ->
            assertFalse(emojiRegex.containsMatchIn(m.title))
            assertFalse(emojiRegex.containsMatchIn(m.shortLabel))
            assertFalse(emojiRegex.containsMatchIn(m.subtitle))
        }
        SeafarersScenario.entries.forEach { s ->
            assertFalse(emojiRegex.containsMatchIn(s.title))
            assertFalse(emojiRegex.containsMatchIn(s.subtitle))
        }
        CommodityType.entries.forEach { c ->
            assertFalse(emojiRegex.containsMatchIn(c.displayName))
        }
        CityImprovementTrack.entries.forEach { t ->
            assertFalse(emojiRegex.containsMatchIn(t.displayName))
            assertFalse(emojiRegex.containsMatchIn(t.lv3PowerName))
            assertFalse(emojiRegex.containsMatchIn(t.lv3PowerDesc))
        }
        EventDieFace.entries.forEach { e ->
            assertFalse(emojiRegex.containsMatchIn(e.displayName))
        }
        ProgressCardType.entries.forEach { p ->
            assertFalse(emojiRegex.containsMatchIn(p.displayName))
            assertFalse(emojiRegex.containsMatchIn(p.description))
        }

        // Verify new expansion procedural SFX buffers are non-silent
        val rng = Random(2027)
        listOf(
            SoundSynthesizer.synthesizeBuildShip(rng),
            SoundSynthesizer.synthesizeKnightAction(rng),
            SoundSynthesizer.synthesizeBarbarianHorn(rng)
        ).forEach { pcm ->
            assertTrue(pcm.size >= 4400)
            assertTrue(pcm.maxOf { abs(it.toInt()) } > 4000)
        }

        // Verify Setup ViewModel auto-adjusts VP target & board size per expansion
        val vm = GameViewModel()
        assertEquals(ExpansionMode.BASE, vm.state.value.expansionMode)
        assertEquals(10, vm.state.value.vpTarget)
        assertEquals(19, vm.state.value.previewBoard.hexes.size)

        vm.setExpansionMode(ExpansionMode.SEAFARERS)
        assertEquals(13, vm.state.value.vpTarget)
        assertEquals(37, vm.state.value.previewBoard.hexes.size)

        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        assertEquals(13, vm.state.value.vpTarget)
        assertEquals(19, vm.state.value.previewBoard.hexes.size)

        vm.setExpansionMode(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS)
        assertEquals(14, vm.state.value.vpTarget)
        assertEquals(37, vm.state.value.previewBoard.hexes.size)
    }

    @Test
    fun localSaveV2_roundTripsCombinedExpansionStateAcrossRestarts() {
        val tempDir = java.nio.file.Files.createTempDirectory("catan_exp_save_test").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setExpansionMode(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS)
            vm1.setSeafarersScenario(SeafarersScenario.FOUR_ISLANDS)
            vm1.setAiDifficulty(AiDifficulty.MASTER)
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

            assertTrue(vm1.autoSaveNow())
            val saved = vm1.state.value
            assertEquals(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, saved.board.expansionMode)
            assertEquals(14, saved.vpTarget)
            assertEquals(37, saved.board.hexes.size)
            assertEquals(3, saved.progressDecks.size)
            assertEquals(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, saved.savedSlots.first().expansionMode)

            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.resumeAutoSave())
            val restored = vm2.state.value
            assertEquals(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS, restored.board.expansionMode)
            assertEquals(SeafarersScenario.FOUR_ISLANDS, restored.board.seafarersScenario)
            assertEquals(14, restored.vpTarget)
            assertEquals(37, restored.board.hexes.size)
            assertEquals(saved.pirateHex, restored.pirateHex)
            assertEquals(saved.barbarianPosition, restored.barbarianPosition)
            assertEquals(saved.progressDecks, restored.progressDecks)
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun seafarersScenarios_allSixGenerateValidHarborsWithinBoundsAndNoFogOverlap() {
        assertEquals(6, SeafarersScenario.entries.size)
        val config = BoardMode.BALANCED.toConfig()
        SeafarersScenario.entries.forEach { scenario ->
            assertFalse(scenario.title.any { it.code > 0x2600 })
            assertFalse(scenario.subtitle.any { it.code > 0x2600 })

            val board = BoardGenerator.generateBoard(
                config = config,
                expansionMode = ExpansionMode.SEAFARERS,
                seafarersScenario = scenario,
                random = Random(2026 + scenario.ordinal * 31)
            )
            assertEquals("Expected 37 hexes for $scenario", 37, board.hexes.size)
            assertTrue("Expected at least 8 harbors for $scenario, got ${board.harbors.size}", board.harbors.size >= 8)

            val usedVertices = mutableSetOf<Int>()
            board.harbors.forEach { hb ->
                assertTrue("Harbor vertex ${hb.v1} reused in $scenario", usedVertices.add(hb.v1))
                assertTrue("Harbor vertex ${hb.v2} reused in $scenario", usedVertices.add(hb.v2))
                assertTrue("Harbor dx out of bounds in $scenario", hb.dx in board.minX..board.maxX)
                assertTrue("Harbor dy out of bounds in $scenario", hb.dy in board.minY..board.maxY)

                val edge = board.edges[hb.edgeId]
                val adjHexes = edge.hexes.map { board.hexes[it] }
                assertTrue("Harbor must border visible land in $scenario", adjHexes.any { it.isVisibleLand })
                assertFalse("Harbor must not border a Fog hex in $scenario", adjHexes.any { it.isFog })
            }
        }
    }

    @Test
    fun fogIslands_hidesCentralFogBankBlocksSetupAndRevealsOnShipOrRoadWithSaveRoundTrip() {
        val board = BoardGenerator.generateBoard(
            config = BoardMode.BALANCED.toConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.FOG_ISLANDS,
            random = Random(77)
        )
        val fogHexes = board.hexes.filter { it.isFog }
        assertEquals(9, fogHexes.size)
        assertTrue(fogHexes.count { it.terrain == TerrainType.GOLD } == 2)
        assertTrue(fogHexes.count { it.terrain == TerrainType.SEA } == 2)

        // Setup settlements cannot be placed on vertices whose only land neighbors are Fog
        val setupValid = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap(),
            ships = emptyMap(),
            isSetup = true
        )
        assertTrue(setupValid.isNotEmpty())
        setupValid.forEach { vid ->
            val v = board.vertices[vid]
            assertTrue(v.hexes.any { board.hexes[it].isVisibleLand })
        }

        // Revealing a fog hex clears isFog and updates topology
        val fogId = fogHexes.first().id
        val revealedHexes = board.hexes.map { if (it.id == fogId) it.copy(isFog = false) else it }
        val updatedBoard = BoardGenerator.recomputeSeafarersTopology(board.copy(hexes = revealedHexes))
        assertFalse(updatedBoard.hexes[fogId].isFog)
        assertEquals(8, updatedBoard.hexes.count { it.isFog })

        // Verify LocalSaveStore preserves fog state and exact harbor edges
        val tempDir = java.nio.file.Files.createTempDirectory("catan_fog_save_test").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setExpansionMode(ExpansionMode.SEAFARERS)
            vm1.setSeafarersScenario(SeafarersScenario.FOG_ISLANDS)
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            val savedBoard = vm1.state.value.board
            assertEquals(9, savedBoard.hexes.count { it.isFog })
            assertTrue(vm1.autoSaveNow())

            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.resumeAutoSave())
            val restoredBoard = vm2.state.value.board
            assertEquals(SeafarersScenario.FOG_ISLANDS, restoredBoard.seafarersScenario)
            assertEquals(savedBoard.hexes.map { it.isFog }, restoredBoard.hexes.map { it.isFog })
            assertEquals(savedBoard.harbors.map { it.edgeId }, restoredBoard.harbors.map { it.edgeId })
            assertEquals(savedBoard.harbors.map { it.type }, restoredBoard.harbors.map { it.type })
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun throughTheDesert_hasDesertBarrierRestrictsSetupToHomelandAndRewardsOasisDiscovery() {
        val board = BoardGenerator.generateBoard(
            config = BoardMode.BALANCED.toConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.THROUGH_THE_DESERT,
            random = Random(42)
        )
        assertEquals(3, board.hexes.count { it.terrain == TerrainType.DESERT })
        assertTrue(board.hexes.any { it.islandId == 1 })
        assertTrue(board.hexes.any { it.islandId == 2 })
        assertTrue(board.hexes.any { it.islandId == 3 })

        // Setup must stay on the Homeland side of the Desert (no Island 2 Oasis or offshore islands)
        val setupValid = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap(),
            ships = emptyMap(),
            isSetup = true
        )
        assertTrue(setupValid.isNotEmpty())
        setupValid.forEach { vid ->
            val touchedIslands = board.vertices[vid].hexes
                .map { board.hexes[it] }
                .filter { it.isVisibleLand }
                .map { it.islandId }
            assertTrue(touchedIslands.contains(1))
            assertFalse("Setup vertex $vid should not touch Northern Oasis Island 2", touchedIslands.contains(2))
        }

        // Settling on Island 2 (across the desert) awards +2 VP foreign discovery
        val oasisVertex = board.vertices.first { v ->
            v.hexes.any { board.hexes[it].islandId == 2 }
        }.id
        val player = PlayerState(
            id = 0,
            name = "Tester",
            isHuman = true,
            homeIslandId = 1,
            claimedIslands = setOf(1)
        )
        val discovered = ExpansionRulesEngine.detectForeignIslandDiscovery(
            vid = oasisVertex,
            player = player,
            board = board
        )
        assertEquals(2, discovered)
    }

    @Test
    fun newWorld_generatesRandomizedArchipelagoWithGoldAndDesert() {
        val config = BoardMode.BALANCED.toConfig()
        val boardA = BoardGenerator.generateBoard(
            config = config,
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.NEW_WORLD,
            random = Random(101)
        )
        val boardB = BoardGenerator.generateBoard(
            config = config,
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.NEW_WORLD,
            random = Random(202)
        )
        assertEquals(37, boardA.hexes.size)
        assertEquals(2, boardA.hexes.count { it.terrain == TerrainType.GOLD })
        assertEquals(1, boardA.hexes.count { it.terrain == TerrainType.DESERT })
        assertTrue(boardA.hexes.count { it.isVisibleLand } >= 18)
        assertTrue(boardA.harbors.size >= 8)
        assertFalse(
            "Different seeds should generate distinct New World layouts",
            boardA.hexes.map { it.terrain } == boardB.hexes.map { it.terrain }
        )
    }

    @Test
    fun tokenColors_classicSixAvailable_oneTapSwapPreventsDuplicates_andPersistsInSaveStore() {
        assertEquals(6, TokenColor.entries.size)
        val expectedNames = setOf("Red", "Blue", "Orange", "White", "Green", "Brown")
        assertEquals(expectedNames, TokenColor.entries.map { it.label }.toSet())
        // Verify zero emojis / non-ASCII symbols in display labels and distinct outline contrast
        TokenColor.entries.forEach { color ->
            assertTrue(color.label.all { it.code in 32..126 })
            val pal = color.toPalette()
            assertTrue(pal.color != pal.outline)
        }

        // Legacy saved color names migrate gracefully onto classic 6 options
        assertEquals(TokenColor.BLUE, TokenColor.fromNameOrDefault("PURPLE", 0))
        assertEquals(TokenColor.RED, TokenColor.fromNameOrDefault("PINK", 1))
        assertEquals(TokenColor.BROWN, TokenColor.fromNameOrDefault("BLACK", 2))
        assertEquals(TokenColor.GREEN, TokenColor.fromNameOrDefault("TEAL", 3))

        val tempDir = java.nio.file.Files.createTempDirectory("catan_token_color_test").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setPlayerCount(4)

            // Default seats have 4 distinct colors (RED, BLUE, ORANGE, WHITE)
            val initialSeats = vm1.state.value.seatConfigs
            assertEquals(4, initialSeats.map { it.tokenColor }.distinct().size)
            val seat0Initial = initialSeats[0].tokenColor
            val seat1Initial = initialSeats[1].tokenColor

            // 1-tap swap: selecting seat 1's color for seat 0 swaps them cleanly with no duplicates
            vm1.selectSeatColor(0, seat1Initial)
            val afterSwap = vm1.state.value.seatConfigs
            assertEquals(seat1Initial, afterSwap[0].tokenColor)
            assertEquals(seat0Initial, afterSwap[1].tokenColor)
            assertEquals(4, afterSwap.map { it.tokenColor }.distinct().size)

            // Pick custom classic colors including GREEN & BROWN
            vm1.selectSeatColor(0, TokenColor.GREEN)
            vm1.selectSeatColor(1, TokenColor.BROWN)
            vm1.selectSeatColor(2, TokenColor.WHITE)
            vm1.selectSeatColor(3, TokenColor.ORANGE)
            val customSeats = vm1.state.value.seatConfigs
            assertEquals(
                listOf(TokenColor.GREEN, TokenColor.BROWN, TokenColor.WHITE, TokenColor.ORANGE),
                customSeats.map { it.tokenColor }
            )

            // Start match and persist via LocalSaveStore
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            assertEquals(TokenColor.GREEN, vm1.state.value.players[0].tokenColor)
            assertEquals(TokenColor.BROWN, vm1.state.value.players[1].tokenColor)
            assertEquals(TokenColor.WHITE, vm1.state.value.players[2].tokenColor)
            assertEquals(TokenColor.ORANGE, vm1.state.value.players[3].tokenColor)
            assertTrue(vm1.autoSaveNow())

            // Cold restart restores all 4 custom colors accurately
            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.resumeAutoSave())
            assertEquals(
                listOf(TokenColor.GREEN, TokenColor.BROWN, TokenColor.WHITE, TokenColor.ORANGE),
                vm2.state.value.players.map { it.tokenColor }
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun passAndPlay_handoffCurtainAndHumanToHumanTradeFlow() {
        val vm = GameViewModel()
        vm.setPlayerCount(3)
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        vm.updateSeatName(0, "Alice")
        vm.updateSeatName(1, "Bob")
        vm.selectSeatColor(0, TokenColor.GREEN)
        vm.selectSeatColor(1, TokenColor.BROWN)
        // Seat 0 & 1 human, Seat 2 AI
        if (!vm.state.value.seatConfigs[1].isHuman) vm.toggleSeatHuman(1)
        if (vm.state.value.seatConfigs[2].isHuman) vm.toggleSeatHuman(2)

        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2))
        // Start of Pass & Play shows handoff curtain for Alice (seat 0)
        assertEquals(PlayMode.PASS_AND_PLAY, vm.state.value.playMode)
        assertNotNull(vm.state.value.handoffCurtain)
        assertEquals(0, vm.state.value.handoffCurtain?.targetPlayerId)
        vm.dismissHandoffCurtain()
        assertNull(vm.state.value.handoffCurtain)
        assertEquals(0, vm.state.value.localSeatId)

        // Alice places her first setup settlement and road
        val s0 = vm.state.value
        val validVertices0 = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            board = s0.board,
            buildings = s0.buildings,
            roads = s0.roads,
            ships = s0.ships,
            isSetup = true
        )
        assertTrue(validVertices0.isNotEmpty())
        val v0 = validVertices0.first()
        vm.onVertexTapped(v0)
        val e0 = vm.state.value.board.vertices[v0].edges.first { eid ->
            val e = vm.state.value.board.edges[eid]
            e.edgeTerrain != EdgeTerrain.SEA && vm.state.value.roads[eid] == null
        }
        vm.onEdgeTapped(e0)

        // Control shifts to Bob (seat 1) and raises the privacy handoff curtain
        assertEquals(1, vm.state.value.currentPlayer)
        assertNotNull("Expected privacy handoff curtain for Bob", vm.state.value.handoffCurtain)
        assertEquals(1, vm.state.value.handoffCurtain?.targetPlayerId)
        vm.dismissHandoffCurtain()
        assertNull(vm.state.value.handoffCurtain)
        assertEquals(1, vm.state.value.localSeatId)

        // Jump cleanly into PLAY phase on Alice's rolled turn to test Human-to-Human trading
        val sField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = sField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        stateFlow.value = stateFlow.value.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            viewingPlayerId = 0,
            hasRolled = true,
            handoffCurtain = null,
            activeModal = null,
            players = stateFlow.value.players.map { p ->
                when (p.id) {
                    0 -> p.copy(res = mapOf(ResourceType.LUMBER to 3, ResourceType.BRICK to 0, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    1 -> p.copy(res = mapOf(ResourceType.LUMBER to 0, ResourceType.BRICK to 2, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    else -> p
                }
            }
        )

        // Alice proposes 2 Lumber for 1 Brick to the whole table (all humans + AI bots)
        vm.proposeHumanTrade(
            giveMap = mapOf(ResourceType.LUMBER to 2),
            wantMap = mapOf(ResourceType.BRICK to 1)
        )
        val offer = vm.state.value.activeHumanTradeOffer
        assertNotNull(offer)
        // Always broadcast to the entire table (every seat other than proposer, including AI seats)
        val expectedTargets = vm.state.value.players.filter { it.id != 0 }.map { it.id }
        assertEquals(expectedTargets, offer!!.targetPlayerIds)
        // Shared table response board in Pass & Play: no slow privacy handoff curtain
        assertNull(vm.state.value.handoffCurtain)
        assertTrue(vm.state.value.activeModal is ActiveModal.TableTradeBoard)

        // Bob marks himself Willing on the shared board — swap must NOT auto-execute yet
        vm.respondToHumanTrade(accept = true, explicitResponderId = 1)
        assertEquals(
            com.example.model.HumanTradeDecision.WILLING,
            vm.state.value.activeHumanTradeOffer?.responses?.get(1)
        )
        assertEquals(3, vm.state.value.players[0].res[ResourceType.LUMBER])

        // Alice (proposer) selects Bob from the willing partners to seal the deal
        vm.selectTableTradePartner(partnerId = 1)

        // Trade executed cleanly and resources swapped
        assertNull(vm.state.value.activeHumanTradeOffer)
        assertNull(vm.state.value.activeModal)
        val alice = vm.state.value.players[0]
        val bob = vm.state.value.players[1]
        assertEquals(1, alice.res[ResourceType.LUMBER])
        assertEquals(1, alice.res[ResourceType.BRICK])
        assertEquals(2, bob.res[ResourceType.LUMBER])
        assertEquals(1, bob.res[ResourceType.BRICK])
    }

    @Test
    fun wifiLan_localhostTcpLoopback_syncsLobbyMasksSecretsAndRejectsForgedToken() {
        val hostVm = GameViewModel()
        val clientVm = GameViewModel()
        try {
            hostVm.setPlayerCount(4)
            hostVm.setPlayMode(PlayMode.LAN_HOST)
            hostVm.updateLocalLanIdentity("HostAlice", TokenColor.RED)
            hostVm.startLanHostLobby(preferredPort = 0)

            val port = hostVm.getActiveLanHostPort()
            assertTrue("Host TCP server should bind to an ephemeral port > 0", port > 0)

            clientVm.setPlayMode(PlayMode.LAN_CLIENT)
            clientVm.updateLocalLanIdentity("ClientBob", TokenColor.GREEN)
            clientVm.joinLanLobby("127.0.0.1", port)

            // Wait up to 3 seconds for TCP handshake & WELCOME
            val deadlineJoin = System.currentTimeMillis() + 3_000L
            while (System.currentTimeMillis() < deadlineJoin &&
                clientVm.state.value.lanState.status != LanStatus.CONNECTED
            ) {
                Thread.sleep(40)
            }
            assertEquals(LanStatus.CONNECTED, clientVm.state.value.lanState.status)
            assertEquals(1, clientVm.state.value.lanState.localSeatId)

            // Client changes color to BROWN and marks Ready
            clientVm.selectSeatColor(1, TokenColor.BROWN)
            clientVm.toggleLanClientReady()

            val deadlineReady = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < deadlineReady &&
                (hostVm.state.value.seatConfigs[1].tokenColor != TokenColor.BROWN ||
                    !hostVm.state.value.seatConfigs[1].isReady)
            ) {
                Thread.sleep(40)
            }
            assertEquals(TokenColor.BROWN, hostVm.state.value.seatConfigs[1].tokenColor)
            assertTrue(hostVm.state.value.seatConfigs[1].isReady)

            // Verify per-seat privacy masking hides Host's secret VP/Dev cards & draw deck from Client
            val secretHostState = hostVm.state.value.copy(
                phase = GamePhase.PLAY,
                players = listOf(
                    PlayerState(
                        id = 0,
                        name = "HostAlice",
                        isHuman = true,
                        tokenColor = TokenColor.RED,
                        dev = listOf(DevCardType.VP, DevCardType.MONOPOLY),
                        progressCards = listOf(ProgressCardType.PRINTER)
                    ),
                    PlayerState(
                        id = 1,
                        name = "ClientBob",
                        isHuman = true,
                        tokenColor = TokenColor.BROWN,
                        dev = listOf(DevCardType.VP)
                    )
                ),
                devDeck = listOf(DevCardType.VP, DevCardType.ROAD_BUILDING)
            )
            val maskedForClient = LanProtocol.maskStateForRecipient(secretHostState, recipientSeatId = 1)
            assertEquals("Draw deck size must be preserved for UI counts", 2, maskedForClient.devDeck.size)
            assertTrue(
                "Draw deck card identities must be masked before transmission",
                maskedForClient.devDeck.all { it == DevCardType.KNIGHT }
            )
            assertEquals(2, maskedForClient.players[0].dev.size)
            assertFalse(
                "Host secret VP card must be masked from Client",
                maskedForClient.players[0].dev.contains(DevCardType.VP)
            )
            assertEquals(
                "Client's own VP card must remain visible to Client",
                listOf(DevCardType.VP),
                maskedForClient.players[1].dev
            )

            // Host starts the LAN match with Client (seat 1) going first so Client can tap a vertex
            hostVm.startLanMatch(turnOrderOverride = listOf(1, 0, 2, 3))
            val deadlineStart = System.currentTimeMillis() + 3_000L
            while (System.currentTimeMillis() < deadlineStart && !clientVm.state.value.isInGame) {
                Thread.sleep(40)
            }
            assertTrue("Client should transition into live match", clientVm.state.value.isInGame)
            assertEquals(1, clientVm.state.value.localSeatId)
            assertEquals(1, clientVm.state.value.currentPlayer)
            assertEquals(TokenColor.BROWN, clientVm.state.value.players[1].tokenColor)

            // Rogue TCP socket attempting to send an ACTION with a forged token must be ignored by Host
            val validVertexForClient = CatanRulesEngine.getValidSettlementVertices(
                pid = 1,
                board = clientVm.state.value.board,
                buildings = clientVm.state.value.buildings,
                roads = clientVm.state.value.roads,
                ships = clientVm.state.value.ships,
                isSetup = true
            ).first()

            java.net.Socket("127.0.0.1", port).use { rogue ->
                val out = java.io.BufferedWriter(java.io.OutputStreamWriter(rogue.getOutputStream(), Charsets.UTF_8))
                out.write(
                    LanProtocol.encodeAction(
                        token = "forged-invalid-token",
                        action = "TAP_VERTEX",
                        payload = mapOf("vid" to validVertexForClient)
                    )
                )
                out.newLine()
                out.flush()
                Thread.sleep(150)
            }
            assertNull(
                "Forged token action must NOT mutate Host board state",
                hostVm.state.value.buildings[validVertexForClient]
            )

            // Legitimate Client taps vertex; Host applies it and broadcasts back to Client
            clientVm.onVertexTapped(validVertexForClient)
            val deadlineMove = System.currentTimeMillis() + 3_000L
            while (System.currentTimeMillis() < deadlineMove &&
                hostVm.state.value.buildings[validVertexForClient] == null
            ) {
                Thread.sleep(40)
            }
            assertEquals(1, hostVm.state.value.buildings[validVertexForClient]?.owner)

            val deadlineEcho = System.currentTimeMillis() + 3_000L
            while (System.currentTimeMillis() < deadlineEcho &&
                clientVm.state.value.buildings[validVertexForClient] == null
            ) {
                Thread.sleep(40)
            }
            assertEquals(1, clientVm.state.value.buildings[validVertexForClient]?.owner)
        } finally {
            clientVm.leaveLanSession()
            hostVm.leaveLanSession()
        }
    }

    @Test
    fun nativeMapCodec_roundTripsFullStateWithHumanTradeModalAndZeroNestedArrays() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.SEAFARERS)
        vm.setSeafarersScenario(SeafarersScenario.FOG_ISLANDS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val offer = com.example.model.HumanTradeOffer(
            id = 7,
            proposerId = 0,
            give = mapOf(ResourceType.LUMBER to 2),
            want = mapOf(ResourceType.ORE to 1),
            targetPlayerIds = listOf(1, 2),
            responses = mapOf(
                1 to com.example.model.HumanTradeDecision.PENDING,
                2 to com.example.model.HumanTradeDecision.DECLINED
            )
        )
        val stateWithModal = vm.state.value.copy(
            playMode = PlayMode.LAN_HOST,
            activeHumanTradeOffer = offer,
            activeModal = ActiveModal.HumanTradeResponse(offer = offer, responderId = 1)
        )
        val summary = com.example.model.SaveSlotSummary(
            slotId = "lan_CATAN9",
            label = "LAN #CATAN9",
            isAutoSave = true,
            savedAtMillis = 123456L,
            turnNumber = stateWithModal.turnNumber,
            phase = stateWithModal.phase,
            humanVp = 2,
            vpTarget = stateWithModal.vpTarget,
            playerCount = stateWithModal.players.size,
            difficulty = stateWithModal.activeAiDifficulty,
            currentPlayerName = stateWithModal.players.first().name,
            expansionMode = stateWithModal.expansionMode,
            seafarersScenario = stateWithModal.seafarersScenario
        )

        val nativeMap = com.example.data.SaveJsonCodec.encodeToNativeMap(summary, stateWithModal)

        // Verify zero directly nested Lists (List<List<*>>) anywhere in tree
        fun assertNoNestedArrays(node: Any?, path: String) {
            when (node) {
                is Map<*, *> -> node.forEach { (k, v) -> assertNoNestedArrays(v, "$path.$k") }
                is List<*> -> node.forEachIndexed { idx, elem ->
                    assertFalse("Nested List found at $path[$idx]", elem is List<*>)
                    assertNoNestedArrays(elem, "$path[$idx]")
                }
            }
        }
        assertNoNestedArrays(nativeMap, "root")

        val decoded = com.example.data.SaveJsonCodec.decodeFromNativeMap(nativeMap)
        assertNotNull(decoded)
        assertEquals(ExpansionMode.SEAFARERS, decoded!!.expansionMode)
        assertEquals(SeafarersScenario.FOG_ISLANDS, decoded.seafarersScenario)
        assertEquals(PlayMode.LAN_HOST, decoded.playMode)
        assertEquals(offer, decoded.activeHumanTradeOffer)
        val decodedModal = decoded.pendingModal as? ActiveModal.HumanTradeResponse
        assertNotNull("HumanTradeResponse modal should round-trip cleanly", decodedModal)
        assertEquals(1, decodedModal!!.responderId)
        assertEquals(offer, decodedModal.offer)
    }

    @Test
    fun tabletopPacingCalibration_preservesEnumNamesAndScalesMultipliers() {
        assertEquals(listOf("NORMAL", "FAST"), AiSpeed.entries.map { it.name })
        assertEquals(1.60f, AiSpeed.NORMAL.multiplier, 0.001f)
        assertEquals(1.00f, AiSpeed.FAST.multiplier, 0.001f)
        assertTrue(AiSpeed.NORMAL.multiplier > AiSpeed.FAST.multiplier)
        assertEquals("Tabletop", AiSpeed.NORMAL.subtitle)
        assertEquals("Brisk", AiSpeed.FAST.subtitle)
    }

    @Test
    fun cityImprovementFlipchartTiers_alignWithCityGateRulesAndCommodities() {
        assertEquals(CityImprovementTrack.TRADE, CommodityType.CLOTH.improvementTrack())
        assertEquals(CityImprovementTrack.POLITICS, CommodityType.COIN.improvementTrack())
        assertEquals(CityImprovementTrack.SCIENCE, CommodityType.PAPER.improvementTrack())

        CityImprovementTrack.entries.forEach { track ->
            assertEquals(5, track.tiers.size)
            assertEquals("Unimproved", track.currentTitle(0))
            assertTrue(track.commoditySourceDesc.isNotBlank())
            track.tiers.forEachIndexed { idx, tier ->
                val expectedLevel = idx + 1
                assertEquals(expectedLevel, tier.level)
                assertEquals(tier.title, track.currentTitle(expectedLevel))
                // Verify redDieMax exactly matches ExpansionRulesEngine.doesCityGateTrigger
                for (redDie in 1..6) {
                    assertEquals(
                        redDie <= tier.redDieMax,
                        ExpansionRulesEngine.doesCityGateTrigger(redDie, expectedLevel)
                    )
                }
            }
            assertNotNull(track.tierInfo(3)?.specialBadge)
            assertNotNull(track.tierInfo(4)?.specialBadge)
            assertNotNull(track.tierInfo(5)?.specialBadge)
        }
    }

    @Test
    fun playerHarvestSummary_countsResourcesCommoditiesAndGoldPicksTogether() {
        val summary = PlayerHarvestSummary(
            playerId = 0,
            playerName = "You",
            resources = mapOf(ResourceType.WOOL to 1, ResourceType.ORE to 2),
            commodities = mapOf(CommodityType.CLOTH to 1, CommodityType.COIN to 1),
            goldPicks = 1
        )
        assertEquals(6, summary.totalCards)

        val emptySummary = PlayerHarvestSummary(playerId = 1, playerName = "Freya")
        assertEquals(0, emptySummary.totalCards)
    }

    @Test
    fun aiTurnTableOfferClassified_distinguishesCriticalRoutineAndSpeculative() {
        val board = BoardGenerator.generateBoard(BoardMode.BALANCED)
        val firstVertex = board.vertices.first().id
        val aiWithSettlement = PlayerState(
            id = 1,
            name = "Bjorn",
            isHuman = false,
            res = mapOf(
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 2,
                ResourceType.WOOL to 2
            )
        )
        val buildings = mapOf(firstVertex to Building(owner = 1, type = BuildingType.SETTLEMENT))

        // Missing 1 Ore for a City with spare Wool -> CRITICAL_BUILD
        val critical = CatanRulesEngine.computeAiTurnTableOfferClassified(
            ai = aiWithSettlement,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            devDeckNotEmpty = true
        )
        assertNotNull(critical)
        assertEquals(AiTableOfferPriority.CRITICAL_BUILD, critical!!.priority)
        assertEquals("City", critical.goalLabel)
        assertEquals(mapOf(ResourceType.ORE to 1), critical.requests)
        assertEquals(mapOf(ResourceType.WOOL to 1), critical.offers)

        // Missing 1 Ore for a Dev Card (no city or settlement spots) -> ROUTINE_BUILD
        val aiForDev = PlayerState(
            id = 1,
            name = "Bjorn",
            isHuman = false,
            res = mapOf(
                ResourceType.WOOL to 1,
                ResourceType.GRAIN to 1,
                ResourceType.LUMBER to 2
            )
        )
        val routine = CatanRulesEngine.computeAiTurnTableOfferClassified(
            ai = aiForDev,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap(),
            devDeckNotEmpty = true
        )
        assertNotNull(routine)
        assertEquals(AiTableOfferPriority.ROUTINE_BUILD, routine!!.priority)
        assertEquals("Dev Card", routine.goalLabel)

        // Pure surplus rebalancing with empty dev deck and no valid build targets -> SPECULATIVE
        val aiSpeculative = PlayerState(
            id = 1,
            name = "Bjorn",
            isHuman = false,
            res = mapOf(ResourceType.WOOL to 4)
        )
        val speculative = CatanRulesEngine.computeAiTurnTableOfferClassified(
            ai = aiSpeculative,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap(),
            devDeckNotEmpty = false
        )
        assertNotNull(speculative)
        assertEquals(AiTableOfferPriority.SPECULATIVE, speculative!!.priority)
    }

    @Test
    fun shouldPromptHumanForAiTableOffer_gatesStrictlyByAffordabilityAndMuteWithNoCooldowns() {
        val humanWithOre = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(ResourceType.ORE to 2, ResourceType.LUMBER to 1, ResourceType.BRICK to 4)
        )
        val humanWithoutOre = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(ResourceType.LUMBER to 3)
        )
        val routineOffer = AiTurnTableOfferCandidate(
            offers = mapOf(ResourceType.BRICK to 1),
            requests = mapOf(ResourceType.ORE to 1),
            priority = AiTableOfferPriority.ROUTINE_BUILD,
            goalLabel = "Dev Card"
        )
        val criticalOffer = AiTurnTableOfferCandidate(
            offers = mapOf(ResourceType.BRICK to 1),
            requests = mapOf(ResourceType.ORE to 1),
            priority = AiTableOfferPriority.CRITICAL_BUILD,
            goalLabel = "City"
        )
        val speculativeOffer = AiTurnTableOfferCandidate(
            offers = mapOf(ResourceType.WOOL to 1),
            requests = mapOf(ResourceType.ORE to 1),
            priority = AiTableOfferPriority.SPECULATIVE,
            goalLabel = "Surplus"
        )

        // 1. Strict affordability gate: never prompt if human lacks the requested card(s)
        assertFalse(
            AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                offer = criticalOffer,
                human = humanWithoutOre,
                aiTradeOffersMuted = false
            )
        )

        // 2. Manual Mute toggle suppresses incoming offers
        assertFalse(
            AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                offer = criticalOffer,
                human = humanWithOre,
                aiTradeOffersMuted = true
            )
        )

        // 3. No cooldowns, no overflow filter, and no priority filter: all affordable offers prompt freely
        assertTrue(
            AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                offer = routineOffer,
                human = humanWithOre,
                aiTradeOffersMuted = false
            )
        )
        assertTrue(
            AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                offer = criticalOffer,
                human = humanWithOre,
                aiTradeOffersMuted = false
            )
        )
        assertTrue(
            AiStrategyEngine.shouldPromptHumanForAiTableOffer(
                offer = speculativeOffer,
                human = humanWithOre,
                aiTradeOffersMuted = false
            )
        )
    }

    @Test
    fun toggleAiTradeOffersMuted_updatesStateFlagCleanly() {
        val vm = GameViewModel()
        assertFalse(vm.state.value.aiTradeOffersMuted)
        vm.toggleAiTradeOffersMuted()
        assertTrue(vm.state.value.aiTradeOffersMuted)
        vm.toggleAiTradeOffersMuted()
        assertFalse(vm.state.value.aiTradeOffersMuted)
    }

    @Test
    fun seafarersInitialSetup_allowsPlacingShipOrRoadOnCoastalEdge() {
        // Test 1: Placing a Ship on a coastal edge during initial setup when setupRouteIsShip = true
        val vmShip = GameViewModel()
        vmShip.setExpansionMode(ExpansionMode.SEAFARERS)
        vmShip.setSeafarersScenario(SeafarersScenario.NEW_SHORES)
        vmShip.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val board = vmShip.state.value.board
        val validVerts = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            isSetup = true,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap()
        )
        // Pick a valid starting settlement vertex that has at least one COASTAL edge
        val coastalVert = validVerts.first { vid ->
            board.vertices[vid].edges.any { eid -> board.edges[eid].edgeTerrain == EdgeTerrain.COASTAL }
        }
        val coastalEdgeId = board.vertices[coastalVert].edges.first { eid ->
            board.edges[eid].edgeTerrain == EdgeTerrain.COASTAL
        }

        vmShip.onVertexTapped(coastalVert)
        assertEquals(com.example.model.UiMode.SETUP_ROAD, vmShip.state.value.uiMode)
        vmShip.setSetupRouteIsShip(true)
        assertTrue(vmShip.state.value.setupRouteIsShip)

        vmShip.onEdgeTapped(coastalEdgeId)
        val afterShip = vmShip.state.value
        assertEquals("Expected a Ship on coastal edge $coastalEdgeId", 0, afterShip.ships[coastalEdgeId]?.owner)
        assertNull("Did not expect a Road on coastal edge $coastalEdgeId when Ship selected", afterShip.roads[coastalEdgeId])
        assertEquals(14, afterShip.players[0].shipsLeft)
        assertEquals(15, afterShip.players[0].roadsLeft)
        assertFalse("setupRouteIsShip should reset after advancing setup", afterShip.setupRouteIsShip)

        // Test 2: On the exact same coastal vertex & edge, leaving Road selected places a Road instead
        val vmRoad = GameViewModel()
        vmRoad.setExpansionMode(ExpansionMode.SEAFARERS)
        vmRoad.setSeafarersScenario(SeafarersScenario.NEW_SHORES)
        vmRoad.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val board2 = vmRoad.state.value.board
        val validVerts2 = CatanRulesEngine.getValidSettlementVertices(
            pid = 0,
            isSetup = true,
            board = board2,
            buildings = emptyMap(),
            roads = emptyMap()
        )
        val coastalVert2 = validVerts2.first { vid ->
            board2.vertices[vid].edges.any { eid -> board2.edges[eid].edgeTerrain == EdgeTerrain.COASTAL }
        }
        val coastalEdgeId2 = board2.vertices[coastalVert2].edges.first { eid ->
            board2.edges[eid].edgeTerrain == EdgeTerrain.COASTAL
        }
        vmRoad.onVertexTapped(coastalVert2)
        vmRoad.setSetupRouteIsShip(false)
        vmRoad.onEdgeTapped(coastalEdgeId2)
        val afterRoad = vmRoad.state.value
        assertEquals("Expected a Road on coastal edge $coastalEdgeId2", 0, afterRoad.roads[coastalEdgeId2])
        assertNull("Did not expect a Ship when Road selected", afterRoad.ships[coastalEdgeId2])
        assertEquals(14, afterRoad.players[0].roadsLeft)
        assertEquals(15, afterRoad.players[0].shipsLeft)
    }

    @Test
    fun expansionAiEngine_shouldPreferStartingShip_evaluatesCoastalOpeningsStrategically() {
        val fogBoard = BoardGenerator.generateBoard(
            config = BoardMode.BALANCED.toConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.FOG_ISLANDS,
            random = Random(77)
        )
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(id = 1, name = "Freya", isHuman = false)
        )
        // Find a coastal vertex with both road and ship options whose sea side touches fog or gold
        val coastalVert = fogBoard.vertices.firstOrNull { v ->
            val buildings = mapOf(v.id to Building(owner = 1, type = BuildingType.SETTLEMENT))
            val roadEdges = CatanRulesEngine.getValidRoadEdges(
                pid = 1,
                anchorVertex = v.id,
                board = fogBoard,
                buildings = buildings,
                roads = emptyMap(),
                ships = emptyMap(),
                knights = emptyMap()
            )
            val shipEdges = ExpansionRulesEngine.getValidShipEdges(
                pid = 1,
                anchorVertex = v.id,
                board = fogBoard,
                buildings = buildings,
                roads = emptyMap(),
                ships = emptyMap(),
                knights = emptyMap(),
                pirateHex = fogBoard.initialPirateHexId
            )
            roadEdges.isNotEmpty() && shipEdges.isNotEmpty() && shipEdges.any { eid ->
                val edge = fogBoard.edges[eid]
                val otherEnd = if (edge.v1 == v.id) edge.v2 else edge.v1
                fogBoard.vertices[otherEnd].hexes.any { hid ->
                    val h = fogBoard.hexes[hid]
                    h.isFog || h.terrain == TerrainType.GOLD
                }
            }
        }
        if (coastalVert != null) {
            val buildings = mapOf(coastalVert.id to Building(owner = 1, type = BuildingType.SETTLEMENT))
            val roadEdges = CatanRulesEngine.getValidRoadEdges(1, coastalVert.id, fogBoard, buildings, emptyMap(), emptyMap(), emptyMap())
            val shipEdges = ExpansionRulesEngine.getValidShipEdges(1, coastalVert.id, fogBoard, buildings, emptyMap(), emptyMap(), emptyMap(), fogBoard.initialPirateHexId)
            assertTrue(
                "AI should prefer a starting Ship when adjacent to Fog/Gold waters",
                ExpansionAiEngine.shouldPreferStartingShip(
                    aiId = 1,
                    settlementVertexId = coastalVert.id,
                    validRoadEdges = roadEdges,
                    validShipEdges = shipEdges,
                    difficulty = AiDifficulty.HARD,
                    board = fogBoard,
                    buildings = buildings,
                    ships = emptyMap(),
                    players = players
                )
            )
        }

        // Sea-only (no road edges) always returns true; no ship edges always returns false
        assertTrue(
            ExpansionAiEngine.shouldPreferStartingShip(
                aiId = 1,
                settlementVertexId = 0,
                validRoadEdges = emptyList(),
                validShipEdges = listOf(0),
                difficulty = AiDifficulty.HARD,
                board = fogBoard,
                buildings = emptyMap(),
                ships = emptyMap(),
                players = players
            )
        )
        assertFalse(
            ExpansionAiEngine.shouldPreferStartingShip(
                aiId = 1,
                settlementVertexId = 0,
                validRoadEdges = listOf(0),
                validShipEdges = emptyList(),
                difficulty = AiDifficulty.HARD,
                board = fogBoard,
                buildings = emptyMap(),
                ships = emptyMap(),
                players = players
            )
        )
    }

    @Test
    fun robberAnimationModels_haveUniqueIdsAndValidDurations() {
        val f1 = com.example.model.RobberFlightAnim(fromX = 0f, fromY = 0f, toX = 120f, toY = 80f, durationMs = 720)
        val f2 = com.example.model.RobberFlightAnim(fromX = 120f, fromY = 80f, toX = 240f, toY = 160f, durationMs = 540)
        assertEquals(720, f1.durationMs)
        assertEquals(540, f2.durationMs)
        assertTrue(f2.id >= f1.id)

        val s1 = com.example.model.RobberLandingShockwave(hexId = 5, cx = 120f, cy = 80f, durationMs = 680)
        assertEquals(680, s1.durationMs)
        assertTrue(s1.id > 0L)
    }

    @Test
    fun fullPlayerUndo_tracksMultiStepCountAndRevertsBankTradesAndCityUpgrades() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        // Inject a mid-turn post-roll state for local player 0 via reflection on _state
        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value
        val p0 = base.players[0].copy(
            res = mapOf(
                ResourceType.BRICK to 4,
                ResourceType.LUMBER to 2,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 2
            ),
            commodities = mapOf(
                CommodityType.CLOTH to 2,
                CommodityType.COIN to 1,
                CommodityType.PAPER to 0
            )
        )
        val firstVertex = base.board.vertices.first().id
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            hasRolled = true,
            uiMode = com.example.model.UiMode.IDLE,
            players = base.players.toMutableList().apply { set(0, p0) },
            buildings = mapOf(firstVertex to Building(owner = 0, type = BuildingType.CITY))
        )

        // Action 1: Bank trade 4 Brick -> 1 Ore
        vm.executeBankTrade(ResourceType.BRICK, ResourceType.ORE, batches = 1)
        assertTrue(vm.state.value.canUndo)
        assertEquals(1, vm.state.value.undoCount)
        assertEquals("Bank Trade", vm.state.value.lastUndoLabel)
        assertEquals(0, vm.state.value.players[0].res[ResourceType.BRICK])
        assertEquals(3, vm.state.value.players[0].res[ResourceType.ORE])

        // Action 2: Upgrade Trade City Improvement (spends 1 Cloth -> Lv 1)
        vm.upgradeCityImprovement(CityImprovementTrack.TRADE)
        assertTrue(vm.state.value.canUndo)
        assertEquals(2, vm.state.value.undoCount)
        assertEquals("Upgrade Trade", vm.state.value.lastUndoLabel)
        assertEquals(1, vm.state.value.players[0].cityImprovements[CityImprovementTrack.TRADE])
        assertEquals(1, vm.state.value.players[0].commodities[CommodityType.CLOTH])

        // Undo Action 2 -> restores Cloth & Trade Lv 0, leaving Action 1 still on stack
        vm.undoLastAction()
        assertTrue(vm.state.value.canUndo)
        assertEquals(1, vm.state.value.undoCount)
        assertEquals("Bank Trade", vm.state.value.lastUndoLabel)
        assertEquals(0, vm.state.value.players[0].cityImprovements[CityImprovementTrack.TRADE] ?: 0)
        assertEquals(2, vm.state.value.players[0].commodities[CommodityType.CLOTH])

        // Undo Action 1 -> restores 4 Brick & 2 Ore, stack empty
        vm.undoLastAction()
        assertFalse(vm.state.value.canUndo)
        assertEquals(0, vm.state.value.undoCount)
        assertNull(vm.state.value.lastUndoLabel)
        assertEquals(4, vm.state.value.players[0].res[ResourceType.BRICK])
        assertEquals(2, vm.state.value.players[0].res[ResourceType.ORE])
    }

    @Test
    fun progressCardReveal_dismissAndOpenCardsWorkCleanly() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val reveal = com.example.model.ProgressCardRevealState(
            id = 99L,
            card = ProgressCardType.MERCHANT,
            eventDie = EventDieFace.TRADE_GATE,
            redDie = 2,
            playerTrackLevel = 2,
            rollerName = "You",
            rolledByLocal = true
        )

        stateFlow.value = stateFlow.value.copy(progressCardReveal = reveal)
        assertEquals(reveal, vm.state.value.progressCardReveal)

        vm.dismissProgressCardReveal()
        assertNull(vm.state.value.progressCardReveal)

        stateFlow.value = stateFlow.value.copy(progressCardReveal = reveal)
        vm.openProgressCardsFromReveal()
        assertNull(vm.state.value.progressCardReveal)
        assertEquals(ActiveModal.ProgressCards, vm.state.value.activeModal)
    }

    @Test
    fun knightsCommandModal_keepsModalOpenForActivateAndUpgradeAndSupportsLocateAndRecruit() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value

        // Pick a road edge with two vertices: put a settlement on v1, road on edge, and an inactive Basic Knight on v2
        val edge = base.board.edges.first { it.edgeTerrain != EdgeTerrain.SEA }
        val settlementVid = edge.v1
        val knightVid = edge.v2
        // Also find an adjacent road edge from knightVid to an open vertex so recruiting a 2nd Basic Knight is legal
        val secondEdge = base.board.vertices[knightVid].edges
            .map { base.board.edges[it] }
            .first { it.id != edge.id && it.edgeTerrain != EdgeTerrain.SEA }

        val p0 = base.players[0].copy(
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 2
            )
        )

        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            turnNumber = 2,
            hasRolled = true,
            uiMode = com.example.model.UiMode.IDLE,
            players = base.players.toMutableList().apply { set(0, p0) },
            buildings = mapOf(settlementVid to Building(owner = 0, type = BuildingType.SETTLEMENT)),
            roads = mapOf(edge.id to 0, secondEdge.id to 0),
            knights = mapOf(
                knightVid to com.example.model.KnightPiece(
                    owner = 0,
                    strength = 1,
                    isActive = false,
                    builtTurn = 1,
                    actedTurn = -1
                )
            )
        )

        // 1. Open unified Knights Command modal from dock (focusedVertexId = null)
        vm.openModal(ActiveModal.KnightActions(focusedVertexId = null))
        assertEquals(ActiveModal.KnightActions(focusedVertexId = null), vm.state.value.activeModal)
        assertNull(vm.state.value.highlightedKnightVertex)

        // 2. Activate Knight from modal -> stays in Knights Command modal, deducts 1 Grain, highlights knight
        vm.activateKnight(knightVid)
        assertTrue(vm.state.value.activeModal is ActiveModal.KnightActions)
        assertEquals(knightVid, vm.state.value.highlightedKnightVertex)
        assertTrue(vm.state.value.knights[knightVid]?.isActive == true)
        assertEquals(1, vm.state.value.players[0].res[ResourceType.GRAIN])
        assertEquals(1, vm.state.value.undoCount)

        // 3. Promote Knight from Basic -> Strong in the same modal session -> stays open, deducts 1 Wool & 1 Ore
        vm.promoteKnight(knightVid)
        assertTrue(vm.state.value.activeModal is ActiveModal.KnightActions)
        assertEquals(2, vm.state.value.knights[knightVid]?.strength)
        assertEquals(1, vm.state.value.players[0].res[ResourceType.WOOL])
        assertEquals(1, vm.state.value.players[0].res[ResourceType.ORE])
        assertEquals(2, vm.state.value.undoCount)

        // 4. Locate on map closes modal while keeping highlightedKnightVertex active, and clearKnightHighlight clears it
        vm.highlightKnightOnMap(knightVid, closeModal = true)
        assertNull(vm.state.value.activeModal)
        assertEquals(knightVid, vm.state.value.highlightedKnightVertex)
        vm.clearKnightHighlight()
        assertNull(vm.state.value.highlightedKnightVertex)

        // 5. Recruit Basic Knight from modal closes modal and transitions to PLACE_KNIGHT
        vm.openModal(ActiveModal.KnightActions(focusedVertexId = null))
        vm.startRecruitKnightFromModal()
        assertNull(vm.state.value.activeModal)
        assertEquals(com.example.model.UiMode.PLACE_KNIGHT, vm.state.value.uiMode)

        // 6. Multi-step undo reverts Promote then Activate cleanly
        vm.undoLastAction()
        assertEquals(1, vm.state.value.knights[knightVid]?.strength)
        assertTrue(vm.state.value.knights[knightVid]?.isActive == true)
        vm.undoLastAction()
        assertFalse(vm.state.value.knights[knightVid]?.isActive == true)
        assertEquals(2, vm.state.value.players[0].res[ResourceType.GRAIN])
        assertEquals(2, vm.state.value.players[0].res[ResourceType.WOOL])
        assertEquals(2, vm.state.value.players[0].res[ResourceType.ORE])
    }

    @Test
    fun tightBoardBounds_trimsEmptySeaMarginsWhileKeepingAllVerticesAndHarborsInside() {
        val standardBoard = BoardGenerator.generateBoard(
            config = BoardMode.BALANCED.toConfig(),
            expansionMode = ExpansionMode.CITIES_AND_KNIGHTS,
            random = Random(77)
        )
        // Standard 19-hex board trims the old 760x700 ocean padding significantly
        val stdWidth = standardBoard.maxX - standardBoard.minX
        val stdHeight = standardBoard.maxY - standardBoard.minY
        assertTrue("Expected tighter width than VIEW_W ($stdWidth)", stdWidth < com.example.model.VIEW_W - 80f)
        assertTrue("Expected tighter height than VIEW_H ($stdHeight)", stdHeight < com.example.model.VIEW_H - 60f)

        // Every vertex and harbor medallion must sit comfortably inside the tight viewport bounds
        standardBoard.vertices.forEach { v ->
            assertTrue(v.x >= standardBoard.minX + 18f && v.x <= standardBoard.maxX - 18f)
            assertTrue(v.y >= standardBoard.minY + 18f && v.y <= standardBoard.maxY - 18f)
        }
        standardBoard.harbors.forEach { hb ->
            assertTrue(hb.dx >= standardBoard.minX + 26f && hb.dx <= standardBoard.maxX - 26f)
            assertTrue(hb.dy >= standardBoard.minY + 26f && hb.dy <= standardBoard.maxY - 26f)
        }

        // Seafarers board also encloses all vertices and harbors cleanly
        val seaBoard = BoardGenerator.generateBoard(
            config = BoardMode.BALANCED.toConfig(),
            expansionMode = ExpansionMode.SEAFARERS,
            seafarersScenario = SeafarersScenario.NEW_SHORES,
            random = Random(88)
        )
        seaBoard.vertices.forEach { v ->
            assertTrue(v.x >= seaBoard.minX + 16f && v.x <= seaBoard.maxX - 16f)
            assertTrue(v.y >= seaBoard.minY + 16f && v.y <= seaBoard.maxY - 16f)
        }
        seaBoard.harbors.forEach { hb ->
            assertTrue(hb.dx >= seaBoard.minX + 22f && hb.dx <= seaBoard.maxX - 22f)
            assertTrue(hb.dy >= seaBoard.minY + 22f && hb.dy <= seaBoard.maxY - 22f)
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun mutableStateFlowOf(vm: GameViewModel): kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState> {
        val field = GameViewModel::class.java.getDeclaredField("_state")
        field.isAccessible = true
        return field.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
    }

    @Test
    fun progressCardHandLimit_rule1_vpCardsAreRevealedFaceUpImmediatelyEvenOffTurnAndExemptFromLimit() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val stateFlow = mutableStateFlowOf(vm)
        val base = stateFlow.value

        val fourOrdinary = listOf(
            ProgressCardType.SMITH,
            ProgressCardType.IRRIGATION,
            ProgressCardType.MERCHANT,
            ProgressCardType.SPY
        )
        val p0 = base.players[0].copy(
            cityImprovements = mapOf(
                CityImprovementTrack.TRADE to 2,
                CityImprovementTrack.POLITICS to 2,
                CityImprovementTrack.SCIENCE to 2
            ),
            progressCards = fourOrdinary,
            revealedVpProgressCards = emptyList()
        )
        val p1 = base.players[1].copy(
            cityImprovements = CityImprovementTrack.entries.associateWith { 0 }
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 1, // AI's turn (off-turn for human seat 0)
            viewingPlayerId = 0,
            turnNumber = 3,
            hasRolled = true,
            players = base.players.toMutableList().apply {
                set(0, p0)
                set(1, p1)
            },
            progressDecks = mapOf(
                ProgressCardDeck.SCIENCE to listOf(ProgressCardType.MEDICINE, ProgressCardType.PRINTER),
                ProgressCardDeck.POLITICS to listOf(ProgressCardType.WARLORD, ProgressCardType.CONSTITUTION),
                ProgressCardDeck.TRADE to listOf(ProgressCardType.RESOURCE_MONOPOLY)
            )
        )

        val vpBefore = ExpansionRulesEngine.calcTotalVP(
            pid = 0,
            includeSecret = false,
            players = vm.state.value.players,
            buildings = vm.state.value.buildings,
            longestRoadOwner = null,
            largestArmyOwner = null
        )

        // Draw Printer (VP card) off-turn while already holding 4 ordinary cards
        kotlinx.coroutines.runBlocking {
            vm.resolveEventDie(EventDieFace.SCIENCE_GATE, redDie = 2, rollerName = p1.name, rolledByLocal = false)
        }

        val afterPrinter = vm.state.value
        assertEquals(4, afterPrinter.players[0].ordinaryProgressCards.size)
        assertEquals(fourOrdinary, afterPrinter.players[0].progressCards)
        assertEquals(listOf(ProgressCardType.PRINTER), afterPrinter.players[0].revealedVpProgressCards)
        assertNull("VP card must never trigger overflow modal", afterPrinter.activeModal)
        assertTrue(afterPrinter.pendingProgressCardDiscards.isEmpty())

        val vpAfterPrinter = ExpansionRulesEngine.calcTotalVP(
            pid = 0,
            includeSecret = false,
            players = afterPrinter.players,
            buildings = afterPrinter.buildings,
            longestRoadOwner = null,
            largestArmyOwner = null
        )
        assertEquals(vpBefore + 1, vpAfterPrinter)

        // Verify opponents can see revealedVpProgressCards face up while secret hand stays masked
        val maskedForOpponent = com.example.network.LanProtocol.maskStateForRecipient(afterPrinter, recipientSeatId = 1)
        assertEquals(listOf(ProgressCardType.PRINTER), maskedForOpponent.players[0].revealedVpProgressCards)
        assertEquals(4, maskedForOpponent.players[0].progressCards.size)

        // Draw Constitution (second VP card) off-turn -> also revealed face up, +1 VP, no overflow
        kotlinx.coroutines.runBlocking {
            vm.resolveEventDie(EventDieFace.POLITICS_GATE, redDie = 2, rollerName = p1.name, rolledByLocal = false)
        }
        val afterConstitution = vm.state.value
        assertEquals(4, afterConstitution.players[0].ordinaryProgressCards.size)
        assertEquals(
            listOf(ProgressCardType.PRINTER, ProgressCardType.CONSTITUTION),
            afterConstitution.players[0].revealedVpProgressCards
        )
        assertNull(afterConstitution.activeModal)
    }

    @Test
    fun progressCardHandLimit_rule2_offTurnFifthOrdinaryCardPromptsImmediateSelectionAndReturnsToDeckBottom() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val stateFlow = mutableStateFlowOf(vm)
        val base = stateFlow.value

        val fourOrdinary = listOf(
            ProgressCardType.SMITH,       // Science
            ProgressCardType.IRRIGATION,  // Science
            ProgressCardType.MERCHANT,    // Trade
            ProgressCardType.SPY          // Politics
        )
        val p0 = base.players[0].copy(
            cityImprovements = mapOf(
                CityImprovementTrack.TRADE to 2,
                CityImprovementTrack.POLITICS to 0,
                CityImprovementTrack.SCIENCE to 0
            ),
            progressCards = fourOrdinary
        )
        val p1 = base.players[1].copy(
            cityImprovements = CityImprovementTrack.entries.associateWith { 0 }
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 1, // Another player's turn!
            viewingPlayerId = 0,
            turnNumber = 4,
            hasRolled = true,
            players = base.players.toMutableList().apply {
                set(0, p0)
                set(1, p1)
            },
            progressDecks = mapOf(
                ProgressCardDeck.TRADE to listOf(ProgressCardType.COMMERCIAL_HARBOR, ProgressCardType.RESOURCE_MONOPOLY),
                ProgressCardDeck.SCIENCE to listOf(ProgressCardType.CRANE, ProgressCardType.MEDICINE),
                ProgressCardDeck.POLITICS to listOf(ProgressCardType.WARLORD)
            )
        )

        kotlinx.coroutines.runBlocking {
            val drawJob = launch {
                vm.resolveEventDie(EventDieFace.TRADE_GATE, redDie = 2, rollerName = p1.name, rolledByLocal = false)
            }
            kotlinx.coroutines.yield()

            // Off-turn human now views all 5 cards and is immediately prompted to select 1 to return
            val prompting = vm.state.value
            assertEquals(5, prompting.players[0].ordinaryProgressCards.size)
            assertEquals(ProgressCardType.RESOURCE_MONOPOLY, prompting.players[0].progressCards.last())
            val modal = prompting.activeModal as? ActiveModal.ProgressCardOverflow
            assertNotNull("Expected immediate off-turn ProgressCardOverflow modal", modal)
            assertEquals(ProgressCardType.RESOURCE_MONOPOLY, modal?.newlyDrawnCard)
            assertFalse(modal?.isEndTurnCheck == true)

            // Cannot dismiss mandatory overflow modal
            vm.closeModal()
            assertTrue(vm.state.value.activeModal is ActiveModal.ProgressCardOverflow)

            // Select an existing Science card (index 0: SMITH) to return face down to the bottom of the Science deck
            vm.returnOverflowProgressCard(0)
            drawJob.join()

            val afterReturn = vm.state.value
            assertNull(afterReturn.activeModal)
            assertTrue(afterReturn.pendingProgressCardDiscards.isEmpty())
            assertEquals(4, afterReturn.players[0].ordinaryProgressCards.size)
            assertTrue(afterReturn.players[0].progressCards.contains(ProgressCardType.RESOURCE_MONOPOLY))
            assertFalse(afterReturn.players[0].progressCards.contains(ProgressCardType.SMITH))
            // Bottom of Science deck is index 0 (draws pop lastIndex)
            assertEquals(ProgressCardType.SMITH, afterReturn.progressDecks[ProgressCardDeck.SCIENCE]?.first())
            assertEquals(
                listOf(ProgressCardType.SMITH, ProgressCardType.CRANE, ProgressCardType.MEDICINE),
                afterReturn.progressDecks[ProgressCardDeck.SCIENCE]
            )
        }
    }

    @Test
    fun progressCardHandLimit_rule3_activeTurnAllowsFiveTemporarilyAndBlocksEndTurnUntilReturnedOrPlayed() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val stateFlow = mutableStateFlowOf(vm)
        val base = stateFlow.value

        val fourOrdinary = listOf(
            ProgressCardType.SMITH,       // Science
            ProgressCardType.IRRIGATION,  // Science
            ProgressCardType.MERCHANT,    // Trade
            ProgressCardType.SPY          // Politics
        )
        val p0 = base.players[0].copy(
            cityImprovements = mapOf(
                CityImprovementTrack.TRADE to 0,
                CityImprovementTrack.POLITICS to 0,
                CityImprovementTrack.SCIENCE to 2
            ),
            progressCards = fourOrdinary
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0, // Active player's own turn!
            viewingPlayerId = 0,
            turnNumber = 5,
            hasRolled = true,
            players = base.players.toMutableList().apply {
                set(0, p0)
                set(1, base.players[1].copy(cityImprovements = CityImprovementTrack.entries.associateWith { 0 }))
            },
            progressDecks = mapOf(
                ProgressCardDeck.SCIENCE to listOf(ProgressCardType.INVENTOR, ProgressCardType.MEDICINE),
                ProgressCardDeck.TRADE to listOf(ProgressCardType.COMMERCIAL_HARBOR),
                ProgressCardDeck.POLITICS to listOf(ProgressCardType.WARLORD)
            )
        )

        // Draw 5th ordinary card on own turn -> allowed to hold all 5 temporarily (no overflow modal yet)
        kotlinx.coroutines.runBlocking {
            vm.resolveEventDie(EventDieFace.SCIENCE_GATE, redDie = 2, rollerName = p0.name, rolledByLocal = true)
        }

        val holdingFive = vm.state.value
        assertEquals(5, holdingFive.players[0].ordinaryProgressCards.size)
        assertNull("Active player must NOT be forced to discard on draw", holdingFive.activeModal)
        assertTrue(holdingFive.progressCardReveal?.holdsOverLimitAfterDraw == true)

        // Attempting to end turn while still holding 5 ordinary cards blocks turn completion
        vm.endTurnAction()
        val blocked = vm.state.value
        assertEquals(0, blocked.currentPlayer)
        val endTurnModal = blocked.activeModal as? ActiveModal.ProgressCardOverflow
        assertNotNull("Expected end-turn ProgressCardOverflow block", endTurnModal)
        assertTrue(endTurnModal?.isEndTurnCheck == true)

        // Cannot bypass modal via closeModal()
        vm.closeModal()
        assertTrue(vm.state.value.activeModal is ActiveModal.ProgressCardOverflow)

        // Returning index 2 (MERCHANT) places it at index 0 (bottom) of Trade deck and completes the turn
        vm.returnOverflowProgressCard(2)
        val afterEndTurn = vm.state.value
        assertNull(afterEndTurn.activeModal)
        assertEquals(4, afterEndTurn.players[0].ordinaryProgressCards.size)
        assertEquals(ProgressCardType.MERCHANT, afterEndTurn.progressDecks[ProgressCardDeck.TRADE]?.first())
        assertEquals(1, afterEndTurn.currentPlayer)

        // Now verify playing 1 of 5 cards during own turn brings hand to 4 and allows endTurnAction() directly
        val vmPlay = GameViewModel()
        vmPlay.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vmPlay.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
        val sfPlay = mutableStateFlowOf(vmPlay)
        val basePlay = sfPlay.value
        sfPlay.value = basePlay.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            viewingPlayerId = 0,
            turnNumber = 5,
            hasRolled = true,
            busy = false,
            players = basePlay.players.toMutableList().apply {
                set(0, basePlay.players[0].copy(progressCards = fourOrdinary + ProgressCardType.MEDICINE))
            }
        )
        assertEquals(5, vmPlay.state.value.players[0].ordinaryProgressCards.size)
        vmPlay.playProgressCard(1) // Play IRRIGATION -> reduces hand to 4 ordinary cards
        assertEquals(4, vmPlay.state.value.players[0].ordinaryProgressCards.size)
        vmPlay.endTurnAction()
        assertNull(vmPlay.state.value.activeModal)
        assertEquals(1, vmPlay.state.value.currentPlayer)
    }

    @Test
    fun progressCardHandLimit_localSaveRoundTripsFaceUpVpAndPendingOverflow() {
        val tempDir = java.nio.file.Files.createTempDirectory("catan_prog_limit_save").toFile()
        try {
            val vm1 = GameViewModel()
            vm1.attachSaveStore(tempDir)
            vm1.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
            vm1.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))
            val sf1 = mutableStateFlowOf(vm1)
            val base = sf1.value
            val p0 = base.players[0].copy(
                progressCards = listOf(
                    ProgressCardType.SMITH,
                    ProgressCardType.IRRIGATION,
                    ProgressCardType.MERCHANT,
                    ProgressCardType.SPY,
                    ProgressCardType.MEDICINE
                ),
                revealedVpProgressCards = listOf(ProgressCardType.PRINTER)
            )
            sf1.value = base.copy(
                phase = GamePhase.PLAY,
                currentPlayer = 1,
                hasRolled = true,
                players = base.players.toMutableList().apply { set(0, p0) },
                pendingProgressCardDiscards = mapOf(0 to ProgressCardType.MEDICINE),
                activeModal = ActiveModal.ProgressCardOverflow(
                    newlyDrawnCard = ProgressCardType.MEDICINE,
                    isEndTurnCheck = false
                )
            )
            assertTrue(vm1.autoSaveNow())

            val vm2 = GameViewModel()
            vm2.attachSaveStore(tempDir)
            assertTrue(vm2.resumeAutoSave())
            val restored = vm2.state.value
            assertEquals(listOf(ProgressCardType.PRINTER), restored.players[0].revealedVpProgressCards)
            assertEquals(5, restored.players[0].ordinaryProgressCards.size)
            assertEquals(mapOf(0 to ProgressCardType.MEDICINE), restored.pendingProgressCardDiscards)
            assertEquals(
                ActiveModal.ProgressCardOverflow(newlyDrawnCard = ProgressCardType.MEDICINE, isEndTurnCheck = false),
                restored.activeModal
            )
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun localAiOverhaul_smartHoldProtectsMajorBuildBelowLimitAndSpendsAboveLimit() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC)
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.SETTLEMENT),
            15 to Building(owner = 1, type = BuildingType.SETTLEMENT)
        )
        // AI has 2 Grain, 2 Ore (1 Ore short of a City!), plus 1 Brick + 1 Lumber (could buy a low-impact Road).
        // Total cards = 6 (safely <= 7 hand limit).
        val aiUnderLimit = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 1,
                ResourceType.LUMBER to 1,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 2,
                ResourceType.ORE to 2
            )
        )
        val playersUnder = listOf(PlayerState(id = 0, name = "You", isHuman = true), aiUnderLimit)
        val snapUnder = AiTacticalContext.buildSnapshot(
            aiId = 1,
            vpTarget = 10,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            players = playersUnder,
            longestRoadOwner = null,
            largestArmyOwner = null
        )

        // Master AI should HOLD rather than wasting cards on a low-value road when 1 card from a City
        val masterDecision = AiTacticalContext.chooseBestBuildAction(
            ai = aiUnderLimit,
            difficulty = AiDifficulty.MASTER,
            snapshot = snapUnder,
            canCityImprovement = false,
            improvementClaimsMetropolis = false,
            improvementUnlocksLv3 = false,
            canKnightDefense = false,
            knightDefenseUrgent = false,
            canCityWall = false,
            freeCityWall = false,
            canCity = false,
            canSettlement = false,
            canShip = false,
            shipOpensNewTarget = false,
            canRoad = true,
            roadOpensExpansionOrAward = false,
            canDevCard = false,
            cityCost = com.example.model.BUILD_COST_CITY,
            hasValidCitySite = true,
            hasValidSettlementSite = false,
            largestArmyOwner = null
        )
        assertEquals(AiPlannedAction.HOLD, masterDecision)

        // Medium AI should NOT smart-hold — it spends immediately on the road
        val mediumDecision = AiTacticalContext.chooseBestBuildAction(
            ai = aiUnderLimit,
            difficulty = AiDifficulty.MEDIUM,
            snapshot = snapUnder,
            canCityImprovement = false,
            improvementClaimsMetropolis = false,
            improvementUnlocksLv3 = false,
            canKnightDefense = false,
            knightDefenseUrgent = false,
            canCityWall = false,
            freeCityWall = false,
            canCity = false,
            canSettlement = false,
            canShip = false,
            shipOpensNewTarget = false,
            canRoad = true,
            roadOpensExpansionOrAward = false,
            canDevCard = false,
            cityCost = com.example.model.BUILD_COST_CITY,
            hasValidCitySite = true,
            hasValidSettlementSite = false,
            largestArmyOwner = null
        )
        assertEquals(AiPlannedAction.ROAD, mediumDecision)

        // When over safe hand limit (8 cards > 7), even Master spends to dodge a 7-discard!
        val aiOverLimit = aiUnderLimit.copy(
            res = aiUnderLimit.res + (ResourceType.BRICK to 3)
        )
        val snapOver = AiTacticalContext.buildSnapshot(
            aiId = 1,
            vpTarget = 10,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            players = listOf(playersUnder[0], aiOverLimit),
            longestRoadOwner = null,
            largestArmyOwner = null
        )
        val masterOverDecision = AiTacticalContext.chooseBestBuildAction(
            ai = aiOverLimit,
            difficulty = AiDifficulty.MASTER,
            snapshot = snapOver,
            canCityImprovement = false,
            improvementClaimsMetropolis = false,
            improvementUnlocksLv3 = false,
            canKnightDefense = false,
            knightDefenseUrgent = false,
            canCityWall = false,
            freeCityWall = false,
            canCity = false,
            canSettlement = false,
            canShip = false,
            shipOpensNewTarget = false,
            canRoad = true,
            roadOpensExpansionOrAward = false,
            canDevCard = false,
            cityCost = com.example.model.BUILD_COST_CITY,
            hasValidCitySite = true,
            hasValidSettlementSite = false,
            largestArmyOwner = null
        )
        assertEquals(AiPlannedAction.ROAD, masterOverDecision)
    }

    @Test
    fun localAiOverhaul_expansionVpEmbargoDetectsMetropolisAndMerchantLeader() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        val human = PlayerState(
            id = 0,
            name = "You",
            isHuman = true,
            res = mapOf(
                ResourceType.BRICK to 2,
                ResourceType.LUMBER to 2,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            )
        )
        val ai = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 0,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 3,
                ResourceType.GRAIN to 1,
                ResourceType.ORE to 1
            )
        )
        // Human has 3 cities (6 VP) + 2 Metropolises (+4 VP) + Merchant (+1 VP) = 11 visible VP on a 13 VP C&K match!
        // Without expansion VP awareness, human would look like only 6 VP; with unified VP, Master embargoes.
        val buildings = mapOf(
            0 to Building(owner = 0, type = BuildingType.CITY),
            2 to Building(owner = 0, type = BuildingType.CITY),
            4 to Building(owner = 0, type = BuildingType.CITY),
            20 to Building(owner = 1, type = BuildingType.CITY)
        )
        val metropolises = mapOf(
            CityImprovementTrack.TRADE to MetropolisClaim(CityImprovementTrack.TRADE, ownerId = 0, vertexId = 0),
            CityImprovementTrack.SCIENCE to MetropolisClaim(CityImprovementTrack.SCIENCE, ownerId = 0, vertexId = 2)
        )
        val merchant = MerchantPiece(ownerId = 0, hexId = 0)

        val masterRound = RivalPersonaAiEngine.negotiateTableTradeWithAllAi(
            playerGives = mapOf(ResourceType.BRICK to 1),
            playerRequests = mapOf(ResourceType.WOOL to 1),
            vpTarget = 13,
            players = listOf(human, ai),
            buildings = buildings,
            longestRoadOwner = null,
            largestArmyOwner = null,
            difficulty = AiDifficulty.MASTER,
            board = board,
            metropolises = metropolises,
            merchant = merchant
        )
        assertEquals(RivalTradeDecision.REJECT, masterRound.responses.first().decision)
    }

    @Test
    fun localAiOverhaul_activeKnightChasesRobberWhenSafeAndDisplacesWeakerEnemy() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        val targetHex = board.hexes.first { it.isVisibleLand && (com.example.model.PIPS[it.number] ?: 0) >= 4 }
        val aiCityV = targetHex.vertices[0]
        val knightV = targetHex.vertices[2]
        val buildings = mapOf(aiCityV to Building(owner = 1, type = BuildingType.CITY))
        val knights = mapOf(knightV to KnightPiece(owner = 1, strength = 2, isActive = true, builtTurn = 1, actedTurn = 1))

        // 1. Safe Barbarian position (3) -> AI chases Robber off its producing hex
        val safeChase = ExpansionAiEngine.chooseKnightRobberChaseVertex(
            aiId = 1,
            robberHex = targetHex.id,
            turnNumber = 4,
            difficulty = AiDifficulty.HARD,
            barbarianPosition = 3,
            board = board,
            buildings = buildings,
            knights = knights,
            metropolises = emptyMap()
        )
        assertEquals(knightV, safeChase)

        // 2. Imminent Barbarian raid (position 6) and this knight is the only defense -> refuses to deactivate!
        val unsafeChase = ExpansionAiEngine.chooseKnightRobberChaseVertex(
            aiId = 1,
            robberHex = targetHex.id,
            turnNumber = 4,
            difficulty = AiDifficulty.HARD,
            barbarianPosition = 6,
            board = board,
            buildings = buildings,
            knights = knights,
            metropolises = emptyMap()
        )
        assertNull(unsafeChase)

        // 3. Active Strong Knight (strength 2) connected by AI's road to a weaker enemy Basic Knight (strength 1) -> displaces!
        val edge = board.vertices[knightV].edges.first()
        val adjV = if (board.edges[edge].v1 == knightV) board.edges[edge].v2 else board.edges[edge].v1
        val moveKnights = mapOf(
            knightV to KnightPiece(owner = 1, strength = 2, isActive = true, builtTurn = 1, actedTurn = 1),
            adjV to KnightPiece(owner = 0, strength = 1, isActive = false, builtTurn = 1, actedTurn = 1)
        )
        val moveAction = ExpansionAiEngine.chooseKnightMoveAction(
            aiId = 1,
            robberHex = board.desertHexId,
            turnNumber = 4,
            difficulty = AiDifficulty.HARD,
            barbarianPosition = 2,
            board = board,
            buildings = buildings,
            roads = mapOf(edge to 1),
            knights = moveKnights,
            players = listOf(
                PlayerState(id = 0, name = "You", isHuman = true),
                PlayerState(id = 1, name = "Freya", isHuman = false)
            ),
            longestRoadOwner = null,
            largestArmyOwner = null,
            metropolises = emptyMap(),
            merchant = null
        )
        assertEquals(knightV to adjV, moveAction)
    }

    @Test
    fun localAiOverhaul_alchemistOptimizerAvoidsSevenWhenOverLimitAndPicksBestRoll() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        val hexEight = board.hexes.first { it.number == 8 }
        val aiCityV = hexEight.vertices.first()
        val buildings = mapOf(aiCityV to Building(owner = 1, type = BuildingType.CITY))
        val ai = PlayerState(
            id = 1,
            name = "Freya",
            isHuman = false,
            res = mapOf(
                ResourceType.BRICK to 3,
                ResourceType.LUMBER to 3,
                ResourceType.WOOL to 2,
                ResourceType.GRAIN to 1,
                ResourceType.ORE to 1
            ), // 10 cards (> 7 safe limit!)
            cityImprovements = mapOf(CityImprovementTrack.SCIENCE to 2)
        )
        val human = PlayerState(id = 0, name = "You", isHuman = true)

        val chosen = ExpansionAiEngine.chooseAlchemistDice(
            aiId = 1,
            difficulty = AiDifficulty.MASTER,
            robberHex = board.desertHexId,
            vpTarget = 13,
            board = board,
            buildings = buildings,
            cityWalls = emptySet(),
            players = listOf(human, ai),
            longestRoadOwner = null,
            largestArmyOwner = null,
            metropolises = emptyMap(),
            merchant = null
        )
        assertNotNull(chosen)
        val (d1, d2) = chosen!!
        assertTrue("Alchemist must not roll 7 when AI is over safe hand limit", d1 + d2 != 7)
        assertTrue("Expected Alchemist to trigger one of AI's producing city hexes", d1 + d2 in board.vertices[aiCityV].hexes.mapNotNull { board.hexes[it].number })
        // With Science Lv 2, red die d2 <= 3 triggers a Science Progress Card draw
        assertTrue("Expected red die d2 <= 3 to maximize Progress Card draw chance, got d2=$d2", d2 <= 3)
    }

    @Test
    fun localAiOverhaul_progressCardImpactRankingAndBoardAwareReturn() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        val cityV = board.hexes.first { it.isVisibleLand }.vertices.first()
        val buildings = mapOf(cityV to Building(owner = 1, type = BuildingType.CITY))
        val players = listOf(
            PlayerState(id = 0, name = "You", isHuman = true),
            PlayerState(
                id = 1,
                name = "Freya",
                isHuman = false,
                progressCards = listOf(
                    ProgressCardType.ENGINEER,       // Dead card because cityV is ALREADY walled!
                    ProgressCardType.DIPLOMAT,
                    ProgressCardType.MERCHANT,       // Grants +1 VP immediately!
                    ProgressCardType.RESOURCE_MONOPOLY,
                    ProgressCardType.BISHOP
                )
            )
        )

        // 1. Impact ranking should pick MERCHANT (+1 VP) over weaker cards in hand
        val played = ExpansionAiEngine.chooseProgressCardToPlay(
            ai = players[1],
            difficulty = AiDifficulty.MASTER,
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            ships = emptyMap(),
            knights = emptyMap(),
            cityWalls = setOf(cityV),
            players = players,
            metropolises = emptyMap(),
            merchant = null,
            longestRoadOwner = null,
            largestArmyOwner = null
        )
        assertEquals(ProgressCardType.MERCHANT, played)

        // 2. Board-aware 4-card hand-limit return should discard dead ENGINEER (idx 0) since all cities are already walled
        val returnIdx = ExpansionAiEngine.chooseProgressCardToReturn(
            ai = players[1],
            board = board,
            buildings = buildings,
            roads = emptyMap(),
            ships = emptyMap(),
            knights = emptyMap(),
            cityWalls = setOf(cityV),
            players = players,
            metropolises = emptyMap(),
            merchant = null
        )
        assertEquals(0, returnIdx)
        assertEquals(ProgressCardType.ENGINEER, players[1].progressCards[returnIdx])
    }

    @Test
    fun localAiOverhaul_ckRound2SetupPrioritizesCommodityProducingCitySpot() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        // Pick two interior vertices with identical or comparable pips, comparing a vertex touching
        // multiple commodity hexes (Forest/Pasture/Mountains) vs one touching only Hills/Fields/Desert.
        val validVerts = board.vertices.map { it.id }
        val commodityHeavyV = validVerts.maxByOrNull { vid ->
            board.vertices[vid].hexes.count { board.hexes[it].terrain.commodity != null } * 10 +
                board.vertices[vid].hexes.sumOf { com.example.model.PIPS[board.hexes[it].number] ?: 0 }
        }!!
        val nonCommodityV = validVerts.first { vid ->
            board.vertices[vid].hexes.none { board.hexes[it].terrain.commodity != null }
        }

        val picked = AiStrategyEngine.chooseSettlementVertex(
            aiId = 1,
            validVertices = listOf(nonCommodityV, commodityHeavyV),
            isSetup = true,
            difficulty = AiDifficulty.MASTER,
            board = board,
            buildings = emptyMap(),
            roads = emptyMap(),
            isRound2 = true,
            isCitiesAndKnights = true,
            rng = Random(7)
        )
        assertEquals(commodityHeavyV, picked)
    }

    @Test
    fun ckCommodityMaritimeRates_respectDefaultGenericPortAndTradeLv3WithoutResourcePortOrMerchantDiscounts() {
        val board = BoardGenerator.generateBoard(BoardMode.CLASSIC.toConfig(), ExpansionMode.CITIES_AND_KNIGHTS)
        val p0Base = PlayerState(id = 0, name = "You", isHuman = true)

        // 1. Default rate with no harbors and Trade Lv 0 -> 4:1
        assertEquals(4, ExpansionRulesEngine.getCommodityTradeRate(0, p0Base, board, emptyMap()))

        // 2. Specialized 2:1 resource port (e.g. LUMBER) + Merchant on Forest MUST NOT discount commodities (still 4:1)
        val woodHarbor = board.harbors.first { it.type == com.example.model.HarborType.LUMBER }
        val woodEdge = board.edges[woodHarbor.edgeId]
        val buildingsWithWoodPort = mapOf(woodEdge.v1 to Building(owner = 0, type = BuildingType.SETTLEMENT))
        val forestHex = board.hexes.first { it.terrain == TerrainType.FOREST }
        val merchantOnForest = com.example.model.MerchantPiece(hexId = forestHex.id, ownerId = 0)
        // Verify resource gets 2:1, while commodities stay at 4:1
        assertEquals(2, ExpansionRulesEngine.getEffectiveResourceTradeRate(0, ResourceType.LUMBER, board, buildingsWithWoodPort, merchantOnForest))
        assertEquals(4, ExpansionRulesEngine.getCommodityTradeRate(0, p0Base, board, buildingsWithWoodPort))

        // 3. Generic 3:1 port -> 3:1 for commodities
        val genericHarbor = board.harbors.first { it.type == com.example.model.HarborType.ANY }
        val genericEdge = board.edges[genericHarbor.edgeId]
        val buildingsWithGenericPort = mapOf(genericEdge.v1 to Building(owner = 0, type = BuildingType.CITY))
        assertEquals(3, ExpansionRulesEngine.getCommodityTradeRate(0, p0Base, board, buildingsWithGenericPort))

        // 4. Trade City Improvement Lv 3+ -> 2:1 for all commodities even without a generic port
        val p0TradeLv3 = p0Base.copy(cityImprovements = mapOf(CityImprovementTrack.TRADE to 3))
        assertEquals(2, ExpansionRulesEngine.getCommodityTradeRate(0, p0TradeLv3, board, emptyMap()))
        // Also 2:1 takes precedence over generic 3:1 port
        assertEquals(2, ExpansionRulesEngine.getCommodityTradeRate(0, p0TradeLv3, board, buildingsWithGenericPort))
    }

    @Test
    fun ckMaritimeBankTrade_supportsAllCommodityAndResourceCombinationsWithMultiBatch() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value
        val p0 = base.players[0].copy(
            res = mapOf(
                ResourceType.BRICK to 4,
                ResourceType.LUMBER to 0,
                ResourceType.WOOL to 0,
                ResourceType.GRAIN to 0,
                ResourceType.ORE to 0
            ),
            commodities = mapOf(
                CommodityType.PAPER to 4,
                CommodityType.CLOTH to 4,
                CommodityType.COIN to 0
            ),
            cityImprovements = mapOf(CityImprovementTrack.TRADE to 3) // 2:1 commodity rate
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            hasRolled = true,
            players = base.players.toMutableList().apply { set(0, p0) }
        )

        // 1. Resource -> Commodity (4 Brick -> 1 Coin)
        vm.executeMaritimeBankTrade(giveRes = ResourceType.BRICK, getComm = CommodityType.COIN, batches = 1)
        assertEquals(0, vm.state.value.players[0].res[ResourceType.BRICK])
        assertEquals(1, vm.state.value.players[0].commodities[CommodityType.COIN])

        // 2. Commodity -> Commodity multi-batch at Trade Lv3 2:1 (4 Paper -> 2 Coin)
        vm.executeMaritimeBankTrade(giveComm = CommodityType.PAPER, getComm = CommodityType.COIN, batches = 2)
        assertEquals(0, vm.state.value.players[0].commodities[CommodityType.PAPER])
        assertEquals(3, vm.state.value.players[0].commodities[CommodityType.COIN])

        // 3. Commodity -> Resource at Trade Lv3 2:1 (2 Cloth -> 1 Ore)
        vm.executeMaritimeBankTrade(giveComm = CommodityType.CLOTH, getRes = ResourceType.ORE, batches = 1)
        assertEquals(2, vm.state.value.players[0].commodities[CommodityType.CLOTH])
        assertEquals(1, vm.state.value.players[0].res[ResourceType.ORE])

        // 4. Reject same commodity -> same commodity
        vm.executeMaritimeBankTrade(giveComm = CommodityType.CLOTH, getComm = CommodityType.CLOTH, batches = 1)
        assertEquals(2, vm.state.value.players[0].commodities[CommodityType.CLOTH])
    }

    @Test
    fun ckPlayerToPlayerTrade_supportsMixedResourceAndCommoditySwapAndLocalSaveRoundTrip() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value
        val p0 = base.players[0].copy(
            isHuman = true,
            res = mapOf(ResourceType.LUMBER to 2),
            commodities = mapOf(CommodityType.PAPER to 1, CommodityType.CLOTH to 0, CommodityType.COIN to 0)
        )
        val p1 = base.players[1].copy(
            isHuman = true,
            res = mapOf(ResourceType.ORE to 1),
            commodities = mapOf(CommodityType.PAPER to 0, CommodityType.CLOTH to 0, CommodityType.COIN to 2)
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            viewingPlayerId = 0,
            handoffCurtain = null,
            hasRolled = true,
            players = base.players.toMutableList().apply {
                set(0, p0)
                set(1, p1)
            }
        )

        // Propose mixed bundle: P0 offers 1 Lumber + 1 Paper for 1 Ore + 1 Coin
        vm.proposeHumanTrade(
            giveMap = mapOf(ResourceType.LUMBER to 1),
            wantMap = mapOf(ResourceType.ORE to 1),
            targetPlayerIds = listOf(1),
            giveCommMap = mapOf(CommodityType.PAPER to 1),
            wantCommMap = mapOf(CommodityType.COIN to 1)
        )
        val activeOffer = vm.state.value.activeHumanTradeOffer
        assertNotNull(activeOffer)
        assertEquals(mapOf(CommodityType.PAPER to 1), activeOffer!!.giveComm)
        assertEquals(mapOf(CommodityType.COIN to 1), activeOffer.wantComm)

        // Verify LocalSaveStore round-trip preserves giveComm/wantComm
        val tmpDir = kotlin.io.path.createTempDirectory("catan_comm_trade_test").toFile()
        try {
            val store = com.example.data.LocalSaveStore(tmpDir)
            val savedSummary = store.save(com.example.data.LocalSaveStore.SLOT_AUTOSAVE, "Auto-Save", true, vm.state.value)
            assertNotNull(savedSummary)
            val loaded = store.load(com.example.data.LocalSaveStore.SLOT_AUTOSAVE)
            assertNotNull(loaded)
            assertEquals(mapOf(CommodityType.PAPER to 1), loaded!!.activeHumanTradeOffer?.giveComm)
            assertEquals(mapOf(CommodityType.COIN to 1), loaded.activeHumanTradeOffer?.wantComm)
        } finally {
            tmpDir.deleteRecursively()
        }

        // P1 marks Willing on the shared table board, then P0 (proposer) selects P1 to seal the swap
        vm.respondToHumanTrade(accept = true, explicitResponderId = 1)
        assertEquals(
            com.example.model.HumanTradeDecision.WILLING,
            vm.state.value.activeHumanTradeOffer?.responses?.get(1)
        )
        vm.selectTableTradePartner(partnerId = 1)

        val after = vm.state.value
        assertNull(after.activeHumanTradeOffer)
        assertEquals(1, after.players[0].res[ResourceType.LUMBER])
        assertEquals(1, after.players[0].res[ResourceType.ORE])
        assertEquals(0, after.players[0].commodities[CommodityType.PAPER])
        assertEquals(1, after.players[0].commodities[CommodityType.COIN])

        assertEquals(1, after.players[1].res[ResourceType.LUMBER])
        assertEquals(0, after.players[1].res[ResourceType.ORE])
        assertEquals(1, after.players[1].commodities[CommodityType.PAPER])
        assertEquals(1, after.players[1].commodities[CommodityType.COIN])
    }

    @Test
    fun wholeTableTrade_includesAiBotsAlongsideHumansAndProposerChoosesPartner() {
        val vm = GameViewModel()
        vm.setPlayerCount(4)
        vm.setPlayMode(PlayMode.PASS_AND_PLAY)
        // Seat 0 = Human Alice, Seat 1 = Human Bob, Seats 2 & 3 = AI bots
        if (!vm.state.value.seatConfigs[0].isHuman) vm.toggleSeatHuman(0)
        if (!vm.state.value.seatConfigs[1].isHuman) vm.toggleSeatHuman(1)
        if (vm.state.value.seatConfigs[2].isHuman) vm.toggleSeatHuman(2)
        if (vm.state.value.seatConfigs[3].isHuman) vm.toggleSeatHuman(3)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val sField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = sField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        stateFlow.value = stateFlow.value.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            viewingPlayerId = 0,
            hasRolled = true,
            handoffCurtain = null,
            activeModal = null,
            players = stateFlow.value.players.map { p ->
                when (p.id) {
                    0 -> p.copy(res = mapOf(ResourceType.LUMBER to 3, ResourceType.BRICK to 0, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    1 -> p.copy(res = mapOf(ResourceType.LUMBER to 0, ResourceType.BRICK to 0, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    2 -> p.copy(res = mapOf(ResourceType.LUMBER to 0, ResourceType.BRICK to 3, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    3 -> p.copy(res = mapOf(ResourceType.LUMBER to 0, ResourceType.BRICK to 2, ResourceType.WOOL to 0, ResourceType.GRAIN to 0, ResourceType.ORE to 0))
                    else -> p
                }
            }
        )

        // Even if caller passes a subset target list, whole table (seat 1 human + seats 2, 3 AI) receives the offer
        vm.proposeHumanTrade(
            giveMap = mapOf(ResourceType.LUMBER to 2),
            wantMap = mapOf(ResourceType.BRICK to 1),
            targetPlayerIds = listOf(1)
        )
        val offer = vm.state.value.activeHumanTradeOffer
        assertNotNull(offer)
        assertEquals(listOf(1, 2, 3), offer!!.targetPlayerIds)
        assertEquals(com.example.model.HumanTradeDecision.PENDING, offer.responses[1])
        assertTrue("AI seats must be evaluated immediately alongside humans", offer.aiProposals.containsKey(2))
        assertTrue("AI seats must be evaluated immediately alongside humans", offer.aiProposals.containsKey(3))

        // Deferred affordability check: Bob holds 0 Brick, tapping Willing stays PENDING with feedback
        vm.respondToHumanTrade(accept = true, explicitResponderId = 1)
        assertEquals(
            com.example.model.HumanTradeDecision.PENDING,
            vm.state.value.activeHumanTradeOffer?.responses?.get(1)
        )
        assertTrue(vm.state.value.tradeFeedbackMsg.contains("does not hold"))

        // If an AI marked WILLING, Alice (proposer) can choose that AI partner directly
        val willingAi = vm.state.value.activeHumanTradeOffer?.responses?.entries
            ?.firstOrNull { (id, dec) -> id >= 2 && dec.isWilling }?.key
        if (willingAi != null) {
            vm.selectTableTradePartner(willingAi)
            assertNull(vm.state.value.activeHumanTradeOffer)
            assertEquals(1, vm.state.value.players[0].res[ResourceType.BRICK])
            assertEquals(1, vm.state.value.players[0].res[ResourceType.LUMBER])
        }
    }

    @Test
    fun ckProgressCardPlay_returnsPlayedOrdinaryCardToBottomOfMatchingDeck() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value
        val initialScienceDeck = listOf(ProgressCardType.MINING, ProgressCardType.MEDICINE)
        val p0 = base.players[0].copy(progressCards = listOf(ProgressCardType.CRANE))
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            hasRolled = true,
            players = base.players.toMutableList().apply { set(0, p0) },
            progressDecks = base.progressDecks + (ProgressCardDeck.SCIENCE to initialScienceDeck)
        )

        vm.playProgressCard(0)

        val updatedDeck = vm.state.value.progressDecks[ProgressCardDeck.SCIENCE]!!
        assertEquals(3, updatedDeck.size)
        // Bottom of deck is index 0 (top draw is lastIndex)
        assertEquals(ProgressCardType.CRANE, updatedDeck.first())
        assertEquals(ProgressCardType.MEDICINE, updatedDeck.last())
        assertTrue(vm.state.value.craneDiscountActive)
    }

    @Test
    fun ckBarbarianTieRewardDeckPicker_drawsFromChosenDeckAndShowsReveal() {
        val vm = GameViewModel()
        vm.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS)
        vm.startNewMatch(usePreviewBoard = true, turnOrderOverride = listOf(0, 1, 2, 3))

        val stateField = GameViewModel::class.java.getDeclaredField("_state").apply { isAccessible = true }
        @Suppress("UNCHECKED_CAST")
        val stateFlow = stateField.get(vm) as kotlinx.coroutines.flow.MutableStateFlow<com.example.viewmodel.AppUiState>
        val base = stateFlow.value
        val picker = ActiveModal.BarbarianRewardDeckPicker(
            knightStrength = 4,
            barbarianStrength = 3,
            tiedDefenderNames = "You & Rival"
        )
        stateFlow.value = base.copy(
            phase = GamePhase.PLAY,
            currentPlayer = 0,
            hasRolled = true,
            pendingBarbarianDeckPicks = mapOf(0 to picker),
            activeModal = picker,
            progressDecks = base.progressDecks + (ProgressCardDeck.TRADE to listOf(ProgressCardType.MERCHANT))
        )

        vm.confirmBarbarianRewardDeck(ProgressCardDeck.TRADE)

        val after = vm.state.value
        assertTrue(after.pendingBarbarianDeckPicks.isEmpty())
        assertNull(after.activeModal)
        assertTrue(after.players[0].progressCards.contains(ProgressCardType.MERCHANT))
        assertEquals(ProgressCardType.MERCHANT, after.progressCardReveal?.card)
        assertEquals("BARBARIAN DEFENSE REWARD", after.progressCardReveal?.customHeaderLabel)
    }

    @Test
    fun matchLayoutProfile_adaptsAcrossModesAndOrientations() {
        val basePortrait = com.example.ui.screens.computeMatchLayoutProfile(
            availableWidth = androidx.compose.ui.unit.Dp(412f),
            availableHeight = androidx.compose.ui.unit.Dp(860f),
            expansionMode = ExpansionMode.BASE,
            playerCount = 4,
            isLan = false,
            boardAspectRatio = 1.08f
        )
        val combinedPortrait = com.example.ui.screens.computeMatchLayoutProfile(
            availableWidth = androidx.compose.ui.unit.Dp(412f),
            availableHeight = androidx.compose.ui.unit.Dp(720f),
            expansionMode = ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS,
            playerCount = 6,
            isLan = true,
            boardAspectRatio = 1.45f
        )
        assertEquals(com.example.ui.screens.MatchDensityTier.SPACIOUS, basePortrait.densityTier)
        assertTrue(basePortrait.useTwoRowPortraitActions)
        assertEquals(1, basePortrait.portraitPlayerGridRows)
        assertTrue(basePortrait.actionButtonHeight > combinedPortrait.actionButtonHeight)
        assertTrue(basePortrait.resourceCardMinHeight > combinedPortrait.resourceCardMinHeight)

        assertEquals(com.example.ui.screens.MatchDensityTier.COMPACT, combinedPortrait.densityTier)
        assertFalse(combinedPortrait.useTwoRowPortraitActions)
        assertEquals(2, combinedPortrait.portraitPlayerGridRows)

        val baseLandscape = com.example.ui.screens.computeMatchLayoutProfile(
            availableWidth = androidx.compose.ui.unit.Dp(860f),
            availableHeight = androidx.compose.ui.unit.Dp(412f),
            expansionMode = ExpansionMode.BASE,
            playerCount = 4,
            isLan = false,
            boardAspectRatio = 1.08f
        )
        val seaLandscape = com.example.ui.screens.computeMatchLayoutProfile(
            availableWidth = androidx.compose.ui.unit.Dp(860f),
            availableHeight = androidx.compose.ui.unit.Dp(412f),
            expansionMode = ExpansionMode.SEAFARERS,
            playerCount = 4,
            isLan = false,
            boardAspectRatio = 1.45f
        )
        val ckLandscape = com.example.ui.screens.computeMatchLayoutProfile(
            availableWidth = androidx.compose.ui.unit.Dp(860f),
            availableHeight = androidx.compose.ui.unit.Dp(412f),
            expansionMode = ExpansionMode.CITIES_AND_KNIGHTS,
            playerCount = 4,
            isLan = false,
            boardAspectRatio = 1.08f
        )
        assertTrue(baseLandscape.isLandscape)
        assertEquals(com.example.ui.screens.MatchDensityTier.SPACIOUS, baseLandscape.densityTier)
        assertTrue(baseLandscape.landscapeRailDistributeVertically)
        // Wide Seafarers without C&K trims side rails compared to C&K to give the center map more room
        val seaRailTotal = seaLandscape.landscapeLeftRailWidth + seaLandscape.landscapeRightRailWidth
        val ckRailTotal = ckLandscape.landscapeLeftRailWidth + ckLandscape.landscapeRightRailWidth
        assertTrue(seaRailTotal < ckRailTotal)
    }

    @Test
    fun boardViewportFillAndPanClamp_respectActualBoardEdges() {
        // Wide Seafarers board (1000 x 650) inside a tall Portrait canvas (400 x 520)
        val canvas = androidx.compose.ui.geometry.Size(400f, 520f)
        val fillScale = com.example.ui.screens.computeFillViewportScale(
            canvasSize = canvas,
            boardWUnits = 1000f,
            boardHUnits = 650f
        )
        assertTrue("Wide board in portrait should offer meaningful Fill scale", fillScale in 1.5f..1.85f)

        // At Fill zoom, board overflows horizontally but fits vertically: vertical pan must stay 0, horizontal pan allowed
        val clamped = com.example.ui.screens.clampBoardPanOffset(
            panOffset = androidx.compose.ui.geometry.Offset(900f, 300f),
            canvasSize = canvas,
            boardWUnits = 1000f,
            boardHUnits = 650f,
            zoomScale = fillScale
        )
        assertTrue("Horizontal pan should be non-zero when zoomed beyond width", clamped.x > 0f && clamped.x < 900f)
        assertEquals("Vertical pan stays centered when board height <= canvas height", 0f, clamped.y, 0.01f)
    }
}





