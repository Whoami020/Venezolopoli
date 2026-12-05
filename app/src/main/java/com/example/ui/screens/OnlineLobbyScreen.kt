package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.BoardTheme
import com.example.model.FirestoreChatMessage
import com.example.model.FirestoreOnlineMatch
import com.example.model.GameLimitMode
import com.example.model.PlayerToken
import com.example.model.UiState
import com.example.model.UserProfileStats
import com.example.model.formatArepas
import com.example.ui.components.OnlineChatPanel
import com.example.ui.components.toIcon
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineLobbyScreen(
    currentUserId: String,
    userProfile: UserProfileStats,
    userMatchesState: UiState<List<FirestoreOnlineMatch>>,
    activeMatch: FirestoreOnlineMatch?,
    isBusy: Boolean,
    onlineError: String?,
    onClearError: () -> Unit,
    onCreateRoom: (
        startingCash: Int,
        maxPlayers: Int,
        freeParkingPot: Boolean,
        token: PlayerToken,
        boardTheme: BoardTheme,
        limitMode: GameLimitMode,
        colorHex: Long,
        turnTimerSeconds: Int,
        goSalaryBase: Int,
        lapInflationEnabled: Boolean
    ) -> Unit,
    onJoinRoom: (roomCode: String, token: PlayerToken, colorHex: Long?) -> Unit,
    onOpenRoom: (roomCode: String) -> Unit,
    onStartMatch: () -> Unit,
    onLeaveWaitingRoom: () -> Unit,
    onNavigateToActiveMatch: () -> Unit,
    onBack: () -> Unit,
    chatMessages: List<FirestoreChatMessage> = emptyList(),
    unreadChatCount: Int = 0,
    isSendingChat: Boolean = false,
    onSetChatOpen: (Boolean) -> Unit = {},
    onSendChatMessage: (String) -> Unit = {},
    kickedNotice: String? = null,
    onDismissKickedNotice: () -> Unit = {},
    onKickPlayer: (String) -> Unit = {},
    onAddBot: () -> Unit = {},
    onRemoveBot: (String) -> Unit = {}
) {
    var joinCode by remember { mutableStateOf("") }
    var selectedToken by remember(userProfile.favoriteToken) { mutableStateOf(userProfile.favoriteToken) }
    var selectedColorHex by remember { mutableStateOf(PLAYER_COLOR_PALETTE.first()) }
    var selectedBoardTheme by remember { mutableStateOf(BoardTheme.CLASSIC_40) }
    var selectedLimitMode by remember { mutableStateOf(GameLimitMode.UNLIMITED) }
    var maxPlayers by remember { mutableIntStateOf(4) }
    var startingCash by remember { mutableIntStateOf(1500) }
    var freeParkingPot by remember { mutableStateOf(true) }
    var turnTimerSeconds by remember { mutableIntStateOf(30) }
    var goSalaryBase by remember { mutableIntStateOf(200) }
    var lapInflationEnabled by remember { mutableStateOf(true) }
    var showWaitingChatSheet by remember { mutableStateOf(false) }

    LaunchedEffect(selectedLimitMode) {
        lapInflationEnabled = (selectedLimitMode == GameLimitMode.UNLIMITED)
    }

    LaunchedEffect(selectedBoardTheme) {
        val minOnline = maxOf(2, selectedBoardTheme.minPlayers)
        maxPlayers = maxPlayers.coerceIn(minOnline, selectedBoardTheme.maxPlayers)
    }

    LaunchedEffect(showWaitingChatSheet) {
        onSetChatOpen(showWaitingChatSheet)
    }
    DisposableEffect(Unit) {
        onDispose { onSetChatOpen(false) }
    }

    LaunchedEffect(activeMatch?.roomCode, activeMatch?.status) {
        if (activeMatch?.status == "ACTIVE") {
            onNavigateToActiveMatch()
        }
    }

    val isInWaitingRoom = activeMatch != null && activeMatch.status == "WAITING"
    if (isInWaitingRoom) {
        BackHandler { onLeaveWaitingRoom() }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isInWaitingRoom) "Sala ${activeMatch?.roomCode}" else "Multijugador Online",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                        Text(
                            text = "${userProfile.playerName} • Tiempo real e intercambios",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (isInWaitingRoom) onLeaveWaitingRoom() else onBack()
                        },
                        modifier = Modifier.testTag("online_lobby_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver"
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            onlineError?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CrimsonAccent.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .testTag("online_error_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonAccent)
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            color = CrimsonAccent,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearError) {
                            Text("Cerrar")
                        }
                    }
                }
            }

            if (isInWaitingRoom && activeMatch != null) {
                WaitingRoomPanel(
                    match = activeMatch,
                    currentUserId = currentUserId,
                    isBusy = isBusy,
                    unreadChatCount = unreadChatCount,
                    onOpenChat = { showWaitingChatSheet = true },
                    onStartMatch = onStartMatch,
                    onLeaveWaitingRoom = onLeaveWaitingRoom,
                    onKickPlayer = onKickPlayer,
                    onAddBot = onAddBot,
                    onRemoveBot = onRemoveBot
                )
            } else {
                // Token & Color selector strip
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tu ficha y color para partidas online",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            items(PLAYER_COLOR_PALETTE.size) { colorIdx ->
                                val hex = PLAYER_COLOR_PALETTE[colorIdx]
                                val isSelected = selectedColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .clickable { selectedColorHex = hex }
                                        .testTag("online_color_$colorIdx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 30.dp else 22.dp)
                                            .clip(CircleShape)
                                            .background(Color(hex))
                                            .border(
                                                width = if (isSelected) 2.2.dp else 1.dp,
                                                color = if (isSelected) PrestigeGoldLight else Color.White,
                                                shape = CircleShape
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isSelected) {
                                            Icon(
                                                imageVector = Icons.Filled.Check,
                                                contentDescription = "Color elegido",
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        PlayerToken.entries.chunked(4).forEach { rowTokens ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowTokens.forEach { token ->
                                    OnlineTokenChip(
                                        token = token,
                                        selectedColor = Color(selectedColorHex),
                                        selected = selectedToken == token,
                                        onClick = { selectedToken = token },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                // Join Room Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Unirse con Código de Sala",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { input ->
                                    joinCode = input.uppercase().filter { it.isLetterOrDigit() }.take(16)
                                },
                                singleLine = true,
                                label = { Text("Código (ej. A7K9P2)") },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("join_room_code_input")
                            )
                            Button(
                                onClick = { onJoinRoom(joinCode, selectedToken, selectedColorHex) },
                                enabled = !isBusy && joinCode.length >= 4,
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("join_online_room_button")
                            ) {
                                Icon(Icons.Filled.GroupAdd, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Unirse")
                            }
                        }
                    }
                }

                // Create Room Card
                val minOnline = maxOf(2, selectedBoardTheme.minPlayers)
                val allowedCounts = remember(selectedBoardTheme) {
                    (minOnline..selectedBoardTheme.maxPlayers).toList()
                }
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Crear Nueva Sala Online",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tablero", style = MaterialTheme.typography.bodyLarge)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(BoardTheme.entries) { theme ->
                                    FilterChip(
                                        selected = selectedBoardTheme == theme,
                                        onClick = { selectedBoardTheme = theme },
                                        label = { Text(theme.displayName, maxLines = 1) },
                                        modifier = Modifier.testTag("online_board_theme_${theme.name}")
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Meta de Arepas / Modo", style = MaterialTheme.typography.bodyLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(GameLimitMode.entries) { mode ->
                                    FilterChip(
                                        selected = selectedLimitMode == mode,
                                        onClick = { selectedLimitMode = mode },
                                        label = { Text(mode.displayName, maxLines = 1) },
                                        modifier = Modifier.testTag("online_limit_mode_${mode.name}")
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Máximo de jugadores ($minOnline-${selectedBoardTheme.maxPlayers})", style = MaterialTheme.typography.bodyLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(allowedCounts) { count ->
                                    FilterChip(
                                        selected = maxPlayers == count,
                                        onClick = { maxPlayers = count },
                                        label = { Text("$count") },
                                        modifier = Modifier.testTag("online_max_players_$count")
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Capital inicial", style = MaterialTheme.typography.bodyLarge)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1500, 2000, 3000).forEach { cash ->
                                    FilterChip(
                                        selected = startingCash == cash,
                                        onClick = { startingCash = cash },
                                        label = { Text(formatArepas(cash)) }
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Tiempo por turno", style = MaterialTheme.typography.bodyLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(0 to "Sin límite", 15 to "15s", 30 to "30s", 45 to "45s")) { (sec, label) ->
                                    FilterChip(
                                        selected = turnTimerSeconds == sec,
                                        onClick = { turnTimerSeconds = sec },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("online_timer_$sec")
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Cobro por Salida", style = MaterialTheme.typography.bodyLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(listOf(150, 200, 300, 400)) { salary ->
                                    FilterChip(
                                        selected = goSalaryBase == salary,
                                        onClick = { goSalaryBase = salary },
                                        label = { Text(formatArepas(salary)) },
                                        modifier = Modifier.testTag("online_go_salary_$salary")
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Inflación tras 5 vueltas (+50)", style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    "Alquileres y Salida suben tras la vuelta 5",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = lapInflationEnabled,
                                onCheckedChange = { lapInflationEnabled = it },
                                modifier = Modifier.testTag("online_lap_inflation_switch")
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Pozo en Parking Gratuito", style = MaterialTheme.typography.bodyLarge)
                            Switch(
                                checked = freeParkingPot,
                                onCheckedChange = { freeParkingPot = it }
                            )
                        }
                        Button(
                            onClick = {
                                onCreateRoom(
                                    startingCash,
                                    maxPlayers,
                                    freeParkingPot,
                                    selectedToken,
                                    selectedBoardTheme,
                                    selectedLimitMode,
                                    selectedColorHex,
                                    turnTimerSeconds,
                                    goSalaryBase,
                                    lapInflationEnabled
                                )
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("create_online_room_button")
                        ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Creando sala...")
                            } else {
                                Icon(Icons.Filled.AddCircle, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Crear Sala Online")
                            }
                        }
                    }
                }

                // Active / Recent Rooms List
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Tus Salas Online",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                        when (userMatchesState) {
                            is UiState.Loading -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                    Text("Cargando salas en tiempo real...", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            is UiState.Error -> {
                                Text(
                                    text = userMatchesState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = CrimsonAccent
                                )
                            }
                            is UiState.Success -> {
                                if (userMatchesState.data.isEmpty()) {
                                    Text(
                                        text = "No tienes salas activas. Crea una sala o únete con un código para jugar.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    userMatchesState.data.forEach { room ->
                                        OnlineRoomListCard(
                                            match = room,
                                            onClick = { onOpenRoom(room.roomCode) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showWaitingChatSheet && isInWaitingRoom && activeMatch != null) {
        ModalBottomSheet(onDismissRequest = { showWaitingChatSheet = false }) {
            OnlineChatPanel(
                roomCode = activeMatch.roomCode,
                currentUserId = currentUserId,
                messages = chatMessages,
                isSending = isSendingChat,
                isFinished = activeMatch.status == "FINISHED",
                onSendMessage = onSendChatMessage,
                listMaxHeight = 360.dp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            Spacer(Modifier.height(12.dp))
        }
    }
    if (kickedNotice != null) {
        AlertDialog(
            onDismissRequest = onDismissKickedNotice,
            title = { Text("Expulsado de la sala") },
            text = { Text(kickedNotice) },
            confirmButton = {
                Button(onClick = onDismissKickedNotice, modifier = Modifier.testTag("dismiss_kicked_notice_button")) {
                    Text("Entendido")
                }
            }
        )
    }
}

@Composable
private fun WaitingRoomPanel(
    match: FirestoreOnlineMatch,
    currentUserId: String,
    isBusy: Boolean,
    unreadChatCount: Int,
    onOpenChat: () -> Unit,
    onStartMatch: () -> Unit,
    onLeaveWaitingRoom: () -> Unit,
    onKickPlayer: (String) -> Unit,
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit
) {
    val isHost = match.hostUid == currentUserId
    val theme = match.boardThemeEnum()
    val limitMode = match.limitModeEnum()
    val requiredMin = maxOf(2, theme.minPlayers)
    val playerCountNow = match.lobbyPlayers.size
    val timerLabel = if (match.turnTimerSeconds <= 0L) "Sin límite" else "${match.turnTimerSeconds}s"
    val inflationLabel = if (match.isLapInflationActive()) "+50 inflación (>5 v.)" else "Renta fija"
    var confirmKickTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, PrestigeGold.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 640.dp)
            .testTag("waiting_room_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "CÓDIGO DE SALA",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = match.roomCode,
                style = MaterialTheme.typography.displayMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = EmeraldFelt,
                modifier = Modifier.testTag("waiting_room_code_text")
            )
            Text(
                text = "${theme.displayName} • ${limitMode.displayName} • $playerCountNow/${match.maxPlayers} jugadores",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Salida ${formatArepas(match.goSalaryBase.toInt())} • Turno $timerLabel • $inflationLabel",
                style = MaterialTheme.typography.labelMedium,
                color = EmeraldFelt
            )

            HorizontalDivider()

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                match.lobbyPlayers.forEachIndexed { idx, entry ->
                    val uid = entry["userId"] as? String ?: ""
                    val isBot = (entry["bot"] as? Boolean) == true || uid.startsWith("bot_")
                    val username = (entry["username"] as? String).orEmpty().ifBlank { "Jugador ${idx + 1}" }
                    val tokenName = entry["token"] as? String ?: PlayerToken.HAT.name
                    val token = enumValues<PlayerToken>().firstOrNull { it.name == tokenName } ?: PlayerToken.HAT
                    val colorHex = (entry["colorHex"] as? Number)?.toLong() ?: 0xFFD32F2FL

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, Color(colorHex).copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(colorHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = token.toIcon(),
                                    contentDescription = token.label,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = username,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = if (isBot) "${token.label} • Bot IA" else token.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (uid == match.hostUid) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text("Anfitrión") }
                                )
                            } else if (isBot) {
                                AssistChip(
                                    onClick = {},
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.SmartToy,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    label = { Text("IA") }
                                )
                                if (isHost && uid.isNotBlank()) {
                                    IconButton(
                                        onClick = { onRemoveBot(uid) },
                                        enabled = !isBusy,
                                        modifier = Modifier.testTag("remove_online_bot_$uid")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.PersonRemove,
                                            contentDescription = "Quitar bot $username",
                                            tint = CrimsonAccent
                                        )
                                    }
                                }
                            } else if (isHost && uid.isNotBlank()) {
                                IconButton(
                                    onClick = { confirmKickTarget = uid to username },
                                    enabled = !isBusy,
                                    modifier = Modifier.testTag("kick_lobby_player_$uid")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.PersonRemove,
                                        contentDescription = "Expulsar a $username",
                                        tint = CrimsonAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (isHost) {
                OutlinedButton(
                    onClick = onAddBot,
                    enabled = !isBusy && playerCountNow < match.maxPlayers.toInt(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_online_bot_button")
                ) {
                    Icon(Icons.Filled.SmartToy, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Añadir Bot IA ($playerCountNow/${match.maxPlayers})")
                }

                Button(
                    onClick = onStartMatch,
                    enabled = !isBusy && playerCountNow >= requiredMin,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("start_online_match_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (playerCountNow < requiredMin) {
                            "Faltan ${requiredMin - playerCountNow} jugadores (humanos o Bots IA)"
                        } else {
                            "Iniciar Partida Online"
                        }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Esperando a que el anfitrión inicie la partida...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            OutlinedButton(
                onClick = onOpenChat,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("lobby_open_chat_button")
            ) {
                Icon(Icons.Filled.Chat, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(
                    if (unreadChatCount > 0) "Chat de Sala ($unreadChatCount nuevos)" else "Chat de Sala"
                )
            }

            OutlinedButton(
                onClick = onLeaveWaitingRoom,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("leave_waiting_room_button")
            ) {
                Text(if (isHost) "Cerrar Sala" else "Salir de la Sala")
            }
        }
    }

    confirmKickTarget?.let { (targetUid, targetName) ->
        AlertDialog(
            onDismissRequest = { confirmKickTarget = null },
            title = { Text("¿Expulsar jugador?") },
            text = { Text("¿Deseas expulsar a $targetName de la sala ${match.roomCode}?") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmKickTarget = null
                        onKickPlayer(targetUid)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                    modifier = Modifier.testTag("confirm_kick_lobby_button")
                ) {
                    Text("Expulsar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmKickTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun OnlineTokenChip(
    token: PlayerToken,
    selectedColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) PrestigeGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
        ),
        modifier = modifier.heightIn(min = 56.dp)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = token.toIcon(),
                contentDescription = token.label,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = token.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OnlineRoomListCard(
    match: FirestoreOnlineMatch,
    onClick: () -> Unit
) {
    val statusLabel = when (match.status) {
        "WAITING" -> "Esperando"
        "ACTIVE" -> "En curso"
        "FINISHED" -> "Finalizada"
        else -> match.status
    }
    val statusColor = when (match.status) {
        "ACTIVE" -> EmeraldFelt
        "WAITING" -> PrestigeGold
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("online_room_${match.roomCode}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Public,
                contentDescription = null,
                tint = statusColor
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sala ${match.roomCode} • ${match.boardThemeEnum().displayName}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "$statusLabel • ${match.limitModeEnum().displayName} • ${maxOf(match.lobbyPlayers.size, match.memberUids.size)}/${match.maxPlayers}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = "Entrar a la sala",
                tint = statusColor
            )
        }
    }
}
