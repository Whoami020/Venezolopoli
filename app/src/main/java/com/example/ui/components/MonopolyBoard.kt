package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.BoardTheme
import com.example.model.GameLimitMode
import com.example.model.GameState
import com.example.model.formatArepas
import com.example.ui.theme.*
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

@Composable
fun MonopolyBoard(
    gameState: GameState,
    isDiceRolling: Boolean,
    onTileClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    powerSavingMode: Boolean = gameState.settings.powerSavingMode,
    onTokenAnimatingChanged: (Boolean) -> Unit = {}
) {
    val boardTheme = gameState.settings.boardTheme
    var zoomScale by remember(boardTheme) { mutableFloatStateOf(1f) }
    var panOffset by remember(boardTheme) { mutableStateOf(Offset.Zero) }
    var autoFollowEnabled by remember(boardTheme) { mutableStateOf(boardTheme.supportsAutoZoom) }
    var boardPixelSize by remember { mutableStateOf(IntSize.Zero) }

    var rawMovingFocusing by remember(boardTheme) { mutableStateOf(false) }
    var rawFocusCenter by remember(boardTheme) { mutableStateOf<Offset?>(null) }
    var heldFocusCenter by remember(boardTheme) { mutableStateOf<Offset?>(null) }
    var isAutoZoomActive by remember(boardTheme) { mutableStateOf(false) }

    LaunchedEffect(rawMovingFocusing, rawFocusCenter, autoFollowEnabled, boardTheme, powerSavingMode) {
        if (!autoFollowEnabled || !boardTheme.supportsAutoZoom || powerSavingMode) {
            isAutoZoomActive = false
            return@LaunchedEffect
        }
        if (rawMovingFocusing && rawFocusCenter != null) {
            heldFocusCenter = rawFocusCenter
            isAutoZoomActive = true
        } else if (isAutoZoomActive) {
            delay(650L)
            isAutoZoomActive = false
        }
    }

    val targetAutoScale = remember(boardTheme, zoomScale) {
        when {
            boardTheme.tileCount >= 140 -> 3.15f
            boardTheme.tileCount >= 120 -> 2.90f
            boardTheme.tileCount >= 100 -> 2.75f
            boardTheme.tileCount >= 80 -> 2.50f
            else -> 2.20f
        }.coerceAtLeast(zoomScale)
    }

    val autoZoomProgress by animateFloatAsState(
        targetValue = if (isAutoZoomActive) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isAutoZoomActive) 340 else 480,
            easing = FastOutSlowInEasing
        ),
        label = "board_auto_zoom_progress"
    )

    val effectiveScale = zoomScale + (targetAutoScale - zoomScale) * autoZoomProgress
    val effectivePan = if (
        autoZoomProgress > 0.001f &&
        heldFocusCenter != null &&
        boardPixelSize.width > 0 &&
        boardPixelSize.height > 0
    ) {
        val focus = heldFocusCenter!!
        val w = boardPixelSize.width.toFloat()
        val h = boardPixelSize.height.toFloat()
        val maxFocusPanX = (w * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
        val maxFocusPanY = (h * (effectiveScale - 1f) / 2f).coerceAtLeast(0f)
        val targetPanX = (-(focus.x - 0.5f) * w * effectiveScale).coerceIn(-maxFocusPanX, maxFocusPanX)
        val targetPanY = (-(focus.y - 0.5f) * h * effectiveScale).coerceIn(-maxFocusPanY, maxFocusPanY)
        Offset(
            x = panOffset.x + (targetPanX - panOffset.x) * autoZoomProgress,
            y = panOffset.y + (targetPanY - panOffset.y) * autoZoomProgress
        )
    } else {
        panOffset
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(zoomScale) {
                awaitEachGesture {
                    while (true) {
                        val event = awaitPointerEvent()
                        val pressedCount = event.changes.count { it.pressed }
                        if (pressedCount == 0) break
                        if (pressedCount >= 2 || zoomScale > 1.02f) {
                            val zoomChange = event.calculateZoom()
                            val panChange = event.calculatePan()
                            val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3.4f)
                            val maxPanX = size.width * (nextScale - 1f) / 2f
                            val maxPanY = size.height * (nextScale - 1f) / 2f
                            zoomScale = nextScale
                            panOffset = if (nextScale <= 1.02f) {
                                Offset.Zero
                            } else {
                                Offset(
                                    x = (panOffset.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                                    y = (panOffset.y + panChange.y).coerceIn(-maxPanY, maxPanY)
                                )
                            }
                            if (pressedCount >= 2 || panChange.getDistance() > 3f) {
                                event.changes.forEach { it.consume() }
                            }
                        }
                    }
                }
            }
    ) {
        GameBoardGrid(
            tiles = gameState.tiles,
            players = gameState.players,
            onTileClick = onTileClick,
            boardTheme = boardTheme,
            powerSavingMode = powerSavingMode,
            currentPlayerId = gameState.currentPlayer?.id,
            onTokenAnimatingChanged = onTokenAnimatingChanged,
            onMovingFocusChanged = { focusing, center ->
                rawMovingFocusing = focusing
                if (center != null) {
                    rawFocusCenter = center
                }
            },
            modifier = Modifier
                .align(Alignment.Center)
                .onSizeChanged { boardPixelSize = it }
                .graphicsLayer {
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationX = effectivePan.x
                    translationY = effectivePan.y
                }
        ) {
            CenterBoardArea(
                gameState = gameState,
                isDiceRolling = isDiceRolling,
                powerSavingMode = powerSavingMode,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Compact floating zoom & auto-follow bar for expanded boards (or when user zooms on classic)
        if (boardTheme.supportsAutoZoom || zoomScale > 1.02f) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.62f),
                border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.6f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .testTag("board_zoom_controls")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (boardTheme.supportsAutoZoom) {
                        IconButton(
                            onClick = { autoFollowEnabled = !autoFollowEnabled },
                            modifier = Modifier.size(36.dp).testTag("board_auto_zoom_toggle")
                        ) {
                            Icon(
                                imageVector = if (autoFollowEnabled) Icons.Filled.GpsFixed else Icons.Filled.GpsOff,
                                contentDescription = if (autoFollowEnabled) "Desactivar auto-zoom en ficha" else "Activar auto-zoom en ficha",
                                tint = if (autoFollowEnabled) PrestigeGoldLight else Color.White.copy(alpha = 0.55f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            zoomScale = (zoomScale - 0.5f).coerceAtLeast(1f)
                            if (zoomScale <= 1.02f) panOffset = Offset.Zero
                        },
                        modifier = Modifier.size(36.dp).testTag("board_zoom_out")
                    ) {
                        Icon(Icons.Filled.ZoomOut, contentDescription = "Alejar tablero", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = "${"%.1f".format(effectiveScale)}x",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = PrestigeGoldLight
                    )
                    IconButton(
                        onClick = { zoomScale = (zoomScale + 0.5f).coerceAtMost(3.4f) },
                        modifier = Modifier.size(36.dp).testTag("board_zoom_in")
                    ) {
                        Icon(Icons.Filled.ZoomIn, contentDescription = "Acercar tablero", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                    if (zoomScale > 1.02f) {
                        IconButton(
                            onClick = {
                                zoomScale = 1f
                                panOffset = Offset.Zero
                            },
                            modifier = Modifier.size(36.dp).testTag("board_zoom_reset")
                        ) {
                            Icon(Icons.Filled.CenterFocusStrong, contentDescription = "Centrar tablero", tint = PrestigeGoldLight, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CenterBoardArea(
    gameState: GameState,
    isDiceRolling: Boolean,
    powerSavingMode: Boolean,
    modifier: Modifier = Modifier
) {
    val activePlayer = gameState.currentPlayer
    val theme = gameState.settings.boardTheme

    val (feltLight, feltMid, feltDark) = remember(theme) {
        when (theme) {
            BoardTheme.CLASSIC_40 -> Triple(EmeraldFeltLight, EmeraldFelt, EmeraldFeltDark)
            BoardTheme.CARIBE_60 -> Triple(CaribeFeltLight, CaribeFelt, CaribeFeltDark)
            BoardTheme.VENEZUELA_80 -> Triple(TerracottaFeltLight, TerracottaFelt, TerracottaFeltDark)
            BoardTheme.ANDES_LLANOS_100 -> Triple(AndesFeltLight, AndesFelt, AndesFeltDark)
            BoardTheme.PETROLERO_120 -> Triple(PetroleroFeltLight, PetroleroFelt, PetroleroFeltDark)
            BoardTheme.MEGA_150 -> Triple(OrinocoFeltLight, OrinocoFelt, OrinocoFeltDark)
        }
    }

    val centerModifier = if (powerSavingMode) {
        modifier.background(feltDark)
    } else {
        modifier.background(
            Brush.radialGradient(
                colors = listOf(feltLight, feltMid, feltDark)
            )
        )
    }

    Box(
        modifier = centerModifier
            .border(
                width = 2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(PrestigeGoldLight, PrestigeGold, Color(0xFF9E740B))
                ),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    color = if (powerSavingMode) feltDark else feltDark.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(10.dp),
                    shadowElevation = if (powerSavingMode) 0.dp else 4.dp,
                    border = BorderStroke(1.dp, PrestigeGold.copy(alpha = 0.55f))
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "VENEZOLOPOLI",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = PlayfairFontFamily,
                                letterSpacing = 1.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            color = PrestigeGoldLight
                        )
                        val limitBadge = when (gameState.settings.limitMode) {
                            GameLimitMode.FAST -> "${theme.displayName} • Meta 3.000 arp"
                            GameLimitMode.MEDIUM -> "${theme.displayName} • Meta 5.000 arp"
                            GameLimitMode.HIGH -> "${theme.displayName} • Meta 10.000 arp"
                            GameLimitMode.UNLIMITED -> "${theme.displayName} • Ilimitado (+50/vuelta >5)"
                        }
                        Text(
                            text = limitBadge,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                            color = Color.White.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (gameState.settings.freeParkingPotEnabled && gameState.freeParkingPot > 0) {
                    Surface(
                        color = feltDark.copy(alpha = 0.85f),
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = if (powerSavingMode) 0.dp else 2.dp,
                        modifier = Modifier.padding(top = 3.dp)
                    ) {
                        Text(
                            text = "Pozo Parking: ${formatArepas(gameState.freeParkingPot)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 10.sp
                            ),
                            color = PrestigeGoldLight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Animated3DDie(
                    targetValue = gameState.dice1,
                    isRolling = isDiceRolling,
                    dieIndex = 0,
                    size = 46.dp,
                    reducedEffects = powerSavingMode
                )
                Animated3DDie(
                    targetValue = gameState.dice2,
                    isRolling = isDiceRolling,
                    dieIndex = 1,
                    size = 46.dp,
                    reducedEffects = powerSavingMode
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (activePlayer != null) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = if (powerSavingMode) 0.dp else 3.dp,
                        border = BorderStroke(0.8.dp, activePlayer.color.copy(alpha = 0.7f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(activePlayer.color)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = "${activePlayer.name} • V${activePlayer.lapsCompleted}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                gameState.logs.firstOrNull()?.let { latest ->
                    Text(
                        text = latest.message,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, lineHeight = 12.sp),
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class Vec3(val x: Float, val y: Float, val z: Float) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3) = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun normalized(): Vec3 {
        val len = sqrt(x * x + y * y + z * z).coerceAtLeast(1e-5f)
        return Vec3(x / len, y / len, z / len)
    }
}

private data class DieFaceSpec(
    val value: Int,
    val center: Vec3,
    val uAxis: Vec3,
    val vAxis: Vec3,
    val normal: Vec3
)

private val CUBE_FACES = listOf(
    DieFaceSpec(1, Vec3(0f, 0f, 0.5f), Vec3(1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, 1f)),
    DieFaceSpec(6, Vec3(0f, 0f, -0.5f), Vec3(-1f, 0f, 0f), Vec3(0f, 1f, 0f), Vec3(0f, 0f, -1f)),
    DieFaceSpec(2, Vec3(0f, -0.5f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, -1f, 0f)),
    DieFaceSpec(5, Vec3(0f, 0.5f, 0f), Vec3(1f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f)),
    DieFaceSpec(3, Vec3(0.5f, 0f, 0f), Vec3(0f, 0f, -1f), Vec3(0f, 1f, 0f), Vec3(1f, 0f, 0f)),
    DieFaceSpec(4, Vec3(-0.5f, 0f, 0f), Vec3(0f, 0f, 1f), Vec3(0f, 1f, 0f), Vec3(-1f, 0f, 0f))
)

private fun restEulerForValue(value: Int, dieIndex: Int): Pair<Float, Float> {
    val tiltX = if (dieIndex == 0) 16f else -14f
    val tiltY = if (dieIndex == 0) -18f else 18f
    return when (value.coerceIn(1, 6)) {
        1 -> tiltX to tiltY
        6 -> tiltX to (180f + tiltY)
        2 -> (-90f + tiltX) to tiltY
        5 -> (90f + tiltX) to tiltY
        3 -> tiltX to (-90f + tiltY)
        4 -> tiltX to (90f + tiltY)
        else -> tiltX to tiltY
    }
}

private fun rotateVec3(v: Vec3, rotXDeg: Float, rotYDeg: Float, rotZDeg: Float): Vec3 {
    val rx = rotXDeg * (PI.toFloat() / 180f)
    val ry = rotYDeg * (PI.toFloat() / 180f)
    val rz = rotZDeg * (PI.toFloat() / 180f)

    // Rotate X
    val cx = cos(rx)
    val sx = sin(rx)
    val y1 = v.y * cx - v.z * sx
    val z1 = v.y * sx + v.z * cx
    val x1 = v.x

    // Rotate Y
    val cy = cos(ry)
    val sy = sin(ry)
    val x2 = x1 * cy + z1 * sy
    val z2 = -x1 * sy + z1 * cy
    val y2 = y1

    // Rotate Z
    val cz = cos(rz)
    val sz = sin(rz)
    val x3 = x2 * cz - y2 * sz
    val y3 = x2 * sz + y2 * cz
    return Vec3(x3, y3, z2)
}

private fun pipOffsetsForValue(value: Int): List<Pair<Float, Float>> {
    val d = 0.255f
    return when (value) {
        1 -> listOf(0f to 0f)
        2 -> listOf(-d to -d, d to d)
        3 -> listOf(-d to -d, 0f to 0f, d to d)
        4 -> listOf(-d to -d, d to -d, -d to d, d to d)
        5 -> listOf(-d to -d, d to -d, 0f to 0f, -d to d, d to d)
        6 -> listOf(-d to -d, d to -d, -d to 0f, d to 0f, -d to d, d to d)
        else -> emptyList()
    }
}

@Composable
private fun Animated3DDie(
    targetValue: Int,
    isRolling: Boolean,
    dieIndex: Int,
    size: Dp,
    reducedEffects: Boolean
) {
    val initialAngles = remember(dieIndex) { restEulerForValue(targetValue, dieIndex) }
    val rotX = remember { Animatable(initialAngles.first) }
    val rotY = remember { Animatable(initialAngles.second) }
    val rotZ = remember { Animatable(0f) }
    val hopProgress = remember { Animatable(0f) }
    val dieScale = remember { Animatable(1f) }
    val density = LocalDensity.current

    LaunchedEffect(isRolling, targetValue, reducedEffects) {
        val (restX, restY) = restEulerForValue(targetValue, dieIndex)
        if (reducedEffects) {
            rotX.snapTo(restX)
            rotY.snapTo(restY)
            rotZ.snapTo(0f)
            hopProgress.snapTo(0f)
            dieScale.snapTo(1f)
            return@LaunchedEffect
        }

        if (isRolling) {
            val dir = if (dieIndex == 0) 1f else -1f
            coroutineScope {
                launch {
                    val startX = rotX.value % 360f
                    rotX.snapTo(startX)
                    rotX.animateTo(
                        targetValue = startX + 360f * 2.2f * dir,
                        animationSpec = tween(durationMillis = 1080, easing = LinearEasing)
                    )
                }
                launch {
                    val startY = rotY.value % 360f
                    rotY.snapTo(startY)
                    rotY.animateTo(
                        targetValue = startY + 360f * 1.7f * -dir,
                        animationSpec = tween(durationMillis = 1080, easing = LinearEasing)
                    )
                }
                launch {
                    rotZ.snapTo(0f)
                    rotZ.animateTo(
                        targetValue = 28f * dir,
                        animationSpec = tween(durationMillis = 540, easing = LinearEasing)
                    )
                    rotZ.animateTo(
                        targetValue = -18f * dir,
                        animationSpec = tween(durationMillis = 540, easing = LinearEasing)
                    )
                }
                launch {
                    hopProgress.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
                    hopProgress.animateTo(0.18f, tween(durationMillis = 580, easing = FastOutSlowInEasing))
                }
                launch {
                    dieScale.animateTo(1.22f, tween(durationMillis = 460, easing = FastOutSlowInEasing))
                    dieScale.animateTo(1.06f, tween(durationMillis = 580, easing = FastOutSlowInEasing))
                }
            }
        } else {
            val currentXMod = ((rotX.value % 360f) + 360f) % 360f
            val currentYMod = ((rotY.value % 360f) + 360f) % 360f
            rotX.snapTo(currentXMod)
            rotY.snapTo(currentYMod)
            coroutineScope {
                launch {
                    rotX.animateTo(
                        targetValue = restX,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                launch {
                    rotY.animateTo(
                        targetValue = restY,
                        animationSpec = spring(dampingRatio = 0.56f, stiffness = Spring.StiffnessMediumLow)
                    )
                }
                launch {
                    rotZ.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    hopProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium)
                    )
                }
                launch {
                    dieScale.snapTo(1.1f)
                    dieScale.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium)
                    )
                }
            }
        }
    }

    val hopLiftPx = with(density) { (14.dp * hopProgress.value).toPx() }
    val shadowScale = (1f - 0.34f * hopProgress.value).coerceIn(0.55f, 1.05f)
    val shadowAlpha = (0.38f - 0.18f * hopProgress.value).coerceIn(0.14f, 0.40f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = size + 10.dp, height = size + 14.dp)
            .testTag("die_3d_$dieIndex")
    ) {
        if (!reducedEffects) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 1.dp)
                    .size(width = size * 0.90f, height = 8.dp)
                    .graphicsLayer {
                        scaleX = shadowScale
                        scaleY = shadowScale
                    }
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = shadowAlpha))
            )
        }

        if (reducedEffects) {
            DieView(value = targetValue, size = size, reducedEffects = true)
        } else {
            Cube3DCanvas(
                rotXDeg = rotX.value,
                rotYDeg = rotY.value,
                rotZDeg = rotZ.value,
                scale = dieScale.value,
                liftPx = hopLiftPx,
                modifier = Modifier.size(size + 6.dp)
            )
        }
    }
}

@Composable
private fun Cube3DCanvas(
    rotXDeg: Float,
    rotYDeg: Float,
    rotZDeg: Float,
    scale: Float = 1f,
    liftPx: Float = 0f,
    modifier: Modifier = Modifier
) {
    val lightDir = remember { Vec3(-0.32f, -0.58f, 0.75f).normalized() }
    val cameraDist = 3.2f

    Canvas(modifier = modifier) {
        val cubeHalfPx = size.minDimension * 0.34f * scale
        val centerScreen = Offset(size.width / 2f, size.height / 2f - liftPx)

        fun project(v: Vec3): Offset {
            val zFactor = cameraDist / (cameraDist - v.z).coerceAtLeast(0.5f)
            return Offset(
                x = centerScreen.x + v.x * cubeHalfPx * 2f * zFactor,
                y = centerScreen.y + v.y * cubeHalfPx * 2f * zFactor
            )
        }

        val visibleFaces = CUBE_FACES.mapNotNull { face ->
            val rotNormal = rotateVec3(face.normal, rotXDeg, rotYDeg, rotZDeg).normalized()
            val rotCenter = rotateVec3(face.center, rotXDeg, rotYDeg, rotZDeg)
            val toCamera = Vec3(0f, 0f, cameraDist) - rotCenter
            if (rotNormal.dot(toCamera) <= 0f) return@mapNotNull null

            val rotU = rotateVec3(face.uAxis, rotXDeg, rotYDeg, rotZDeg)
            val rotV = rotateVec3(face.vAxis, rotXDeg, rotYDeg, rotZDeg)

            val corners3D = listOf(
                rotCenter - rotU * 0.5f - rotV * 0.5f,
                rotCenter + rotU * 0.5f - rotV * 0.5f,
                rotCenter + rotU * 0.5f + rotV * 0.5f,
                rotCenter - rotU * 0.5f + rotV * 0.5f
            )
            Triple(face, Triple(rotCenter, rotU, rotV), Pair(rotNormal, corners3D))
        }.sortedBy { (_, centerAndAxes, _) ->
            centerAndAxes.first.z
        }

        visibleFaces.forEach { (face, centerAndAxes, normalAndCorners) ->
            val (rotCenter, rotU, rotV) = centerAndAxes
            val (rotNormal, corners3D) = normalAndCorners
            val projected = corners3D.map(::project)

            val lightIntensity = ((rotNormal.dot(lightDir) + 0.65f) / 1.65f).coerceIn(0.25f, 1f)
            val faceColor = lerp(Color(0xFFC8BEAA), Color(0xFFFFFEFA), lightIntensity)
            val edgeColor = lerp(Color(0xFF8C6914), PrestigeGoldLight, lightIntensity)

            val path = Path().apply {
                moveTo(projected[0].x, projected[0].y)
                lineTo(projected[1].x, projected[1].y)
                lineTo(projected[2].x, projected[2].y)
                lineTo(projected[3].x, projected[3].y)
                close()
            }
            drawPath(path = path, color = faceColor, style = Fill)
            drawPath(
                path = path,
                color = edgeColor,
                style = Stroke(width = 2.2f, join = StrokeJoin.Round)
            )

            // Draw 3D foreshortened pips in face space
            val pipColor = if (face.value == 1) CrimsonAccent else InkCharcoal
            val pipRadius3D = if (face.value == 1) 0.11f else 0.082f
            pipOffsetsForValue(face.value).forEach { (pu, pv) ->
                val pipCenter3D = rotCenter + rotU * pu + rotV * pv + rotNormal * 0.004f
                val pipPath = Path()
                val segments = 10
                for (s in 0 until segments) {
                    val angle = (2f * PI.toFloat() * s) / segments
                    val ringPt = pipCenter3D +
                        rotU * (cos(angle) * pipRadius3D) +
                        rotV * (sin(angle) * pipRadius3D)
                    val pt2D = project(ringPt)
                    if (s == 0) pipPath.moveTo(pt2D.x, pt2D.y) else pipPath.lineTo(pt2D.x, pt2D.y)
                }
                pipPath.close()
                drawPath(path = pipPath, color = pipColor, style = Fill)
            }
        }
    }
}

@Composable
fun DieView(value: Int, size: Dp = 40.dp, reducedEffects: Boolean = false) {
    if (!reducedEffects) {
        val (rx, ry) = restEulerForValue(value, dieIndex = 0)
        Cube3DCanvas(
            rotXDeg = rx,
            rotYDeg = ry,
            rotZDeg = 0f,
            modifier = Modifier.size(size)
        )
        return
    }

    val shape = RoundedCornerShape(9.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(BoardIvory)
            .border(1.dp, PrestigeGold, shape)
            .padding(5.dp)
    ) {
        val pipColor = if (value == 1) CrimsonAccent else InkCharcoal
        if (value in listOf(2, 3, 4, 5, 6)) Pip(pipColor, Alignment.TopStart, true)
        if (value in listOf(4, 5, 6)) Pip(pipColor, Alignment.TopEnd, true)
        if (value == 6) Pip(pipColor, Alignment.CenterStart, true)
        if (value in listOf(1, 3, 5)) Pip(pipColor, Alignment.Center, true)
        if (value == 6) Pip(pipColor, Alignment.CenterEnd, true)
        if (value in listOf(4, 5, 6)) Pip(pipColor, Alignment.BottomStart, true)
        if (value in listOf(2, 3, 4, 5, 6)) Pip(pipColor, Alignment.BottomEnd, true)
    }
}

@Composable
private fun BoxScope.Pip(color: Color, alignment: Alignment, reducedEffects: Boolean = false) {
    Box(
        modifier = Modifier
            .size(6.dp)
            .align(alignment)
            .clip(CircleShape)
            .background(color)
    )
}
