package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.TradersRulesEngine
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.AncientGlyph
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.LanStatus
import com.example.model.PlayMode
import com.example.model.SeafarersScenario
import com.example.model.TokenColor
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.GameModalHost
import com.example.ui.components.HexBoardCanvas
import com.example.ui.components.LanLobbySection
import com.example.ui.components.PassAndPlaySeatRosterSection
import com.example.ui.components.TokenColorSwatchGrid
import com.example.ui.haptics.rememberAncientHaptics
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
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.Rose400
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal900
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

@Composable
fun SetupScreen(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAncientHaptics()
    LaunchedEffect(state.hapticEvent?.id) {
        state.hapticEvent?.let { haptics.perform(it.pulse) }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianMatteDeep)
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 580.dp

        if (isLandscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left Sticky Pane: Compact Crest + Live Island Preview + Pinned Launch Footer
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SetupCrestBanner(
                        viewModel = viewModel,
                        compact = true
                    )
                    SetupPreviewSlab(
                        state = state,
                        viewModel = viewModel,
                        fillAvailableHeight = true,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    SetupLaunchFooter(
                        state = state,
                        viewModel = viewModel,
                        compactHorizontal = true
                    )
                }

                // Right Scrollable Pane: Match Configuration Options
                Surface(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    shape = AncientShapes.Panel,
                    color = ObsidianMattePanel,
                    border = BorderStroke(1.dp, BronzeHairlineDim),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SetupMatchOptionsContent(
                            state = state,
                            viewModel = viewModel,
                            includeLaunchFooter = false
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SetupCrestBanner(
                        viewModel = viewModel,
                        compact = false
                    )

                    SetupPreviewSlab(
                        state = state,
                        viewModel = viewModel,
                        fillAvailableHeight = false
                    )

                    // Match Options Slab
                    Surface(
                        shape = AncientShapes.Panel,
                        color = ObsidianMattePanel,
                        border = BorderStroke(1.dp, BronzeHairlineDim),
                        shadowElevation = 6.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SetupMatchOptionsContent(
                                state = state,
                                viewModel = viewModel,
                                includeLaunchFooter = true
                            )
                        }
                    }
                }
            }
        }

        // Modals (e.g. Rules modal opened from Setup screen)
        GameModalHost(state = state, viewModel = viewModel)
    }
}

