package com.example.game

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.game.audio.SoundEngine
import com.example.game.data.BotDifficulty
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.LoadoutState
import com.example.game.data.LocalPrefsRepository
import com.example.game.data.LocalProfileStats
import com.example.game.data.MatchRoomDto
import com.example.game.data.OnlineRepository
import com.example.game.data.RoomPlayerDto
import com.example.game.engine.CombatTeam
import com.example.game.engine.GameWorldEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class AppScreen {
    LOBBY,
    OFFLINE_SETUP,
    LOADOUT,
    OPERATORS,
    SETTINGS,
    HUD_EDITOR,
    ONLINE_HUB,
    ONLINE_ROOM,
    MATCH
}

data class ActiveMatchConfig(
    val mapId: String,
    val mode: GameMode,
    val difficulty: BotDifficulty,
    val isOnline: Boolean,
    val roomId: String? = null,
    val roomMemberUids: List<String> = emptyList(),
    val fillBots: Boolean = true,
    val scoreLimit: Int = mode.defaultScoreLimit,
    val team: CombatTeam = CombatTeam.BLUE
)

sealed interface UiDataState<out T> {
    data object Loading : UiDataState<Nothing>
    data class Success<T>(val data: T) : UiDataState<T>
    data class Error(val message: String) : UiDataState<Nothing>
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val localPrefs = LocalPrefsRepository(application.applicationContext)
    val soundEngine = SoundEngine(application.applicationContext)
    private val auth: FirebaseAuth = Firebase.auth
    private val onlineRepo: OnlineRepository by lazy {
        val dbId = application.applicationContext.getString(R.string.firestore_database_id)
        OnlineRepository(FirebaseFirestore.getInstance(dbId), auth)
    }

    private val _screen = MutableStateFlow(AppScreen.LOBBY)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _currentUser = MutableStateFlow<FirebaseUser?>(auth.currentUser)
    val currentUser: StateFlow<FirebaseUser?> = _currentUser.asStateFlow()

