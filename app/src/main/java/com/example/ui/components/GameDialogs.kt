package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.engine.MonopolyEngine
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun PropertyDetailDialog(
    tile: BoardTile,
    gameState: GameState,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val owner = tile.ownerId?.let { id -> gameState.players.firstOrNull { it.id == id } }
    val activePlayer = gameState.currentPlayer
    val isOwnedByActiveHuman = activePlayer != null && !activePlayer.isBot && tile.ownerId == activePlayer.id

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = BoardIvory,
            tonalElevation = 6.dp,
            border = BorderStroke(1.5.dp, BoardBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val headerColor = if (tile.group != ColorGroup.NONE) tile.group.color else EmeraldFelt
                val headerTextColor = if (headerColor.luminance() > 0.45f) InkCharcoal else Color.White
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerColor)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = tile.group.displayName.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = headerTextColor.copy(alpha = 0.85f)
                        )
                        Text(
                            text = tile.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                            color = headerTextColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (tile.price > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Precio de Compra", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                            Text(
                                formatArepas(tile.price),
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = InkCharcoal
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Propietario", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                            if (owner != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(10.dp).clip(CircleShape).background(owner.color))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (tile.isMortgaged) "${owner.name} (Hipotecada)" else owner.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (tile.isMortgaged) CrimsonAccent else InkCharcoal
                                    )
                                }
                            } else {
                                Text("Banco (Disponible)", style = MaterialTheme.typography.bodyMedium, color = EmeraldFelt)
                            }
                        }

                        HorizontalDivider(color = BoardCream, thickness = 1.dp)

                        val lapRentBonus = if (owner != null) {
                            MonopolyEngine.calculateIndividualRentBonus(
                                gameState.settings.limitMode,
                                owner.lapsCompleted
                            )
                        } else 0

                        when (tile.type) {
                            TileType.PROPERTY -> {
                                RentRow("Alquiler base", formatArepas(tile.rents.getOrElse(0) { 0 }))
                                RentRow("Con grupo completo", formatArepas(tile.rents.getOrElse(0) { 0 } * 2))
                                RentRow("Con 1 Casa", formatArepas(tile.rents.getOrElse(1) { 0 }))
                                RentRow("Con 2 Casas", formatArepas(tile.rents.getOrElse(2) { 0 }))
                                RentRow("Con 3 Casas", formatArepas(tile.rents.getOrElse(3) { 0 }))
                                RentRow("Con 4 Casas", formatArepas(tile.rents.getOrElse(4) { 0 }))
                                RentRow("Con Hotel", formatArepas(tile.rents.getOrElse(5) { 0 }), bold = true)
                                if (lapRentBonus > 0 && owner != null) {
                                    RentRow(
                                        "Bono Vuelta ${owner.lapsCompleted} (${owner.name})",
                                        "+${formatArepas(lapRentBonus)}",
                                        bold = true
                                    )
                                }
                                HorizontalDivider(color = BoardCream)
                                RentRow("Costo de cada Casa / Hotel", formatArepas(tile.houseCost))
                                RentRow("Valor de Hipoteca", formatArepas(tile.mortgageValue))
                            }
                            TileType.RAILROAD -> {
                                RentRow("Con 1 Estación", formatArepas(25))
                                RentRow("Con 2 Estaciones", formatArepas(50))
                                RentRow("Con 3 Estaciones", formatArepas(100))
                                RentRow("Con 4+ Estaciones", formatArepas(200), bold = true)
                                if (lapRentBonus > 0 && owner != null) {
                                    RentRow("Bono Vuelta ${owner.lapsCompleted}", "+${formatArepas(lapRentBonus)}", bold = true)
                                }
                                RentRow("Valor de Hipoteca", formatArepas(tile.mortgageValue))
                            }
                            TileType.UTILITY -> {
                                Text(
                                    "1 servicio = 4x los dados • 2 servicios = 10x • 3 o más = 14x.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkCharcoal
                                )
                                if (lapRentBonus > 0 && owner != null) {
                                    RentRow("Bono Vuelta ${owner.lapsCompleted}", "+${formatArepas(lapRentBonus)}", bold = true)
                                }
                                RentRow("Valor de Hipoteca", formatArepas(tile.mortgageValue))
                            }
                            else -> {}
                        }
                    } else {
                        val nextGo = MonopolyEngine.calculateGoSalary(
                            gameState.settings.limitMode,
                            (activePlayer?.lapsCompleted ?: 0) + 1
                        )
                        val desc = when (tile.type) {
                            TileType.GO -> "Cobra ${formatArepas(nextGo)} al pasar o caer en Salida (en modo ilimitado sube +50 tras 5 vueltas)."
                            TileType.JAIL -> "El Helicoide: de visita no pasa nada. Detenido: saca dobles, usa carta o paga ${formatArepas(50)}."
                            TileType.FREE_PARKING -> if (gameState.settings.freeParkingPotEnabled) "Casilla de descanso. ¡Si hay pozo acumulado (${formatArepas(gameState.freeParkingPot)}), te lo llevas!" else "Casilla de descanso gratuito."
                            TileType.GO_TO_JAIL -> "La GNB te envía directo a El Helicoide sin pasar por Salida."
                            TileType.TAX -> "Alcabala: debes pagar ${formatArepas(tile.taxAmount)} al Banco."
                            TileType.CHANCE -> "Roba una carta de Suerte y sigue sus instrucciones."
                            TileType.COMMUNITY_CHEST -> "Roba una carta de Caja de Comunidad y sigue sus instrucciones."
                            else -> ""
                        }
                        Text(desc, style = MaterialTheme.typography.bodyLarge, color = InkCharcoal)
                    }

                    if (isOwnedByActiveHuman && activePlayer != null) {
                        HorizontalDivider(color = BoardCream)
                        val canBuild = MonopolyEngine.canBuildHouse(gameState, activePlayer.id, tile.index)
                        val canSell = MonopolyEngine.canSellHouse(gameState, activePlayer.id, tile.index)
                        val canMortgage = MonopolyEngine.canMortgage(gameState, activePlayer.id, tile.index)
                        val canUnmortgage = MonopolyEngine.canUnmortgage(gameState, activePlayer.id, tile.index)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (tile.type == TileType.PROPERTY) {
                                Button(
                                    onClick = { onBuildHouse(tile.index) },
                                    enabled = canBuild,
                                    modifier = Modifier.weight(1f).testTag("dialog_build_button")
                                ) {
                                    Text(
                                        if (tile.houses == 4) "Hotel (${formatArepasCompact(tile.houseCost)})" else "+Casa (${formatArepasCompact(tile.houseCost)})",
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onSellHouse(tile.index) },
                                    enabled = canSell,
                                    modifier = Modifier.weight(1f).testTag("dialog_sell_house_button")
                                ) {
                                    Text("-Casa (+${formatArepasCompact(tile.houseCost / 2)})", maxLines = 1)
                                }
                            }
                        }
                        if (tile.isMortgaged) {
                            Button(
                                onClick = { onUnmortgage(tile.index) },
                                enabled = canUnmortgage,
                                modifier = Modifier.fillMaxWidth().testTag("dialog_unmortgage_button")
                            ) {
                                Text("Levantar Hipoteca (-${formatArepas(tile.unmortgageCost)})")
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMortgage(tile.index) },
                                enabled = canMortgage,
                                modifier = Modifier.fillMaxWidth().testTag("dialog_mortgage_button")
                            ) {
                                Text("Hipotecar (+${formatArepas(tile.mortgageValue)})")
                            }
                        }
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End).testTag("close_tile_dialog")
                    ) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

