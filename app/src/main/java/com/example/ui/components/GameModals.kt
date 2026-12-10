package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.SoundSynthesizer
import com.example.data.LocalSaveStore
import com.example.domain.CatanRulesEngine
import com.example.domain.ExpansionRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiTableTradeBroadcast
import com.example.model.AncientGlyph
import com.example.model.BUILD_COST_DEV
import com.example.model.CityImprovementTrack
import com.example.model.CommodityType
import com.example.model.DevCardType
import com.example.model.GamePhase
import com.example.model.HarborType
import com.example.model.HumanTradeOffer
import com.example.model.PlayMode
import com.example.model.PlayerState
import com.example.model.RIVAL_PERSONAS
import com.example.model.ResourceType
import com.example.model.paletteFor
import com.example.model.RivalTradeDecision
import com.example.model.RivalTradeProposal
import com.example.model.RivalTradeStatus
import com.example.model.SaveSlotSummary
import com.example.ui.haptics.TactilePulse
import com.example.ui.haptics.rememberAncientHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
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
import com.example.ui.theme.Emerald500
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.Rose600
import com.example.ui.theme.Rose700
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.ui.theme.Violet500
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

private val Rose200 = Color(0xFFFECDD3)

@Composable
fun GameModalHost(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val modal = state.activeModal ?: return
    val canDismiss = modal !is ActiveModal.DiscardSeven &&
            modal !is ActiveModal.StealPicker &&
            modal !is ActiveModal.YearOfPlenty &&
            modal !is ActiveModal.Monopoly &&
            modal !is ActiveModal.GoldPicker &&
            modal !is ActiveModal.BarbarianPillage &&
            modal !is ActiveModal.BarbarianRewardDeckPicker &&
            modal !is ActiveModal.ProgressCardOverflow &&
            modal !is ActiveModal.AlchemistDice &&
            modal !is ActiveModal.TradeMonopoly &&
            modal !is ActiveModal.ResourceMonopoly &&
            modal !is ActiveModal.SpyPicker &&
            modal !is ActiveModal.MasterMerchantPicker &&
            modal !is ActiveModal.CommercialHarborPicker &&
            modal !is ActiveModal.HumanTradeResponse &&
            modal !is ActiveModal.TableTradeBoard &&
            modal !is ActiveModal.FishStealPicker &&
            modal !is ActiveModal.FishFreeRoadOrShipPicker &&
            modal !is ActiveModal.FishProgressDeckPicker

    val headerGlyph = when (modal) {
        is ActiveModal.Trade -> AncientGlyph.BALANCE_SCALES
        is ActiveModal.AiTableTradeOffer -> RIVAL_PERSONAS[modal.broadcast.proposerId]?.crestGlyph ?: AncientGlyph.PLAYER_TRADE
        is ActiveModal.HumanTradeResponse -> AncientGlyph.PLAYER_TRADE
        is ActiveModal.TableTradeBoard -> AncientGlyph.PLAYER_TRADE
        is ActiveModal.DevCards -> AncientGlyph.SCROLL
        is ActiveModal.YearOfPlenty -> AncientGlyph.WHEAT_PLENTY
        is ActiveModal.Monopoly -> AncientGlyph.CROWN
        is ActiveModal.DiscardSeven -> AncientGlyph.ROBBER
        is ActiveModal.StealPicker -> AncientGlyph.ROBBER
        is ActiveModal.Details -> AncientGlyph.ALMANAC
        is ActiveModal.VictoryPoints -> AncientGlyph.TROPHY
        is ActiveModal.Rules -> AncientGlyph.ALMANAC
        is ActiveModal.Log -> AncientGlyph.SCROLL
        is ActiveModal.Menu -> AncientGlyph.MENU
        is ActiveModal.SaveLoad -> AncientGlyph.SCROLL
        is ActiveModal.Victory -> AncientGlyph.TROPHY
        is ActiveModal.GoldPicker -> AncientGlyph.GOLD_COIN
        is ActiveModal.CityImprovements -> AncientGlyph.METROPOLIS
        is ActiveModal.KnightActions -> AncientGlyph.HELMET
        is ActiveModal.ProgressCards -> AncientGlyph.SCROLL
        is ActiveModal.ProgressCardOverflow -> AncientGlyph.SCROLL
        is ActiveModal.AlchemistDice -> AncientGlyph.DICE
        is ActiveModal.TradeMonopoly -> AncientGlyph.GOLD_COIN
        is ActiveModal.ResourceMonopoly -> AncientGlyph.WHEAT_PLENTY
        is ActiveModal.BarbarianPillage -> AncientGlyph.BARBARIAN
        is ActiveModal.BarbarianRewardDeckPicker -> AncientGlyph.SHIELD
        is ActiveModal.BarbarianReport -> if (modal.defended) AncientGlyph.SHIELD else AncientGlyph.BARBARIAN
        is ActiveModal.SpyPicker -> AncientGlyph.SCROLL
        is ActiveModal.MasterMerchantPicker -> AncientGlyph.BALANCE_SCALES
        is ActiveModal.CommercialHarborPicker -> AncientGlyph.HARBOR_PORT
        is ActiveModal.FishMarket -> AncientGlyph.FISH
        is ActiveModal.FishStealPicker -> AncientGlyph.FISH
        is ActiveModal.FishFreeRoadOrShipPicker -> AncientGlyph.FISH
        is ActiveModal.FishProgressDeckPicker -> AncientGlyph.FISH
        is ActiveModal.CareerStats -> AncientGlyph.TROPHY
    }

    val title = when (modal) {
        is ActiveModal.Trade -> "Maritime & Table Trade"
        is ActiveModal.AiTableTradeOffer -> "${modal.broadcast.proposerName}'s Open-Table Trade Offer"
        is ActiveModal.HumanTradeResponse -> {
            val proposerName = state.players.getOrNull(modal.offer.proposerId)?.name ?: "Player ${modal.offer.proposerId + 1}"
            "$proposerName's Table Offer"
        }
        is ActiveModal.TableTradeBoard -> {
            val proposerName = state.players.getOrNull(modal.offer.proposerId)?.name ?: "Player ${modal.offer.proposerId + 1}"
            "Table Trade — $proposerName"
        }
        is ActiveModal.DevCards -> "Development Cards"
        is ActiveModal.YearOfPlenty -> "Year of Plenty — Pick 2 Resources"
        is ActiveModal.Monopoly -> "Monopoly — Choose a Resource"
        is ActiveModal.DiscardSeven -> "7 Rolled — Discard ${modal.mustDiscard} Cards"
        is ActiveModal.StealPicker -> "Steal a Resource"
        is ActiveModal.Details -> "Settler Almanac & Building Costs"
        is ActiveModal.VictoryPoints -> "Victory Points Summary"
        is ActiveModal.Rules -> "How to Play Catan"
        is ActiveModal.Log -> "Activity Log"
        is ActiveModal.Menu -> "Game Menu"
        is ActiveModal.SaveLoad -> "Local Saves & Auto-Save"
        is ActiveModal.Victory -> {
            val w = state.players.getOrNull(modal.winnerId)
            if (w?.id == state.localSeatId) "Victory!" else "${w?.name ?: "Player"} Wins!"
        }
        is ActiveModal.GoldPicker -> modal.reason
        is ActiveModal.CityImprovements -> "City Improvements & Metropolises"
        is ActiveModal.KnightActions -> "Knights Command"
        is ActiveModal.ProgressCards -> "Progress Cards"
        is ActiveModal.ProgressCardOverflow -> "Progress Card Limit (4 Max)"
        is ActiveModal.AlchemistDice -> "Alchemist — Set Dice"
        is ActiveModal.TradeMonopoly -> "Trade Monopoly"
        is ActiveModal.ResourceMonopoly -> "Resource Monopoly"
        is ActiveModal.BarbarianPillage -> "Barbarian Raid — Choose City"
        is ActiveModal.BarbarianRewardDeckPicker -> "Barbarian Defense Reward"
        is ActiveModal.BarbarianReport -> modal.title
        is ActiveModal.SpyPicker -> "Spy — Steal Progress Card"
        is ActiveModal.MasterMerchantPicker -> "Master Merchant"
        is ActiveModal.CommercialHarborPicker -> "Commercial Harbor"
        is ActiveModal.FishMarket -> "Fish Market & Old Boot"
        is ActiveModal.FishStealPicker -> "Fish Market — Steal a Card"
        is ActiveModal.FishFreeRoadOrShipPicker -> "Fish Market — Free Road or Ship"
        is ActiveModal.FishProgressDeckPicker -> "Fish Market — Choose Progress Deck"
        is ActiveModal.CareerStats -> "Local Career Stats"
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianMatteDeep.copy(alpha = 0.84f))
            .clickable(enabled = canDismiss) { viewModel.closeModal() }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 580.dp
        val modalMaxWidth = if (isLandscape) {
            (maxWidth * 0.90f).coerceIn(460.dp, 680.dp)
        } else {
            440.dp
        }
        val modalMaxHeight = if (isLandscape) {
            (maxHeight - 8.dp).coerceAtLeast(240.dp)
        } else {
            600.dp
        }
        Surface(
            modifier = Modifier
                .widthIn(max = modalMaxWidth)
                .fillMaxWidth()
                .heightIn(max = modalMaxHeight)
                .clickable(enabled = false) {},
            shape = AncientShapes.Modal,
            color = ObsidianMattePanel,
            border = BorderStroke(1.2.dp, BronzeHairlineBright),
            shadowElevation = 24.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Chamfered Obsidian Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianMatteDeep)
                        .padding(
                            horizontal = if (isLandscape) 14.dp else 16.dp,
                            vertical = if (isLandscape) 8.dp else 12.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = headerGlyph,
                            tint = BronzeGoldTrim,
                            size = if (isLandscape) 15.dp else 17.dp
                        )
                        Text(
                            text = title,
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = if (isLandscape) 14.sp else 15.sp,
                            color = BronzeGoldTrim
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.turnTimer.active && state.playMode != PlayMode.SOLO) {
                            ModalHeaderTimerPill(timer = state.turnTimer)
                        }
                        if (canDismiss) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(AncientShapes.Small)
                                    .background(ObsidianMatteRaised)
                                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                    .clickable { viewModel.closeModal() }
                                    .testTag("modal_close_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.CLOSE,
                                    tint = Slate200,
                                    size = 14.dp,
                                    contentDescription = "Close dialog"
                                )
                            }
                        }
                    }
                }
                if (state.turnTimer.active && state.playMode != PlayMode.SOLO) {
                    val barColor = when {
                        state.turnTimer.paused -> Slate400
                        state.turnTimer.isUrgent -> Rose400
                        state.turnTimer.isWarning -> Amber400
                        else -> BronzeGoldTrim
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(ObsidianMatteRaised)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(state.turnTimer.progress)
                                .height(2.dp)
                                .background(barColor)
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(BronzeHairlineDim)
                    )
                }

                // Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(if (isLandscape) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 12.dp)
                ) {
                    when (modal) {
                        is ActiveModal.Trade -> TradeModalContent(state, modal.preselectedGive, viewModel, isLandscape)
                        is ActiveModal.AiTableTradeOffer -> AiTableTradeOfferModalContent(state, modal.broadcast, modal.startInCounterMode, viewModel)
                        is ActiveModal.HumanTradeResponse -> HumanTradeResponseModalContent(state, modal.offer, modal.responderId, viewModel, isLandscape)
                        is ActiveModal.TableTradeBoard -> TableTradeBoardModalContent(state, modal.offer, viewModel, isLandscape)
                        is ActiveModal.DevCards -> DevCardsModalContent(state, viewModel)
                        is ActiveModal.YearOfPlenty -> YearOfPlentyModalContent(modal.picks, viewModel)
                        is ActiveModal.Monopoly -> MonopolyModalContent(viewModel)
                        is ActiveModal.DiscardSeven -> DiscardSevenModalContent(state, modal.mustDiscard, viewModel)
                        is ActiveModal.StealPicker -> StealPickerModalContent(state, modal.targets, viewModel)
                        is ActiveModal.Details -> DetailsModalContent(state)
                        is ActiveModal.VictoryPoints -> VictoryPointsModalContent(state)
                        is ActiveModal.Rules -> RulesModalContent()
                        is ActiveModal.Log -> LogModalContent(state)
                        is ActiveModal.Menu -> MenuModalContent(state, viewModel)
                        is ActiveModal.SaveLoad -> SaveLoadModalContent(state, viewModel)
                        is ActiveModal.Victory -> VictoryModalContent(state, modal.winnerId, viewModel)
                        is ActiveModal.GoldPicker -> GoldPickerModalContent(modal.remainingPicks, modal.reason, viewModel)
                        is ActiveModal.CityImprovements -> CityImprovementFlipchartModalContent(state, modal.initialTrack, viewModel)
                        is ActiveModal.KnightActions -> KnightActionsModalContent(state, modal.focusedVertexId, viewModel)
                        is ActiveModal.ProgressCards -> ProgressCardsModalContent(state, viewModel)
                        is ActiveModal.ProgressCardOverflow -> ProgressCardOverflowModalContent(
                            state = state,
                            newlyDrawnCard = modal.newlyDrawnCard,
                            isEndTurnCheck = modal.isEndTurnCheck,
                            viewModel = viewModel
                        )
                        is ActiveModal.AlchemistDice -> AlchemistDiceModalContent(viewModel)
                        is ActiveModal.TradeMonopoly -> TradeMonopolyModalContent(viewModel)
                        is ActiveModal.ResourceMonopoly -> ResourceMonopolyModalContent(viewModel)
                        is ActiveModal.BarbarianPillage -> BarbarianPillageModalContent(state, modal.cityVertices, viewModel)
                        is ActiveModal.BarbarianRewardDeckPicker -> BarbarianRewardDeckPickerModalContent(
                            state = state,
                            knightStrength = modal.knightStrength,
                            barbarianStrength = modal.barbarianStrength,
                            tiedDefenderNames = modal.tiedDefenderNames,
                            viewModel = viewModel
                        )
                        is ActiveModal.BarbarianReport -> BarbarianReportModalContent(modal.summary, modal.defended, viewModel)
                        is ActiveModal.SpyPicker -> SpyPickerModalContent(state, modal.targetPlayerIds, viewModel)
                        is ActiveModal.MasterMerchantPicker -> MasterMerchantPickerModalContent(state, modal.targetPlayerIds, viewModel)
                        is ActiveModal.CommercialHarborPicker -> CommercialHarborPickerModalContent(state, modal.targetPlayerIds, viewModel)
                        is ActiveModal.FishMarket -> FishMarketModalContent(state, viewModel)
                        is ActiveModal.FishStealPicker -> FishStealPickerModalContent(state, modal.targets, viewModel)
                        is ActiveModal.FishFreeRoadOrShipPicker -> FishFreeRoadOrShipModalContent(viewModel)
                        is ActiveModal.FishProgressDeckPicker -> FishProgressDeckModalContent(state, viewModel)
                        is ActiveModal.CareerStats -> CareerStatsModalContent(state, viewModel)
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeModalContent(
    state: AppUiState,
    preselectedGive: ResourceType?,
    viewModel: GameViewModel,
    isLandscape: Boolean = false
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val haptics = rememberAncientHaptics()
    val stoneTap = {
        SoundSynthesizer.sfxStoneButtonClick()
        haptics.perform(TactilePulse.STONE_TAP)
    }

    val otherHumans = remember(state.players, localPid) {
        state.players.filter { it.isHuman && it.id != localPid }
    }
    val otherAis = remember(state.players, localPid) {
        state.players.filter { !it.isHuman && it.id != localPid }
    }

    val isCk = state.board.expansionMode.hasCitiesAndKnights
    var giveRes by remember(preselectedGive) { mutableStateOf<ResourceType?>(preselectedGive) }
    var giveComm by remember { mutableStateOf<CommodityType?>(null) }
    var getRes by remember { mutableStateOf<ResourceType?>(null) }
    var getComm by remember { mutableStateOf<CommodityType?>(null) }
    var bankBatches by remember(giveRes, giveComm, p.res, p.commodities) { mutableStateOf(1) }

    val startOnBank = preselectedGive != null &&
        (p.res[preselectedGive] ?: 0) >= ExpansionRulesEngine.getEffectiveResourceTradeRate(localPid, preselectedGive, state.board, state.buildings, state.merchant)
    // 0 = Bank/Harbors, 1 = Offer to Table (unified whole-table broadcast to all humans & AI bots)
    val defaultTab = if (startOnBank) 0 else 1
    var activeTab by remember { mutableStateOf(defaultTab) }
    val isBankTab = activeTab == 0
    val isMultiplayerTable = otherHumans.isNotEmpty()

    // Do not auto-fill any resource or commodity amounts when opening Trade
    val aiGiveAmounts = remember {
        mutableStateMapOf<ResourceType, Int>().apply {
            ResourceType.entries.forEach { put(it, 0) }
        }
    }
    val aiGetAmounts = remember {
        mutableStateMapOf<ResourceType, Int>().apply {
            ResourceType.entries.forEach { put(it, 0) }
        }
    }
    val aiGiveCommAmounts = remember {
        mutableStateMapOf<CommodityType, Int>().apply {
            CommodityType.entries.forEach { put(it, 0) }
        }
    }
    val aiGetCommAmounts = remember {
        mutableStateMapOf<CommodityType, Int>().apply {
            CommodityType.entries.forEach { put(it, 0) }
        }
    }
    var counterTargetRivalId by remember { mutableStateOf<Int?>(null) }
    val counterTargetRival = counterTargetRivalId?.let { id ->
        state.players.firstOrNull { it.id == id && !it.isHuman }
    }

    ResourceType.entries.forEach { r ->
        val owned = p.res[r] ?: 0
        if ((aiGiveAmounts[r] ?: 0) > owned) {
            aiGiveAmounts[r] = owned
        }
    }
    CommodityType.entries.forEach { c ->
        val owned = p.commodities[c] ?: 0
        if ((aiGiveCommAmounts[c] ?: 0) > owned) {
            aiGiveCommAmounts[c] = owned
        }
    }

    val selectedGive = giveRes
    val selectedComm = giveComm
    val selectedGet = getRes
    val selectedGetComm = getComm
    val rate = selectedGive?.let {
        ExpansionRulesEngine.getEffectiveResourceTradeRate(localPid, it, state.board, state.buildings, state.merchant)
    }
    val commRate = ExpansionRulesEngine.getCommodityTradeRate(localPid, p, state.board, state.buildings)
    val commRateSource = when {
        (p.cityImprovements[CityImprovementTrack.TRADE] ?: 0) >= 3 -> "Trade Lv 3+ (2:1)"
        commRate == 3 -> "3:1 Port"
        else -> "Bank 4:1"
    }
    val activeBankRate = when {
        selectedGive != null -> rate
        selectedComm != null -> commRate
        else -> null
    }
    val activeGiveOwned = when {
        selectedGive != null -> p.res[selectedGive] ?: 0
        selectedComm != null -> p.commodities[selectedComm] ?: 0
        else -> 0
    }
    val maxBankBatches = if (activeBankRate != null && activeBankRate > 0) {
        (activeGiveOwned / activeBankRate).coerceAtLeast(1)
    } else 1
    val clampedBatches = bankBatches.coerceIn(1, maxBankBatches)
    val hasDistinctBankPair = (selectedGive != null || selectedComm != null) &&
        (selectedGet != null || selectedGetComm != null) &&
        !(selectedGive != null && selectedGive == selectedGet) &&
        !(selectedComm != null && selectedComm == selectedGetComm)
    val canBankTrade = hasDistinctBankPair &&
        activeBankRate != null &&
        activeGiveOwned >= activeBankRate * clampedBatches

    val totalAiGive = aiGiveAmounts.values.sum() + (if (isCk) aiGiveCommAmounts.values.sum() else 0)
    val totalAiGet = aiGetAmounts.values.sum() + (if (isCk) aiGetCommAmounts.values.sum() else 0)
    val canAiTrade = totalAiGive > 0 && totalAiGet > 0 &&
            ResourceType.entries.all { r -> (aiGiveAmounts[r] ?: 0) <= (p.res[r] ?: 0) } &&
            ResourceType.entries.none { r -> (aiGiveAmounts[r] ?: 0) > 0 && (aiGetAmounts[r] ?: 0) > 0 } &&
            (!isCk || (
                CommodityType.entries.all { c -> (aiGiveCommAmounts[c] ?: 0) <= (p.commodities[c] ?: 0) } &&
                CommodityType.entries.none { c -> (aiGiveCommAmounts[c] ?: 0) > 0 && (aiGetCommAmounts[c] ?: 0) > 0 }
            ))
    val canTableTrade = canAiTrade

    // Unified Two-Tab Header: Bank / Harbors + Offer to Table (Whole Table)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        TradeTabSlab(
            glyph = AncientGlyph.BANK_TRADE,
            text = "Bank / Harbors",
            selected = isBankTab,
            onClick = {
                if (activeTab != 0) stoneTap()
                activeTab = 0
            },
            modifier = Modifier
                .weight(1f)
                .testTag("trade_tab_bank")
        )
        TradeTabSlab(
            glyph = if (isMultiplayerTable) AncientGlyph.PLAYER_TRADE else AncientGlyph.CROWN,
            text = "Offer to Table",
            selected = !isBankTab,
            onClick = {
                if (activeTab != 1) stoneTap()
                activeTab = 1
            },
            modifier = Modifier
                .weight(1f)
                .testTag("trade_tab_table")
        )
    }

    if (isBankTab) {
        val bankGiveSection: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (rate != null) "GIVE RESOURCE ($rate:1 RATE)" else "GIVE RESOURCE",
                    color = Slate400,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
                ) {
                    ResourceType.entries.forEach { r ->
                        val selected = giveRes == r && giveComm == null
                        val rRate = ExpansionRulesEngine.getEffectiveResourceTradeRate(localPid, r, state.board, state.buildings, state.merchant)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (selected) ObsidianMatteSelected else ObsidianMatteRaised)
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) BronzeHairlineBright else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .clickable {
                                    stoneTap()
                                    giveComm = null
                                    giveRes = if (selected) null else r
                                    bankBatches = 1
                                }
                                .testTag("bank_give_${r.name.lowercase()}")
                                .padding(vertical = if (isLandscape) 6.dp else 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ResourceEmblem(resource = r, size = if (isLandscape) 19.dp else 22.dp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${p.res[r] ?: 0}",
                                color = Slate100,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "$rRate:1",
                                color = Amber300,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (isCk) {
                    Text(
                        text = "OR GIVE COMMODITY ($commRate:1 • $commRateSource)",
                        color = Slate400,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CommodityType.entries.forEach { c ->
                            val selected = giveComm == c
                            val owned = p.commodities[c] ?: 0
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isLandscape) 50.dp else 56.dp)
                                    .clip(AncientShapes.Button)
                                    .background(if (selected) ObsidianMatteSelected else ObsidianMatteRaised)
                                    .border(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) c.accentColor else BronzeHairlineDim,
                                        shape = AncientShapes.Button
                                    )
                                    .clickable {
                                        stoneTap()
                                        giveRes = null
                                        giveComm = if (selected) null else c
                                        if (getComm == c) getComm = null
                                        bankBatches = 1
                                    }
                                    .testTag("bank_give_comm_${c.name.lowercase()}")
                                    .padding(vertical = if (isLandscape) 5.dp else 7.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CommodityEmblem(commodity = c, size = if (isLandscape) 18.dp else 20.dp)
                                Text(
                                    text = c.displayName,
                                    color = c.accentColor,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "$owned ($commRate:1)",
                                    color = if (owned >= commRate) Slate100 else Slate400,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        val bankReceiveSection: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "RECEIVE RESOURCE",
                    color = Slate400,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.8.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
                ) {
                    ResourceType.entries.forEach { r ->
                        val selected = getRes == r && getComm == null
                        val blockedSame = giveRes == r
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (selected) Color(0xFF13261E) else ObsidianMatteRaised)
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) Emerald400 else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .alpha(if (blockedSame) 0.45f else 1f)
                                .clickable(enabled = !blockedSame) {
                                    stoneTap()
                                    getComm = null
                                    getRes = if (selected) null else r
                                }
                                .testTag("bank_get_${r.name.lowercase()}")
                                .padding(vertical = if (isLandscape) 6.dp else 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ResourceEmblem(resource = r, size = if (isLandscape) 19.dp else 22.dp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = r.shortCode,
                                color = Slate100,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                if (isCk) {
                    Text(
                        text = "OR RECEIVE COMMODITY",
                        color = Slate400,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CommodityType.entries.forEach { c ->
                            val selected = getComm == c
                            val blockedSame = giveComm == c
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = if (isLandscape) 50.dp else 52.dp)
                                    .clip(AncientShapes.Button)
                                    .background(if (selected) Color(0xFF13261E) else ObsidianMatteRaised)
                                    .border(
                                        width = if (selected) 1.4.dp else 1.dp,
                                        color = if (selected) Emerald400 else BronzeHairlineDim,
                                        shape = AncientShapes.Button
                                    )
                                    .alpha(if (blockedSame) 0.45f else 1f)
                                    .clickable(enabled = !blockedSame) {
                                        stoneTap()
                                        getRes = null
                                        getComm = if (selected) null else c
                                    }
                                    .testTag("bank_get_comm_${c.name.lowercase()}")
                                    .padding(vertical = if (isLandscape) 5.dp else 7.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                CommodityEmblem(commodity = c, size = if (isLandscape) 18.dp else 20.dp)
                                Text(
                                    text = c.displayName,
                                    color = if (selected) Emerald400 else c.accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) { bankGiveSection() }
                Box(modifier = Modifier.weight(1f)) { bankReceiveSection() }
            }
        } else {
            bankGiveSection()
            bankReceiveSection()
        }

        if (hasDistinctBankPair && activeBankRate != null && maxBankBatches > 1) {
            val giveShort = selectedGive?.shortCode ?: selectedComm?.displayName ?: ""
            val getShort = selectedGet?.shortCode ?: selectedGetComm?.displayName ?: ""
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteDeep)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Batches: ${clampedBatches}x (${activeBankRate * clampedBatches} $giveShort → $clampedBatches $getShort)",
                    color = Slate200,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteRaised)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Micro)
                            .clickable {
                                if (bankBatches > 1) {
                                    stoneTap()
                                    bankBatches--
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 12.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(AncientShapes.Micro)
                            .background(Amber400)
                            .border(1.dp, BronzeGoldTrim, AncientShapes.Micro)
                            .clickable {
                                if (bankBatches < maxBankBatches) {
                                    stoneTap()
                                    bankBatches++
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 12.dp)
                    }
                }
            }
        }
    } else {
        // UNIFIED WHOLE-TABLE ROSTER HEADER (ALL HUMANS & AI BOTS HEAR EVERY OFFER)
        val tableOpponents = remember(state.players, localPid) {
            state.players.filter { it.id != localPid }
        }
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = if (isMultiplayerTable && otherAis.isNotEmpty()) {
                    "WHOLE-TABLE OFFER (ALL HUMANS & AI BOTS RESPOND; YOU PICK)"
                } else if (isMultiplayerTable) {
                    "WHOLE-TABLE OFFER (ALL PLAYERS RESPOND; YOU PICK)"
                } else {
                    "OPEN-TABLE BROADCAST (ALL AI RIVALS HEAR EVERY OFFER)"
                },
                color = Amber300,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.6.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tableOpponents.forEach { opp ->
                    val pal = state.players.paletteFor(opp.id)
                    val persona = if (!opp.isHuman) RIVAL_PERSONAS[opp.id] else null
                    val isCounterTarget = !isMultiplayerTable && counterTargetRivalId == opp.id
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AncientShapes.Small)
                            .background(if (isCounterTarget) ObsidianMatteSelected else ObsidianMatteDeep)
                            .border(
                                width = if (isCounterTarget) 1.3.dp else 1.dp,
                                color = if (isCounterTarget) Amber300 else pal.color.copy(alpha = 0.65f),
                                shape = AncientShapes.Small
                            )
                            .padding(vertical = 5.dp, horizontal = 5.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (opp.isHuman) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(pal.color)
                                        .border(0.8.dp, pal.outline, CircleShape)
                                )
                            } else {
                                AncientGlyphIcon(
                                    glyph = persona?.crestGlyph ?: AncientGlyph.CROWN,
                                    tint = pal.light,
                                    size = 11.dp
                                )
                            }
                            Text(
                                text = opp.name,
                                color = pal.light,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = if (opp.isHuman) {
                                "Human • ${opp.totalCards} cards"
                            } else if (isMultiplayerTable) {
                                "AI • ${opp.totalCards} cards"
                            } else if (persona != null) {
                                "${opp.totalCards} • ${persona.preferredResources.joinToString("/") { it.shortCode }}"
                            } else {
                                "AI • ${opp.totalCards}"
                            },
                            color = Slate400,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        if (counterTargetRival != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteSelected)
                    .border(1.1.dp, Amber300, AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COUNTER-OFFERING ${counterTargetRival.name.uppercase()}",
                    color = Amber300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = "Cancel",
                    color = Slate200,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep)
                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                        .clickable {
                            stoneTap()
                            counterTargetRivalId = null
                        }
                        .testTag("cancel_counter_target_button")
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }

        val offerSection: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOU OFFER ($totalAiGive CARD${if (totalAiGive == 1) "" else "S"})",
                        color = Amber300,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "Clear Offer",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .clickable {
                                stoneTap()
                                ResourceType.entries.forEach { aiGiveAmounts[it] = 0 }
                                CommodityType.entries.forEach { aiGiveCommAmounts[it] = 0 }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 5.dp)
                ) {
                    ResourceType.entries.forEach { r ->
                        val owned = p.res[r] ?: 0
                        val offered = aiGiveAmounts[r] ?: 0
                        val active = offered > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                                .border(
                                    width = if (active) 1.4.dp else 1.dp,
                                    color = if (active) BronzeHairlineBright else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .clickable(enabled = owned > 0) {
                                    stoneTap()
                                    val next = if (offered < owned) offered + 1 else 0
                                    aiGiveAmounts[r] = next
                                    if (next > 0) aiGetAmounts[r] = 0
                                }
                                .padding(vertical = if (isLandscape) 5.dp else 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ResourceEmblem(resource = r, size = if (isLandscape) 18.dp else 21.dp)
                            Text(
                                text = r.shortCode,
                                color = Slate300,
                                fontSize = if (isLandscape) 8.sp else 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$offered/$owned",
                                color = if (active) Amber200 else Slate100,
                                fontSize = if (isLandscape) 10.sp else 11.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isLandscape) 20.dp else 22.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep)
                                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                        .clickable(enabled = offered > 0) {
                                            stoneTap()
                                            aiGiveAmounts[r] = (offered - 1).coerceAtLeast(0)
                                        }
                                        .testTag("ai_give_minus_${r.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(if (isLandscape) 20.dp else 22.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(if (offered < owned) Amber400 else ObsidianMatteDeep)
                                        .border(
                                            0.8.dp,
                                            if (offered < owned) BronzeGoldTrim else BronzeHairlineDim,
                                            AncientShapes.Micro
                                        )
                                        .clickable(enabled = offered < owned) {
                                            stoneTap()
                                            aiGiveAmounts[r] = offered + 1
                                            aiGetAmounts[r] = 0
                                        }
                                        .testTag("ai_give_plus_${r.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(
                                        AncientGlyph.PLUS,
                                        tint = if (offered < owned) Slate950 else Slate400,
                                        size = 9.dp
                                    )
                                }
                            }
                        }
                    }
                }

                if (isCk) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
                    ) {
                        CommodityType.entries.forEach { c ->
                            val owned = p.commodities[c] ?: 0
                            val offered = aiGiveCommAmounts[c] ?: 0
                            val active = offered > 0
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(AncientShapes.Button)
                                    .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                                    .border(
                                        width = if (active) 1.4.dp else 1.dp,
                                        color = if (active) c.accentColor else BronzeHairlineDim,
                                        shape = AncientShapes.Button
                                    )
                                    .clickable(enabled = owned > 0) {
                                        stoneTap()
                                        val next = if (offered < owned) offered + 1 else 0
                                        aiGiveCommAmounts[c] = next
                                        if (next > 0) aiGetCommAmounts[c] = 0
                                    }
                                    .padding(vertical = if (isLandscape) 5.dp else 6.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CommodityEmblem(commodity = c, size = if (isLandscape) 17.dp else 20.dp)
                                Text(
                                    text = c.displayName,
                                    color = c.accentColor,
                                    fontSize = if (isLandscape) 8.5.sp else 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "$offered/$owned",
                                    color = if (active) Amber200 else Slate100,
                                    fontSize = if (isLandscape) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLandscape) 20.dp else 22.dp)
                                            .clip(AncientShapes.Micro)
                                            .background(ObsidianMatteDeep)
                                            .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                            .clickable(enabled = offered > 0) {
                                                stoneTap()
                                                aiGiveCommAmounts[c] = (offered - 1).coerceAtLeast(0)
                                            }
                                            .testTag("ai_give_comm_minus_${c.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLandscape) 20.dp else 22.dp)
                                            .clip(AncientShapes.Micro)
                                            .background(if (offered < owned) Amber400 else ObsidianMatteDeep)
                                            .border(
                                                0.8.dp,
                                                if (offered < owned) BronzeGoldTrim else BronzeHairlineDim,
                                                AncientShapes.Micro
                                            )
                                            .clickable(enabled = offered < owned) {
                                                stoneTap()
                                                aiGiveCommAmounts[c] = offered + 1
                                                aiGetCommAmounts[c] = 0
                                            }
                                            .testTag("ai_give_comm_plus_${c.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AncientGlyphIcon(
                                            AncientGlyph.PLUS,
                                            tint = if (offered < owned) Slate950 else Slate400,
                                            size = 9.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        val requestSection: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOU REQUEST ($totalAiGet CARD${if (totalAiGet == 1) "" else "S"})",
                        color = Emerald400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.7.sp
                    )
                    Text(
                        text = "Clear Request",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .clickable {
                                stoneTap()
                                ResourceType.entries.forEach { aiGetAmounts[it] = 0 }
                                CommodityType.entries.forEach { aiGetCommAmounts[it] = 0 }
                            }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 3.dp else 5.dp)
                ) {
                    ResourceType.entries.forEach { r ->
                        val requested = aiGetAmounts[r] ?: 0
                        val active = requested > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (active) Color(0xFF13261E) else ObsidianMatteRaised)
                                .border(
                                    width = if (active) 1.4.dp else 1.dp,
                                    color = if (active) Emerald400 else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .clickable {
                                    stoneTap()
                                    val next = (requested + 1).coerceAtMost(9)
                                    aiGetAmounts[r] = next
                                    if (next > 0) aiGiveAmounts[r] = 0
                                }
                                .padding(vertical = if (isLandscape) 5.dp else 6.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            ResourceEmblem(resource = r, size = if (isLandscape) 18.dp else 21.dp)
                            Text(
                                text = r.shortCode,
                                color = Slate300,
                                fontSize = if (isLandscape) 8.sp else 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$requested",
                                color = if (active) Emerald400 else Slate100,
                                fontSize = if (isLandscape) 10.sp else 11.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isLandscape) 20.dp else 22.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep)
                                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                        .clickable(enabled = requested > 0) {
                                            stoneTap()
                                            aiGetAmounts[r] = (requested - 1).coerceAtLeast(0)
                                        }
                                        .testTag("ai_get_minus_${r.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(if (isLandscape) 20.dp else 22.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(Emerald500)
                                        .border(0.8.dp, Emerald400, AncientShapes.Micro)
                                        .clickable {
                                            stoneTap()
                                            aiGetAmounts[r] = (requested + 1).coerceAtMost(9)
                                            aiGiveAmounts[r] = 0
                                        }
                                        .testTag("ai_get_plus_${r.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 9.dp)
                                }
                            }
                        }
                    }
                }
                if (isCk) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 4.dp else 6.dp)
                    ) {
                        CommodityType.entries.forEach { c ->
                            val requested = aiGetCommAmounts[c] ?: 0
                            val active = requested > 0
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(AncientShapes.Button)
                                    .background(if (active) Color(0xFF13261E) else ObsidianMatteRaised)
                                    .border(
                                        width = if (active) 1.4.dp else 1.dp,
                                        color = if (active) Emerald400 else BronzeHairlineDim,
                                        shape = AncientShapes.Button
                                    )
                                    .clickable {
                                        stoneTap()
                                        val next = (requested + 1).coerceAtMost(9)
                                        aiGetCommAmounts[c] = next
                                        if (next > 0) aiGiveCommAmounts[c] = 0
                                    }
                                    .padding(vertical = if (isLandscape) 5.dp else 6.dp, horizontal = 3.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CommodityEmblem(commodity = c, size = if (isLandscape) 17.dp else 20.dp)
                                Text(
                                    text = c.displayName,
                                    color = c.accentColor,
                                    fontSize = if (isLandscape) 8.5.sp else 9.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Text(
                                    text = "$requested",
                                    color = if (active) Emerald400 else Slate100,
                                    fontSize = if (isLandscape) 10.sp else 11.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLandscape) 20.dp else 22.dp)
                                            .clip(AncientShapes.Micro)
                                            .background(ObsidianMatteDeep)
                                            .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                            .clickable(enabled = requested > 0) {
                                                stoneTap()
                                                aiGetCommAmounts[c] = (requested - 1).coerceAtLeast(0)
                                            }
                                            .testTag("ai_get_comm_minus_${c.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(if (isLandscape) 20.dp else 22.dp)
                                            .clip(AncientShapes.Micro)
                                            .background(Emerald500)
                                            .border(0.8.dp, Emerald400, AncientShapes.Micro)
                                            .clickable {
                                                stoneTap()
                                                aiGetCommAmounts[c] = (requested + 1).coerceAtMost(9)
                                                aiGiveCommAmounts[c] = 0
                                            }
                                            .testTag("ai_get_comm_plus_${c.name.lowercase()}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 9.dp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (isLandscape) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Box(modifier = Modifier.weight(1f)) { offerSection() }
                Box(modifier = Modifier.weight(1f)) { requestSection() }
            }
        } else {
            offerSection()
            requestSection()
        }
    }

    if (state.tradeFeedbackMsg.isNotEmpty()) {
        Text(
            text = state.tradeFeedbackMsg,
            color = Amber300,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }

    val giveBundleText = CatanRulesEngine.formatTradeBundle(aiGiveAmounts, if (isCk) aiGiveCommAmounts else emptyMap())
    val getBundleText = CatanRulesEngine.formatTradeBundle(aiGetAmounts, if (isCk) aiGetCommAmounts else emptyMap())

    // Simultaneous Solo AI Table Responses (multiplayer uses the shared TableTradeBoard modal on broadcast)
    if (!isBankTab && !isMultiplayerTable) {
        when (val tradeStatus = state.rivalTradeStatus) {
            is RivalTradeStatus.Idle -> {}
            is RivalTradeStatus.Evaluating -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Panel)
                        .background(ObsidianMatteDeep)
                        .border(1.dp, BronzeGoldTrim, AncientShapes.Panel)
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .testTag("rival_trade_evaluating_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.BALANCE_SCALES,
                        tint = Amber300,
                        size = 15.dp
                    )
                    Text(
                        text = "Evaluating table offer...",
                        color = Amber200,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            is RivalTradeStatus.TableEvaluated -> {
                val round = tradeStatus.round
                Text(
                    text = "TABLE RESPONSES (${round.responses.size} RIVALS)",
                    color = Amber300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    round.responses.forEach { prop ->
                        RivalTableResponseSlab(
                            proposal = prop,
                            players = state.players,
                            isCountering = counterTargetRivalId == prop.rivalId,
                            onAcceptProposal = { viewModel.acceptRivalTradeProposal(prop) },
                            onCounterRival = {
                                stoneTap()
                                counterTargetRivalId = prop.rivalId
                                val hasAnyGive = prop.playerGives.isNotEmpty() || prop.playerGivesComm.isNotEmpty()
                                val hasAnyGet = prop.playerReceives.isNotEmpty() || prop.playerReceivesComm.isNotEmpty()
                                if (prop.decision == RivalTradeDecision.COUNTER && hasAnyGive && hasAnyGet) {
                                    ResourceType.entries.forEach { r ->
                                        val owned = p.res[r] ?: 0
                                        aiGiveAmounts[r] = (prop.playerGives[r] ?: 0).coerceAtMost(owned)
                                        aiGetAmounts[r] = prop.playerReceives[r] ?: 0
                                    }
                                    CommodityType.entries.forEach { c ->
                                        val owned = p.commodities[c] ?: 0
                                        aiGiveCommAmounts[c] = (prop.playerGivesComm[c] ?: 0).coerceAtMost(owned)
                                        aiGetCommAmounts[c] = prop.playerReceivesComm[c] ?: 0
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    val submitEnabled = if (isBankTab) canBankTrade else canTableTrade
    Button(
        onClick = {
            if (isBankTab) {
                viewModel.executeMaritimeBankTrade(
                    giveRes = selectedGive,
                    giveComm = selectedComm,
                    getRes = selectedGet,
                    getComm = selectedGetComm,
                    batches = clampedBatches
                )
            } else if (isMultiplayerTable) {
                viewModel.proposeHumanTrade(
                    giveMap = aiGiveAmounts.toMap(),
                    wantMap = aiGetAmounts.toMap(),
                    targetPlayerIds = emptyList(),
                    giveCommMap = if (isCk) aiGiveCommAmounts.toMap() else emptyMap(),
                    wantCommMap = if (isCk) aiGetCommAmounts.toMap() else emptyMap()
                )
            } else if (counterTargetRival != null) {
                viewModel.sendCounterOfferToRival(
                    rivalId = counterTargetRival.id,
                    giveMap = aiGiveAmounts.toMap(),
                    getMap = aiGetAmounts.toMap(),
                    giveCommMap = if (isCk) aiGiveCommAmounts.toMap() else emptyMap(),
                    getCommMap = if (isCk) aiGetCommAmounts.toMap() else emptyMap()
                )
            } else {
                viewModel.executeAiTrade(
                    giveMap = aiGiveAmounts.toMap(),
                    getMap = aiGetAmounts.toMap(),
                    giveCommMap = if (isCk) aiGiveCommAmounts.toMap() else emptyMap(),
                    getCommMap = if (isCk) aiGetCommAmounts.toMap() else emptyMap()
                )
            }
        },
        enabled = submitEnabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("trade_submit_button"),
        shape = AncientShapes.Button,
        border = BorderStroke(
            width = 1.dp,
            color = if (submitEnabled) {
                if (!isBankTab && !isMultiplayerTable && counterTargetRival != null) Amber300 else Emerald400
            } else BronzeHairlineDim
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (!isBankTab && !isMultiplayerTable && counterTargetRival != null) Amber400 else Emerald500,
            contentColor = Slate950,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text(
            text = if (isBankTab) {
                val giveLabel = selectedGive?.displayName ?: selectedComm?.displayName
                val getLabel = selectedGet?.displayName ?: selectedGetComm?.displayName
                if (hasDistinctBankPair && giveLabel != null && getLabel != null && activeBankRate != null) {
                    "Trade ${activeBankRate * clampedBatches} $giveLabel -> $clampedBatches $getLabel"
                } else {
                    "Select Give & Receive"
                }
            } else if (isMultiplayerTable) {
                if (canTableTrade) {
                    "Broadcast to Table: $giveBundleText → $getBundleText"
                } else {
                    "Select Offer & Request"
                }
            } else if (counterTargetRival != null) {
                if (canAiTrade) {
                    "Send Counter to ${counterTargetRival.name}: $giveBundleText → $getBundleText"
                } else {
                    "Select Counter Offer"
                }
            } else if (canAiTrade) {
                "Offer Table: $giveBundleText → $getBundleText"
            } else {
                "Select Offer & Request"
            },
            fontWeight = FontWeight.Black,
            fontSize = 11.5.sp
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TradeBundleBadgesRow(
    resources: Map<ResourceType, Int>,
    commodities: Map<CommodityType, Int>,
    textColor: Color,
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(5.dp)
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ResourceType.entries.forEach { res ->
            val qty = resources[res] ?: 0
            if (qty > 0) {
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep)
                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    ResourceEmblem(resource = res, size = 15.dp)
                    Text(
                        text = "${qty}x ${res.displayName}",
                        color = textColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        CommodityType.entries.forEach { comm ->
            val qty = commodities[comm] ?: 0
            if (qty > 0) {
                Row(
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .background(ObsidianMatteDeep)
                        .border(0.9.dp, comm.accentColor.copy(alpha = 0.85f), AncientShapes.Micro)
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    CommodityEmblem(commodity = comm, size = 15.dp)
                    Text(
                        text = "${qty}x ${comm.displayName}",
                        color = comm.accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

// HumanTradeResponseModalContent & TableTradeBoardModalContent live in TableTradeBoardModal.kt

@Composable
private fun RivalTableResponseSlab(
    proposal: RivalTradeProposal,
    players: List<PlayerState>,
    isCountering: Boolean,
    onAcceptProposal: () -> Unit,
    onCounterRival: () -> Unit
) {
    val pal = players.paletteFor(proposal.rivalId)
    val persona = RIVAL_PERSONAS[proposal.rivalId]
    val decisionLabel = when (proposal.decision) {
        RivalTradeDecision.ACCEPT -> "ACCEPTS OFFER"
        RivalTradeDecision.COUNTER -> "COUNTER-OFFER"
        RivalTradeDecision.REJECT -> "PASSES"
    }
    val decisionColor = when (proposal.decision) {
        RivalTradeDecision.ACCEPT -> Emerald400
        RivalTradeDecision.COUNTER -> Amber300
        RivalTradeDecision.REJECT -> Rose400
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(
                width = if (isCountering) 1.5.dp else 1.1.dp,
                color = if (isCountering) Amber300 else decisionColor.copy(alpha = 0.85f),
                shape = AncientShapes.Panel
            )
            .testTag("rival_trade_proposal_card_${proposal.rivalId}")
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AncientGlyphIcon(
                    glyph = persona?.crestGlyph ?: AncientGlyph.CROWN,
                    tint = pal.light,
                    size = 13.dp
                )
                Text(
                    text = proposal.rivalName.uppercase(),
                    color = pal.light,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Text(
                text = "$decisionLabel [${proposal.moodTag}]",
                color = decisionColor,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            )
        }
        if (proposal.dialogue.isNotBlank()) {
            Text(
                text = "\"${proposal.dialogue}\"",
                color = Slate100,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        val hasDeal = proposal.decision != RivalTradeDecision.REJECT &&
            (proposal.playerGives.isNotEmpty() || proposal.playerGivesComm.isNotEmpty()) &&
            (proposal.playerReceives.isNotEmpty() || proposal.playerReceivesComm.isNotEmpty())
        if (hasDeal) {
            val propGiveText = CatanRulesEngine.formatTradeBundle(proposal.playerGives, proposal.playerGivesComm)
            val propGetText = CatanRulesEngine.formatTradeBundle(proposal.playerReceives, proposal.playerReceivesComm)
            if (proposal.playerGivesComm.isNotEmpty() || proposal.playerReceivesComm.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteSelected)
                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Small)
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TradeBundleBadgesRow(
                        resources = proposal.playerGives,
                        commodities = proposal.playerGivesComm,
                        textColor = Amber200,
                        modifier = Modifier.weight(1f)
                    )
                    Text("↔", color = BronzeGoldTrim, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    TradeBundleBadgesRow(
                        resources = proposal.playerReceives,
                        commodities = proposal.playerReceivesComm,
                        textColor = Emerald400,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = onAcceptProposal,
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("accept_counter_offer_button_${proposal.rivalId}"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, decisionColor),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (proposal.decision == RivalTradeDecision.ACCEPT) Emerald500 else Amber400,
                        contentColor = Slate950
                    )
                ) {
                    Text(
                        text = "Accept: Give $propGiveText ↔ Get $propGetText",
                        fontWeight = FontWeight.Black,
                        fontSize = 10.5.sp
                    )
                }
                if (proposal.decision == RivalTradeDecision.COUNTER) {
                    Button(
                        onClick = onCounterRival,
                        modifier = Modifier
                            .weight(0.75f)
                            .testTag("counter_rival_button_${proposal.rivalId}"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, BronzeHairlineBright),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCountering) ObsidianMatteSelected else ObsidianMatteRaised,
                            contentColor = Amber200
                        )
                    ) {
                        Text(
                            text = "Counter",
                            fontWeight = FontWeight.Black,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }
        } else if (proposal.decision == RivalTradeDecision.REJECT) {
            Button(
                onClick = onCounterRival,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("counter_rival_button_${proposal.rivalId}"),
                shape = AncientShapes.Button,
                border = BorderStroke(1.dp, BronzeHairline),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isCountering) ObsidianMatteSelected else ObsidianMatteRaised,
                    contentColor = Amber200
                )
            ) {
                Text(
                    text = "Make Counter-Offer to ${proposal.rivalName}",
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
private fun AiTableTradeOfferModalContent(
    state: AppUiState,
    broadcast: AiTableTradeBroadcast,
    startInCounterMode: Boolean,
    viewModel: GameViewModel
) {
    val human = state.players.getOrNull(state.localSeatId) ?: return
    val haptics = rememberAncientHaptics()
    val stoneTap = {
        SoundSynthesizer.sfxStoneButtonClick()
        haptics.perform(TactilePulse.STONE_TAP)
    }
    val isCk = state.board.expansionMode.hasCitiesAndKnights
    val proposerPal = state.players.paletteFor(broadcast.proposerId)
    val proposerPersona = RIVAL_PERSONAS[broadcast.proposerId]
    val offerText = CatanRulesEngine.formatTradeBundle(broadcast.proposerOffers, broadcast.proposerOffersComm)
    val requestText = CatanRulesEngine.formatTradeBundle(broadcast.proposerRequests, broadcast.proposerRequestsComm)
    val humanCanAcceptExact = CatanRulesEngine.canAffordBundle(human, broadcast.proposerRequests, broadcast.proposerRequestsComm)

    var showCounterBuilder by remember(broadcast.id, startInCounterMode) { mutableStateOf(startInCounterMode) }
    val counterGives = remember(broadcast.id) {
        mutableStateMapOf<ResourceType, Int>().apply {
            ResourceType.entries.forEach { put(it, 0) }
        }
    }
    val counterGets = remember(broadcast.id) {
        mutableStateMapOf<ResourceType, Int>().apply {
            ResourceType.entries.forEach { put(it, 0) }
        }
    }
    val counterGivesComm = remember(broadcast.id) {
        mutableStateMapOf<CommodityType, Int>().apply {
            CommodityType.entries.forEach { put(it, 0) }
        }
    }
    val counterGetsComm = remember(broadcast.id) {
        mutableStateMapOf<CommodityType, Int>().apply {
            CommodityType.entries.forEach { put(it, 0) }
        }
    }
    ResourceType.entries.forEach { r ->
        val owned = human.res[r] ?: 0
        if ((counterGives[r] ?: 0) > owned) {
            counterGives[r] = owned
        }
    }
    CommodityType.entries.forEach { c ->
        val owned = human.commodities[c] ?: 0
        if ((counterGivesComm[c] ?: 0) > owned) {
            counterGivesComm[c] = owned
        }
    }
    val totalCounterGive = counterGives.values.sum() + (if (isCk) counterGivesComm.values.sum() else 0)
    val totalCounterGet = counterGets.values.sum() + (if (isCk) counterGetsComm.values.sum() else 0)
    val canSendCounter = totalCounterGive > 0 && totalCounterGet > 0 &&
        ResourceType.entries.all { r -> (counterGives[r] ?: 0) <= (human.res[r] ?: 0) } &&
        ResourceType.entries.none { r -> (counterGives[r] ?: 0) > 0 && (counterGets[r] ?: 0) > 0 } &&
        (!isCk || (
            CommodityType.entries.all { c -> (counterGivesComm[c] ?: 0) <= (human.commodities[c] ?: 0) } &&
            CommodityType.entries.none { c -> (counterGivesComm[c] ?: 0) > 0 && (counterGetsComm[c] ?: 0) > 0 }
        ))

    // 1. Proposing AI's Open-Table Proclamation Slab
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.2.dp, BronzeHairlineBright, AncientShapes.Panel)
            .padding(12.dp),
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
                AncientGlyphIcon(
                    glyph = proposerPersona?.crestGlyph ?: AncientGlyph.CROWN,
                    tint = proposerPal.light,
                    size = 16.dp
                )
                Column {
                    Text(
                        text = broadcast.proposerName.uppercase(),
                        color = proposerPal.light,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "OPEN-TABLE TRADE OFFER [${broadcast.moodTag}]",
                        color = Amber300,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
        Text(
            text = "\"${broadcast.proclamation}\"",
            color = Slate100,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Button)
                .background(ObsidianMatteSelected)
                .border(1.dp, BronzeHairline, AncientShapes.Button)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${broadcast.proposerName.uppercase()} OFFERS TABLE",
                    color = Emerald400,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
                TradeBundleBadgesRow(
                    resources = broadcast.proposerOffers,
                    commodities = broadcast.proposerOffersComm,
                    textColor = Emerald400
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BronzeHairlineDim)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "REQUESTS FROM TABLE",
                    color = Amber300,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black
                )
                TradeBundleBadgesRow(
                    resources = broadcast.proposerRequests,
                    commodities = broadcast.proposerRequestsComm,
                    textColor = Amber200
                )
            }
        }
    }

    // 2. Other Seated AI Rivals' Live Table Responses
    if (broadcast.tableReactions.isNotEmpty()) {
        Text(
            text = "OTHER RIVALS AT THE TABLE",
            color = Slate400,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.8.sp
        )
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            broadcast.tableReactions.forEach { reaction ->
                val rPal = state.players.paletteFor(reaction.rivalId)
                val rPersona = RIVAL_PERSONAS[reaction.rivalId]
                val willAccept = reaction.decision == RivalTradeDecision.ACCEPT
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteDeep)
                        .border(
                            width = 1.dp,
                            color = if (willAccept) Amber300 else BronzeHairlineDim,
                            shape = AncientShapes.Small
                        )
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            AncientGlyphIcon(
                                glyph = rPersona?.crestGlyph ?: AncientGlyph.CROWN,
                                tint = rPal.light,
                                size = 12.dp
                            )
                            Text(
                                text = reaction.rivalName.uppercase(),
                                color = rPal.light,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = if (willAccept) "READY TO ACCEPT IF YOU PASS" else "PASSES",
                            color = if (willAccept) Amber300 else Slate400,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "\"${reaction.dialogue}\"",
                        color = Slate200,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }

    // 2.5 Inline Player Counter-Offer Builder (starts at 0, never auto-filled)
    if (showCounterBuilder) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Panel)
                .background(ObsidianMatteDeep)
                .border(1.2.dp, Amber300, AncientShapes.Panel)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COUNTER-OFFER TO ${broadcast.proposerName.uppercase()}",
                    color = Amber300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp
                )
                Text(
                    text = "Clear",
                    color = Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(AncientShapes.Micro)
                        .clickable {
                            stoneTap()
                            ResourceType.entries.forEach {
                                counterGives[it] = 0
                                counterGets[it] = 0
                            }
                            CommodityType.entries.forEach {
                                counterGivesComm[it] = 0
                                counterGetsComm[it] = 0
                            }
                        }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }

            Text(
                text = "YOU GIVE ($totalCounterGive CARD${if (totalCounterGive == 1) "" else "S"})",
                color = Amber300,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ResourceType.entries.forEach { r ->
                    val owned = human.res[r] ?: 0
                    val offered = counterGives[r] ?: 0
                    val active = offered > 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AncientShapes.Button)
                            .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                            .border(
                                width = if (active) 1.3.dp else 1.dp,
                                color = if (active) BronzeHairlineBright else BronzeHairlineDim,
                                shape = AncientShapes.Button
                            )
                            .clickable(enabled = owned > 0) {
                                stoneTap()
                                val next = if (offered < owned) offered + 1 else 0
                                counterGives[r] = next
                                if (next > 0) counterGets[r] = 0
                            }
                            .padding(vertical = 5.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ResourceEmblem(resource = r, size = 19.dp)
                        Text(
                            text = "$offered/$owned",
                            color = if (active) Amber200 else Slate100,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                    .clickable(enabled = offered > 0) {
                                        stoneTap()
                                        counterGives[r] = (offered - 1).coerceAtLeast(0)
                                    }
                                    .testTag("broadcast_counter_give_minus_${r.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(if (offered < owned) Amber400 else ObsidianMatteDeep)
                                    .border(
                                        0.8.dp,
                                        if (offered < owned) BronzeGoldTrim else BronzeHairlineDim,
                                        AncientShapes.Micro
                                    )
                                    .clickable(enabled = offered < owned) {
                                        stoneTap()
                                        counterGives[r] = offered + 1
                                        counterGets[r] = 0
                                    }
                                    .testTag("broadcast_counter_give_plus_${r.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                AncientGlyphIcon(
                                    AncientGlyph.PLUS,
                                    tint = if (offered < owned) Slate950 else Slate400,
                                    size = 9.dp
                                )
                            }
                        }
                    }
                }
            }

            if (isCk) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CommodityType.entries.forEach { c ->
                        val owned = human.commodities[c] ?: 0
                        val offered = counterGivesComm[c] ?: 0
                        val active = offered > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
                                .border(
                                    width = if (active) 1.3.dp else 1.dp,
                                    color = if (active) c.accentColor else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .clickable(enabled = owned > 0) {
                                    stoneTap()
                                    val next = if (offered < owned) offered + 1 else 0
                                    counterGivesComm[c] = next
                                    if (next > 0) counterGetsComm[c] = 0
                                }
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CommodityEmblem(commodity = c, size = 18.dp)
                            Text(c.displayName, color = c.accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(
                                text = "$offered/$owned",
                                color = if (active) Amber200 else Slate100,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep)
                                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                        .clickable(enabled = offered > 0) {
                                            stoneTap()
                                            counterGivesComm[c] = (offered - 1).coerceAtLeast(0)
                                        }
                                        .testTag("broadcast_counter_give_comm_minus_${c.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(if (offered < owned) Amber400 else ObsidianMatteDeep)
                                        .border(
                                            0.8.dp,
                                            if (offered < owned) BronzeGoldTrim else BronzeHairlineDim,
                                            AncientShapes.Micro
                                        )
                                        .clickable(enabled = offered < owned) {
                                            stoneTap()
                                            counterGivesComm[c] = offered + 1
                                            counterGetsComm[c] = 0
                                        }
                                        .testTag("broadcast_counter_give_comm_plus_${c.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(
                                        AncientGlyph.PLUS,
                                        tint = if (offered < owned) Slate950 else Slate400,
                                        size = 9.dp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = "YOU REQUEST ($totalCounterGet CARD${if (totalCounterGet == 1) "" else "S"})",
                color = Emerald400,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                ResourceType.entries.forEach { r ->
                    val requested = counterGets[r] ?: 0
                    val active = requested > 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(AncientShapes.Button)
                            .background(if (active) Color(0xFF13261E) else ObsidianMatteRaised)
                            .border(
                                width = if (active) 1.3.dp else 1.dp,
                                color = if (active) Emerald400 else BronzeHairlineDim,
                                shape = AncientShapes.Button
                            )
                            .clickable {
                                stoneTap()
                                val next = (requested + 1).coerceAtMost(9)
                                counterGets[r] = next
                                if (next > 0) counterGives[r] = 0
                            }
                            .padding(vertical = 5.dp, horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        ResourceEmblem(resource = r, size = 19.dp)
                        Text(
                            text = "$requested",
                            color = if (active) Emerald400 else Slate100,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(ObsidianMatteDeep)
                                    .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                    .clickable(enabled = requested > 0) {
                                        stoneTap()
                                        counterGets[r] = (requested - 1).coerceAtLeast(0)
                                    }
                                    .testTag("broadcast_counter_get_minus_${r.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                            }
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(AncientShapes.Micro)
                                    .background(Emerald500)
                                    .border(0.8.dp, Emerald400, AncientShapes.Micro)
                                    .clickable {
                                        stoneTap()
                                        counterGets[r] = (requested + 1).coerceAtMost(9)
                                        counterGives[r] = 0
                                    }
                                    .testTag("broadcast_counter_get_plus_${r.name.lowercase()}"),
                                contentAlignment = Alignment.Center
                            ) {
                                AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 9.dp)
                            }
                        }
                    }
                }
            }

            if (isCk) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CommodityType.entries.forEach { c ->
                        val requested = counterGetsComm[c] ?: 0
                        val active = requested > 0
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(AncientShapes.Button)
                                .background(if (active) Color(0xFF13261E) else ObsidianMatteRaised)
                                .border(
                                    width = if (active) 1.3.dp else 1.dp,
                                    color = if (active) Emerald400 else BronzeHairlineDim,
                                    shape = AncientShapes.Button
                                )
                                .clickable {
                                    stoneTap()
                                    val next = (requested + 1).coerceAtMost(9)
                                    counterGetsComm[c] = next
                                    if (next > 0) counterGivesComm[c] = 0
                                }
                                .padding(vertical = 5.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            CommodityEmblem(commodity = c, size = 18.dp)
                            Text(c.displayName, color = c.accentColor, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            Text(
                                text = "$requested",
                                color = if (active) Emerald400 else Slate100,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(ObsidianMatteDeep)
                                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                        .clickable(enabled = requested > 0) {
                                            stoneTap()
                                            counterGetsComm[c] = (requested - 1).coerceAtLeast(0)
                                        }
                                        .testTag("broadcast_counter_get_comm_minus_${c.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 9.dp)
                                }
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(AncientShapes.Micro)
                                        .background(Emerald500)
                                        .border(0.8.dp, Emerald400, AncientShapes.Micro)
                                        .clickable {
                                            stoneTap()
                                            counterGetsComm[c] = (requested + 1).coerceAtMost(9)
                                            counterGivesComm[c] = 0
                                        }
                                        .testTag("broadcast_counter_get_comm_plus_${c.name.lowercase()}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 9.dp)
                                }
                            }
                        }
                    }
                }
            }

            val counterGiveText = CatanRulesEngine.formatTradeBundle(counterGives, if (isCk) counterGivesComm else emptyMap())
            val counterGetText = CatanRulesEngine.formatTradeBundle(counterGets, if (isCk) counterGetsComm else emptyMap())
            Button(
                onClick = {
                    viewModel.submitCounterToAiBroadcast(
                        broadcast = broadcast,
                        humanGives = counterGives.toMap(),
                        humanRequests = counterGets.toMap(),
                        humanGivesComm = if (isCk) counterGivesComm.toMap() else emptyMap(),
                        humanRequestsComm = if (isCk) counterGetsComm.toMap() else emptyMap()
                    )
                },
                enabled = canSendCounter,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("ai_broadcast_send_counter_button"),
                shape = AncientShapes.Button,
                border = BorderStroke(1.dp, if (canSendCounter) Amber300 else BronzeHairlineDim),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Amber400,
                    contentColor = Slate950,
                    disabledContainerColor = ObsidianMatteRaised,
                    disabledContentColor = Slate400
                )
            ) {
                Text(
                    text = if (canSendCounter) {
                        "Send Counter: Give $counterGiveText → Get $counterGetText"
                    } else {
                        "Select Counter Offer & Request"
                    },
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp
                )
            }
        }
    }

    if (state.tradeFeedbackMsg.isNotEmpty()) {
        Text(
            text = state.tradeFeedbackMsg,
            color = Amber300,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
    }

    // 3. Primary Actions: Pass, Counter-Offer, or Accept Exact Table Offer
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Button(
            onClick = { viewModel.passAiTableTradeOffer() },
            modifier = Modifier
                .weight(0.95f)
                .testTag("ai_broadcast_pass_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, BronzeHairline),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteRaised,
                contentColor = Slate200
            )
        ) {
            Text(
                text = if (broadcast.aiAcceptorName != null) {
                    "Pass (${broadcast.aiAcceptorName})"
                } else {
                    "Pass"
                },
                fontWeight = FontWeight.Black,
                fontSize = 10.5.sp
            )
        }

        Button(
            onClick = {
                stoneTap()
                showCounterBuilder = !showCounterBuilder
            },
            enabled = human.totalCards > 0,
            modifier = Modifier
                .weight(0.95f)
                .testTag("ai_broadcast_counter_toggle_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(
                1.dp,
                if (showCounterBuilder) Amber300 else BronzeHairlineBright
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (showCounterBuilder) ObsidianMatteSelected else ObsidianMatteRaised,
                contentColor = Amber200,
                disabledContainerColor = ObsidianMatteDeep,
                disabledContentColor = Slate400
            )
        ) {
            Text(
                text = if (showCounterBuilder) "Hide Counter" else "Counter",
                fontWeight = FontWeight.Black,
                fontSize = 10.5.sp
            )
        }

        Button(
            onClick = { viewModel.acceptAiTableTradeBroadcast(broadcast) },
            enabled = humanCanAcceptExact,
            modifier = Modifier
                .weight(1.25f)
                .testTag("ai_broadcast_accept_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, if (humanCanAcceptExact) Emerald400 else BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald500,
                contentColor = Slate950,
                disabledContainerColor = ObsidianMatteDeep,
                disabledContentColor = Slate400
            )
        ) {
            Text(
                text = if (humanCanAcceptExact) {
                    "Accept: $requestText ↔ $offerText"
                } else {
                    "Need $requestText"
                },
                fontWeight = FontWeight.Black,
                fontSize = 10.5.sp
            )
        }
    }
}

@Composable
private fun TradeTabSlab(
    glyph: AncientGlyph,
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(AncientShapes.Button)
            .background(if (selected) Amber400 else ObsidianMatteRaised)
            .border(
                width = 1.dp,
                color = if (selected) BronzeGoldTrim else BronzeHairlineDim,
                shape = AncientShapes.Button
            )
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AncientGlyphIcon(
            glyph = glyph,
            tint = if (selected) Slate950 else BronzeGoldTrim,
            size = 13.dp
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = if (selected) Slate950 else Slate300,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun DevCardsModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val p = state.players.getOrNull(state.localSeatId) ?: return
    val canBuy = state.isLocalPlayersTurn && state.hasRolled && state.devDeck.isNotEmpty() && CatanRulesEngine.canAfford(p, BUILD_COST_DEV)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Buy Development Card",
                color = Amber300,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Cost: 1 Wool, 1 Grain, 1 Ore • Deck: ${state.devDeck.size} left",
                color = Slate400,
                fontSize = 11.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
            onClick = { viewModel.buyDevCard() },
            enabled = canBuy,
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, if (canBuy) Violet500 else BronzeHairlineDim),
            colors = ButtonDefaults.buttonColors(
                containerColor = Violet500,
                contentColor = Slate950,
                disabledContainerColor = ObsidianMatteRaised,
                disabledContentColor = Slate400
            ),
            modifier = Modifier.testTag("dev_buy_button")
        ) {
            Text("Buy", fontWeight = FontWeight.Black, fontSize = 12.sp)
        }
    }

    Text(
        text = "YOUR CARDS (${p.dev.size + p.newDev.size})",
        color = Slate400,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
    )

    if (p.dev.isEmpty() && p.newDev.isEmpty()) {
        Text(
            text = "You hold no Development Cards yet.",
            color = Slate400,
            fontSize = 12.sp
        )
    }

    fun devCardArtRes(card: DevCardType): Int = when (card) {
        DevCardType.KNIGHT -> R.drawable.img_dev_card_knight
        DevCardType.VP -> R.drawable.img_dev_card_victory
        DevCardType.ROAD_BUILDING,
        DevCardType.YEAR_OF_PLENTY,
        DevCardType.MONOPOLY -> R.drawable.img_dev_card_progress
    }

    p.dev.forEachIndexed { idx, card ->
        val playable = state.isLocalPlayersTurn && card != DevCardType.VP && !state.devPlayedThisTurn
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Button)
                .background(ObsidianMatteRaised)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                .padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 62.dp)
                    .clip(AncientShapes.Small)
                    .border(1.2.dp, BronzeHairlineBright, AncientShapes.Small)
            ) {
                Image(
                    painter = painterResource(id = devCardArtRes(card)),
                    contentDescription = "${card.displayName} illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = card.glyph,
                        tint = BronzeGoldTrim,
                        size = 13.dp
                    )
                    Text(
                        text = card.displayName,
                        fontFamily = CinzelFontFamily,
                        color = Slate100,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = card.description,
                    fontFamily = LoraFontFamily,
                    color = Slate400,
                    fontSize = 11.sp,
                    lineHeight = 14.5.sp
                )
            }
            if (card == DevCardType.VP) {
                Box(
                    modifier = Modifier
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteSelected)
                        .border(1.dp, BronzeHairline, AncientShapes.Small)
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "Auto +1 VP",
                        color = Amber300,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            } else {
                Button(
                    onClick = { viewModel.playDevCard(idx) },
                    enabled = playable,
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, if (playable) BronzeGoldTrim else BronzeHairlineDim),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Amber400,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteDeep,
                        disabledContentColor = Slate400
                    )
                ) {
                    Text("Play", fontWeight = FontWeight.Black, fontSize = 11.5.sp)
                }
            }
        }
    }

    p.newDev.forEach { card ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.76f)
                .clip(AncientShapes.Button)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                .padding(9.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 54.dp)
                    .clip(AncientShapes.Small)
                    .border(1.dp, BronzeHairline, AncientShapes.Small)
            ) {
                Image(
                    painter = painterResource(id = devCardArtRes(card)),
                    contentDescription = "${card.displayName} illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = card.glyph,
                        tint = Slate400,
                        size = 13.dp
                    )
                    Text(
                        text = card.displayName,
                        fontFamily = CinzelFontFamily,
                        color = Slate200,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black
                    )
                }
                Text(
                    text = if (card == DevCardType.VP) "Auto +1 VP" else "Bought this turn — playable next turn",
                    fontFamily = LoraFontFamily,
                    color = Slate400,
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
private fun YearOfPlentyModalContent(
    picks: List<ResourceType>,
    viewModel: GameViewModel
) {
    Text(
        text = "Choose ${2 - picks.size} more resource(s) from the bank:",
        color = Slate300,
        fontSize = 12.5.sp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { r ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.1.dp, r.borderColor.copy(alpha = 0.85f), AncientShapes.Button)
                    .clickable { viewModel.pickYearOfPlentyResource(r) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(classicResourceCardBrush(r))
                )
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ResourceEmblem(resource = r, size = 26.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = r.displayName,
                        fontFamily = CinzelFontFamily,
                        color = Amber200,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun MonopolyModalContent(
    viewModel: GameViewModel
) {
    Text(
        text = "All opponents must hand you every card of the resource you name:",
        color = Slate300,
        fontSize = 12.5.sp
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { r ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.1.dp, r.borderColor.copy(alpha = 0.85f), AncientShapes.Button)
                    .clickable { viewModel.pickMonopolyResource(r) },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(classicResourceCardBrush(r))
                )
                Column(
                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ResourceEmblem(resource = r, size = 26.dp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = r.displayName,
                        fontFamily = CinzelFontFamily,
                        color = Amber200,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscardSevenModalContent(
    state: AppUiState,
    mustDiscard: Int,
    viewModel: GameViewModel
) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val haptics = rememberAncientHaptics()
    val stoneTap = {
        SoundSynthesizer.sfxStoneButtonClick()
        haptics.perform(TactilePulse.STONE_TAP)
    }
    val selection = remember(localPid) {
        mutableStateMapOf<ResourceType, Int>().apply {
            ResourceType.entries.forEach { put(it, 0) }
        }
    }
    val commSelection = remember(localPid) {
        mutableStateMapOf<CommodityType, Int>().apply {
            CommodityType.entries.forEach { put(it, 0) }
        }
    }
    val pickedTotal = selection.values.sum() + commSelection.values.sum()
    val handLimit = ExpansionRulesEngine.getHandLimit(localPid, state.buildings, state.cityWalls)

    Text(
        text = "${p.name}: exceeded $handLimit-card limit. Discard ${mustDiscard - pickedTotal} more:",
        color = Rose200,
        fontSize = 12.5.sp,
        fontWeight = FontWeight.SemiBold
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        ResourceType.entries.forEach { r ->
            val selCount = selection[r] ?: 0
            val owned = p.res[r] ?: 0
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ResourceEmblem(resource = r, size = 22.dp)
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$selCount / $owned",
                    color = Slate100,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(AncientShapes.Micro)
                            .background(ObsidianMatteDeep)
                            .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                            .clickable {
                                if (selCount > 0) {
                                    stoneTap()
                                    selection[r] = selCount - 1
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 11.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(AncientShapes.Micro)
                            .background(Amber400)
                            .border(0.8.dp, BronzeGoldTrim, AncientShapes.Micro)
                            .clickable {
                                if (pickedTotal < mustDiscard && selCount < owned) {
                                    stoneTap()
                                    selection[r] = selCount + 1
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 11.dp)
                    }
                }
            }
        }
    }

    if (state.board.expansionMode.hasCitiesAndKnights && p.totalCommodities > 0) {
        Text(
            text = "COMMODITIES",
            color = Slate400,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CommodityType.entries.forEach { c ->
                val selCount = commSelection[c] ?: 0
                val owned = p.commodities[c] ?: 0
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised)
                        .border(1.dp, c.accentColor.copy(alpha = 0.5f), AncientShapes.Button)
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CommodityEmblem(commodity = c, size = 20.dp)
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "$selCount / $owned",
                        color = Slate100,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(AncientShapes.Micro)
                                .background(ObsidianMatteDeep)
                                .border(0.8.dp, BronzeHairlineDim, AncientShapes.Micro)
                                .clickable {
                                    if (selCount > 0) {
                                        stoneTap()
                                        commSelection[c] = selCount - 1
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AncientGlyphIcon(AncientGlyph.MINUS, tint = Slate100, size = 11.dp)
                        }
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(AncientShapes.Micro)
                                .background(Amber400)
                                .border(0.8.dp, BronzeGoldTrim, AncientShapes.Micro)
                                .clickable {
                                    if (pickedTotal < mustDiscard && selCount < owned) {
                                        stoneTap()
                                        commSelection[c] = selCount + 1
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            AncientGlyphIcon(AncientGlyph.PLUS, tint = Slate950, size = 11.dp)
                        }
                    }
                }
            }
        }
    }

    Button(
        onClick = { viewModel.confirmHumanDiscard(selection.toMap(), commSelection.toMap()) },
        enabled = pickedTotal == mustDiscard,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("discard_confirm_button"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, if (pickedTotal == mustDiscard) Rose400 else BronzeHairlineDim),
        colors = ButtonDefaults.buttonColors(
            containerColor = Rose600,
            contentColor = Color.White,
            disabledContainerColor = ObsidianMatteRaised,
            disabledContentColor = Slate400
        )
    ) {
        Text(
            text = "Confirm Discard ($pickedTotal/$mustDiscard)",
            fontWeight = FontWeight.Black,
            fontSize = 12.5.sp
        )
    }
}

@Composable
private fun StealPickerModalContent(
    state: AppUiState,
    targets: List<Int>,
    viewModel: GameViewModel
) {
    Text(
        text = "Choose an adjacent opponent to steal 1 random resource from:",
        color = Slate300,
        fontSize = 12.5.sp
    )
    targets.forEach { tid ->
        val tp = state.players[tid]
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
                .clip(AncientShapes.Button)
                .background(ObsidianMatteRaised)
                .border(1.dp, Rose400.copy(alpha = 0.65f), AncientShapes.Button)
                .clickable { viewModel.selectStealTarget(tid) }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = tp.name,
                color = state.players.paletteFor(tid).light,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.CARDS, tint = BronzeGoldTrim, size = 13.dp)
                Text(
                    text = "${tp.totalCards} cards • $vp VP",
                    color = Slate300,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DetailsModalContent(state: AppUiState) {
    val localPid = state.localSeatId
    val p = state.players.getOrNull(localPid) ?: return
    val vp = ExpansionRulesEngine.calcTotalVP(
        pid = localPid,
        includeSecret = true,
        players = state.players,
        buildings = state.buildings,
        longestRoadOwner = state.longestRoadOwner,
        largestArmyOwner = state.largestArmyOwner,
        metropolises = state.metropolises,
        merchant = state.merchant,
        harbormasterOwner = state.harbormasterOwner
    )
    val effectiveGoal = com.example.domain.TradersRulesEngine.effectiveVpTarget(
        state.vpTarget, localPid, state.oldBootHolderId
    )
    val expansion = state.board.expansionMode
    val ports = CatanRulesEngine.getPlayerPorts(localPid, state.board, state.buildings)
    val portsLabel = if (ports.isEmpty()) {
        "None (4:1 Bank)"
    } else {
        ports.joinToString(", ") {
            if (it == HarborType.ANY) "3:1 Any" else "2:1 ${it.resource?.displayName}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = if (state.oldBootHolderId == localPid) {
                "Your Empire ($vp / $effectiveGoal VP · Old Boot +1) • ${expansion.title}"
            } else {
                "Your Empire ($vp / $effectiveGoal VP) • ${expansion.title}"
            },
            color = Amber300,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GlyphRow(AncientGlyph.ROAD, tint = BronzeGoldTrim, iconSize = 12.dp, spacing = 4.dp) {
                Text("${p.roadsLeft} Roads", color = Slate200, fontSize = 11.sp)
            }
            if (expansion.hasSeafarers) {
                GlyphRow(AncientGlyph.SHIP, tint = BronzeGoldTrim, iconSize = 12.dp, spacing = 4.dp) {
                    Text("${p.shipsLeft} Ships", color = Slate200, fontSize = 11.sp)
                }
            }
            GlyphRow(AncientGlyph.SETTLEMENT, tint = BronzeGoldTrim, iconSize = 12.dp, spacing = 4.dp) {
                Text("${p.settlementsLeft} Settle", color = Slate200, fontSize = 11.sp)
            }
            GlyphRow(AncientGlyph.CITY, tint = BronzeGoldTrim, iconSize = 12.dp, spacing = 4.dp) {
                Text("${p.citiesLeft} Cities", color = Slate200, fontSize = 11.sp)
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GlyphRow(
                glyph = if (state.longestRoadOwner == localPid) AncientGlyph.TROPHY else AncientGlyph.ROAD,
                tint = if (state.longestRoadOwner == localPid) BronzeGoldTrim else Slate400,
                iconSize = 12.dp,
                spacing = 4.dp
            ) {
                Text(
                    text = "${if (expansion.hasSeafarers) "Trade Route" else "Road"}: ${p.longestRoadLen}" + if (state.longestRoadOwner == localPid) " (+2 VP)" else "",
                    color = if (state.longestRoadOwner == localPid) Amber200 else Slate200,
                    fontSize = 11.5.sp,
                    fontWeight = if (state.longestRoadOwner == localPid) FontWeight.Bold else FontWeight.Normal
                )
            }
            if (!expansion.hasCitiesAndKnights) {
                GlyphRow(
                    glyph = AncientGlyph.SWORD,
                    tint = if (state.largestArmyOwner == localPid) BronzeGoldTrim else Slate400,
                    iconSize = 12.dp,
                    spacing = 4.dp
                ) {
                    Text(
                        text = "Knights: ${p.knights}" + if (state.largestArmyOwner == localPid) " (+2 VP)" else "",
                        color = if (state.largestArmyOwner == localPid) Amber200 else Slate200,
                        fontSize = 11.5.sp,
                        fontWeight = if (state.largestArmyOwner == localPid) FontWeight.Bold else FontWeight.Normal
                    )
                }
            } else {
                val activeStr = ExpansionRulesEngine.computePlayerActiveKnightStrength(localPid, state.knights)
                GlyphRow(
                    glyph = AncientGlyph.HELMET,
                    tint = BronzeGoldTrim,
                    iconSize = 12.dp,
                    spacing = 4.dp
                ) {
                    Text(
                        text = "Active Knight Strength: $activeStr • Def VP: +${p.defenderVp}",
                        color = Slate200,
                        fontSize = 11.sp
                    )
                }
            }
        }
        if (expansion.hasCitiesAndKnights) {
            val tradeLv = p.cityImprovements[CityImprovementTrack.TRADE] ?: 0
            val polLv = p.cityImprovements[CityImprovementTrack.POLITICS] ?: 0
            val sciLv = p.cityImprovements[CityImprovementTrack.SCIENCE] ?: 0
            Text(
                text = "Improvements: Trade Lv$tradeLv • Politics Lv$polLv • Science Lv$sciLv",
                color = Slate300,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        GlyphRow(AncientGlyph.HARBOR_PORT, tint = BronzeGoldTrim, iconSize = 12.dp, spacing = 5.dp) {
            Text(
                text = "Active Harbors: $portsLabel",
                color = Slate200,
                fontSize = 11.5.sp
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, BronzeHairlineDim, AncientShapes.Panel)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Building Costs",
            color = Amber300,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black
        )
        GlyphRow(AncientGlyph.ROAD, tint = BronzeGoldTrim, iconSize = 13.dp) {
            Text("Road: 1 Brick, 1 Lumber", color = Slate200, fontSize = 11.5.sp)
        }
        if (expansion.hasSeafarers) {
            GlyphRow(AncientGlyph.SHIP, tint = BronzeGoldTrim, iconSize = 13.dp) {
                Text("Ship: 1 Wool, 1 Lumber", color = Slate200, fontSize = 11.5.sp)
            }
        }
        GlyphRow(AncientGlyph.SETTLEMENT, tint = BronzeGoldTrim, iconSize = 13.dp) {
            Text("Settlement: 1 Brick, 1 Lumber, 1 Wool, 1 Grain", color = Slate200, fontSize = 11.5.sp)
        }
        GlyphRow(AncientGlyph.CITY, tint = BronzeGoldTrim, iconSize = 13.dp) {
            Text("City: 2 Grain, 3 Ore", color = Slate200, fontSize = 11.5.sp)
        }
        if (!expansion.hasCitiesAndKnights) {
            GlyphRow(AncientGlyph.SCROLL, tint = BronzeGoldTrim, iconSize = 13.dp) {
                Text("Dev Card: 1 Wool, 1 Grain, 1 Ore", color = Slate200, fontSize = 11.5.sp)
            }
        } else {
            GlyphRow(AncientGlyph.HELMET, tint = BronzeGoldTrim, iconSize = 13.dp) {
                Text("Basic Knight / Promote: 1 Wool, 1 Ore • Activate: 1 Grain", color = Slate200, fontSize = 11.5.sp)
            }
            GlyphRow(AncientGlyph.CITY_WALL, tint = BronzeGoldTrim, iconSize = 13.dp) {
                Text("City Wall: 2 Brick (+2 hand limit on 7)", color = Slate200, fontSize = 11.5.sp)
            }
            GlyphRow(AncientGlyph.METROPOLIS, tint = BronzeGoldTrim, iconSize = 13.dp) {
                Text("City Improvement Lv N: N Commodities (Cloth / Coin / Paper)", color = Slate200, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun RulesModalContent() {
    val rules = listOf(
        "Goal: Reach the Victory Point target first (Base: 10 VP, Seafarers: 13 VP, Cities & Knights: 13 VP, Combined: 14 VP).",
        "Setup: Snake-draft 2 starting sites and roads. In Cities & Knights, your 2nd site starts as a City producing starting resources.",
        "Seafarers: Build Ships (1 Wool, 1 Lumber) on coastal/sea edges, sail open ships once per turn, harvest any resource on Gold Fields, settle foreign islands for +2 VP, and move the Pirate on 7.",
        "Cities & Knights: Cities on Pasture/Mountains/Forest produce Cloth/Coin/Paper commodities. Upgrade Trade, Politics, and Science tracks to unlock Lv 3 powers, earn Progress Cards on City Gate rolls, and claim +2 VP Metropolises at Lv 4-5.",
        "Barbarian Raid: Every Barbarian Ship on the Event Die advances the fleet. At step 7, compare Total Active Knight Strength vs Total Cities on the board — defenders win +1 VP; otherwise the weakest defender loses a City.",
        "Traders & Barbarians — Harbormaster: +1 VP target. Count 1 Harbor Point per Settlement and 2 per City on ports. First to 3+ earns +2 VP; strictly more (>) Harbor Points steals it (recalculated after builds, upgrades, and Barbarian pillages).",
        "Traders & Barbarians — Event Cards: 36-card 2d6 deck with New Year above the untouched bottom 5 cards. Resolve the Event first, then Production. Earthquake damages 1 road per player (repair for 1 Lumber + 1 Brick before building new roads).",
        "Traders & Barbarians — Fishermen of Catan: Lake (2, 3, 11, 12) replaces Desert + 6 coastal Fishing Grounds (4–6, 8–10). Discrete 1–3 Fish tokens (max 7; no change) buy actions (2–7 fish). Old Boot raises only its holder's VP goal by +1 and can be passed to any player with >= visible VP.",
        "Traders & Barbarians — Friendly Robber: The Robber and Pirate cannot be placed next to an opponent with ≤ 2 visible VP (≤ 3 visible VP in Cities & Knights). If no legal hex is available, the Robber stays where it was and no one is robbed. Hidden VP dev cards don't remove protection, and 7-roll hand-limit discards still apply normally.",
        "Navigation: Pinch with two fingers (or tap + / -) to zoom in, and drag to pan smoothly around the archipelago."
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rules.forEach { line ->
            Text(
                text = "• $line",
                color = Slate200,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun LogModalContent(state: AppUiState) {
    if (state.log.isEmpty()) {
        Text("No events yet.", color = Slate400, fontSize = 12.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        state.log.forEach { entry ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteDeep)
                    .border(0.8.dp, BronzeHairlineDim, AncientShapes.Small)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                entry.glyph?.let { g ->
                    AncientGlyphIcon(
                        glyph = g,
                        tint = BronzeGoldTrim,
                        size = 13.dp
                    )
                }
                Text(
                    text = "[${entry.turn}]",
                    color = Amber400,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black
                )
                Text(
                    text = entry.msg,
                    color = Slate200,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun GameVolumeSliderCard(
    soundEnabled: Boolean,
    soundVolume: Float,
    onToggleMute: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onVolumeChangeFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val effectiveVol = if (soundEnabled) soundVolume.coerceIn(0f, 1f) else 0f
    val pct = (effectiveVol * 100f).roundToInt()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(1.dp, if (soundEnabled && pct > 0) BronzeHairline else BronzeHairlineDim, AncientShapes.Panel)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("game_volume_card"),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(AncientShapes.Button)
                        .background(if (soundEnabled && pct > 0) ObsidianMatteSelected else ObsidianMatteRaised)
                        .border(
                            1.dp,
                            if (soundEnabled && pct > 0) BronzeGoldTrim else BronzeHairlineDim,
                            AncientShapes.Button
                        )
                        .clickable(onClick = onToggleMute)
                        .testTag("volume_mute_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    AncientGlyphIcon(
                        glyph = if (soundEnabled && pct > 0) AncientGlyph.SOUND_ON else AncientGlyph.SOUND_OFF,
                        tint = if (soundEnabled && pct > 0) BronzeGoldTrim else Slate400,
                        size = 16.dp,
                        contentDescription = if (soundEnabled && pct > 0) "Mute game audio" else "Unmute game audio"
                    )
                }
                Column {
                    Text(
                        text = "GAME VOLUME",
                        color = Amber200,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = "Tabletop SFX & cues",
                        color = Slate400,
                        fontSize = 9.5.sp
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteRaised)
                    .border(
                        1.dp,
                        if (soundEnabled && pct > 0) BronzeHairline else BronzeHairlineDim,
                        AncientShapes.Small
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (soundEnabled && pct > 0) "$pct%" else "Muted",
                    color = if (soundEnabled && pct > 0) Amber300 else Rose400,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.testTag("game_volume_percent_label")
                )
            }
        }

        Slider(
            value = effectiveVol,
            onValueChange = onVolumeChange,
            onValueChangeFinished = onVolumeChangeFinished,
            valueRange = 0f..1f,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("game_volume_slider"),
            colors = SliderDefaults.colors(
                thumbColor = BronzeGoldTrim,
                activeTrackColor = Amber400,
                inactiveTrackColor = ObsidianMatteRaised
            )
        )
    }
}

@Composable
private fun MenuModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        GameVolumeSliderCard(
            soundEnabled = state.soundEnabled,
            soundVolume = state.soundVolume,
            onToggleMute = { viewModel.toggleSound() },
            onVolumeChange = { viewModel.setSoundVolume(it, playPreviewTick = false) },
            onVolumeChangeFinished = { viewModel.setSoundVolume(viewModel.state.value.soundVolume, playPreviewTick = true) }
        )
        if (state.playMode == com.example.model.PlayMode.SOLO) {
            val muted = state.aiTradeOffersMuted
            Button(
                onClick = { viewModel.toggleAiTradeOffersMuted() },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("menu_ai_trade_offers_toggle"),
                shape = AncientShapes.Button,
                border = BorderStroke(1.dp, if (muted) Rose400 else BronzeGoldTrim),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (muted) ObsidianMatteDeep else ObsidianMatteSelected,
                    contentColor = if (muted) Rose400 else Amber200
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.BALANCE_SCALES,
                        tint = if (muted) Rose400 else BronzeGoldTrim,
                        size = 15.dp
                    )
                    Text(
                        text = if (muted) "AI Trade Offers: MUTED (Tap to Enable)" else "AI Trade Offers: ON (Tap to Mute)",
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                text = "AI rivals always keep trading with each other, and you can propose trades anytime on your turn.",
                color = Slate400,
                fontSize = 10.sp
            )
        }
        Button(
            onClick = { viewModel.openModal(ActiveModal.SaveLoad) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("menu_save_load_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, Emerald400),
            colors = ButtonDefaults.buttonColors(
                containerColor = Emerald500,
                contentColor = Slate950
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.SCROLL, tint = Slate950, size = 15.dp)
                Text("Save / Load Game", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
            }
        }
        Text(
            text = "Auto-save is active — progress saves locally on turns and when closing the app.",
            color = Slate400,
            fontSize = 10.5.sp
        )
        Button(
            onClick = { viewModel.openModal(ActiveModal.CareerStats) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("menu_career_stats_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, BronzeGoldTrim),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteSelected,
                contentColor = Amber200
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.TROPHY, tint = BronzeGoldTrim, size = 15.dp)
                Text("Career Stats", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
            }
        }
        Button(
            onClick = { viewModel.openModal(ActiveModal.Rules) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("menu_rules_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, BronzeHairline),
            colors = ButtonDefaults.buttonColors(
                containerColor = ObsidianMatteRaised,
                contentColor = Amber200
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.ALMANAC, tint = BronzeGoldTrim, size = 15.dp)
                Text("Rules & Controls", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
            }
        }
        Button(
            onClick = { viewModel.startNewMatch(usePreviewBoard = false) },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("menu_restart_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, BronzeGoldTrim),
            colors = ButtonDefaults.buttonColors(
                containerColor = Amber400,
                contentColor = Slate950
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.RESTART, tint = Slate950, size = 15.dp)
                Text("New Match on New Island", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
            }
        }
        Button(
            onClick = { viewModel.returnToSetupScreen() },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag("menu_return_setup_button"),
            shape = AncientShapes.Button,
            border = BorderStroke(1.dp, Rose400.copy(alpha = 0.7f)),
            colors = ButtonDefaults.buttonColors(
                containerColor = Rose700,
                contentColor = Color.White
            )
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(AncientGlyph.ISLAND, tint = Color.White, size = 15.dp)
                Text("Return to Island Setup", fontWeight = FontWeight.Black, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun SaveLoadModalContent(
    state: AppUiState,
    viewModel: GameViewModel
) {
    val canSaveActiveMatch = state.isInGame && state.phase != GamePhase.GAMEOVER && state.players.isNotEmpty()
    val slotsById = state.savedSlots.associateBy { it.slotId }
    val autoSave = slotsById[LocalSaveStore.SLOT_AUTOSAVE]
    val dateFormatter = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return ""
        return dateFormatter.format(Date(millis))
    }

    if (state.saveStatusMessage.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Small)
                .background(ObsidianMatteSelected)
                .border(1.dp, Emerald400, AncientShapes.Small)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AncientGlyphIcon(AncientGlyph.SCROLL, tint = Emerald400, size = 13.dp)
            Text(
                text = state.saveStatusMessage,
                color = Emerald400,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    // 1. Auto-Save Slot Card
    Text(
        text = "AUTOMATIC SAVE",
        color = Amber300,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
    )
    SaveSlotCard(
        slotId = LocalSaveStore.SLOT_AUTOSAVE,
        title = "Auto-Save",
        subtitle = "Saves automatically on turn changes and when closing the app.",
        summary = autoSave,
        formattedTime = autoSave?.let { formatTimestamp(it.savedAtMillis) } ?: "",
        canSaveHere = false,
        onSave = {},
        onLoad = { viewModel.loadSavedGame(LocalSaveStore.SLOT_AUTOSAVE) },
        onDelete = { viewModel.deleteSavedGame(LocalSaveStore.SLOT_AUTOSAVE) }
    )

    // 2. Manual Local Save Slots
    Text(
        text = "MANUAL LOCAL SLOTS",
        color = Amber300,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 0.8.sp
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LocalSaveStore.MANUAL_SLOTS.forEach { (slotId, label) ->
            val summary = slotsById[slotId]
            SaveSlotCard(
                slotId = slotId,
                title = label,
                subtitle = null,
                summary = summary,
                formattedTime = summary?.let { formatTimestamp(it.savedAtMillis) } ?: "",
                canSaveHere = canSaveActiveMatch,
                onSave = { viewModel.saveGameToSlot(slotId, label) },
                onLoad = { viewModel.loadSavedGame(slotId) },
                onDelete = { viewModel.deleteSavedGame(slotId) }
            )
        }
    }
}

@Composable
private fun SaveSlotCard(
    slotId: String,
    title: String,
    subtitle: String?,
    summary: SaveSlotSummary?,
    formattedTime: String,
    canSaveHere: Boolean,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onDelete: () -> Unit
) {
    val occupied = summary != null
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(AncientShapes.Panel)
            .background(ObsidianMatteDeep)
            .border(
                width = 1.dp,
                color = if (summary?.isAutoSave == true) Emerald400.copy(alpha = 0.8f) else BronzeHairline,
                shape = AncientShapes.Panel
            )
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = if (occupied) Slate100 else Slate300,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Black
            )
            if (formattedTime.isNotEmpty()) {
                Text(
                    text = formattedTime,
                    color = Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (summary != null) {
            val phaseText = if (summary.phase == GamePhase.SETUP) "Setup" else "Turn ${summary.turnNumber}"
            Text(
                text = "${summary.expansionMode.shortLabel} • $phaseText • ${summary.playerCount}P • ${summary.difficulty.label} • ${summary.humanVp}/${summary.vpTarget} VP",
                color = Amber200,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Active turn: ${summary.currentPlayerName}",
                color = Slate400,
                fontSize = 10.sp
            )
        } else {
            Text(
                text = subtitle ?: "Empty slot — tap Save to store your current match locally.",
                color = Slate400,
                fontSize = 11.sp
            )
        }

        if (canSaveHere || occupied) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (canSaveHere) {
                    Button(
                        onClick = onSave,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("save_slot_button_$slotId"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, BronzeGoldTrim),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber400,
                            contentColor = Slate950
                        )
                    ) {
                        Text(
                            text = if (occupied) "Overwrite" else "Save",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
                if (occupied) {
                    Button(
                        onClick = onLoad,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .testTag("load_slot_button_$slotId"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, Emerald400),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald500,
                            contentColor = Slate950
                        )
                    ) {
                        Text(
                            text = "Load",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                    Button(
                        onClick = onDelete,
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .testTag("delete_slot_button_$slotId"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, Rose400.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianMatteRaised,
                            contentColor = Rose400
                        )
                    ) {
                        Text(
                            text = "Delete",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VictoryModalContent(
    state: AppUiState,
    winnerId: Int,
    viewModel: GameViewModel
) {
    val winner = state.players.getOrNull(winnerId) ?: return
    val winnerGoal = com.example.domain.TradersRulesEngine.effectiveVpTarget(
        state.vpTarget, winner.id, state.oldBootHolderId
    )
    // Illustrated Classic Catan Victory Banner
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(AncientShapes.Panel)
            .border(1.5.dp, BronzeHairlineBright, AncientShapes.Panel)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_dev_card_victory),
            contentDescription = "Classic Catan victory banner",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x2809070D),
                            Color(0xCC09070D)
                        )
                    )
                )
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = if (winner.id == state.localSeatId) "VICTORY!" else "${winner.name.uppercase()} WINS!",
                fontFamily = CinzelFontFamily,
                color = Color(0xFFF4ECE0),
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.1.sp
            )
            Text(
                text = if (winner.id == state.localSeatId) {
                    "Congratulations! ${winner.name} settled and ruled the Island of Catan!"
                } else {
                    "${winner.name} reached $winnerGoal Victory Points."
                },
                fontFamily = LoraFontFamily,
                color = Color(0xFFDCCFC0),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    PostGameAwardsSection(state = state)

    VictoryPointsModalContent(state = state, showHeaderSubtitle = false)

    Button(
        onClick = { viewModel.returnToSetupScreen() },
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("victory_play_again_button"),
        shape = AncientShapes.Button,
        border = BorderStroke(1.dp, Emerald400),
        colors = ButtonDefaults.buttonColors(
            containerColor = Emerald500,
            contentColor = Color.White
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AncientGlyphIcon(AncientGlyph.RESTART, tint = Color.White, size = 15.dp)
            Text("Play Again", fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}
