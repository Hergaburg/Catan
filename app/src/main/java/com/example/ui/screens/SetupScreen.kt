package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.ActiveModal
import com.example.model.AncientGlyph
import com.example.model.GamePhase
import com.example.model.LanStatus
import com.example.model.PlayMode
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.GameModalHost
import com.example.ui.components.HexBoardCanvas
import com.example.ui.haptics.TactilePulse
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
import com.example.ui.theme.LoraFontFamily
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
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

    var selectedTab by rememberSaveable { mutableStateOf(SetupTab.PLAY) }
    var isPreviewExpanded by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = state.activeModal != null || isPreviewExpanded) {
        when {
            state.activeModal != null -> viewModel.closeModal()
            isPreviewExpanded -> isPreviewExpanded = false
        }
    }

    // Remote LAN guests follow the Host's expansion/rules config — lock cleanly onto the Play tab
    LaunchedEffect(state.playMode.isRemoteClient) {
        if (state.playMode.isRemoteClient && selectedTab != SetupTab.PLAY) {
            selectedTab = SetupTab.PLAY
        }
    }

    val selectTab: (SetupTab) -> Unit = { target ->
        if (target != selectedTab && (!state.playMode.isRemoteClient || target == SetupTab.PLAY)) {
            haptics.perform(TactilePulse.STONE_TAP)
            selectedTab = target
        }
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
                        .weight(0.44f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SetupCrestBanner(
                        state = state,
                        viewModel = viewModel,
                        compact = true
                    )
                    SetupPreviewSlab(
                        state = state,
                        viewModel = viewModel,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    SetupLaunchFooterCompact(
                        state = state,
                        viewModel = viewModel
                    )
                }

                // Right Pane: 3-Tab Switcher + Scrollable Active Tab + Summary Strip
                Column(
                    modifier = Modifier
                        .weight(0.56f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SetupTabBar(
                        state = state,
                        selectedTab = selectedTab,
                        onSelectTab = selectTab
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        shape = AncientShapes.Panel,
                        color = ObsidianMattePanel,
                        border = BorderStroke(1.dp, BronzeHairlineDim),
                        shadowElevation = 6.dp
                    ) {
                        SetupActiveTabContent(
                            selectedTab = selectedTab,
                            state = state,
                            viewModel = viewModel
                        )
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = AncientShapes.Panel,
                        color = ObsidianMattePanel,
                        border = BorderStroke(1.dp, BronzeHairlineDim)
                    ) {
                        ActiveSettingsSummaryStrip(
                            state = state,
                            selectedTab = selectedTab,
                            onJumpToTab = selectTab,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        } else {
            // Portrait Layout: Compact Top Chrome + Collapsible Preview + 3-Tab Body + Sticky Launch Dock
            Column(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(
                            WindowInsets.safeDrawing.only(
                                WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        modifier = Modifier
                            .widthIn(max = 560.dp)
                            .fillMaxSize(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SetupCrestBanner(
                            state = state,
                            viewModel = viewModel,
                            compact = false
                        )

                        CollapsibleIslandPreviewHeader(
                            state = state,
                            viewModel = viewModel,
                            expanded = isPreviewExpanded,
                            onToggleExpanded = {
                                haptics.perform(TactilePulse.STONE_TAP)
                                isPreviewExpanded = !isPreviewExpanded
                            }
                        )

                        SetupTabBar(
                            state = state,
                            selectedTab = selectedTab,
                            onSelectTab = selectTab
                        )

                        // Scrollable Active Tab Card
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = AncientShapes.Panel,
                            color = ObsidianMattePanel,
                            border = BorderStroke(1.dp, BronzeHairlineDim),
                            shadowElevation = 6.dp
                        ) {
                            SetupActiveTabContent(
                                selectedTab = selectedTab,
                                state = state,
                                viewModel = viewModel
                            )
                        }
                    }
                }

                // Always-Accessible Sticky Bottom Launch Dock (Summary Chips + Resume + Start)
                StickySetupLaunchDock(
                    state = state,
                    viewModel = viewModel,
                    selectedTab = selectedTab,
                    onJumpToTab = selectTab
                )
            }
        }

        // Modals (Almanac / Save & Load opened from Setup screen)
        GameModalHost(state = state, viewModel = viewModel)
    }
}

@Composable
private fun SetupActiveTabContent(
    selectedTab: SetupTab,
    state: AppUiState,
    viewModel: GameViewModel
) {
    AnimatedContent(
        targetState = selectedTab,
        transitionSpec = {
            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(130))
        },
        label = "setupActiveTabContent"
    ) { tab ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(13.dp)
        ) {
            when (tab) {
                SetupTab.PLAY -> PlaySetupTabContent(state = state, viewModel = viewModel)
                SetupTab.EXPANSIONS -> ExpansionsSetupTabContent(state = state, viewModel = viewModel)
                SetupTab.RULES_AND_BOARD -> RulesAndBoardSetupTabContent(state = state, viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun SetupCrestBanner(
    state: AppUiState,
    viewModel: GameViewModel,
    compact: Boolean,
    modifier: Modifier = Modifier
) {
    val showSavesPill = state.savedSlots.isNotEmpty() && !state.playMode.isRemoteClient

    // Candlelit Tavern Catan Hero Banner with Carved Serif Title & Obsidian Controls
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Modal,
        color = ObsidianMattePanel,
        border = BorderStroke(1.5.dp, BronzeHairlineBright),
        shadowElevation = 6.dp
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (compact) 78.dp else 98.dp)
        ) {
            val isWideBanner = maxWidth >= 460.dp
            val titleFontSize = when {
                maxWidth < 300.dp -> 17.sp
                compact -> 20.sp
                else -> 24.sp
            }
            val titleTracking = when {
                maxWidth < 300.dp -> 1.4.sp
                compact -> 2.0.sp
                else -> 2.6.sp
            }
            val controlHeight = if (compact) 38.dp else 40.dp

            Image(
                painter = painterResource(id = R.drawable.img_menu_hero_banner),
                contentDescription = "Classic Catan island panorama",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            // Pitch-obsidian scrim so the full title and obsidian controls stay crisp
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xD409070D),
                                Color(0x8A0B0810),
                                Color(0x450B0810)
                            )
                        )
                    )
            )

            val audioButton: @Composable () -> Unit = {
                Box(
                    modifier = Modifier
                        .size(controlHeight)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised.copy(alpha = 0.94f))
                        .border(1.dp, BronzeHairlineBright, AncientShapes.Button)
                        .clickable { viewModel.toggleSound() }
                        .testTag("setup_audio_button"),
                    contentAlignment = Alignment.Center
                ) {
                    AncientGlyphIcon(
                        glyph = if (state.soundEnabled) AncientGlyph.SOUND_ON else AncientGlyph.SOUND_OFF,
                        tint = if (state.soundEnabled) BronzeGoldTrim else Slate400,
                        size = 16.dp,
                        contentDescription = if (state.soundEnabled) "Mute sound" else "Enable sound"
                    )
                }
            }

            val secondaryPills: @Composable () -> Unit = {
                if (showSavesPill) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = controlHeight)
                            .clip(AncientShapes.Button)
                            .background(ObsidianMatteRaised.copy(alpha = 0.94f))
                            .border(1.dp, Emerald400.copy(alpha = 0.8f), AncientShapes.Button)
                            .clickable { viewModel.openModal(ActiveModal.SaveLoad) }
                            .testTag("setup_open_saves_button")
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.SCROLL,
                            tint = Emerald400,
                            size = 14.dp,
                            contentDescription = "Local Saves"
                        )
                        Text(
                            text = "Saves (${state.savedSlots.size})",
                            color = Slate100,
                            fontSize = if (compact) 10.sp else 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = controlHeight)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised.copy(alpha = 0.94f))
                        .border(1.dp, BronzeHairlineBright, AncientShapes.Button)
                        .clickable { viewModel.openModal(ActiveModal.CareerStats) }
                        .testTag("setup_career_stats_button")
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.TROPHY,
                        tint = BronzeGoldTrim,
                        size = 14.dp,
                        contentDescription = "Career Stats"
                    )
                    Text(
                        text = "Stats",
                        color = Amber200,
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }

                Row(
                    modifier = Modifier
                        .heightIn(min = controlHeight)
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteRaised.copy(alpha = 0.94f))
                        .border(1.dp, BronzeHairlineBright, AncientShapes.Button)
                        .clickable { viewModel.openModal(ActiveModal.Rules) }
                        .testTag("setup_rules_button")
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.ALMANAC,
                        tint = BronzeGoldTrim,
                        size = 14.dp,
                        contentDescription = "Almanac"
                    )
                    Text(
                        text = "Almanac",
                        color = Amber200,
                        fontSize = if (compact) 10.sp else 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1
                    )
                }
            }

            if (isWideBanner) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(
                            horizontal = if (compact) 12.dp else 14.dp,
                            vertical = if (compact) 9.dp else 12.dp
                        ),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CATAN",
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = titleFontSize,
                            color = Color(0xFFF4ECE0),
                            letterSpacing = titleTracking,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (!compact) {
                            Text(
                                text = "Trade • Build • Settle the Island",
                                fontFamily = LoraFontFamily,
                                color = Color(0xFFDCCFC0),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        audioButton()
                        secondaryPills()
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(
                            horizontal = if (compact) 11.dp else 14.dp,
                            vertical = if (compact) 8.dp else 10.dp
                        ),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        ) {
                            Text(
                                text = "CATAN",
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = titleFontSize,
                                color = Color(0xFFF4ECE0),
                                letterSpacing = titleTracking,
                                maxLines = 1,
                                softWrap = false
                            )
                            if (!compact) {
                                Text(
                                    text = "Trade • Build • Settle the Island",
                                    fontFamily = LoraFontFamily,
                                    color = Color(0xFFDCCFC0),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        audioButton()
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        secondaryPills()
                    }
                }
            }
        }
    }
}