@Composable
private fun RentRow(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal),
            color = InkCharcoal
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = InkCharcoal
        )
    }
}

@Composable
fun BuyOrAuctionDialog(
    tile: BoardTile,
    player: Player,
    onBuy: () -> Unit,
    onAuction: () -> Unit,
    onSkipAuction: () -> Unit
) {
    val canAfford = player.cash >= tile.price
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BoardIvory,
            tonalElevation = 8.dp,
            border = BorderStroke(2.dp, PrestigeGold)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                val headerColor = if (tile.group != ColorGroup.NONE) tile.group.color else EmeraldFelt
                val headerText = if (headerColor.luminance() > 0.45f) InkCharcoal else Color.White
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerColor)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PROPIEDAD DISPONIBLE", style = MaterialTheme.typography.labelSmall, color = headerText.copy(alpha = 0.85f))
                        Text(
                            tile.name,
                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                            color = headerText,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Precio", style = MaterialTheme.typography.bodyLarge, color = MutedSage)
                        Text(
                            formatArepas(tile.price),
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = EmeraldFelt
                        )
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Tu saldo actual", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                        Text(
                            formatArepas(player.cash),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = if (canAfford) InkCharcoal else CrimsonAccent
                        )
                    }
                    if (tile.rents.isNotEmpty()) {
                        RentRow("Alquiler base", formatArepas(tile.rents.first()))
                    }
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = onBuy,
                        enabled = canAfford,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_property_button")
                    ) {
                        Text(if (canAfford) "Comprar por ${formatArepas(tile.price)}" else "Saldo insuficiente")
                    }
                    if (!canAfford) {
                        FilledTonalButton(
                            onClick = onSkipAuction,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("skip_auction_button")
                        ) {
                            Text("No hacer subasta y continuar")
                        }
                    } else {
                        TextButton(
                            onClick = onSkipAuction,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("skip_auction_button")
                        ) {
                            Text("No comprar y continuar")
                        }
                    }
                    OutlinedButton(
                        onClick = onAuction,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auction_property_button")
                    ) {
                        Text("Enviar a Subasta")
                    }
                }
            }
        }
    }
}

