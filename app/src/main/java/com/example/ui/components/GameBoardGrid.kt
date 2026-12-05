package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.BoardData
import com.example.model.*
import com.example.ui.theme.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class GridEdge { TOP, BOTTOM, LEFT, RIGHT }

private const val TILE_WEIGHT = 1f

private fun Modifier.verticalTileText(): Modifier = layout { measurable, constraints ->
    val swappedConstraints = Constraints(
        minWidth = constraints.minHeight,
        maxWidth = constraints.maxHeight,
        minHeight = constraints.minWidth,
        maxHeight = constraints.maxWidth
    )
    val placeable = measurable.measure(swappedConstraints)
    layout(placeable.height, placeable.width) {
        placeable.place(
            x = (placeable.height - placeable.width) / 2,
            y = (placeable.width - placeable.height) / 2
        )
    }
}

private fun resolveBoardThemeForCount(tileCount: Int): BoardTheme {
    return BoardTheme.entries.firstOrNull { it.tileCount == tileCount } ?: BoardTheme.CLASSIC_40
}

private fun cornerWeightFor(theme: BoardTheme): Float = when (theme) {
    BoardTheme.CLASSIC_40 -> 1.45f
    BoardTheme.CARIBE_60 -> 1.55f
    BoardTheme.VENEZUELA_80 -> 1.65f
    BoardTheme.ANDES_LLANOS_100 -> 1.80f
    BoardTheme.PETROLERO_120 -> 1.90f
    BoardTheme.MEGA_150 -> 2.0f
}

/**
 * Calcula las coordenadas normalizadas [0f..1f] del centro de cada casilla [0..39]
 * dentro de la cuadrícula perimetral clásica 11x11.
 */
internal fun tileCenterNormalized(tileIndex: Int): Offset = tileCenterNormalized(tileIndex, 40)

/**
 * Calcula las coordenadas normalizadas [0f..1f] del centro de cada casilla para
 * tableros de 40, 80 o 150 casillas.
 */
internal fun tileCenterNormalized(tileIndex: Int, tileCount: Int): Offset {
    val theme = resolveBoardThemeForCount(tileCount)
    val count = theme.tileCount
    val idx = ((tileIndex % count) + count) % count
    val cw = cornerWeightFor(theme)
    val totalX = 2f * cw + theme.bottomSideCount * TILE_WEIGHT
    val totalY = 2f * cw + theme.leftSideCount * TILE_WEIGHT
    val cornerHalf = cw / 2f
    val farXCornerCenter = totalX - cornerHalf
    val farYCornerCenter = totalY - cornerHalf

    val jail = theme.jailIndex
    val parking = theme.freeParkingIndex
    val goToJail = theme.goToJailIndex

    val (xWeight, yWeight) = when {
        idx == 0 -> farXCornerCenter to farYCornerCenter
        idx in 1 until jail -> (cw + (jail - 1 - idx + 0.5f) * TILE_WEIGHT) to farYCornerCenter
        idx == jail -> cornerHalf to farYCornerCenter
        idx in (jail + 1) until parking -> cornerHalf to (cw + (parking - 1 - idx + 0.5f) * TILE_WEIGHT)
        idx == parking -> cornerHalf to cornerHalf
        idx in (parking + 1) until goToJail -> (cw + (idx - parking - 1 + 0.5f) * TILE_WEIGHT) to cornerHalf
        idx == goToJail -> farXCornerCenter to cornerHalf
        else -> farXCornerCenter to (cw + (idx - goToJail - 1 + 0.5f) * TILE_WEIGHT)
    }
    return Offset(
        x = (xWeight / totalX).coerceIn(0f, 1f),
        y = (yWeight / totalY).coerceIn(0f, 1f)
    )
}

/**
 * Calcula el punto de anclaje normalizado [0f..1f] sobre la franja de color interior
 * de cada propiedad para posicionar las insignias de casas y hoteles.
 */
internal fun tileBadgeAnchorNormalized(tileIndex: Int, tileCount: Int = 40): Offset {
    val theme = resolveBoardThemeForCount(tileCount)
    val count = theme.tileCount
    val idx = ((tileIndex % count) + count) % count
    val cw = cornerWeightFor(theme)
    val totalX = 2f * cw + theme.bottomSideCount * TILE_WEIGHT
    val totalY = 2f * cw + theme.leftSideCount * TILE_WEIGHT
    val bandInset = 0.14f
    val jail = theme.jailIndex
    val parking = theme.freeParkingIndex
    val goToJail = theme.goToJailIndex

    val (xWeight, yWeight) = when {
        idx in 1 until jail -> (cw + (jail - 1 - idx + 0.5f) * TILE_WEIGHT) to (totalY - cw + bandInset)
        idx in (jail + 1) until parking -> (cw - bandInset) to (cw + (parking - 1 - idx + 0.5f) * TILE_WEIGHT)
        idx in (parking + 1) until goToJail -> (cw + (idx - parking - 1 + 0.5f) * TILE_WEIGHT) to (cw - bandInset)
        idx in (goToJail + 1) until count -> (totalX - cw + bandInset) to (cw + (idx - goToJail - 1 + 0.5f) * TILE_WEIGHT)
        else -> return tileCenterNormalized(idx, count)
    }
    return Offset(
        x = (xWeight / totalX).coerceIn(0f, 1f),
        y = (yWeight / totalY).coerceIn(0f, 1f)
    )
}

/**
 * Tablero de juego tipo cuadrícula perimetral adaptable para 40, 80 y 150 casillas,
 * con desplazamiento animado en 3D de fichas mediante [Animatable].
 */
