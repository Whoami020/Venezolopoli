package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.BatterySaver
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.MonopolyEngine
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.GameViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    viewModel: GameViewModel,
    onExitToHome: () -> Unit
) {
    val state by viewModel.gameState.collectAsState()
    val actionHistory by viewModel.actionHistory.collectAsState()
    val isAudioMuted by viewModel.isAudioMuted.collectAsState()
    val isPowerSavingMode by viewModel.isPowerSavingMode.collectAsState()
    val interfaceBrightnessLevel by viewModel.interfaceBrightnessLevel.collectAsState()
    val wealthBreakdowns by viewModel.playerWealthBreakdowns.collectAsState()
    val wealthHistory by viewModel.wealthHistory.collectAsState()
    val remainingTurnSeconds by viewModel.remainingTurnSeconds.collectAsState()
    val isTurnTimerEnabled by viewModel.isTurnTimerEnabled.collectAsState()
    val isDiceRolling by viewModel.isDiceRolling.collectAsState()
    val selectedTileIndex by viewModel.selectedTileIndex.collectAsState()
    val activeOnlineMatchId by viewModel.activeOnlineMatchId.collectAsState()
    val activeOnlineMatch by viewModel.activeOnlineMatch.collectAsState()
    val onlineError by viewModel.onlineError.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()
    val unreadChatCount by viewModel.unreadChatCount.collectAsState()
    val isSendingChat by viewModel.isSendingChat.collectAsState()
    val achievementsState by viewModel.achievementsState.collectAsState()
    val latestUnlockedAchievement by viewModel.latestUnlockedAchievement.collectAsState()
    val hasUnseenAchievements by viewModel.hasUnseenAchievements.collectAsState()
    val turnTimeLimitSeconds by viewModel.turnTimeLimitSeconds.collectAsState()
    val isTurnTimerRunning by viewModel.isTurnTimerRunning.collectAsState()

    val dimmedAlpha by animateFloatAsState(
        targetValue = interfaceBrightnessLevel.coerceIn(0.4f, 1.0f),
        animationSpec = if (isPowerSavingMode) snap() else tween(durationMillis = 250),
        label = "ui_brightness"
    )

    var showPropertiesSheet by remember { mutableStateOf(false) }
    var showLogSheet by remember { mutableStateOf(false) }
    var showWealthSheet by remember { mutableStateOf(false) }
    var showChatSheet by remember { mutableStateOf(false) }
    var showAchievementsPanel by remember { mutableStateOf(false) }
    var showInventoryDialog by remember { mutableStateOf(false) }
    var showHostManageDialog by remember { mutableStateOf(false) }
    var widePanelTab by remember { mutableIntStateOf(0) }
    var showTradeDialog by remember { mutableStateOf(false) }
    var showExitConfirm by remember { mutableStateOf(false) }
    var isTokenAnimating by remember { mutableStateOf(false) }
    val shouldDeferLandingDialogs = isTokenAnimating && !isPowerSavingMode
    val haptic = LocalHapticFeedback.current

    var prevObservedState by remember(state.matchId) { mutableStateOf<GameState?>(null) }
    var pendingLandingBanner by remember(state.matchId) { mutableStateOf<Pair<Player, BoardTile>?>(null) }
    var visibleLandingBanner by remember(state.matchId) { mutableStateOf<Pair<Player, BoardTile>?>(null) }

    val isOnline = activeOnlineMatchId != null
    val isHost = isOnline && viewModel.isOnlineHost(activeOnlineMatch)
    val currentPlayer = state.currentPlayer
    val isHumanTurn = viewModel.isLocalPlayerTurn(state)
    val localPlayer = remember(state.players, isOnline, viewModel.signedInUserId, currentPlayer) {
        if (isOnline && !viewModel.signedInUserId.isNullOrBlank()) {
            state.players.firstOrNull { it.userId == viewModel.signedInUserId } ?: currentPlayer
        } else {
            currentPlayer
        }
    }
    val localInventoryCount = localPlayer?.syncedInventoryCards()?.size ?: 0

    LaunchedEffect(state) {
        val prev = prevObservedState
        if (prev != null && prev != state && state.players.isNotEmpty()) {
            val movedPlayer = state.players.firstOrNull { player ->
                val oldPos = prev.players.firstOrNull { it.id == player.id }?.boardPosition
                oldPos != null && oldPos != player.boardPosition && !player.isEliminated
            }
            if (movedPlayer != null) {
                state.tiles.getOrNull(movedPlayer.boardPosition)?.let { landedTile ->
                    pendingLandingBanner = movedPlayer to landedTile
                }
            }
            val boughtProperty = state.tiles.count { it.ownerId != null } > prev.tiles.count { it.ownerId != null }
            val sentToJail = state.players.any { p ->
                p.inJail && prev.players.firstOrNull { it.id == p.id }?.inJail == false
            }
            val latestLog = state.logs.firstOrNull()
            val paidRentOrTax = latestLog != null &&
                latestLog.id != prev.logs.firstOrNull()?.id &&
                (latestLog.message.contains("alquiler", ignoreCase = true) ||
                    latestLog.message.contains("alcabala", ignoreCase = true) ||
                    latestLog.message.contains("multa", ignoreCase = true))

            when {
                boughtProperty || sentToJail -> haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                paidRentOrTax -> haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        prevObservedState = state
    }

    LaunchedEffect(pendingLandingBanner, isTokenAnimating, isPowerSavingMode) {
        val pending = pendingLandingBanner
        if (pending != null && (!isTokenAnimating || isPowerSavingMode)) {
            visibleLandingBanner = pending
            pendingLandingBanner = null
            val (_, landedTile) = pending
            val hapticType = if (landedTile.type == TileType.GO_TO_JAIL) {
                HapticFeedbackType.LongPress
            } else {
                HapticFeedbackType.TextHandleMove
            }
            haptic.performHapticFeedback(hapticType)
        }
    }

    LaunchedEffect(visibleLandingBanner) {
        if (visibleLandingBanner != null) {
            kotlinx.coroutines.delay(2400L)
            visibleLandingBanner = null
        }
    }

    LaunchedEffect(showChatSheet, widePanelTab) {
        viewModel.setChatOpen(showChatSheet || widePanelTab == 2)
    }
    LaunchedEffect(showAchievementsPanel, widePanelTab) {
        if (showAchievementsPanel || widePanelTab == 3) {
            viewModel.markAchievementsSeen()
        }
    }
    LaunchedEffect(latestUnlockedAchievement) {
        if (latestUnlockedAchievement != null) {
            kotlinx.coroutines.delay(4500L)
            viewModel.dismissAchievementBanner()
        }
    }
    DisposableEffect(Unit) {
        onDispose { viewModel.setChatOpen(false) }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("game_root_container")
    ) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .alpha(dimmedAlpha),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "Venezolopoli",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "Turno #${state.turnCount} • ${state.settings.boardTheme.displayName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isOnline && activeOnlineMatchId != null) {
                                Text(
                                    text = "• En vivo ($activeOnlineMatchId)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EmeraldFelt,
                                    modifier = Modifier.testTag("online_live_badge")
                                )
                            }
                            if (isTurnTimerEnabled && isTurnTimerRunning && state.turnPhase != TurnPhase.GAME_OVER) {
                                Text(
                                    text = "• ${remainingTurnSeconds}s",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (remainingTurnSeconds <= 10) CrimsonAccent else EmeraldFelt,
                                    modifier = Modifier.testTag("turn_timer_text")
                                )
                            }
                        }
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { showExitConfirm = true },
                        modifier = Modifier.testTag("exit_game_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Salir al menú")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.togglePowerSavingMode() },
                        modifier = Modifier.testTag("toggle_power_saving_button")
                    ) {
                        Icon(
                            imageVector = if (isPowerSavingMode) Icons.Filled.BatterySaver else Icons.Outlined.BatterySaver,
                            contentDescription = if (isPowerSavingMode) {
                                "Desactivar modo ahorro de energía"
                            } else {
                                "Activar modo ahorro de energía"
                            },
                            tint = if (isPowerSavingMode) EmeraldFelt else LocalContentColor.current
                        )
                    }
                    IconButton(
                        onClick = { viewModel.toggleAudioMute() },
                        modifier = Modifier.testTag("toggle_audio_button")
                    ) {
                        Icon(
                            imageVector = if (isAudioMuted) Icons.Filled.VolumeOff else Icons.Filled.VolumeUp,
                            contentDescription = if (isAudioMuted) "Activar efectos de sonido" else "Silenciar efectos de sonido"
                        )
                    }
                    IconButton(
                        onClick = { showWealthSheet = true },
                        modifier = Modifier.testTag("open_wealth_dashboard_button")
                    ) {
                        Icon(Icons.Filled.BarChart, contentDescription = "Gráficos de riqueza")
                    }
                    IconButton(
                        onClick = { showLogSheet = true },
                        modifier = Modifier.testTag("open_logs_button")
                    ) {
                        Icon(Icons.Filled.History, contentDescription = "Historial de partida")
                    }
                    if (isOnline) {
                        IconButton(
                            onClick = { showChatSheet = true },
                            modifier = Modifier.testTag("open_chat_button")
                        ) {
                            BadgedBox(
                                badge = {
                                    if (unreadChatCount > 0) {
                                        Badge {
                                            Text(
                                                text = if (unreadChatCount > 9) "9+" else "$unreadChatCount",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            ) {
                                Icon(Icons.Filled.Chat, contentDescription = "Chat de la sala")
                            }
                        }
                    }
                    IconButton(
                        onClick = { showInventoryDialog = true },
                        modifier = Modifier.testTag("open_inventory_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (localInventoryCount > 0) {
                                    Badge(
                                        containerColor = EmeraldFelt,
                                        contentColor = Color.White
                                    ) {
                                        Text("$localInventoryCount", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.Backpack, contentDescription = "Inventario de cartas")
                        }
                    }
                    if (isHost && state.turnPhase != TurnPhase.GAME_OVER) {
                        IconButton(
                            onClick = { showHostManageDialog = true },
                            modifier = Modifier.testTag("host_manage_players_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ManageAccounts,
                                contentDescription = "Gestionar o expulsar jugadores"
                            )
                        }
                    }
                    IconButton(
                        onClick = { showPropertiesSheet = true },
                        modifier = Modifier.testTag("open_properties_button")
                    ) {
                        Icon(Icons.Filled.HomeWork, contentDescription = "Mis propiedades")
                    }
                    IconButton(
                        onClick = {
                            viewModel.markAchievementsSeen()
                            viewModel.dismissAchievementBanner()
                            showAchievementsPanel = true
                        },
                        modifier = Modifier.testTag("open_achievements_button")
                    ) {
                        val unlockedCount = (achievementsState as? UiState.Success)?.data?.count { it.unlocked } ?: 0
                        BadgedBox(
                            badge = {
                                if (hasUnseenAchievements || unlockedCount > 0) {
                                    Badge(
                                        containerColor = if (hasUnseenAchievements) CrimsonAccent else PrestigeGold,
                                        contentColor = if (hasUnseenAchievements) Color.White else InkCharcoal
                                    ) {
                                        Text(
                                            text = "$unlockedCount",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            }
                        ) {
                            Icon(Icons.Filled.EmojiEvents, contentDescription = "Panel de logros")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            val isWide = maxWidth > maxHeight && maxWidth >= 600.dp

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonopolyBoard(
                        gameState = state,
                        isDiceRolling = isDiceRolling,
                        powerSavingMode = isPowerSavingMode,
                        onTokenAnimatingChanged = { isTokenAnimating = it },
                        onTileClick = { viewModel.selectTile(it) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        PlayerHudStrip(
                            players = state.players,
                            currentPlayerIndex = state.currentPlayerIndex,
                            gameState = state,
                            wealthBreakdowns = wealthBreakdowns,
                            remainingSeconds = remainingTurnSeconds,
                            totalSeconds = turnTimeLimitSeconds,
                            isTimerRunning = isTurnTimerRunning && isTurnTimerEnabled,
                            isHost = isHost,
                            onPlayerClick = { clicked ->
                                if (isHost && clicked.userId != viewModel.signedInUserId && !clicked.isEliminated) {
                                    showHostManageDialog = true
                                }
                            }
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .padding(vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = widePanelTab == 0,
                                    onClick = { widePanelTab = 0 },
                                    label = { Text("Historial", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f).testTag("wide_tab_logs")
                                )
                                FilterChip(
                                    selected = widePanelTab == 1,
                                    onClick = { widePanelTab = 1 },
                                    label = { Text("Riqueza", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f).testTag("wide_tab_wealth")
                                )
                                FilterChip(
                                    selected = widePanelTab == 3,
                                    onClick = { widePanelTab = 3 },
                                    label = { Text("Logros", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    modifier = Modifier.weight(1f).testTag("wide_tab_achievements")
                                )
                                if (isOnline) {
                                    FilterChip(
                                        selected = widePanelTab == 2,
                                        onClick = { widePanelTab = 2 },
                                        label = {
                                            Text(
                                                if (unreadChatCount > 0) "Chat ($unreadChatCount)" else "Chat",
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        modifier = Modifier.weight(1f).testTag("wide_tab_chat")
                                    )
                                }
                            }
                            when {
                                widePanelTab == 3 -> {
                                    AchievementsPanelContent(
                                        achievementsState = achievementsState,
                                        maxListHeight = 240.dp
                                    )
                                }
                                widePanelTab == 2 && isOnline -> {
                                    OnlineChatPanel(
                                        roomCode = activeOnlineMatchId.orEmpty(),
                                        currentUserId = viewModel.signedInUserId.orEmpty(),
                                        messages = chatMessages,
                                        isSending = isSendingChat,
                                        isFinished = state.turnPhase == TurnPhase.GAME_OVER,
                                        onSendMessage = viewModel::sendChatMessage,
                                        listMaxHeight = 200.dp
                                    )
                                }
                                widePanelTab == 1 -> {
                                    WealthComparisonDashboard(
                                        breakdowns = wealthBreakdowns,
                                        wealthHistory = wealthHistory,
                                        powerSavingMode = isPowerSavingMode,
                                        maxContentHeight = 240.dp
                                    )
                                }
                                else -> {
                                    GameEventLogList(
                                        logs = actionHistory,
                                        maxListHeight = 240.dp
                                    )
                                }
                            }
                        }
                        if (isOnline && state.pendingTrade?.fromPlayerId == viewModel.signedInUserId) {
                            PendingSentTradeBanner(
                                offer = state.pendingTrade!!,
                                players = state.players,
                                onCancel = viewModel::cancelPendingTrade
                            )
                        }
                        TurnActionPanel(
                            state = state,
                            isDiceRolling = isDiceRolling,
                            isTokenAnimating = shouldDeferLandingDialogs,
                            isHumanTurn = isHumanTurn,
                            isOnline = isOnline,
                            inventoryCount = localInventoryCount,
                            onRollDice = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.rollDice()
                            },
                            onPayJailFine = viewModel::payJailFine,
                            onUseJailCard = viewModel::useJailFreeCard,
                            onEndTurn = viewModel::endTurnOrRollAgain,
                            onOpenProperties = { showPropertiesSheet = true },
                            onOpenTrade = { showTradeDialog = true },
                            onOpenInventory = { showInventoryDialog = true }
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PlayerHudStrip(
                        players = state.players,
                        currentPlayerIndex = state.currentPlayerIndex,
                        gameState = state,
                        wealthBreakdowns = wealthBreakdowns,
                        remainingSeconds = remainingTurnSeconds,
                        totalSeconds = turnTimeLimitSeconds,
                        isTimerRunning = isTurnTimerRunning && isTurnTimerEnabled,
                        isHost = isHost,
                        onPlayerClick = { clicked ->
                            if (isHost && clicked.userId != viewModel.signedInUserId && !clicked.isEliminated) {
                                showHostManageDialog = true
                            }
                        }
                    )

                    MonopolyBoard(
                        gameState = state,
                        isDiceRolling = isDiceRolling,
                        powerSavingMode = isPowerSavingMode,
                        onTokenAnimatingChanged = { isTokenAnimating = it },
                        onTileClick = { viewModel.selectTile(it) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .padding(vertical = 4.dp)
                    )

                    RecentEventBanner(
                        latestEntry = actionHistory.firstOrNull(),
                        onClick = { showLogSheet = true },
                        modifier = Modifier.padding(bottom = 6.dp)
                    )

                    onlineError?.let { errorMsg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CrimsonAccent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = errorMsg,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = CrimsonAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = viewModel::clearOnlineError) {
                                    Text("OK")
                                }
                            }
                        }
                    }

                    if (isOnline && state.pendingTrade?.fromPlayerId == viewModel.signedInUserId) {
                        PendingSentTradeBanner(
                            offer = state.pendingTrade!!,
                            players = state.players,
                            onCancel = viewModel::cancelPendingTrade,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    TurnActionPanel(
                        state = state,
                        isDiceRolling = isDiceRolling,
                        isTokenAnimating = shouldDeferLandingDialogs,
                        isHumanTurn = isHumanTurn,
                        isOnline = isOnline,
                        inventoryCount = localInventoryCount,
                        onRollDice = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.rollDice()
                        },
                        onPayJailFine = viewModel::payJailFine,
                        onUseJailCard = viewModel::useJailFreeCard,
                        onEndTurn = viewModel::endTurnOrRollAgain,
                        onOpenProperties = { showPropertiesSheet = true },
                        onOpenTrade = { showTradeDialog = true },
                        onOpenInventory = { showInventoryDialog = true }
                    )
                }
            }
        }
    }

        LandingTileToastBanner(
            landing = visibleLandingBanner,
            gameState = state,
            onInspectTile = { tileIdx ->
                visibleLandingBanner = null
                viewModel.selectTile(tileIdx)
            },
            onDismiss = { visibleLandingBanner = null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 62.dp)
        )

        AchievementUnlockBanner(
            achievement = latestUnlockedAchievement,
            onOpenPanel = {
                viewModel.markAchievementsSeen()
                viewModel.dismissAchievementBanner()
                showAchievementsPanel = true
            },
            onDismiss = viewModel::dismissAchievementBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .padding(horizontal = 12.dp, vertical = 56.dp)
        )

        AchievementsSidePanelOverlay(
            visible = showAchievementsPanel,
            achievementsState = achievementsState,
            onDismiss = { showAchievementsPanel = false }
        )
    }

    // Contextual Modals & Dialogs
    selectedTileIndex?.let { idx ->
        state.tiles.getOrNull(idx)?.let { tile ->
            PropertyDetailDialog(
                tile = tile,
                gameState = state,
                onBuildHouse = viewModel::buildHouse,
                onSellHouse = viewModel::sellHouse,
                onMortgage = viewModel::mortgageProperty,
                onUnmortgage = viewModel::unmortgageProperty,
                onDismiss = { viewModel.selectTile(null) }
            )
        }
    }

    if (!shouldDeferLandingDialogs && state.turnPhase == TurnPhase.AWAITING_BUY_DECISION && isHumanTurn && currentPlayer != null) {
        state.currentTile?.let { tile ->
            BuyOrAuctionDialog(
                tile = tile,
                player = currentPlayer,
                onBuy = viewModel::buyProperty,
                onAuction = viewModel::startAuction,
                onSkipAuction = viewModel::skipBuyAndAuction
            )
        }
    }

    if (!shouldDeferLandingDialogs && state.turnPhase == TurnPhase.AUCTION && state.auction != null) {
        val auction = state.auction!!
        val tile = state.tiles[auction.tileIndex]
        AuctionDialog(
            auction = auction,
            tile = tile,
            players = state.players,
            onBid = viewModel::placeAuctionBid,
            onFold = viewModel::foldAuction
        )
    }

    if (!shouldDeferLandingDialogs && state.turnPhase == TurnPhase.CARD_DRAWN && state.pendingCard != null && isHumanTurn) {
        CardDrawnDialog(
            card = state.pendingCard!!,
            onConfirm = viewModel::confirmPendingCard
        )
    }

    if (!shouldDeferLandingDialogs && state.turnPhase == TurnPhase.DEBT_RESOLUTION && isHumanTurn && currentPlayer != null && !showPropertiesSheet && !showInventoryDialog) {
        DebtResolutionDialog(
            player = currentPlayer,
            debtAmount = state.debtAmount,
            onOpenProperties = { showPropertiesSheet = true },
            onOpenInventory = { showInventoryDialog = true },
            onDeclareBankruptcy = viewModel::declareBankruptcy
        )
    }

    if (showInventoryDialog && localPlayer != null) {
        InventoryDialog(
            player = localPlayer,
            gameState = state,
            isLocalTurn = isHumanTurn && localPlayer.id == currentPlayer?.id,
            onUseCard = { cardType ->
                if (viewModel.useInventoryCard(cardType)) {
                    showInventoryDialog = false
                }
            },
            onDismiss = { showInventoryDialog = false }
        )
    }

    if (showHostManageDialog && isHost) {
        HostManagePlayersDialog(
            players = state.players,
            hostUid = viewModel.signedInUserId.orEmpty(),
            onKickPlayer = { targetUid ->
                viewModel.kickActiveMatchPlayer(targetUid)
            },
            onDismiss = { showHostManageDialog = false }
        )
    }

    if (isOnline && localPlayer?.isExpelled == true && state.turnPhase != TurnPhase.GAME_OVER) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Has sido expulsado") },
            text = {
                Text("Fuiste expulsado de la sala por permanecer 2 vueltas inactivo o por decisión del creador de la sala.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.leaveOnlineMatch()
                        onExitToHome()
                    },
                    modifier = Modifier.testTag("expelled_exit_button")
                ) {
                    Text("Salir al Menú")
                }
            }
        )
    }

    state.pendingTrade?.let { offer ->
        val shouldShowIncoming = !isOnline || offer.toPlayerId == viewModel.signedInUserId
        if (shouldShowIncoming) {
            IncomingTradeDialog(
                offer = offer,
                gameState = state,
                onAccept = { viewModel.respondToTrade(true) },
                onReject = { viewModel.respondToTrade(false) }
            )
        }
    }

    if (showTradeDialog && currentPlayer != null && isHumanTurn) {
        TradeProposalDialog(
            gameState = state,
            currentPlayer = currentPlayer,
            onPropose = viewModel::proposeTrade,
            onDismiss = { showTradeDialog = false }
        )
    }

    if (!shouldDeferLandingDialogs && state.turnPhase == TurnPhase.GAME_OVER) {
        GameOverDialog(
            gameState = state,
            onExitToMenu = {
                viewModel.abandonMatch()
                onExitToHome()
            }
        )
    }

    if (showPropertiesSheet && currentPlayer != null) {
        ModalBottomSheet(onDismissRequest = { showPropertiesSheet = false }) {
            PropertyManagerSheet(
                gameState = state,
                player = currentPlayer,
                isHumanTurn = isHumanTurn,
                onSelectTile = {
                    showPropertiesSheet = false
                    viewModel.selectTile(it)
                },
                onBuildHouse = viewModel::buildHouse,
                onSellHouse = viewModel::sellHouse,
                onMortgage = viewModel::mortgageProperty,
                onUnmortgage = viewModel::unmortgageProperty
            )
        }
    }

    if (showLogSheet) {
        ModalBottomSheet(onDismissRequest = { showLogSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                GameEventLogList(
                    logs = actionHistory,
                    title = "Historial de la Partida",
                    maxListHeight = 380.dp
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showWealthSheet) {
        ModalBottomSheet(onDismissRequest = { showWealthSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                WealthComparisonDashboard(
                    breakdowns = wealthBreakdowns,
                    wealthHistory = wealthHistory,
                    powerSavingMode = isPowerSavingMode,
                    maxContentHeight = 420.dp
                )
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showChatSheet && isOnline && activeOnlineMatchId != null) {
        ModalBottomSheet(onDismissRequest = { showChatSheet = false }) {
            OnlineChatPanel(
                roomCode = activeOnlineMatchId.orEmpty(),
                currentUserId = viewModel.signedInUserId.orEmpty(),
                messages = chatMessages,
                isSending = isSendingChat,
                isFinished = state.turnPhase == TurnPhase.GAME_OVER,
                onSendMessage = viewModel::sendChatMessage,
                listMaxHeight = 360.dp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showExitConfirm) {
        AlertDialog(
            onDismissRequest = { showExitConfirm = false },
            title = { Text(if (isOnline) "¿Salir de la sala?" else "¿Salir de la partida?") },
            text = {
                Text(
                    if (isOnline) {
                        "La partida online sigue sincronizada en la nube. Podrás volver a entrar desde tus salas cuando quieras."
                    } else {
                        "Tu partida se guarda automáticamente para reanudarla luego, o puedes finalizarla ahora por patrimonio neto."
                    }
                )
            },
            confirmButton = {
                Button(onClick = {
                    showExitConfirm = false
                    if (isOnline) {
                        viewModel.leaveOnlineMatch()
                    }
                    onExitToHome()
                }) {
                    Text(if (isOnline) "Salir al Menú" else "Guardar y Salir")
                }
            },
            dismissButton = {
                if (isOnline) {
                    TextButton(onClick = { showExitConfirm = false }) {
                        Text("Seguir jugando")
                    }
                } else {
                    TextButton(onClick = {
                        showExitConfirm = false
                        viewModel.endMatchEarlyByNetWorth()
                    }) {
                        Text("Finalizar Partida")
                    }
                }
            }
        )
    }
}

@Composable
private fun PlayerHudStrip(
    players: List<Player>,
    currentPlayerIndex: Int,
    gameState: GameState,
    wealthBreakdowns: List<PlayerWealthBreakdown>,
    remainingSeconds: Int,
    totalSeconds: Int,
    isTimerRunning: Boolean,
    isHost: Boolean,
    onPlayerClick: (Player) -> Unit
) {
    val maxTableWealth = remember(wealthBreakdowns) {
        (wealthBreakdowns.maxOfOrNull { it.totalWealth } ?: 1).coerceAtLeast(1)
    }
    if (players.size <= 4) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            players.forEachIndexed { idx, p ->
                val isCurrentActive = idx == currentPlayerIndex && !p.isEliminated && gameState.turnPhase != TurnPhase.GAME_OVER
                PlayerHudCard(
                    player = p,
                    isActive = isCurrentActive,
                    gameState = gameState,
                    wealth = wealthBreakdowns.firstOrNull { it.playerId == p.id }?.totalWealth ?: p.cash,
                    maxTableWealth = maxTableWealth,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    showCountdown = isCurrentActive && isTimerRunning && !p.isBot,
                    clickableForHost = isHost && !p.isEliminated,
                    onClick = { onPlayerClick(p) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    } else {
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            itemsIndexed(players, key = { _, p -> p.id }) { idx, p ->
                val isCurrentActive = idx == currentPlayerIndex && !p.isEliminated && gameState.turnPhase != TurnPhase.GAME_OVER
                PlayerHudCard(
                    player = p,
                    isActive = isCurrentActive,
                    gameState = gameState,
                    wealth = wealthBreakdowns.firstOrNull { it.playerId == p.id }?.totalWealth ?: p.cash,
                    maxTableWealth = maxTableWealth,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    showCountdown = isCurrentActive && isTimerRunning && !p.isBot,
                    clickableForHost = isHost && !p.isEliminated,
                    onClick = { onPlayerClick(p) },
                    modifier = Modifier.width(130.dp)
                )
            }
        }
    }
}

@Composable
private fun PlayerHudCard(
    player: Player,
    isActive: Boolean,
    gameState: GameState,
    wealth: Int,
    maxTableWealth: Int,
    remainingSeconds: Int,
    totalSeconds: Int,
    showCountdown: Boolean,
    clickableForHost: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ownedCount = gameState.tiles.count { it.ownerId == player.id }
    val rentBonus = MonopolyEngine.calculateIndividualRentBonus(
        gameState.settings,
        player.lapsCompleted
    )
    val timerFraction = if (totalSeconds > 0) (remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f) else 0f
    val timerColor = when {
        remainingSeconds <= 10 -> CrimsonAccent
        remainingSeconds <= 18 -> PrestigeGold
        else -> EmeraldFelt
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = when {
            player.isEliminated -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            isActive -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        border = BorderStroke(
            width = if (isActive) 2.dp else 1.dp,
            color = if (isActive) player.color else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
        ),
        modifier = if (clickableForHost) modifier.clickable(onClick = onClick) else modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(player.color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        player.token.toIcon(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (showCountdown) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = timerColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${remainingSeconds}s",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = timerColor,
                            modifier = Modifier
                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                .testTag("hud_timer_${player.userId}")
                        )
                    }
                } else if (player.inJail) {
                    Icon(Icons.Filled.Lock, contentDescription = "En El Helicoide", tint = CrimsonAccent, modifier = Modifier.size(12.dp))
                }
            }
            Text(
                text = when {
                    player.isExpelled -> "Expulsado"
                    player.isBankrupt -> "Quiebra"
                    else -> formatArepas(player.cash)
                },
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (player.isEliminated) CrimsonAccent else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val lapLabel = if (rentBonus > 0) "V${player.lapsCompleted} +${rentBonus}" else "V${player.lapsCompleted}"
            Text(
                text = "$ownedCount prop • $lapLabel • ${formatArepasCompact(wealth)}",
                style = MaterialTheme.typography.labelSmall,
                color = if (rentBonus > 0) EmeraldFelt else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val cardsCount = player.syncedInventoryCards().size
            if (!player.isEliminated && (player.inactiveTurns > 0 || cardsCount > 0 || player.hasTaxShield || player.hasRentShield)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (player.inactiveTurns > 0) {
                        Text(
                            text = "Inactivo ${player.inactiveTurns}/2",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CrimsonAccent,
                            modifier = Modifier.testTag("player_inactivity_badge_${player.userId}")
                        )
                    }
                    if (cardsCount > 0) {
                        Text(
                            text = "🎴$cardsCount",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldFelt
                        )
                    }
                    if (player.hasTaxShield) {
                        Text("🛡️Alc", style = MaterialTheme.typography.labelSmall, color = EmeraldFelt)
                    }
                    if (player.hasRentShield) {
                        Text("🛡️-50%", style = MaterialTheme.typography.labelSmall, color = EmeraldFelt)
                    }
                }
            }
            if (showCountdown) {
                LinearProgressIndicator(
                    progress = { timerFraction },
                    color = timerColor,
                    trackColor = timerColor.copy(alpha = 0.2f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .padding(top = 1.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .testTag("active_player_timer_bar")
                )
            } else {
                PlayerWealthShareBar(
                    playerWealth = wealth,
                    maxTableWealth = maxTableWealth,
                    accentColor = player.color,
                    isBankrupt = player.isEliminated,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun PendingSentTradeBanner(
    offer: TradeOffer,
    players: List<Player>,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetName = players.firstOrNull { it.id == offer.toPlayerId }?.name ?: "jugador"
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PrestigeGoldLight.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, PrestigeGold),
        modifier = modifier.fillMaxWidth().testTag("pending_trade_sent_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Filled.SwapHoriz, contentDescription = null, tint = EmeraldFelt)
            Text(
                text = "Esperando respuesta de $targetName al intercambio...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onCancel, modifier = Modifier.testTag("cancel_sent_trade_button")) {
                Text("Cancelar")
            }
        }
    }
}

@Composable
private fun TurnActionPanel(
    state: GameState,
    isDiceRolling: Boolean,
    isTokenAnimating: Boolean = false,
    isHumanTurn: Boolean,
    isOnline: Boolean = false,
    inventoryCount: Int = 0,
    onRollDice: () -> Unit,
    onPayJailFine: () -> Unit,
    onUseJailCard: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenProperties: () -> Unit,
    onOpenTrade: () -> Unit,
    onOpenInventory: () -> Unit = {}
) {
    val player = state.currentPlayer
    val isBusy = isDiceRolling || isTokenAnimating
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (isTokenAnimating && player != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                        .testTag("token_moving_banner"),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Moviendo ficha de ${player.name}...",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else if (!isHumanTurn && player != null && state.turnPhase != TurnPhase.GAME_OVER) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        if (isOnline) {
                            "Esperando turno de ${player.name} (En vivo)..."
                        } else {
                            "${player.name} está jugando su turno..."
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            } else if (player != null) {
                when (state.turnPhase) {
                    TurnPhase.WAITING_FOR_ROLL -> {
                        if (player.inJail) {
                            Text(
                                "${player.name} está en El Helicoide (Intento ${player.jailTurns + 1}/3)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonAccent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onRollDice,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("roll_dice_button")
                                ) {
                                    Text("Intentar Dobles")
                                }
                                OutlinedButton(
                                    onClick = onPayJailFine,
                                    enabled = !isBusy && player.cash >= 50,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("pay_jail_fine_button")
                                ) {
                                    Text("Pagar ${formatArepas(50)}", maxLines = 1)
                                }
                            }
                            if (player.jailFreeCards > 0) {
                                OutlinedButton(
                                    onClick = onUseJailCard,
                                    enabled = !isBusy,
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("use_jail_card_button")
                                ) {
                                    Text("Usar Carta 'Sal de El Helicoide Gratis'")
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = onRollDice,
                                    enabled = !isBusy,
                                    modifier = Modifier.weight(1f).height(50.dp).testTag("roll_dice_button")
                                ) {
                                    Icon(Icons.Filled.Casino, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isDiceRolling) "Lanzando dados..." else "Tirar Dados (${player.name})")
                                }
                                if (inventoryCount > 0) {
                                    FilledTonalButton(
                                        onClick = onOpenInventory,
                                        enabled = !isBusy,
                                        modifier = Modifier.height(50.dp).testTag("panel_open_inventory_button")
                                    ) {
                                        Icon(Icons.Filled.Backpack, contentDescription = "Inventario")
                                        Spacer(Modifier.width(4.dp))
                                        Text("$inventoryCount")
                                    }
                                }
                            }
                        }
                    }
                    TurnPhase.TURN_END -> {
                        val hasOpponents = state.players.count { !it.isEliminated } >= 2
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenProperties,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).height(48.dp).testTag("manage_properties_button")
                            ) {
                                Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Construir", maxLines = 1)
                            }
                            if (hasOpponents) {
                                OutlinedButton(
                                    onClick = onOpenTrade,
                                    enabled = !isBusy && state.pendingTrade == null,
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("open_trade_button")
                                ) {
                                    Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Cambiar", maxLines = 1)
                                }
                            }
                            if (inventoryCount > 0) {
                                FilledTonalIconButton(
                                    onClick = onOpenInventory,
                                    enabled = !isBusy,
                                    modifier = Modifier.size(48.dp).testTag("panel_open_inventory_button")
                                ) {
                                    Icon(Icons.Filled.Backpack, contentDescription = "Inventario ($inventoryCount)")
                                }
                            }
                            Button(
                                onClick = onEndTurn,
                                enabled = !isBusy,
                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("end_turn_button")
                            ) {
                                Text(
                                    if (state.rolledDoublesThisTurn && !player.inJail) "¡Dobles! Tirar" else "Fin Turno",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    else -> {
                        Text(
                            "Resolviendo acción del turno...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyManagerSheet(
    gameState: GameState,
    player: Player,
    isHumanTurn: Boolean,
    onSelectTile: (Int) -> Unit,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit
) {
    val owned = gameState.tiles.filter { it.ownerId == player.id }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Propiedades de ${player.name}",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily)
            )
            Text(
                formatArepas(player.cash),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = EmeraldFelt
            )
        }
        Spacer(Modifier.height(10.dp))

        if (owned.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "Aún no tienes propiedades. Cae en casillas libres para comprarlas.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.heightIn(max = 400.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(owned, key = { it.index }) { tile ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectTile(tile.index) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(10.dp)
                                    .height(40.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (tile.group != ColorGroup.NONE) tile.group.color else MutedSage)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tile.name, style = MaterialTheme.typography.titleMedium)
                                val statusText = when {
                                    tile.isMortgaged -> "Hipotecada (Levantar: ${formatArepas(tile.unmortgageCost)})"
                                    tile.houses == 5 -> "Hotel construido"
                                    tile.houses > 0 -> "${tile.houses} casa(s)"
                                    else -> "Alquiler actual: ${formatArepas(MonopolyEngine.calculateRent(gameState, tile, 7))}"
                                }
                                Text(
                                    statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (tile.isMortgaged) CrimsonAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isHumanTurn) {
                                if (tile.type == TileType.PROPERTY && MonopolyEngine.canBuildHouse(gameState, player.id, tile.index)) {
                                    FilledTonalIconButton(onClick = { onBuildHouse(tile.index) }) {
                                        Icon(Icons.Filled.AddHome, contentDescription = "Construir casa")
                                    }
                                }
                                if (tile.type == TileType.PROPERTY && MonopolyEngine.canSellHouse(gameState, player.id, tile.index)) {
                                    FilledTonalIconButton(onClick = { onSellHouse(tile.index) }) {
                                        Icon(Icons.Filled.RemoveCircleOutline, contentDescription = "Vender casa")
                                    }
                                }
                                if (!tile.isMortgaged && MonopolyEngine.canMortgage(gameState, player.id, tile.index)) {
                                    OutlinedButton(onClick = { onMortgage(tile.index) }) {
                                        Text("Hip. +${formatArepasCompact(tile.mortgageValue)}")
                                    }
                                } else if (tile.isMortgaged && MonopolyEngine.canUnmortgage(gameState, player.id, tile.index)) {
                                    Button(onClick = { onUnmortgage(tile.index) }) {
                                        Text("Pagar ${formatArepasCompact(tile.unmortgageCost)}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun LandingTileToastBanner(
    landing: Pair<Player, BoardTile>?,
    gameState: GameState,
    onInspectTile: (Int) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = landing != null,
        enter = fadeIn(tween(200)) + slideInVertically(tween(240)) { -it / 2 },
        exit = fadeOut(tween(180)) + slideOutVertically(tween(200)) { -it / 2 },
        modifier = modifier
    ) {
        val current = landing ?: return@AnimatedVisibility
        val (player, tile) = current
        val owner = tile.ownerId?.let { ownerId -> gameState.players.firstOrNull { it.id == ownerId } }
        val accentColor = when {
            tile.group != ColorGroup.NONE -> tile.group.color
            tile.type == TileType.GO_TO_JAIL || tile.type == TileType.TAX -> CrimsonAccent
            tile.type == TileType.RAILROAD -> InkCharcoal
            tile.type == TileType.UTILITY -> PrestigeGold
            else -> EmeraldFelt
        }
        val statusSummary = when {
            tile.ownerId == null && tile.price > 0 -> "Disponible • ${formatArepas(tile.price)}"
            owner != null && owner.id == player.id -> "Tu propiedad"
            owner != null && tile.isMortgaged -> "Dueño: ${owner.name} • Hipotecada"
            owner != null -> {
                val rent = MonopolyEngine.calculateRent(gameState, tile, (gameState.dice1 + gameState.dice2).coerceAtLeast(2))
                "Dueño: ${owner.name} • Alq. ${formatArepas(rent)}"
            }
            tile.taxAmount > 0 -> "Alcabala • ${formatArepas(tile.taxAmount)}"
            tile.type == TileType.CHANCE -> "Tarjeta de Suerte"
            tile.type == TileType.COMMUNITY_CHEST -> "Caja de Comunidad"
            tile.type == TileType.GO -> "Salida • Cobras al pasar"
            tile.type == TileType.GO_TO_JAIL -> "¡Detención hacia El Helicoide!"
            tile.type == TileType.JAIL -> "El Helicoide (Visita)"
            tile.type == TileType.FREE_PARKING -> "Estacionamiento Gratuito"
            else -> "Casilla #${tile.index + 1}"
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
            border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.8f)),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .clickable { onInspectTile(tile.index) }
                .testTag("landing_tile_banner")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(8.dp)
                        .height(38.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(accentColor)
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(player.color),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = player.token.toIcon(),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tile.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${player.name} • $statusSummary",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar aviso",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