@Composable
fun AuctionDialog(
    auction: AuctionState,
    tile: BoardTile,
    players: List<Player>,
    onBid: (Int) -> Unit,
    onFold: () -> Unit
) {
    val currentBidder = players.firstOrNull { it.id == auction.currentBidderId }
    val leader = players.firstOrNull { it.id == auction.highestBidderId }
    val isHumanTurn = currentBidder != null && !currentBidder.isBot

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BoardIvory,
            border = BorderStroke(2.dp, PrestigeGold)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "SUBASTA EN CURSO",
                    style = MaterialTheme.typography.labelLarge,
                    color = PrestigeGold
                )
                Text(
                    tile.name,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                    color = InkCharcoal,
                    textAlign = TextAlign.Center
                )
                Surface(
                    color = BoardCream,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Puja actual", style = MaterialTheme.typography.bodyMedium, color = MutedSage)
                        Text(
                            formatArepas(auction.currentBid),
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = EmeraldFelt
                        )
                        Text(
                            text = if (leader != null) "Líder: ${leader.name}" else "Sin pujas todavía",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkCharcoal
                        )
                    }
                }

                if (currentBidder != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(10.dp).clip(CircleShape).background(currentBidder.color))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (currentBidder.isBot) "${currentBidder.name} (IA) pensando..." else "Turno de puja: ${currentBidder.name} (${formatArepas(currentBidder.cash)})",
                            style = MaterialTheme.typography.titleMedium,
                            color = InkCharcoal
                        )
                    }
                }

                if (isHumanTurn && currentBidder != null) {
                    val baseNeeded = if (auction.highestBidderId == null) 10 else auction.currentBid + 10
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 50, 100).forEach { inc ->
                            val target = if (auction.highestBidderId == null) inc else auction.currentBid + inc
                            Button(
                                onClick = { onBid(inc) },
                                enabled = currentBidder.cash >= target,
                                modifier = Modifier.weight(1f).testTag("auction_bid_$inc")
                            ) {
                                Text("+$inc arp", maxLines = 1)
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = onFold,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("auction_fold_button"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent)
                    ) {
                        Text(if (baseNeeded > currentBidder.cash) "Sin saldo - Retirarse" else "Retirarse de la subasta")
                    }
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }
        }
    }
}

@Composable
fun CardDrawnDialog(
    card: GameCard,
    onConfirm: () -> Unit
) {
    val isChance = card.deck == CardDeckType.CHANCE
    val accent = if (isChance) GroupOrange else GroupDarkBlue
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BoardIvory,
            border = BorderStroke(2.5.dp, accent)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    color = accent,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            if (isChance) Icons.Filled.HelpOutline else Icons.Filled.Inventory2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isChance) "SUERTE" else "CAJA DE COMUNIDAD",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
                Text(
                    text = card.title,
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                    color = InkCharcoal,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = card.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MutedSage,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                val isKeepable = card.action == CardActionType.GET_OUT_OF_JAIL_FREE ||
                    card.action == CardActionType.COLLECT_INVENTORY_CARD
                Button(
                    onClick = onConfirm,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("confirm_card_button")
                ) {
                    Text(if (isKeepable) "Guardar en Inventario" else "Aplicar Carta")
                }
            }
        }
    }
}

