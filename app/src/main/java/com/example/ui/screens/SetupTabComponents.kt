package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AncientGlyph
import com.example.model.ExpansionMode
import com.example.model.GamePhase
import com.example.model.LanStatus
import com.example.model.PlayMode
import com.example.ui.components.AncientGlyphIcon
import com.example.ui.components.HexBoardCanvas
import com.example.ui.theme.Amber200
import com.example.ui.theme.Amber300
import com.example.ui.theme.Amber400
import com.example.ui.theme.AncientShapes
import com.example.ui.theme.BronzeGoldTrim
import com.example.ui.theme.BronzeHairline
import com.example.ui.theme.BronzeHairlineBright
import com.example.ui.theme.BronzeHairlineDim
import com.example.ui.theme.Emerald400
import com.example.ui.theme.Emerald500
import com.example.ui.theme.ObsidianMatteDeep
import com.example.ui.theme.ObsidianMattePanel
import com.example.ui.theme.ObsidianMatteRaised
import com.example.ui.theme.ObsidianMatteSelected
import com.example.ui.theme.OceanDeep
import com.example.ui.theme.SeaTeal200
import com.example.ui.theme.SeaTeal400
import com.example.ui.theme.SeaTeal900
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

enum class SetupTab(
    val title: String,
    val glyph: AncientGlyph,
    val testTag: String
) {
    PLAY(
        title = "Play",
        glyph = AncientGlyph.TEMPLE,
        testTag = "setup_tab_play"
    ),
    EXPANSIONS(
        title = "Expansions",
        glyph = AncientGlyph.COMPASS,
        testTag = "setup_tab_expansions"
    ),
    RULES_AND_BOARD(
        title = "Rules & Board",
        glyph = AncientGlyph.BALANCE_SCALES,
        testTag = "setup_tab_rules"
    )
}

