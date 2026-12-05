package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AchievementType
import com.example.model.PlayerAchievementItem
import com.example.model.UiState
import com.example.model.formatArepas
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.EmeraldFelt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.PlayfairFontFamily
import com.example.ui.theme.PrestigeGold
import com.example.ui.theme.PrestigeGoldLight

@Composable
fun AchievementsSidePanelOverlay(
    visible: Boolean,
    achievementsState: UiState<List<PlayerAchievementItem>>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = visible) {
        onDismiss()
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
                    .testTag("achievements_panel_scrim")
            )
        }

        AnimatedVisibility(
            visible = visible,
            enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
            exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            val panelShape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)
            Surface(
                shape = panelShape,
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxHeight()
                    .widthIn(min = 256.dp, max = 304.dp)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                awaitPointerEvent()
                            }
                        }
                    }
                    .testTag("achievements_side_panel")
            ) {
                AchievementsPanelContent(
                    achievementsState = achievementsState,
                    onClose = onDismiss,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

@Composable
fun AchievementsPanelContent(
    achievementsState: UiState<List<PlayerAchievementItem>>,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    maxListHeight: Dp? = null
) {
    Column(
        modifier = modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(PrestigeGold.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = "Logros",
                    tint = PrestigeGold,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Logros",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = PlayfairFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (achievementsState is UiState.Success) {
                    val unlockedCount = achievementsState.data.count { it.unlocked }
                    Text(
                        text = "$unlockedCount de ${achievementsState.data.size} completados",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldFelt,
                        modifier = Modifier.testTag("achievements_count_text")
                    )
                }
            }
            if (onClose != null) {
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("close_achievements_panel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Cerrar panel de logros"
                    )
                }
            }
        }

        when (achievementsState) {
            is UiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = EmeraldFelt, modifier = Modifier.size(28.dp))
                }
            }
            is UiState.Error -> {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonAccent.copy(alpha = 0.1f),
                    border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = achievementsState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonAccent,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            is UiState.Success -> {
                val itemsList = achievementsState.data
                var filterMode by remember { mutableIntStateOf(0) } // 0 = Todos, 1 = Logrados, 2 = Pendientes
                val filteredItems = remember(itemsList, filterMode) {
                    when (filterMode) {
                        1 -> itemsList.filter { it.unlocked }
                        2 -> itemsList.filter { !it.unlocked }
                        else -> itemsList
                    }
                }
                val progress = if (itemsList.isNotEmpty()) {
                    itemsList.count { it.unlocked }.toFloat() / itemsList.size.toFloat()
                } else {
                    0f
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = PrestigeGold,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = filterMode == 0,
                        onClick = { filterMode = 0 },
                        label = { Text("Todos", maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("achievements_filter_all")
                    )
                    FilterChip(
                        selected = filterMode == 1,
                        onClick = { filterMode = 1 },
                        label = { Text("Logrados", maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("achievements_filter_unlocked")
                    )
                    FilterChip(
                        selected = filterMode == 2,
                        onClick = { filterMode = 2 },
                        label = { Text("Faltan", maxLines = 1) },
                        modifier = Modifier.weight(1f).testTag("achievements_filter_locked")
                    )
                }

                val listModifier = if (maxListHeight != null) {
                    Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxListHeight)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                }

                LazyColumn(
                    modifier = listModifier.testTag("achievements_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredItems, key = { it.type.name }) { item ->
                        AchievementItemCard(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun AchievementItemCard(item: PlayerAchievementItem) {
    val containerColor = if (item.unlocked) {
        PrestigeGoldLight.copy(alpha = 0.2f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
    }
    val borderColor = if (item.unlocked) {
        PrestigeGold.copy(alpha = 0.75f)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("achievement_card_${item.type.name}")
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(
                        if (item.unlocked) EmeraldFelt.copy(alpha = 0.16f)
                        else MaterialTheme.colorScheme.surface
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.unlocked) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                    contentDescription = if (item.unlocked) "Logro desbloqueado" else "Logro bloqueado",
                    tint = if (item.unlocked) EmeraldFelt else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.type.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = item.type.category,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
                Text(
                    text = item.type.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.unlocked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Surface(
                            color = EmeraldFelt.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Desbloqueado",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = EmeraldFelt,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        if (item.rewardCashRecord > 0) {
                            Text(
                                text = formatArepas(item.rewardCashRecord),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = PrestigeGold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementUnlockBanner(
    achievement: AchievementType?,
    onOpenPanel: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = achievement != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        achievement?.let { unlocked ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = EmeraldFelt,
                border = BorderStroke(1.2.dp, PrestigeGoldLight),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPanel)
                    .testTag("achievement_unlock_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.EmojiEvents,
                        contentDescription = null,
                        tint = PrestigeGoldLight,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "¡Logro desbloqueado!",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = PrestigeGoldLight
                        )
                        Text(
                            text = unlocked.title,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    TextButton(onClick = onOpenPanel) {
                        Text("Ver", color = PrestigeGoldLight)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Ocultar aviso",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}
