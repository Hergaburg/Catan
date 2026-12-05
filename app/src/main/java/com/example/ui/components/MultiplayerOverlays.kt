package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AncientGlyph
import com.example.model.LanStatus
import com.example.model.PlayMode
import com.example.model.TimerKind
import com.example.model.TokenColor
import com.example.model.TurnTimerState
import com.example.model.paletteFor
import kotlinx.coroutines.delay
import com.example.network.LanProtocol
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
import com.example.ui.theme.Rose950
import com.example.ui.theme.Slate100
import com.example.ui.theme.Slate200
import com.example.ui.theme.Slate300
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate950
import com.example.viewmodel.AppUiState
import com.example.viewmodel.GameViewModel

/**
 * 2-row x 3-column forged gothic enamel medallion color picker covering the 6 classic TokenColors.
 * Selecting a color held by another seat swaps cleanly without creating duplicates.
 */
@Composable
fun TokenColorSwatchGrid(
    selectedColor: TokenColor,
    takenColors: Set<TokenColor>,
    onSelect: (TokenColor) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "color_swatch"
) {
    val rows = remember { TokenColor.entries.chunked(3) }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        rows.forEach { rowColors ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowColors.forEach { tc ->
                    val isSelected = tc == selectedColor
                    val isTakenByOther = tc in takenColors && !isSelected
                    val checkColor = if (tc == TokenColor.WHITE) Color(0xFF1C1714) else Color(0xFFF5EFE1)

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(AncientShapes.Small)
                            .background(if (isSelected) ObsidianMatteSelected else Color.Transparent)
                            .border(
                                width = if (isSelected) 1.2.dp else 0.dp,
                                color = if (isSelected) BronzeGoldTrim else Color.Transparent,
                                shape = AncientShapes.Small
                            )
                            .clickable { onSelect(tc) }
                            .semantics {
                                contentDescription = "${tc.label} token color" +
                                    when {
                                        isSelected -> ", selected"
                                        isTakenByOther -> ", in use by another seat, tap to swap"
                                        else -> ""
                                    }
                            }
                            .testTag("${testTagPrefix}_${tc.name.lowercase()}")
                            .padding(vertical = 5.dp, horizontal = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val r = size.minDimension / 2f
                                val center = Offset(size.width / 2f, size.height / 2f)
                                // Outer dark iron / antique-gold rim
                                drawCircle(
                                    color = if (isSelected) BronzeGoldTrim else tc.outline,
                                    radius = r,
                                    center = center
                                )
                                // Forged gothic enamel medallion body
                                drawCircle(
                                    color = tc.color,
                                    radius = r - 2.4.dp.toPx(),
                                    center = center
                                )
                                // Subtle metallic bevel arc
                                drawCircle(
                                    color = tc.light.copy(alpha = 0.45f),
                                    radius = r - 4.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 1.1.dp.toPx())
                                )
                                if (isSelected) {
                                    val checkPath = Path().apply {
                                        moveTo(center.x - r * 0.34f, center.y + r * 0.02f)
                                        lineTo(center.x - r * 0.06f, center.y + r * 0.30f)
                                        lineTo(center.x + r * 0.38f, center.y - r * 0.26f)
                                    }
                                    drawPath(
                                        path = checkPath,
                                        color = checkColor,
                                        style = Stroke(
                                            width = 2.4.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round
                                        )
                                    )
                                } else if (isTakenByOther) {
                                    drawCircle(
                                        color = checkColor.copy(alpha = 0.72f),
                                        radius = 2.6.dp.toPx(),
                                        center = center
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tc.label,
                            color = if (isSelected) Amber200 else Slate300,
                            fontSize = 8.5.sp,
                            fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

/**
 * Editable Pass & Play table roster supporting flexible Human/AI mix and per-seat 10-color picker.
 */
@Composable
fun PassAndPlaySeatRosterSection(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    var expandedSeat by remember { mutableIntStateOf(0) }
    val seats = state.seatConfigs.take(state.playerCount)
    val takenColors = remember(seats) { seats.map { it.tokenColor }.toSet() }
    val humanCount = seats.count { it.isHuman }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TABLE ROSTER ($humanCount HUMAN / ${seats.size - humanCount} AI)",
                color = Slate400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.0.sp
            )
            Text(
                text = "Tap color to pick",
                color = BronzeGoldTrim,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        seats.forEach { seat ->
            val isExpanded = expandedSeat == seat.seatIndex
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Button)
                    .background(if (isExpanded) ObsidianMatteSelected else ObsidianMatteDeep)
                    .border(
                        width = 1.dp,
                        color = if (isExpanded) BronzeHairlineBright else BronzeHairlineDim,
                        shape = AncientShapes.Button
                    )
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Seat Token Medallion Button (48dp touch target)
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .clickable {
                                expandedSeat = if (isExpanded) -1 else seat.seatIndex
                            }
                            .semantics {
                                contentDescription = "Change ${seat.name} color (${seat.tokenColor.label})"
                            }
                            .testTag("seat_color_trigger_${seat.seatIndex}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(seat.tokenColor.color)
                                .border(2.dp, seat.tokenColor.outline, CircleShape)
                        )
                    }

                    // Editable Player Name Field
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteRaised)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (seat.name.isEmpty()) {
                            Text(
                                text = if (seat.isHuman) "Player ${seat.seatIndex + 1}" else "Rival ${seat.seatIndex + 1}",
                                color = Slate400.copy(alpha = 0.55f),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        BasicTextField(
                            value = seat.name,
                            onValueChange = { raw ->
                                viewModel.updateSeatName(seat.seatIndex, raw)
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Slate100,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            cursorBrush = SolidColor(Amber300),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("seat_name_input_${seat.seatIndex}")
                        )
                    }

                    // Human / AI Toggle Pill
                    val canToggleOff = !(seat.isHuman && humanCount <= 1)
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(AncientShapes.Small)
                            .background(if (seat.isHuman) Amber400 else ObsidianMatteRaised)
                            .border(
                                width = 1.dp,
                                color = if (seat.isHuman) BronzeGoldTrim else BronzeHairlineDim,
                                shape = AncientShapes.Small
                            )
                            .clickable(enabled = canToggleOff) {
                                viewModel.toggleSeatHuman(seat.seatIndex)
                            }
                            .testTag("seat_toggle_human_${seat.seatIndex}")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (seat.isHuman) "HUMAN" else "AI",
                            color = if (seat.isHuman) Slate950 else Slate300,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.6.sp
                        )
                    }
                }

                AnimatedVisibility(visible = isExpanded) {
                    TokenColorSwatchGrid(
                        selectedColor = seat.tokenColor,
                        takenColors = takenColors,
                        onSelect = { color ->
                            viewModel.selectSeatColor(seat.seatIndex, color)
                        },
                        testTagPrefix = "seat_${seat.seatIndex}_color"
                    )
                }
            }
        }
    }
}