@Composable
fun DebtResolutionDialog(
    player: Player,
    debtAmount: Int,
    onOpenProperties: () -> Unit,
    onOpenInventory: () -> Unit = {},
    onDeclareBankruptcy: () -> Unit
) {
    val hasCards = player.syncedInventoryCards().isNotEmpty()
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BoardIvory,
            border = BorderStroke(2.dp, CrimsonAccent)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Filled.Warning, contentDescription = null, tint = CrimsonAccent, modifier = Modifier.size(40.dp))
                Text(
                    "Deuda Pendiente",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                    color = CrimsonAccent
                )
                Text(
                    "${player.name}, debes pagar ${formatArepas(debtAmount)} y tu efectivo actual es ${formatArepas(player.cash)}. Vende casas o hipoteca propiedades para cubrir la deuda.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkCharcoal,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onOpenProperties,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("debt_manage_properties_button")
                ) {
                    Text("Gestionar Propiedades")
                }
                if (hasCards) {
                    FilledTonalButton(
                        onClick = onOpenInventory,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("debt_open_inventory_button")
                    ) {
                        Icon(Icons.Filled.Backpack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Usar Carta del Inventario (${player.syncedInventoryCards().size})")
                    }
                }
                OutlinedButton(
                    onClick = onDeclareBankruptcy,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("declare_bankruptcy_button")
                ) {
                    Text("Declarar Bancarrota")
                }
            }
        }
    }
}

@Composable
fun TradeProposalDialog(
    gameState: GameState,
    currentPlayer: Player,
    onPropose: (TradeOffer) -> Unit,
    onDismiss: () -> Unit
) {
    val opponents = gameState.players.filter { it.id != currentPlayer.id && !it.isEliminated }
    var targetId by remember { mutableStateOf(opponents.firstOrNull()?.id ?: "") }
    val targetPlayer = opponents.firstOrNull { it.id == targetId }

    val myProps = remember(gameState.tiles, currentPlayer.id) {
        gameState.tiles.filter { it.ownerId == currentPlayer.id && it.houses == 0 }
    }
    val targetProps = remember(gameState.tiles, targetId) {
        gameState.tiles.filter { it.ownerId == targetId && it.houses == 0 }
    }

    var offeredProps by remember { mutableStateOf(setOf<Int>()) }
    var requestedProps by remember(targetId) { mutableStateOf(setOf<Int>()) }
    var offeredCash by remember { mutableIntStateOf(0) }
    var requestedCash by remember { mutableIntStateOf(0) }
    var offeredJailCards by remember { mutableIntStateOf(0) }
    var requestedJailCards by remember(targetId) { mutableIntStateOf(0) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = BoardIvory,
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Proponer Intercambio",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                    color = InkCharcoal
                )
                Spacer(Modifier.height(8.dp))
                if (opponents.isEmpty()) {
                    Text(
                        "No hay otros jugadores activos para intercambiar propiedades.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSage
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(opponents, key = { it.id }) { opp ->
                            FilterChip(
                                selected = opp.id == targetId,
                                onClick = { targetId = opp.id },
                                label = { Text(opp.name, maxLines = 1) }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Text("Tú ofreces (${formatArepas(offeredCash)} en efectivo):", style = MaterialTheme.typography.titleMedium, color = EmeraldFelt)
                        Slider(
                            value = offeredCash.toFloat(),
                            onValueChange = { offeredCash = (it / 50).toInt() * 50 },
                            valueRange = 0f..currentPlayer.cash.toFloat().coerceAtLeast(0f)
                        )
                    }
                    items(myProps, key = { "my_${it.index}" }) { tile ->
                        val selected = tile.index in offeredProps
                        TradeTileRow(tile = tile, selected = selected) {
                            offeredProps = if (selected) offeredProps - tile.index else offeredProps + tile.index
                        }
                    }
                    if (currentPlayer.jailFreeCards > 0) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Cartas 'Sal de El Helicoide' ($offeredJailCards/${currentPlayer.jailFreeCards})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkCharcoal
                                )
                                FilterChip(
                                    selected = offeredJailCards > 0,
                                    onClick = {
                                        offeredJailCards = if (offeredJailCards > 0) 0 else 1
                                    },
                                    label = { Text(if (offeredJailCards > 0) "Incluida" else "Añadir") }
                                )
                            }
                        }
                    }

                    item {
                        HorizontalDivider()
                        Text(
                            "Pides a ${targetPlayer?.name ?: ""} (${formatArepas(requestedCash)}):",
                            style = MaterialTheme.typography.titleMedium,
                            color = GroupDarkBlue
                        )
                        Slider(
                            value = requestedCash.toFloat(),
                            onValueChange = { requestedCash = (it / 50).toInt() * 50 },
                            valueRange = 0f..(targetPlayer?.cash ?: 0).toFloat().coerceAtLeast(0f)
                        )
                    }
                    items(targetProps, key = { "opp_${it.index}" }) { tile ->
                        val selected = tile.index in requestedProps
                        TradeTileRow(tile = tile, selected = selected) {
                            requestedProps = if (selected) requestedProps - tile.index else requestedProps + tile.index
                        }
                    }
                    if ((targetPlayer?.jailFreeCards ?: 0) > 0) {
                        item {
                            val maxCards = targetPlayer?.jailFreeCards ?: 0
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Cartas 'Sal de El Helicoide' ($requestedJailCards/$maxCards)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkCharcoal
                                )
                                FilterChip(
                                    selected = requestedJailCards > 0,
                                    onClick = {
                                        requestedJailCards = if (requestedJailCards > 0) 0 else 1
                                    },
                                    label = { Text(if (requestedJailCards > 0) "Pedida" else "Pedir") }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Cancelar")
                    }
                    Button(
                        onClick = {
                            if (targetPlayer != null) {
                                onPropose(
                                    TradeOffer(
                                        fromPlayerId = currentPlayer.id,
                                        toPlayerId = targetPlayer.id,
                                        offeredTileIndices = offeredProps.toList(),
                                        requestedTileIndices = requestedProps.toList(),
                                        offeredCash = offeredCash,
                                        requestedCash = requestedCash,
                                        offeredJailFreeCards = offeredJailCards,
                                        requestedJailFreeCards = requestedJailCards
                                    )
                                )
                                onDismiss()
                            }
                        },
                        enabled = targetPlayer != null && (
                            offeredProps.isNotEmpty() ||
                                requestedProps.isNotEmpty() ||
                                offeredCash > 0 ||
                                requestedCash > 0 ||
                                offeredJailCards > 0 ||
                                requestedJailCards > 0
                            ),
                        modifier = Modifier.weight(1f).testTag("send_trade_button")
                    ) {
                        Text("Enviar Oferta")
                    }
                }
            }
        }
    }
}

