package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameAudioManager
import com.example.audio.SoundEffect
import com.example.data.BoardData
import com.example.data.MatchStorage
import com.example.data.OnlineMatchRepository
import com.example.data.unwrapFirestoreThrowable
import com.example.engine.MonopolyEngine
import com.example.model.*
import com.example.ui.theme.PLAYER_COLOR_PALETTE
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.random.Random

class GameViewModel(
    private val storage: MatchStorage,
    private val onlineRepository: OnlineMatchRepository? = null,
    private val currentUserId: String? = null
) : ViewModel() {

    /**
     * Maintains an ordered, bounded history of game actions and events
     * (most recent entry first).
     */
    class GameLogger(private val maxEntries: Int = 50) {
        private val _history = MutableStateFlow<List<GameLogEntry>>(emptyList())
        val history: StateFlow<List<GameLogEntry>> = _history.asStateFlow()

        fun logAction(message: String, accentHex: Long? = null): GameLogEntry {
            val trimmed = message.trim()
            val entry = GameLogEntry(
                id = System.nanoTime(),
                message = trimmed,
                accentHex = accentHex,
                timestampMs = System.currentTimeMillis()
            )
            if (trimmed.isNotEmpty()) {
                _history.value = (listOf(entry) + _history.value).take(maxEntries)
            }
            return entry
        }

        fun logLanding(playerName: String, tileName: String, accentHex: Long? = null): GameLogEntry {
            return logAction("$playerName cayó en $tileName.", accentHex)
        }

        fun syncFromState(entries: List<GameLogEntry>) {
            _history.value = entries.take(maxEntries)
        }

        fun getRecentEvents(limit: Int = maxEntries): List<GameLogEntry> {
            return _history.value.take(limit.coerceAtLeast(0))
        }

        fun clear() {
            _history.value = emptyList()
        }
    }

    val gameLogger = GameLogger()
    val actionHistory: StateFlow<List<GameLogEntry>> = gameLogger.history

    val audioManager = GameAudioManager(storage.appContext)
    val isAudioMuted: StateFlow<Boolean> = audioManager.isMuted
    val lastPlayedSound: StateFlow<SoundEffect?> = audioManager.lastPlayedEffect

    private val _gameState = MutableStateFlow(GameState())
    val gameState: StateFlow<GameState> = _gameState.asStateFlow()

    private val _players = MutableStateFlow<List<Player>>(emptyList())
    val players: StateFlow<List<Player>> = _players.asStateFlow()

    private val _activePlayers = MutableStateFlow<List<Player>>(emptyList())
    val activePlayers: StateFlow<List<Player>> = _activePlayers.asStateFlow()

    private val _hasSavedMatch = MutableStateFlow(storage.hasSavedMatch())
    val hasSavedMatch: StateFlow<Boolean> = _hasSavedMatch.asStateFlow()

    private val _isDiceRolling = MutableStateFlow(false)
    val isDiceRolling: StateFlow<Boolean> = _isDiceRolling.asStateFlow()

    private val _diceState = MutableStateFlow(Dice())
    val diceState: StateFlow<Dice> = _diceState.asStateFlow()

    private val _chanceDeck = MutableStateFlow(BoardData.chanceCards)
    val chanceDeck: StateFlow<List<Card>> = _chanceDeck.asStateFlow()

    private val _communityChestDeck = MutableStateFlow(BoardData.communityChestCards)
    val communityChestDeck: StateFlow<List<Card>> = _communityChestDeck.asStateFlow()

    private val _properties = MutableStateFlow<List<Property>>(emptyList())
    val properties: StateFlow<List<Property>> = _properties.asStateFlow()

    private val _auctionState = MutableStateFlow<AuctionState?>(null)
    val auctionState: StateFlow<AuctionState?> = _auctionState.asStateFlow()

    private val _pendingTrade = MutableStateFlow<TradeOffer?>(null)
    val pendingTrade: StateFlow<TradeOffer?> = _pendingTrade.asStateFlow()

    private val _selectedTileIndex = MutableStateFlow<Int?>(null)
    val selectedTileIndex: StateFlow<Int?> = _selectedTileIndex.asStateFlow()

    private val _turnTimeLimitSeconds = MutableStateFlow(DEFAULT_TURN_TIME_LIMIT_SECONDS)
    val turnTimeLimitSeconds: StateFlow<Int> = _turnTimeLimitSeconds.asStateFlow()

    private val _remainingTurnSeconds = MutableStateFlow(DEFAULT_TURN_TIME_LIMIT_SECONDS)
    val remainingTurnSeconds: StateFlow<Int> = _remainingTurnSeconds.asStateFlow()

    private val _isTurnTimerEnabled = MutableStateFlow(true)
    val isTurnTimerEnabled: StateFlow<Boolean> = _isTurnTimerEnabled.asStateFlow()

    private val _isTurnTimerRunning = MutableStateFlow(false)
    val isTurnTimerRunning: StateFlow<Boolean> = _isTurnTimerRunning.asStateFlow()

    private val _isPowerSavingMode = MutableStateFlow(false)
    val isPowerSavingMode: StateFlow<Boolean> = _isPowerSavingMode.asStateFlow()

    private val _boardAnimationFrequency = MutableStateFlow(1.0f)
    val boardAnimationFrequency: StateFlow<Float> = _boardAnimationFrequency.asStateFlow()

    private val _interfaceBrightnessLevel = MutableStateFlow(1.0f)
    val interfaceBrightnessLevel: StateFlow<Float> = _interfaceBrightnessLevel.asStateFlow()

    private val _playerWealthBreakdowns = MutableStateFlow<List<PlayerWealthBreakdown>>(emptyList())
    val playerWealthBreakdowns: StateFlow<List<PlayerWealthBreakdown>> = _playerWealthBreakdowns.asStateFlow()

    private val _wealthHistory = MutableStateFlow<List<WealthSnapshot>>(emptyList())
    val wealthHistory: StateFlow<List<WealthSnapshot>> = _wealthHistory.asStateFlow()

    private val _userProfile = MutableStateFlow(storage.loadUserProfile())
    val userProfile: StateFlow<UserProfileStats> = _userProfile.asStateFlow()

    private val _activeOnlineMatchId = MutableStateFlow<String?>(null)
    val activeOnlineMatchId: StateFlow<String?> = _activeOnlineMatchId.asStateFlow()

    private val _activeOnlineMatch = MutableStateFlow<FirestoreOnlineMatch?>(null)
    val activeOnlineMatch: StateFlow<FirestoreOnlineMatch?> = _activeOnlineMatch.asStateFlow()

    private val _isOnlineActionBusy = MutableStateFlow(false)
    val isOnlineActionBusy: StateFlow<Boolean> = _isOnlineActionBusy.asStateFlow()

    private val _onlineError = MutableStateFlow<String?>(null)
    val onlineError: StateFlow<String?> = _onlineError.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<FirestoreChatMessage>>(emptyList())
    val chatMessages: StateFlow<List<FirestoreChatMessage>> = _chatMessages.asStateFlow()

    private val _unreadChatCount = MutableStateFlow(0)
    val unreadChatCount: StateFlow<Int> = _unreadChatCount.asStateFlow()

    private val _isSendingChat = MutableStateFlow(false)
    val isSendingChat: StateFlow<Boolean> = _isSendingChat.asStateFlow()

    private val _isChatOpen = MutableStateFlow(false)

    private val _kickedNotice = MutableStateFlow<String?>(null)
    val kickedNotice: StateFlow<String?> = _kickedNotice.asStateFlow()

    private val _achievementsState = MutableStateFlow<UiState<List<PlayerAchievementItem>>>(
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            UiState.Loading
        } else {
            UiState.Success(AchievementType.entries.map { PlayerAchievementItem(it, unlocked = false) })
        }
    )
    val achievementsState: StateFlow<UiState<List<PlayerAchievementItem>>> = _achievementsState.asStateFlow()

    private val _latestUnlockedAchievement = MutableStateFlow<AchievementType?>(null)
    val latestUnlockedAchievement: StateFlow<AchievementType?> = _latestUnlockedAchievement.asStateFlow()

    private val _hasUnseenAchievements = MutableStateFlow(false)
    val hasUnseenAchievements: StateFlow<Boolean> = _hasUnseenAchievements.asStateFlow()

    val isOnlineMatch: Boolean
        get() = _activeOnlineMatchId.value != null

    val signedInUserId: String?
        get() = currentUserId

    val userMatchesState: StateFlow<UiState<List<FirestoreOnlineMatch>>> =
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            onlineRepository.observeUserMatches(currentUserId)
                .map<List<FirestoreOnlineMatch>, UiState<List<FirestoreOnlineMatch>>> { UiState.Success(it) }
                .catch { e ->
                    val root = unwrapFirestoreThrowable(e)
                    emit(UiState.Error(root.localizedMessage ?: "No se pudieron cargar las salas online."))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            onlineRepository.observeLeaderboard(25L)
                .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
                .catch { e ->
                    val root = unwrapFirestoreThrowable(e)
                    emit(UiState.Error(root.localizedMessage ?: "No se pudo cargar el ranking global."))
                }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
        } else {
            MutableStateFlow(UiState.Success(emptyList()))
        }

    private var botJob: Job? = null
    private var turnTimerJob: Job? = null
    private var onlineMatchJob: Job? = null
    private var chatJob: Job? = null
    private var profileSyncJob: Job? = null
    private var achievementsJob: Job? = null
    private var activeTickIntervalMs: Long = 1000L
    private var lastTimerTurnKey: String? = null
    private var matchSessionStartMs: Long = 0L
    private var accumulatedElapsedMs: Long = 0L
    private var maxPrimaryPropertiesOwned: Int = 0
    private var matchStatsCommitted: Boolean = false
    private val unlockedAchievementsCache = mutableMapOf<AchievementType, PlayerAchievementItem>()

    init {
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            profileSyncJob = viewModelScope.launch {
                var initializedMissingProfile = false
                onlineRepository.observeUserProfile(currentUserId)
                    .catch { e ->
                        val root = unwrapFirestoreThrowable(e)
                        _onlineError.value = root.localizedMessage ?: "Error al sincronizar el perfil."
                    }
                    .collect { remote ->
                        if (remote != null) {
                            val stats = remote.toUserProfileStats()
                            _userProfile.value = stats
                            storage.saveUserProfile(stats)
                        } else if (!initializedMissingProfile) {
                            initializedMissingProfile = true
                            onlineRepository.saveUserProfile(_userProfile.value)
                        }
                    }
            }

            achievementsJob = viewModelScope.launch {
                onlineRepository.observeUserAchievements(currentUserId)
                    .catch { e ->
                        val root = unwrapFirestoreThrowable(e)
                        _achievementsState.value = UiState.Error(
                            root.localizedMessage ?: "No se pudieron cargar los logros."
                        )
                    }
                    .collect { remoteList ->
                        remoteList.forEach { doc ->
                            val type = doc.achievementTypeOrNull() ?: return@forEach
                            unlockedAchievementsCache[type] = PlayerAchievementItem(
                                type = type,
                                unlocked = doc.unlocked,
                                rewardCashRecord = doc.rewardCashRecord.toInt().coerceAtLeast(0),
                                unlockedAtMillis = doc.createdAt?.toDate()?.time
                            )
                        }
                        publishAchievementsList()
                    }
            }
        }
    }

    fun markAchievementsSeen() {
        _hasUnseenAchievements.value = false
    }

    fun dismissAchievementBanner() {
        _latestUnlockedAchievement.value = null
    }

    fun clearOnlineError() {
        _onlineError.value = null
    }

    fun dismissKickedNotice() {
        _kickedNotice.value = null
    }

    fun isOnlineHost(match: FirestoreOnlineMatch? = _activeOnlineMatch.value): Boolean {
        return !currentUserId.isNullOrBlank() && match?.hostUid == currentUserId
    }

    fun setChatOpen(open: Boolean) {
        _isChatOpen.value = open
        if (open) {
            _unreadChatCount.value = 0
        }
    }

    fun sendChatMessage(rawText: String) {
        val repo = onlineRepository ?: return
        val matchId = _activeOnlineMatchId.value ?: return
        val uid = currentUserId ?: return
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val activePlayer = _gameState.value.players.firstOrNull { it.userId == uid }
        val lobbyEntry = _activeOnlineMatch.value?.lobbyPlayers?.firstOrNull { (it["userId"] as? String) == uid }
        val senderName = activePlayer?.username
            ?: (lobbyEntry?.get("username") as? String)
            ?: _userProfile.value.playerName
        val senderToken = activePlayer?.token
            ?: (lobbyEntry?.get("token") as? String)?.let { name ->
                enumValues<PlayerToken>().firstOrNull { it.name == name }
            }
            ?: _userProfile.value.favoriteToken
        val senderColorHex = activePlayer?.colorHex
            ?: (lobbyEntry?.get("colorHex") as? Number)?.toLong()
            ?: 0xFF1B5E20L
        val memberUids = _activeOnlineMatch.value?.memberUids.orEmpty()

        viewModelScope.launch {
            _isSendingChat.value = true
            repo.sendChatMessage(
                matchId = matchId,
                senderName = senderName,
                senderToken = senderToken,
                senderColorHex = senderColorHex,
                rawText = trimmed,
                memberUids = memberUids
            ).onFailure { err ->
                _onlineError.value = err.localizedMessage ?: "No se pudo enviar el mensaje."
            }
            _isSendingChat.value = false
        }
    }

    fun isLocalPlayerTurn(state: GameState = _gameState.value): Boolean {
        if (!isOnlineMatch || currentUserId.isNullOrBlank()) {
            return if (state.turnPhase == TurnPhase.AUCTION) {
                val bidderId = state.auction?.currentBidderId
                state.players.firstOrNull { it.id == bidderId }?.isBot == false
            } else {
                state.currentPlayer?.let { !it.isBot } == true
            }
        }
        return if (state.turnPhase == TurnPhase.AUCTION) {
            state.auction?.currentBidderId == currentUserId
        } else {
            state.currentPlayer?.userId == currentUserId && state.currentPlayer?.isBot == false
        }
    }

    fun createOnlineRoom(
        startingCash: Int,
        maxPlayers: Int,
        freeParkingPotEnabled: Boolean,
        token: PlayerToken = _userProfile.value.favoriteToken,
        boardTheme: BoardTheme = BoardTheme.CLASSIC_40,
        limitMode: GameLimitMode = GameLimitMode.UNLIMITED,
        colorHex: Long = PLAYER_COLOR_PALETTE.first(),
        turnTimerSeconds: Int = DEFAULT_TURN_TIME_LIMIT_SECONDS,
        goSalaryBase: Int = 200,
        lapInflationEnabled: Boolean = (limitMode == GameLimitMode.UNLIMITED)
    ) {
        val repo = onlineRepository ?: return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.createOnlineRoom(
                playerName = _userProfile.value.playerName,
                token = token,
                startingCash = startingCash,
                maxPlayers = maxPlayers,
                freeParkingPotEnabled = freeParkingPotEnabled,
                boardTheme = boardTheme,
                limitMode = limitMode,
                colorHex = colorHex,
                turnTimerSeconds = turnTimerSeconds,
                goSalaryBase = goSalaryBase,
                lapInflationEnabled = lapInflationEnabled
            ).onSuccess { roomCode ->
                attachOnlineMatch(roomCode)
            }.onFailure { err ->
                _onlineError.value = err.localizedMessage ?: "No se pudo crear la sala online."
            }
            _isOnlineActionBusy.value = false
        }
    }

    fun joinOnlineRoom(
        rawRoomCode: String,
        token: PlayerToken = _userProfile.value.favoriteToken,
        colorHex: Long? = null
    ) {
        val repo = onlineRepository ?: return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.joinOnlineRoom(
                rawRoomCode = rawRoomCode,
                playerName = _userProfile.value.playerName,
                preferredToken = token,
                preferredColorHex = colorHex
            ).onSuccess { roomCode ->
                attachOnlineMatch(roomCode)
            }.onFailure { err ->
                _onlineError.value = err.localizedMessage ?: "No se pudo unir a la sala."
            }
            _isOnlineActionBusy.value = false
        }
    }

    fun attachOnlineMatch(roomCode: String) {
        val repo = onlineRepository ?: return
        val cleanCode = roomCode.trim().uppercase()
        if (cleanCode.isBlank()) return
        botJob?.cancel()
        stopTurnTimer()
        onlineMatchJob?.cancel()
        chatJob?.cancel()
        _onlineError.value = null
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        _activeOnlineMatchId.value = cleanCode
        _wealthHistory.value = emptyList()
        _selectedTileIndex.value = null
        accumulatedElapsedMs = 0L
        matchSessionStartMs = System.currentTimeMillis()
        maxPrimaryPropertiesOwned = 0
        matchStatsCommitted = false

        onlineMatchJob = viewModelScope.launch {
            combine(
                repo.observeMatch(cleanCode),
                repo.observeMatchPlayers(cleanCode),
                repo.observeMatchProperties(cleanCode)
            ) { match, players, props ->
                Triple(match, players, props)
            }
                .catch { e ->
                    val root = unwrapFirestoreThrowable(e)
                    val wasWaitingGuest = _activeOnlineMatch.value?.status == "WAITING" && !isOnlineHost()
                    val isPermDenied = (root as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                        com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (wasWaitingGuest && isPermDenied) {
                        _kickedNotice.value = "Has sido expulsado de la sala $cleanCode por el anfitrión."
                        leaveOnlineMatch()
                    } else {
                        _onlineError.value = root.localizedMessage ?: "Error de sincronización con Firestore."
                    }
                }
                .collect { (match, remotePlayers, remoteProps) ->
                    if (match != null && !currentUserId.isNullOrBlank() && currentUserId !in match.memberUids) {
                        _kickedNotice.value = "Has sido expulsado de la sala $cleanCode por el anfitrión."
                        leaveOnlineMatch()
                        return@collect
                    }
                    _activeOnlineMatch.value = match
                    if (match == null) {
                        _onlineError.value = "La sala $cleanCode fue cerrada o ya no existe."
                        return@collect
                    }
                    if ((match.status == "ACTIVE" || match.status == "FINISHED") && remotePlayers.isNotEmpty()) {
                        val previous = _gameState.value
                        val remoteState = mapFirestoreToGameState(
                            match = match,
                            remotePlayers = remotePlayers,
                            remoteProps = remoteProps,
                            previous = previous
                        )
                        val isNewRemoteMatch = previous.matchId != remoteState.matchId || previous.players.isEmpty()
                        if (isNewRemoteMatch) {
                            applyMatchTimerSettings(remoteState.settings)
                        }
                        applyRemoteState(remoteState)
                        if (previous.matchId == remoteState.matchId && previous.players.isNotEmpty() && previous != remoteState) {
                            playTransitionSound(previous, remoteState)
                        }
                        if (match.status == "ACTIVE" && isOnlineHost(match) && isBotTurn(remoteState)) {
                            if (botJob?.isActive != true) {
                                triggerBotIfNeeded()
                            }
                        }
                    }
                }
        }

        chatJob = viewModelScope.launch {
            var seenInitialSnapshot = false
            var seenIds = emptySet<String>()
            repo.observeMatchMessages(cleanCode)
                .catch { e ->
                    val root = unwrapFirestoreThrowable(e)
                    val isPermDenied = (root as? com.google.firebase.firestore.FirebaseFirestoreException)?.code ==
                        com.google.firebase.firestore.FirebaseFirestoreException.Code.PERMISSION_DENIED
                    if (!isPermDenied || _kickedNotice.value == null) {
                        _onlineError.value = root.localizedMessage ?: "Error al cargar el chat en tiempo real."
                    }
                }
                .collect { messages ->
                    if (!seenInitialSnapshot) {
                        seenInitialSnapshot = true
                        seenIds = messages.map { it.id }.toSet()
                    } else if (!_isChatOpen.value) {
                        val newFromOthers = messages.count {
                            it.id !in seenIds && it.senderUid != currentUserId
                        }
                        if (newFromOthers > 0) {
                            _unreadChatCount.value += newFromOthers
                        }
                        seenIds = messages.map { it.id }.toSet()
                    } else {
                        seenIds = messages.map { it.id }.toSet()
                    }
                    _chatMessages.value = messages
                }
        }
    }

    fun startActiveOnlineMatch() {
        val repo = onlineRepository ?: return
        val match = _activeOnlineMatch.value ?: return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.startOnlineMatch(match)
                .onFailure { err ->
                    _onlineError.value = err.localizedMessage ?: "No se pudo iniciar la partida online."
                }
            _isOnlineActionBusy.value = false
        }
    }

    fun kickLobbyPlayer(targetUid: String) {
        val repo = onlineRepository ?: return
        val match = _activeOnlineMatch.value ?: return
        if (!isOnlineHost(match) || match.status != "WAITING" || targetUid == currentUserId) return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.kickPlayerFromWaitingRoom(match.roomCode, targetUid)
                .onFailure { err ->
                    _onlineError.value = err.localizedMessage ?: "No se pudo expulsar al jugador."
                }
            _isOnlineActionBusy.value = false
        }
    }

    fun addOnlineBot() {
        val repo = onlineRepository ?: return
        val match = _activeOnlineMatch.value ?: return
        if (!isOnlineHost(match) || match.status != "WAITING") return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.addBotToWaitingRoom(match.roomCode)
                .onFailure { err ->
                    _onlineError.value = err.localizedMessage ?: "No se pudo añadir el bot IA."
                }
            _isOnlineActionBusy.value = false
        }
    }

    fun removeOnlineBot(botUid: String) {
        val repo = onlineRepository ?: return
        val match = _activeOnlineMatch.value ?: return
        if (!isOnlineHost(match) || match.status != "WAITING") return
        viewModelScope.launch {
            _isOnlineActionBusy.value = true
            _onlineError.value = null
            repo.removeBotFromWaitingRoom(match.roomCode, botUid)
                .onFailure { err ->
                    _onlineError.value = err.localizedMessage ?: "No se pudo quitar el bot IA."
                }
            _isOnlineActionBusy.value = false
        }
    }

    fun kickActiveMatchPlayer(targetUid: String) {
        val match = _activeOnlineMatch.value
        val current = _gameState.value
        if (isOnlineMatch && (!isOnlineHost(match) || targetUid == currentUserId)) return
        if (current.turnPhase == TurnPhase.GAME_OVER) return
        val updated = MonopolyEngine.expelPlayer(
            state = current,
            playerId = targetUid,
            reason = "Expulsado por el anfitrión"
        )
        if (updated == current) return
        updateState(updated)
        playTransitionSound(current, updated)
        triggerBotIfNeeded()
    }

    fun leaveOnlineMatch() {
        val match = _activeOnlineMatch.value
        val roomCode = _activeOnlineMatchId.value
        onlineMatchJob?.cancel()
        onlineMatchJob = null
        chatJob?.cancel()
        chatJob = null
        stopTurnTimer()
        lastTimerTurnKey = null
        _activeOnlineMatchId.value = null
        _activeOnlineMatch.value = null
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        _isChatOpen.value = false
        _selectedTileIndex.value = null
        if (match != null && roomCode != null && match.status == "WAITING" && match.hostUid == currentUserId) {
            viewModelScope.launch {
                onlineRepository?.deleteWaitingRoom(roomCode)
            }
        }
    }

    fun stopAllListenersForSignOut() {
        onlineMatchJob?.cancel()
        onlineMatchJob = null
        chatJob?.cancel()
        chatJob = null
        profileSyncJob?.cancel()
        profileSyncJob = null
        achievementsJob?.cancel()
        achievementsJob = null
        botJob?.cancel()
        botJob = null
        stopTurnTimer()
        _activeOnlineMatchId.value = null
        _activeOnlineMatch.value = null
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        _isChatOpen.value = false
    }

    fun startNewMatch(configs: List<PlayerSetupConfig>, settings: GameSettings) {
        onlineMatchJob?.cancel()
        onlineMatchJob = null
        chatJob?.cancel()
        chatJob = null
        _activeOnlineMatchId.value = null
        _activeOnlineMatch.value = null
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        botJob?.cancel()
        stopTurnTimer()
        _wealthHistory.value = emptyList()
        matchSessionStartMs = System.currentTimeMillis()
        accumulatedElapsedMs = 0L
        maxPrimaryPropertiesOwned = 0
        matchStatsCommitted = false
        applyMatchTimerSettings(settings)
        val initial = MonopolyEngine.createNewMatch(configs, settings)
        updateState(initial)
        triggerBotIfNeeded()
    }

    fun resumeSavedMatch(): Boolean {
        val loaded = storage.loadMatch() ?: return false
        onlineMatchJob?.cancel()
        onlineMatchJob = null
        chatJob?.cancel()
        chatJob = null
        _activeOnlineMatchId.value = null
        _activeOnlineMatch.value = null
        _chatMessages.value = emptyList()
        _unreadChatCount.value = 0
        botJob?.cancel()
        stopTurnTimer()
        _wealthHistory.value = emptyList()
        accumulatedElapsedMs = loaded.elapsedTimeMillis.coerceAtLeast(0L)
        matchSessionStartMs = System.currentTimeMillis()
        maxPrimaryPropertiesOwned = resolvePrimaryPlayer(loaded)?.let { p ->
            loaded.tiles.count { it.ownerId == p.id }
        } ?: 0
        matchStatsCommitted = loaded.turnPhase == TurnPhase.GAME_OVER
        applyMatchTimerSettings(loaded.settings)
        _gameState.value = loaded
        _players.value = loaded.players
        _activePlayers.value = loaded.players.filter { !it.isEliminated }
        _properties.value = loaded.tiles.map { it.toProperty() }
        _auctionState.value = loaded.auction
        _pendingTrade.value = loaded.pendingTrade
        _diceState.value = Dice(loaded.dice1, loaded.dice2)
        syncPowerSavingState(loaded.settings.powerSavingMode)
        syncWealthMetrics(loaded)
        gameLogger.syncFromState(loaded.logs)
        syncDecks(loaded)
        _hasSavedMatch.value = storage.hasSavedMatch()
        refreshTurnTimerForState(loaded)
        triggerBotIfNeeded()
        return true
    }

    fun abandonMatch() {
        botJob?.cancel()
        stopTurnTimer()
        if (isOnlineMatch) {
            leaveOnlineMatch()
        } else {
            storage.clearSavedMatch()
            _hasSavedMatch.value = false
        }
        _selectedTileIndex.value = null
        _playerWealthBreakdowns.value = emptyList()
        _wealthHistory.value = emptyList()
        matchSessionStartMs = 0L
        accumulatedElapsedMs = 0L
        maxPrimaryPropertiesOwned = 0
        matchStatsCommitted = false
    }

    fun updateUserProfile(playerName: String, favoriteToken: PlayerToken) {
        val trimmed = playerName.trim().ifEmpty { "Jugador 1" }
        val updated = _userProfile.value.copy(
            playerName = trimmed,
            favoriteToken = favoriteToken
        )
        _userProfile.value = updated
        storage.saveUserProfile(updated)
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                onlineRepository.saveUserProfile(updated)
            }
        }
    }

    fun resetUserProfileStats() {
        val current = _userProfile.value
        val reset = UserProfileStats(
            playerName = current.playerName,
            favoriteToken = current.favoriteToken
        )
        _userProfile.value = reset
        storage.saveUserProfile(reset)
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                onlineRepository.saveUserProfile(reset)
            }
        }
    }

    fun recordMatchStats(
        won: Boolean,
        propertiesAccumulated: Int,
        durationMs: Long,
        peakNetWorth: Int = 0,
        boardTheme: BoardTheme? = null
    ) {
        val current = _userProfile.value
        val updatedMapStats = if (boardTheme != null) {
            val key = boardTheme.name
            val prev = current.mapStats[key] ?: MapStats()
            current.mapStats + (key to prev.copy(
                gamesPlayed = prev.gamesPlayed + 1,
                gamesWon = prev.gamesWon + if (won) 1 else 0,
                highestNetWorth = maxOf(prev.highestNetWorth, peakNetWorth.coerceAtLeast(0))
            ))
        } else {
            current.mapStats
        }
        val updated = current.copy(
            gamesPlayed = current.gamesPlayed + 1,
            gamesWon = current.gamesWon + if (won) 1 else 0,
            totalPropertiesAccumulated = current.totalPropertiesAccumulated + propertiesAccumulated.coerceAtLeast(0),
            totalPlayTimeMillis = current.totalPlayTimeMillis + durationMs.coerceAtLeast(0L),
            highestNetWorth = maxOf(current.highestNetWorth, peakNetWorth.coerceAtLeast(0)),
            mapStats = updatedMapStats
        )
        _userProfile.value = updated
        storage.saveUserProfile(updated)
        if (onlineRepository != null && !currentUserId.isNullOrBlank()) {
            viewModelScope.launch {
                onlineRepository.saveUserProfile(updated)
            }
        }
    }

    fun selectTile(index: Int?) {
        _selectedTileIndex.value = index
    }

    fun toggleAudioMute(): Boolean = audioManager.toggleMute()

    fun setAudioMuted(muted: Boolean) = audioManager.setMuted(muted)

    fun playSoundEffect(effect: SoundEffect): Boolean = audioManager.play(effect)

    fun setTurnTimeLimit(seconds: Int) {
        val clamped = seconds.coerceAtLeast(1)
        _turnTimeLimitSeconds.value = clamped
        _remainingTurnSeconds.value = clamped
        if (_isTurnTimerRunning.value) {
            startTurnTimer(durationSeconds = clamped, tickIntervalMs = activeTickIntervalMs)
        }
    }

    fun setTurnTimerEnabled(enabled: Boolean) {
        _isTurnTimerEnabled.value = enabled
        if (!enabled) {
            stopTurnTimer()
        } else {
            refreshTurnTimerForState(_gameState.value)
        }
    }

    private fun applyMatchTimerSettings(settings: GameSettings) {
        if (settings.turnTimerSeconds <= 0) {
            _isTurnTimerEnabled.value = false
            _remainingTurnSeconds.value = 0
            stopTurnTimer()
        } else {
            val clamped = settings.turnTimerSeconds.coerceIn(5, 120)
            _turnTimeLimitSeconds.value = clamped
            _remainingTurnSeconds.value = clamped
            _isTurnTimerEnabled.value = true
        }
    }

    /**
     * Enables or disables power saving mode (reduced board animation frequency and
     * dimmed UI brightness) without pausing the match, bot loop, or turn timer.
     */
    fun setPowerSavingMode(enabled: Boolean) {
        val current = _gameState.value
        val updatedSettings = current.settings.copy(powerSavingMode = enabled)
        val logged = if (current.players.isNotEmpty() && current.settings.powerSavingMode != enabled) {
            MonopolyEngine.addLog(
                current.copy(settings = updatedSettings),
                if (enabled) "Modo ahorro de energía activado." else "Modo ahorro de energía desactivado."
            )
        } else {
            current.copy(settings = updatedSettings)
        }
        _gameState.value = logged
        syncPowerSavingState(enabled)
        gameLogger.syncFromState(logged.logs)
        if (!isOnlineMatch && logged.players.isNotEmpty() && logged.turnPhase != TurnPhase.GAME_OVER) {
            storage.saveMatch(logged)
        }
    }

    fun togglePowerSavingMode(): Boolean {
        val next = !_isPowerSavingMode.value
        setPowerSavingMode(next)
        return next
    }

    private fun syncPowerSavingState(enabled: Boolean) {
        _isPowerSavingMode.value = enabled
        _boardAnimationFrequency.value = if (enabled) POWER_SAVING_ANIMATION_FREQUENCY else 1.0f
        _interfaceBrightnessLevel.value = if (enabled) POWER_SAVING_BRIGHTNESS_LEVEL else 1.0f
    }

    fun startTurnTimer(
        durationSeconds: Int = _turnTimeLimitSeconds.value,
        tickIntervalMs: Long = 1000L
    ) {
        turnTimerJob?.cancel()
        val state = _gameState.value
        val activeActor = resolveTurnTimerActor(state)
        if (!_isTurnTimerEnabled.value ||
            state.players.isEmpty() ||
            state.turnPhase == TurnPhase.GAME_OVER ||
            activeActor == null ||
            activeActor.isBot ||
            activeActor.isEliminated
        ) {
            _isTurnTimerRunning.value = false
            return
        }

        val safeDuration = durationSeconds.coerceAtLeast(1)
        activeTickIntervalMs = tickIntervalMs.coerceAtLeast(1L)
        _turnTimeLimitSeconds.value = safeDuration
        _remainingTurnSeconds.value = safeDuration
        _isTurnTimerRunning.value = true
        lastTimerTurnKey = buildTimerTurnKey(state)

        turnTimerJob = viewModelScope.launch {
            var remaining = safeDuration
            while (remaining > 0 && isActive) {
                delay(activeTickIntervalMs)
                if (!isActive) return@launch
                remaining -= 1
                _remainingTurnSeconds.value = remaining
            }
            if (!isActive) return@launch

            val latest = _gameState.value
            val latestActor = resolveTurnTimerActor(latest)
            if (latest.turnPhase == TurnPhase.GAME_OVER || latestActor == null || latestActor.isBot) {
                _isTurnTimerRunning.value = false
                return@launch
            }

            val isLocalTurnNow = !isOnlineMatch || isLocalPlayerTurn(latest)
            if (isLocalTurnNow) {
                _isTurnTimerRunning.value = false
                skipCurrentTurn(reason = "Tiempo agotado", countAsInactivity = true)
            } else {
                // Grace ticks so a connected active client gets first chance, then host/fallback enforces timeout
                var grace = 3
                while (grace > 0 && isActive) {
                    delay(activeTickIntervalMs)
                    if (!isActive) return@launch
                    grace -= 1
                }
                val afterGrace = _gameState.value
                val afterActor = resolveTurnTimerActor(afterGrace)
                if (isActive &&
                    afterGrace.turnPhase != TurnPhase.GAME_OVER &&
                    afterActor != null &&
                    afterActor.id == latestActor.id &&
                    buildTimerTurnKey(afterGrace) == buildTimerTurnKey(latest) &&
                    isDesignatedTimeoutEnforcer(afterGrace, afterActor.id)
                ) {
                    _isTurnTimerRunning.value = false
                    forceInactivityTimeout(reason = "Tiempo agotado por inactividad")
                } else {
                    _isTurnTimerRunning.value = false
                }
            }
        }
    }

    fun resetTurnTimer() {
        startTurnTimer(durationSeconds = _turnTimeLimitSeconds.value, tickIntervalMs = activeTickIntervalMs)
    }

    fun stopTurnTimer() {
        turnTimerJob?.cancel()
        turnTimerJob = null
        _isTurnTimerRunning.value = false
    }

    fun skipCurrentTurn(
        reason: String = "Tiempo agotado",
        countAsInactivity: Boolean = true
    ): Boolean {
        val current = _gameState.value
        if (current.turnPhase == TurnPhase.GAME_OVER || current.players.isEmpty()) return false
        if (isOnlineMatch && !isLocalPlayerTurn(current)) return false
        val skipped = MonopolyEngine.skipCurrentPlayerTurn(
            state = current,
            reason = reason,
            countAsInactivity = countAsInactivity
        )
        if (skipped == current) return false
        updateState(skipped)
        playTransitionSound(current, skipped)
        triggerBotIfNeeded()
        return true
    }

    private fun forceInactivityTimeout(reason: String) {
        val current = _gameState.value
        if (current.turnPhase == TurnPhase.GAME_OVER || current.players.isEmpty()) return
        val skipped = MonopolyEngine.skipCurrentPlayerTurn(
            state = current,
            reason = reason,
            countAsInactivity = true
        )
        if (skipped == current) return
        updateState(skipped)
        playTransitionSound(current, skipped)
        triggerBotIfNeeded()
    }

    private fun resolveTurnTimerActor(state: GameState): Player? {
        return if (state.turnPhase == TurnPhase.AUCTION) {
            val bidderId = state.auction?.currentBidderId
            state.players.firstOrNull { it.id == bidderId }
        } else {
            state.currentPlayer
        }
    }

    private fun buildTimerTurnKey(state: GameState): String {
        val actorId = resolveTurnTimerActor(state)?.id.orEmpty()
        val bid = state.auction?.currentBid ?: 0
        return "${state.matchId}:${state.turnCount}:${state.turnPhase.name}:$actorId:$bid"
    }

    private fun isDesignatedTimeoutEnforcer(state: GameState, timedOutPlayerId: String): Boolean {
        if (!isOnlineMatch || currentUserId.isNullOrBlank()) return true
        val hostUid = _activeOnlineMatch.value?.hostUid
        val enforcerId = state.players.firstOrNull { !it.isEliminated && it.id != timedOutPlayerId && it.id == hostUid }?.id
            ?: state.players.firstOrNull { !it.isEliminated && it.id != timedOutPlayerId }?.id
        return currentUserId == enforcerId
    }

    /**
     * Simulates rolling two six-sided dice, detects doubles via [Dice.isDoubles],
     * and updates [diceState].
     */
    fun simulateDiceRoll(random: Random = Random.Default): Dice {
        val rolled = Dice(
            firstDie = random.nextInt(1, 7),
            secondDie = random.nextInt(1, 7)
        )
        _diceState.value = rolled
        audioManager.play(SoundEffect.DICE_ROLL)
        return rolled
    }

    /**
     * Records a custom action event in [gameLogger] and appends it to [gameState] logs.
     */
    fun logEvent(message: String, accentHex: Long? = null): GameLogEntry {
        val entry = gameLogger.logAction(message, accentHex)
        val current = _gameState.value
        val updated = current.copy(logs = (listOf(entry) + current.logs).take(50))
        updateState(updated)
        return entry
    }

    /**
     * Updates a specific player's board position based on a [Dice] roll,
     * wrapping around the board and awarding GO salary (including 5-lap +50 inflation in UNLIMITED mode).
     */
    fun updatePlayerPosition(playerId: String, dice: Dice, boardSize: Int = _gameState.value.boardSize) {
        if (boardSize <= 0) return
        val current = _gameState.value
        var movedName: String? = null
        var movedColor: Long? = null
        var landedTileName: String? = null
        val updatedPlayers = current.players.map { player ->
            if (player.userId == playerId && !player.isBankrupt) {
                val steps = dice.total
                val nextPosition = ((player.boardPosition + steps) % boardSize + boardSize) % boardSize
                val passedOrLandedGo = steps > 0 && (player.boardPosition + steps >= boardSize)
                val nextLaps = if (passedOrLandedGo) player.lapsCompleted + 1 else player.lapsCompleted
                val salary = if (passedOrLandedGo) {
                    MonopolyEngine.calculateGoSalary(current.settings, nextLaps)
                } else 0
                movedName = player.username
                movedColor = player.colorHex
                landedTileName = current.tiles.getOrNull(nextPosition)?.name
                player.copy(
                    boardPosition = nextPosition,
                    balance = player.balance + salary,
                    lapsCompleted = nextLaps
                )
            } else {
                player
            }
        }
        var nextState = current.copy(
            players = updatedPlayers,
            dice1 = dice.firstDie,
            dice2 = dice.secondDie
        )
        if (movedName != null && landedTileName != null) {
            nextState = MonopolyEngine.addLog(
                nextState,
                "$movedName cayó en $landedTileName.",
                movedColor
            )
        }
        updateState(MonopolyEngine.checkLimitVictory(nextState))
    }

    fun rollDice() {
        val current = _gameState.value
        val activePlayer = current.currentPlayer ?: return
        if (activePlayer.isBot ||
            current.turnPhase != TurnPhase.WAITING_FOR_ROLL ||
            _isDiceRolling.value ||
            (isOnlineMatch && !isLocalPlayerTurn(current))
        ) return

        viewModelScope.launch {
            _isDiceRolling.value = true
            audioManager.play(SoundEffect.DICE_ROLL)
            delay(if (_isPowerSavingMode.value) 240L else 1150L)
            _isDiceRolling.value = false
            val previous = _gameState.value
            val rolled = MonopolyEngine.rollDice(previous)
            updateState(rolled)
            playTransitionSound(previous, rolled)
            triggerBotIfNeeded()
        }
    }

    fun payJailFine() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.payJailFine(current)
        if (updated != current) {
            updateState(updated)
            resetTurnTimer()
        }
    }

    fun useJailFreeCard() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.useJailFreeCard(current)
        if (updated != current) {
            updateState(updated)
            resetTurnTimer()
        }
    }

    fun canUseInventoryCard(
        cardType: InventoryCardType,
        playerId: String = resolveInventoryOwnerId(_gameState.value)
    ): Boolean {
        return MonopolyEngine.canUseInventoryCard(_gameState.value, playerId, cardType)
    }

    fun useInventoryCard(cardType: InventoryCardType): Boolean {
        val current = _gameState.value
        val active = current.currentPlayer ?: return false
        if (active.isBot || (isOnlineMatch && !isLocalPlayerTurn(current))) return false
        val updated = MonopolyEngine.useInventoryCard(current, active.id, cardType)
        if (updated == current) return false
        updateState(updated)
        playTransitionSound(current, updated)
        resetTurnTimer()
        triggerBotIfNeeded()
        return true
    }

    private fun resolveInventoryOwnerId(state: GameState): String {
        if (isOnlineMatch && !currentUserId.isNullOrBlank()) {
            return currentUserId
        }
        return state.currentPlayer?.id.orEmpty()
    }

    /**
     * Allows [playerId] to purchase the property they are currently standing on
     * if it is unowned, purchasable, and the player has sufficient balance.
     */
    fun purchaseCurrentProperty(
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        val current = _gameState.value
        val player = current.players.firstOrNull { it.userId == playerId && !it.isBankrupt } ?: return false
        val tile = current.tiles.getOrNull(player.boardPosition) ?: return false
        val isPurchasable = tile.type in listOf(TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY) && tile.price > 0
        if (!isPurchasable || tile.ownerId != null || player.balance < tile.price) {
            return false
        }

        val updatedPlayer = player.copy(balance = player.balance - tile.price)
        val updatedTile = tile.copy(ownerId = player.userId)
        val nextPhase = if (current.turnPhase == TurnPhase.AWAITING_BUY_DECISION) TurnPhase.TURN_END else current.turnPhase
        val nextState = MonopolyEngine.addLog(
            current.copy(
                players = current.players.map { if (it.userId == player.userId) updatedPlayer else it },
                tiles = current.tiles.map { if (it.index == tile.index) updatedTile else it },
                turnPhase = nextPhase
            ),
            "${player.username} compró ${tile.name} por ${formatArepas(tile.price)}.",
            player.colorHex
        )
        updateState(MonopolyEngine.checkLimitVictory(nextState))
        audioManager.play(SoundEffect.BUY_PROPERTY)
        return true
    }

    fun buyProperty() {
        val current = _gameState.value
        val active = current.currentPlayer ?: return
        if (active.isBot ||
            current.turnPhase != TurnPhase.AWAITING_BUY_DECISION ||
            (isOnlineMatch && !isLocalPlayerTurn(current))
        ) return
        purchaseCurrentProperty(active.userId)
    }

    /**
     * Calculates and triggers a rent payment when [landingPlayerId] lands on an
     * already-owned, unmortgaged property owned by another player, transferring
     * the rent amount to the owner (or entering debt resolution if insufficient funds).
     * Returns the rent amount due, or 0 if no rent applies.
     */
    fun processRentPayment(
        landingPlayerId: String = _gameState.value.currentPlayer?.userId ?: "",
        diceRoll: Int = _diceState.value.total
    ): Int {
        val current = _gameState.value
        val landingPlayer = current.players.firstOrNull { it.userId == landingPlayerId && !it.isBankrupt } ?: return 0
        val tile = current.tiles.getOrNull(landingPlayer.boardPosition) ?: return 0
        val ownerId = tile.ownerId ?: return 0
        if (ownerId == landingPlayer.userId || tile.isMortgaged) return 0
        val owner = current.players.firstOrNull { it.userId == ownerId && !it.isBankrupt } ?: return 0

        val rentAmount = MonopolyEngine.calculateRent(current, tile, diceRoll)
        if (rentAmount <= 0) return 0

        val nextState = if (landingPlayer.balance >= rentAmount) {
            val updatedPlayers = current.players.map { p ->
                when (p.userId) {
                    landingPlayer.userId -> p.copy(balance = p.balance - rentAmount)
                    owner.userId -> p.copy(balance = p.balance + rentAmount)
                    else -> p
                }
            }
            val updatedRentCounters = current.rentCollectedByPlayer.toMutableMap().apply {
                this[owner.userId] = (this[owner.userId] ?: 0) + rentAmount
            }
            MonopolyEngine.checkLimitVictory(
                MonopolyEngine.addLog(
                    current.copy(players = updatedPlayers, rentCollectedByPlayer = updatedRentCounters),
                    "${landingPlayer.username} pagó ${formatArepas(rentAmount)} de alquiler a ${owner.username} por ${tile.name}.",
                    landingPlayer.colorHex
                )
            )
        } else if (!MonopolyEngine.canCoverDebt(current, landingPlayer.userId, rentAmount)) {
            val debtLogged = MonopolyEngine.addLog(
                current.copy(
                    debtAmount = rentAmount,
                    debtCreditorId = owner.userId
                ),
                "${landingPlayer.username} no puede cubrir ${formatArepas(rentAmount)} de alquiler a ${owner.username} por ${tile.name}.",
                landingPlayer.colorHex
            )
            MonopolyEngine.declareBankruptcy(
                state = debtLogged,
                playerId = landingPlayer.userId,
                releasePropertiesToBank = true
            )
        } else {
            MonopolyEngine.addLog(
                current.copy(
                    turnPhase = TurnPhase.DEBT_RESOLUTION,
                    debtAmount = rentAmount,
                    debtCreditorId = owner.userId
                ),
                "${landingPlayer.username} debe pagar ${formatArepas(rentAmount)} de alquiler a ${owner.username} por ${tile.name}.",
                landingPlayer.colorHex
            )
        }
        updateState(nextState)
        if (nextState.turnPhase == TurnPhase.GAME_OVER) {
            audioManager.play(SoundEffect.VICTORY)
        } else if (nextState.players.count { it.isBankrupt } > current.players.count { it.isBankrupt }) {
            audioManager.play(SoundEffect.BANKRUPTCY)
        } else {
            audioManager.play(SoundEffect.RENT_PAYMENT)
        }
        return rentAmount
    }

    /**
     * Inicia una subasta pública para la propiedad en la que está parado [playerId]
     * cuando decide no comprarla, permitiendo pujar a los demás jugadores.
     */
    fun declinePropertyAndStartAuction(
        playerId: String = _gameState.value.currentPlayer?.userId ?: "",
        includeDecliningPlayer: Boolean = false,
        startingBid: Int = 10
    ): Boolean {
        val current = _gameState.value
        val player = current.players.firstOrNull { it.userId == playerId && !it.isBankrupt } ?: return false
        return startPublicAuctionForTile(
            tileIndex = player.boardPosition,
            decliningPlayerId = player.userId,
            includeDecliningPlayer = includeDecliningPlayer,
            startingBid = startingBid
        )
    }

    fun startPublicAuctionForTile(
        tileIndex: Int,
        decliningPlayerId: String? = null,
        includeDecliningPlayer: Boolean = false,
        startingBid: Int = 10
    ): Boolean {
        val current = _gameState.value
        val updated = MonopolyEngine.startPublicAuction(
            state = current,
            tileIndex = tileIndex,
            decliningPlayerId = decliningPlayerId,
            includeDecliningPlayer = includeDecliningPlayer,
            startingBid = startingBid
        )
        if (updated == current || updated.auction == null) return false
        updateState(updated)
        triggerBotIfNeeded()
        return true
    }

    fun submitAuctionBid(playerId: String, bidAmount: Int): Boolean {
        val current = _gameState.value
        val updated = MonopolyEngine.submitAuctionBid(current, playerId, bidAmount)
        if (updated == current) return false
        updateState(updated)
        triggerBotIfNeeded()
        return true
    }

    fun withdrawFromAuction(playerId: String): Boolean {
        val current = _gameState.value
        val updated = MonopolyEngine.withdrawFromAuction(current, playerId)
        if (updated == current) return false
        updateState(updated)
        playTransitionSound(current, updated)
        triggerBotIfNeeded()
        return true
    }

    fun finalizeAuction(): Boolean {
        val current = _gameState.value
        if (current.turnPhase != TurnPhase.AUCTION || current.auction == null) return false
        val updated = MonopolyEngine.finalizeAuction(current)
        if (updated == current) return false
        updateState(updated)
        playTransitionSound(current, updated)
        triggerBotIfNeeded()
        return true
    }

    fun startAuction() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        updateState(MonopolyEngine.startAuctionForCurrentTile(current))
        triggerBotIfNeeded()
    }

    fun skipBuyAndAuction() {
        val current = _gameState.value
        val active = current.currentPlayer ?: return
        if (active.isBot ||
            current.turnPhase != TurnPhase.AWAITING_BUY_DECISION ||
            (isOnlineMatch && !isLocalPlayerTurn(current))
        ) return
        updateState(MonopolyEngine.declinePurchaseWithoutAuction(current))
        triggerBotIfNeeded()
    }

    fun placeAuctionBid(increment: Int) {
        val current = _gameState.value
        val bidderId = current.auction?.currentBidderId ?: return
        val bidder = current.players.firstOrNull { it.id == bidderId } ?: return
        if (bidder.isBot || (isOnlineMatch && bidder.userId != currentUserId)) return
        updateState(MonopolyEngine.placeAuctionBid(current, increment))
        triggerBotIfNeeded()
    }

    fun foldAuction() {
        val current = _gameState.value
        val bidderId = current.auction?.currentBidderId ?: return
        val bidder = current.players.firstOrNull { it.id == bidderId } ?: return
        if (bidder.isBot || (isOnlineMatch && bidder.userId != currentUserId)) return
        updateState(MonopolyEngine.foldAuction(current))
        triggerBotIfNeeded()
    }

    fun shuffleDecks() {
        val current = _gameState.value
        val chanceCards = BoardData.chanceCardsFor(current.settings.boardTheme)
        val chestCards = BoardData.communityChestCardsFor(current.settings.boardTheme)
        val newChanceOrder = chanceCards.indices.shuffled()
        val newChestOrder = chestCards.indices.shuffled()
        updateState(
            current.copy(
                chanceDeckOrder = newChanceOrder,
                chestDeckOrder = newChestOrder
            )
        )
    }

    /**
     * Roba la carta superior del mazo de Suerte o Caja de Comunidad si [playerId]
     * está en una casilla de ese tipo, rotando la carta al final del mazo.
     */
    fun drawCardForCurrentTile(
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Card? {
        val current = _gameState.value
        val player = current.players.firstOrNull { it.userId == playerId && !it.isBankrupt } ?: return null
        val tile = current.tiles.getOrNull(player.boardPosition) ?: return null
        val theme = current.settings.boardTheme

        return when (tile.type) {
            TileType.CHANCE -> {
                val deck = BoardData.chanceCardsFor(theme)
                val order = current.chanceDeckOrder.ifEmpty { deck.indices.toList() }
                val idx = order.first().coerceIn(0, deck.lastIndex)
                val drawn = deck[idx]
                val rotated = order.drop(1) + idx
                updateState(
                    MonopolyEngine.addLog(
                        current.copy(
                            chanceDeckOrder = rotated,
                            pendingCard = drawn,
                            turnPhase = TurnPhase.CARD_DRAWN
                        ),
                        "${player.username} robó una carta de Suerte: ${drawn.title}.",
                        player.colorHex
                    )
                )
                audioManager.play(SoundEffect.CARD_DRAW)
                drawn
            }
            TileType.COMMUNITY_CHEST -> {
                val deck = BoardData.communityChestCardsFor(theme)
                val order = current.chestDeckOrder.ifEmpty { deck.indices.toList() }
                val idx = order.first().coerceIn(0, deck.lastIndex)
                val drawn = deck[idx]
                val rotated = order.drop(1) + idx
                updateState(
                    MonopolyEngine.addLog(
                        current.copy(
                            chestDeckOrder = rotated,
                            pendingCard = drawn,
                            turnPhase = TurnPhase.CARD_DRAWN
                        ),
                        "${player.username} robó una carta de Caja de Comunidad: ${drawn.title}.",
                        player.colorHex
                    )
                )
                audioManager.play(SoundEffect.CARD_DRAW)
                drawn
            }
            else -> null
        }
    }

    fun confirmPendingCard() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        updateState(MonopolyEngine.applyPendingCard(current))
        triggerBotIfNeeded()
    }

    fun ownsColorGroup(playerId: String, group: ColorGroup): Boolean {
        return MonopolyEngine.ownsColorGroup(_gameState.value.tiles, playerId, group)
    }

    fun canBuildHouseOnProperty(
        tileIndex: Int,
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        val current = _gameState.value
        val tile = current.tiles.getOrNull(tileIndex) ?: return false
        return tile.houses < 4 && MonopolyEngine.canBuildHouse(current, playerId, tileIndex)
    }

    fun canBuildHotelOnProperty(
        tileIndex: Int,
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        val current = _gameState.value
        val tile = current.tiles.getOrNull(tileIndex) ?: return false
        return tile.houses == 4 && MonopolyEngine.canBuildHouse(current, playerId, tileIndex)
    }

    /**
     * Construye una casa (niveles 1..4) en la propiedad indicada si [playerId]
     * es dueño de todo el grupo de color, cumple construcción uniforme y tiene saldo.
     */
    fun buildHouseOnProperty(
        tileIndex: Int,
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        if (!canBuildHouseOnProperty(tileIndex, playerId)) return false
        val updated = MonopolyEngine.buildHouse(_gameState.value, tileIndex, playerId)
        if (updated == _gameState.value) return false
        updateState(updated)
        audioManager.play(SoundEffect.BUILD_UPGRADE)
        return true
    }

    /**
     * Construye un hotel en la propiedad indicada (requiere 4 casas previas en todo
     * el grupo de color y saldo suficiente).
     */
    fun buildHotelOnProperty(
        tileIndex: Int,
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        if (!canBuildHotelOnProperty(tileIndex, playerId)) return false
        val updated = MonopolyEngine.buildHouse(_gameState.value, tileIndex, playerId)
        if (updated == _gameState.value) return false
        updateState(updated)
        audioManager.play(SoundEffect.BUILD_UPGRADE)
        return true
    }

    /**
     * Construye la siguiente mejora disponible (casa o hotel) en la propiedad indicada
     * si [playerId] posee todo el grupo de color.
     */
    fun buildPropertyUpgrade(
        tileIndex: Int,
        playerId: String = _gameState.value.currentPlayer?.userId ?: ""
    ): Boolean {
        val current = _gameState.value
        if (!MonopolyEngine.canBuildHouse(current, playerId, tileIndex)) return false
        val updated = MonopolyEngine.buildHouse(current, tileIndex, playerId)
        if (updated == current) return false
        updateState(updated)
        audioManager.play(SoundEffect.BUILD_UPGRADE)
        return true
    }

    fun buildHouse(tileIndex: Int) {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.buildHouse(current, tileIndex)
        if (updated != current) {
            updateState(updated)
            audioManager.play(SoundEffect.BUILD_UPGRADE)
            resetTurnTimer()
        }
    }

    fun sellHouse(tileIndex: Int) {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.sellHouse(current, tileIndex)
        if (updated != current) {
            updateState(updated)
            resetTurnTimer()
        }
    }

    fun mortgageProperty(tileIndex: Int) {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.mortgageProperty(current, tileIndex)
        if (updated != current) {
            updateState(updated)
            resetTurnTimer()
        }
    }

    fun unmortgageProperty(tileIndex: Int) {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.unmortgageProperty(current, tileIndex)
        if (updated != current) {
            updateState(updated)
            resetTurnTimer()
        }
    }

    fun calculateAvailableFundsForDebt(playerId: String): Int {
        return MonopolyEngine.calculateLiquidationCapacity(_gameState.value, playerId)
    }

    fun canPayDebt(playerId: String, debtAmount: Int): Boolean {
        return MonopolyEngine.canCoverDebt(_gameState.value, playerId, debtAmount)
    }

    /**
     * Detecta si [playerId] no puede cubrir [debtAmount] (incluso liquidando sus
     * propiedades y construcciones). Si es insolvente, lo elimina del juego y
     * libera sus propiedades, devolviendo `true`.
     */
    fun checkAndHandleBankruptcy(
        playerId: String = _gameState.value.currentPlayer?.userId ?: "",
        debtAmount: Int = _gameState.value.debtAmount,
        releasePropertiesToBank: Boolean = true
    ): Boolean {
        val current = _gameState.value
        val player = current.players.firstOrNull { it.userId == playerId && !it.isBankrupt } ?: return false
        val effectiveDebt = if (debtAmount > 0) debtAmount else current.debtAmount
        val isInsolvent = if (effectiveDebt > 0) {
            !MonopolyEngine.canCoverDebt(current, player.userId, effectiveDebt)
        } else {
            player.balance < 0
        }
        if (!isInsolvent) return false

        val updated = MonopolyEngine.declareBankruptcy(
            state = current,
            playerId = player.userId,
            releasePropertiesToBank = releasePropertiesToBank
        )
        updateState(updated)
        audioManager.play(if (updated.turnPhase == TurnPhase.GAME_OVER) SoundEffect.VICTORY else SoundEffect.BANKRUPTCY)
        triggerBotIfNeeded()
        return true
    }

    fun eliminateBankruptPlayer(
        playerId: String,
        releasePropertiesToBank: Boolean = true
    ): Boolean {
        val current = _gameState.value
        val updated = MonopolyEngine.declareBankruptcy(
            state = current,
            playerId = playerId,
            releasePropertiesToBank = releasePropertiesToBank
        )
        if (updated == current) return false
        updateState(updated)
        audioManager.play(if (updated.turnPhase == TurnPhase.GAME_OVER) SoundEffect.VICTORY else SoundEffect.BANKRUPTCY)
        triggerBotIfNeeded()
        return true
    }

    fun declareBankruptcy() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        val updated = MonopolyEngine.declareBankruptcy(current)
        updateState(updated)
        audioManager.play(if (updated.turnPhase == TurnPhase.GAME_OVER) SoundEffect.VICTORY else SoundEffect.BANKRUPTCY)
        triggerBotIfNeeded()
    }

    fun canProposeTrade(offer: TradeOffer): Boolean {
        return MonopolyEngine.isValidTradeOffer(_gameState.value, offer)
    }

    /**
     * Proposes a trade between two players involving properties, cash, and/or
     * Get Out of Jail Free cards. Returns `true` if the offer is valid and processed.
     */
    fun proposePlayerTrade(
        fromPlayerId: String,
        toPlayerId: String,
        offeredTileIndices: List<Int> = emptyList(),
        requestedTileIndices: List<Int> = emptyList(),
        offeredCash: Int = 0,
        requestedCash: Int = 0,
        offeredJailFreeCards: Int = 0,
        requestedJailFreeCards: Int = 0
    ): Boolean {
        val offer = TradeOffer(
            fromPlayerId = fromPlayerId,
            toPlayerId = toPlayerId,
            offeredTileIndices = offeredTileIndices,
            requestedTileIndices = requestedTileIndices,
            offeredCash = offeredCash,
            requestedCash = requestedCash,
            offeredJailFreeCards = offeredJailFreeCards,
            requestedJailFreeCards = requestedJailFreeCards
        )
        val current = _gameState.value
        if (!MonopolyEngine.isValidTradeOffer(current, offer)) return false
        val updated = MonopolyEngine.proposeTrade(current, offer)
        if (updated == current) return false
        updateState(updated)
        return true
    }

    fun executeDirectTrade(offer: TradeOffer): Boolean {
        val current = _gameState.value
        if (!MonopolyEngine.isValidTradeOffer(current, offer)) return false
        val updated = MonopolyEngine.executeTrade(current, offer)
        if (updated == current) return false
        updateState(updated)
        return true
    }

    fun acceptPendingTrade(): Boolean {
        val current = _gameState.value
        val offer = current.pendingTrade ?: return false
        val valid = MonopolyEngine.isValidTradeOffer(current, offer)
        val updated = MonopolyEngine.respondToPendingTrade(current, accepted = true)
        updateState(updated)
        return valid
    }

    fun rejectPendingTrade(): Boolean {
        val current = _gameState.value
        if (current.pendingTrade == null) return false
        updateState(MonopolyEngine.respondToPendingTrade(current, accepted = false))
        return true
    }

    fun proposeTrade(offer: TradeOffer) {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true) return
        if (isOnlineMatch && (!isLocalPlayerTurn(current) || offer.fromPlayerId != currentUserId)) return
        updateState(MonopolyEngine.proposeTrade(current, offer))
    }

    fun respondToTrade(accepted: Boolean) {
        val current = _gameState.value
        val offer = current.pendingTrade ?: return
        if (isOnlineMatch && !currentUserId.isNullOrBlank() && offer.toPlayerId != currentUserId) {
            return
        }
        updateState(MonopolyEngine.respondToPendingTrade(current, accepted))
    }

    fun cancelPendingTrade() {
        val current = _gameState.value
        val offer = current.pendingTrade ?: return
        if (isOnlineMatch && !currentUserId.isNullOrBlank() && offer.fromPlayerId != currentUserId) {
            return
        }
        updateState(MonopolyEngine.cancelPendingTrade(current))
    }

    fun endTurnOrRollAgain() {
        val current = _gameState.value
        if (current.currentPlayer?.isBot == true || (isOnlineMatch && !isLocalPlayerTurn(current))) return
        updateState(MonopolyEngine.endTurnOrRollAgain(current))
        triggerBotIfNeeded()
    }

    fun endMatchEarlyByNetWorth() {
        if (isOnlineMatch) {
            leaveOnlineMatch()
            return
        }
        botJob?.cancel()
        stopTurnTimer()
        val current = _gameState.value
        val active = current.players.filter { !it.isBankrupt }
        val winner = active.maxByOrNull { MonopolyEngine.calculateNetWorth(current, it) }
        val finished = MonopolyEngine.addLog(
            current.copy(
                turnPhase = TurnPhase.GAME_OVER,
                winnerId = winner?.id
            ),
            "Partida finalizada por patrimonio neto. ¡Gana ${winner?.name ?: "Jugador"}!"
        )
        updateState(finished)
    }

    private fun updateState(newState: GameState) {
        val previous = _gameState.value
        val totalElapsedMs = currentTotalElapsedMillis()
        val stateWithElapsed = newState.copy(elapsedTimeMillis = totalElapsedMs)
        applyStateLocally(stateWithElapsed, totalElapsedMs)

        val matchId = _activeOnlineMatchId.value
        val repo = onlineRepository
        if (matchId != null && repo != null) {
            viewModelScope.launch {
                repo.syncGameState(matchId, previous, stateWithElapsed)
                    .onFailure { err ->
                        _onlineError.value = err.localizedMessage ?: "Error al sincronizar el estado con Firestore."
                    }
            }
        } else {
            if (stateWithElapsed.turnPhase == TurnPhase.GAME_OVER) {
                storage.clearSavedMatch()
                _hasSavedMatch.value = false
            } else if (stateWithElapsed.players.isNotEmpty()) {
                storage.saveMatch(stateWithElapsed)
                _hasSavedMatch.value = true
            }
        }
    }

    private fun applyRemoteState(remoteState: GameState) {
        val totalElapsedMs = currentTotalElapsedMillis()
        val stateWithElapsed = remoteState.copy(elapsedTimeMillis = totalElapsedMs)
        applyStateLocally(stateWithElapsed, totalElapsedMs)
    }

    private fun applyStateLocally(stateWithElapsed: GameState, totalElapsedMs: Long) {
        _gameState.value = stateWithElapsed
        _players.value = stateWithElapsed.players
        _activePlayers.value = stateWithElapsed.players.filter { !it.isEliminated }
        _properties.value = stateWithElapsed.tiles.map { it.toProperty() }
        _auctionState.value = stateWithElapsed.auction
        _pendingTrade.value = stateWithElapsed.pendingTrade
        _diceState.value = Dice(stateWithElapsed.dice1, stateWithElapsed.dice2)
        syncPowerSavingState(stateWithElapsed.settings.powerSavingMode)
        syncWealthMetrics(stateWithElapsed)
        updatePrimaryPropertyPeak(stateWithElapsed)
        evaluateAndUnlockAchievements(stateWithElapsed)
        gameLogger.syncFromState(stateWithElapsed.logs)
        syncDecks(stateWithElapsed)
        if (stateWithElapsed.turnPhase == TurnPhase.GAME_OVER) {
            stopTurnTimer()
            commitCompletedMatchStatsIfNeeded(stateWithElapsed, totalElapsedMs)
        } else if (stateWithElapsed.players.isNotEmpty()) {
            refreshTurnTimerForState(stateWithElapsed)
        }
    }

    private fun mapFirestoreToGameState(
        match: FirestoreOnlineMatch,
        remotePlayers: List<FirestoreMatchPlayer>,
        remoteProps: List<FirestoreMatchProperty>,
        previous: GameState
    ): GameState {
        val theme = match.boardThemeEnum()
        val limitMode = match.limitModeEnum()
        val propsByIndex = remoteProps.associateBy { it.tileIndex.toInt() }
        val baseBoard = BoardData.createBoard(theme)
        val tiles = baseBoard.map { tile ->
            val prop = propsByIndex[tile.index]
            if (prop != null) {
                tile.copy(
                    ownerId = prop.ownerId,
                    houses = prop.houses.toInt().coerceIn(0, 5),
                    isMortgaged = prop.mortgaged
                )
            } else {
                tile
            }
        }
        val players = remotePlayers
            .sortedBy { it.seatOrder }
            .map { it.toPlayer(tiles.size) }
        val turnPhase = enumValues<TurnPhase>().firstOrNull { it.name == match.turnPhase }
            ?: TurnPhase.WAITING_FOR_ROLL
        val pendingCard = match.pendingCardId?.let { id ->
            BoardData.findCardById(id, theme)
        }
        val maxTileIdx = (tiles.size - 1).coerceAtLeast(39)
        val auction = match.auctionTileIndex?.let { tileIdx ->
            AuctionState(
                tileIndex = tileIdx.toInt().coerceIn(0, maxTileIdx),
                currentBid = (match.auctionCurrentBid ?: 0L).toInt(),
                highestBidderId = match.auctionHighestBidderId,
                activeBidderIds = match.auctionActiveBidderIds ?: emptyList(),
                currentTurnBidderIndex = (match.auctionTurnIndex ?: 0L).toInt().coerceAtLeast(0)
            )
        }
        val baseLogs = if (previous.matchId == match.roomCode) previous.logs else emptyList()
        val updatedLogs = if (match.lastLogMessage.isNotBlank() &&
            baseLogs.firstOrNull()?.message != match.lastLogMessage
        ) {
            (listOf(GameLogEntry(id = System.nanoTime(), message = match.lastLogMessage)) + baseLogs).take(50)
        } else {
            baseLogs
        }
        return GameState(
            matchId = match.roomCode,
            tiles = tiles,
            players = players,
            currentPlayerIndex = match.currentPlayerIndex.toInt().coerceIn(0, (players.size - 1).coerceAtLeast(0)),
            turnPhase = turnPhase,
            dice1 = match.dice1.toInt().coerceIn(1, 6),
            dice2 = match.dice2.toInt().coerceIn(1, 6),
            consecutiveDoubles = match.consecutiveDoubles.toInt().coerceIn(0, 3),
            rolledDoublesThisTurn = match.rolledDoublesThisTurn,
            freeParkingPot = match.freeParkingPot.toInt().coerceAtLeast(0),
            pendingCard = pendingCard,
            auction = auction,
            pendingTrade = match.toPendingTradeOrNull(),
            debtAmount = match.debtAmount.toInt().coerceAtLeast(0),
            debtCreditorId = match.debtCreditorId,
            settings = GameSettings(
                startingCash = match.startingCash.toInt(),
                freeParkingPotEnabled = match.freeParkingPotEnabled,
                powerSavingMode = _isPowerSavingMode.value,
                boardTheme = theme,
                limitMode = limitMode,
                turnTimerSeconds = match.turnTimerSeconds.toInt().coerceIn(0, 60),
                goSalaryBase = match.goSalaryBase.toInt().coerceIn(50, 1000),
                lapInflationEnabled = match.lapInflationEnabled
            ),
            logs = updatedLogs,
            winnerId = match.winnerId,
            turnCount = match.turnCount.toInt().coerceAtLeast(1),
            chanceDeckOrder = match.chanceDeckOrder.map { it.toInt() },
            chestDeckOrder = match.chestDeckOrder.map { it.toInt() },
            elapsedTimeMillis = currentTotalElapsedMillis()
        )
    }

    private fun currentTotalElapsedMillis(): Long {
        val activeSessionMs = if (matchSessionStartMs > 0L) {
            (System.currentTimeMillis() - matchSessionStartMs).coerceAtLeast(0L)
        } else {
            0L
        }
        return accumulatedElapsedMs + activeSessionMs
    }

    private fun resolvePrimaryPlayer(state: GameState): Player? {
        if (!currentUserId.isNullOrBlank()) {
            state.players.firstOrNull { it.userId == currentUserId }?.let { return it }
        }
        val profileName = _userProfile.value.playerName
        return state.players.firstOrNull { !it.isBot && it.name.equals(profileName, ignoreCase = true) }
            ?: state.players.firstOrNull { !it.isBot }
            ?: state.players.firstOrNull()
    }

    private fun updatePrimaryPropertyPeak(state: GameState) {
        val primary = resolvePrimaryPlayer(state) ?: return
        val ownedNow = state.tiles.count { it.ownerId == primary.id }
        if (ownedNow > maxPrimaryPropertiesOwned) {
            maxPrimaryPropertiesOwned = ownedNow
        }
    }

    private fun commitCompletedMatchStatsIfNeeded(state: GameState, totalElapsedMs: Long) {
        if (matchStatsCommitted || state.players.isEmpty()) return
        matchStatsCommitted = true
        val primary = resolvePrimaryPlayer(state)
        val won = primary != null && state.winnerId == primary.id
        val ownedAtEnd = primary?.let { p -> state.tiles.count { it.ownerId == p.id } } ?: 0
        val accumulatedProps = maxOf(ownedAtEnd, maxPrimaryPropertiesOwned)
        val peakWorth = primary?.let { p -> MonopolyEngine.calculateNetWorth(state, p) } ?: 0
        val effectiveDuration = totalElapsedMs.coerceAtLeast(1000L)
        recordMatchStats(
            won = won,
            propertiesAccumulated = accumulatedProps,
            durationMs = effectiveDuration,
            peakNetWorth = peakWorth,
            boardTheme = state.settings.boardTheme
        )
    }

    private fun publishAchievementsList() {
        _achievementsState.value = UiState.Success(
            AchievementType.entries.map { type ->
                unlockedAchievementsCache[type] ?: PlayerAchievementItem(type = type, unlocked = false)
            }
        )
    }

    private fun evaluateAndUnlockAchievements(state: GameState) {
        val primary = resolvePrimaryPlayer(state) ?: return
        val netWorth = MonopolyEngine.calculateNetWorth(state, primary).coerceAtLeast(0)
        val cash = primary.balance.coerceAtLeast(0)
        val peakValue = maxOf(cash, netWorth)
        val ownedTiles = state.tiles.filter { it.ownerId == primary.id }
        val ownedCount = ownedTiles.size
        val railroadCount = ownedTiles.count { it.type == TileType.RAILROAD }
        val utilityCount = ownedTiles.count { it.type == TileType.UTILITY }
        val monopolyCount = ColorGroup.entries
            .filter { it != ColorGroup.NONE && it != ColorGroup.RAILROAD && it != ColorGroup.UTILITY }
            .count { MonopolyEngine.ownsColorGroup(state.tiles, primary.id, it) }
        val totalHouses = ownedTiles.sumOf { if (it.houses in 1..4) it.houses else 0 }
        val totalHotels = ownedTiles.count { it.houses >= 5 }
        val isWinner = state.turnPhase == TurnPhase.GAME_OVER && state.winnerId == primary.id
        val maxCashThreshold = maxOf(state.settings.startingCash + 1000, 2500)
        val profile = _userProfile.value

        val doublesCount = state.doublesRolledByPlayer[primary.id] ?: 0
        val helicoideCount = state.helicoideVisitsByPlayer[primary.id] ?: 0
        val bailCount = state.bailPaidByPlayer[primary.id] ?: 0
        val cardExitCount = state.jailCardExitByPlayer[primary.id] ?: 0
        val doublesExitCount = state.jailDoublesExitByPlayer[primary.id] ?: 0
        val taxesPaid = state.taxesPaidByPlayer[primary.id] ?: 0
        val parkingCollected = state.freeParkingCollectedByPlayer[primary.id] ?: 0
        val auctionsWon = state.auctionsWonByPlayer[primary.id] ?: 0
        val tradesDone = state.tradesCompletedByPlayer[primary.id] ?: 0
        val cardsDrawn = state.cardsDrawnByPlayer[primary.id] ?: 0
        val rentCollected = state.rentCollectedByPlayer[primary.id] ?: 0
        val mortgagedCount = state.mortgagedCountByPlayer[primary.id] ?: 0
        val unmortgagedCount = state.unmortgagedCountByPlayer[primary.id] ?: 0
        val bankruptciesCaused = state.bankruptciesCausedByPlayer[primary.id] ?: 0
        val lowestCash = state.lowestCashSeenByPlayer[primary.id] ?: cash

        val earnedMilestones = buildList<Pair<AchievementType, Int>> {
            // Propiedades & Portafolio
            if (ownedCount >= 1) add(AchievementType.FIRST_PROPERTY to cash)
            if (ownedCount >= 2) add(AchievementType.PROPS_2 to cash)
            if (ownedCount >= 3) add(AchievementType.PROPS_3 to cash)
            if (ownedCount >= 5) add(AchievementType.PROPS_5 to cash)
            if (ownedCount >= 8) add(AchievementType.PROPS_8 to cash)
            if (ownedCount >= 10) add(AchievementType.PROPS_10 to cash)
            if (ownedCount >= 12) add(AchievementType.PROPS_12 to cash)
            if (ownedCount >= 15) add(AchievementType.PROPS_15 to cash)
            if (ownedCount >= 20) add(AchievementType.PROPS_20 to cash)
            if (ownedCount >= 25) add(AchievementType.PROPS_25 to cash)
            if (ownedCount >= 30) add(AchievementType.PROPS_30 to cash)
            if (railroadCount >= 1) add(AchievementType.FIRST_RAILROAD to cash)
            if (railroadCount >= 2) add(AchievementType.TWO_RAILROADS to cash)
            if (railroadCount >= 3) add(AchievementType.THREE_RAILROADS to cash)
            if (railroadCount >= 4) add(AchievementType.ALL_RAILROADS to cash)
            if (utilityCount >= 1) add(AchievementType.FIRST_UTILITY to cash)
            if (utilityCount >= 2) add(AchievementType.BOTH_UTILITIES to cash)
            if (ownedTiles.any { it.name.equals("Anaco", ignoreCase = true) }) {
                add(AchievementType.OWN_ANACO to cash)
            }
            if (ownedTiles.any { it.name.equals("Caracas", ignoreCase = true) } &&
                ownedTiles.any { it.name.equals("Valencia", ignoreCase = true) }
            ) {
                add(AchievementType.OWN_CARACAS_AND_VALENCIA to netWorth)
            }

            // Monopolios & Construcción
            if (monopolyCount >= 1) add(AchievementType.FIRST_MONOPOLY to netWorth)
            if (monopolyCount >= 2) add(AchievementType.TWO_MONOPOLIES to netWorth)
            if (monopolyCount >= 3) add(AchievementType.THREE_MONOPOLIES to netWorth)
            if (monopolyCount >= 4) add(AchievementType.FOUR_MONOPOLIES to netWorth)
            if (totalHouses >= 1 || totalHotels >= 1) add(AchievementType.FIRST_HOUSE to netWorth)
            if (totalHouses >= 3) add(AchievementType.HOUSES_3 to netWorth)
            if (totalHouses >= 5) add(AchievementType.HOUSES_5 to netWorth)
            if (totalHouses >= 8) add(AchievementType.HOUSES_8 to netWorth)
            if (totalHouses >= 12) add(AchievementType.HOUSES_12 to netWorth)
            if (totalHouses >= 16) add(AchievementType.HOUSES_16 to netWorth)
            if (totalHouses >= 20) add(AchievementType.HOUSES_20 to netWorth)
            if (totalHotels >= 1) add(AchievementType.FIRST_HOTEL to netWorth)
            if (totalHotels >= 2) add(AchievementType.HOTELS_2 to netWorth)
            if (totalHotels >= 3) add(AchievementType.HOTELS_3 to netWorth)
            if (totalHotels >= 5) add(AchievementType.HOTELS_5 to netWorth)
            if (ownedTiles.any { it.houses >= 5 && (it.name.equals("Caracas", true) || it.name.equals("Valencia", true)) }) {
                add(AchievementType.HOTEL_ON_CAPITAL to netWorth)
            }

            // Riqueza & Efectivo
            if (cash >= 1800) add(AchievementType.CASH_1800 to cash)
            if (cash >= 2500) add(AchievementType.CASH_2500 to cash)
            if (peakValue >= 3000) add(AchievementType.WEALTH_MAGNATE to peakValue)
            if (cash >= 3500) add(AchievementType.CASH_3500 to cash)
            if (cash >= 5000) add(AchievementType.CASH_5000 to cash)
            if (cash >= 7500) add(AchievementType.CASH_7500 to cash)
            if (cash >= 10000) add(AchievementType.CASH_10000 to cash)
            if (cash >= 15000) add(AchievementType.CASH_15000 to cash)
            if (netWorth >= 2500) add(AchievementType.NET_WORTH_2500 to netWorth)
            if (netWorth >= 5000) add(AchievementType.NET_WORTH_5000 to netWorth)
            if (netWorth >= 7500) add(AchievementType.NET_WORTH_7500 to netWorth)
            if (netWorth >= 10000) add(AchievementType.NET_WORTH_10000 to netWorth)
            if (netWorth >= 15000) add(AchievementType.NET_WORTH_15000 to netWorth)
            if (netWorth >= 20000) add(AchievementType.NET_WORTH_20000 to netWorth)
            if (lowestCash < 100 && cash >= 1000) add(AchievementType.PHOENIX_RECOVERY to cash)

            // Vueltas & Modo Ilimitado
            if (primary.lapsCompleted >= 1) add(AchievementType.LAP_1 to cash)
            if (primary.lapsCompleted >= 2) add(AchievementType.LAP_2 to cash)
            if (primary.lapsCompleted >= 3) add(AchievementType.LAP_3 to cash)
            if (primary.lapsCompleted >= 5) add(AchievementType.LAP_5 to cash)
            if (state.settings.limitMode == GameLimitMode.UNLIMITED && primary.lapsCompleted >= 6) {
                add(AchievementType.LAP_6_INFLATION to cash)
            }
            if (primary.lapsCompleted >= 8) add(AchievementType.LAP_8 to cash)
            if (primary.lapsCompleted >= 10) add(AchievementType.LAP_10 to cash)
            if (primary.lapsCompleted >= 15) add(AchievementType.LAP_15 to cash)
            if (state.settings.limitMode == GameLimitMode.UNLIMITED && state.turnCount >= 30) {
                add(AchievementType.INFINITE_SURVIVOR to netWorth)
            }
            if (state.settings.limitMode == GameLimitMode.UNLIMITED && netWorth >= 6000) {
                add(AchievementType.INFINITE_TYCOON to netWorth)
            }

            // Mapas & Modos de Juego
            when (state.settings.boardTheme) {
                BoardTheme.CLASSIC_40 -> add(AchievementType.PLAY_CLASSIC_40 to cash)
                BoardTheme.CARIBE_60,
                BoardTheme.VENEZUELA_80,
                BoardTheme.ANDES_LLANOS_100 -> add(AchievementType.PLAY_VENEZUELA_80 to cash)
                BoardTheme.PETROLERO_120,
                BoardTheme.MEGA_150 -> add(AchievementType.PLAY_MEGA_150 to cash)
            }
            if (state.players.size == 1) add(AchievementType.SOLO_ADVENTURE to cash)
            if (state.players.size >= 6) add(AchievementType.CROWDED_TABLE_6 to cash)
            if (state.players.size >= 8) add(AchievementType.MEGA_TABLE_8 to cash)
            if (state.players.size >= 12) add(AchievementType.GRAND_TABLE_12 to cash)

            // Victorias
            if (isWinner) {
                add(AchievementType.FIRST_WIN to netWorth)
                if (cash >= maxCashThreshold) {
                    add(AchievementType.MAX_CASH_VICTORY to cash)
                }
                when (state.settings.limitMode) {
                    GameLimitMode.FAST -> add(AchievementType.WIN_FAST_3000 to cash)
                    GameLimitMode.MEDIUM -> add(AchievementType.WIN_MEDIUM_5000 to cash)
                    GameLimitMode.HIGH -> add(AchievementType.WIN_HIGH_10000 to cash)
                    GameLimitMode.UNLIMITED -> Unit
                }
                if (state.settings.boardTheme == BoardTheme.VENEZUELA_80) {
                    add(AchievementType.WIN_VENEZUELA_80 to netWorth)
                }
                if (state.settings.boardTheme == BoardTheme.MEGA_150) {
                    add(AchievementType.WIN_MEGA_150 to netWorth)
                }
            }

            // Táctica, Dados, El Helicoide & Finanzas
            if (doublesCount >= 1) add(AchievementType.FIRST_DOUBLES to cash)
            if (doublesCount >= 5) add(AchievementType.DOUBLES_5 to cash)
            if (helicoideCount >= 1 || primary.inJail) add(AchievementType.EL_HELICOIDE_VISITOR to cash)
            if (bailCount >= 1) add(AchievementType.EL_HELICOIDE_BAIL to cash)
            if (cardExitCount >= 1) add(AchievementType.EL_HELICOIDE_CARD_EXIT to cash)
            if (doublesExitCount >= 1) add(AchievementType.EL_HELICOIDE_DOUBLES_EXIT to cash)
            if (taxesPaid >= 1) add(AchievementType.ALCABALA_PAYER to taxesPaid)
            if (taxesPaid >= 500) add(AchievementType.ALCABALA_500 to taxesPaid)
            if (parkingCollected >= 1) add(AchievementType.PARKING_JACKPOT to parkingCollected)
            if (auctionsWon >= 1) add(AchievementType.FIRST_AUCTION_WIN to cash)
            if (auctionsWon >= 3) add(AchievementType.AUCTION_3_WINS to cash)
            if (tradesDone >= 1) add(AchievementType.FIRST_TRADE to netWorth)
            if (tradesDone >= 3) add(AchievementType.TRADES_3 to netWorth)
            if (mortgagedCount >= 1) add(AchievementType.FIRST_MORTGAGE to cash)
            if (unmortgagedCount >= 1) add(AchievementType.FIRST_UNMORTGAGE to cash)
            if (bankruptciesCaused >= 1) add(AchievementType.CAUSE_BANKRUPTCY to netWorth)

            // Trayectoria, Renta & Carrera
            if (rentCollected >= 100) add(AchievementType.RENT_COLLECT_100 to rentCollected)
            if (rentCollected >= 500) add(AchievementType.RENT_COLLECT_500 to rentCollected)
            if (rentCollected >= 1500) add(AchievementType.RENT_COLLECT_1500 to rentCollected)
            if (rentCollected >= 3000) add(AchievementType.RENT_COLLECT_3000 to rentCollected)
            if (cardsDrawn >= 5) add(AchievementType.CARDS_DRAWN_5 to cash)
            if (state.turnCount >= 20) add(AchievementType.TURN_20 to netWorth)
            if (state.turnCount >= 50) add(AchievementType.TURN_50 to netWorth)
            if (profile.gamesWon + (if (isWinner) 1 else 0) >= 3) add(AchievementType.CAREER_WINS_3 to netWorth)
            if (profile.gamesWon + (if (isWinner) 1 else 0) >= 5) add(AchievementType.CAREER_WINS_5 to netWorth)
            if (profile.totalPropertiesAccumulated + ownedCount >= 25) add(AchievementType.CAREER_PROPS_25 to netWorth)
        }

        var localChanged = false
        for ((type, recordValue) in earnedMilestones) {
            if (unlockedAchievementsCache.containsKey(type)) continue

            unlockedAchievementsCache[type] = PlayerAchievementItem(
                type = type,
                unlocked = true,
                rewardCashRecord = recordValue,
                unlockedAtMillis = System.currentTimeMillis()
            )
            localChanged = true
            _latestUnlockedAchievement.value = type
            _hasUnseenAchievements.value = true

            val repo = onlineRepository
            if (repo != null && !currentUserId.isNullOrBlank()) {
                viewModelScope.launch {
                    repo.unlockAchievement(type, recordValue)
                        .onFailure { err ->
                            _onlineError.value = err.localizedMessage ?: "No se pudo guardar el logro en Firestore."
                        }
                }
            }
        }
        if (localChanged) {
            publishAchievementsList()
        }
    }

    private fun syncWealthMetrics(state: GameState) {
        if (state.players.isEmpty()) {
            _playerWealthBreakdowns.value = emptyList()
            return
        }
        val breakdowns = state.players.map { MonopolyEngine.calculateWealthBreakdown(state, it) }
        _playerWealthBreakdowns.value = breakdowns

        val wealthMap = breakdowns.associate { it.playerId to it.totalWealth }
        val currentHistory = _wealthHistory.value
        val last = currentHistory.lastOrNull()
        if (last == null || last.wealthByPlayerId != wealthMap || last.turnNumber != state.turnCount) {
            val nextSnapshot = WealthSnapshot(
                stepIndex = (last?.stepIndex ?: -1) + 1,
                turnNumber = state.turnCount,
                wealthByPlayerId = wealthMap
            )
            _wealthHistory.value = (currentHistory + nextSnapshot).takeLast(60)
        }
    }

    private fun refreshTurnTimerForState(state: GameState) {
        val activeActor = resolveTurnTimerActor(state)
        if (!_isTurnTimerEnabled.value ||
            state.players.isEmpty() ||
            state.turnPhase == TurnPhase.GAME_OVER ||
            activeActor == null ||
            activeActor.isBot ||
            activeActor.isEliminated
        ) {
            lastTimerTurnKey = null
            stopTurnTimer()
        } else {
            val turnKey = buildTimerTurnKey(state)
            if (turnKey != lastTimerTurnKey || !_isTurnTimerRunning.value) {
                startTurnTimer(durationSeconds = _turnTimeLimitSeconds.value, tickIntervalMs = activeTickIntervalMs)
            }
        }
    }

    private fun syncDecks(state: GameState) {
        val chanceCards = BoardData.chanceCardsFor(state.settings.boardTheme)
        val chestCards = BoardData.communityChestCardsFor(state.settings.boardTheme)
        val chanceOrder = state.chanceDeckOrder.ifEmpty { chanceCards.indices.toList() }
        val chestOrder = state.chestDeckOrder.ifEmpty { chestCards.indices.toList() }
        _chanceDeck.value = chanceOrder.mapNotNull { chanceCards.getOrNull(it) }
        _communityChestDeck.value = chestOrder.mapNotNull { chestCards.getOrNull(it) }
    }

    private fun isBotTurn(state: GameState): Boolean {
        if (state.turnPhase == TurnPhase.GAME_OVER || state.players.isEmpty()) return false
        return if (state.turnPhase == TurnPhase.AUCTION) {
            val bidderId = state.auction?.currentBidderId
            state.players.firstOrNull { it.id == bidderId }?.isBot == true
        } else {
            state.currentPlayer?.isBot == true
        }
    }

    private fun triggerBotIfNeeded() {
        if (isOnlineMatch && !isOnlineHost()) return
        botJob?.cancel()
        botJob = viewModelScope.launch {
            while (isActive) {
                if (isOnlineMatch && (!isOnlineHost() || _activeOnlineMatch.value?.status != "ACTIVE")) break
                val state = _gameState.value
                if (!isBotTurn(state)) break
                delay(if (_isPowerSavingMode.value) 250L else 650L)
                if (!isActive) break
                if (isOnlineMatch && (!isOnlineHost() || _activeOnlineMatch.value?.status != "ACTIVE")) break
                val latestBeforeStep = _gameState.value
                if (!isBotTurn(latestBeforeStep)) break
                if (latestBeforeStep.turnPhase == TurnPhase.WAITING_FOR_ROLL && latestBeforeStep.currentPlayer?.isBot == true) {
                    try {
                        _isDiceRolling.value = true
                        audioManager.play(SoundEffect.DICE_ROLL)
                        delay(if (_isPowerSavingMode.value) 200L else 900L)
                    } finally {
                        _isDiceRolling.value = false
                    }
                }
                val currentSnapshot = _gameState.value
                if (!isBotTurn(currentSnapshot)) break
                val updated = MonopolyEngine.performBotStep(currentSnapshot)
                if (updated == currentSnapshot) break
                val positionChanged = currentSnapshot.players.zip(updated.players).any { (a, b) ->
                    a.boardPosition != b.boardPosition
                }
                updateState(updated)
                playTransitionSound(currentSnapshot, updated)
                if (positionChanged) {
                    delay(if (_isPowerSavingMode.value) 160L else 680L)
                }
            }
        }
    }

    private fun playTransitionSound(previous: GameState, updated: GameState) {
        when {
            updated.turnPhase == TurnPhase.GAME_OVER && previous.turnPhase != TurnPhase.GAME_OVER ->
                audioManager.play(SoundEffect.VICTORY)
            updated.players.count { it.isBankrupt } > previous.players.count { it.isBankrupt } ->
                audioManager.play(SoundEffect.BANKRUPTCY)
            updated.tiles.count { it.ownerId != null } > previous.tiles.count { it.ownerId != null } ->
                audioManager.play(SoundEffect.BUY_PROPERTY)
            updated.tiles.sumOf { it.houses } > previous.tiles.sumOf { it.houses } ->
                audioManager.play(SoundEffect.BUILD_UPGRADE)
            updated.turnPhase == TurnPhase.CARD_DRAWN && previous.turnPhase != TurnPhase.CARD_DRAWN ->
                audioManager.play(SoundEffect.CARD_DRAW)
            updated.logs.firstOrNull()?.message?.contains("alquiler", ignoreCase = true) == true &&
                updated.logs.firstOrNull()?.id != previous.logs.firstOrNull()?.id ->
                audioManager.play(SoundEffect.RENT_PAYMENT)
        }
    }

    override fun onCleared() {
        super.onCleared()
        onlineMatchJob?.cancel()
        chatJob?.cancel()
        profileSyncJob?.cancel()
        achievementsJob?.cancel()
        botJob?.cancel()
        stopTurnTimer()
        audioManager.releaseAll()
    }

    companion object {
        const val DEFAULT_TURN_TIME_LIMIT_SECONDS = 30
        const val POWER_SAVING_ANIMATION_FREQUENCY = 0.25f
        const val POWER_SAVING_BRIGHTNESS_LEVEL = 0.68f
    }
}
