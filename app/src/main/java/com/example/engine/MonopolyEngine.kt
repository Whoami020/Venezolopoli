package com.example.engine

import com.example.data.BoardData
import com.example.model.*
import com.example.ui.theme.PLAYER_COLOR_PALETTE
import java.util.UUID
import kotlin.math.max
import kotlin.random.Random

object MonopolyEngine {

    fun calculateGoSalary(limitMode: GameLimitMode, completedLaps: Int): Int {
        if (limitMode != GameLimitMode.UNLIMITED) return 200
        return if (completedLaps > 5) 200 + (completedLaps - 5) * 50 else 200
    }

    fun calculateGoSalary(settings: GameSettings, completedLaps: Int): Int {
        val base = settings.goSalaryBase.coerceAtLeast(50)
        if (!settings.isLapInflationActive()) return base
        return if (completedLaps > 5) base + (completedLaps - 5) * 50 else base
    }

    fun calculateIndividualRentBonus(limitMode: GameLimitMode, ownerLapsCompleted: Int): Int {
        if (limitMode != GameLimitMode.UNLIMITED) return 0
        return if (ownerLapsCompleted >= 5) (ownerLapsCompleted - 4) * 50 else 0
    }

    fun calculateIndividualRentBonus(settings: GameSettings, ownerLapsCompleted: Int): Int {
        if (!settings.isLapInflationActive()) return 0
        return if (ownerLapsCompleted >= 5) (ownerLapsCompleted - 4) * 50 else 0
    }

    fun createNewMatch(
        playerConfigs: List<PlayerSetupConfig>,
        settings: GameSettings
    ): GameState {
        val usedTokens = mutableSetOf<PlayerToken>()
        val usedColors = mutableSetOf<Long>()
        val players = playerConfigs.mapIndexed { idx, cfg ->
            val uniqueToken = if (usedTokens.add(cfg.token)) {
                cfg.token
            } else {
                val fallback = PlayerToken.entries.firstOrNull { it !in usedTokens } ?: cfg.token
                usedTokens.add(fallback)
                fallback
            }
            val chosenColor = if (usedColors.add(cfg.colorHex)) {
                cfg.colorHex
            } else {
                val fallbackColor = PLAYER_COLOR_PALETTE.firstOrNull { it !in usedColors } ?: cfg.colorHex
                usedColors.add(fallbackColor)
                fallbackColor
            }
            Player(
                userId = "p_${idx + 1}",
                username = cfg.name.ifBlank { "Jugador ${idx + 1}" },
                boardPosition = 0,
                balance = settings.startingCash,
                token = uniqueToken,
                colorHex = chosenColor,
                isBot = cfg.isBot,
                lapsCompleted = 0
            )
        }
        val chanceDeck = BoardData.chanceCardsFor(settings.boardTheme)
        val chestDeck = BoardData.communityChestCardsFor(settings.boardTheme)
        val chanceOrder = chanceDeck.indices.shuffled()
        val chestOrder = chestDeck.indices.shuffled()
        val boardTiles = BoardData.createBoard(settings.boardTheme)
        val initialLowest = players.associate { it.userId to it.balance }
        return GameState(
            matchId = UUID.randomUUID().toString().take(8),
            tiles = boardTiles,
            players = players,
            currentPlayerIndex = 0,
            turnPhase = TurnPhase.WAITING_FOR_ROLL,
            settings = settings,
            logs = listOf(
                GameLogEntry(
                    id = System.currentTimeMillis(),
                    message = "¡Comienza la partida en ${settings.boardTheme.displayName}! Turno de ${players.first().name}."
                )
            ),
            chanceDeckOrder = chanceOrder,
            chestDeckOrder = chestOrder,
            lowestCashSeenByPlayer = initialLowest
        )
    }

    fun addLog(state: GameState, message: String, accentHex: Long? = null): GameState {
        val entry = GameLogEntry(
            id = System.nanoTime(),
            message = message,
            accentHex = accentHex
        )
        return state.copy(logs = (listOf(entry) + state.logs).take(40))
    }

    fun checkLimitVictory(state: GameState): GameState {
        val target = state.settings.limitMode.targetArepas ?: return state
        if (state.turnPhase == TurnPhase.GAME_OVER ||
            state.turnPhase == TurnPhase.DEBT_RESOLUTION ||
            state.turnPhase == TurnPhase.AUCTION
        ) {
            return state
        }
        val activePlayers = state.players.filter { !it.isEliminated }
        val current = state.currentPlayer
        val winner = when {
            current != null && !current.isEliminated && current.balance >= target -> current
            else -> activePlayers.filter { it.balance >= target }.maxByOrNull { it.balance }
        } ?: return state

        return addLog(
            state.copy(
                turnPhase = TurnPhase.GAME_OVER,
                winnerId = winner.id,
                pendingCard = null,
                pendingTrade = null,
                auction = null,
                debtAmount = 0,
                debtCreditorId = null
            ),
            "¡${winner.name} alcanzó la meta de ${formatArepas(target)} y gana en modo ${state.settings.limitMode.displayName}!",
            winner.colorHex
        )
    }

    fun rollDice(state: GameState, random: Random = Random.Default): GameState {
        if (state.turnPhase != TurnPhase.WAITING_FOR_ROLL) return state
        val rawPlayer = state.currentPlayer ?: return state
        val resetState = resetPlayerInactivity(state, rawPlayer.id)
        val player = resetState.currentPlayer ?: return resetState

        val dice = Dice(
            firstDie = random.nextInt(1, 7),
            secondDie = random.nextInt(1, 7)
        )
        val sum = dice.total
        val isDoubles = dice.isDoubles

        var next = resetState.copy(dice1 = dice.firstDie, dice2 = dice.secondDie)
        if (isDoubles) {
            next = incrementCounter(next, next.doublesRolledByPlayer, player.id) { map ->
                next.copy(doublesRolledByPlayer = map)
            }
        }
        next = addLog(next, "${player.name} lanzó ${dice.firstDie} + ${dice.secondDie} = $sum${if (isDoubles) " (¡Dobles!)" else ""}.", player.colorHex)

        if (player.inJail) {
            return handleJailRoll(next, player, dice.firstDie, dice.secondDie, isDoubles)
        }

        val newDoublesCount = if (isDoubles) state.consecutiveDoubles + 1 else 0
        if (newDoublesCount >= 3) {
            next = addLog(next, "¡3 dobles seguidos! La GNB traslada a ${player.name} directo a El Helicoide.", player.colorHex)
            return sendPlayerToJail(next, player.id)
        }

        next = next.copy(
            consecutiveDoubles = newDoublesCount,
            rolledDoublesThisTurn = isDoubles
        )

        return movePlayerAndResolve(next, player.id, sum, collectGo = true)
    }

    private fun handleJailRoll(
        state: GameState,
        player: Player,
        d1: Int,
        d2: Int,
        isDoubles: Boolean
    ): GameState {
        val sum = d1 + d2
        if (isDoubles) {
            val updatedPlayer = player.copy(inJail = false, jailTurns = 0)
            var next = updatePlayer(state, updatedPlayer)
                .copy(consecutiveDoubles = 0, rolledDoublesThisTurn = false)
            next = incrementCounter(next, next.jailDoublesExitByPlayer, player.id) { map ->
                next.copy(jailDoublesExitByPlayer = map)
            }
            next = addLog(next, "¡Dobles! ${player.name} sale de El Helicoide y avanza $sum casillas.", player.colorHex)
            return movePlayerAndResolve(next, player.id, sum, collectGo = true)
        }

        val nextJailTurns = player.jailTurns + 1
        if (nextJailTurns >= 3) {
            // Forced to pay 50 arepas fine on 3rd failed roll and move
            val freed = player.copy(inJail = false, jailTurns = 0)
            var next = updatePlayer(state, freed).copy(rolledDoublesThisTurn = false, consecutiveDoubles = 0)
            next = addLog(next, "${player.name} cumple 3 turnos en El Helicoide y paga ${formatArepas(50)} de fianza.", player.colorHex)
            next = chargePlayer(next, player.id, 50, creditorId = null)
            next = incrementCounter(next, next.bailPaidByPlayer, player.id) { map ->
                next.copy(bailPaidByPlayer = map)
            }
            if (next.turnPhase == TurnPhase.DEBT_RESOLUTION || next.turnPhase == TurnPhase.GAME_OVER) {
                return next
            }
            return movePlayerAndResolve(next, player.id, sum, collectGo = true)
        } else {
            val stayed = player.copy(jailTurns = nextJailTurns)
            var next = updatePlayer(state, stayed).copy(
                turnPhase = TurnPhase.TURN_END,
                rolledDoublesThisTurn = false,
                consecutiveDoubles = 0
            )
            next = addLog(next, "${player.name} no sacó dobles y sigue en El Helicoide ($nextJailTurns/3).", player.colorHex)
            return next
        }
    }