@Composable
private fun TradeTileRow(tile: BoardTile, selected: Boolean, onToggle: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) EmeraldFelt.copy(alpha = 0.14f) else BoardCream,
        border = BorderStroke(1.dp, if (selected) EmeraldFelt else Color.Transparent),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(if (tile.group != ColorGroup.NONE) tile.group.color else MutedSage))
            Spacer(Modifier.width(8.dp))
            Text(tile.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), color = InkCharcoal)
            Checkbox(checked = selected, onCheckedChange = { onToggle() })
        }
    }
}

@Composable
fun IncomingTradeDialog(
    offer: TradeOffer,
    gameState: GameState,
    onAccept: () -> Unit,
    onReject: () -> Unit
) {
    val from = gameState.players.firstOrNull { it.id == offer.fromPlayerId }
    val to = gameState.players.firstOrNull { it.id == offer.toPlayerId }

    AlertDialog(
        onDismissRequest = {},
        title = { Text("Oferta de Intercambio para ${to?.name ?: ""}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("${from?.name ?: "Jugador"} ofrece:", fontWeight = FontWeight.Bold)
                if (offer.offeredCash > 0) Text("• ${formatArepas(offer.offeredCash)} en efectivo")
                if (offer.offeredJailFreeCards > 0) Text("• ${offer.offeredJailFreeCards} carta(s) 'Sal de El Helicoide Gratis'")
                offer.offeredTileIndices.forEach { idx ->
                    gameState.tiles.getOrNull(idx)?.let { Text("• ${it.name}") }
                }
                if (offer.offeredCash == 0 && offer.offeredTileIndices.isEmpty() && offer.offeredJailFreeCards == 0) Text("• Nada")

                Spacer(Modifier.height(4.dp))
                Text("A cambio pide:", fontWeight = FontWeight.Bold)
                if (offer.requestedCash > 0) Text("• ${formatArepas(offer.requestedCash)} en efectivo")
                if (offer.requestedJailFreeCards > 0) Text("• ${offer.requestedJailFreeCards} carta(s) 'Sal de El Helicoide Gratis'")
                offer.requestedTileIndices.forEach { idx ->
                    gameState.tiles.getOrNull(idx)?.let { Text("• ${it.name}") }
                }
                if (offer.requestedCash == 0 && offer.requestedTileIndices.isEmpty() && offer.requestedJailFreeCards == 0) Text("• Nada")
            }
        },
        confirmButton = {
            Button(onClick = onAccept, modifier = Modifier.testTag("accept_trade_button")) {
                Text("Aceptar")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onReject, modifier = Modifier.testTag("reject_trade_button")) {
                Text("Rechazar")
            }
        }
    )
}

