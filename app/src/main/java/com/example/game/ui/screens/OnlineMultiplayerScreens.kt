package com.example.game.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.game.UiDataState
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.MatchRoomDto
import com.example.game.data.RoomPlayerDto
import com.example.game.data.attemptAutoSignIn
import com.example.game.data.onGoogleSignInClicked
import com.example.game.data.signOutFromGoogle
import com.example.game.ui.components.AmberDeployButton
import com.example.game.ui.components.TacticalChip
import com.example.game.ui.components.TacticalPanelCard
import com.example.game.ui.components.TacticalTopBar
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CyanTactical
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StatGreen
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalSurfaceHigh
import com.example.ui.theme.TeamBlueLight
import com.example.ui.theme.TeamRedLight
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OnlineAuthGateScreen(
    onAuthenticated: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthenticated,
            onUnauthenticated = {}
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "ONLINE MULTIPLAYER",
            subtitle = "Google Sign-In required for cloud lobbies",
            onBack = onBack
        )

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TacticalPanelCard(
                modifier = Modifier.width(460.dp),
                borderColor = CyanTactical.copy(alpha = 0.6f)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Icon(Icons.Filled.Public, contentDescription = null, tint = CyanTactical, modifier = Modifier.size(44.dp))
                    Text(stringResource(R.string.msg_online_auth_title), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text(
                        text = stringResource(R.string.msg_online_auth_body),
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary
                    )
                    if (errorMsg != null) {
                        Text(errorMsg!!, style = MaterialTheme.typography.labelSmall, color = TeamRedLight)
                    }
                    Button(
                        onClick = {
                            errorMsg = null
                            isLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthenticated()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMsg = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = CutCornerShape(6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), color = ObsidianBg, strokeWidth = 2.dp)
                        } else {
                            Text(stringResource(R.string.action_sign_in_google), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OnlineHubScreen(
    openRoomsState: UiDataState<List<MatchRoomDto>>,
    busy: Boolean,
    message: String?,
    onRefresh: () -> Unit,
    onCreateRoom: (String, String, GameMode, Int, Boolean) -> Unit,
    onJoinRoom: (MatchRoomDto) -> Unit,
    onJoinByCode: (String) -> Unit,
    onClearMessage: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var roomName by remember { mutableStateOf("TACTICAL SQUAD") }
    var roomCodeInput by remember { mutableStateOf("") }
    var mapId by remember { mutableStateOf("killhouse") }
    var mode by remember { mutableStateOf(GameMode.TDM) }
    var fillBots by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = "ONLINE MULTIPLAYER LOBBIES",
            subtitle = "Live Firestore matchmaking · Create or join rooms",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onRefresh, modifier = Modifier.testTag("online_refresh_button")) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh lobbies", tint = CyanTactical)
                    }
                    IconButton(
                        onClick = { signOutFromGoogle(credentialManager, scope) { onBack() } },
                        modifier = Modifier.testTag("online_signout_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = stringResource(R.string.action_sign_out), tint = TextSecondary)
                    }
                }
            }
        )

        if (message != null) {
            Surface(
                color = TeamRedLight.copy(alpha = 0.2f),
                border = BorderStroke(1.dp, TeamRedLight),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable { onClearMessage() }
            ) {
                Text(message, style = MaterialTheme.typography.labelMedium, color = TextPrimary, modifier = Modifier.padding(8.dp))
            }
        }

        Row(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Left: Open Waiting Rooms + Join by Code
            TacticalPanelCard(modifier = Modifier.weight(1.25f).fillMaxHeight()) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = roomCodeInput,
                            onValueChange = { if (it.length <= 6) roomCodeInput = it.uppercase() },
                            placeholder = { Text("ROOM CODE", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CyanTactical,
                                unfocusedBorderColor = TacticalBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.weight(1f).testTag("room_code_input")
                        )
                        Button(
                            onClick = { onJoinByCode(roomCodeInput) },
                            enabled = !busy && roomCodeInput.length >= 4,
                            shape = CutCornerShape(6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyanTactical, contentColor = ObsidianBg),
                            modifier = Modifier.height(52.dp).testTag("join_by_code_button")
                        ) {
                            Text("JOIN", style = MaterialTheme.typography.labelLarge)
                        }
                    }

                    Text("OPEN LOBBIES", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    when (openRoomsState) {
                        is UiDataState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AmberGold)
                        }
                        is UiDataState.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(openRoomsState.message, color = TeamRedLight, style = MaterialTheme.typography.bodyMedium)
                        }
                        is UiDataState.Success -> {
                            val rooms = openRoomsState.data
                            if (rooms.isEmpty()) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Filled.Groups, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(34.dp))
                                        Text(stringResource(R.string.msg_no_open_rooms), style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                }
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                                    items(rooms, key = { it.id }) { room ->
                                        val mapName = GameCatalog.mapById(room.mapId).name
                                        Surface(
                                            shape = CutCornerShape(6.dp),
                                            color = TacticalSurfaceHigh,
                                            border = BorderStroke(1.dp, TacticalBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(CutCornerShape(6.dp))
                                                .clickable(enabled = !busy) { onJoinRoom(room) }
                                                .testTag("room_item_${room.roomCode}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(room.roomName.uppercase(), style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                    Text("$mapName · ${room.mode} · CODE ${room.roomCode}", style = MaterialTheme.typography.labelSmall, color = CyanTactical)
                                                }
                                                Text("${room.memberUids.size}/${room.maxPlayers}", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right: Host New Room Panel
            TacticalPanelCard(modifier = Modifier.weight(0.9f).fillMaxHeight(), borderColor = AmberGold.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(12.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("HOST MATCH ROOM", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                        OutlinedTextField(
                            value = roomName,
                            onValueChange = { if (it.length <= 32) roomName = it },
                            label = { Text("Room Name", style = MaterialTheme.typography.labelSmall) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberGold,
                                unfocusedBorderColor = TacticalBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("create_room_name_input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            TacticalChip("DUSTY", mapId == "killhouse", { mapId = "killhouse" }, "host_map_killhouse", modifier = Modifier.weight(1f))
                            TacticalChip("OVERPASS", mapId == "overpass", { mapId = "overpass" }, "host_map_overpass", modifier = Modifier.weight(1f))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            GameMode.entries.forEach { m ->
                                TacticalChip(m.shortLabel, mode == m, { mode = m }, "host_mode_${m.name.lowercase()}", accent = CyanTactical, modifier = Modifier.weight(1f))
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Fill empty slots with AI bots", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Switch(checked = fillBots, onCheckedChange = { fillBots = it })
                        }
                    }

                    AmberDeployButton(
                        text = stringResource(R.string.action_create_room),
                        icon = Icons.Filled.Add,
                        enabled = !busy,
                        onClick = { onCreateRoom(roomName, mapId, mode, 6, fillBots) },
                        testTag = "host_create_room_button",
                        modifier = Modifier.fillMaxWidth().height(52.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OnlineRoomWaitingScreen(
    room: MatchRoomDto,
    players: List<RoomPlayerDto>,
    currentUserId: String,
    onStartMatch: () -> Unit,
    onLeaveRoom: () -> Unit
) {
    val isHost = room.hostId == currentUserId
    val mapDef = GameCatalog.mapById(room.mapId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        TacticalTopBar(
            title = room.roomName.uppercase(),
            subtitle = "${mapDef.name} · ${room.mode} · ROOM CODE: ${room.roomCode}",
            onBack = onLeaveRoom,
            trailing = {
                OutlinedButton(
                    onClick = onLeaveRoom,
                    border = BorderStroke(1.dp, TeamRedLight),
                    shape = CutCornerShape(4.dp),
                    modifier = Modifier.height(48.dp).testTag("leave_room_button")
                ) {
                    Text(stringResource(R.string.action_leave_room), style = MaterialTheme.typography.labelLarge, color = TeamRedLight)
                }
            }
        )

        Row(modifier = Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TacticalPanelCard(modifier = Modifier.weight(1.3f).fillMaxHeight()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DEPLOYED SQUAD (${players.size}/${room.maxPlayers})", style = MaterialTheme.typography.labelLarge, color = AmberGold)
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(players, key = { it.playerId }) { p ->
                            val isBlue = p.team == "BLUE"
                            Surface(
                                shape = CutCornerShape(6.dp),
                                color = TacticalSurfaceHigh,
                                border = BorderStroke(1.dp, if (isBlue) TeamBlueLight.copy(alpha = 0.6f) else TeamRedLight.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = p.callsign + if (p.playerId == room.hostId) " [HOST]" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "${GameCatalog.operatorById(p.operatorId).name} · ${GameCatalog.weaponById(p.weaponId).name}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Text(
                                        text = p.team,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isBlue) TeamBlueLight else TeamRedLight
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TacticalPanelCard(modifier = Modifier.weight(0.8f).fillMaxHeight(), borderColor = AmberGold.copy(alpha = 0.4f)) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("SHARE CODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Text(room.roomCode, style = MaterialTheme.typography.displayLarge, color = AmberGold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (room.fillBots) "AI bots will fill open squad slots." else "Human players only.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatGreen
                        )
                    }

                    if (isHost) {
                        AmberDeployButton(
                            text = stringResource(R.string.action_start_match),
                            icon = Icons.Filled.PlayArrow,
                            onClick = onStartMatch,
                            testTag = "room_host_start_button",
                            modifier = Modifier.fillMaxWidth().height(54.dp)
                        )
                    } else {
                        Text("Waiting for host to deploy...", style = MaterialTheme.typography.titleMedium, color = CyanTactical)
                    }
                }
            }
        }
    }
}
