package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AchievementType
import com.example.model.BoardTheme
import com.example.model.GameLimitMode
import com.example.model.GameSettings
import com.example.model.PlayerAchievementItem
import com.example.model.PlayerSetupConfig
import com.example.model.PlayerToken
import com.example.model.UiState
import com.example.model.UserProfileStats
import com.example.model.formatArepas
import com.example.ui.components.AchievementsSidePanelOverlay
import com.example.ui.components.toIcon
import com.example.ui.theme.*

@Composable
fun HomeScreen(
    hasSavedMatch: Boolean,
    userProfile: UserProfileStats = UserProfileStats(),
    onResumeMatch: () -> Unit,
    onStartMatch: (List<PlayerSetupConfig>, GameSettings) -> Unit,
    onOpenRules: () -> Unit,
    onOpenProfile: () -> Unit = {},
    onOpenOnlineLobby: (() -> Unit)? = null,
    onSignOut: (() -> Unit)? = null,
    achievementsState: UiState<List<PlayerAchievementItem>> = UiState.Success(
        AchievementType.entries.map { PlayerAchievementItem(it, unlocked = false) }
    ),
    hasUnseenAchievements: Boolean = false,
    onMarkAchievementsSeen: () -> Unit = {}
) {
    var selectedBoardTheme by remember { mutableStateOf(BoardTheme.CLASSIC_40) }
    var selectedLimitMode by remember { mutableStateOf(GameLimitMode.UNLIMITED) }
    var playerCount by remember { mutableIntStateOf(3) }
    var startingCash by remember { mutableIntStateOf(1500) }
    var freeParkingPot by remember { mutableStateOf(true) }
    var powerSavingMode by remember { mutableStateOf(false) }
    var turnTimerSeconds by remember { mutableIntStateOf(30) }
    var goSalaryBase by remember { mutableIntStateOf(200) }
    var lapInflationEnabled by remember { mutableStateOf(true) }
    var showAchievementsPanel by remember { mutableStateOf(false) }

    LaunchedEffect(selectedLimitMode) {
        lapInflationEnabled = (selectedLimitMode == GameLimitMode.UNLIMITED)
    }

    LaunchedEffect(selectedBoardTheme) {
        playerCount = playerCount.coerceIn(
            selectedBoardTheme.minPlayers,
            selectedBoardTheme.maxPlayers
        )
    }

    val defaultBotNames = listOf(
        "Sofía (IA)",
        "Mateo (IA)",
        "Valeria (IA)",
        "Sebastián (IA)",
        "Camila (IA)",
        "Andrés (IA)",
        "Isabela (IA)",
        "Gabriel (IA)",
        "Luciana (IA)",
        "Alejandro (IA)",
        "Daniela (IA)"
    )

    val defaultTokens = remember(userProfile.favoriteToken) {
        val remaining = PlayerToken.entries.filter { it != userProfile.favoriteToken }
        listOf(userProfile.favoriteToken) + remaining
    }

    var configs by remember(userProfile.playerName, userProfile.favoriteToken) {
        mutableStateOf(
            List(12) { index ->
                val name = if (index == 0) userProfile.playerName else defaultBotNames[index - 1]
                val token = defaultTokens[index % defaultTokens.size]
                val colorHex = PLAYER_COLOR_PALETTE[index % PLAYER_COLOR_PALETTE.size]
                PlayerSetupConfig(
                    name = name,
                    isBot = index > 0,
                    token = token,
                    colorHex = colorHex
                )
            }
        )
    }
    var pickingAvatarForIndex by remember { mutableStateOf<Int?>(null) }

    val allowedPlayerCounts = remember(selectedBoardTheme) {
        (selectedBoardTheme.minPlayers..selectedBoardTheme.maxPlayers).toList()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .height(190.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, PrestigeGold.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_monopolio),
                    contentDescription = stringResource(R.string.hero_banner_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    EmeraldFeltDark.copy(alpha = 0.88f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Text(
                        text = "VENEZOLOPOLI",
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = PlayfairFontFamily),
                        color = PrestigeGoldLight
                    )
                    Text(
                        text = "6 tableros venezolanos, límites en arepas y 100 logros",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }
            }

            // Player Profile Quick-Access Strip
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                tonalElevation = 1.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenProfile)
                    .testTag("profile_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(EmeraldFelt.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = userProfile.favoriteToken.toIcon(),
                            contentDescription = "Perfil de usuario",
                            tint = EmeraldFelt,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = userProfile.playerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${userProfile.gamesWon} ganadas • ${userProfile.totalPropertiesAccumulated} propiedades",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Ver Perfil",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldFelt
                        )
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = EmeraldFelt
                        )
                        IconButton(
                            onClick = {
                                onMarkAchievementsSeen()
                                showAchievementsPanel = true
                            },
                            modifier = Modifier.testTag("home_achievements_button")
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
                                Icon(
                                    imageVector = Icons.Filled.EmojiEvents,
                                    contentDescription = "Ver logros",
                                    tint = PrestigeGold
                                )
                            }
                        }
                        if (onSignOut != null) {
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Cerrar sesión",
                                    tint = CrimsonAccent
                                )
                            }
                        }
                    }
                }
            }

            // Online Multiplayer Card (clickable when authenticated)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (onOpenOnlineLobby != null) {
                    EmeraldFelt.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                },
                border = BorderStroke(
                    1.dp,
                    if (onOpenOnlineLobby != null) EmeraldFelt.copy(alpha = 0.55f) else PrestigeGold.copy(alpha = 0.6f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(16.dp))
                    .let { base ->
                        if (onOpenOnlineLobby != null) {
                            base.clickable(onClick = onOpenOnlineLobby).testTag("online_lobby_button")
                        } else {
                            base
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Public,
                        contentDescription = null,
                        tint = if (onOpenOnlineLobby != null) EmeraldFelt else MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.online_notice_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stringResource(R.string.online_notice_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (onOpenOnlineLobby != null) {
                        Icon(
                            imageVector = Icons.Filled.ChevronRight,
                            contentDescription = "Abrir salas online",
                            tint = EmeraldFelt
                        )
                    }
                }
            }

            // Resume Saved Match Card
            if (hasSavedMatch) {
                Button(
                    onClick = onResumeMatch,
                    colors = ButtonDefaults.buttonColors(containerColor = PrestigeGold, contentColor = InkCharcoal),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .align(Alignment.CenterHorizontally)
                        .height(54.dp)
                        .testTag("resume_match_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.resume_game), style = MaterialTheme.typography.titleMedium)
                }
            }

            // Match Configurator Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        "Configurar Partida Local / IA",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Map / Board Theme Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Tablero / Mapa", style = MaterialTheme.typography.titleMedium)
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(BoardTheme.entries) { theme ->
                                FilterChip(
                                    selected = selectedBoardTheme == theme,
                                    onClick = { selectedBoardTheme = theme },
                                    label = { Text(theme.displayName, maxLines = 1) },
                                    modifier = Modifier.testTag("board_theme_${theme.name}")
                                )
                            }
                        }
                        Text(
                            text = selectedBoardTheme.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Win Limit / Mode Selector
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Meta de Arepas / Modo", style = MaterialTheme.typography.titleMedium)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GameLimitMode.entries) { mode ->
                                FilterChip(
                                    selected = selectedLimitMode == mode,
                                    onClick = { selectedLimitMode = mode },
                                    label = { Text(mode.displayName, maxLines = 1) },
                                    modifier = Modifier.testTag("limit_mode_${mode.name}")
                                )
                            }
                        }
                        Text(
                            text = selectedLimitMode.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Dynamic Player count selector per map rules
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Jugadores", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "${selectedBoardTheme.minPlayers} a ${selectedBoardTheme.maxPlayers} permitidos",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(allowedPlayerCounts) { count ->
                                FilterChip(
                                    selected = playerCount == count,
                                    onClick = { playerCount = count },
                                    label = { Text("$count") },
                                    modifier = Modifier.testTag("player_count_$count")
                                )
                            }
                        }
                    }

                    // Individual player configs (including multi-color selector!)
                    for (i in 0 until playerCount) {
                        val cfg = configs[i]
                        PlayerSetupRow(
                            index = i,
                            config = cfg,
                            onPickAvatar = { pickingAvatarForIndex = i },
                            onChange = { updated ->
                                configs = configs.toMutableList().apply { set(i, updated) }
                            }
                        )
                    }

                    HorizontalDivider()

                    // House Rules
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
                                    modifier = Modifier.testTag("home_timer_$sec")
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
                                    modifier = Modifier.testTag("home_go_salary_$salary")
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
                                "Alquileres y Salida suben +50 arepas tras completar 5 vueltas",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = lapInflationEnabled,
                            onCheckedChange = { lapInflationEnabled = it },
                            modifier = Modifier.testTag("home_lap_inflation_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pozo en Parking Gratuito", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Multas y alcabalas van al pozo central",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = freeParkingPot,
                            onCheckedChange = { freeParkingPot = it }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Ahorro de Energía", style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "Reduce animaciones del tablero y atenúa el brillo sin pausar",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = powerSavingMode,
                            onCheckedChange = { powerSavingMode = it },
                            modifier = Modifier.testTag("power_saving_switch")
                        )
                    }
                }
            }

            // Bottom CTAs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenRules,
                    modifier = Modifier.weight(1f).height(52.dp).testTag("rules_button")
                ) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Reglas")
                }
                Button(
                    onClick = {
                        onStartMatch(
                            configs.take(playerCount),
                            GameSettings(
                                startingCash = startingCash,
                                freeParkingPotEnabled = freeParkingPot,
                                powerSavingMode = powerSavingMode,
                                boardTheme = selectedBoardTheme,
                                limitMode = selectedLimitMode,
                                turnTimerSeconds = turnTimerSeconds,
                                goSalaryBase = goSalaryBase,
                                lapInflationEnabled = lapInflationEnabled
                            )
                        )
                    },
                    modifier = Modifier.weight(1.6f).height(52.dp).testTag("start_game_button")
                ) {
                    Icon(Icons.Filled.Casino, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.start_game))
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    pickingAvatarForIndex?.let { targetIndex ->
        val activeConfigs = configs.take(playerCount)
        val targetConfig = activeConfigs.getOrNull(targetIndex)
        if (targetConfig != null) {
            val takenByOthers = activeConfigs
                .mapIndexedNotNull { idx, cfg -> if (idx != targetIndex) cfg.token else null }
                .toSet()
            TokenAvatarPickerDialog(
                playerName = targetConfig.name.ifBlank { "Jugador ${targetIndex + 1}" },
                currentToken = targetConfig.token,
                currentColorHex = targetConfig.colorHex,
                takenByOtherTokens = takenByOthers,
                onSelectToken = { chosenToken ->
                    configs = configs.toMutableList().apply {
                        set(targetIndex, targetConfig.copy(token = chosenToken))
                    }
                    pickingAvatarForIndex = null
                },
                onSelectColor = { chosenColorHex ->
                    configs = configs.toMutableList().apply {
                        set(targetIndex, targetConfig.copy(colorHex = chosenColorHex))
                    }
                },
                onDismiss = { pickingAvatarForIndex = null }
            )
        }
    }

    AchievementsSidePanelOverlay(
        visible = showAchievementsPanel,
        achievementsState = achievementsState,
        onDismiss = { showAchievementsPanel = false }
    )
}

