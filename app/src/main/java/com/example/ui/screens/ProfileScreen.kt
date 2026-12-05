package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.model.BoardTheme
import com.example.model.LeaderboardEntry
import com.example.model.MapStats
import com.example.model.PlayerToken
import com.example.model.UiState
import com.example.model.UserProfileStats
import com.example.model.formatArepas
import com.example.ui.components.toIcon
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    profile: UserProfileStats,
    leaderboardState: UiState<List<LeaderboardEntry>> = UiState.Success(emptyList()),
    currentUserId: String? = null,
    onUpdateProfile: (String, PlayerToken) -> Unit,
    onResetStats: () -> Unit,
    onBack: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val rankTitle = remember(profile.gamesWon) {
        when {
            profile.gamesWon >= 10 -> "Leyenda Inmobiliaria"
            profile.gamesWon >= 5 -> "Magnate del Tablero"
            profile.gamesWon >= 1 -> "Inversor Estratega"
            else -> "Aspirante a Magnate"
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Perfil de Jugador",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("profile_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Editar perfil")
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Identity Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.5.dp, PrestigeGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(EmeraldFeltDark, EmeraldFelt)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(PrestigeGoldLight)
                                .border(2.dp, PrestigeGold, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = profile.favoriteToken.toIcon(),
                                contentDescription = "Ficha favorita: ${profile.favoriteToken.label}",
                                tint = EmeraldFeltDark,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = profile.playerName,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = PlayfairFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("profile_player_name")
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = PrestigeGold.copy(alpha = 0.25f),
                                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.7f))
                            ) {
                                Text(
                                    text = "$rankTitle • ${profile.favoriteToken.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PrestigeGoldLight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Global Statistics 2x2 Grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Estadísticas Globales",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                    color = MaterialTheme.colorScheme.onBackground
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileStatCard(
                        icon = Icons.Filled.EmojiEvents,
                        accent = PrestigeGold,
                        label = "Partidas Ganadas",
                        value = "${profile.gamesWon}",
                        subtitle = "de ${profile.gamesPlayed} jugadas (${profile.winRatePercent}%)",
                        valueTestTag = "profile_games_won_text",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatCard(
                        icon = Icons.Filled.Apartment,
                        accent = EmeraldFelt,
                        label = "Propiedades Totales",
                        value = "${profile.totalPropertiesAccumulated}",
                        subtitle = "títulos acumulados",
                        valueTestTag = "profile_total_properties_text",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ProfileStatCard(
                        icon = Icons.Filled.Timer,
                        accent = PlayerRoyalBlue,
                        label = "Tiempo Promedio",
                        value = formatProfileDuration(profile.averagePlayTimeMillis),
                        subtitle = "por partida completada",
                        valueTestTag = "profile_avg_time_text",
                        modifier = Modifier.weight(1f)
                    )
                    ProfileStatCard(
                        icon = Icons.Filled.TrendingUp,
                        accent = GroupOrange,
                        label = "Mayor Patrimonio",
                        value = formatArepas(profile.highestNetWorth),
                        subtitle = "récord personal",
                        valueTestTag = "profile_highest_worth_text",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Career Summary & Win-Rate Bar
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Resumen de Trayectoria",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "Total: ${formatProfileDuration(profile.totalPlayTimeMillis)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Tasa de Victoria",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${profile.winRatePercent}%",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = EmeraldFelt
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (profile.winRatePercent / 100f).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = EmeraldFelt,
                            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))

                    OutlinedButton(
                        onClick = { showResetConfirm = true },
                        enabled = profile.gamesPlayed > 0 || profile.totalPropertiesAccumulated > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_profile_stats_button")
                    ) {
                        Icon(Icons.Filled.RestartAlt, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Restablecer Estadísticas")
                    }
                }
            }

            // Estadísticas por Mapa
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .testTag("map_stats_section")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = EmeraldFelt)
                        Text(
                            text = "Estadísticas por Mapa",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                    }
                    BoardTheme.entries.forEach { theme ->
                        val stats = profile.mapStats[theme.name] ?: MapStats()
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("map_stat_${theme.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = theme.displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "${theme.tileCount} casillas • ${stats.gamesWon}/${stats.gamesPlayed} victorias (${stats.winRatePercent}%)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = formatArepas(stats.highestNetWorth),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (stats.highestNetWorth > 0) PrestigeGold else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Ranking Global
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .testTag("global_leaderboard_section")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Leaderboard, contentDescription = null, tint = PrestigeGold)
                        Text(
                            text = "Ranking Global",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily)
                        )
                    }
                    when (leaderboardState) {
                        is UiState.Loading -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(vertical = 8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Cargando clasificación global...", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is UiState.Error -> {
                            Text(
                                text = leaderboardState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = CrimsonAccent
                            )
                        }
                        is UiState.Success -> {
                            if (leaderboardState.data.isEmpty()) {
                                Text(
                                    text = "Aún no hay jugadores clasificados. ¡Gana partidas para liderar el ranking!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                leaderboardState.data.forEachIndexed { idx, entry ->
                                    val isCurrentUser = !currentUserId.isNullOrBlank() && entry.userId == currentUserId
                                    val medalColor = when (idx) {
                                        0 -> PrestigeGold
                                        1 -> Color(0xFFB0BEC5)
                                        2 -> Color(0xFFCD7F32)
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCurrentUser) EmeraldFelt.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                        border = if (isCurrentUser) BorderStroke(1.dp, EmeraldFelt.copy(alpha = 0.6f)) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("leaderboard_entry_$idx")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Text(
                                                text = "#${idx + 1}",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = medalColor,
                                                modifier = Modifier.width(34.dp)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(EmeraldFelt.copy(alpha = 0.16f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = entry.favoriteToken.toIcon(),
                                                    contentDescription = entry.favoriteToken.label,
                                                    tint = EmeraldFelt,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isCurrentUser) "${entry.playerName} (Tú)" else entry.playerName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${entry.gamesWon}V / ${entry.gamesPlayed}P • ${entry.winRatePercent}% victorias",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = formatArepas(entry.highestNetWorth),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                color = EmeraldFelt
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
    }

    if (showEditDialog) {
        EditProfileDialog(
            initialName = profile.playerName,
            initialToken = profile.favoriteToken,
            onSave = { name, token ->
                onUpdateProfile(name, token)
                showEditDialog = false
            },
            onDismiss = { showEditDialog = false }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("¿Restablecer estadísticas?") },
            text = { Text("Se pondrán en cero las partidas ganadas, propiedades acumuladas y tiempos registrados.") },
            confirmButton = {
                Button(
                    onClick = {
                        onResetStats()
                        showResetConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
                ) {
                    Text("Restablecer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun ProfileStatCard(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    subtitle: String,
    valueTestTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.testTag(valueTestTag)
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    initialName: String,
    initialToken: PlayerToken,
    onSave: (String, PlayerToken) -> Unit,
    onDismiss: () -> Unit
) {
    var nameInput by remember { mutableStateOf(initialName) }
    var selectedToken by remember { mutableStateOf(initialToken) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Editar Perfil",
                style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily)
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { if (it.length <= 20) nameInput = it },
                    label = { Text("Nombre del jugador") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                Text("Ficha favorita", style = MaterialTheme.typography.labelLarge)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlayerToken.entries.chunked(4).forEach { rowTokens ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTokens.forEach { token ->
                                val isSelected = token == selectedToken
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (isSelected) EmeraldFelt else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .clickable { selectedToken = token },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = token.toIcon(),
                                        contentDescription = token.label,
                                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(nameInput, selectedToken) },
                modifier = Modifier.testTag("save_profile_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

fun formatProfileDuration(millis: Long): String {
    if (millis <= 0L) return "0m 00s"
    val totalSeconds = millis / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "${hours}h ${minutes.toString().padStart(2, '0')}m"
        else -> "${minutes}m ${seconds.toString().padStart(2, '0')}s"
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfileScreenPreview() {
    MonopolioTheme {
        ProfileScreen(
            profile = UserProfileStats(
                playerName = "Diego",
                favoriteToken = PlayerToken.CROWN,
                gamesPlayed = 8,
                gamesWon = 5,
                totalPropertiesAccumulated = 42,
                totalPlayTimeMillis = 9_600_000L,
                highestNetWorth = 3850
            ),
            onUpdateProfile = { _, _ -> },
            onResetStats = {},
            onBack = {}
        )
    }
}