@Composable
internal fun SetupTabBar(
    state: AppUiState,
    selectedTab: SetupTab,
    onSelectTab: (SetupTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRemoteClient = state.playMode.isRemoteClient
    val variantCount = state.tradersConfig.activeLabels().size
    val expansionShort = when (state.expansionMode) {
        ExpansionMode.BASE -> "Base"
        ExpansionMode.SEAFARERS -> "Seafarers"
        ExpansionMode.CITIES_AND_KNIGHTS -> "C&K"
        ExpansionMode.SEAFARERS_CITIES_AND_KNIGHTS -> "S+C&K"
    }
    val playBadge = when {
        state.playMode.isLan -> "LAN · ${state.playerCount}P"
        state.playMode == PlayMode.PASS_AND_PLAY -> "P&P · ${state.playerCount}P"
        else -> "Solo · ${state.playerCount}P"
    }
    val expansionsBadge = if (isRemoteClient) {
        "Host"
    } else if (variantCount > 0) {
        "$expansionShort +$variantCount"
    } else {
        expansionShort
    }
    val rulesBadge = if (isRemoteClient) "Host" else "${state.vpTarget} VP"

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel,
        border = BorderStroke(1.dp, BronzeHairlineDim),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SetupTab.entries.forEach { tab ->
                val active = selectedTab == tab
                val lockedByHost = isRemoteClient && tab != SetupTab.PLAY
                val badgeText = when (tab) {
                    SetupTab.PLAY -> playBadge
                    SetupTab.EXPANSIONS -> expansionsBadge
                    SetupTab.RULES_AND_BOARD -> rulesBadge
                }
                val hasVariantAccent = tab == SetupTab.EXPANSIONS && variantCount > 0 && !lockedByHost

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .clip(AncientShapes.Button)
                        .background(
                            when {
                                active -> ObsidianMatteSelected
                                lockedByHost -> ObsidianMatteDeep.copy(alpha = 0.55f)
                                else -> ObsidianMatteDeep
                            }
                        )
                        .border(
                            width = if (active) 1.3.dp else 0.8.dp,
                            color = when {
                                active -> BronzeHairlineBright
                                hasVariantAccent -> SeaTeal400.copy(alpha = 0.45f)
                                else -> BronzeHairlineDim.copy(alpha = 0.7f)
                            },
                            shape = AncientShapes.Button
                        )
                        .clickable(enabled = !lockedByHost) { onSelectTab(tab) }
                        .testTag(tab.testTag)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AncientGlyphIcon(
                            glyph = tab.glyph,
                            tint = when {
                                lockedByHost -> Slate400.copy(alpha = 0.5f)
                                active -> BronzeGoldTrim
                                else -> Slate400
                            },
                            size = 13.dp
                        )
                        Text(
                            text = tab.title,
                            color = when {
                                lockedByHost -> Slate400.copy(alpha = 0.55f)
                                active -> Amber200
                                else -> Slate300
                            },
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Black else FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .background(
                                when {
                                    lockedByHost -> ObsidianMatteRaised.copy(alpha = 0.5f)
                                    hasVariantAccent -> SeaTeal900.copy(alpha = 0.75f)
                                    active -> Amber400.copy(alpha = 0.2f)
                                    else -> ObsidianMatteRaised
                                }
                            )
                            .border(
                                width = 0.7.dp,
                                color = when {
                                    lockedByHost -> BronzeHairlineDim.copy(alpha = 0.4f)
                                    hasVariantAccent -> SeaTeal400.copy(alpha = 0.7f)
                                    active -> BronzeGoldTrim.copy(alpha = 0.65f)
                                    else -> BronzeHairlineDim.copy(alpha = 0.6f)
                                },
                                shape = AncientShapes.Micro
                            )
                            .padding(horizontal = 6.dp, vertical = 1.5.dp)
                    ) {
                        Text(
                            text = badgeText,
                            color = when {
                                lockedByHost -> Slate400.copy(alpha = 0.6f)
                                hasVariantAccent -> SeaTeal200
                                active -> Amber200
                                else -> Slate400
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun CollapsibleIslandPreviewHeader(
    state: AppUiState,
    viewModel: GameViewModel,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "previewChevronRotation"
    )
    val hasRand = state.randomizerConfig.hasAnyRandomization && !state.playMode.isRemoteClient

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = AncientShapes.Panel,
        color = ObsidianMattePanel,
        border = BorderStroke(1.dp, if (expanded) BronzeHairlineBright else BronzeHairline),
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Compact Header Row (always visible, tap anywhere on left/middle/chevron to expand)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clickable(onClick = onToggleExpanded)
                    .testTag("setup_preview_toggle")
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                // Miniature live board thumbnail
                Box(
                    modifier = Modifier
                        .size(width = 54.dp, height = 46.dp)
                        .clip(AncientShapes.Small)
                        .background(OceanDeep)
                        .border(1.dp, BronzeHairline, AncientShapes.Small),
                    contentAlignment = Alignment.Center
                ) {
                    HexBoardCanvas(
                        board = state.previewBoard,
                        isPreview = true,
                        fillPreviewContainer = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Board summary & expand affordance
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "ISLAND PREVIEW",
                            color = Amber300,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.0.sp,
                            maxLines = 1
                        )
                        Text(
                            text = if (expanded) "• Tap to hide" else "• Tap to expand",
                            color = Slate400,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = state.randomizerConfig.describe(),
                        color = Slate300,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Inline quick Re-roll action (works even while collapsed)
                Button(
                    onClick = { viewModel.rerollPreview() },
                    enabled = hasRand,
                    shape = AncientShapes.Button,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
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
                        .heightIn(min = 48.dp)
                        .testTag("reroll_preview_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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

                // Expand/Collapse indicator
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteRaised)
                        .border(0.8.dp, BronzeHairlineDim, AncientShapes.Small),
                    contentAlignment = Alignment.Center
                ) {
                    AncientGlyphIcon(
                        glyph = AncientGlyph.CHEVRON_DOWN,
                        tint = Amber200,
                        size = 13.dp,
                        contentDescription = if (expanded) "Collapse island preview" else "Expand island preview",
                        modifier = Modifier.rotate(chevronRotation)
                    )
                }
            }

            // Expandable Full Live Island Canvas
            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ) + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                        .clip(AncientShapes.Panel)
                        .border(1.dp, BronzeHairline, AncientShapes.Panel),
                    contentAlignment = Alignment.Center
                ) {
                    HexBoardCanvas(
                        board = state.previewBoard,
                        isPreview = true,
                        fillPreviewContainer = false,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .fillMaxWidth()
                            .testTag("preview_board_canvas")
                    )
                }
            }
        }
    }
}

private data class SummaryChipData(
    val label: String,
    val targetTab: SetupTab,
    val accentColor: Color,
    val isAccentHighlight: Boolean = false
)

@Composable
internal fun ActiveSettingsSummaryStrip(
    state: AppUiState,
    selectedTab: SetupTab,
    onJumpToTab: (SetupTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val isRemoteClient = state.playMode.isRemoteClient
    val chips = buildList {
        // Mode & Players
        val modeShort = when {
            state.playMode.isLan -> "LAN"
            state.playMode == PlayMode.PASS_AND_PLAY -> "Pass & Play"
            else -> "Solo"
        }
        add(
            SummaryChipData(
                label = "$modeShort · ${state.playerCount}P",
                targetTab = SetupTab.PLAY,
                accentColor = BronzeGoldTrim
            )
        )

        // Expansion (+ Seafarers scenario if active)
        val expLabel = if (state.expansionMode.hasSeafarers) {
            "${state.expansionMode.shortLabel} · ${state.seafarersScenario.title}"
        } else {
            state.expansionMode.title
        }
        add(
            SummaryChipData(
                label = expLabel,
                targetTab = SetupTab.EXPANSIONS,
                accentColor = Amber300,
                isAccentHighlight = state.expansionMode != ExpansionMode.BASE
            )
        )

        // Active Traders & Barbarians Variants
        if (state.tradersConfig.enableHarbormaster) {
            add(SummaryChipData("Harbormaster", SetupTab.EXPANSIONS, BronzeGoldTrim, isAccentHighlight = true))
        }
        if (state.tradersConfig.enableEventCards) {
            add(SummaryChipData("Event Cards", SetupTab.EXPANSIONS, Amber300, isAccentHighlight = true))
        }
        if (state.tradersConfig.enableFishermen) {
            add(SummaryChipData("Fishermen", SetupTab.EXPANSIONS, SeaTeal400, isAccentHighlight = true))
        }
        if (state.tradersConfig.enableFriendlyRobber) {
            add(SummaryChipData("Friendly Robber", SetupTab.EXPANSIONS, Emerald400, isAccentHighlight = true))
        }

        // VP Target & AI Difficulty
        add(
            SummaryChipData(
                label = "${state.vpTarget} VP",
                targetTab = SetupTab.RULES_AND_BOARD,
                accentColor = BronzeGoldTrim
            )
        )
        add(
            SummaryChipData(
                label = "${state.aiDifficulty.label} AI · ${state.aiSpeed.name.lowercase().replaceFirstChar { it.uppercase() }}",
                targetTab = SetupTab.RULES_AND_BOARD,
                accentColor = Slate300
            )
        )
        if (state.playMode != PlayMode.SOLO && state.turnTimerPreset.isEnabled) {
            add(
                SummaryChipData(
                    label = "Clock: ${state.turnTimerPreset.shortLabel}",
                    targetTab = SetupTab.RULES_AND_BOARD,
                    accentColor = Amber300,
                    isAccentHighlight = true
                )
            )
        }
        if (!state.randomizerConfig.hasAnyRandomization) {
            add(
                SummaryChipData(
                    label = "Classic Board",
                    targetTab = SetupTab.RULES_AND_BOARD,
                    accentColor = Slate300
                )
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .testTag("setup_summary_chips"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        chips.forEach { chip ->
            val canJump = !isRemoteClient || chip.targetTab == SetupTab.PLAY
            val isOnTab = chip.targetTab == selectedTab
            Box(
                modifier = Modifier
                    .clip(AncientShapes.Micro)
                    .background(
                        when {
                            chip.isAccentHighlight -> chip.accentColor.copy(alpha = 0.16f)
                            isOnTab -> ObsidianMatteSelected
                            else -> ObsidianMatteRaised
                        }
                    )
                    .border(
                        width = 0.9.dp,
                        color = when {
                            chip.isAccentHighlight -> chip.accentColor.copy(alpha = 0.72f)
                            isOnTab -> BronzeHairlineBright.copy(alpha = 0.75f)
                            else -> BronzeHairlineDim
                        },
                        shape = AncientShapes.Micro
                    )
                    .clickable(enabled = canJump) { onJumpToTab(chip.targetTab) }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = chip.label,
                    color = when {
                        chip.isAccentHighlight -> chip.accentColor
                        isOnTab -> Amber200
                        else -> Slate300
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
internal fun StickySetupLaunchDock(
    state: AppUiState,
    viewModel: GameViewModel,
    selectedTab: SetupTab,
    onJumpToTab: (SetupTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val autoSave = if (!state.playMode.isRemoteClient) {
        state.savedSlots.firstOrNull { it.isAutoSave }
    } else null
    val isLanReadyToStart = state.playMode == PlayMode.LAN_HOST && state.lanState.status == LanStatus.HOSTING
    val isLocalStart = !state.playMode.isLan
    val hasPrimaryCta = isLanReadyToStart || isLocalStart

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianMattePanel,
        shadowElevation = 12.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(BronzeHairline)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 9.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActiveSettingsSummaryStrip(
                        state = state,
                        selectedTab = selectedTab,
                        onJumpToTab = onJumpToTab
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (autoSave != null) {
                            val phaseShort = if (autoSave.phase == GamePhase.SETUP) "Setup" else "T${autoSave.turnNumber}"
                            Row(
                                modifier = Modifier
                                    .weight(if (hasPrimaryCta) 0.44f else 1f)
                                    .heightIn(min = 50.dp)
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
                                        text = "${autoSave.expansionMode.shortLabel} · $phaseShort",
                                        color = Emerald400,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        when {
                            isLanReadyToStart -> {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .clip(AncientShapes.Button)
                                        .background(Emerald500)
                                        .border(1.2.dp, Emerald400, AncientShapes.Button)
                                        .clickable { viewModel.startLanMatch() }
                                        .testTag("lan_start_match_button")
                                        .padding(vertical = 11.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AncientGlyphIcon(
                                        glyph = AncientGlyph.TEMPLE,
                                        tint = Slate950,
                                        size = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = "Start LAN Match",
                                        color = Slate950,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            isLocalStart -> {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .clip(AncientShapes.Button)
                                        .background(Amber400)
                                        .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                                        .clickable { viewModel.startNewMatch(usePreviewBoard = true) }
                                        .testTag("start_game_button")
                                        .padding(vertical = 11.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AncientGlyphIcon(
                                        glyph = AncientGlyph.TEMPLE,
                                        tint = Slate950,
                                        size = 16.dp
                                    )
                                    Spacer(modifier = Modifier.width(7.dp))
                                    Text(
                                        text = if (state.playMode == PlayMode.PASS_AND_PLAY) {
                                            "Start Pass & Play"
                                        } else {
                                            "Settle the Island"
                                        },
                                        color = Slate950,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            else -> {
                                // LAN client or LAN host before lobby starts
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .clip(AncientShapes.Button)
                                        .background(ObsidianMatteRaised)
                                        .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                                        .clickable(enabled = selectedTab != SetupTab.PLAY) {
                                            onJumpToTab(SetupTab.PLAY)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (state.playMode.isRemoteClient) {
                                            "Waiting for Host to start match…"
                                        } else {
                                            "Open Play tab to Host or Join LAN"
                                        },
                                        color = Slate300,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