@Composable
private fun PlayerSetupRow(
    index: Int,
    config: PlayerSetupConfig,
    onPickAvatar: () -> Unit,
    onChange: (PlayerSetupConfig) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.2.dp, Color(config.colorHex).copy(alpha = 0.65f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(config.colorHex))
                        .border(1.5.dp, PrestigeGoldLight.copy(alpha = 0.85f), CircleShape)
                        .clickable(onClick = onPickAvatar)
                        .testTag("player_token_$index"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = config.token.toIcon(),
                        contentDescription = "Elegir avatar y color (${config.token.label})",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                OutlinedTextField(
                    value = config.name,
                    onValueChange = { if (it.length <= 18) onChange(config.copy(name = it)) },
                    singleLine = true,
                    label = { Text("Jugador ${index + 1} • ${config.token.label}") },
                    modifier = Modifier.weight(1f)
                )

                FilterChip(
                    selected = config.isBot,
                    onClick = {
                        val newBot = !config.isBot
                        val cleanName = config.name.removeSuffix(" (IA)")
                        onChange(
                            config.copy(
                                isBot = newBot,
                                name = if (newBot) "$cleanName (IA)" else cleanName
                            )
                        )
                    },
                    leadingIcon = {
                        Icon(
                            if (config.isBot) Icons.Filled.SmartToy else Icons.Filled.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text(if (config.isBot) "IA" else "Humano") },
                    modifier = Modifier.testTag("player_bot_toggle_$index")
                )
            }

            // Inline Multi-Color Picker strip (48.dp touch targets)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(PLAYER_COLOR_PALETTE.size) { colorIdx ->
                    val hex = PLAYER_COLOR_PALETTE[colorIdx]
                    val isSelected = config.colorHex == hex
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable { onChange(config.copy(colorHex = hex)) }
                            .testTag("player_${index}_color_$colorIdx"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 28.dp else 22.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (isSelected) 2.2.dp else 1.dp,
                                    color = if (isSelected) PrestigeGoldLight else Color.White.copy(alpha = 0.7f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = "Color seleccionado",
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TokenAvatarPickerDialog(
    playerName: String,
    currentToken: PlayerToken,
    currentColorHex: Long,
    takenByOtherTokens: Set<PlayerToken>,
    onSelectToken: (PlayerToken) -> Unit,
    onSelectColor: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val activeColor = Color(currentColorHex)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Ficha y Color de $playerName",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily)
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Selecciona un color y una ficha única para el tablero.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    items(PLAYER_COLOR_PALETTE.size) { colorIdx ->
                        val hex = PLAYER_COLOR_PALETTE[colorIdx]
                        val selected = currentColorHex == hex
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { onSelectColor(hex) }
                                .testTag("dialog_color_$colorIdx"),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 32.dp else 24.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) PrestigeGold else Color.White,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = "Color activo",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerToken.entries.chunked(4).forEach { rowTokens ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTokens.forEach { token ->
                                val isSelected = token == currentToken
                                val isTaken = token in takenByOtherTokens
                                Surface(
                                    onClick = { onSelectToken(token) },
                                    enabled = !isTaken,
                                    shape = RoundedCornerShape(12.dp),
                                    color = when {
                                        isSelected -> activeColor
                                        isTaken -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = when {
                                            isSelected -> PrestigeGold
                                            isTaken -> Color.Transparent
                                            else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                        }
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 60.dp)
                                        .testTag("avatar_option_${token.name}")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = token.toIcon(),
                                            contentDescription = token.label,
                                            tint = when {
                                                isSelected -> Color.White
                                                isTaken -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
                                                else -> MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = if (isTaken) "En uso" else token.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = when {
                                                isSelected -> Color.White
                                                isTaken -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}
