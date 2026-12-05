package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlayerWealthBreakdown
import com.example.model.WealthSnapshot
import com.example.model.formatArepas
import com.example.model.formatArepasCompact
import com.example.ui.theme.*
import kotlin.math.max

private enum class WealthChartMode {
    COMPARATIVE_BARS,
    REALTIME_TIMELINE
}

@Composable
fun WealthComparisonDashboard(
    breakdowns: List<PlayerWealthBreakdown>,
    wealthHistory: List<WealthSnapshot>,
    powerSavingMode: Boolean = false,
    modifier: Modifier = Modifier,
    maxContentHeight: Dp = 360.dp,
    title: String = "Riqueza en Tiempo Real"
) {
    var selectedMode by remember { mutableStateOf(WealthChartMode.COMPARATIVE_BARS) }
    val sortedBreakdowns = remember(breakdowns) {
        breakdowns.sortedByDescending { it.totalWealth }
    }
    val totalTableWealth = remember(breakdowns) {
        breakdowns.sumOf { it.totalWealth }.coerceAtLeast(0)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        tonalElevation = 1.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("wealth_dashboard_panel")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.BarChart,
                        contentDescription = null,
                        tint = EmeraldFelt,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = PrestigeGold.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = formatArepas(totalTableWealth),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedMode == WealthChartMode.COMPARATIVE_BARS,
                    onClick = { selectedMode = WealthChartMode.COMPARATIVE_BARS },
                    label = { Text("Comparativa") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.BarChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wealth_tab_breakdown")
                )
                FilterChip(
                    selected = selectedMode == WealthChartMode.REALTIME_TIMELINE,
                    onClick = { selectedMode = WealthChartMode.REALTIME_TIMELINE },
                    label = { Text("Evolución") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.ShowChart,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("wealth_tab_timeline")
                )
            }

            if (breakdowns.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.TrendingUp,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "Sin datos financieros disponibles",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxContentHeight)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (selectedMode) {
                        WealthChartMode.COMPARATIVE_BARS -> {
                            WealthBreakdownLegend()
                            ComparativeWealthBarChart(
                                sortedBreakdowns = sortedBreakdowns,
                                totalTableWealth = totalTableWealth,
                                powerSavingMode = powerSavingMode
                            )
                        }
                        WealthChartMode.REALTIME_TIMELINE -> {
                            RealtimeWealthLineChart(
                                breakdowns = breakdowns,
                                history = wealthHistory
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WealthBreakdownLegend() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendDotLabel(color = EmeraldFelt, label = "Efectivo")
        LegendDotLabel(color = PrestigeGold, label = "Propiedades")
        LegendDotLabel(color = GroupOrange, label = "Casas/Hoteles")
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ComparativeWealthBarChart(
    sortedBreakdowns: List<PlayerWealthBreakdown>,
    totalTableWealth: Int,
    powerSavingMode: Boolean
) {
    val maxWealth = remember(sortedBreakdowns) {
        max(1, sortedBreakdowns.maxOfOrNull { it.totalWealth } ?: 1)
    }
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wealth_comparative_bars"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        sortedBreakdowns.forEachIndexed { index, item ->
            val cashRatioTarget = item.cash.toFloat() / maxWealth.toFloat()
            val propRatioTarget = item.propertyWorth.toFloat() / maxWealth.toFloat()
            val buildRatioTarget = item.buildingWorth.toFloat() / maxWealth.toFloat()

            val animSpec = if (powerSavingMode) snap<Float>() else tween<Float>(durationMillis = 320)
            val cashRatio by animateFloatAsState(targetValue = cashRatioTarget, animationSpec = animSpec, label = "cash_bar_${item.playerId}")
            val propRatio by animateFloatAsState(targetValue = propRatioTarget, animationSpec = animSpec, label = "prop_bar_${item.playerId}")
            val buildRatio by animateFloatAsState(targetValue = buildRatioTarget, animationSpec = animSpec, label = "build_bar_${item.playerId}")

            val sharePct = if (totalTableWealth > 0 && !item.isBankrupt) {
                ((item.totalWealth * 100f) / totalTableWealth).toInt()
            } else {
                0
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(item.colorHex))
                        )
                        Text(
                            text = item.playerName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = if (item.isBankrupt) "Quiebra" else "${formatArepas(item.totalWealth)} ($sharePct%)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (item.isBankrupt) CrimsonAccent else MaterialTheme.colorScheme.onSurface
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(16.dp)
                        .clip(RoundedCornerShape(8.dp))
                ) {
                    drawRoundRect(
                        color = trackColor,
                        size = size,
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                    if (!item.isBankrupt) {
                        var cursorX = 0f
                        val segments = listOf(
                            cashRatio to EmeraldFelt,
                            propRatio to PrestigeGold,
                            buildRatio to GroupOrange
                        )
                        segments.forEach { (ratio, segmentColor) ->
                            val segWidth = (size.width * ratio.coerceIn(0f, 1f))
                            if (segWidth > 0.5f && cursorX < size.width) {
                                val clippedWidth = segWidth.coerceAtMost(size.width - cursorX)
                                drawRect(
                                    color = segmentColor,
                                    topLeft = Offset(cursorX, 0f),
                                    size = Size(clippedWidth, size.height)
                                )
                                cursorX += clippedWidth
                            }
                        }
                    }
                }

                if (!item.isBankrupt) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Efec: ${formatArepasCompact(item.cash)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = EmeraldFelt
                        )
                        Text(
                            text = "Prop: ${formatArepasCompact(item.propertyWorth)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (item.buildingWorth > 0) {
                            Text(
                                text = "Mej: ${formatArepasCompact(item.buildingWorth)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = GroupOrange
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RealtimeWealthLineChart(
    breakdowns: List<PlayerWealthBreakdown>,
    history: List<WealthSnapshot>
) {
    val effectiveHistory = remember(history, breakdowns) {
        if (history.isNotEmpty()) {
            history
        } else {
            listOf(
                WealthSnapshot(
                    stepIndex = 0,
                    turnNumber = 1,
                    wealthByPlayerId = breakdowns.associate { it.playerId to it.totalWealth }
                )
            )
        }
    }

    val maxChartWealth = remember(effectiveHistory) {
        val rawMax = effectiveHistory
            .flatMap { it.wealthByPlayerId.values }
            .maxOrNull() ?: 1500
        max(500, ((rawMax + 499) / 500) * 500)
    }

    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("wealth_timeline_chart"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Evolución del patrimonio (${effectiveHistory.size} reg.)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Máx: ${formatArepas(maxChartWealth)}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formatArepasCompact(maxChartWealth),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatArepasCompact(maxChartWealth / 2),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatArepasCompact(0),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, gridColor),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    val width = size.width
                    val height = size.height
                    val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)

                    // Horizontal reference grid lines (0%, 25%, 50%, 75%, 100%)
                    listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { fraction ->
                        val y = height * fraction
                        drawLine(
                            color = gridColor,
                            start = Offset(0f, y),
                            end = Offset(width, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (fraction == 1f) null else dashEffect
                        )
                    }

                    val pointCount = effectiveHistory.size
                    val xStep = if (pointCount <= 1) 0f else width / (pointCount - 1).toFloat()

                    breakdowns.forEach { player ->
                        val lineColor = Color(player.colorHex)
                        val path = Path()
                        val points = mutableListOf<Offset>()

                        effectiveHistory.forEachIndexed { idx, snapshot ->
                            val wealth = (snapshot.wealthByPlayerId[player.playerId] ?: 0).coerceAtLeast(0)
                            val yRatio = (wealth.toFloat() / maxChartWealth.toFloat()).coerceIn(0f, 1f)
                            val x = if (pointCount == 1) width * 0.5f else idx * xStep
                            val y = height - (yRatio * height)
                            val offset = Offset(x, y)
                            points.add(offset)
                            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }

                        if (points.size >= 2) {
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(
                                    width = 2.6.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                        points.forEachIndexed { idx, pt ->
                            val isLast = idx == points.lastIndex
                            drawCircle(
                                color = lineColor,
                                radius = if (isLast) 4.5.dp.toPx() else 2.2.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }
            }
        }

        // Player legend with current wealth
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            breakdowns.forEach { player ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(player.colorHex))
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = player.playerName,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (player.isBankrupt) "Quiebra" else formatArepasCompact(player.totalWealth),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (player.isBankrupt) CrimsonAccent else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayerWealthShareBar(
    playerWealth: Int,
    maxTableWealth: Int,
    accentColor: Color,
    isBankrupt: Boolean,
    modifier: Modifier = Modifier
) {
    val ratio = if (isBankrupt || maxTableWealth <= 0) {
        0f
    } else {
        (playerWealth.toFloat() / maxTableWealth.toFloat()).coerceIn(0.04f, 1f)
    }
    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(RoundedCornerShape(999.dp))
    ) {
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        if (ratio > 0f) {
            drawRoundRect(
                color = accentColor,
                size = Size(size.width * ratio, size.height),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun WealthComparisonDashboardPreview() {
    val sampleBreakdowns = listOf(
        PlayerWealthBreakdown("p_1", "Ana", 0xFFD32F2F, cash = 920, propertyWorth = 680, buildingWorth = 250, isBankrupt = false),
        PlayerWealthBreakdown("p_2", "Luis", 0xFF1976D2, cash = 1150, propertyWorth = 320, buildingWorth = 0, isBankrupt = false),
        PlayerWealthBreakdown("p_3", "Bot 1", 0xFFEF6C00, cash = 420, propertyWorth = 450, buildingWorth = 100, isBankrupt = false)
    )
    val sampleHistory = listOf(
        WealthSnapshot(0, 1, mapOf("p_1" to 1500, "p_2" to 1500, "p_3" to 1500)),
        WealthSnapshot(1, 2, mapOf("p_1" to 1620, "p_2" to 1480, "p_3" to 1320)),
        WealthSnapshot(2, 3, mapOf("p_1" to 1850, "p_2" to 1470, "p_3" to 970))
    )
    MonopolioTheme {
        WealthComparisonDashboard(
            breakdowns = sampleBreakdowns,
            wealthHistory = sampleHistory,
            modifier = Modifier.padding(12.dp)
        )
    }
}
