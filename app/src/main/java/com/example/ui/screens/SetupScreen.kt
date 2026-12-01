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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ActiveModal
import com.example.model.AiDifficulty
import com.example.model.AiSpeed
import com.example.model.AncientGlyph
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.GeminiAiStatus
import com.example.model.LanStatus
import com.example.model.OnlineConnectionStatus
import com.example.model.PlayMode
import com.example.model.SeafarersScenario
import com.example.model.TokenColor
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.GameModalHost
import com.example.ui.components.HexBoardCanvas
import com.example.ui.components.LanLobbySection
import com.example.ui.components.OnlineLobbyHubSection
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianMatteDeep)
    ) {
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
                // Carved Matte Obsidian & Hairline Bronze Crest Banner
                Surface(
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
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "CATAN",
                                    fontFamily = CinzelFontFamily,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 28.sp,
                                    color = BronzeGoldTrim,
                                    letterSpacing = 3.0.sp
                                )
                                Text(
                                    text = "Trade • Build • Settle the Island",
                                    color = Slate300,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(AncientShapes.Button)
                                    .background(ObsidianMatteRaised)
                                    .border(1.dp, BronzeHairline, AncientShapes.Button)
                                    .clickable { viewModel.openModal(ActiveModal.Rules) }
                                    .testTag("setup_rules_button")
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.ALMANAC,
                                    tint = BronzeGoldTrim,
                                    size = 15.dp,
                                    contentDescription = "Almanac"
                                )
                                Text(
                                    text = "Almanac",
                                    color = Amber200,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                // Live Island Preview Slab
                Surface(
                    shape = AncientShapes.Panel,
                    color = ObsidianMattePanel,
                    border = BorderStroke(1.dp, BronzeHairline),
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.1.sp
                                )
                                Text(
                                    text = state.randomizerConfig.describe(),
                                    color = Slate300,
                                    fontSize = 11.sp
                                )
                            }
                            val hasRand = state.randomizerConfig.hasAnyRandomization && !state.playMode.isRemoteClient
                            Button(
                                onClick = { viewModel.rerollPreview() },
                                enabled = hasRand,
                                shape = AncientShapes.Button,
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
                                modifier = Modifier.testTag("reroll_preview_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    AncientGlyphIcon(
                                        glyph = if (hasRand) AncientGlyph.DICE else AncientGlyph.TEMPLE,
                                        tint = if (hasRand) Slate950 else Slate400,
                                        size = 14.dp
                                    )
                                    Text(
                                        text = if (hasRand) "Re-roll" else "Classic",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(AncientShapes.Panel)
                                .border(1.dp, BronzeHairline, AncientShapes.Panel),
                            contentAlignment = Alignment.Center
                        ) {
                            HexBoardCanvas(
                                board = state.previewBoard,
                                isPreview = true,
                                modifier = Modifier
                                    .widthIn(max = 380.dp)
                                    .fillMaxWidth()
                                    .testTag("preview_board_canvas")
                            )
                        }
                    }
                }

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
                        // Play Mode Selector (2x2 Grid: Solo / Pass & Play / Wi-Fi LAN / Online)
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
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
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
                                SetupOptionSlab(
                                    text = "Online",
                                    active = state.playMode.isOnline,
                                    onClick = {
                                        if (!state.playMode.isOnline) {
                                            viewModel.setPlayMode(PlayMode.ONLINE_HOST)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("mode_online")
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

                        // Mode-Specific Seat / Token Color / LAN / Online Lobby Controls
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
                            state.playMode.isOnline -> {
                                OnlineLobbyHubSection(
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
                                Text(
                                    text = "Default ${state.expansionMode.defaultVp} VP",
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

                        // Hybrid Gemini Tactical AI Toggle + Live Status
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            val geminiEnabled = state.geminiAiEnabled
                            val (statusLabel, statusColor) = when (val st = state.geminiAiStatus) {
                                GeminiAiStatus.Disabled -> "OFF" to Slate400
                                GeminiAiStatus.Ready -> "READY" to Emerald400
                                is GeminiAiStatus.Thinking -> "THINKING" to Amber300
                                is GeminiAiStatus.Error -> "ERROR" to Rose400
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionLabel("GEMINI TACTICAL AI")
                                Text(
                                    text = "FLASH-LITE HYBRID • $statusLabel",
                                    color = statusColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(AncientShapes.Button)
                                    .background(if (geminiEnabled) ObsidianMatteSelected else ObsidianMatteDeep)
                                    .border(
                                        width = 1.dp,
                                        color = if (geminiEnabled) BronzeGoldTrim else BronzeHairlineDim,
                                        shape = AncientShapes.Button
                                    )
                                    .clickable { viewModel.toggleGeminiAiEnabled() }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("opt_gemini_ai_toggle"),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (geminiEnabled) "Gemini AI Opponents: Enabled" else "Gemini AI Opponents: Off (Local Engine)",
                                        color = if (geminiEnabled) Amber200 else Slate300,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = "Handles setup, robber/pirate, table trades, and build priority across all difficulties.",
                                        color = Slate400,
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(AncientShapes.Small)
                                        .background(if (geminiEnabled) Emerald500 else ObsidianMatteRaised)
                                        .border(
                                            width = 1.dp,
                                            color = if (geminiEnabled) Emerald400 else BronzeHairlineDim,
                                            shape = AncientShapes.Small
                                        )
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (geminiEnabled) "ON" else "OFF",
                                        color = if (geminiEnabled) ObsidianMatteDeep else Slate300,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                }
                            }
                            val errStatus = state.geminiAiStatus as? GeminiAiStatus.Error
                            if (errStatus != null) {
                                Text(
                                    text = "Last status: ${errStatus.message}",
                                    color = Rose400,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 13.sp
                                )
                            }
                        }

                        // Victory Point Target (auto-adjusted per expansion, still customizable)
                        Column(modifier = Modifier.fillMaxWidth()) {
                            SectionLabel("VICTORY POINT TARGET")
                            Spacer(modifier = Modifier.height(5.dp))
                            val vpOptions = when (state.expansionMode) {
                                ExpansionMode.BASE -> listOf(
                                    8 to "8 VP (Quick)",
                                    10 to "10 VP (Default)",
                                    12 to "12 VP (Long)"
                                )
                                ExpansionMode.SEAFARERS, ExpansionMode.CITIES_AND_KNIGHTS -> listOf(
                                    10 to "10 VP (Quick)",
                                    13 to "13 VP (Default)",
                                    15 to "15 VP (Epic)"
                                )
                                ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS -> listOf(
                                    12 to "12 VP (Quick)",
                                    14 to "14 VP (Default)",
                                    16 to "16 VP (Epic)"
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

                        // Local Save / Resume Section (shown for local Solo / Pass & Play modes)
                        val autoSave = if (!state.playMode.isRemoteClient && !state.playMode.isOnline) {
                            state.savedSlots.firstOrNull { it.isAutoSave }
                        } else null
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

                        if (state.savedSlots.isNotEmpty() && !state.playMode.isRemoteClient && !state.playMode.isOnline) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(AncientShapes.Button)
                                    .background(ObsidianMatteRaised)
                                    .border(1.dp, BronzeHairline, AncientShapes.Button)
                                    .clickable { viewModel.openModal(ActiveModal.SaveLoad) }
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
                                    text = "Local Saves (${state.savedSlots.size})",
                                    color = Amber200,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }

                        // Start Match CTA Slab (Burnished Matte Bronze)
                        if (state.playMode == PlayMode.LAN_HOST && state.lanState.status == LanStatus.HOSTING) {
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
                        } else if (state.playMode == PlayMode.ONLINE_HOST &&
                            state.onlineState.status == OnlineConnectionStatus.IN_LOBBY &&
                            state.onlineState.activeRoom != null
                        ) {
                            val canStart = state.onlineState.activeRoom.canHostStartMatch
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(AncientShapes.Button)
                                    .background(if (canStart) Emerald500 else ObsidianMatteRaised)
                                    .border(
                                        1.2.dp,
                                        if (canStart) Emerald400 else BronzeHairlineDim,
                                        AncientShapes.Button
                                    )
                                    .clickable(enabled = canStart) { viewModel.startOnlineMatch() }
                                    .testTag("online_start_match_button")
                                    .padding(vertical = 13.dp, horizontal = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AncientGlyphIcon(
                                    glyph = AncientGlyph.HARBOR_PORT,
                                    tint = if (canStart) Slate950 else Slate400,
                                    size = 17.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (canStart) "Start Online Match" else "Configure Seats to Start",
                                    color = if (canStart) Slate950 else Slate400,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.4.sp
                                )
                            }
                        } else if (!state.playMode.isLan && !state.playMode.isOnline) {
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
                }
            }
        }

        // Modals (e.g. Rules modal opened from Setup screen)
        GameModalHost(state = state, viewModel = viewModel)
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