@Composable
fun GameOverDialog(
    gameState: GameState,
    onExitToMenu: () -> Unit
) {
    val winner = gameState.players.firstOrNull { it.id == gameState.winnerId }
    val ranked = gameState.players.sortedByDescending {
        if (it.isEliminated) -1 else MonopolyEngine.calculateNetWorth(gameState, it)
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = BoardIvory,
            border = BorderStroke(2.5.dp, PrestigeGold)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = PrestigeGold, modifier = Modifier.size(54.dp))
                Text(
                    "¡Fin de la Partida!",
                    style = MaterialTheme.typography.headlineMedium.copy(fontFamily = PlayfairFontFamily),
                    color = InkCharcoal
                )
                if (winner != null) {
                    Text(
                        "${winner.name} es el magnate ganador",
                        style = MaterialTheme.typography.titleMedium,
                        color = EmeraldFelt,
                        textAlign = TextAlign.Center
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ranked.forEachIndexed { idx, p ->
                        val worth = if (p.isEliminated) 0 else MonopolyEngine.calculateNetWorth(gameState, p)
                        val statusLabel = when {
                            p.isExpelled -> "Expulsado"
                            p.isBankrupt -> "Bancarrota"
                            else -> formatArepas(worth)
                        }
                        Surface(
                            color = BoardCream,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("#${idx + 1}", fontWeight = FontWeight.Bold, color = PrestigeGold)
                                Spacer(Modifier.width(8.dp))
                                Box(Modifier.size(10.dp).clip(CircleShape).background(p.color))
                                Spacer(Modifier.width(8.dp))
                                Text(p.name, modifier = Modifier.weight(1f), color = InkCharcoal)
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (p.isEliminated) CrimsonAccent else EmeraldFelt
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onExitToMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("game_over_home_button")
                ) {
                    Text("Volver al Menú Principal")
                }
            }
        }
    }
}