@Composable
private fun SetupPreviewSlab(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    // Landscape Full Live Island Preview Slab
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel,
        border = BorderStroke(1.dp, BronzeHairline),
        shadowElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.1.sp,
                        maxLines = 1
                    )
                    Text(
                        text = state.randomizerConfig.describe(),
                        color = Slate300,
                        fontSize = 10.sp,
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
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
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
                        .heightIn(min = 38.dp)
                        .testTag("reroll_preview_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = if (hasRand) AncientGlyph.DICE else AncientGlyph.TEMPLE,
                            tint = if (hasRand) Slate950 else Slate400,
                            size = 13.dp
                        )
                        Text(
                            text = if (hasRand) "Re-roll" else "Classic",
                            fontWeight = FontWeight.Black,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(AncientShapes.Panel)
                    .border(1.dp, BronzeHairline, AncientShapes.Panel),
                contentAlignment = Alignment.Center
            ) {
                HexBoardCanvas(
                    board = state.previewBoard,
                    isPreview = true,
                    fillPreviewContainer = true,
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("preview_board_canvas")
                )
            }
        }
    }
}

@Composable
private fun SetupLaunchFooterCompact(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val autoSave = if (!state.playMode.isRemoteClient) {
        state.savedSlots.firstOrNull { it.isAutoSave }
    } else null
    val isLanReadyToStart = state.playMode == PlayMode.LAN_HOST && state.lanState.status == LanStatus.HOSTING
    val isLocalStart = !state.playMode.isLan
    val hasPrimaryCta = isLanReadyToStart || isLocalStart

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
}