    val settings: StateFlow<GameSettings> = localPrefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameSettings())

    val profile: StateFlow<LocalProfileStats> = localPrefs.profileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalProfileStats())

    val loadouts: StateFlow<List<LoadoutState>> = localPrefs.loadoutsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), GameCatalog.defaultLoadouts)

    // Match selection defaults
    private val _selectedMapId = MutableStateFlow("killhouse")
    val selectedMapId: StateFlow<String> = _selectedMapId.asStateFlow()

    private val _selectedMode = MutableStateFlow(GameMode.TDM)
    val selectedMode: StateFlow<GameMode> = _selectedMode.asStateFlow()

    private val _selectedDifficulty = MutableStateFlow(BotDifficulty.REGULAR)
    val selectedDifficulty: StateFlow<BotDifficulty> = _selectedDifficulty.asStateFlow()

    // Online state (strictly gated behind auth)
    private val _openRoomsState = MutableStateFlow<UiDataState<List<MatchRoomDto>>>(UiDataState.Loading)
    val openRoomsState: StateFlow<UiDataState<List<MatchRoomDto>>> = _openRoomsState.asStateFlow()

    private val _activeRoom = MutableStateFlow<MatchRoomDto?>(null)
    val activeRoom: StateFlow<MatchRoomDto?> = _activeRoom.asStateFlow()

    private val _roomPlayers = MutableStateFlow<List<RoomPlayerDto>>(emptyList())
    val roomPlayers: StateFlow<List<RoomPlayerDto>> = _roomPlayers.asStateFlow()

    private val _onlineMessage = MutableStateFlow<String?>(null)
    val onlineMessage: StateFlow<String?> = _onlineMessage.asStateFlow()

    private val _onlineBusy = MutableStateFlow(false)
    val onlineBusy: StateFlow<Boolean> = _onlineBusy.asStateFlow()

    // Active 3D game engine instance
    private val _activeEngine = MutableStateFlow<GameWorldEngine?>(null)
    val activeEngine: StateFlow<GameWorldEngine?> = _activeEngine.asStateFlow()

    private var openRoomsJob: Job? = null
    private var roomObserveJob: Job? = null
    private var roomPlayersJob: Job? = null
    private var onlineSyncLoopJob: Job? = null
    private var activeMatchConfig: ActiveMatchConfig? = null
    private var returnToMatchFromSettings = false

    private val authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        val user = firebaseAuth.currentUser
        _currentUser.value = user
        if (user == null) {
            cancelOnlineListeners()
            _activeRoom.value = null
            _roomPlayers.value = emptyList()
        } else {
            onSignedInSyncCloud(user)
        }
    }

    init {
        auth.addAuthStateListener(authListener)
        viewModelScope.launch {
            settings.collect { s -> soundEngine.settings = s }
        }
    }

    fun navigate(target: AppScreen) {
        soundEngine.playUiClick()
        if (target == AppScreen.SETTINGS && _screen.value != AppScreen.MATCH && _screen.value != AppScreen.HUD_EDITOR) {
            returnToMatchFromSettings = false
        }
        if (target == AppScreen.ONLINE_HUB && auth.currentUser != null) {
            startObservingOpenRooms()
        }
        _screen.value = target
    }

    fun openSettingsFromMatch() {
        soundEngine.playUiClick()
        returnToMatchFromSettings = true
        _screen.value = AppScreen.SETTINGS
    }

    fun navigateBack() {
        soundEngine.playUiClick()
        when (_screen.value) {
            AppScreen.LOBBY -> Unit
            AppScreen.HUD_EDITOR -> _screen.value = AppScreen.SETTINGS
            AppScreen.SETTINGS -> {
                if (returnToMatchFromSettings && _activeEngine.value != null) {
                    returnToMatchFromSettings = false
                    _screen.value = AppScreen.MATCH
                } else {
                    returnToMatchFromSettings = false
                    _screen.value = AppScreen.LOBBY
                }
            }
            AppScreen.ONLINE_ROOM -> {
                leaveActiveRoom()
                _screen.value = AppScreen.ONLINE_HUB
            }
            AppScreen.MATCH -> exitMatchToLobby()
            else -> _screen.value = AppScreen.LOBBY
        }
    }

    fun selectMap(id: String) {
        soundEngine.playUiClick()
        _selectedMapId.value = id
    }

    fun selectMode(mode: GameMode) {
        soundEngine.playUiClick()
        _selectedMode.value = mode
    }

    fun selectDifficulty(diff: BotDifficulty) {
        soundEngine.playUiClick()
        _selectedDifficulty.value = diff
    }

    fun updateSettings(newSettings: GameSettings) {
        soundEngine.settings = newSettings
        viewModelScope.launch { localPrefs.saveSettings(newSettings) }
    }

    fun resetSettings() {
        soundEngine.playUiEquip()
        updateSettings(GameSettings())
    }

    fun selectActiveLoadoutSlot(index: Int) {
        soundEngine.playUiClick()
        val safeIdx = index.coerceIn(0, 4)
        viewModelScope.launch {
            localPrefs.saveActiveLoadoutIndex(safeIdx)
            if (auth.currentUser != null) {
                onlineRepo.syncProfileStats(profile.value.copy(activeLoadoutIndex = safeIdx))
            }
        }
    }

    fun updateLoadout(loadout: LoadoutState) {
        soundEngine.playUiEquip()
        viewModelScope.launch {
            localPrefs.saveLoadout(loadout)
            if (auth.currentUser != null) {
                onlineRepo.syncLoadout(loadout)
            }
        }
    }

    fun selectOperator(operatorId: String) {
        soundEngine.playUiEquip()
        val curSlot = profile.value.activeLoadoutIndex.coerceIn(0, 4)
        val curLoadout = loadouts.value.getOrElse(curSlot) { GameCatalog.defaultLoadouts.first() }
        val updatedLoadout = curLoadout.copy(operatorId = operatorId)
        viewModelScope.launch {
            localPrefs.saveProfile(profile.value.copy(operatorId = operatorId))
            localPrefs.saveLoadout(updatedLoadout)
            if (auth.currentUser != null) {
                onlineRepo.syncProfileStats(profile.value.copy(operatorId = operatorId))
                onlineRepo.syncLoadout(updatedLoadout)
            }
        }
    }

    fun updateCallsign(callsign: String) {
        val cleaned = callsign.trim().uppercase().take(20)
        if (cleaned.length < 2) return
        viewModelScope.launch {
            val next = profile.value.copy(callsign = cleaned)
            localPrefs.saveProfile(next)
            if (auth.currentUser != null) {
                onlineRepo.syncProfileStats(next)
            }
        }
    }

    fun activeLoadout(): LoadoutState {
        val idx = profile.value.activeLoadoutIndex.coerceIn(0, 4)
        return loadouts.value.getOrElse(idx) { GameCatalog.defaultLoadouts.first() }
    }

    fun clearOnlineMessage() {
        _onlineMessage.value = null
    }

    fun startOfflineMatch() {
        soundEngine.playUiEquip()
        val config = ActiveMatchConfig(
            mapId = _selectedMapId.value,
            mode = _selectedMode.value,
            difficulty = _selectedDifficulty.value,
            isOnline = false,
            team = CombatTeam.BLUE
        )
        launchEngine(config)
    }

    fun restartCurrentMatch() {
        val cfg = activeMatchConfig ?: return startOfflineMatch()
        if (cfg.isOnline) {
            exitMatchToLobby()
        } else {
            launchEngine(cfg)
        }
    }

    private fun launchEngine(config: ActiveMatchConfig) {
        activeMatchConfig = config
        val curProfile = profile.value
        val curLoadout = activeLoadout()
        val uid = auth.currentUser?.uid ?: "local_player"
        val eng = GameWorldEngine(
            mapId = config.mapId,
            mode = config.mode,
            difficulty = config.difficulty,
            isOnline = config.isOnline,
            localPlayerId = uid,
            localCallsign = curProfile.callsign,
            localTeam = config.team,
            loadout = curLoadout,
            soundEngine = soundEngine,
            fillBots = config.fillBots,
            scoreLimitOverride = config.scoreLimit
        )
        eng.settings = settings.value

        eng.onMatchComplete = { kills, deaths, won, xp ->
            viewModelScope.launch {
                localPrefs.recordMatchResult(kills, deaths, won, xp)
                if (auth.currentUser != null) {
                    val updated = profile.value.copy(
                        kills = profile.value.kills + kills,
                        deaths = profile.value.deaths + deaths,
                        wins = profile.value.wins + if (won) 1 else 0,
                        matchesPlayed = profile.value.matchesPlayed + 1,
                        xp = profile.value.xp + xp,
                        level = (1 + ((profile.value.xp + xp) / 1000L).toInt()).coerceIn(1, 500)
                    )
                    onlineRepo.syncProfileStats(updated)
                }
            }
        }

        if (config.isOnline && config.roomId != null) {
            eng.onLocalKillScored = { red, blue, finished ->
                viewModelScope.launch {
                    onlineRepo.pushMatchScore(config.roomId, red, blue, finished)
                }
            }
            startOnlineMatchSync(eng, config)
        }

        _activeEngine.value = eng
        _screen.value = AppScreen.MATCH
    }

    fun exitMatchToLobby() {
        onlineSyncLoopJob?.cancel()
        onlineSyncLoopJob = null
        _activeEngine.value = null
        val room = _activeRoom.value
        if (room != null && activeMatchConfig?.isOnline == true) {
            leaveActiveRoom()
        }
        _screen.value = AppScreen.LOBBY
    }

    // --- Online Multiplayer (strictly auth-gated) ---

    private fun onSignedInSyncCloud(user: FirebaseUser) {
        viewModelScope.launch {
            val local = profile.value
            val suggestedName = local.callsign.ifBlank {
                (user.displayName ?: "OPERATOR").uppercase().replace(" ", "-").take(18)
            }
            onlineRepo.ensureCloudProfile(local.copy(callsign = suggestedName)).onSuccess { dto ->
                localPrefs.saveProfile(
                    local.copy(
                        callsign = dto.callsign,
                        operatorId = dto.operatorId,
                        level = dto.level.toInt().coerceAtLeast(1),
                        xp = dto.xp,
                        kills = dto.kills.toInt(),
                        deaths = dto.deaths.toInt(),
                        wins = dto.wins.toInt(),
                        matchesPlayed = dto.matchesPlayed.toInt(),
                        activeLoadoutIndex = dto.activeLoadoutIndex.toInt().coerceIn(0, 4)
                    )
                )
            }
            onlineRepo.loadCloudLoadouts().onSuccess { cloudLoadouts ->
                cloudLoadouts.forEach { localPrefs.saveLoadout(it) }
            }
            if (_screen.value == AppScreen.ONLINE_HUB) {
                startObservingOpenRooms()
            }
        }
    }

    fun startObservingOpenRooms() {
        if (auth.currentUser == null) return
        openRoomsJob?.cancel()
        _openRoomsState.value = UiDataState.Loading
        openRoomsJob = viewModelScope.launch {
            onlineRepo.observeOpenRooms()
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val root = fsErr ?: error
                    Log.w("GameVM", "Error observing open rooms", root)
                    _openRoomsState.value = UiDataState.Error(root.message ?: "Unable to load lobbies")
                }
                .collect { rooms ->
                    _openRoomsState.value = UiDataState.Success(rooms)
                }
        }
    }

    fun createOnlineRoom(roomName: String, mapId: String, mode: GameMode, maxPlayers: Int, fillBots: Boolean) {
        if (auth.currentUser == null) return
        soundEngine.playUiEquip()
        viewModelScope.launch {
            _onlineBusy.value = true
            onlineRepo.createRoom(
                roomName = roomName,
                mapId = mapId,
                mode = mode,
                maxPlayers = maxPlayers,
                fillBots = fillBots,
                callsign = profile.value.callsign,
                loadout = activeLoadout()
            ).onSuccess { room ->
                enterOnlineRoom(room)
            }.onFailure { err ->
                _onlineMessage.value = err.message ?: "Could not create room"
            }
            _onlineBusy.value = false
        }
    }

    fun joinOnlineRoom(room: MatchRoomDto) {
        if (auth.currentUser == null) return
        soundEngine.playUiEquip()
        viewModelScope.launch {
            _onlineBusy.value = true
            onlineRepo.joinRoom(room, profile.value.callsign, activeLoadout())
                .onSuccess { joined -> enterOnlineRoom(joined) }
                .onFailure { err -> _onlineMessage.value = err.message ?: "Could not join room" }
            _onlineBusy.value = false
        }
    }

    fun joinOnlineRoomByCode(code: String) {
        if (auth.currentUser == null) return
        if (code.trim().length < 4) {
            _onlineMessage.value = "Enter a valid room code"
            return
        }
        soundEngine.playUiClick()
        viewModelScope.launch {
            _onlineBusy.value = true
            onlineRepo.joinRoomByCode(code, profile.value.callsign, activeLoadout())
                .onSuccess { joined -> enterOnlineRoom(joined) }
                .onFailure { err -> _onlineMessage.value = err.message ?: "Room code not found" }
            _onlineBusy.value = false
        }
    }

    private fun enterOnlineRoom(room: MatchRoomDto) {
        _activeRoom.value = room
        _screen.value = AppScreen.ONLINE_ROOM
        roomObserveJob?.cancel()
        roomObserveJob = viewModelScope.launch {
            onlineRepo.observeRoom(room.id)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    _onlineMessage.value = (fsErr ?: error).message ?: "Lost room connection"
                }
                .collect { updated ->
                    if (updated == null) return@collect
                    _activeRoom.value = updated
                    _activeEngine.value?.applyRemoteScores(
                        updated.redScore.toInt(),
                        updated.blueScore.toInt(),
                        updated.status == "FINISHED"
                    )
                    // Launch match for everyone when host starts!
                    if (updated.status == "IN_PROGRESS" && _screen.value == AppScreen.ONLINE_ROOM) {
                        val uid = auth.currentUser?.uid ?: return@collect
                        val myTeam = if (updated.memberUids.indexOf(uid) % 2 == 0) CombatTeam.BLUE else CombatTeam.RED
                        val modeEnum = enumValues<GameMode>().firstOrNull { it.name == updated.mode } ?: GameMode.TDM
                        launchEngine(
                            ActiveMatchConfig(
                                mapId = updated.mapId,
                                mode = modeEnum,
                                difficulty = _selectedDifficulty.value,
                                isOnline = true,
                                roomId = updated.id,
                                roomMemberUids = updated.memberUids,
                                fillBots = updated.fillBots,
                                scoreLimit = updated.scoreLimit.toInt(),
                                team = myTeam
                            )
                        )
                    }
                }
        }

        roomPlayersJob?.cancel()
        roomPlayersJob = viewModelScope.launch {
            onlineRepo.observeRoomPlayers(room.id)
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    Log.w("GameVM", "Error observing room players", fsErr ?: error)
                }
                .collect { peers ->
                    _roomPlayers.value = peers
                    _activeEngine.value?.updateRemotePlayers(peers)
                }
        }
    }

    fun startOnlineRoomMatch() {
        val room = _activeRoom.value ?: return
        soundEngine.playUiEquip()
        viewModelScope.launch {
            onlineRepo.startRoomMatch(room.id)
                .onFailure { err -> _onlineMessage.value = err.message ?: "Failed to start match" }
        }
    }

    fun leaveActiveRoom() {
        val room = _activeRoom.value
        roomObserveJob?.cancel(); roomObserveJob = null
        roomPlayersJob?.cancel(); roomPlayersJob = null
        onlineSyncLoopJob?.cancel(); onlineSyncLoopJob = null
        _activeRoom.value = null
        _roomPlayers.value = emptyList()
        if (room != null && auth.currentUser != null) {
            viewModelScope.launch { onlineRepo.leaveRoom(room) }
        }
    }

    private fun startOnlineMatchSync(eng: GameWorldEngine, config: ActiveMatchConfig) {
        val roomId = config.roomId ?: return
        onlineSyncLoopJob?.cancel()
        onlineSyncLoopJob = viewModelScope.launch {
            while (isActive && !eng.matchEnded) {
                val room = _activeRoom.value
                val members = room?.memberUids ?: config.roomMemberUids
                onlineRepo.pushLocalPlayerState(
                    roomId = roomId,
                    memberUids = members,
                    team = config.team.name,
                    callsign = profile.value.callsign,
                    loadout = activeLoadout(),
                    posX = eng.playerX,
                    posY = eng.playerY,
                    posZ = eng.playerZ,
                    yaw = eng.playerYaw,
                    pitch = eng.playerPitch,
                    health = eng.playerHealth,
                    kills = eng.playerKills,
                    deaths = eng.playerDeaths,
                    alive = eng.playerAlive,
                    crouching = eng.crouchToggle,
                    sprinting = eng.isPlayerSprinting,
                    shooting = eng.isPlayerShootingPulse
                )
                delay(160L) // ~6.25Hz low-latency Firestore sync staying friendly to quota
            }
        }
    }

    private fun cancelOnlineListeners() {
        openRoomsJob?.cancel(); openRoomsJob = null
        roomObserveJob?.cancel(); roomObserveJob = null
        roomPlayersJob?.cancel(); roomPlayersJob = null
        onlineSyncLoopJob?.cancel(); onlineSyncLoopJob = null
    }

    override fun onCleared() {
        super.onCleared()
        auth.removeAuthStateListener(authListener)
        cancelOnlineListeners()
        soundEngine.release()
    }
}