    fun payJailFine(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.WAITING_FOR_ROLL) return state
        val player = state.currentPlayer ?: return state
        if (!player.inJail || player.cash < 50) return state
        val updated = player.copy(balance = player.balance - 50, inJail = false, jailTurns = 0, inactiveTurns = 0)
        var next = updatePlayer(state, updated)
        if (state.settings.freeParkingPotEnabled) {
            next = next.copy(freeParkingPot = next.freeParkingPot + 50)
        }
        next = incrementCounter(next, next.bailPaidByPlayer, player.id) { map ->
            next.copy(bailPaidByPlayer = map)
        }
        return addLog(next, "${player.name} pagó ${formatArepas(50)} para salir de El Helicoide. ¡Tira los dados!", player.colorHex)
    }

    fun useJailFreeCard(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.WAITING_FOR_ROLL) return state
        val player = state.currentPlayer ?: return state
        if (!player.inJail || player.jailFreeCards <= 0) return state
        val remainingCards = consumeInventoryCard(player.syncedInventoryCards(), InventoryCardType.GET_OUT_OF_JAIL_FREE)
        val updated = player.copy(
            inJail = false,
            jailTurns = 0,
            inactiveTurns = 0,
            inventoryCards = remainingCards,
            jailFreeCards = remainingCards.count { it == InventoryCardType.GET_OUT_OF_JAIL_FREE }
        )
        var next = updatePlayer(state, updated)
        next = incrementCounter(next, next.jailCardExitByPlayer, player.id) { map ->
            next.copy(jailCardExitByPlayer = map)
        }
        return addLog(next, "${player.name} usó su carta 'Sal de El Helicoide Gratis'.", player.colorHex)
    }

    private fun movePlayerAndResolve(
        state: GameState,
        playerId: String,
        steps: Int,
        collectGo: Boolean
    ): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        val boardSize = state.boardSize.coerceAtLeast(1)
        val oldPos = player.position
        val newPos = (oldPos + steps + boardSize) % boardSize
        var next = state
        var newCash = player.cash
        var newLaps = player.lapsCompleted

        val passedOrLandedGo = steps > 0 && (oldPos + steps >= boardSize)
        if (passedOrLandedGo) {
            newLaps += 1
            if (collectGo) {
                val salary = calculateGoSalary(state.settings, newLaps)
                newCash += salary
                val bonusSuffix = if (salary > state.settings.goSalaryBase) " (Vuelta #$newLaps, inflación +50/vuelta)" else ""
                next = addLog(next, "${player.name} pasó por Salida y cobró ${formatArepas(salary)}$bonusSuffix.", player.colorHex)
            }
        }

        val movedPlayer = player.copy(
            boardPosition = newPos,
            balance = newCash,
            lapsCompleted = newLaps
        )
        next = updatePlayer(next, movedPlayer)
        return resolveTileLanding(next, movedPlayer.id, newPos)
    }

    private fun moveToTileDirect(
        state: GameState,
        playerId: String,
        targetTile: Int,
        collectGoIfPassed: Boolean
    ): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        val boardSize = state.boardSize.coerceAtLeast(1)
        val safeTarget = targetTile.coerceIn(0, boardSize - 1)
        val oldPos = player.position
        var next = state
        var newCash = player.cash
        var newLaps = player.lapsCompleted

        if (collectGoIfPassed && safeTarget <= oldPos && oldPos != 0) {
            newLaps += 1
            val salary = calculateGoSalary(state.settings, newLaps)
            newCash += salary
            next = addLog(next, "${player.name} pasó por Salida y cobró ${formatArepas(salary)}.", player.colorHex)
        }
        val moved = player.copy(
            boardPosition = safeTarget,
            balance = newCash,
            lapsCompleted = newLaps
        )
        next = updatePlayer(next, moved)
        return resolveTileLanding(next, playerId, safeTarget)
    }

    private fun resolveTileLanding(state: GameState, playerId: String, tileIndex: Int): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        val tile = state.tiles.getOrNull(tileIndex) ?: return state.copy(turnPhase = TurnPhase.TURN_END)

        val resolved = when (tile.type) {
            TileType.GO -> {
                val next = addLog(state, "${player.name} cayó en Salida.", player.colorHex)
                next.copy(turnPhase = TurnPhase.TURN_END)
            }
            TileType.JAIL -> {
                val next = incrementCounter(state, state.helicoideVisitsByPlayer, player.id) { map ->
                    state.copy(helicoideVisitsByPlayer = map)
                }
                addLog(next, "${player.name} está de visita en El Helicoide.", player.colorHex)
                    .copy(turnPhase = TurnPhase.TURN_END)
            }
            TileType.FREE_PARKING -> {
                if (state.settings.freeParkingPotEnabled && state.freeParkingPot > 0) {
                    val pot = state.freeParkingPot
                    val updated = player.copy(balance = player.balance + pot)
                    var next = updatePlayer(state, updated).copy(freeParkingPot = 0, turnPhase = TurnPhase.TURN_END)
                    next = incrementCounter(next, next.freeParkingCollectedByPlayer, player.id) { map ->
                        next.copy(freeParkingCollectedByPlayer = map)
                    }
                    next = addLog(next, "¡${player.name} ganó el pozo de Parking Gratuito: ${formatArepas(pot)}!", player.colorHex)
                    next
                } else {
                    addLog(state, "${player.name} descansa en Parking Gratuito.", player.colorHex)
                        .copy(turnPhase = TurnPhase.TURN_END)
                }
            }
            TileType.GO_TO_JAIL -> {
                val next = addLog(state, "¡La GNB detuvo a ${player.name} y lo envió a El Helicoide!", player.colorHex)
                sendPlayerToJail(next, player.id)
            }
            TileType.TAX -> {
                if (player.hasTaxShield) {
                    val shielded = updatePlayer(state, player.copy(hasTaxShield = false))
                    addLog(
                        shielded,
                        "¡${player.name} usó su Salvoconducto de Alcabala y evitó pagar ${formatArepas(tile.taxAmount)}!",
                        player.colorHex
                    ).copy(turnPhase = TurnPhase.TURN_END)
                } else {
                    var next = addLog(state, "${player.name} debe pagar ${tile.name} (${formatArepas(tile.taxAmount)}).", player.colorHex)
                    next = chargePlayer(next, player.id, tile.taxAmount, creditorId = null)
                    next = incrementCounter(next, next.taxesPaidByPlayer, player.id, delta = tile.taxAmount) { map ->
                        next.copy(taxesPaidByPlayer = map)
                    }
                    if (next.turnPhase != TurnPhase.DEBT_RESOLUTION && next.turnPhase != TurnPhase.GAME_OVER) {
                        next = next.copy(turnPhase = TurnPhase.TURN_END)
                    }
                    next
                }
            }
            TileType.CHANCE -> drawCard(state, CardDeckType.CHANCE)
            TileType.COMMUNITY_CHEST -> drawCard(state, CardDeckType.COMMUNITY_CHEST)
            TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY -> {
                val ownerId = tile.ownerId
                when {
                    ownerId == null -> {
                        state.copy(turnPhase = TurnPhase.AWAITING_BUY_DECISION)
                    }
                    ownerId == player.id -> {
                        addLog(state, "${player.name} visitó su propia propiedad (${tile.name}).", player.colorHex)
                            .copy(turnPhase = TurnPhase.TURN_END)
                    }
                    tile.isMortgaged -> {
                        addLog(state, "${tile.name} está hipotecada. No se cobra alquiler.", player.colorHex)
                            .copy(turnPhase = TurnPhase.TURN_END)
                    }
                    else -> {
                        val baseRent = calculateRent(state, tile, state.dice1 + state.dice2)
                        val ownerName = state.players.firstOrNull { it.id == ownerId }?.name ?: "Propietario"
                        val (workingState, finalRent, usedShield) = if (player.hasRentShield && baseRent > 0) {
                            val discounted = (baseRent / 2).coerceAtLeast(1)
                            Triple(
                                updatePlayer(state, player.copy(hasRentShield = false)),
                                discounted,
                                true
                            )
                        } else {
                            Triple(state, baseRent, false)
                        }
                        val logText = if (usedShield) {
                            "${player.name} activó su Escudo de Inquilino (50%) y paga ${formatArepas(finalRent)} a $ownerName por ${tile.name}."
                        } else {
                            "${player.name} paga ${formatArepas(finalRent)} de alquiler a $ownerName por ${tile.name}."
                        }
                        var next = addLog(workingState, logText, player.colorHex)
                        next = chargePlayer(next, player.id, finalRent, creditorId = ownerId)
                        if (next.turnPhase != TurnPhase.DEBT_RESOLUTION && next.turnPhase != TurnPhase.GAME_OVER) {
                            next = next.copy(turnPhase = TurnPhase.TURN_END)
                        }
                        next
                    }
                }
            }
        }
        return checkLimitVictory(resolved)
    }

    fun calculateRent(state: GameState, tile: BoardTile, diceRoll: Int): Int {
        val ownerId = tile.ownerId ?: return 0
        if (tile.isMortgaged) return 0
        val baseRent = when (tile.type) {
            TileType.PROPERTY -> {
                val houses = tile.houses.coerceIn(0, 5)
                if (houses > 0) {
                    tile.rents.getOrElse(houses) { tile.rents.firstOrNull() ?: 0 }
                } else {
                    val base = tile.rents.firstOrNull() ?: 0
                    if (ownsColorGroup(state.tiles, ownerId, tile.group)) base * 2 else base
                }
            }
            TileType.RAILROAD -> {
                val count = state.tiles.count { it.type == TileType.RAILROAD && it.ownerId == ownerId && !it.isMortgaged }
                tile.rents.getOrElse((count - 1).coerceIn(0, 3)) { 25 }
            }
            TileType.UTILITY -> {
                val count = state.tiles.count { it.type == TileType.UTILITY && it.ownerId == ownerId && !it.isMortgaged }
                val multiplier = if (count >= 2) 10 else 4
                diceRoll * multiplier
            }
            else -> 0
        }
        if (baseRent <= 0) return 0
        val ownerLaps = state.players.firstOrNull { it.id == ownerId }?.lapsCompleted ?: 0
        val inflationBonus = calculateIndividualRentBonus(state.settings, ownerLaps)
        return baseRent + inflationBonus
    }

    fun ownsColorGroup(tiles: List<BoardTile>, ownerId: String, group: ColorGroup): Boolean {
        if (group == ColorGroup.NONE || group == ColorGroup.RAILROAD || group == ColorGroup.UTILITY) return false
        val groupTiles = tiles.filter { it.group == group }
        return groupTiles.isNotEmpty() && groupTiles.all { it.ownerId == ownerId }
    }

    fun buyCurrentProperty(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.AWAITING_BUY_DECISION) return state
        val player = state.currentPlayer ?: return state
        val tile = state.currentTile ?: return state
        if (tile.ownerId != null || player.cash < tile.price) return state

        val updatedPlayer = player.copy(balance = player.balance - tile.price, inactiveTurns = 0)
        val updatedTile = tile.copy(ownerId = player.id)
        var next = updatePlayer(state, updatedPlayer)
        next = updateTile(next, updatedTile)
        next = addLog(next, "${player.name} compró ${tile.name} por ${formatArepas(tile.price)}.", player.colorHex)
        return checkLimitVictory(next.copy(turnPhase = TurnPhase.TURN_END))
    }

    fun declinePurchaseWithoutAuction(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.AWAITING_BUY_DECISION) return state
        val player = state.currentPlayer ?: return state
        val tile = state.currentTile ?: return state
        val reset = resetPlayerInactivity(state, player.id)
        val next = addLog(
            reset,
            "${player.name} decidió no comprar ni subastar ${tile.name}.",
            player.colorHex
        )
        return next.copy(turnPhase = TurnPhase.TURN_END)
    }

    fun startAuctionForCurrentTile(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.AWAITING_BUY_DECISION) return state
        val tile = state.currentTile ?: return state
        val currentId = state.currentPlayer?.id
        val working = if (currentId != null) resetPlayerInactivity(state, currentId) else state
        val activeBidders = working.players.filter { !it.isEliminated }.map { it.id }
        if (activeBidders.isEmpty()) return working.copy(turnPhase = TurnPhase.TURN_END)

        val auction = AuctionState(
            tileIndex = tile.index,
            currentBid = 10,
            highestBidderId = null,
            activeBidderIds = activeBidders,
            currentTurnBidderIndex = 0
        )
        val next = working.copy(turnPhase = TurnPhase.AUCTION, auction = auction)
        return addLog(next, "¡Subasta iniciada por ${tile.name} desde ${formatArepas(10)}!")
    }

    fun placeAuctionBid(state: GameState, increment: Int): GameState {
        val auction = state.auction ?: return state
        if (state.turnPhase != TurnPhase.AUCTION) return state
        val bidderId = auction.currentBidderId ?: return state
        val bidder = state.players.firstOrNull { it.id == bidderId } ?: return state

        val newBid = if (auction.highestBidderId == null) max(10, increment) else auction.currentBid + increment
        if (bidder.cash < newBid) return state

        val nextIdx = if (auction.activeBidderIds.size <= 1) 0 else (auction.currentTurnBidderIndex + 1) % auction.activeBidderIds.size
        val updatedAuction = auction.copy(
            currentBid = newBid,
            highestBidderId = bidder.id,
            currentTurnBidderIndex = nextIdx
        )
        var next = resetPlayerInactivity(state, bidder.id).copy(auction = updatedAuction)
        next = addLog(next, "${bidder.name} puja ${formatArepas(newBid)} en la subasta.", bidder.colorHex)

        if (updatedAuction.activeBidderIds.size == 1 && updatedAuction.highestBidderId == bidder.id) {
            return finalizeAuction(next)
        }
        return next
    }

    fun foldAuction(state: GameState): GameState {
        val auction = state.auction ?: return state
        if (state.turnPhase != TurnPhase.AUCTION) return state
        val bidderId = auction.currentBidderId ?: return state
        val bidder = state.players.firstOrNull { it.id == bidderId }

        val remaining = auction.activeBidderIds.filter { it != bidderId }
        var next = if (bidder != null) addLog(state, "${bidder.name} se retira de la subasta.") else state

        if (remaining.isEmpty()) {
            return addLog(next.copy(auction = null, turnPhase = TurnPhase.TURN_END), "Nadie compró la propiedad en subasta.")
        }
        if (remaining.size == 1 && auction.highestBidderId == remaining.first()) {
            next = next.copy(auction = auction.copy(activeBidderIds = remaining, currentTurnBidderIndex = 0))
            return finalizeAuction(next)
        }

        val nextIdx = auction.currentTurnBidderIndex % remaining.size
        val updatedAuction = auction.copy(activeBidderIds = remaining, currentTurnBidderIndex = nextIdx)
        return next.copy(auction = updatedAuction)
    }

    fun startPublicAuction(
        state: GameState,
        tileIndex: Int,
        decliningPlayerId: String? = null,
        includeDecliningPlayer: Boolean = false,
        startingBid: Int = 10
    ): GameState {
        val tile = state.tiles.getOrNull(tileIndex) ?: return state
        val isPurchasable = tile.type in listOf(TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY) && tile.price > 0
        if (!isPurchasable || tile.ownerId != null) return state

        val eligiblePlayers = state.players.filter { !it.isEliminated }
        val otherPlayers = eligiblePlayers.filter { it.id != decliningPlayerId }
        val orderedBidders = if (includeDecliningPlayer) {
            val declining = eligiblePlayers.firstOrNull { it.id == decliningPlayerId }
            if (declining != null) otherPlayers + declining else otherPlayers
        } else {
            otherPlayers
        }.map { it.id }

        if (orderedBidders.isEmpty()) {
            return state.copy(turnPhase = TurnPhase.TURN_END, auction = null)
        }

        val auction = AuctionState(
            tileIndex = tile.index,
            currentBid = startingBid.coerceAtLeast(1),
            highestBidderId = null,
            activeBidderIds = orderedBidders,
            currentTurnBidderIndex = 0
        )
        val next = state.copy(turnPhase = TurnPhase.AUCTION, auction = auction)
        return addLog(next, "¡Subasta pública iniciada por ${tile.name} desde ${formatArepas(auction.currentBid)}!")
    }

    fun submitAuctionBid(state: GameState, playerId: String, bidAmount: Int): GameState {
        val auction = state.auction ?: return state
        if (state.turnPhase != TurnPhase.AUCTION) return state
        if (playerId !in auction.activeBidderIds) return state
        val bidder = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return state

        val minRequired = if (auction.highestBidderId == null) auction.currentBid else auction.currentBid + 1
        if (bidAmount < minRequired || bidder.cash < bidAmount) return state

        val bidderIdx = auction.activeBidderIds.indexOf(playerId)
        val nextIdx = if (auction.activeBidderIds.size <= 1) 0 else (bidderIdx + 1) % auction.activeBidderIds.size
        val updatedAuction = auction.copy(
            currentBid = bidAmount,
            highestBidderId = bidder.id,
            currentTurnBidderIndex = nextIdx
        )
        var next = state.copy(auction = updatedAuction)
        next = addLog(next, "${bidder.name} puja ${formatArepas(bidAmount)} en la subasta.", bidder.colorHex)

        if (updatedAuction.activeBidderIds.size == 1 && updatedAuction.highestBidderId == bidder.id) {
            return finalizeAuction(next)
        }
        return next
    }

    fun withdrawFromAuction(state: GameState, playerId: String): GameState {
        val auction = state.auction ?: return state
        if (state.turnPhase != TurnPhase.AUCTION) return state
        if (playerId !in auction.activeBidderIds) return state
        val bidder = state.players.firstOrNull { it.id == playerId }

        val remaining = auction.activeBidderIds.filter { it != playerId }
        var next = if (bidder != null) addLog(state, "${bidder.name} se retira de la subasta.") else state

        if (remaining.isEmpty()) {
            return addLog(next.copy(auction = null, turnPhase = TurnPhase.TURN_END), "Nadie compró la propiedad en subasta.")
        }
        if (remaining.size == 1 && auction.highestBidderId == remaining.first()) {
            next = next.copy(auction = auction.copy(activeBidderIds = remaining, currentTurnBidderIndex = 0))
            return finalizeAuction(next)
        }

        val nextIdx = auction.currentTurnBidderIndex % remaining.size
        val updatedAuction = auction.copy(activeBidderIds = remaining, currentTurnBidderIndex = nextIdx)
        return next.copy(auction = updatedAuction)
    }

    fun finalizeAuction(state: GameState): GameState {
        val auction = state.auction ?: return state.copy(turnPhase = TurnPhase.TURN_END)
        val winnerId = auction.highestBidderId ?: return addLog(
            state.copy(auction = null, turnPhase = TurnPhase.TURN_END),
            "La subasta terminó sin ofertas."
        )
        val winner = state.players.firstOrNull { it.id == winnerId } ?: return state.copy(auction = null, turnPhase = TurnPhase.TURN_END)
        val tile = state.tiles.getOrNull(auction.tileIndex) ?: return state.copy(auction = null, turnPhase = TurnPhase.TURN_END)

        val updatedWinner = winner.copy(balance = (winner.balance - auction.currentBid).coerceAtLeast(0))
        val updatedTile = tile.copy(ownerId = winner.id)
        var next = updatePlayer(state, updatedWinner)
        next = updateTile(next, updatedTile)
        next = incrementCounter(next, next.auctionsWonByPlayer, winner.id) { map ->
            next.copy(auctionsWonByPlayer = map)
        }
        next = next.copy(auction = null, turnPhase = TurnPhase.TURN_END)
        next = addLog(next, "¡${winner.name} ganó la subasta de ${tile.name} por ${formatArepas(auction.currentBid)}!", winner.colorHex)
        return checkLimitVictory(next)
    }

    private fun drawCard(state: GameState, deckType: CardDeckType): GameState {
        val currentId = state.currentPlayer?.id
        val theme = state.settings.boardTheme
        val (card, updatedState) = if (deckType == CardDeckType.CHANCE) {
            val deck = BoardData.chanceCardsFor(theme)
            val order = state.chanceDeckOrder.ifEmpty { deck.indices.toList() }
            val idx = order.first().coerceIn(0, (deck.size - 1).coerceAtLeast(0))
            val rotated = order.drop(1) + idx
            deck[idx] to state.copy(chanceDeckOrder = rotated)
        } else {
            val deck = BoardData.communityChestCardsFor(theme)
            val order = state.chestDeckOrder.ifEmpty { deck.indices.toList() }
            val idx = order.first().coerceIn(0, (deck.size - 1).coerceAtLeast(0))
            val rotated = order.drop(1) + idx
            deck[idx] to state.copy(chestDeckOrder = rotated)
        }
        var next = updatedState.copy(pendingCard = card, turnPhase = TurnPhase.CARD_DRAWN)
        if (currentId != null) {
            next = incrementCounter(next, next.cardsDrawnByPlayer, currentId) { map ->
                next.copy(cardsDrawnByPlayer = map)
            }
        }
        return next
    }

    private fun resolveMoveTargetForBoard(state: GameState, card: Card): Int {
        val rawTarget = card.targetTile
        val boardSize = state.boardSize.coerceAtLeast(40)
        if (rawTarget == 0) return 0
        val isThemeSpecificCard = !card.id.startsWith("ch") && !card.id.startsWith("cc")
        if (isThemeSpecificCard || boardSize == 40) {
            val direct = rawTarget.coerceIn(0, boardSize - 1)
            val directTile = state.tiles.getOrNull(direct)
            return if (directTile != null && directTile.type != TileType.GO_TO_JAIL) direct else (direct + 1) % boardSize
        }
        val scaled = ((rawTarget.toFloat() / 40f) * boardSize).toInt().coerceIn(1, boardSize - 1)
        val tile = state.tiles.getOrNull(scaled)
        if (tile != null && tile.type != TileType.GO_TO_JAIL) return scaled
        return (scaled + 1) % boardSize
    }

    fun applyPendingCard(state: GameState): GameState {
        val card = state.pendingCard ?: return state.copy(turnPhase = TurnPhase.TURN_END)
        val rawPlayer = state.currentPlayer ?: return state.copy(pendingCard = null, turnPhase = TurnPhase.TURN_END)
        var next = resetPlayerInactivity(state, rawPlayer.id).copy(pendingCard = null)
        val player = next.currentPlayer ?: rawPlayer
        next = addLog(next, "${player.name} sacó carta: ${card.title}.", player.colorHex)

        val afterCard = when (card.action) {
            CardActionType.COLLECT_BANK -> {
                next = updatePlayer(next, player.copy(balance = player.balance + card.amount))
                next.copy(turnPhase = TurnPhase.TURN_END)
            }
            CardActionType.PAY_BANK -> {
                next = chargePlayer(next, player.id, card.amount, creditorId = null)
                if (next.turnPhase != TurnPhase.DEBT_RESOLUTION && next.turnPhase != TurnPhase.GAME_OVER) {
                    next.copy(turnPhase = TurnPhase.TURN_END)
                } else next
            }
            CardActionType.MOVE_TO -> {
                val resolvedTarget = resolveMoveTargetForBoard(next, card)
                moveToTileDirect(
                    next,
                    player.id,
                    resolvedTarget,
                    collectGoIfPassed = resolvedTarget != 0 || player.position != 0
                )
            }
            CardActionType.MOVE_BACK -> {
                val boardSize = next.boardSize.coerceAtLeast(1)
                val target = (player.position - card.amount + boardSize) % boardSize
                val moved = player.copy(boardPosition = target)
                next = updatePlayer(next, moved)
                resolveTileLanding(next, player.id, target)
            }
            CardActionType.NEAREST_RAILROAD -> {
                val railroads = next.tiles.filter { it.type == TileType.RAILROAD }.map { it.index }
                val target = if (railroads.isEmpty()) {
                    player.position
                } else {
                    railroads.firstOrNull { it > player.position } ?: railroads.first()
                }
                moveToTileDirect(next, player.id, target, collectGoIfPassed = true)
            }
            CardActionType.NEAREST_UTILITY -> {
                val utilities = next.tiles.filter { it.type == TileType.UTILITY }.map { it.index }
                val target = if (utilities.isEmpty()) {
                    player.position
                } else {
                    utilities.firstOrNull { it > player.position } ?: utilities.first()
                }
                moveToTileDirect(next, player.id, target, collectGoIfPassed = true)
            }
            CardActionType.GO_TO_JAIL -> sendPlayerToJail(next, player.id)
            CardActionType.GET_OUT_OF_JAIL_FREE -> {
                val currentSynced = player.syncedInventoryCards()
                val newCards = if (currentSynced.size < 16) {
                    currentSynced + InventoryCardType.GET_OUT_OF_JAIL_FREE
                } else {
                    currentSynced
                }
                next = updatePlayer(
                    next,
                    player.copy(
                        inventoryCards = newCards,
                        jailFreeCards = newCards.count { it == InventoryCardType.GET_OUT_OF_JAIL_FREE }
                    )
                )
                next = addLog(next, "${player.name} guardó 'Sal de El Helicoide Gratis' en su inventario.", player.colorHex)
                next.copy(turnPhase = TurnPhase.TURN_END)
            }
            CardActionType.COLLECT_INVENTORY_CARD -> {
                val cardType = card.inventoryCardType
                if (cardType != null) {
                    val currentSynced = player.syncedInventoryCards()
                    val newCards = if (currentSynced.size < 16) currentSynced + cardType else currentSynced
                    next = updatePlayer(
                        next,
                        player.copy(
                            inventoryCards = newCards,
                            jailFreeCards = newCards.count { it == InventoryCardType.GET_OUT_OF_JAIL_FREE }
                        )
                    )
                    next = addLog(next, "${player.name} guardó '${cardType.title}' en su inventario.", player.colorHex)
                }
                next.copy(turnPhase = TurnPhase.TURN_END)
            }
            CardActionType.COLLECT_FROM_ALL -> {
                var totalCollected = 0
                val updatedPlayers = next.players.map { other ->
                    if (other.id != player.id && !other.isEliminated) {
                        val paid = minOf(other.cash, card.amount)
                        totalCollected += paid
                        other.copy(balance = other.balance - paid)
                    } else other
                }
                next = next.copy(players = updatedPlayers)
                val receiver = next.players.first { it.id == player.id }
                next = updatePlayer(next, receiver.copy(balance = receiver.balance + totalCollected))
                next.copy(turnPhase = TurnPhase.TURN_END)
            }
            CardActionType.PAY_ALL_PLAYERS -> {
                val others = next.players.filter { it.id != player.id && !it.isEliminated }
                val total = others.size * card.amount
                if (player.cash >= total) {
                    val updated = next.players.map { p ->
                        when {
                            p.id == player.id -> p.copy(balance = p.balance - total)
                            !p.isEliminated -> p.copy(balance = p.balance + card.amount)
                            else -> p
                        }
                    }
                    next.copy(players = updated, turnPhase = TurnPhase.TURN_END)
                } else {
                    chargePlayer(next, player.id, total, creditorId = null)
                }
            }
            CardActionType.REPAIRS -> {
                val ownedTiles = next.tiles.filter { it.ownerId == player.id }
                val houses = ownedTiles.sumOf { if (it.houses in 1..4) it.houses else 0 }
                val hotels = ownedTiles.count { it.houses == 5 }
                val cost = houses * card.perHouseCost + hotels * card.perHotelCost
                if (cost == 0) {
                    addLog(next, "${player.name} no tiene construcciones que reparar.").copy(turnPhase = TurnPhase.TURN_END)
                } else {
                    next = chargePlayer(next, player.id, cost, creditorId = null)
                    if (next.turnPhase != TurnPhase.DEBT_RESOLUTION && next.turnPhase != TurnPhase.GAME_OVER) {
                        next.copy(turnPhase = TurnPhase.TURN_END)
                    } else next
                }
            }
        }
        return checkLimitVictory(afterCard)
    }

    private fun sendPlayerToJail(state: GameState, playerId: String): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        val jailPos = state.settings.boardTheme.jailIndex.coerceIn(0, (state.boardSize - 1).coerceAtLeast(0))
        val jailed = player.copy(boardPosition = jailPos, inJail = true, jailTurns = 0)
        var next = updatePlayer(state, jailed).copy(
            turnPhase = TurnPhase.TURN_END,
            consecutiveDoubles = 0,
            rolledDoublesThisTurn = false
        )
        next = incrementCounter(next, next.helicoideVisitsByPlayer, player.id) { map ->
            next.copy(helicoideVisitsByPlayer = map)
        }
        return next
    }

    private fun chargePlayer(
        state: GameState,
        playerId: String,
        amount: Int,
        creditorId: String?
    ): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        if (player.cash >= amount) {
            var next = updatePlayer(state, player.copy(balance = player.balance - amount))
            if (creditorId != null) {
                val creditor = next.players.firstOrNull { it.id == creditorId }
                if (creditor != null) {
                    next = updatePlayer(next, creditor.copy(balance = creditor.balance + amount))
                    next = incrementCounter(next, next.rentCollectedByPlayer, creditor.id, delta = amount) { map ->
                        next.copy(rentCollectedByPlayer = map)
                    }
                }
            } else if (state.settings.freeParkingPotEnabled) {
                next = next.copy(freeParkingPot = next.freeParkingPot + amount)
            }
            return next
        }

        // Needs debt resolution (sell houses / mortgage / bankrupt)
        return state.copy(
            turnPhase = TurnPhase.DEBT_RESOLUTION,
            debtAmount = amount,
            debtCreditorId = creditorId
        )
    }

    fun tryPayPendingDebt(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.DEBT_RESOLUTION) return state
        val player = state.currentPlayer ?: return state
        if (player.cash < state.debtAmount) return state

        val amount = state.debtAmount
        val creditorId = state.debtCreditorId
        var next = updatePlayer(state, player.copy(balance = player.balance - amount))
        if (creditorId != null) {
            val creditor = next.players.firstOrNull { it.id == creditorId }
            if (creditor != null) {
                next = updatePlayer(next, creditor.copy(balance = creditor.balance + amount))
                next = incrementCounter(next, next.rentCollectedByPlayer, creditor.id, delta = amount) { map ->
                    next.copy(rentCollectedByPlayer = map)
                }
            }
        } else if (state.settings.freeParkingPotEnabled) {
            next = next.copy(freeParkingPot = next.freeParkingPot + amount)
        }
        next = addLog(next, "${player.name} saldó su deuda de ${formatArepas(amount)}.", player.colorHex)
        return checkLimitVictory(
            next.copy(
                turnPhase = TurnPhase.TURN_END,
                debtAmount = 0,
                debtCreditorId = null
            )
        )
    }

    fun calculateLiquidationCapacity(state: GameState, playerId: String): Int {
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return 0
        val assetLiquidationValue = state.tiles
            .filter { it.ownerId == player.id }
            .sumOf { tile ->
                val buildingRefund = tile.houses * (tile.houseCost / 2)
                val mortgage = if (!tile.isMortgaged) tile.mortgageValue else 0
                buildingRefund + mortgage
            }
        return player.balance + assetLiquidationValue
    }

    fun canCoverDebt(state: GameState, playerId: String, amount: Int): Boolean {
        if (amount <= 0) {
            return state.players.any { it.id == playerId && !it.isEliminated }
        }
        return calculateLiquidationCapacity(state, playerId) >= amount
    }

    fun declareBankruptcy(
        state: GameState,
        playerId: String = state.currentPlayer?.id ?: "",
        releasePropertiesToBank: Boolean = false
    ): GameState {
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return state
        val isCurrentPlayer = state.currentPlayer?.id == player.id
        val creditorId = if (releasePropertiesToBank) null else state.debtCreditorId

        val creditor = creditorId?.let { id ->
            state.players.firstOrNull { it.id == id && !it.isEliminated && it.id != player.id }
        }
        var next = state
        if (creditor != null) {
            next = updatePlayer(next, creditor.copy(balance = creditor.balance + player.balance))
            next = incrementCounter(next, next.bankruptciesCausedByPlayer, creditor.id) { map ->
                next.copy(bankruptciesCausedByPlayer = map)
            }
        }

        val updatedTiles = next.tiles.map { tile ->
            if (tile.ownerId == player.id) {
                if (creditor != null) {
                    tile.copy(ownerId = creditor.id, houses = 0)
                } else {
                    tile.copy(ownerId = null, houses = 0, isMortgaged = false)
                }
            } else tile
        }

        val bankruptPlayer = player.copy(
            balance = 0,
            isBankrupt = true,
            inJail = false,
            jailTurns = 0,
            jailFreeCards = 0,
            inventoryCards = emptyList(),
            hasTaxShield = false,
            hasRentShield = false
        )
        next = updatePlayer(next.copy(tiles = updatedTiles), bankruptPlayer)
        next = addLog(next, "¡${player.name} cayó en bancarrota y quedó eliminado!", player.colorHex)

        val remaining = next.players.filter { !it.isEliminated }
        if (next.players.size == 1) {
            return addLog(
                next.copy(
                    turnPhase = TurnPhase.GAME_OVER,
                    winnerId = null,
                    debtAmount = 0,
                    debtCreditorId = null
                ),
                "¡${player.name} cayó en bancarrota! Fin de la partida en solitario."
            )
        }
        if (remaining.size <= 1) {
            val winner = remaining.firstOrNull()
            return addLog(
                next.copy(
                    turnPhase = TurnPhase.GAME_OVER,
                    winnerId = winner?.id,
                    debtAmount = 0,
                    debtCreditorId = null
                ),
                "¡${winner?.name ?: "Jugador"} gana la partida de Venezolopoli!"
            )
        }

        val clearedDebt = next.copy(
            debtAmount = 0,
            debtCreditorId = null
        )
        val afterTurn = if (isCurrentPlayer) {
            advanceToNextPlayer(
                clearedDebt.copy(
                    rolledDoublesThisTurn = false,
                    consecutiveDoubles = 0
                )
            )
        } else {
            clearedDebt
        }
        return checkLimitVictory(afterTurn)
    }

    fun canBuildHouse(state: GameState, playerId: String, tileIndex: Int): Boolean {
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return false
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (tile.type != TileType.PROPERTY || tile.ownerId != playerId || tile.isMortgaged) return false
        if (tile.houses >= 5 || tile.houseCost <= 0 || player.cash < tile.houseCost) return false
        if (!ownsColorGroup(state.tiles, playerId, tile.group)) return false
        val groupTiles = state.tiles.filter { it.group == tile.group }
        if (groupTiles.any { it.ownerId != playerId || it.isMortgaged }) return false
        val minHouses = groupTiles.minOf { it.houses }
        return tile.houses == minHouses
    }

    fun buildHouse(
        state: GameState,
        tileIndex: Int,
        playerId: String = state.currentPlayer?.id ?: ""
    ): GameState {
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return state
        if (!canBuildHouse(state, player.id, tileIndex)) return state
        val tile = state.tiles[tileIndex]
        val updatedTile = tile.copy(houses = tile.houses + 1)
        val updatedPlayer = player.copy(balance = player.balance - tile.houseCost, inactiveTurns = 0)
        val next = updatePlayer(updateTile(state, updatedTile), updatedPlayer)
        val label = if (updatedTile.houses == 5) "un Hotel" else "casa #${updatedTile.houses}"
        return addLog(next, "${player.name} construyó $label en ${tile.name}.", player.colorHex)
    }

    fun canSellHouse(state: GameState, playerId: String, tileIndex: Int): Boolean {
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (tile.type != TileType.PROPERTY || tile.ownerId != playerId || tile.houses <= 0) return false
        val groupTiles = state.tiles.filter { it.group == tile.group }
        val maxHouses = groupTiles.maxOf { it.houses }
        return tile.houses == maxHouses
    }

    fun sellHouse(state: GameState, tileIndex: Int): GameState {
        val player = state.currentPlayer ?: return state
        if (!canSellHouse(state, player.id, tileIndex)) return state
        val tile = state.tiles[tileIndex]
        val refund = tile.houseCost / 2
        val updatedTile = tile.copy(houses = tile.houses - 1)
        val updatedPlayer = player.copy(balance = player.balance + refund, inactiveTurns = 0)
        var next = updatePlayer(updateTile(state, updatedTile), updatedPlayer)
        next = addLog(next, "${player.name} vendió una construcción en ${tile.name} (+${formatArepas(refund)}).", player.colorHex)
        return checkLimitVictory(tryPayPendingDebt(next))
    }

    fun canMortgage(state: GameState, playerId: String, tileIndex: Int): Boolean {
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        if (tile.ownerId != playerId || tile.isMortgaged || tile.price <= 0) return false
        if (tile.group != ColorGroup.RAILROAD && tile.group != ColorGroup.UTILITY) {
            val groupTiles = state.tiles.filter { it.group == tile.group }
            if (groupTiles.any { it.houses > 0 }) return false
        }
        return true
    }

    fun mortgageProperty(state: GameState, tileIndex: Int): GameState {
        val player = state.currentPlayer ?: return state
        if (!canMortgage(state, player.id, tileIndex)) return state
        val tile = state.tiles[tileIndex]
        val updatedTile = tile.copy(isMortgaged = true)
        val updatedPlayer = player.copy(balance = player.balance + tile.mortgageValue, inactiveTurns = 0)
        var next = updatePlayer(updateTile(state, updatedTile), updatedPlayer)
        next = incrementCounter(next, next.mortgagedCountByPlayer, player.id) { map ->
            next.copy(mortgagedCountByPlayer = map)
        }
        next = addLog(next, "${player.name} hipotecó ${tile.name} por ${formatArepas(tile.mortgageValue)}.", player.colorHex)
        return checkLimitVictory(tryPayPendingDebt(next))
    }

    fun canUnmortgage(state: GameState, playerId: String, tileIndex: Int): Boolean {
        val player = state.players.firstOrNull { it.id == playerId } ?: return false
        val tile = state.tiles.getOrNull(tileIndex) ?: return false
        return tile.ownerId == playerId && tile.isMortgaged && player.cash >= tile.unmortgageCost
    }

    fun unmortgageProperty(state: GameState, tileIndex: Int): GameState {
        val player = state.currentPlayer ?: return state
        if (!canUnmortgage(state, player.id, tileIndex)) return state
        val tile = state.tiles[tileIndex]
        val updatedTile = tile.copy(isMortgaged = false)
        val updatedPlayer = player.copy(balance = player.balance - tile.unmortgageCost, inactiveTurns = 0)
        var next = updatePlayer(updateTile(state, updatedTile), updatedPlayer)
        next = incrementCounter(next, next.unmortgagedCountByPlayer, player.id) { map ->
            next.copy(unmortgagedCountByPlayer = map)
        }
        return addLog(next, "${player.name} levantó la hipoteca de ${tile.name} (-${formatArepas(tile.unmortgageCost)}).", player.colorHex)
    }

    fun isValidTradeOffer(state: GameState, offer: TradeOffer): Boolean {
        if (offer.fromPlayerId == offer.toPlayerId) return false
        val from = state.players.firstOrNull { it.id == offer.fromPlayerId && !it.isEliminated } ?: return false
        val to = state.players.firstOrNull { it.id == offer.toPlayerId && !it.isEliminated } ?: return false

        if (offer.offeredCash < 0 || offer.requestedCash < 0) return false
        if (offer.offeredJailFreeCards < 0 || offer.requestedJailFreeCards < 0) return false
        if (from.cash < offer.offeredCash || to.cash < offer.requestedCash) return false
        if (from.jailFreeCards < offer.offeredJailFreeCards || to.jailFreeCards < offer.requestedJailFreeCards) return false

        val hasAnyItem = offer.offeredTileIndices.isNotEmpty() ||
            offer.requestedTileIndices.isNotEmpty() ||
            offer.offeredCash > 0 ||
            offer.requestedCash > 0 ||
            offer.offeredJailFreeCards > 0 ||
            offer.requestedJailFreeCards > 0
        if (!hasAnyItem) return false

        val offeredUnique = offer.offeredTileIndices.distinct()
        val requestedUnique = offer.requestedTileIndices.distinct()
        if (offeredUnique.size != offer.offeredTileIndices.size || requestedUnique.size != offer.requestedTileIndices.size) {
            return false
        }

        val canTradeTile = { tile: BoardTile, ownerId: String ->
            tile.ownerId == ownerId &&
                tile.houses == 0 &&
                (tile.group == ColorGroup.NONE ||
                    tile.group == ColorGroup.RAILROAD ||
                    tile.group == ColorGroup.UTILITY ||
                    state.tiles.none { it.group == tile.group && it.houses > 0 })
        }

        val offeredValid = offeredUnique.all { idx ->
            state.tiles.getOrNull(idx)?.let { canTradeTile(it, from.id) } == true
        }
        val requestedValid = requestedUnique.all { idx ->
            state.tiles.getOrNull(idx)?.let { canTradeTile(it, to.id) } == true
        }
        return offeredValid && requestedValid
    }

    fun proposeTrade(state: GameState, offer: TradeOffer): GameState {
        if (!isValidTradeOffer(state, offer)) return state
        val from = state.players.firstOrNull { it.id == offer.fromPlayerId } ?: return state
        val to = state.players.firstOrNull { it.id == offer.toPlayerId } ?: return state

        if (to.isBot) {
            return if (evaluateBotTrade(state, offer)) {
                executeTrade(state, offer)
            } else {
                addLog(state, "${to.name} rechazó el intercambio propuesto por ${from.name}.")
            }
        }
        return addLog(
            state.copy(pendingTrade = offer),
            "${from.name} envió una oferta de intercambio a ${to.name}.",
            from.colorHex
        )
    }

    fun respondToPendingTrade(state: GameState, accepted: Boolean): GameState {
        val offer = state.pendingTrade ?: return state
        val next = state.copy(pendingTrade = null)
        return if (accepted && isValidTradeOffer(next, offer)) {
            executeTrade(next, offer)
        } else {
            addLog(next, "Intercambio rechazado.")
        }
    }

    fun cancelPendingTrade(state: GameState): GameState {
        val offer = state.pendingTrade ?: return state
        val from = state.players.firstOrNull { it.id == offer.fromPlayerId }
        return addLog(
            state.copy(pendingTrade = null),
            "${from?.name ?: "Jugador"} canceló la oferta de intercambio."
        )
    }

    fun executeTrade(state: GameState, offer: TradeOffer): GameState {
        if (!isValidTradeOffer(state, offer)) return state
        val from = state.players.firstOrNull { it.id == offer.fromPlayerId } ?: return state
        val to = state.players.firstOrNull { it.id == offer.toPlayerId } ?: return state

        val updatedTiles = state.tiles.map { tile ->
            when (tile.index) {
                in offer.offeredTileIndices -> tile.copy(ownerId = to.id, houses = 0)
                in offer.requestedTileIndices -> tile.copy(ownerId = from.id, houses = 0)
                else -> tile
            }
        }
        val updatedFrom = from.copy(
            balance = from.balance - offer.offeredCash + offer.requestedCash,
            jailFreeCards = from.jailFreeCards - offer.offeredJailFreeCards + offer.requestedJailFreeCards
        ).let { p -> p.copy(inventoryCards = p.syncedInventoryCards()) }
        val updatedTo = to.copy(
            balance = to.balance + offer.offeredCash - offer.requestedCash,
            jailFreeCards = to.jailFreeCards + offer.offeredJailFreeCards - offer.requestedJailFreeCards
        ).let { p -> p.copy(inventoryCards = p.syncedInventoryCards()) }
        var next = updatePlayer(updatePlayer(state.copy(tiles = updatedTiles), updatedFrom), updatedTo)
        next = incrementCounter(next, next.tradesCompletedByPlayer, from.id) { map ->
            next.copy(tradesCompletedByPlayer = map)
        }
        next = incrementCounter(next, next.tradesCompletedByPlayer, to.id) { map ->
            next.copy(tradesCompletedByPlayer = map)
        }
        next = addLog(next, "¡Intercambio completado entre ${from.name} y ${to.name}!")
        return checkLimitVictory(next)
    }

    fun canUseInventoryCard(state: GameState, playerId: String, cardType: InventoryCardType): Boolean {
        if (state.turnPhase == TurnPhase.GAME_OVER) return false
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return false
        if (state.currentPlayer?.id != player.id) return false
        if (cardType !in player.syncedInventoryCards()) return false

        return when (cardType) {
            InventoryCardType.GET_OUT_OF_JAIL_FREE ->
                state.turnPhase == TurnPhase.WAITING_FOR_ROLL && player.inJail
            InventoryCardType.ALCABALA_EXEMPTION ->
                ((state.turnPhase == TurnPhase.WAITING_FOR_ROLL || state.turnPhase == TurnPhase.TURN_END) && !player.hasTaxShield) ||
                    (state.turnPhase == TurnPhase.DEBT_RESOLUTION && state.debtCreditorId == null)
            InventoryCardType.RENT_DISCOUNT_SHIELD ->
                ((state.turnPhase == TurnPhase.WAITING_FOR_ROLL || state.turnPhase == TurnPhase.TURN_END) && !player.hasRentShield) ||
                    (state.turnPhase == TurnPhase.DEBT_RESOLUTION && state.debtCreditorId != null && state.debtAmount > 0)
            InventoryCardType.PETROL_BONUS ->
                state.turnPhase in listOf(TurnPhase.WAITING_FOR_ROLL, TurnPhase.TURN_END, TurnPhase.DEBT_RESOLUTION)
            InventoryCardType.EXPRESS_BOOST ->
                (state.turnPhase == TurnPhase.WAITING_FOR_ROLL && !player.inJail) || state.turnPhase == TurnPhase.TURN_END
        }
    }

    fun useInventoryCard(
        state: GameState,
        playerId: String,
        cardType: InventoryCardType
    ): GameState {
        if (!canUseInventoryCard(state, playerId, cardType)) return state
        if (cardType == InventoryCardType.GET_OUT_OF_JAIL_FREE) {
            return useJailFreeCard(state)
        }
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        val remainingCards = consumeInventoryCard(player.syncedInventoryCards(), cardType)
        val baseUpdatedPlayer = player.copy(
            inactiveTurns = 0,
            inventoryCards = remainingCards,
            jailFreeCards = remainingCards.count { it == InventoryCardType.GET_OUT_OF_JAIL_FREE }
        )

        return when (cardType) {
            InventoryCardType.ALCABALA_EXEMPTION -> {
                if (state.turnPhase == TurnPhase.DEBT_RESOLUTION && state.debtCreditorId == null) {
                    val next = updatePlayer(state, baseUpdatedPlayer).copy(
                        turnPhase = TurnPhase.TURN_END,
                        debtAmount = 0,
                        debtCreditorId = null
                    )
                    addLog(next, "${player.name} usó 'Salvoconducto de Alcabala' y exoneró su deuda fiscal.", player.colorHex)
                } else {
                    val next = updatePlayer(state, baseUpdatedPlayer.copy(hasTaxShield = true))
                    addLog(next, "${player.name} activó 'Salvoconducto de Alcabala' para su próxima alcabala.", player.colorHex)
                }
            }
            InventoryCardType.RENT_DISCOUNT_SHIELD -> {
                if (state.turnPhase == TurnPhase.DEBT_RESOLUTION && state.debtCreditorId != null && state.debtAmount > 0) {
                    val reducedDebt = (state.debtAmount / 2).coerceAtLeast(1)
                    var next = updatePlayer(state, baseUpdatedPlayer).copy(debtAmount = reducedDebt)
                    next = addLog(
                        next,
                        "${player.name} usó 'Escudo de Inquilino' y redujo la deuda al 50% (${formatArepas(reducedDebt)}).",
                        player.colorHex
                    )
                    tryPayPendingDebt(next)
                } else {
                    val next = updatePlayer(state, baseUpdatedPlayer.copy(hasRentShield = true))
                    addLog(next, "${player.name} activó 'Escudo de Inquilino (50%)' para el próximo alquiler.", player.colorHex)
                }
            }
            InventoryCardType.PETROL_BONUS -> {
                var next = updatePlayer(state, baseUpdatedPlayer.copy(balance = player.balance + 150))
                next = addLog(next, "${player.name} canjeó 'Bono Petrolero' y recibió ${formatArepas(150)}.", player.colorHex)
                if (next.turnPhase == TurnPhase.DEBT_RESOLUTION) {
                    tryPayPendingDebt(next)
                } else {
                    checkLimitVictory(next)
                }
            }
            InventoryCardType.EXPRESS_BOOST -> {
                var next = updatePlayer(state, baseUpdatedPlayer).copy(pendingCard = null)
                next = addLog(next, "${player.name} usó 'Tiquete Expreso' y avanza 3 casillas adicionales.", player.colorHex)
                movePlayerAndResolve(next, player.id, steps = 3, collectGo = true)
            }
            InventoryCardType.GET_OUT_OF_JAIL_FREE -> state
        }
    }

    fun endTurnOrRollAgain(state: GameState): GameState {
        if (state.turnPhase != TurnPhase.TURN_END) return state
        val rawPlayer = state.currentPlayer ?: return state
        val resetState = resetPlayerInactivity(state, rawPlayer.id)
        val player = resetState.currentPlayer ?: rawPlayer

        val checked = checkLimitVictory(resetState)
        if (checked.turnPhase == TurnPhase.GAME_OVER) return checked

        if (checked.rolledDoublesThisTurn && !player.inJail && !player.isEliminated) {
            return addLog(
                checked.copy(turnPhase = TurnPhase.WAITING_FOR_ROLL, rolledDoublesThisTurn = false),
                "¡${player.name} repite turno por sacar dobles!",
                player.colorHex
            )
        }
        return advanceToNextPlayer(checked)
    }

    fun expelPlayer(
        state: GameState,
        playerId: String,
        reason: String = "Expulsado de la sala"
    ): GameState {
        if (state.turnPhase == TurnPhase.GAME_OVER) return state
        val player = state.players.firstOrNull { it.id == playerId && !it.isEliminated } ?: return state
        val wasCurrentTurn = state.currentPlayer?.id == player.id

        val updatedTiles = state.tiles.map { tile ->
            if (tile.ownerId == player.id) {
                tile.copy(ownerId = null, houses = 0, isMortgaged = false)
            } else tile
        }

        val expelledPlayer = player.copy(
            balance = 0,
            inJail = false,
            jailTurns = 0,
            jailFreeCards = 0,
            isBankrupt = true,
            isExpelled = true,
            inactiveTurns = 2,
            inventoryCards = emptyList(),
            hasTaxShield = false,
            hasRentShield = false
        )

        var next = updatePlayer(state.copy(tiles = updatedTiles), expelledPlayer)
        if (next.pendingTrade != null &&
            (next.pendingTrade.fromPlayerId == player.id || next.pendingTrade.toPlayerId == player.id)
        ) {
            next = next.copy(pendingTrade = null)
        }

        next = addLog(
            next,
            "¡${player.name} fue expulsado ($reason) y sus propiedades volvieron al banco!",
            player.colorHex
        )

        val remainingActive = next.players.filter { !it.isEliminated }
        if (next.players.size == 1 || remainingActive.isEmpty()) {
            return addLog(
                next.copy(
                    turnPhase = TurnPhase.GAME_OVER,
                    winnerId = null,
                    pendingCard = null,
                    auction = null,
                    pendingTrade = null,
                    debtAmount = 0,
                    debtCreditorId = null
                ),
                "Partida finalizada sin jugadores activos."
            )
        }
        if (remainingActive.size == 1) {
            val winner = remainingActive.first()
            return addLog(
                next.copy(
                    turnPhase = TurnPhase.GAME_OVER,
                    winnerId = winner.id,
                    pendingCard = null,
                    auction = null,
                    pendingTrade = null,
                    debtAmount = 0,
                    debtCreditorId = null
                ),
                "¡${winner.name} gana la partida tras quedar como último jugador activo!",
                winner.colorHex
            )
        }

        if (wasCurrentTurn) {
            val cleaned = next.copy(
                pendingCard = null,
                auction = null,
                debtAmount = 0,
                debtCreditorId = null,
                rolledDoublesThisTurn = false,
                consecutiveDoubles = 0
            )
            return advanceToNextPlayer(cleaned)
        }

        val currentAuction = next.auction
        if (next.turnPhase == TurnPhase.AUCTION && currentAuction != null) {
            val remainingBidders = currentAuction.activeBidderIds.filter { it != player.id }
            return if (remainingBidders.isEmpty()) {
                addLog(next.copy(auction = null, turnPhase = TurnPhase.TURN_END), "La subasta terminó sin postores activos.")
            } else {
                val clearedHighest = currentAuction.highestBidderId == player.id
                val updatedAuction = currentAuction.copy(
                    activeBidderIds = remainingBidders,
                    currentTurnBidderIndex = currentAuction.currentTurnBidderIndex % remainingBidders.size,
                    highestBidderId = if (clearedHighest) null else currentAuction.highestBidderId,
                    currentBid = if (clearedHighest) 10 else currentAuction.currentBid
                )
                if (remainingBidders.size == 1 && updatedAuction.highestBidderId == remainingBidders.first()) {
                    finalizeAuction(next.copy(auction = updatedAuction.copy(currentTurnBidderIndex = 0)))
                } else {
                    next.copy(auction = updatedAuction)
                }
            }
        }
        return checkLimitVictory(next)
    }

    fun skipCurrentPlayerTurn(
        state: GameState,
        reason: String = "Tiempo agotado",
        countAsInactivity: Boolean = false
    ): GameState {
        if (state.turnPhase == TurnPhase.GAME_OVER || state.players.isEmpty()) return state

        if (countAsInactivity && state.turnPhase == TurnPhase.AUCTION && state.auction != null) {
            val bidderId = state.auction.currentBidderId ?: return state
            val bidder = state.players.firstOrNull { it.id == bidderId } ?: return state
            val nextInactive = bidder.inactiveTurns + 1
            if (nextInactive >= 2) {
                return expelPlayer(state, bidder.id, "2 vueltas inactivo")
            }
            var next = updatePlayer(state, bidder.copy(inactiveTurns = nextInactive))
            next = addLog(next, "${bidder.name} inactivo ($nextInactive/2): se retiró de la subasta.", bidder.colorHex)
            return foldAuction(next)
        }

        val player = state.currentPlayer ?: return state
        var workingState = state
        var effectiveReason = reason

        if (countAsInactivity) {
            val nextInactive = player.inactiveTurns + 1
            if (nextInactive >= 2) {
                return expelPlayer(state, player.id, "2 vueltas inactivo")
            }
            workingState = updatePlayer(state, player.copy(inactiveTurns = nextInactive))
            effectiveReason = "$reason (${player.name} inactivo $nextInactive/2)"
        }

        if (workingState.turnPhase == TurnPhase.DEBT_RESOLUTION) {
            val paid = tryPayPendingDebt(workingState)
            if (paid.turnPhase == TurnPhase.GAME_OVER) return paid
            if (paid.turnPhase != TurnPhase.DEBT_RESOLUTION) {
                return advanceToNextPlayer(
                    addLog(paid, "$effectiveReason: turno de ${player.name} saltado.", player.colorHex)
                )
            }
            return declareBankruptcy(
                addLog(workingState, "$effectiveReason: ${player.name} no pudo saldar su deuda.", player.colorHex),
                playerId = player.id
            )
        }

        val cleaned = addLog(
            workingState.copy(
                pendingCard = null,
                pendingTrade = null,
                auction = null,
                rolledDoublesThisTurn = false,
                consecutiveDoubles = 0
            ),
            "$effectiveReason: se saltó el turno de ${player.name}.",
            player.colorHex
        )
        return advanceToNextPlayer(cleaned)
    }

    private fun advanceToNextPlayer(state: GameState): GameState {
        val count = state.players.size
        if (count == 0) return state
        var idx = (state.currentPlayerIndex + 1) % count
        var attempts = 0
        while (state.players[idx].isEliminated && attempts < count) {
            idx = (idx + 1) % count
            attempts++
        }
        val nextPlayer = state.players[idx]
        return checkLimitVictory(
            addLog(
                state.copy(
                    currentPlayerIndex = idx,
                    turnPhase = TurnPhase.WAITING_FOR_ROLL,
                    rolledDoublesThisTurn = false,
                    consecutiveDoubles = 0,
                    turnCount = state.turnCount + 1
                ),
                "Turno de ${nextPlayer.name}.",
                nextPlayer.colorHex
            )
        )
    }

    // --- Smart Bot Heuristics ---

    fun performBotStep(state: GameState): GameState {
        val current = state.currentPlayer
        if (state.turnPhase == TurnPhase.AUCTION) {
            val auction = state.auction ?: return state
            val bidder = state.players.firstOrNull { it.id == auction.currentBidderId } ?: return state
            if (!bidder.isBot) return state
            val tile = state.tiles.getOrNull(auction.tileIndex) ?: return foldAuction(state)
            val maxWilling = evaluatePropertyValueForPlayer(state, bidder, tile)
            val nextBid = if (auction.highestBidderId == null) 10 else auction.currentBid + 10
            return if (nextBid <= maxWilling && bidder.cash >= nextBid && auction.highestBidderId != bidder.id) {
                placeAuctionBid(state, 10)
            } else {
                foldAuction(state)
            }
        }

        if (current == null || !current.isBot) return state

        return when (state.turnPhase) {
            TurnPhase.WAITING_FOR_ROLL -> {
                if (current.inJail) {
                    when {
                        current.jailFreeCards > 0 -> useJailFreeCard(state)
                        current.cash >= 250 -> payJailFine(state)
                        else -> rollDice(state)
                    }
                } else {
                    rollDice(state)
                }
            }
            TurnPhase.AWAITING_BUY_DECISION -> {
                val tile = state.currentTile ?: return state
                val reserve = 150
                when {
                    current.cash < tile.price -> declinePurchaseWithoutAuction(state)
                    current.cash - tile.price >= reserve || ownsOtherInGroup(state.tiles, current.id, tile.group) -> buyCurrentProperty(state)
                    else -> startAuctionForCurrentTile(state)
                }
            }
            TurnPhase.CARD_DRAWN -> applyPendingCard(state)
            TurnPhase.DEBT_RESOLUTION -> {
                val houseTile = state.tiles.firstOrNull { canSellHouse(state, current.id, it.index) }
                if (houseTile != null) {
                    sellHouse(state, houseTile.index)
                } else {
                    val mortgageTile = state.tiles.firstOrNull { canMortgage(state, current.id, it.index) }
                    if (mortgageTile != null) {
                        mortgageProperty(state, mortgageTile.index)
                    } else {
                        declareBankruptcy(state)
                    }
                }
            }
            TurnPhase.TURN_END -> {
                val buildable = state.tiles.firstOrNull {
                    canBuildHouse(state, current.id, it.index) && current.cash - it.houseCost >= 220
                }
                if (buildable != null) {
                    buildHouse(state, buildable.index)
                } else {
                    endTurnOrRollAgain(state)
                }
            }
            TurnPhase.GAME_OVER -> state
        }
    }

    private fun evaluatePropertyValueForPlayer(state: GameState, player: Player, tile: BoardTile): Int {
        val base = tile.price
        val bonus = if (ownsOtherInGroup(state.tiles, player.id, tile.group)) (base * 0.4).toInt() else 0
        return minOf(player.cash - 50, base + bonus).coerceAtLeast(0)
    }

    private fun ownsOtherInGroup(tiles: List<BoardTile>, playerId: String, group: ColorGroup): Boolean {
        if (group == ColorGroup.NONE) return false
        return tiles.any { it.group == group && it.ownerId == playerId }
    }

    private fun evaluateBotTrade(state: GameState, offer: TradeOffer): Boolean {
        val offeredVal = offer.offeredCash + (offer.offeredJailFreeCards * 50) + offer.offeredTileIndices.sumOf { idx ->
            val t = state.tiles[idx]
            val bonus = if (ownsOtherInGroup(state.tiles, offer.toPlayerId, t.group)) (t.price * 0.35).toInt() else 0
            t.price + bonus
        }
        val requestedVal = offer.requestedCash + (offer.requestedJailFreeCards * 50) + offer.requestedTileIndices.sumOf { idx ->
            val t = state.tiles[idx]
            val monopolyPenalty = if (ownsColorGroup(state.tiles, offer.toPlayerId, t.group)) (t.price * 0.6).toInt() else 0
            t.price + monopolyPenalty
        }
        return offeredVal >= (requestedVal * 1.05).toInt()
    }

    fun calculateNetWorth(state: GameState, player: Player): Int {
        return calculateWealthBreakdown(state, player).totalWealth
    }

    fun calculateWealthBreakdown(state: GameState, player: Player): PlayerWealthBreakdown {
        if (player.isEliminated) {
            return PlayerWealthBreakdown(
                playerId = player.id,
                playerName = player.name,
                colorHex = player.colorHex,
                cash = 0,
                propertyWorth = 0,
                buildingWorth = 0,
                isBankrupt = true
            )
        }
        var propertyWorth = 0
        var buildingWorth = 0
        state.tiles.filter { it.ownerId == player.id }.forEach { tile ->
            propertyWorth += if (tile.isMortgaged) tile.mortgageValue else tile.price
            buildingWorth += tile.houses * (tile.houseCost / 2)
        }
        return PlayerWealthBreakdown(
            playerId = player.id,
            playerName = player.name,
            colorHex = player.colorHex,
            cash = player.cash,
            propertyWorth = propertyWorth,
            buildingWorth = buildingWorth,
            isBankrupt = false
        )
    }

    private fun consumeInventoryCard(
        cards: List<InventoryCardType>,
        cardType: InventoryCardType
    ): List<InventoryCardType> {
        var removed = false
        return cards.filter { card ->
            if (!removed && card == cardType) {
                removed = true
                false
            } else {
                true
            }
        }
    }

    private fun resetPlayerInactivity(state: GameState, playerId: String): GameState {
        val player = state.players.firstOrNull { it.id == playerId } ?: return state
        if (player.inactiveTurns == 0) return state
        return updatePlayer(state, player.copy(inactiveTurns = 0))
    }

    private inline fun incrementCounter(
        state: GameState,
        map: Map<String, Int>,
        playerId: String,
        delta: Int = 1,
        apply: (Map<String, Int>) -> GameState
    ): GameState {
        val updated = map.toMutableMap()
        updated[playerId] = (updated[playerId] ?: 0) + delta
        return apply(updated)
    }

    private fun updatePlayer(state: GameState, updated: Player): GameState {
        val currentLow = state.lowestCashSeenByPlayer[updated.id]
        val nextLow = if (currentLow == null) updated.balance else minOf(currentLow, updated.balance)
        val updatedLowMap = if (currentLow == null || nextLow != currentLow) {
            state.lowestCashSeenByPlayer + (updated.id to nextLow)
        } else {
            state.lowestCashSeenByPlayer
        }
        return state.copy(
            players = state.players.map { if (it.id == updated.id) updated else it },
            lowestCashSeenByPlayer = updatedLowMap
        )
    }

    private fun updateTile(state: GameState, updated: BoardTile): GameState {
        return state.copy(tiles = state.tiles.map { if (it.index == updated.index) updated else it })
    }
}
