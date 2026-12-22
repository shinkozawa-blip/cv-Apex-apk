package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.AppScreen
import com.example.game.GameViewModel
import com.example.game.data.GameCatalog
import com.example.game.ui.screens.HudEditorScreen
import com.example.game.ui.screens.LoadoutGunsmithScreen
import com.example.game.ui.screens.LobbyScreen
import com.example.game.ui.screens.MatchGameplayScreen
import com.example.game.ui.screens.OfflineSetupScreen
import com.example.game.ui.screens.OnlineAuthGateScreen
import com.example.game.ui.screens.OnlineHubScreen
import com.example.game.ui.screens.OnlineRoomWaitingScreen
import com.example.game.ui.screens.OperatorsScreen
import com.example.game.ui.screens.SettingsScreen
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ZeroBreachTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemBars()

        setContent {
            ZeroBreachTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ObsidianBg) {
                    ZeroBreachApp()
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun ZeroBreachApp(
    viewModel: GameViewModel = viewModel()
) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val loadouts by viewModel.loadouts.collectAsStateWithLifecycle()
    val selectedMapId by viewModel.selectedMapId.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val openRoomsState by viewModel.openRoomsState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val roomPlayers by viewModel.roomPlayers.collectAsStateWithLifecycle()
    val onlineBusy by viewModel.onlineBusy.collectAsStateWithLifecycle()
    val onlineMessage by viewModel.onlineMessage.collectAsStateWithLifecycle()
    val activeEngine by viewModel.activeEngine.collectAsStateWithLifecycle()

    val activeLoadout = loadouts.getOrElse(profile.activeLoadoutIndex.coerceIn(0, 4)) {
        GameCatalog.defaultLoadouts.first()
    }

    // Intercept system back button for all secondary / sub-screen destinations
    BackHandler(enabled = screen != AppScreen.LOBBY) {
        viewModel.navigateBack()
    }

    when (screen) {
        AppScreen.LOBBY -> {
            LobbyScreen(
                profile = profile,
                activeLoadout = activeLoadout,
                selectedMapId = selectedMapId,
                selectedMode = selectedMode,
                isSignedIn = currentUser != null,
                onNavigate = viewModel::navigate,
                onQuickDeployOffline = viewModel::startOfflineMatch
            )
        }

        AppScreen.OFFLINE_SETUP -> {
            OfflineSetupScreen(
                selectedMapId = selectedMapId,
                selectedMode = selectedMode,
                selectedDifficulty = selectedDifficulty,
                onSelectMap = viewModel::selectMap,
                onSelectMode = viewModel::selectMode,
                onSelectDifficulty = viewModel::selectDifficulty,
                onStartMatch = viewModel::startOfflineMatch,
                onBack = viewModel::navigateBack
            )
        }

        AppScreen.LOADOUT -> {
            LoadoutGunsmithScreen(
                loadouts = loadouts,
                activeSlot = profile.activeLoadoutIndex.coerceIn(0, 4),
                onSelectSlot = viewModel::selectActiveLoadoutSlot,
                onUpdateLoadout = viewModel::updateLoadout,
                onBack = viewModel::navigateBack
            )
        }

        AppScreen.OPERATORS -> {
            OperatorsScreen(
                profile = profile,
                onSelectOperator = viewModel::selectOperator,
                onUpdateCallsign = viewModel::updateCallsign,
                onBack = viewModel::navigateBack
            )
        }

        AppScreen.SETTINGS -> {
            SettingsScreen(
                settings = settings,
                onUpdateSettings = viewModel::updateSettings,
                onResetDefaults = viewModel::resetSettings,
                onOpenHudEditor = { viewModel.navigate(AppScreen.HUD_EDITOR) },
                onBack = viewModel::navigateBack
            )
        }

        AppScreen.HUD_EDITOR -> {
            HudEditorScreen(
                settings = settings,
                onSave = viewModel::updateSettings,
                onBack = viewModel::navigateBack
            )
        }

        AppScreen.ONLINE_HUB -> {
            val user = currentUser
            if (user == null) {
                OnlineAuthGateScreen(
                    onAuthenticated = { viewModel.startObservingOpenRooms() },
                    onBack = viewModel::navigateBack
                )
            } else {
                key(user.uid) {
                    LaunchedEffect(user.uid) {
                        viewModel.startObservingOpenRooms()
                    }
                    OnlineHubScreen(
                        openRoomsState = openRoomsState,
                        busy = onlineBusy,
                        message = onlineMessage,
                        onRefresh = viewModel::startObservingOpenRooms,
                        onCreateRoom = viewModel::createOnlineRoom,
                        onJoinRoom = viewModel::joinOnlineRoom,
                        onJoinByCode = viewModel::joinOnlineRoomByCode,
                        onClearMessage = viewModel::clearOnlineMessage,
                        onBack = viewModel::navigateBack
                    )
                }
            }
        }

        AppScreen.ONLINE_ROOM -> {
            val user = currentUser
            val room = activeRoom
            if (user == null) {
                OnlineAuthGateScreen(
                    onAuthenticated = { viewModel.navigate(AppScreen.ONLINE_HUB) },
                    onBack = viewModel::navigateBack
                )
            } else if (room == null) {
                LaunchedEffect(Unit) { viewModel.navigate(AppScreen.ONLINE_HUB) }
            } else {
                key(user.uid, room.id) {
                    OnlineRoomWaitingScreen(
                        room = room,
                        players = roomPlayers,
                        currentUserId = user.uid,
                        onStartMatch = viewModel::startOnlineRoomMatch,
                        onLeaveRoom = {
                            viewModel.leaveActiveRoom()
                            viewModel.navigate(AppScreen.ONLINE_HUB)
                        }
                    )
                }
            }
        }

        AppScreen.MATCH -> {
            val eng = activeEngine
            if (eng == null) {
                LaunchedEffect(Unit) { viewModel.navigate(AppScreen.LOBBY) }
            } else {
                key(eng) {
                    MatchGameplayScreen(
                        engine = eng,
                        settings = settings,
                        onOpenSettings = viewModel::openSettingsFromMatch,
                        onPlayAgain = viewModel::restartCurrentMatch,
                        onExitToLobby = viewModel::exitMatchToLobby
                    )
                }
            }
        }
    }
}
