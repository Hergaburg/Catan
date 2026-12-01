package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AncientGlyph
import com.example.model.GamePhase
import com.example.model.OnlineConnectionStatus
import com.example.model.OnlineRoomStatus
import com.example.model.OnlineRoomSummary
import com.example.model.OnlineRoomVisibility
import com.example.model.OnlineSeatInfo
import com.example.model.OnlineSeatSlotMode
import com.example.model.PlayMode
import com.example.model.TokenColor
import com.example.network.GoogleAuthHelper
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
import kotlinx.coroutines.launch

/**
 * Full Online Cross-Internet Multiplayer hub embedded inside SetupScreen when Online mode is selected.
 * Covers Google Sign-In, Active Match Rejoin, Create Room (Public/Private), Join by 6-char Code,
 * Public Lobby Browser, and live Host/Guest Lobby with Open/AI/Closed seat controls.
 */
@Composable
fun OnlineLobbyHubSection(
    state: AppUiState,
    viewModel: GameViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val online = state.onlineState

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (!online.isSignedIn) {
            OnlineSignInGateCard(
                isSigningIn = online.isSigningIn,
                authError = online.authError,
                onSignInClick = {
                    viewModel.setOnlineSigningIn(true, null)
                    GoogleAuthHelper.onGoogleSignInClicked(
                        context = context,
                        scope = scope,
                        onAuthSuccess = { user ->
                            viewModel.onOnlineAuthStateChanged(user.uid, user.displayName)
                            viewModel.setOnlineSigningIn(false, null)
                        },
                        onAuthError = { msg -> viewModel.setOnlineSigningIn(false, msg) },
                        onAuthCancelled = { viewModel.setOnlineSigningIn(false, null) }
                    )
                }
            )
            return
        }

        // Signed-In Account Header + Nickname + Token Color
        Surface(
            shape = AncientShapes.Panel,
            color = ObsidianMatteRaised,
            border = BorderStroke(1.dp, BronzeHairline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Emerald400)
                        )
                        Column {
                            Text(
                                text = "ONLINE ACCOUNT",
                                color = BronzeGoldTrim,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.9.sp
                            )
                            Text(
                                text = online.authDisplayName ?: "Signed in with Google",
                                color = Slate200,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                            .clickable {
                                GoogleAuthHelper.signOut(
                                    context = context,
                                    scope = scope,
                                    beforeFirebaseSignOut = {
                                        viewModel.detachOnlineListenersForSignOut()
                                    }
                                )
                            }
                            .testTag("online_sign_out_button")
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Sign Out",
                            color = Slate300,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }

                // Editable Table Name
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "NAME",
                        color = Slate400,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    var draftName by remember(online.localPlayerName) { mutableStateOf(online.localPlayerName) }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 38.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteDeep)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        BasicTextField(
                            value = draftName,
                            onValueChange = { raw ->
                                val trimmed = raw.take(18)
                                draftName = trimmed
                                if (trimmed.isNotBlank()) {
                                    viewModel.updateOnlineLocalName(trimmed)
                                }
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
                                .testTag("online_name_input")
                        )
                    }
                }

                // 10-Color Picker for Online Seat
                val takenByOthers = remember(online.activeRoom, online.authUid) {
                    online.activeRoom?.seats
                        ?.filter {
                            it.slotMode == OnlineSeatSlotMode.HUMAN &&
                                it.uid.isNotBlank() &&
                                it.uid != online.authUid
                        }
                        ?.map { it.tokenColor }
                        ?.toSet()
                        ?: emptySet()
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YOUR TOKEN COLOR",
                        color = Slate400,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = online.localPreferredColor.label,
                        color = BronzeGoldTrim,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                TokenColorSwatchGrid(
                    selectedColor = online.localPreferredColor,
                    takenColors = takenByOthers,
                    onSelect = { color -> viewModel.selectOnlineLocalColor(color) },
                    testTagPrefix = "online_color_swatch"
                )
            }
        }

        // Error / Status Banner
        if (!online.errorMessage.isNullOrBlank()) {
            Surface(
                shape = AncientShapes.Small,
                color = Rose950,
                border = BorderStroke(1.dp, Rose400)
            ) {
                Text(
                    text = online.errorMessage,
                    color = Color(0xFFFECDD3),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                )
            }
        } else if (online.statusNote.isNotBlank()) {
            Text(
                text = online.statusNote,
                color = Amber200,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        val activeRoom = online.activeRoom
        if (activeRoom != null) {
            OnlineActiveLobbyCard(
                room = activeRoom,
                isHost = state.playMode == PlayMode.ONLINE_HOST,
                myUid = online.authUid.orEmpty(),
                viewModel = viewModel
            )
        } else {
            // 1. My Active Matches (Rejoin Anytime!)
            if (online.myActiveMatches.isNotEmpty()) {
                OnlineMyActiveMatchesSection(
                    matches = online.myActiveMatches,
                    myUid = online.authUid.orEmpty(),
                    onRejoin = { room -> viewModel.rejoinOnlineMatch(room) }
                )
            }

            // 2. Create Online Room Card (Public / Private)
            Surface(
                shape = AncientShapes.Panel,
                color = ObsidianMatteRaised,
                border = BorderStroke(1.dp, BronzeHairline)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "HOST AN ONLINE TABLE",
                        color = Amber300,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.0.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OnlinePillButton(
                            label = "Public Lobby",
                            active = online.preferredVisibility == OnlineRoomVisibility.PUBLIC,
                            onClick = { viewModel.setOnlineVisibility(OnlineRoomVisibility.PUBLIC) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("online_vis_public")
                        )
                        OnlinePillButton(
                            label = "Private Code",
                            active = online.preferredVisibility == OnlineRoomVisibility.PRIVATE,
                            onClick = { viewModel.setOnlineVisibility(OnlineRoomVisibility.PRIVATE) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("online_vis_private")
                        )
                    }
                    val isBusy = online.status == OnlineConnectionStatus.CREATING ||
                        online.status == OnlineConnectionStatus.JOINING
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(AncientShapes.Button)
                            .background(if (isBusy) ObsidianMatteDeep else Amber400)
                            .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                            .clickable(enabled = !isBusy) { viewModel.createOnlineRoom() }
                            .testTag("online_create_room_button")
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (online.status == OnlineConnectionStatus.CREATING) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Amber300,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Creating Room...",
                                color = Amber200,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        } else {
                            AncientGlyphIcon(
                                glyph = AncientGlyph.HARBOR_PORT,
                                tint = Slate950,
                                size = 15.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Create Online Room",
                                color = Slate950,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // 3. Join by 6-Character Room Code
            Surface(
                shape = AncientShapes.Panel,
                color = ObsidianMatteRaised,
                border = BorderStroke(1.dp, BronzeHairlineDim)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "JOIN BY ROOM CODE",
                        color = Slate300,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.0.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(AncientShapes.Button)
                                .background(ObsidianMatteDeep)
                                .border(1.dp, BronzeHairline, AncientShapes.Button)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (online.joinCodeInput.isEmpty()) {
                                Text(
                                    text = "6-CHAR CODE",
                                    color = Slate400,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 2.sp
                                )
                            }
                            BasicTextField(
                                value = online.joinCodeInput,
                                onValueChange = { viewModel.setOnlineJoinCodeInput(it) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters
                                ),
                                textStyle = TextStyle(
                                    color = Amber200,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 2.5.sp
                                ),
                                cursorBrush = SolidColor(Amber300),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("online_join_code_input")
                            )
                        }
                        val canJoin = online.joinCodeInput.length == 6 &&
                            online.status != OnlineConnectionStatus.JOINING
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(AncientShapes.Button)
                                .background(if (canJoin) Emerald500 else ObsidianMatteDeep)
                                .border(
                                    1.dp,
                                    if (canJoin) Emerald400 else BronzeHairlineDim,
                                    AncientShapes.Button
                                )
                                .clickable(enabled = canJoin) {
                                    viewModel.joinOnlineRoom(online.joinCodeInput)
                                }
                                .testTag("online_join_code_button")
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (online.status == OnlineConnectionStatus.JOINING) "..." else "Join",
                                color = if (canJoin) Slate950 else Slate400,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }

            // 4. Public Lobby Browser
            OnlinePublicLobbyBrowserCard(
                lobbies = online.publicLobbies,
                isLoading = online.isLoadingBrowser,
                myUid = online.authUid.orEmpty(),
                onJoinLobby = { code -> viewModel.joinOnlineRoom(code) }
            )
        }
    }
}

@Composable
private fun OnlineSignInGateCard(
    isSigningIn: Boolean,
    authError: String?,
    onSignInClick: () -> Unit
) {
    Surface(
        shape = AncientShapes.Panel,
        color = ObsidianMatteRaised,
        border = BorderStroke(1.2.dp, BronzeHairlineBright)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AncientGlyphIcon(
                glyph = AncientGlyph.HARBOR_PORT,
                tint = BronzeGoldTrim,
                size = 26.dp,
                contentDescription = "Online Multiplayer"
            )
            Text(
                text = "PLAY ONLINE OVER ANY NETWORK",
                fontFamily = CinzelFontFamily,
                color = Amber200,
                fontSize = 14.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.0.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Sign in with Google to host or join cross-internet tables using 6-character room codes, browse public lobbies, and rejoin active matches anytime.",
                color = Slate300,
                fontSize = 11.5.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center
            )
            if (!authError.isNullOrBlank()) {
                Surface(
                    shape = AncientShapes.Small,
                    color = Rose950,
                    border = BorderStroke(1.dp, Rose400)
                ) {
                    Text(
                        text = authError,
                        color = Color(0xFFFECDD3),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(AncientShapes.Button)
                    .background(if (isSigningIn) ObsidianMatteDeep else Amber400)
                    .border(1.2.dp, BronzeGoldTrim, AncientShapes.Button)
                    .clickable(enabled = !isSigningIn, onClick = onSignInClick)
                    .testTag("online_google_sign_in_button")
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isSigningIn) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        color = Amber300,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Signing in...",
                        color = Amber200,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black
                    )
                } else {
                    Text(
                        text = "Sign in with Google",
                        color = Slate950,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineMyActiveMatchesSection(
    matches: List<OnlineRoomSummary>,
    myUid: String,
    onRejoin: (OnlineRoomSummary) -> Unit
) {
    Surface(
        shape = AncientShapes.Panel,
        color = ObsidianMatteSelected,
        border = BorderStroke(1.2.dp, Emerald400)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "MY ACTIVE MATCHES (${matches.size})",
                color = Emerald400,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.0.sp
            )
            matches.forEach { room ->
                val isHost = room.hostUid == myUid
                val phaseDesc = when {
                    room.status == OnlineRoomStatus.LOBBY -> "Lobby (${room.humanSeatCount}/${room.playerCount})"
                    room.phase == GamePhase.SETUP -> "Setup"
                    else -> "Turn ${room.turnNumber}"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(AncientShapes.Small)
                        .background(ObsidianMattePanel)
                        .border(1.dp, BronzeHairline, AncientShapes.Small)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Room #${room.roomCode} • ${if (isHost) "Host" else "Guest"}",
                            color = Amber200,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black
                        )
                        Text(
                            text = "${room.expansionMode.shortLabel} • $phaseDesc • ${room.vpTarget} VP",
                            color = Slate300,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clip(AncientShapes.Small)
                            .background(Emerald500)
                            .clickable { onRejoin(room) }
                            .testTag("online_rejoin_${room.roomCode}")
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Rejoin",
                            color = Slate950,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlinePublicLobbyBrowserCard(
    lobbies: List<OnlineRoomSummary>,
    isLoading: Boolean,
    myUid: String,
    onJoinLobby: (String) -> Unit
) {
    Surface(
        shape = AncientShapes.Panel,
        color = ObsidianMatteRaised,
        border = BorderStroke(1.dp, BronzeHairlineDim)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PUBLIC LOBBY BROWSER",
                    color = Slate300,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.0.sp
                )
                Text(
                    text = if (isLoading) "Syncing..." else "${lobbies.size} live",
                    color = if (lobbies.isNotEmpty()) Emerald400 else Slate400,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (lobbies.isEmpty()) {
                Text(
                    text = "No public tables open right now. Create a Public room above or join a friend with their 6-character code.",
                    color = Slate400,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            } else {
                lobbies.forEach { lobby ->
                    val alreadyMine = myUid in lobby.memberUids
                    val hasOpen = lobby.openSeatCount > 0 || alreadyMine
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(AncientShapes.Small)
                            .background(ObsidianMattePanel)
                            .border(1.dp, BronzeHairlineDim, AncientShapes.Small)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lobby.hostName}'s Table • #${lobby.roomCode}",
                                color = Slate100,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${lobby.expansionMode.shortLabel} • ${lobby.humanSeatCount}/${lobby.playerCount} seated • ${lobby.openSeatCount} open • ${lobby.vpTarget} VP",
                                color = Slate300,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 40.dp)
                                .clip(AncientShapes.Small)
                                .background(if (hasOpen) Amber400 else ObsidianMatteDeep)
                                .clickable(enabled = hasOpen) { onJoinLobby(lobby.roomCode) }
                                .testTag("online_public_join_${lobby.roomCode}")
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    alreadyMine -> "Open"
                                    hasOpen -> "Join"
                                    else -> "Full"
                                },
                                color = if (hasOpen) Slate950 else Slate400,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OnlineActiveLobbyCard(
    room: OnlineRoomSummary,
    isHost: Boolean,
    myUid: String,
    viewModel: GameViewModel
) {
    val context = LocalContext.current
    var copiedFeedback by remember { mutableStateOf(false) }

    Surface(
        shape = AncientShapes.Panel,
        color = ObsidianMatteSelected,
        border = BorderStroke(1.2.dp, BronzeHairlineBright)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Room Code + Copy / Share Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (isHost) "HOSTING ONLINE ROOM" else "JOINED ONLINE ROOM",
                        color = BronzeGoldTrim,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.0.sp
                    )
                    Text(
                        text = room.roomCode,
                        fontFamily = CinzelFontFamily,
                        color = Amber200,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 3.5.sp,
                        modifier = Modifier.testTag("online_room_code_text")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(AncientShapes.Small)
                            .background(ObsidianMatteRaised)
                            .border(1.dp, BronzeHairline, AncientShapes.Small)
                            .clickable {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Catan Room Code", room.roomCode))
                                copiedFeedback = true
                            }
                            .testTag("online_copy_code_button")
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (copiedFeedback) "Copied" else "Copy",
                            color = if (copiedFeedback) Emerald400 else Amber200,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Box(
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .clip(AncientShapes.Small)
                            .background(Amber400)
                            .clickable {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join my Catan Online match! Room code: ${room.roomCode}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share Room Code"))
                            }
                            .testTag("online_share_code_button")
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Share",
                            color = Slate950,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }

            if (isHost) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OnlinePillButton(
                        label = "Public Lobby",
                        active = room.visibility == OnlineRoomVisibility.PUBLIC,
                        onClick = { viewModel.setOnlineVisibility(OnlineRoomVisibility.PUBLIC) },
                        modifier = Modifier.weight(1f)
                    )
                    OnlinePillButton(
                        label = "Private Code",
                        active = room.visibility == OnlineRoomVisibility.PRIVATE,
                        onClick = { viewModel.setOnlineVisibility(OnlineRoomVisibility.PRIVATE) },
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                Text(
                    text = "${room.expansionMode.title} • ${room.vpTarget} VP • ${room.aiDifficulty.label} AI • ${room.playerCount} Players",
                    color = Slate200,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            // 4-Seat Online Roster with Host Open / AI / Closed toggles
            Text(
                text = if (isHost) {
                    "SEATS (${room.activeSeats.size} ACTIVE — TAP UNFILLED SEATS TO TOGGLE OPEN / AI / CLOSED)"
                } else {
                    "TABLE SEATS (${room.activeSeats.size} PLAYERS)"
                },
                color = Slate400,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                room.seats.forEach { seat ->
                    OnlineSeatRow(
                        seat = seat,
                        isHostView = isHost,
                        isMe = seat.uid == myUid && seat.uid.isNotBlank(),
                        onCycleSlot = { viewModel.cycleOnlineHostSeatSlot(seat.seatIndex) }
                    )
                }
            }

            if (isHost && !room.canHostStartMatch) {
                val hint = when {
                    room.openSeatCount > 0 -> "Switch remaining Open seats to AI Rival or Closed (3-4 active seats) to start."
                    else -> "Waiting for all joined human players to tap Ready."
                }
                Text(
                    text = hint,
                    color = Amber300,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Client Ready Button
            if (!isHost) {
                val mySeat = room.seats.firstOrNull { it.slotMode == OnlineSeatSlotMode.HUMAN && it.uid == myUid }
                val isReady = mySeat?.ready == true
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(AncientShapes.Button)
                        .background(if (isReady) Emerald500 else Amber400)
                        .border(1.dp, if (isReady) Emerald400 else BronzeGoldTrim, AncientShapes.Button)
                        .clickable { viewModel.toggleOnlineClientReady() }
                        .testTag("online_client_ready_button")
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isReady) "Ready — Waiting for Host to Start" else "Tap to Mark Ready",
                        color = Slate950,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }

            // Leave / Close Lobby Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(AncientShapes.Button)
                    .background(ObsidianMattePanel)
                    .border(1.dp, Rose400.copy(alpha = 0.7f), AncientShapes.Button)
                    .clickable { viewModel.leaveOnlineRoom() }
                    .testTag("online_leave_room_button")
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isHost) "Close Online Lobby" else "Leave Online Room",
                    color = Rose400,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black
                )
            }
        }
    }
}

@Composable
private fun OnlineSeatRow(
    seat: OnlineSeatInfo,
    isHostView: Boolean,
    isMe: Boolean,
    onCycleSlot: () -> Unit
) {
    val isClosed = seat.slotMode == OnlineSeatSlotMode.CLOSED
    val slotColor = if (isClosed) Slate400 else seat.tokenColor.color

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 46.dp)
            .clip(AncientShapes.Small)
            .background(if (isClosed) ObsidianMatteDeep else ObsidianMattePanel)
            .border(
                width = if (isMe) 1.2.dp else 1.dp,
                color = if (isMe) BronzeHairlineBright else BronzeHairlineDim,
                shape = AncientShapes.Small
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(slotColor)
                    .border(1.dp, if (isClosed) Slate400 else seat.tokenColor.outline, CircleShape)
            )
            Column {
                Text(
                    text = when {
                        seat.seatIndex == 0 -> "${seat.name} (Host)"
                        isMe -> "${seat.name} (You)"
                        else -> seat.name.ifBlank { seat.slotMode.label }
                    },
                    color = if (isClosed) Slate400 else Slate100,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (seat.slotMode) {
                        OnlineSeatSlotMode.HUMAN -> if (seat.seatIndex == 0) "Host Seat" else if (seat.ready) "Ready" else "Joined • Not Ready"
                        OnlineSeatSlotMode.AI -> "AI Rival • ${seat.tokenColor.label}"
                        OnlineSeatSlotMode.OPEN -> "Waiting for player to join"
                        OnlineSeatSlotMode.CLOSED -> "Seat disabled (3-player table)"
                    },
                    color = when {
                        seat.slotMode == OnlineSeatSlotMode.HUMAN && seat.ready -> Emerald400
                        seat.slotMode == OnlineSeatSlotMode.OPEN -> Amber300
                        else -> Slate400
                    },
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isHostView && seat.seatIndex > 0) {
            val badgeBg = when (seat.slotMode) {
                OnlineSeatSlotMode.OPEN -> Amber400.copy(alpha = 0.2f)
                OnlineSeatSlotMode.AI -> ObsidianMatteRaised
                OnlineSeatSlotMode.CLOSED -> ObsidianMatteDeep
                OnlineSeatSlotMode.HUMAN -> Rose950
            }
            val badgeBorder = when (seat.slotMode) {
                OnlineSeatSlotMode.OPEN -> Amber300
                OnlineSeatSlotMode.AI -> BronzeHairlineBright
                OnlineSeatSlotMode.CLOSED -> Slate400
                OnlineSeatSlotMode.HUMAN -> Rose400
            }
            val badgeText = when (seat.slotMode) {
                OnlineSeatSlotMode.OPEN -> "Open ▸"
                OnlineSeatSlotMode.AI -> "AI Rival ▸"
                OnlineSeatSlotMode.CLOSED -> "Closed ▸"
                OnlineSeatSlotMode.HUMAN -> "Remove"
            }
            Box(
                modifier = Modifier
                    .heightIn(min = 38.dp)
                    .clip(AncientShapes.Micro)
                    .background(badgeBg)
                    .border(1.dp, badgeBorder, AncientShapes.Micro)
                    .clickable(onClick = onCycleSlot)
                    .testTag("online_seat_cycle_${seat.seatIndex}")
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = badgeText,
                    color = if (seat.slotMode == OnlineSeatSlotMode.HUMAN) Rose400 else Amber200,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black
                )
            }
        } else {
            val pillText = when {
                seat.seatIndex == 0 -> "HOST"
                seat.slotMode == OnlineSeatSlotMode.HUMAN && seat.ready -> "READY"
                seat.slotMode == OnlineSeatSlotMode.HUMAN -> "JOINED"
                else -> seat.slotMode.label.uppercase()
            }
            Text(
                text = pillText,
                color = if (seat.slotMode == OnlineSeatSlotMode.HUMAN && seat.ready) Emerald400 else Slate300,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black
            )
        }
    }
}

@Composable
private fun OnlinePillButton(
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(AncientShapes.Small)
            .background(if (active) ObsidianMatteSelected else ObsidianMattePanel)
            .border(
                width = if (active) 1.2.dp else 1.dp,
                color = if (active) BronzeHairlineBright else BronzeHairlineDim,
                shape = AncientShapes.Small
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Amber200 else Slate300,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

/**
 * Compact status bar rendered inside GameScreen during Online cross-internet matches.
 */
@Composable
fun OnlineInGameStatusBar(
    state: AppUiState,
    modifier: Modifier = Modifier
) {
    val online = state.onlineState
    val roomCode = online.activeRoomCode ?: online.activeRoom?.roomCode ?: "------"
    val roleLabel = if (state.playMode == PlayMode.ONLINE_HOST) "HOST" else "ONLINE"
    val activePlayerName = state.players.getOrNull(state.currentPlayer)?.name ?: "Player"
    val isMyTurn = state.isLocalPlayersTurn

    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianMattePanel)
            .border(0.8.dp, BronzeHairlineDim)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (online.errorMessage.isNullOrBlank()) Emerald400 else Rose400)
            )
            Text(
                text = "$roleLabel #$roomCode",
                color = Amber200,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.8.sp,
                modifier = Modifier.testTag("online_ingame_room_badge")
            )
        }

        val statusText = when {
            !online.errorMessage.isNullOrBlank() -> online.errorMessage
            state.phase == GamePhase.GAMEOVER -> "Match Finished"
            isMyTurn -> "Your Turn"
            else -> "Waiting for $activePlayerName"
        }
        Text(
            text = statusText,
            color = when {
                !online.errorMessage.isNullOrBlank() -> Rose400
                isMyTurn -> Emerald400
                else -> Slate300
            },
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