@Composable
fun GameBoardGrid(
    tiles: List<BoardTile>,
    players: List<Player> = emptyList(),
    onTileClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
    boardTheme: BoardTheme = resolveBoardThemeForCount(tiles.size),
    powerSavingMode: Boolean = false,
    currentPlayerId: String? = null,
    onTokenAnimatingChanged: (Boolean) -> Unit = {},
    onMovingFocusChanged: (isFocusing: Boolean, normalizedCenter: Offset?) -> Unit = { _, _ -> },
    centerContent: @Composable BoxScope.() -> Unit = {}
) {
    if (tiles.size < 40) return

    val cornerWeight = remember(boardTheme) { cornerWeightFor(boardTheme) }
    val totalXWeight = remember(boardTheme, cornerWeight) {
        2f * cornerWeight + boardTheme.bottomSideCount * TILE_WEIGHT
    }
    val totalYWeight = remember(boardTheme, cornerWeight) {
        2f * cornerWeight + boardTheme.leftSideCount * TILE_WEIGHT
    }
    val boardAspectRatio = remember(totalXWeight, totalYWeight) { totalXWeight / totalYWeight }

    val frameColors = remember(boardTheme) {
        when (boardTheme) {
            BoardTheme.CLASSIC_40 -> listOf(Color(0xFF33453D), BoardBorder, Color(0xFF161F1B))
            BoardTheme.CARIBE_60 -> listOf(Color(0xFF0E4D5C), Color(0xFF093640), Color(0xFF052026))
            BoardTheme.VENEZUELA_80 -> listOf(Color(0xFF5A3327), Color(0xFF3E2219), Color(0xFF27130D))
            BoardTheme.ANDES_LLANOS_100 -> listOf(Color(0xFF2B4C2B), Color(0xFF1E361E), Color(0xFF112011))
            BoardTheme.PETROLERO_120 -> listOf(Color(0xFF4A3728), Color(0xFF302319), Color(0xFF1A130D))
            BoardTheme.MEGA_150 -> listOf(Color(0xFF1F425E), Color(0xFF142B3E), Color(0xFF0A1722))
        }
    }

    val jail = boardTheme.jailIndex
    val parking = boardTheme.freeParkingIndex
    val goToJail = boardTheme.goToJailIndex

    val boardShape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .aspectRatio(boardAspectRatio)
            .then(
                if (powerSavingMode) {
                    Modifier
                } else {
                    Modifier.shadow(elevation = 10.dp, shape = boardShape, clip = false)
                }
            )
            .clip(boardShape)
            .background(
                if (powerSavingMode) {
                    Brush.linearGradient(listOf(BoardBorder, BoardBorder))
                } else {
                    Brush.linearGradient(colors = frameColors)
                }
            )
            .border(
                width = 1.2.dp,
                color = if (powerSavingMode) BoardBorder else PrestigeGold.copy(alpha = 0.55f),
                shape = boardShape
            )
            .padding(2.5.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val boardWidthPx = constraints.maxWidth.toFloat()
            val boardHeightPx = constraints.maxHeight.toFloat()
            val tokenSize = when {
                boardTheme.tileCount <= 40 -> (maxWidth * 0.06f).coerceIn(15.dp, 26.dp)
                boardTheme.tileCount <= 60 -> (maxWidth * 0.048f).coerceIn(13.dp, 22.dp)
                boardTheme.tileCount <= 80 -> (maxWidth * 0.038f).coerceIn(11.dp, 19.dp)
                boardTheme.tileCount <= 100 -> (maxWidth * 0.032f).coerceIn(10.dp, 17.dp)
                boardTheme.tileCount <= 120 -> (maxWidth * 0.029f).coerceIn(9.dp, 15.dp)
                else -> (maxWidth * 0.026f).coerceIn(8.dp, 14.dp)
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Fila superior: Parking -> (parking+1 .. goToJail-1) -> GNB
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(cornerWeight)
                ) {
                    GridTileRouter(
                        tile = tiles[parking],
                        players = players,
                        edge = GridEdge.TOP,
                        boardTheme = boardTheme,
                        powerSavingMode = powerSavingMode,
                        onClick = { onTileClick(parking) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    )
                    for (index in (parking + 1) until goToJail) {
                        GridTileRouter(
                            tile = tiles[index],
                            players = players,
                            edge = GridEdge.TOP,
                            boardTheme = boardTheme,
                            powerSavingMode = powerSavingMode,
                            onClick = { onTileClick(index) },
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(TILE_WEIGHT)
                        )
                    }
                    GridTileRouter(
                        tile = tiles[goToJail],
                        players = players,
                        edge = GridEdge.TOP,
                        boardTheme = boardTheme,
                        powerSavingMode = powerSavingMode,
                        onClick = { onTileClick(goToJail) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    )
                }

                // Sección central: Columna izquierda + Área central + Columna derecha
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(boardTheme.leftSideCount.toFloat())
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    ) {
                        for (index in (parking - 1) downTo (jail + 1)) {
                            GridTileRouter(
                                tile = tiles[index],
                                players = players,
                                edge = GridEdge.LEFT,
                                boardTheme = boardTheme,
                                powerSavingMode = powerSavingMode,
                                onClick = { onTileClick(index) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(TILE_WEIGHT)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(boardTheme.bottomSideCount.toFloat()),
                        content = centerContent
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    ) {
                        for (index in (goToJail + 1) until boardTheme.tileCount) {
                            GridTileRouter(
                                tile = tiles[index],
                                players = players,
                                edge = GridEdge.RIGHT,
                                boardTheme = boardTheme,
                                powerSavingMode = powerSavingMode,
                                onClick = { onTileClick(index) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(TILE_WEIGHT)
                            )
                        }
                    }
                }

                // Fila inferior: El Helicoide <- (jail-1 .. 1) <- Salida
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(cornerWeight)
                ) {
                    GridTileRouter(
                        tile = tiles[jail],
                        players = players,
                        edge = GridEdge.BOTTOM,
                        boardTheme = boardTheme,
                        powerSavingMode = powerSavingMode,
                        onClick = { onTileClick(jail) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    )
                    for (index in (jail - 1) downTo 1) {
                        GridTileRouter(
                            tile = tiles[index],
                            players = players,
                            edge = GridEdge.BOTTOM,
                            boardTheme = boardTheme,
                            powerSavingMode = powerSavingMode,
                            onClick = { onTileClick(index) },
                            modifier = Modifier
                                .fillMaxHeight()
                                .weight(TILE_WEIGHT)
                        )
                    }
                    GridTileRouter(
                        tile = tiles[0],
                        players = players,
                        edge = GridEdge.BOTTOM,
                        boardTheme = boardTheme,
                        powerSavingMode = powerSavingMode,
                        onClick = { onTileClick(0) },
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(cornerWeight)
                    )
                }
            }
            PropertyBuildingBadgesOverlay(
                tiles = tiles,
                boardTheme = boardTheme,
                boardWidthPx = boardWidthPx,
                boardHeightPx = boardHeightPx,
                powerSavingMode = powerSavingMode
            )
            AnimatedBoardTokensOverlay(
                players = players,
                boardTheme = boardTheme,
                boardWidthPx = boardWidthPx,
                boardHeightPx = boardHeightPx,
                tokenSize = tokenSize,
                powerSavingMode = powerSavingMode,
                currentPlayerId = currentPlayerId,
                onTokenAnimatingChanged = onTokenAnimatingChanged,
                onMovingFocusChanged = onMovingFocusChanged
            )
        }
    }
}

@Composable
private fun GridTileRouter(
    tile: BoardTile,
    players: List<Player>,
    edge: GridEdge,
    boardTheme: BoardTheme,
    powerSavingMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val owner = tile.ownerId?.let { id -> players.firstOrNull { it.id == id } }

    when (tile.type) {
        TileType.GO, TileType.JAIL, TileType.FREE_PARKING, TileType.GO_TO_JAIL -> {
            SpecialCornerCell(
                tile = tile,
                boardTheme = boardTheme,
                onClick = onClick,
                modifier = modifier
            )
        }
        TileType.PROPERTY -> {
            PropertyGridCell(
                tile = tile,
                owner = owner,
                edge = edge,
                boardTheme = boardTheme,
                powerSavingMode = powerSavingMode,
                onClick = onClick,
                modifier = modifier
            )
        }
        TileType.CHANCE, TileType.COMMUNITY_CHEST, TileType.TAX, TileType.RAILROAD, TileType.UTILITY -> {
            EventOrServiceGridCell(
                tile = tile,
                owner = owner,
                edge = edge,
                boardTheme = boardTheme,
                powerSavingMode = powerSavingMode,
                onClick = onClick,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SpecialCornerCell(
    tile: BoardTile,
    boardTheme: BoardTheme,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when (tile.type) {
        TileType.GO -> Color(0xFFE8F5E9)
        TileType.JAIL -> Color(0xFFFFF3E0)
        TileType.FREE_PARKING -> Color(0xFFE3F2FD)
        TileType.GO_TO_JAIL -> Color(0xFFFFEBEE)
        else -> BoardCream
    }
    val (icon, tint) = when (tile.type) {
        TileType.GO -> Icons.Filled.ArrowBack to GroupGreen
        TileType.JAIL -> Icons.Filled.Lock to GroupOrange
        TileType.FREE_PARKING -> Icons.Filled.LocalParking to GroupDarkBlue
        TileType.GO_TO_JAIL -> Icons.Filled.Shield to CrimsonAccent
        else -> Icons.Filled.Star to InkCharcoal
    }
    val iconSize = when {
        boardTheme.tileCount <= 40 -> 16.dp
        boardTheme.tileCount <= 60 -> 13.dp
        boardTheme.tileCount <= 80 -> 11.dp
        boardTheme.tileCount <= 100 -> 9.5.dp
        boardTheme.tileCount <= 120 -> 9.dp
        else -> 8.dp
    }
    val labelSize = when {
        boardTheme.tileCount <= 40 -> 7.sp
        boardTheme.tileCount <= 60 -> 5.8.sp
        boardTheme.tileCount <= 80 -> 5.sp
        boardTheme.tileCount <= 100 -> 4.5.sp
        boardTheme.tileCount <= 120 -> 4.2.sp
        else -> 3.8.sp
    }

    Box(
        modifier = modifier
            .background(bgColor)
            .border(0.5.dp, BoardBorder)
            .clickable(onClick = onClick)
            .testTag("board_tile_${tile.index}")
            .padding(1.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = tile.name, tint = tint, modifier = Modifier.size(iconSize))
            Text(
                text = tile.shortName,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = labelSize, fontWeight = FontWeight.Bold),
                color = InkCharcoal,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Clip
            )
        }
    }
}

@Composable
private fun PropertyGridCell(
    tile: BoardTile,
    owner: Player?,
    edge: GridEdge,
    boardTheme: BoardTheme,
    powerSavingMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val targetBg = when {
        tile.isMortgaged -> Color(0xFFDAD5CA)
        owner != null -> lerp(BoardIvory, owner.color, 0.38f)
        else -> BoardIvory
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (powerSavingMode) snap() else tween(durationMillis = 420),
        label = "tile_owner_bg_${tile.index}"
    )

    val purchaseFlipY = remember(tile.index) { Animatable(0f) }
    val purchaseScale = remember(tile.index) { Animatable(1f) }
    var prevOwnerId by remember(tile.index) { mutableStateOf(owner?.id) }
    val density = LocalDensity.current

    LaunchedEffect(owner?.id, powerSavingMode) {
        val currentOwnerId = owner?.id
        if (currentOwnerId != null && prevOwnerId != currentOwnerId) {
            if (!powerSavingMode) {
                coroutineScope {
                    launch {
                        purchaseFlipY.snapTo(-26f)
                        purchaseFlipY.animateTo(
                            targetValue = 0f,
                            animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                        )
                    }
                    launch {
                        purchaseScale.snapTo(1.12f)
                        purchaseScale.animateTo(
                            targetValue = 1f,
                            animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
                        )
                    }
                }
            }
        }
        prevOwnerId = currentOwnerId
    }

    val tileBrush = if (!powerSavingMode && owner != null && !tile.isMortgaged) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(animatedBg, Color.White, 0.16f),
                animatedBg,
                lerp(animatedBg, owner.color, 0.2f)
            )
        )
    } else {
        Brush.verticalGradient(listOf(animatedBg, animatedBg))
    }

    val borderColor = when {
        owner != null && tile.isMortgaged -> owner.color.copy(alpha = 0.65f)
        owner != null -> owner.color.copy(alpha = 0.92f)
        else -> BoardBorder.copy(alpha = 0.7f)
    }
    val borderWidth = if (owner != null) {
        if (boardTheme.tileCount >= 100) 1.dp else 1.6.dp
    } else {
        0.4.dp
    }
    val bandThickness = when {
        boardTheme.tileCount <= 40 -> 9.dp
        boardTheme.tileCount <= 60 -> 6.5.dp
        boardTheme.tileCount <= 80 -> 5.dp
        boardTheme.tileCount <= 100 -> 4.dp
        boardTheme.tileCount <= 120 -> 3.5.dp
        else -> 3.dp
    }
    val contentOffset = when {
        boardTheme.tileCount <= 40 -> 10.dp
        boardTheme.tileCount <= 60 -> 7.dp
        boardTheme.tileCount <= 80 -> 5.5.dp
        boardTheme.tileCount <= 100 -> 4.5.dp
        boardTheme.tileCount <= 120 -> 4.dp
        else -> 3.3.dp
    }
    val nameFontSize = when {
        boardTheme.tileCount <= 40 -> 6.5.sp
        boardTheme.tileCount <= 60 -> 5.2.sp
        boardTheme.tileCount <= 80 -> 4.3.sp
        boardTheme.tileCount <= 100 -> 3.8.sp
        boardTheme.tileCount <= 120 -> 3.4.sp
        else -> 3.0.sp
    }
    val priceFontSize = when {
        boardTheme.tileCount <= 40 -> 5.8.sp
        boardTheme.tileCount <= 60 -> 4.5.sp
        boardTheme.tileCount <= 80 -> 3.8.sp
        boardTheme.tileCount <= 100 -> 3.2.sp
        boardTheme.tileCount <= 120 -> 2.9.sp
        else -> 2.5.sp
    }
    val isDenseBoard = boardTheme.tileCount >= 100
    val useVerticalRadialText = isDenseBoard && (edge == GridEdge.TOP || edge == GridEdge.BOTTOM)

    Box(
        modifier = modifier
            .graphicsLayer {
                cameraDistance = 12f * density.density
                rotationY = purchaseFlipY.value
                scaleX = purchaseScale.value
                scaleY = purchaseScale.value
            }
            .background(tileBrush)
            .border(borderWidth, borderColor)
            .clickable(onClick = onClick)
            .testTag("board_tile_${tile.index}")
    ) {
        val bandModifier = when (edge) {
            GridEdge.BOTTOM -> Modifier.fillMaxWidth().height(bandThickness).align(Alignment.TopCenter)
            GridEdge.TOP -> Modifier.fillMaxWidth().height(bandThickness).align(Alignment.BottomCenter)
            GridEdge.LEFT -> Modifier.fillMaxHeight().width(bandThickness).align(Alignment.CenterEnd)
            GridEdge.RIGHT -> Modifier.fillMaxHeight().width(bandThickness).align(Alignment.CenterStart)
        }

        Box(
            modifier = bandModifier
                .background(tile.group.color)
                .border(0.3.dp, BoardBorder.copy(alpha = 0.4f))
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (edge == GridEdge.BOTTOM) contentOffset else 0.5.dp,
                    bottom = if (edge == GridEdge.TOP) contentOffset else 0.5.dp,
                    start = if (edge == GridEdge.RIGHT) contentOffset else 0.5.dp,
                    end = if (edge == GridEdge.LEFT) contentOffset else 0.5.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = if (useVerticalRadialText) {
                    Modifier
                        .verticalTileText()
                        .graphicsLayer { rotationZ = -90f }
                } else {
                    Modifier.fillMaxSize()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tile.shortName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = nameFontSize,
                        lineHeight = nameFontSize * 1.08f,
                        fontWeight = if (owner != null) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = InkCharcoal,
                    textAlign = TextAlign.Center,
                    softWrap = !isDenseBoard,
                    maxLines = if (boardTheme == BoardTheme.CLASSIC_40) 2 else 1,
                    overflow = if (isDenseBoard) TextOverflow.Ellipsis else TextOverflow.Clip
                )
                Text(
                    text = if (tile.isMortgaged) "HIP" else formatArepasCompact(tile.price),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = priceFontSize,
                        lineHeight = priceFontSize * 1.05f,
                        fontWeight = FontWeight.Bold
                    ),
                    color = when {
                        tile.isMortgaged -> CrimsonAccent
                        owner != null -> InkCharcoal.copy(alpha = 0.85f)
                        else -> MutedSage
                    },
                    softWrap = false,
                    maxLines = 1
                )
            }
        }

        if (owner != null) {
            val dotSize = when {
                boardTheme.tileCount <= 40 -> 7.dp
                boardTheme.tileCount <= 60 -> 5.5.dp
                boardTheme.tileCount <= 80 -> 4.5.dp
                boardTheme.tileCount <= 120 -> 3.5.dp
                else -> 3.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(lerp(owner.color, Color.White, 0.35f), owner.color)
                        )
                    )
                    .border(0.5.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun EventOrServiceGridCell(
    tile: BoardTile,
    owner: Player?,
    edge: GridEdge,
    boardTheme: BoardTheme,
    powerSavingMode: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val baseBg = when (tile.type) {
        TileType.CHANCE -> Color(0xFFFFF8E1)
        TileType.COMMUNITY_CHEST -> Color(0xFFE8EAF6)
        TileType.TAX -> Color(0xFFFCE4EC)
        else -> BoardIvory
    }
    val targetBg = when {
        tile.isMortgaged -> Color(0xFFDAD5CA)
        owner != null -> lerp(baseBg, owner.color, 0.38f)
        else -> baseBg
    }
    val animatedBg by animateColorAsState(
        targetValue = targetBg,
        animationSpec = if (powerSavingMode) snap() else tween(durationMillis = 420),
        label = "service_owner_bg_${tile.index}"
    )

    val purchaseFlipY = remember(tile.index) { Animatable(0f) }
    val purchaseScale = remember(tile.index) { Animatable(1f) }
    var prevOwnerId by remember(tile.index) { mutableStateOf(owner?.id) }
    val density = LocalDensity.current

    LaunchedEffect(owner?.id, powerSavingMode) {
        val currentOwnerId = owner?.id
        if (currentOwnerId != null && prevOwnerId != currentOwnerId && !powerSavingMode) {
            coroutineScope {
                launch {
                    purchaseFlipY.snapTo(-26f)
                    purchaseFlipY.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                launch {
                    purchaseScale.snapTo(1.12f)
                    purchaseScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium)
                    )
                }
            }
        }
        prevOwnerId = currentOwnerId
    }

    val tileBrush = if (!powerSavingMode && owner != null && !tile.isMortgaged) {
        Brush.verticalGradient(
            colors = listOf(
                lerp(animatedBg, Color.White, 0.16f),
                animatedBg,
                lerp(animatedBg, owner.color, 0.2f)
            )
        )
    } else {
        Brush.verticalGradient(listOf(animatedBg, animatedBg))
    }

    val borderColor = when {
        owner != null && tile.isMortgaged -> owner.color.copy(alpha = 0.65f)
        owner != null -> owner.color.copy(alpha = 0.92f)
        else -> BoardBorder.copy(alpha = 0.7f)
    }
    val borderWidth = if (owner != null) {
        if (boardTheme.tileCount >= 100) 1.dp else 1.6.dp
    } else {
        0.4.dp
    }
    val iconSize = when {
        boardTheme.tileCount <= 40 -> 12.dp
        boardTheme.tileCount <= 60 -> 9.5.dp
        boardTheme.tileCount <= 80 -> 8.dp
        boardTheme.tileCount <= 120 -> 5.5.dp
        else -> 4.5.dp
    }
    val nameFontSize = when {
        boardTheme.tileCount <= 40 -> 6.5.sp
        boardTheme.tileCount <= 60 -> 5.sp
        boardTheme.tileCount <= 80 -> 4.2.sp
        boardTheme.tileCount <= 100 -> 3.6.sp
        boardTheme.tileCount <= 120 -> 3.3.sp
        else -> 2.9.sp
    }
    val priceFontSize = when {
        boardTheme.tileCount <= 40 -> 5.8.sp
        boardTheme.tileCount <= 60 -> 4.5.sp
        boardTheme.tileCount <= 80 -> 3.8.sp
        boardTheme.tileCount <= 100 -> 3.1.sp
        boardTheme.tileCount <= 120 -> 2.8.sp
        else -> 2.5.sp
    }
    val isDenseBoard = boardTheme.tileCount >= 100
    val useVerticalRadialText = isDenseBoard && (edge == GridEdge.TOP || edge == GridEdge.BOTTOM)

    val isElectric = tile.name.contains("Corpoelec", ignoreCase = true) ||
        tile.name.contains("Eléctric", ignoreCase = true) ||
        tile.name.contains("Guri", ignoreCase = true) ||
        tile.name.contains("Planta", ignoreCase = true) ||
        tile.index == 12

    Box(
        modifier = modifier
            .graphicsLayer {
                cameraDistance = 12f * density.density
                rotationY = purchaseFlipY.value
                scaleX = purchaseScale.value
                scaleY = purchaseScale.value
            }
            .background(tileBrush)
            .border(borderWidth, borderColor)
            .clickable(onClick = onClick)
            .testTag("board_tile_${tile.index}")
            .padding(0.5.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isDenseBoard) {
            Column(
                modifier = if (useVerticalRadialText) {
                    Modifier
                        .verticalTileText()
                        .graphicsLayer { rotationZ = -90f }
                } else {
                    Modifier.fillMaxSize()
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    when (tile.type) {
                        TileType.CHANCE -> Icon(Icons.Filled.HelpOutline, contentDescription = tile.name, tint = GroupOrange, modifier = Modifier.size(iconSize))
                        TileType.COMMUNITY_CHEST -> Icon(Icons.Filled.Inventory2, contentDescription = tile.name, tint = GroupDarkBlue, modifier = Modifier.size(iconSize))
                        TileType.RAILROAD -> Icon(Icons.Filled.Train, contentDescription = tile.name, tint = GroupRailroad, modifier = Modifier.size(iconSize))
                        TileType.UTILITY -> Icon(
                            if (isElectric) Icons.Filled.Bolt else Icons.Filled.WaterDrop,
                            contentDescription = tile.name,
                            tint = PrestigeGold,
                            modifier = Modifier.size(iconSize)
                        )
                        TileType.TAX -> Icon(Icons.Filled.LocalPolice, contentDescription = tile.name, tint = CrimsonAccent, modifier = Modifier.size(iconSize))
                        else -> {}
                    }
                    Text(
                        text = tile.shortName,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = nameFontSize,
                            lineHeight = nameFontSize * 1.06f,
                            fontWeight = if (owner != null) FontWeight.Bold else FontWeight.SemiBold
                        ),
                        color = InkCharcoal,
                        textAlign = TextAlign.Center,
                        softWrap = false,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (tile.price > 0) {
                    Text(
                        text = if (tile.isMortgaged) "HIP" else formatArepasCompact(tile.price),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = priceFontSize,
                            lineHeight = priceFontSize * 1.04f,
                            fontWeight = FontWeight.Bold
                        ),
                        color = when {
                            tile.isMortgaged -> CrimsonAccent
                            owner != null -> InkCharcoal.copy(alpha = 0.85f)
                            else -> MutedSage
                        },
                        softWrap = false,
                        maxLines = 1
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                when (tile.type) {
                    TileType.CHANCE -> Icon(Icons.Filled.HelpOutline, contentDescription = tile.name, tint = GroupOrange, modifier = Modifier.size(iconSize))
                    TileType.COMMUNITY_CHEST -> Icon(Icons.Filled.Inventory2, contentDescription = tile.name, tint = GroupDarkBlue, modifier = Modifier.size(iconSize))
                    TileType.RAILROAD -> Icon(Icons.Filled.Train, contentDescription = tile.name, tint = GroupRailroad, modifier = Modifier.size(iconSize))
                    TileType.UTILITY -> Icon(
                        if (isElectric) Icons.Filled.Bolt else Icons.Filled.WaterDrop,
                        contentDescription = tile.name,
                        tint = PrestigeGold,
                        modifier = Modifier.size(iconSize)
                    )
                    TileType.TAX -> Icon(Icons.Filled.LocalPolice, contentDescription = tile.name, tint = CrimsonAccent, modifier = Modifier.size(iconSize))
                    else -> {}
                }
                Text(
                    text = tile.shortName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = nameFontSize,
                        lineHeight = nameFontSize * 1.12f,
                        fontWeight = if (owner != null) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = InkCharcoal,
                    textAlign = TextAlign.Center,
                    maxLines = if (boardTheme == BoardTheme.CLASSIC_40) 2 else 1,
                    overflow = TextOverflow.Clip
                )
                if (tile.price > 0) {
                    Text(
                        text = if (tile.isMortgaged) "HIP" else formatArepasCompact(tile.price),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = priceFontSize,
                            fontWeight = FontWeight.Bold
                        ),
                        color = when {
                            tile.isMortgaged -> CrimsonAccent
                            owner != null -> InkCharcoal.copy(alpha = 0.85f)
                            else -> MutedSage
                        },
                        maxLines = 1
                    )
                }
            }
        }

        if (owner != null) {
            val dotSize = when {
                boardTheme.tileCount <= 40 -> 7.dp
                boardTheme.tileCount <= 60 -> 5.5.dp
                boardTheme.tileCount <= 80 -> 4.5.dp
                boardTheme.tileCount <= 120 -> 3.5.dp
                else -> 3.dp
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(1.dp)
                    .size(dotSize)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(lerp(owner.color, Color.White, 0.35f), owner.color)
                        )
                    )
                    .border(0.5.dp, Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun PropertyBuildingBadgesOverlay(
    tiles: List<BoardTile>,
    boardTheme: BoardTheme,
    boardWidthPx: Float,
    boardHeightPx: Float,
    powerSavingMode: Boolean
) {
    val builtProperties = remember(tiles) {
        tiles.filter { it.type == TileType.PROPERTY && it.houses > 0 }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        builtProperties.forEach { tile ->
            key(tile.index) {
                PropertyBuildingBadge(
                    tile = tile,
                    boardTheme = boardTheme,
                    boardWidthPx = boardWidthPx,
                    boardHeightPx = boardHeightPx,
                    powerSavingMode = powerSavingMode
                )
            }
        }
    }
}

@Composable
private fun PropertyBuildingBadge(
    tile: BoardTile,
    boardTheme: BoardTheme,
    boardWidthPx: Float,
    boardHeightPx: Float,
    powerSavingMode: Boolean
) {
    val property = remember(tile) { tile.toProperty() }
    val isHotel = property.hasHotel
    val count = if (isHotel) property.hotelCount else property.houseCount
    if (count <= 0) return

    val anchor = remember(tile.index, boardTheme.tileCount) {
        tileBadgeAnchorNormalized(tile.index, boardTheme.tileCount)
    }
    val popScale = remember(tile.index) { Animatable(0.6f) }
    val flipX = remember(tile.index) { Animatable(0f) }

    LaunchedEffect(tile.houses, powerSavingMode) {
        if (powerSavingMode) {
            popScale.snapTo(1f)
            flipX.snapTo(0f)
        } else {
            coroutineScope {
                launch {
                    popScale.snapTo(0.72f)
                    popScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.44f, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    flipX.snapTo(-40f)
                    flipX.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
            }
        }
    }

    val density = LocalDensity.current
    val badgeWidth = when {
        boardTheme.tileCount <= 40 -> 22.dp
        boardTheme.tileCount <= 60 -> 18.dp
        boardTheme.tileCount <= 80 -> 15.dp
        boardTheme.tileCount <= 120 -> 12.dp
        else -> 10.dp
    }
    val badgeHeight = when {
        boardTheme.tileCount <= 40 -> 13.dp
        boardTheme.tileCount <= 60 -> 11.dp
        boardTheme.tileCount <= 80 -> 9.dp
        boardTheme.tileCount <= 120 -> 7.5.dp
        else -> 6.5.dp
    }
    val badgeWidthPx = with(density) { badgeWidth.toPx() }
    val badgeHeightPx = with(density) { badgeHeight.toPx() }

    val badgeColor = if (isHotel) CrimsonAccent else GroupGreen
    val borderColor = if (isHotel) PrestigeGoldLight else Color.White
    val buildingIcon = if (isHotel) Icons.Filled.Apartment else Icons.Filled.Home
    val description = if (isHotel) {
        "$count hotel en ${tile.name}"
    } else {
        "$count ${if (count == 1) "casa" else "casas"} en ${tile.name}"
    }
    val pillShape = RoundedCornerShape(999.dp)

    Row(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (anchor.x * boardWidthPx - badgeWidthPx / 2f).roundToInt(),
                    y = (anchor.y * boardHeightPx - badgeHeightPx / 2f).roundToInt()
                )
            }
            .size(width = badgeWidth, height = badgeHeight)
            .graphicsLayer {
                cameraDistance = 10f * density.density
                rotationX = flipX.value
                scaleX = popScale.value
                scaleY = popScale.value
            }
            .then(
                if (powerSavingMode) {
                    Modifier
                } else {
                    Modifier.shadow(elevation = 3.dp, shape = pillShape)
                }
            )
            .clip(pillShape)
            .background(
                if (powerSavingMode) {
                    Brush.verticalGradient(listOf(badgeColor, badgeColor))
                } else {
                    Brush.verticalGradient(
                        colors = listOf(lerp(badgeColor, Color.White, 0.22f), badgeColor, lerp(badgeColor, Color.Black, 0.18f))
                    )
                }
            )
            .border(0.8.dp, borderColor, pillShape)
            .padding(horizontal = if (boardTheme == BoardTheme.CLASSIC_40) 3.dp else 1.5.dp)
            .testTag("property_badge_${tile.index}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = buildingIcon,
            contentDescription = description,
            tint = Color.White,
            modifier = Modifier.size(if (boardTheme == BoardTheme.CLASSIC_40) 9.dp else 5.5.dp)
        )
        Spacer(Modifier.width(1.dp))
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = when {
                    boardTheme.tileCount <= 40 -> 8.sp
                    boardTheme.tileCount <= 60 -> 7.sp
                    boardTheme.tileCount <= 80 -> 6.sp
                    boardTheme.tileCount <= 120 -> 5.sp
                    else -> 4.5.sp
                },
                lineHeight = 8.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = Color.White,
            maxLines = 1
        )
    }
}

private data class TokenTrailMarker(
    val id: Long,
    val tileIndex: Int,
    val color: Color,
    val isLanding: Boolean
)

@Composable
private fun AnimatedBoardTokensOverlay(
    players: List<Player>,
    boardTheme: BoardTheme,
    boardWidthPx: Float,
    boardHeightPx: Float,
    tokenSize: Dp,
    powerSavingMode: Boolean,
    currentPlayerId: String?,
    onTokenAnimatingChanged: (Boolean) -> Unit,
    onMovingFocusChanged: (isFocusing: Boolean, normalizedCenter: Offset?) -> Unit
) {
    val activePlayers = remember(players) { players.filter { !it.isEliminated } }
    val tileCount = boardTheme.tileCount
    val groupedByTile = remember(activePlayers, tileCount) {
        activePlayers.groupBy { ((it.position % tileCount) + tileCount) % tileCount }
    }
    val movingPlayerIds = remember { mutableStateMapOf<String, Boolean>() }
    val movingPlayerPositions = remember { mutableStateMapOf<String, Offset>() }
    val trailMarkers = remember { mutableStateListOf<TokenTrailMarker>() }
    var nextMarkerId by remember { mutableLongStateOf(0L) }

    val isAnyMoving = movingPlayerIds.values.any { it }
    LaunchedEffect(isAnyMoving) {
        onTokenAnimatingChanged(isAnyMoving)
    }

    val focusedPos = movingPlayerPositions[currentPlayerId]
        ?: movingPlayerPositions.values.firstOrNull()
    val hasMovingFocus = movingPlayerPositions.isNotEmpty()
    LaunchedEffect(hasMovingFocus, focusedPos) {
        onMovingFocusChanged(hasMovingFocus, focusedPos)
    }

    LaunchedEffect(activePlayers.map { it.id }) {
        val activeIds = activePlayers.map { it.id }.toSet()
        movingPlayerIds.keys.toList().forEach { id ->
            if (id !in activeIds) movingPlayerIds.remove(id)
        }
        movingPlayerPositions.keys.toList().forEach { id ->
            if (id !in activeIds) movingPlayerPositions.remove(id)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onTokenAnimatingChanged(false)
            onMovingFocusChanged(false, null)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (!powerSavingMode) {
            trailMarkers.forEach { marker ->
                key(marker.id) {
                    TokenTrailEffect(
                        marker = marker,
                        boardTileCount = tileCount,
                        boardWidthPx = boardWidthPx,
                        boardHeightPx = boardHeightPx,
                        tokenSize = tokenSize,
                        onFinished = { trailMarkers.removeAll { it.id == marker.id } }
                    )
                }
            }
        }

        activePlayers.forEach { player ->
            key(player.id) {
                val safePos = ((player.position % tileCount) + tileCount) % tileCount
                val peers = groupedByTile[safePos].orEmpty()
                val slotIndex = peers.indexOfFirst { it.id == player.id }.coerceAtLeast(0)
                val clusterCount = peers.size.coerceAtLeast(1)

                AnimatedPlayerToken(
                    player = player,
                    boardTheme = boardTheme,
                    boardWidthPx = boardWidthPx,
                    boardHeightPx = boardHeightPx,
                    tokenSize = tokenSize,
                    slotIndex = slotIndex,
                    clusterCount = clusterCount,
                    isActiveTurn = player.id == currentPlayerId,
                    powerSavingMode = powerSavingMode,
                    onMovingChanged = { moving ->
                        movingPlayerIds[player.id] = moving
                        if (!moving) movingPlayerPositions.remove(player.id)
                    },
                    onMovingPosition = { pos ->
                        if (pos != null) {
                            movingPlayerPositions[player.id] = pos
                        } else {
                            movingPlayerPositions.remove(player.id)
                        }
                    },
                    onStepTile = { tileIndex, isLanding ->
                        if (!powerSavingMode) {
                            val id = ++nextMarkerId
                            trailMarkers.add(
                                TokenTrailMarker(
                                    id = id,
                                    tileIndex = tileIndex,
                                    color = player.color,
                                    isLanding = isLanding
                                )
                            )
                            if (trailMarkers.size > 18) {
                                trailMarkers.removeAt(0)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun TokenTrailEffect(
    marker: TokenTrailMarker,
    boardTileCount: Int,
    boardWidthPx: Float,
    boardHeightPx: Float,
    tokenSize: Dp,
    onFinished: () -> Unit
) {
    val progress = remember(marker.id) { Animatable(0f) }
    val center = remember(marker.tileIndex, boardTileCount) {
        tileCenterNormalized(marker.tileIndex, boardTileCount)
    }

    LaunchedEffect(marker.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (marker.isLanding) 420 else 320,
                easing = FastOutSlowInEasing
            )
        )
        onFinished()
    }

    val density = LocalDensity.current
    val baseRadiusPx = with(density) { (tokenSize * if (marker.isLanding) 1.05f else 0.72f).toPx() }
    val p = progress.value
    val alpha = (1f - p).coerceIn(0f, 1f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val pos = Offset(center.x * boardWidthPx, center.y * boardHeightPx)
        if (marker.isLanding) {
            val radius = baseRadiusPx * (0.55f + 0.85f * p)
            drawCircle(
                color = marker.color.copy(alpha = 0.25f * alpha),
                radius = radius * 0.8f,
                center = pos
            )
            drawCircle(
                color = marker.color.copy(alpha = 0.75f * alpha),
                radius = radius,
                center = pos,
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = baseRadiusPx * 0.16f)
            )
        } else {
            val radius = baseRadiusPx * (0.65f + 0.25f * p)
            drawCircle(
                color = marker.color.copy(alpha = 0.32f * alpha),
                radius = radius,
                center = pos
            )
        }
    }
}

@Composable
private fun AnimatedPlayerToken(
    player: Player,
    boardTheme: BoardTheme,
    boardWidthPx: Float,
    boardHeightPx: Float,
    tokenSize: Dp,
    slotIndex: Int,
    clusterCount: Int,
    isActiveTurn: Boolean,
    powerSavingMode: Boolean,
    onMovingChanged: (Boolean) -> Unit,
    onMovingPosition: (Offset?) -> Unit,
    onStepTile: (tileIndex: Int, isLanding: Boolean) -> Unit
) {
    val boardTileCount = boardTheme.tileCount
    val initialTile = remember(player.id, boardTileCount) {
        ((player.position % boardTileCount) + boardTileCount) % boardTileCount
    }
    val initialCenter = remember(player.id, boardTileCount) {
        tileCenterNormalized(initialTile, boardTileCount)
    }
    val animX = remember(player.id, boardTileCount) { Animatable(initialCenter.x) }
    val animY = remember(player.id, boardTileCount) { Animatable(initialCenter.y) }
    val hopScale = remember(player.id) { Animatable(1f) }
    val hopLift = remember(player.id) { Animatable(0f) }
    val hopTiltX = remember(player.id) { Animatable(0f) }
    val hopTiltY = remember(player.id) { Animatable(0f) }
    val hopSpinZ = remember(player.id) { Animatable(0f) }
    var lastRenderedTile by remember(player.id, boardTileCount) { mutableIntStateOf(initialTile) }
    var isMoving by remember(player.id) { mutableStateOf(false) }

    LaunchedEffect(isMoving, powerSavingMode) {
        if (isMoving && !powerSavingMode) {
            snapshotFlow { Offset(animX.value, animY.value) }
                .collect { pos ->
                    onMovingPosition(pos)
                }
        } else {
            onMovingPosition(null)
        }
    }

    LaunchedEffect(player.position, boardTileCount, powerSavingMode) {
        val targetTile = ((player.position % boardTileCount) + boardTileCount) % boardTileCount
        val startTile = lastRenderedTile
        if (startTile == targetTile) {
            val exact = tileCenterNormalized(targetTile, boardTileCount)
            animX.snapTo(exact.x)
            animY.snapTo(exact.y)
            hopScale.snapTo(1f)
            hopLift.snapTo(0f)
            hopTiltX.snapTo(0f)
            hopTiltY.snapTo(0f)
            hopSpinZ.snapTo(0f)
            isMoving = false
            onMovingChanged(false)
            return@LaunchedEffect
        }

        val forwardSteps = (targetTile - startTile + boardTileCount) % boardTileCount
        val backwardSteps = (startTile - targetTile + boardTileCount) % boardTileCount

        isMoving = true
        onMovingChanged(true)
        try {
            when {
                powerSavingMode -> {
                    val dest = tileCenterNormalized(targetTile, boardTileCount)
                    coroutineScope {
                        launch { animX.animateTo(dest.x, tween(durationMillis = 120, easing = FastOutSlowInEasing)) }
                        launch { animY.animateTo(dest.y, tween(durationMillis = 120, easing = FastOutSlowInEasing)) }
                    }
                    hopScale.snapTo(1f)
                    hopLift.snapTo(0f)
                    hopTiltX.snapTo(0f)
                    hopTiltY.snapTo(0f)
                    hopSpinZ.snapTo(0f)
                    lastRenderedTile = targetTile
                }
                player.inJail && targetTile == boardTheme.jailIndex && forwardSteps > 12 -> {
                    val dest = tileCenterNormalized(targetTile, boardTileCount)
                    onStepTile(startTile, false)
                    coroutineScope {
                        launch { animX.animateTo(dest.x, tween(durationMillis = 460, easing = FastOutSlowInEasing)) }
                        launch { animY.animateTo(dest.y, tween(durationMillis = 460, easing = FastOutSlowInEasing)) }
                        launch {
                            hopScale.animateTo(1.42f, tween(durationMillis = 230, easing = FastOutSlowInEasing))
                            hopScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                        }
                        launch {
                            hopLift.animateTo(1.35f, tween(durationMillis = 230, easing = FastOutSlowInEasing))
                            hopLift.animateTo(0f, tween(durationMillis = 230, easing = FastOutSlowInEasing))
                        }
                        launch {
                            hopTiltY.animateTo(360f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
                            hopTiltY.snapTo(0f)
                        }
                    }
                    lastRenderedTile = targetTile
                    onStepTile(targetTile, true)
                    delay(140)
                }
                forwardSteps in 1..15 -> {
                    val stepMs = (940 / forwardSteps).coerceIn(100, 160)
                    for (step in 1..forwardSteps) {
                        val prevTile = (startTile + step - 1) % boardTileCount
                        val intermediateTile = (startTile + step) % boardTileCount
                        val prevPos = tileCenterNormalized(prevTile, boardTileCount)
                        val stepDest = tileCenterNormalized(intermediateTile, boardTileCount)
                        val dxDir = (stepDest.x - prevPos.x).coerceIn(-0.15f, 0.15f)
                        val dyDir = (stepDest.y - prevPos.y).coerceIn(-0.15f, 0.15f)
                        val tiltYTarget = when {
                            dxDir > 0.01f -> 24f
                            dxDir < -0.01f -> -24f
                            else -> 0f
                        }
                        val tiltXTarget = when {
                            dyDir > 0.01f -> -24f
                            dyDir < -0.01f -> 24f
                            else -> -12f
                        }
                        val wobbleDir = if (step % 2 == 0) 1f else -1f

                        onStepTile(prevTile, false)
                        coroutineScope {
                            launch { animX.animateTo(stepDest.x, tween(durationMillis = stepMs, easing = FastOutSlowInEasing)) }
                            launch { animY.animateTo(stepDest.y, tween(durationMillis = stepMs, easing = FastOutSlowInEasing)) }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopScale.animateTo(1.36f, tween(durationMillis = upMs, easing = FastOutSlowInEasing))
                                hopScale.animateTo(1f, tween(durationMillis = downMs, easing = FastOutSlowInEasing))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopLift.animateTo(1.1f, tween(durationMillis = upMs, easing = FastOutSlowInEasing))
                                hopLift.animateTo(0f, tween(durationMillis = downMs, easing = FastOutSlowInEasing))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopTiltX.animateTo(tiltXTarget, tween(durationMillis = upMs))
                                hopTiltX.animateTo(0f, tween(durationMillis = downMs))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopTiltY.animateTo(tiltYTarget, tween(durationMillis = upMs))
                                hopTiltY.animateTo(0f, tween(durationMillis = downMs))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopSpinZ.animateTo(10f * wobbleDir, tween(durationMillis = upMs))
                                hopSpinZ.animateTo(0f, tween(durationMillis = downMs))
                            }
                        }
                        lastRenderedTile = intermediateTile
                    }
                    onStepTile(targetTile, true)
                    delay(140)
                }
                backwardSteps in 1..5 -> {
                    val stepMs = (520 / backwardSteps).coerceIn(95, 160)
                    for (step in 1..backwardSteps) {
                        val intermediateTile = (startTile - step + boardTileCount) % boardTileCount
                        val stepDest = tileCenterNormalized(intermediateTile, boardTileCount)
                        onStepTile((intermediateTile + 1) % boardTileCount, false)
                        coroutineScope {
                            launch { animX.animateTo(stepDest.x, tween(durationMillis = stepMs, easing = FastOutSlowInEasing)) }
                            launch { animY.animateTo(stepDest.y, tween(durationMillis = stepMs, easing = FastOutSlowInEasing)) }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopScale.animateTo(1.30f, tween(durationMillis = upMs, easing = FastOutSlowInEasing))
                                hopScale.animateTo(1f, tween(durationMillis = downMs, easing = FastOutSlowInEasing))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopLift.animateTo(0.95f, tween(durationMillis = upMs, easing = FastOutSlowInEasing))
                                hopLift.animateTo(0f, tween(durationMillis = downMs, easing = FastOutSlowInEasing))
                            }
                            launch {
                                val upMs = (stepMs / 2).coerceAtLeast(1)
                                val downMs = (stepMs - upMs).coerceAtLeast(1)
                                hopTiltX.animateTo(18f, tween(durationMillis = upMs))
                                hopTiltX.animateTo(0f, tween(durationMillis = downMs))
                            }
                        }
                        lastRenderedTile = intermediateTile
                    }
                    onStepTile(targetTile, true)
                    delay(140)
                }
                else -> {
                    val dest = tileCenterNormalized(targetTile, boardTileCount)
                    onStepTile(startTile, false)
                    coroutineScope {
                        launch { animX.animateTo(dest.x, tween(durationMillis = 440, easing = FastOutSlowInEasing)) }
                        launch { animY.animateTo(dest.y, tween(durationMillis = 440, easing = FastOutSlowInEasing)) }
                        launch {
                            hopScale.animateTo(1.38f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
                            hopScale.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
                        }
                        launch {
                            hopLift.animateTo(1.2f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
                            hopLift.animateTo(0f, tween(durationMillis = 220, easing = FastOutSlowInEasing))
                        }
                        launch {
                            hopTiltY.animateTo(360f, tween(durationMillis = 440, easing = FastOutSlowInEasing))
                            hopTiltY.snapTo(0f)
                        }
                    }
                    lastRenderedTile = targetTile
                    onStepTile(targetTile, true)
                    delay(140)
                }
            }
            lastRenderedTile = targetTile
        } finally {
            isMoving = false
            onMovingChanged(false)
        }
    }

    val activePulse = if (isActiveTurn && !powerSavingMode && !isMoving) {
        val transition = rememberInfiniteTransition(label = "active_token_pulse_${player.id}")
        val pulse by transition.animateFloat(
            initialValue = 1f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "active_token_pulse_scale_${player.id}"
        )
        pulse
    } else {
        1f
    }

    val density = LocalDensity.current
    val tokenPx = with(density) { tokenSize.toPx() }
    val (targetClusterDx, targetClusterDy) = remember(slotIndex, clusterCount, tokenPx) {
        when {
            clusterCount <= 1 -> 0f to 0f
            clusterCount == 2 -> {
                val dx = if (slotIndex == 0) -0.34f * tokenPx else 0.34f * tokenPx
                dx to 0f
            }
            clusterCount == 3 -> when (slotIndex) {
                0 -> (-0.32f * tokenPx) to (-0.24f * tokenPx)
                1 -> (0.32f * tokenPx) to (-0.24f * tokenPx)
                else -> 0f to (0.28f * tokenPx)
            }
            else -> {
                val cols = if (clusterCount > 4) 3 else 2
                val col = slotIndex % cols
                val row = slotIndex / cols
                val dx = (col - (cols - 1) / 2f) * 0.42f * tokenPx
                val dy = (row - 0.5f) * 0.40f * tokenPx
                dx to dy
            }
        }
    }
    val clusterAnimSpec = if (powerSavingMode) snap<Float>() else tween<Float>(durationMillis = 180)
    val clusterDx by animateFloatAsState(targetValue = targetClusterDx, animationSpec = clusterAnimSpec, label = "cluster_dx_${player.id}")
    val clusterDy by animateFloatAsState(targetValue = targetClusterDy, animationSpec = clusterAnimSpec, label = "cluster_dy_${player.id}")

    val borderColor = if (isActiveTurn || isMoving) PrestigeGoldLight else Color.White
    val borderWidth = if (isMoving) 2.2.dp else if (isActiveTurn) 1.8.dp else 1.2.dp
    val totalScale = hopScale.value * activePulse

    if (!powerSavingMode) {
        val groundShadowScale = (1f - 0.32f * hopLift.value).coerceIn(0.55f, 1.08f) * activePulse
        val groundShadowAlpha = (0.34f - 0.14f * hopLift.value).coerceIn(0.12f, 0.36f)
        Box(
            modifier = Modifier
                .zIndex(if (isMoving) 9f else if (isActiveTurn) 4f else 0.5f)
                .offset {
                    val centerX = animX.value * boardWidthPx + clusterDx
                    val centerY = animY.value * boardHeightPx + clusterDy + tokenPx * 0.14f
                    IntOffset(
                        x = (centerX - tokenPx * 0.45f).roundToInt(),
                        y = (centerY - tokenPx * 0.22f).roundToInt()
                    )
                }
                .size(width = tokenSize * 0.9f, height = tokenSize * 0.44f)
                .graphicsLayer {
                    scaleX = groundShadowScale
                    scaleY = groundShadowScale
                }
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = groundShadowAlpha))
        )
    }

    Box(
        modifier = Modifier
            .zIndex(if (isMoving) 10f else if (isActiveTurn) 5f else 1f)
            .offset {
                val centerX = animX.value * boardWidthPx + clusterDx
                val centerY = animY.value * boardHeightPx + clusterDy - (hopLift.value * tokenPx * 0.52f)
                IntOffset(
                    x = (centerX - tokenPx / 2f).roundToInt(),
                    y = (centerY - tokenPx / 2f).roundToInt()
                )
            }
            .size(tokenSize)
            .graphicsLayer {
                cameraDistance = 12f * density.density
                rotationX = if (powerSavingMode) 0f else hopTiltX.value
                rotationY = if (powerSavingMode) 0f else hopTiltY.value
                rotationZ = if (powerSavingMode) 0f else hopSpinZ.value
                scaleX = totalScale
                scaleY = totalScale
            }
            .then(
                if (powerSavingMode) {
                    Modifier
                } else {
                    Modifier.shadow(
                        elevation = when {
                            isMoving -> 10.dp
                            isActiveTurn -> 6.dp
                            else -> 3.dp
                        },
                        shape = CircleShape
                    )
                }
            )
            .clip(CircleShape)
            .background(
                if (powerSavingMode) {
                    Brush.radialGradient(listOf(player.color, player.color))
                } else {
                    Brush.radialGradient(
                        colors = listOf(
                            lerp(player.color, Color.White, 0.36f),
                            player.color,
                            lerp(player.color, Color.Black, 0.28f)
                        )
                    )
                }
            )
            .border(borderWidth, borderColor, CircleShape)
            .testTag("player_token_${player.id}"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = player.token.toIcon(),
            contentDescription = "${player.name} (${player.token.label}) en casilla ${player.position}",
            tint = Color.White,
            modifier = Modifier.size(tokenSize * 0.66f)
        )
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 380)
@Composable
fun GameBoardGridPreview() {
    MonopolioTheme {
        GameBoardGrid(
            tiles = BoardData.createInitialBoard(),
            players = listOf(
                Player(userId = "p_1", username = "Ana", boardPosition = 0, token = PlayerToken.HAT, colorHex = 0xFFD32F2F),
                Player(userId = "p_2", username = "Luis", boardPosition = 7, token = PlayerToken.CAR, colorHex = 0xFF1976D2)
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(EmeraldFelt)
                    .border(2.dp, PrestigeGold),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "VENEZOLOPOLI",
                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                    color = PrestigeGoldLight
                )
            }
        }
    }
}