@Composable
fun InventoryDialog(
    player: Player,
    gameState: GameState,
    isLocalTurn: Boolean,
    onUseCard: (InventoryCardType) -> Unit,
    onDismiss: () -> Unit
) {
    val cards = player.syncedInventoryCards()
    val groupedCounts = cards.groupingBy { it }.eachCount()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BoardIvory,
            border = BorderStroke(2.dp, PrestigeGold),
            modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Backpack, contentDescription = null, tint = EmeraldFelt)
                        Column {
                            Text(
                                text = "Inventario de Cartas",
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                                color = InkCharcoal
                            )
                            Text(
                                text = "${player.name} • ${cards.size} guardada(s)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MutedSage
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_inventory_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar inventario", tint = InkCharcoal)
                    }
                }

                if (player.hasTaxShield || player.hasRentShield) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (player.hasTaxShield) {
                            AssistChip(
                                onClick = {},
                                label = { Text("Alcabala Exonerada Activa") },
                                leadingIcon = {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                        if (player.hasRentShield) {
                            AssistChip(
                                onClick = {},
                                label = { Text("Escudo -50% Alquiler Activo") },
                                leadingIcon = {
                                    Icon(Icons.Filled.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }

                HorizontalDivider(color = BoardCream)

                if (groupedCounts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 26.dp)
                            .testTag("empty_inventory_text"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Inventory2,
                                contentDescription = null,
                                tint = MutedSage,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Tu inventario está vacío. Cae en Suerte o Caja de Comunidad para guardar cartas como 'Sal de El Helicoide Gratis', bonos y salvoconductos.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSage,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(groupedCounts.entries.toList(), key = { it.key.name }) { (cardType, count) ->
                            val canUse = isLocalTurn && MonopolyEngine.canUseInventoryCard(gameState, player.id, cardType)
                            val cardIcon = when (cardType) {
                                InventoryCardType.GET_OUT_OF_JAIL_FREE -> Icons.Filled.VpnKey
                                InventoryCardType.ALCABALA_EXEMPTION -> Icons.Filled.VerifiedUser
                                InventoryCardType.RENT_DISCOUNT_SHIELD -> Icons.Filled.Shield
                                InventoryCardType.PETROL_BONUS -> Icons.Filled.LocalGasStation
                                InventoryCardType.EXPRESS_BOOST -> Icons.Filled.FastForward
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = BoardCream,
                                border = BorderStroke(
                                    1.dp,
                                    if (canUse) EmeraldFelt.copy(alpha = 0.65f) else BoardBorder.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(EmeraldFelt.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = cardIcon,
                                                contentDescription = null,
                                                tint = EmeraldFelt,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (count > 1) "${cardType.title} (x$count)" else cardType.title,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkCharcoal
                                            )
                                            Text(
                                                text = cardType.badgeLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = EmeraldFelt
                                            )
                                        }
                                    }
                                    Text(
                                        text = cardType.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedSage
                                    )
                                    Button(
                                        onClick = { onUseCard(cardType) },
                                        enabled = canUse,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("use_inventory_card_${cardType.name}")
                                    ) {
                                        Text(
                                            when {
                                                !isLocalTurn -> "Disponible en tu turno"
                                                canUse -> "Usar Carta"
                                                cardType == InventoryCardType.GET_OUT_OF_JAIL_FREE -> "Solo en El Helicoide"
                                                else -> "No aplicable ahora"
                                            }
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

@Composable
fun HostManagePlayersDialog(
    players: List<Player>,
    hostUid: String,
    onKickPlayer: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var confirmTarget by remember { mutableStateOf<Player?>(null) }
    val kickable = players.filter { it.userId != hostUid }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = BoardIvory,
            border = BorderStroke(2.dp, CrimsonAccent.copy(alpha = 0.65f)),
            modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Gestionar Jugadores",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = PlayfairFontFamily),
                        color = InkCharcoal
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Cerrar", tint = InkCharcoal)
                    }
                }
                Text(
                    text = "Como creador de la sala puedes expulsar jugadores inactivos o conflictivos. Sus propiedades volverán al banco.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MutedSage
                )
                HorizontalDivider(color = BoardCream)
                if (kickable.isEmpty()) {
                    Text(
                        text = "No hay otros jugadores en la sala.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSage
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f, fill = false),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(kickable, key = { it.id }) { p ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = BoardCream,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(Modifier.size(12.dp).clip(CircleShape).background(p.color))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = p.name,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = InkCharcoal
                                        )
                                        Text(
                                            text = when {
                                                p.isExpelled -> "Expulsado"
                                                p.isBankrupt -> "En bancarrota"
                                                p.inactiveTurns > 0 -> "${formatArepas(p.cash)} • Inactivo ${p.inactiveTurns}/2"
                                                else -> formatArepas(p.cash)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (p.isEliminated) CrimsonAccent else MutedSage
                                        )
                                    }
                                    if (!p.isEliminated) {
                                        OutlinedButton(
                                            onClick = { confirmTarget = p },
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonAccent),
                                            modifier = Modifier.height(48.dp).testTag("kick_active_player_${p.userId}")
                                        ) {
                                            Icon(Icons.Filled.PersonRemove, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Expulsar")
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

    confirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { confirmTarget = null },
            title = { Text("¿Expulsar a ${target.name}?") },
            text = { Text("${target.name} quedará eliminado de la partida y todas sus propiedades volverán al banco.") },
            confirmButton = {
                Button(
                    onClick = {
                        confirmTarget = null
                        onKickPlayer(target.userId)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent),
                    modifier = Modifier.testTag("confirm_kick_active_button")
                ) {
                    Text("Expulsar")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmTarget = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