/**
 * Full-screen Pass & Play Privacy Curtain blocking hand cards & secret modals during device handoff.
 */
@Composable
fun PassAndPlayHandoffOverlay(
    state: AppUiState,
    onReveal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val handoff = state.handoffCurtain ?: return
    val player = state.players.getOrNull(handoff.targetPlayerId) ?: return
    val pal = state.players.paletteFor(player.id)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianMatteDeep.copy(alpha = 0.98f))
            .clickable(enabled = false) {}
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .testTag("pass_play_handoff_overlay"),
        contentAlignment = Alignment.Center
    ) {
        val isLandscape = maxWidth > maxHeight && maxWidth >= 580.dp
        Surface(
            modifier = Modifier
                .widthIn(max = if (isLandscape) 520.dp else 400.dp)
                .fillMaxWidth(),
            shape = AncientShapes.Modal,
            color = ObsidianMattePanel,
            border = BorderStroke(1.6.dp, BronzeGoldTrim),
            shadowElevation = 24.dp
        ) {
            if (isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "PASS THE DEVICE",
                            color = Amber300,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.6.sp
                        )
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(pal.color)
                                .border(3.dp, pal.outline, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            AncientGlyphIcon(
                                glyph = AncientGlyph.SETTLEMENT,
                                tint = if (player.tokenColor == TokenColor.WHITE) Color(0xFF1E293B) else Color.White,
                                size = 28.dp
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = player.name,
                                fontFamily = CinzelFontFamily,
                                fontWeight = FontWeight.Black,
                                fontSize = 22.sp,
                                color = Slate100
                            )
                            Text(
                                text = "${player.tokenColor.label} Tokens • ${handoff.reason}",
                                color = Amber200,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = handoff.subtitle,
                            color = Slate300,
                            fontSize = 11.5.sp,
                            lineHeight = 15.5.sp
                        )
                        Button(
                            onClick = onReveal,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("handoff_reveal_button"),
                            shape = AncientShapes.Button,
                            border = BorderStroke(1.2.dp, BronzeGoldTrim),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Amber400,
                                contentColor = Slate950
                            )
                        ) {
                            Text(
                                text = "Reveal Hand & Continue",
                                fontWeight = FontWeight.Black,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "PASS THE DEVICE",
                        color = Amber300,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.8.sp
                    )

                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(pal.color)
                            .border(3.dp, pal.outline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        AncientGlyphIcon(
                            glyph = AncientGlyph.SETTLEMENT,
                            tint = if (player.tokenColor == TokenColor.WHITE) Color(0xFF1E293B) else Color.White,
                            size = 28.dp
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = player.name,
                            fontFamily = CinzelFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 24.sp,
                            color = Slate100,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "${player.tokenColor.label} Tokens • ${handoff.reason}",
                            color = Amber200,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = handoff.subtitle,
                        color = Slate300,
                        fontSize = 11.5.sp,
                        textAlign = TextAlign.Center,
                        lineHeight = 16.sp
                    )

                    Button(
                        onClick = onReveal,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("handoff_reveal_button"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.2.dp, BronzeGoldTrim),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber400,
                            contentColor = Slate950
                        )
                    ) {
                        Text(
                            text = "Reveal Hand & Continue",
                            fontWeight = FontWeight.Black,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Wi-Fi LAN Host & Join Lobby Section rendered inside SetupScreen when Wi-Fi LAN mode is active.
 */
@Composable
fun LanLobbySection(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val lan = state.lanState
    val isHosting = state.playMode == PlayMode.LAN_HOST && lan.status == LanStatus.HOSTING
    val isConnectedClient = state.playMode == PlayMode.LAN_CLIENT && lan.status == LanStatus.CONNECTED
    var showColorPicker by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Host vs Join Role Selector (disabled while actively hosting or connected)
        if (!isHosting && !isConnectedClient) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LanRoleTab(
                    label = "Host Table",
                    active = state.playMode == PlayMode.LAN_HOST,
                    onClick = { viewModel.setPlayMode(PlayMode.LAN_HOST) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lan_mode_host")
                )
                LanRoleTab(
                    label = "Join Table",
                    active = state.playMode == PlayMode.LAN_CLIENT,
                    onClick = {
                        viewModel.setPlayMode(PlayMode.LAN_CLIENT)
                        viewModel.startLanScanning()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("lan_mode_join")
                )
            }
        }

        // Quick Rejoin Card for a previously active Wi-Fi LAN seat (survives app background kill or menu exit)
        if (!isHosting && !isConnectedClient && lan.canRejoinSavedSession) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Button)
                    .background(ObsidianMatteDeep)
                    .border(1.2.dp, Emerald400.copy(alpha = 0.8f), AncientShapes.Button)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "REJOIN PREVIOUS SEAT",
                            color = Emerald400,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = "${lan.reconnectHostIp}:${lan.reconnectHostPort} • ${lan.localPlayerName}",
                            color = Slate100,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Dismiss",
                        color = Slate400,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(AncientShapes.Small)
                            .clickable { viewModel.dismissSavedLanSession() }
                            .testTag("lan_dismiss_saved_session_button")
                            .padding(horizontal = 10.dp, vertical = 14.dp)
                    )
                }
                Button(
                    onClick = { viewModel.reconnectLanSeat() },
                    enabled = lan.status != LanStatus.CONNECTING,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lan_rejoin_session_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, Emerald400),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Emerald500,
                        contentColor = Slate950,
                        disabledContainerColor = ObsidianMatteRaised,
                        disabledContentColor = Slate400
                    )
                ) {
                    Text(
                        text = if (lan.status == LanStatus.RECONNECTING || lan.status == LanStatus.CONNECTING) {
                            "Reconnecting to Seat..."
                        } else {
                            "Rejoin Seat Now"
                        },
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }
        }

        // Local Player Identity & Token Color
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(AncientShapes.Button)
                .background(ObsidianMatteDeep)
                .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "YOUR TABLE IDENTITY",
                color = Slate400,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.9.sp
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeColor = if (isConnectedClient) {
                    state.seatConfigs.getOrNull(lan.localSeatId)?.tokenColor ?: lan.localPreferredColor
                } else {
                    state.seatConfigs.firstOrNull()?.tokenColor ?: lan.localPreferredColor
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { showColorPicker = !showColorPicker }
                        .testTag("lan_color_picker_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(activeColor.color)
                            .border(2.dp, activeColor.outline, CircleShape)
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteRaised)
                        .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (lan.localPlayerName.isEmpty()) {
                        Text(
                            text = if (isConnectedClient) "Player ${lan.localSeatId + 1}" else "Player 1",
                            color = Slate400.copy(alpha = 0.55f),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    BasicTextField(
                        value = lan.localPlayerName,
                        onValueChange = { raw ->
                            viewModel.updateLocalLanIdentity(raw, activeColor)
                        },
                        singleLine = true,
                        textStyle = TextStyle(
                            color = Slate100,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        cursorBrush = SolidColor(Amber300),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lan_player_name_input")
                    )
                }
                Text(
                    text = if (showColorPicker) "Hide" else "Color",
                    color = Amber300,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier
                        .clip(AncientShapes.Small)
                        .background(ObsidianMatteRaised)
                        .border(1.dp, BronzeHairline, AncientShapes.Small)
                        .clickable { showColorPicker = !showColorPicker }
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }

            AnimatedVisibility(visible = showColorPicker) {
                val activeColor = if (isConnectedClient) {
                    state.seatConfigs.getOrNull(lan.localSeatId)?.tokenColor ?: lan.localPreferredColor
                } else {
                    state.seatConfigs.firstOrNull()?.tokenColor ?: lan.localPreferredColor
                }
                val taken = state.seatConfigs.take(state.playerCount).map { it.tokenColor }.toSet()
                TokenColorSwatchGrid(
                    selectedColor = activeColor,
                    takenColors = taken,
                    onSelect = { tc ->
                        if (isConnectedClient) {
                            viewModel.selectSeatColor(lan.localSeatId, tc)
                        } else {
                            viewModel.updateLocalLanIdentity(lan.localPlayerName, tc)
                            viewModel.selectSeatColor(0, tc)
                        }
                    },
                    testTagPrefix = "lan_color"
                )
            }
        }

        // Error or Status Banner
        val bannerText = lan.errorMessage ?: lan.statusNote.takeIf { it.isNotBlank() }
        if (bannerText != null) {
            val isErr = lan.errorMessage != null
            Text(
                text = bannerText,
                color = if (isErr) Rose400 else Amber200,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(if (isErr) Rose950 else ObsidianMatteSelected)
                    .border(1.dp, if (isErr) Rose400 else BronzeHairline, AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        if (state.playMode == PlayMode.LAN_HOST) {
            if (!isHosting) {
                Button(
                    onClick = { viewModel.startLanHostLobby() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("lan_host_start_button"),
                    shape = AncientShapes.Button,
                    border = BorderStroke(1.dp, BronzeGoldTrim),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Amber400,
                        contentColor = Slate950
                    )
                ) {
                    Text("Open Wi-Fi Table Lobby", fontWeight = FontWeight.Black, fontSize = 13.sp)
                }
            } else {
                // Active Host Lobby Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteDeep)
                        .border(1.2.dp, Emerald400.copy(alpha = 0.7f), AncientShapes.Button)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "HOSTING ON WI-FI",
                                color = Emerald400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = "${lan.hostIp.ifBlank { "Local Wi-Fi" }}:${lan.hostPort}",
                                color = Amber200,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                        Text(
                            text = "Close",
                            color = Rose400,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, Rose400.copy(alpha = 0.6f), AncientShapes.Small)
                                .clickable { viewModel.leaveLanSession() }
                                .testTag("lan_leave_button")
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    LanSeatListPreview(state = state)

                    Text(
                        text = "Open seats are filled automatically by AI rivals when you start.",
                        color = Slate400,
                        fontSize = 10.sp
                    )
                }
            }
        } else {
            // LAN_CLIENT (Join Table or Connected Lobby)
            if (isConnectedClient) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteDeep)
                        .border(1.2.dp, Emerald400.copy(alpha = 0.7f), AncientShapes.Button)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONNECTED TO HOST",
                                color = Emerald400,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.8.sp
                            )
                            val timerSuffix = if (state.turnTimerPreset.isEnabled) {
                                " • ${state.turnTimerPreset.shortLabel} Clock"
                            } else {
                                ""
                            }
                            Text(
                                text = "${state.expansionMode.shortLabel} • ${state.playerCount}P • ${state.vpTarget} VP$timerSuffix",
                                color = Amber200,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Text(
                            text = "Leave",
                            color = Rose400,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, Rose400.copy(alpha = 0.6f), AncientShapes.Small)
                                .clickable { viewModel.leaveLanSession() }
                                .testTag("lan_leave_button")
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }

                    LanSeatListPreview(state = state)

                    val mySeatReady = state.seatConfigs.getOrNull(lan.localSeatId)?.isReady == true
                    Button(
                        onClick = { viewModel.toggleLanClientReady() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lan_ready_button"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, if (mySeatReady) Emerald400 else BronzeGoldTrim),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (mySeatReady) Emerald500 else Amber400,
                            contentColor = Slate950
                        )
                    ) {
                        Text(
                            text = if (mySeatReady) "Ready (Tap to Unready)" else "Mark Ready",
                            fontWeight = FontWeight.Black,
                            fontSize = 13.sp
                        )
                    }
                    Text(
                        text = "Waiting for the host to start the match...",
                        color = Slate400,
                        fontSize = 10.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // Discovery + Manual IP Fallback Panel
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Button)
                        .background(ObsidianMatteDeep)
                        .border(1.dp, BronzeHairlineDim, AncientShapes.Button)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "NEARBY WI-FI TABLES",
                            color = Amber300,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.8.sp
                        )
                        val isScanning = lan.status == LanStatus.SCANNING
                        Text(
                            text = if (isScanning) "Stop Scan" else "Scan Wi-Fi",
                            color = Amber200,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, BronzeHairline, AncientShapes.Small)
                                .clickable {
                                    if (isScanning) viewModel.stopLanScanning() else viewModel.startLanScanning()
                                }
                                .testTag("lan_scan_button")
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lan_discovered_list"),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (lan.discoveredGames.isEmpty()) {
                            Text(
                                text = if (lan.status == LanStatus.SCANNING) {
                                    "Scanning local Wi-Fi for Hexbound lobbies..."
                                } else {
                                    "No lobbies found yet. Tap Scan Wi-Fi or enter Host IP below."
                                },
                                color = Slate400,
                                fontSize = 11.sp
                            )
                        } else {
                            lan.discoveredGames.forEach { game ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(AncientShapes.Small)
                                        .background(ObsidianMatteRaised)
                                        .border(1.dp, BronzeHairline, AncientShapes.Small)
                                        .clickable { viewModel.joinLanLobby(game.hostAddress, game.port) }
                                        .testTag("lan_discovered_${game.hostAddress}")
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${game.hostName}'s Table",
                                            color = Slate100,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                        Text(
                                            text = "${game.hostAddress}:${game.port}",
                                            color = Slate400,
                                            fontSize = 10.sp
                                        )
                                    }
                                    Text(
                                        text = "JOIN",
                                        color = Slate950,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier
                                            .clip(AncientShapes.Micro)
                                            .background(Emerald500)
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(BronzeHairlineDim)
                    )

                    Text(
                        text = "DIRECT IP FALLBACK",
                        color = Slate400,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.7f)
                                .heightIn(min = 44.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (lan.manualIpInput.isEmpty()) {
                                Text("Host IP (e.g. 192.168.1.42)", color = Slate400, fontSize = 11.sp)
                            }
                            BasicTextField(
                                value = lan.manualIpInput,
                                onValueChange = { viewModel.setManualLanInput(it, lan.manualPortInput) },
                                singleLine = true,
                                textStyle = TextStyle(color = Slate100, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(Amber300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lan_manual_ip_input")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .weight(0.8f)
                                .heightIn(min = 44.dp)
                                .clip(AncientShapes.Small)
                                .background(ObsidianMatteRaised)
                                .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            BasicTextField(
                                value = lan.manualPortInput,
                                onValueChange = { viewModel.setManualLanInput(lan.manualIpInput, it) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = TextStyle(color = Slate100, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(Amber300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lan_manual_port_input")
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val parsedPort = lan.manualPortInput.trim().toIntOrNull() ?: LanProtocol.DEFAULT_PORT
                            viewModel.joinLanLobby(lan.manualIpInput.trim(), parsedPort)
                        },
                        enabled = lan.manualIpInput.trim().isNotEmpty() && lan.status != LanStatus.CONNECTING,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("lan_connect_button"),
                        shape = AncientShapes.Button,
                        border = BorderStroke(1.dp, Emerald400),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Emerald500,
                            contentColor = Slate950,
                            disabledContainerColor = ObsidianMatteRaised,
                            disabledContentColor = Slate400
                        )
                    ) {
                        Text(
                            text = if (lan.status == LanStatus.CONNECTING) "Connecting..." else "Connect by IP",
                            fontWeight = FontWeight.Black,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanSeatListPreview(state: AppUiState) {
    val seats = state.seatConfigs.take(state.playerCount)
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        seats.forEach { seat ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(AncientShapes.Small)
                    .background(ObsidianMatteRaised)
                    .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(seat.tokenColor.color)
                            .border(1.2.dp, seat.tokenColor.outline, CircleShape)
                    )
                    Text(
                        text = seat.name,
                        color = Slate100,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "(${seat.tokenColor.label})",
                        color = Slate400,
                        fontSize = 10.sp
                    )
                }
                val badgeText = when {
                    seat.seatIndex == 0 -> "HOST"
                    seat.isHuman && seat.isReady -> "READY"
                    seat.isHuman -> "JOINED"
                    else -> "AI AUTO-FILL"
                }
                val badgeColor = when {
                    seat.seatIndex == 0 -> Amber300
                    seat.isHuman && seat.isReady -> Emerald400
                    seat.isHuman -> Amber200
                    else -> Slate400
                }
                Text(
                    text = badgeText,
                    color = badgeColor,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.6.sp
                )
            }
        }
    }
}

@Composable
private fun LanRoleTab(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .clip(AncientShapes.Button)
            .background(if (active) ObsidianMatteSelected else ObsidianMatteRaised)
            .border(
                width = if (active) 1.3.dp else 1.dp,
                color = if (active) BronzeHairlineBright else BronzeHairlineDim,
                shape = AncientShapes.Button
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Amber200 else Slate300,
            fontSize = 12.sp,
            fontWeight = FontWeight.Black
        )
    }
}

/**
 * Compact Wi-Fi LAN connection strip shown in GameScreen during LAN matches,
 * including Host AI-Takeover triggers for disconnected players.
 */
@Composable
fun LanInGameStatusBar(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val lan = state.lanState
    val isHost = state.playMode == PlayMode.LAN_HOST
    val showBanner = lan.status == LanStatus.RECONNECTING ||
        lan.status == LanStatus.ERROR ||
        (isHost && lan.disconnectedSeatIds.isNotEmpty()) ||
        lan.errorMessage != null

    if (!showBanner) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianMattePanel)
            .border(1.dp, Rose400.copy(alpha = 0.65f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        val showClientReconnect = !isHost && (
            lan.status == LanStatus.RECONNECTING ||
                lan.status == LanStatus.ERROR ||
                lan.errorMessage != null
            )
        if (showClientReconnect) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = lan.errorMessage
                            ?: lan.statusNote.ifBlank { "Reconnecting to Wi-Fi host..." },
                        color = if (lan.status == LanStatus.ERROR) Rose400 else Amber200,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Your seat is reserved while reconnecting.",
                        color = Slate400,
                        fontSize = 9.5.sp
                    )
                }
                Button(
                    onClick = { viewModel.reconnectLanSeat() },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("lan_reconnect_now_button"),
                    shape = AncientShapes.Small,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    border = BorderStroke(
                        1.dp,
                        if (lan.status == LanStatus.ERROR) Emerald400 else BronzeGoldTrim
                    ),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (lan.status == LanStatus.ERROR) Emerald500 else Amber400,
                        contentColor = Slate950
                    )
                ) {
                    Text(
                        text = if (lan.status == LanStatus.ERROR) "Reconnect Seat" else "Retry Now",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        } else if (isHost && (lan.status == LanStatus.RECONNECTING || lan.errorMessage != null)) {
            Text(
                text = lan.errorMessage ?: lan.statusNote.ifBlank { "Wi-Fi host notice" },
                color = Amber200,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (isHost && lan.disconnectedSeatIds.isNotEmpty()) {
            lan.disconnectedSeatIds.forEach { seatId ->
                val seatName = state.players.getOrNull(seatId)?.name ?: "Player ${seatId + 1}"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "$seatName disconnected",
                            color = Rose400,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "They can still reclaim their seat if they return.",
                            color = Slate400,
                            fontSize = 9.5.sp
                        )
                    }
                    Button(
                        onClick = { viewModel.takeOverDisconnectedSeatWithAi(seatId) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("lan_ai_takeover_$seatId"),
                        shape = AncientShapes.Small,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber400,
                            contentColor = Slate950
                        )
                    ) {
                        Text(
                            text = "AI Takeover",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compact live multiplayer countdown strip shown under the top HUD during active human turns,
 * trade offers, and decision prompts. Includes animated depletion progress and +Xs bonus flash.
 */
@Composable
fun MultiplayerTurnTimerStrip(
    state: AppUiState,
    modifier: Modifier = Modifier
) {
    val timer = state.turnTimer
    if (!timer.active || state.playMode == PlayMode.SOLO) return

    var showBonusBadge by remember { mutableStateOf(false) }
    LaunchedEffect(timer.lastBonusEventId) {
        if (timer.lastBonusEventId > 0L && timer.lastBonusSec > 0) {
            showBonusBadge = true
            delay(1400L)
            showBonusBadge = false
        }
    }

    val isLocalOnClock = state.localSeatId in timer.targetPlayerIds
    val accentColor = when {
        timer.paused -> Slate400
        timer.isUrgent -> Rose400
        timer.isWarning -> Amber400
        timer.kind == TimerKind.TRADE -> Emerald400
        else -> BronzeGoldTrim
    }
    val animatedProgress by animateFloatAsState(
        targetValue = timer.progress,
        animationSpec = tween(durationMillis = 320, easing = LinearEasing),
        label = "turn_timer_progress"
    )

    val whoLabel = remember(timer.targetPlayerIds, timer.kind, timer.contextLabel, state.localSeatId, state.players) {
        val targets = timer.targetPlayerIds.toList().sorted()
        when {
            timer.kind == TimerKind.TRADE && isLocalOnClock -> "YOUR TRADE REPLY"
            timer.kind == TimerKind.TRADE -> {
                val names = targets.mapNotNull { state.players.getOrNull(it)?.name }
                if (names.size == 1) "WAITING ON ${names.first().uppercase()} (TRADE)"
                else "TRADE OFFER (${names.size} PENDING)"
            }
            timer.kind == TimerKind.DECISION && isLocalOnClock -> "YOUR ${timer.contextLabel.uppercase()}"
            timer.kind == TimerKind.DECISION -> {
                val names = targets.mapNotNull { state.players.getOrNull(it)?.name }
                if (names.size == 1) "${names.first().uppercase()} · ${timer.contextLabel.uppercase()}"
                else "${timer.contextLabel.uppercase()} (${names.size} PLAYERS)"
            }
            isLocalOnClock -> "YOUR ${timer.contextLabel.uppercase()}"
            else -> {
                val targetName = targets.firstOrNull()?.let { state.players.getOrNull(it)?.name } ?: "PLAYER"
                "${targetName.uppercase()} · ${timer.contextLabel.uppercase()}"
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(if (timer.isUrgent) Rose950.copy(alpha = 0.92f) else ObsidianMatteDeep.copy(alpha = 0.96f))
            .testTag("multiplayer_turn_timer_strip")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Text(
                    text = whoLabel,
                    color = if (isLocalOnClock) Slate100 else Slate300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedVisibility(visible = showBonusBadge && timer.lastBonusSec > 0) {
                    Text(
                        text = "+${timer.lastBonusSec}s",
                        color = Slate950,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier
                            .clip(AncientShapes.Micro)
                            .background(Emerald400)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                            .testTag("multiplayer_timer_bonus_badge")
                    )
                }
                Text(
                    text = if (timer.paused) "PAUSED · ${timer.formattedClock()}" else timer.formattedClock(),
                    color = accentColor,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.5.sp,
                    modifier = Modifier.testTag("multiplayer_timer_clock_text")
                )
            }
        }

        // Sleek depletion bar along bottom edge
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.5.dp)
                .background(ObsidianMatteRaised)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .background(accentColor)
            )
        }
    }
}

/**
 * Compact pill rendered inside modal headers (Trade, Discard, Gold Pick, Steal, etc.)
 * so players always see the live decision clock while interacting with a modal.
 */
@Composable
fun ModalHeaderTimerPill(
    timer: TurnTimerState,
    modifier: Modifier = Modifier
) {
    if (!timer.active) return
    val accentColor = when {
        timer.paused -> Slate400
        timer.isUrgent -> Rose400
        timer.isWarning -> Amber400
        timer.kind == TimerKind.TRADE -> Emerald400
        else -> BronzeGoldTrim
    }
    Row(
        modifier = modifier
            .clip(AncientShapes.Small)
            .background(if (timer.isUrgent) Rose950 else ObsidianMatteRaised)
            .border(1.dp, accentColor.copy(alpha = 0.8f), AncientShapes.Small)
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("modal_header_timer_pill"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accentColor)
        )
        Text(
            text = if (timer.paused) "PAUSED" else timer.formattedClock(),
            color = accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = 0.4.sp
        )
    }
}