@Composable
private fun SetupCrestBanner(
    viewModel: GameViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    // Carved Matte Obsidian & Hairline Bronze Crest Banner
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Modal,
        color = ObsidianMattePanel,
        border = BorderStroke(1.2.dp, BronzeHairlineBright),
        shadowElevation = 8.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Thin burnished bronze top rule
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(BronzeHairlineBright.copy(alpha = 0.7f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (compact) 12.dp else 14.dp,
                        vertical = if (compact) 7.dp else 12.dp
                    ),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CATAN",
                        fontFamily = CinzelFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = if (compact) 20.sp else 28.sp,
                        color = BronzeGoldTrim,
                        letterSpacing = if (compact) 2.4.sp else 3.0.sp,
                        maxLines = 1
                    )
                    if (!compact) {
                        Text(
                            text = "Trade • Build • Settle the Island",
                            color = Slate300,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .heightIn(min = if (compact) 36.dp else 42.dp)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised)
                        .border(1.dp, BronzeHairline, AncientShapes.Button)
                        .clickable { viewModel.openModal(ActiveModal.Rules) }
                        .testTag("setup_rules_button")
                        .padding(
                            horizontal = if (compact) 10.dp else 12.dp,
                            vertical = if (compact) 6.dp else 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.ALMANAC,
                        tint = BronzeGoldTrim,
                        size = if (compact) 14.dp else 15.dp,
                        contentDescription = "Almanac"
                    )
                    Text(
                        text = "Almanac",
                        color = Amber200,
                        fontSize = if (compact) 11.sp else 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SetupPreviewSlab(
    state: AppUiState,
    viewModel: GameViewModel,
    fillAvailableHeight: Boolean,
    modifier: Modifier = Modifier
) {
    // Live Island Preview Slab
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel,
        border = BorderStroke(1.dp, BronzeHairline),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .then(if (fillAvailableHeight) Modifier.fillMaxSize() else Modifier.fillMaxWidth())
                .padding(if (fillAvailableHeight) 9.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (fillAvailableHeight) 6.dp else 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "LIVE ISLAND PREVIEW",
                        color = Amber300,
                        fontSize = if (fillAvailableHeight) 10.sp else 11.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        maxLines = 1
                    )
                    Text(
                        text = state.randomizerConfig.describe(),
                        color = Slate300,
                        fontSize = if (fillAvailableHeight) 10.sp else 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                val hasRand = state.randomizerConfig.hasAnyRandomization && !state.playMode.isRemoteClient
                Button(
                    onClick = { viewModel.rerollPreview() },
                    enabled = hasRand,
                    shape = AncientShapes.Button,
                    contentPadding = if (fillAvailableHeight) {
                        PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    } else {
                        ButtonDefaults.ContentPadding
                    },
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (hasRand) BronzeGoldTrim else BronzeHairlineDim
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Amber400,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteRaised,
                        disabledContentColor = Slate400
                    ),
                    modifier = Modifier
                        .then(if (fillAvailableHeight) Modifier.heightIn(min = 34.dp) else Modifier)
                        .testTag("reroll_preview_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = if (hasRand) AncientGlyph.DICE else AncientGlyph.TEMPLE,
                            tint = if (hasRand) Slate950 else Slate400,
                            size = if (fillAvailableHeight) 13.dp else 14.dp
                        )
                        Text(
                            text = if (hasRand) "Re-roll" else "Classic",
                            fontWeight = FontWeight.Black,
                            fontSize = if (fillAvailableHeight) 11.sp else 12.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .then(if (fillAvailableHeight) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth())
                    .clip(AncientShapes.Panel)
                    .border(1.dp, BronzeHairline, AncientShapes.Panel),
                contentAlignment = Alignment.Center
            ) {
                HexBoardCanvas(
                    board = state.previewBoard,
                    isPreview = true,
                    fillPreviewContainer = fillAvailableHeight,
                    modifier = (if (fillAvailableHeight) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier
                            .widthIn(max = 380.dp)
                            .fillMaxWidth()
                    }).testTag("preview_board_canvas")
                )
            }
        }
    }
}

@Composable
private fun SetupMatchOptionsContent(
    state: AppUiState,
    viewModel: GameViewModel,
    includeLaunchFooter: Boolean
) {
                        // Play Mode Selector (Solo / Pass & Play / Wi-Fi LAN)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SectionLabel("PLAY MODE")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SetupOptionSlab(
                                    text = "Solo",
                                    active = state.playMode == PlayMode.SOLO,
                                    onClick = { viewModel.setPlayMode(PlayMode.SOLO) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_solo")
                                )
                                SetupOptionSlab(
                                    text = "Pass & Play",
                                    active = state.playMode == PlayMode.PASS_AND_PLAY,
                                    onClick = { viewModel.setPlayMode(PlayMode.PASS_AND_PLAY) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_pass_play")
                                )
                                SetupOptionSlab(
                                    text = "Wi-Fi LAN",
                                    active = state.playMode.isLan,
                                    onClick = {
                                        if (!state.playMode.isLan) {
                                            viewModel.setPlayMode(PlayMode.LAN_HOST)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_wifi_lan")
                                )
                            }
                            Text(
                                text = state.playMode.subtitle,
                                color = Slate300,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                        }

                        // Mode-Specific Seat / Token Color / LAN Lobby Controls
                        when {
                            state.playMode == PlayMode.SOLO -> {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val myColor = state.seatConfigs.firstOrNull()?.tokenColor ?: TokenColor.RED
                                    val takenColors = state.seatConfigs.take(state.playerCount).map { it.tokenColor }.toSet()
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SectionLabel("YOUR TOKEN COLOR")
                                        Text(
                                            text = myColor.label,
                                            color = BronzeGoldTrim,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    TokenColorSwatchGrid(
                                        selectedColor = myColor,
                                        takenColors = takenColors,
                                        onSelect = { color -> viewModel.selectSeatColor(0, color) },
                                        testTagPrefix = "color_swatch"
                                    )
                                }
                            }
                            state.playMode == PlayMode.PASS_AND_PLAY -> {
                                PassAndPlaySeatRosterSection(
                                    state = state,
                                    viewModel = viewModel
                                )
                            }
                            state.playMode.isLan -> {
                                LanLobbySection(
                                    state = state,
                                    viewModel = viewModel
                                )
                            }
                        }

                        // Host / Local Match Configuration Controls (hidden for remote clients who follow Host's rules)
                        val showBoardConfig = !state.playMode.isRemoteClient
                        if (showBoardConfig) {
                        // Expansion Mode Selector (2x2 Grid)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("EXPANSION MODE")
                                val defaultVpWithVariants = TradersRulesEngine.defaultVpTarget(
                                    state.expansionMode,
                                    state.tradersConfig
                                )
                                Text(
                                    text = if (state.tradersConfig.enableHarbormaster) {
                                        "Default $defaultVpWithVariants VP (+1 Harbormaster)"
                                    } else {
                                        "Default $defaultVpWithVariants VP"
                                    },
                                    color = BronzeGoldTrim,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ExpansionModeCard(
                                    mode = ExpansionMode.BASE,
                                    active = state.expansionMode == ExpansionMode.BASE,
                                    onClick = { viewModel.setExpansionMode(ExpansionMode.BASE) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("expansion_mode_base")
                                )
                                ExpansionModeCard(
                                    mode = ExpansionMode.SEAFARERS,
                                    active = state.expansionMode == ExpansionMode.SEAFARERS,
                                    onClick = { viewModel.setExpansionMode(ExpansionMode.SEAFARERS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("expansion_mode_seafarers")
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ExpansionModeCard(
                                    mode = ExpansionMode.CITIES_AND_KNIGHTS,
                                    active = state.expansionMode == ExpansionMode.CITIES_AND_KNIGHTS,
                                    onClick = { viewModel.setExpansionMode(ExpansionMode.CITIES_AND_KNIGHTS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("expansion_mode_cities_and_knights")
                                )
                                ExpansionModeCard(
                                    mode = ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS,
                                    active = state.expansionMode == ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS,
                                    onClick = { viewModel.setExpansionMode(ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("expansion_mode_seafarers_cities_and_knights")
                                )
                            }
                            Text(
                                text = state.expansionMode.subtitle,
                                color = Slate300,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                        }

                        // Conditional Seafarers Scenario Selector (2-column grid for all 6 official scenarios)
                        AnimatedVisibility(
                            visible = state.expansionMode.hasSeafarers,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SectionLabel("SEAFARERS ARCHIPELAGO MAP")
                                val scenarioRows = SeafarersScenario.entries.chunked(2)
                                scenarioRows.forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        rowItems.forEach { scen ->
                                            val active = state.seafarersScenario == scen
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .heightIn(min = 48.dp)
                                                    .clip(AncientShapes.Button)
                                                    .background(
                                                        if (active) ObsidianMatteSelected else ObsidianMatteRaised
                                                    )
                                                    .border(
                                                        width = if (active) 1.4.dp else 1.dp,
                                                        color = if (active) BronzeHairlineBright else BronzeHairlineDim,
                                                        shape = AncientShapes.Button
                                                    )
                                                    .clickable { viewModel.setSeafarersScenario(scen) }
                                                    .testTag("opt_scenario_${scen.name.lowercase()}")
                                                    .padding(horizontal = 9.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                                            ) {
                                                AncientGlyphIcon(
                                                    glyph = scen.glyph,
                                                    tint = if (active) BronzeGoldTrim else Slate400,
                                                    size = 15.dp
                                                )
                                                Text(
                                                    text = scen.title,
                                                    color = if (active) Amber200 else Slate300,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                                                    lineHeight = 13.5.sp,
                                                    maxLines = 2
                                                )
                                            }
                                        }
                                        if (rowItems.size == 1) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                                Text(
                                    text = state.seafarersScenario.subtitle,
                                    color = Slate300,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        // Modular Traders & Barbarians Variants (composable across Base, Seafarers, C&K)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("TRADERS & BARBARIANS VARIANTS")
                                val activeCount = state.tradersConfig.activeLabels().size
                                Text(
                                    text = if (activeCount == 0) "Optional Mix-Ins" else "$activeCount Active",
                                    color = if (activeCount > 0) SeaTeal200 else Slate400,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            TradersVariantToggleCard(
                                title = "Harbormaster",
                                subtitle = "+2 VP at 3+ Harbor Pts (1/Settlement, 2/City on ports) · +1 VP goal",
                                glyph = AncientGlyph.HARBOR_PORT,
                                active = state.tradersConfig.enableHarbormaster,
                                accentColor = BronzeGoldTrim,
                                onClick = { viewModel.toggleHarbormaster() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_harbormaster")
                            )
                            TradersVariantToggleCard(
                                title = "Catan Event Cards",
                                subtitle = "36-card 2d6 deck + New Year reshuffle · Events resolve before production",
                                glyph = AncientGlyph.EVENT_CARD,
                                active = state.tradersConfig.enableEventCards,
                                accentColor = Amber300,
                                onClick = { viewModel.toggleEventCards() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_event_cards")
                            )
                            TradersVariantToggleCard(
                                title = "Fishermen of Catan",
                                subtitle = "Lake (2,3,11,12) + 6 coastal Fishing Grounds · Discrete tokens & Old Boot",
                                glyph = AncientGlyph.FISH,
                                active = state.tradersConfig.enableFishermen,
                                accentColor = SeaTeal400,
                                onClick = { viewModel.toggleFishermen() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_fishermen")
                            )
                            val friendlyThreshold = TradersRulesEngine.friendlyRobberThreshold(state.expansionMode)
                            TradersVariantToggleCard(
                                title = "Friendly Robber",
                                subtitle = "Protects rivals at ≤$friendlyThreshold visible VP from Robber & Pirate · 7-discards unchanged",
                                glyph = AncientGlyph.SHIELD,
                                active = state.tradersConfig.enableFriendlyRobber,
                                accentColor = Emerald400,
                                onClick = { viewModel.toggleFriendlyRobber() },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("toggle_friendly_robber")
                            )
                        }

                        // Row 1: Players & AI Speed
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionLabel("PLAYERS")
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SetupOptionSlab(
                                        text = "3 Players",
                                        active = state.playerCount == 3,
                                        onClick = { viewModel.setPlayerCount(3) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("opt_players_3")
                                    )
                                    SetupOptionSlab(
                                        text = "4 Players",
                                        active = state.playerCount == 4,
                                        onClick = { viewModel.setPlayerCount(4) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("opt_players_4")
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionLabel("GAME PACE")
                                    Text(
                                        text = state.aiSpeed.subtitle,
                                        color = BronzeGoldTrim,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Spacer(modifier = Modifier.height(5.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SetupOptionSlab(
                                        text = "Normal",
                                        active = state.aiSpeed == AiSpeed.NORMAL,
                                        onClick = { viewModel.setAiSpeed(AiSpeed.NORMAL) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("opt_speed_normal")
                                    )
                                    SetupOptionSlab(
                                        text = "Fast",
                                        active = state.aiSpeed == AiSpeed.FAST,
                                        onClick = { viewModel.setAiSpeed(AiSpeed.FAST) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("opt_speed_fast")
                                    )
                                }
                            }
                        }

                        // AI Difficulty Selector (Locked once match starts)
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("AI DIFFICULTY")
                                Text(
                                    text = state.aiDifficulty.title,
                                    color = BronzeGoldTrim,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AiDifficulty.entries.forEach { tier ->
                                    SetupOptionSlab(
                                        text = tier.label,
                                        active = state.aiDifficulty == tier,
                                        onClick = { viewModel.setAiDifficulty(tier) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("opt_diff_${tier.name.lowercase()}")
                                    )
                                }
                            }
                            Text(
                                text = state.aiDifficulty.description,
                                color = Slate300,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                lineHeight = 14.sp
                            )
                        }

                        // Victory Point Target (auto-adjusted per expansion, still customizable)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionLabel("VICTORY POINT TARGET")
                            Spacer(modifier = Modifier.height(5.dp))
                            val hmOffset = if (state.tradersConfig.enableHarbormaster) 1 else 0
                            val vpOptions = when (state.expansionMode) {
                                ExpansionMode.BASE -> listOf(
                                    (8 + hmOffset) to "${8 + hmOffset} VP (Quick)",
                                    (10 + hmOffset) to "${10 + hmOffset} VP (Default)",
                                    (12 + hmOffset) to "${12 + hmOffset} VP (Long)"
                                )
                                ExpansionMode.SEAFARERS, ExpansionMode.CITIES_AND_KNIGHTS -> listOf(
                                    (10 + hmOffset) to "${10 + hmOffset} VP (Quick)",
                                    (13 + hmOffset) to "${13 + hmOffset} VP (Default)",
                                    (15 + hmOffset) to "${15 + hmOffset} VP (Epic)"
                                )
                                ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS -> listOf(
                                    (12 + hmOffset) to "${12 + hmOffset} VP (Quick)",
                                    (14 + hmOffset) to "${14 + hmOffset} VP (Default)",
                                    (16 + hmOffset) to "${16 + hmOffset} VP (Epic)"
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                vpOptions.forEach { (vp, label) ->
                                    SetupOptionSlab(
                                        text = label,
                                        active = state.vpTarget == vp,
                                        onClick = { viewModel.setVpTarget(vp) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("opt_vp_$vp")
                                    )
                                }
                            }
                        }

                        // Board Randomizer: Individual Layer Toggles
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val config = state.randomizerConfig
                            SectionLabel("BOARD RANDOMIZER")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                LayerToggleSlab(
                                    glyph = AncientGlyph.HEX_GRID,
                                    label = "Hexes",
                                    statusText = if (config.randomizeHexes) "Random" else "Classic",
                                    active = config.randomizeHexes,
                                    onClick = { viewModel.toggleRandomizeHexes() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("toggle_rand_hexes")
                                )
                                LayerToggleSlab(
                                    glyph = AncientGlyph.TOKEN_NUMBER,
                                    label = "Numbers",
                                    statusText = if (config.randomizeNumbers) "Random" else "Spiral",
                                    active = config.randomizeNumbers,
                                    onClick = { viewModel.toggleRandomizeNumbers() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("toggle_rand_numbers")
                                )
                                LayerToggleSlab(
                                    glyph = AncientGlyph.HARBOR_PORT,
                                    label = "Ports",
                                    statusText = if (config.randomizePorts) "Random" else "Classic",
                                    active = config.randomizePorts,
                                    onClick = { viewModel.toggleRandomizePorts() },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("toggle_rand_ports")
                                )
                            }

                            AnimatedVisibility(
                                visible = config.randomizeNumbers,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val balanced = config.preventAdjacentHotNumbers
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(AncientShapes.Button)
                                        .background(if (balanced) ObsidianMatteSelected else ObsidianMatteRaised)
                                        .border(
                                            width = 1.dp,
                                            color = if (balanced) BronzeHairlineBright else BronzeHairlineDim,
                                            shape = AncientShapes.Button
                                        )
                                        .clickable { viewModel.togglePreventAdjacentHotNumbers() }
                                        .testTag("toggle_balanced_numbers")
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        AncientGlyphIcon(
                                            glyph = AncientGlyph.BALANCE_SCALES,
                                            tint = if (balanced) BronzeGoldTrim else Slate400,
                                            size = 16.dp
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Prevent Adjacent 6s & 8s",
                                                color = if (balanced) Amber200 else Slate300,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = if (balanced) {
                                                    "Balanced odds — red tokens never touch"
                                                } else {
                                                    "Unrestricted — 6s & 8s may be adjacent"
                                                },
                                                color = if (balanced) Amber200.copy(alpha = 0.78f) else Slate400,
                                                fontSize = 9.5.sp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(AncientShapes.Micro)
                                            .background(if (balanced) Amber400 else ObsidianMatteDeep)
                                            .border(
                                                width = 1.dp,
                                                color = if (balanced) BronzeGoldTrim else BronzeHairlineDim,
                                                shape = AncientShapes.Micro
                                            )
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = if (balanced) "ON" else "OFF",
                                            color = if (balanced) Slate950 else Slate400,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.6.sp
                                        )
                                    }
                                }
                            }
                        }

                        } // end if (showBoardConfig)

    // Local Save / Resume Section & Start Match CTA
    if (includeLaunchFooter) {
        SetupLaunchFooter(
            state = state,
            viewModel = viewModel,
            compactHorizontal = false
        )
    } else if (state.savedSlots.isNotEmpty() && !state.playMode.isRemoteClient) {
        LocalSavesButton(
            savedCount = state.savedSlots.size,
            onClick = { viewModel.openModal(ActiveModal.SaveLoad) }
        )
    }
}

@Composable
private fun LocalSavesButton(
    savedCount: Int,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(AncientShapes.Button)
            .background(ObsidianMatteRaised)
            .border(1.dp, BronzeHairline, AncientShapes.Button)
            .clickable(onClick = onClick)
            .testTag("setup_open_saves_button")
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        AncientGlyphIcon(
            glyph = AncientGlyph.ALMANAC,
            tint = BronzeGoldTrim,
            size = 15.dp
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "Local Saves ($savedCount)",
            color = Amber200,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Black
        )
    }
}

@Composable
private fun SetupLaunchFooter(
    state: AppUiState,
    viewModel: GameViewModel,
    compactHorizontal: Boolean,
    modifier: Modifier = Modifier
) {
    val autoSave = if (!state.playMode.isRemoteClient) {
        state.savedSlots.firstOrNull { it.isAutoSave }
    } else null
    val isLanReadyToStart = state.playMode == PlayMode.LAN_HOST && state.lanState.status == LanStatus.HOSTING
    val isLocalStart = !state.playMode.isLan
    val hasPrimaryCta = isLanReadyToStart || isLocalStart

    if (compactHorizontal) {
        if (autoSave == null && !hasPrimaryCta) return
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (autoSave != null) {
                val phaseShort = if (autoSave.phase == GamePhase.SETUP) "Setup" else "T${autoSave.turnNumber}"
                Row(
                    modifier = Modifier
                        .weight(if (hasPrimaryCta) 0.44f else 1f)
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteSelected)
                        .border(1.2.dp, Emerald400, AncientShapes.Button)
                        .clickable { viewModel.resumeAutoSave() }
                        .testTag("resume_autosave_button")
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.SCROLL,
                        tint = Emerald400,
                        size = 15.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = "Resume",
                            color = Slate100,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${autoSave.expansionMode.shortLabel} • $phaseShort",
                            color = Emerald400,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (isLanReadyToStart) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(Emerald500)
                        .border(1.2.dp, Emerald400, AncientShapes.Button)
                        .clickable { viewModel.startLanMatch() }
                        .testTag("lan_start_match_button")
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.TEMPLE,
                        tint = Slate950,
                        size = 16.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start LAN Match",
                        color = Slate950,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (isLocalStart) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(Amber400)
                        .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                        .clickable { viewModel.startNewMatch(usePreviewBoard = true) }
                        .testTag("start_game_button")
                        .padding(vertical = 10.dp, horizontal = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.TEMPLE,
                        tint = Slate950,
                        size = 16.dp
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (state.playMode == PlayMode.PASS_AND_PLAY) {
                            "Start Pass & Play"
                        } else {
                            "Settle Island"
                        },
                        color = Slate950,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    // Portrait stacked launch controls
    if (autoSave != null) {
        val phaseLabel = if (autoSave.phase == GamePhase.SETUP) "Setup" else "Turn ${autoSave.turnNumber}"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(AncientShapes.Button)
                .background(ObsidianMatteSelected)
                .border(1.2.dp, Emerald400, AncientShapes.Button)
                .clickable { viewModel.resumeAutoSave() }
                .testTag("resume_autosave_button")
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AncientGlyphIcon(
                    glyph = AncientGlyph.SCROLL,
                    tint = Emerald400,
                    size = 16.dp
                )
                Column {
                    Text(
                        text = "Resume Auto-Save",
                        color = Slate100,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                    Text(
                        text = "${autoSave.expansionMode.shortLabel} • $phaseLabel • ${autoSave.playerCount}P • ${autoSave.difficulty.label} • ${autoSave.humanVp}/${autoSave.vpTarget} VP",
                        color = Slate300,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Micro)
                    .background(Emerald500)
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "RESUME",
                    color = Slate950,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }

    if (state.savedSlots.isNotEmpty() && !state.playMode.isRemoteClient) {
        LocalSavesButton(
            savedCount = state.savedSlots.size,
            onClick = { viewModel.openModal(ActiveModal.SaveLoad) }
        )
    }

    // Start Match CTA Slab (Burnished Matte Bronze)
    if (isLanReadyToStart) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(AncientShapes.Button)
                .background(Emerald500)
                .border(1.2.dp, Emerald400, AncientShapes.Button)
                .clickable { viewModel.startLanMatch() }
                .testTag("lan_start_match_button")
                .padding(vertical = 13.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.TEMPLE,
                tint = Slate950,
                size = 17.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Start Wi-Fi LAN Match",
                color = Slate950,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp
            )
        }
    } else if (isLocalStart) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(AncientShapes.Button)
                .background(Amber400)
                .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                .clickable { viewModel.startNewMatch(usePreviewBoard = true) }
                .testTag("start_game_button")
                .padding(vertical = 13.dp, horizontal = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.TEMPLE,
                tint = Slate950,
                size = 17.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (state.playMode == PlayMode.PASS_AND_PLAY) {
                    "Start Pass & Play Match"
                } else {
                    "Settle the Island of Catan"
                },
                color = Slate950,
                fontSize = 15.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp
            )
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Slate400,
        fontSize = 10.sp,
        fontWeight = FontWeight.Black,
        letterSpacing = 1.1.sp
    )
}

@Composable
private fun SetupOptionSlab(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) ObsidianMatteSelected else ObsidianMatteRaised
    val borderColor = if (active) BronzeHairlineBright else BronzeHairlineDim
    val textColor = if (active) Amber200 else Slate300

    Box(
        modifier = modifier
            .heightIn(min = 38.dp)
            .clip(AncientShapes.Button)
            .background(bgColor)
            .border(1.dp, borderColor, AncientShapes.Button)
            .clickable(onClick = onClick)
            .padding(vertical = 9.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = textColor,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun LayerToggleSlab(
    glyph: AncientGlyph,
    label: String,
    statusText: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) ObsidianMatteSelected else ObsidianMatteRaised
    val borderColor = if (active) BronzeHairlineBright else BronzeHairlineDim
    val primaryColor = if (active) Amber200 else Slate300
    val subColor = if (active) BronzeGoldTrim else Slate400

    Column(
        modifier = modifier
            .heightIn(min = 50.dp)
            .clip(AncientShapes.Button)
            .background(bgColor)
            .border(1.dp, borderColor, AncientShapes.Button)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = if (active) BronzeGoldTrim else Slate400,
                size = 13.dp
            )
            Text(
                text = label,
                color = primaryColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
        Text(
            text = statusText,
            color = subColor,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun ExpansionModeCard(
    mode: ExpansionMode,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) ObsidianMatteSelected else ObsidianMatteRaised
    val borderColor = if (active) BronzeHairlineBright else BronzeHairlineDim
    val glyph = when (mode) {
        ExpansionMode.BASE -> AncientGlyph.ISLAND
        ExpansionMode.SEAFARERS -> AncientGlyph.SHIP
        ExpansionMode.CITIES_AND_KNIGHTS -> AncientGlyph.HELMET
        ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS -> AncientGlyph.METROPOLIS
    }
    Column(
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(AncientShapes.Button)
            .background(bgColor)
            .border(if (active) 1.3.dp else 1.dp, borderColor, AncientShapes.Button)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = if (active) BronzeGoldTrim else Slate400,
                size = 14.dp
            )
            Text(
                text = mode.title,
                color = if (active) Amber200 else Slate300,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
        }
        Text(
            text = "${mode.defaultVp} VP Default",
            color = if (active) BronzeGoldTrim else Slate400,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
private fun TradersVariantToggleCard(
    title: String,
    subtitle: String,
    glyph: AncientGlyph,
    active: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) SeaTeal900.copy(alpha = 0.55f) else ObsidianMatteRaised
    val borderColor = if (active) accentColor.copy(alpha = 0.85f) else BronzeHairlineDim
    Row(
        modifier = modifier
            .heightIn(min = 54.dp)
            .clip(AncientShapes.Button)
            .background(bgColor)
            .border(if (active) 1.4.dp else 1.dp, borderColor, AncientShapes.Button)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .clip(AncientShapes.Small)
                .background(if (active) accentColor.copy(alpha = 0.22f) else ObsidianMatteDeep)
                .border(1.dp, if (active) accentColor else BronzeHairlineDim, AncientShapes.Small)
                .padding(7.dp),
            contentAlignment = Alignment.Center
        ) {
            AncientGlyphIcon(
                glyph = glyph,
                tint = if (active) accentColor else Slate400,
                size = 18.dp
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = title,
                color = if (active) Amber200 else Slate100,
                fontSize = 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                color = if (active) Slate100.copy(alpha = 0.86f) else Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 13.sp,
                maxLines = 2
            )
        }
        Box(
            modifier = Modifier
                .clip(AncientShapes.Small)
                .background(if (active) accentColor.copy(alpha = 0.24f) else ObsidianMatteDeep)
                .border(1.dp, if (active) accentColor else BronzeHairlineDim, AncientShapes.Small)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (active) "ON" else "OFF",
                color = if (active) accentColor else Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}


