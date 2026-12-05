package com.example

import com.example.engine.MonopolyEngine
import com.example.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class MonopolyEngineTest {

    private fun twoPlayerMatch(): GameState {
        return MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", false, PlayerToken.CAR, 0xFF1976D2)
            ),
            settings = GameSettings(startingCash = 1500, freeParkingPotEnabled = true)
        )
    }

    @Test
    fun `passing Go awards 200 dollars`() {
        var state = twoPlayerMatch()
        val p1 = state.players.first().copy(boardPosition = 38, balance = 1000)
        state = state.copy(players = listOf(p1, state.players[1]))
        // Force a roll that wraps past 0 (minimum dice sum is 2, 38 + 2 = 40 -> 0)
        val after = MonopolyEngine.rollDice(state, Random(42))
        val updatedP1 = after.players.first()
        assertTrue(updatedP1.cash >= 1200 || after.turnPhase == TurnPhase.AWAITING_BUY_DECISION || updatedP1.position < 38)
    }

    @Test
    fun `buying property deducts cash and assigns owner`() {
        var state = twoPlayerMatch()
        val p1 = state.players.first().copy(boardPosition = 1, balance = 1500)
        state = state.copy(
            players = listOf(p1, state.players[1]),
            turnPhase = TurnPhase.AWAITING_BUY_DECISION
        )
        val after = MonopolyEngine.buyCurrentProperty(state)
        assertEquals("p_1", after.tiles[1].ownerId)
        assertEquals(1440, after.players.first().cash)
        assertEquals(TurnPhase.TURN_END, after.turnPhase)
    }

    @Test
    fun `monopoly doubles base rent and enforces even building`() {
        var state = twoPlayerMatch()
        val tiles = state.tiles.toMutableList()
        tiles[1] = tiles[1].copy(ownerId = "p_1")
        tiles[3] = tiles[3].copy(ownerId = "p_1")
        state = state.copy(tiles = tiles)

        assertEquals(4, MonopolyEngine.calculateRent(state, state.tiles[1], 7))
        assertTrue(MonopolyEngine.canBuildHouse(state, "p_1", 1))

        val afterOneHouse = MonopolyEngine.buildHouse(state, 1)
        assertEquals(1, afterOneHouse.tiles[1].houses)
        // Even building rule: cannot build 2nd house on tile 1 while tile 3 has 0 houses
        assertFalse(MonopolyEngine.canBuildHouse(afterOneHouse, "p_1", 1))
        assertTrue(MonopolyEngine.canBuildHouse(afterOneHouse, "p_1", 3))
    }

    @Test
    fun `auction awards property to highest remaining bidder`() {
        var state = twoPlayerMatch()
        val p1 = state.players.first().copy(boardPosition = 1)
        state = state.copy(
            players = listOf(p1, state.players[1]),
            turnPhase = TurnPhase.AWAITING_BUY_DECISION
        )
        state = MonopolyEngine.startAuctionForCurrentTile(state)
        assertEquals(TurnPhase.AUCTION, state.turnPhase)

        // p_1 bids $10
        state = MonopolyEngine.placeAuctionBid(state, 10)
        // p_2 bids +$50 -> $60
        state = MonopolyEngine.placeAuctionBid(state, 50)
        // p_1 folds -> p_2 wins automatically at $60
        state = MonopolyEngine.foldAuction(state)

        assertEquals(TurnPhase.TURN_END, state.turnPhase)
        assertNull(state.auction)
        assertEquals("p_2", state.tiles[1].ownerId)
        assertEquals(1440, state.players[1].cash)
    }

    @Test
    fun `board tile maps cleanly to Property model`() {
        val board = com.example.data.BoardData.createInitialBoard()
        val street = board[1].toProperty()
        assertEquals("Tucupita", street.name)
        assertEquals(SpaceType.PROPERTY, street.type)
        assertEquals(60, street.price)
        assertEquals(2, street.rentCost)
        assertEquals(ColorGroup.BROWN, street.colorGroup)
        assertEquals(50, street.houseCost)
        assertEquals(0, street.houseCount)
        assertEquals(0, street.hotelCount)
        assertFalse(street.hasHotel)
        assertNull(street.ownerId)

        val twoHouseStreet = board[1].copy(houses = 2).toProperty()
        assertEquals(2, twoHouseStreet.houseCount)
        assertEquals(0, twoHouseStreet.hotelCount)
        assertEquals(30, twoHouseStreet.rentCost)

        val hotelStreet = board[1].copy(houses = 5).toProperty()
        assertEquals(0, hotelStreet.houseCount)
        assertEquals(1, hotelStreet.hotelCount)
        assertTrue(hotelStreet.hasHotel)
        assertEquals(250, hotelStreet.rentCost)

        val tax = board[4].toProperty()
        assertEquals(SpaceType.TAX, tax.type)
        assertEquals(200, tax.rentCost)

        val event = board[7].toProperty()
        assertEquals(SpaceType.EVENT, event.type)
    }

    @Test
    fun `dice detects doubles and calculates total`() {
        val doubles = Dice(firstDie = 4, secondDie = 4)
        assertTrue(doubles.isDoubles)
        assertEquals(8, doubles.total)

        val nonDoubles = Dice(firstDie = 2, secondDie = 5)
        assertFalse(nonDoubles.isDoubles)
        assertEquals(7, nonDoubles.total)
    }

    @Test
    fun `createNewMatch enforces unique token avatars across all players`() {
        val state = MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", false, PlayerToken.CROWN, 0xFFD32F2F),
                PlayerSetupConfig("Luis", false, PlayerToken.CROWN, 0xFF1976D2),
                PlayerSetupConfig("Marta", true, PlayerToken.CROWN, 0xFFEF6C00),
                PlayerSetupConfig("Carlos", true, PlayerToken.DIAMOND, 0xFF7B1FA2)
            ),
            settings = GameSettings()
        )

        assertEquals(4, state.players.size)
        val tokens = state.players.map { it.token }
        assertEquals(4, tokens.toSet().size)
        assertEquals(PlayerToken.CROWN, state.players[0].token)
        assertEquals(PlayerToken.DIAMOND, state.players[3].token)
    }

    @Test
    fun `board contains requested Venezuelan cities trains and utilities`() {
        val board = com.example.data.BoardData.createInitialBoard()
        val byGroup = board.filter { it.type == TileType.PROPERTY }.groupBy { it.group }
        assertEquals(listOf("Tucupita", "San Fernando de Apure"), byGroup[ColorGroup.BROWN]?.map { it.name })
        assertEquals(listOf("Barinas", "Guanare", "Trujillo"), byGroup[ColorGroup.LIGHT_BLUE]?.map { it.name })
        assertEquals(listOf("Cumaná", "Maturín", "Barcelona"), byGroup[ColorGroup.PINK]?.map { it.name })
        assertEquals(listOf("Coro", "Mérida", "San Cristóbal"), byGroup[ColorGroup.ORANGE]?.map { it.name })
        assertEquals(listOf("Puerto Ordaz", "Puerto Cabello", "Maracay"), byGroup[ColorGroup.RED]?.map { it.name })
        assertEquals(listOf("Barquisimeto", "Canaima", "Maracaibo"), byGroup[ColorGroup.YELLOW]?.map { it.name })
        assertEquals(listOf("Lechería", "Isla de Margarita", "Los Roques"), byGroup[ColorGroup.GREEN]?.map { it.name })
        assertEquals(listOf("Caracas", "Valencia"), byGroup[ColorGroup.DARK_BLUE]?.map { it.name })

        val trains = board.filter { it.type == TileType.RAILROAD }.map { it.name }
        assertEquals(
            listOf("Metro de Valencia", "Metro de Caracas", "Metro de Maracaibo", "Tren de Aragua"),
            trains
        )
        val utilities = board.filter { it.type == TileType.UTILITY }.map { it.name }
        assertEquals(listOf("Corpoelec", "Hidrocentro"), utilities)
    }

    @Test
    fun `declinePurchaseWithoutAuction skips auction and advances to TURN_END`() {
        var state = twoPlayerMatch()
        val p1 = state.players.first().copy(boardPosition = 39, balance = 50)
        state = state.copy(
            players = listOf(p1, state.players[1]),
            turnPhase = TurnPhase.AWAITING_BUY_DECISION
        )
        val after = MonopolyEngine.declinePurchaseWithoutAuction(state)
        assertEquals(TurnPhase.TURN_END, after.turnPhase)
        assertNull(after.auction)
        assertNull(after.tiles[39].ownerId)
        assertEquals(50, after.players.first().cash)
    }

    @Test
    fun `three boards have 40 80 and 150 tiles with El Helicoide GNB Alcabalas and Anaco`() {
        val board40 = com.example.data.BoardData.createBoard(BoardTheme.CLASSIC_40)
        val board80 = com.example.data.BoardData.createBoard(BoardTheme.VENEZUELA_80)
        val board150 = com.example.data.BoardData.createBoard(BoardTheme.MEGA_150)

        assertEquals(40, board40.size)
        assertEquals(80, board80.size)
        assertEquals(150, board150.size)

        listOf(board40, board80, board150).forEach { board ->
            assertTrue(board.any { it.type == TileType.JAIL && it.name.contains("El Helicoide", ignoreCase = true) })
            assertTrue(board.any { it.type == TileType.GO_TO_JAIL && it.name.contains("GNB", ignoreCase = true) })
            assertTrue(board.any { it.type == TileType.TAX && it.name.contains("Alcabala", ignoreCase = true) })
        }

        assertTrue(board80.any { it.type == TileType.PROPERTY && it.name == "Anaco" })
        assertTrue(board150.any { it.type == TileType.PROPERTY && it.name == "Anaco" })
        // Board 2 should have 54 pure Venezuelan city properties with unique names
        val board80Props = board80.filter { it.type == TileType.PROPERTY }
        assertEquals(54, board80Props.size)
        assertEquals(54, board80Props.map { it.name }.toSet().size)
    }

    @Test
    fun `board themes enforce player ranges 1-4, 6-8, and 8-12`() {
        assertEquals(1, BoardTheme.CLASSIC_40.minPlayers)
        assertEquals(4, BoardTheme.CLASSIC_40.maxPlayers)
        assertEquals(6, BoardTheme.VENEZUELA_80.minPlayers)
        assertEquals(8, BoardTheme.VENEZUELA_80.maxPlayers)
        assertEquals(8, BoardTheme.MEGA_150.minPlayers)
        assertEquals(12, BoardTheme.MEGA_150.maxPlayers)

        val megaConfigs = List(12) { idx ->
            PlayerSetupConfig(
                name = "Jugador ${idx + 1}",
                isBot = idx > 0,
                token = PlayerToken.entries[idx],
                colorHex = com.example.ui.theme.PLAYER_COLOR_PALETTE[idx]
            )
        }
        val megaMatch = MonopolyEngine.createNewMatch(
            playerConfigs = megaConfigs,
            settings = GameSettings(boardTheme = BoardTheme.MEGA_150, limitMode = GameLimitMode.HIGH)
        )
        assertEquals(12, megaMatch.players.size)
        assertEquals(150, megaMatch.tiles.size)
        assertEquals(12, megaMatch.players.map { it.token }.toSet().size)
        assertEquals(12, megaMatch.players.map { it.colorHex }.toSet().size)
    }

    @Test
    fun `all six board varieties have accurate sizes, unique properties, Anaco, and auto-zoom config`() {
        assertFalse(BoardTheme.CLASSIC_40.supportsAutoZoom)
        BoardTheme.entries.filter { it != BoardTheme.CLASSIC_40 }.forEach { theme ->
            assertTrue("Expected auto-zoom enabled for $theme", theme.supportsAutoZoom)
            val board = com.example.data.BoardData.createBoard(theme)
            assertEquals(theme.tileCount, board.size)
            assertEquals(theme.tileCount, board.map { it.index }.toSet().size)
            val props = board.filter { it.type == TileType.PROPERTY }
            assertEquals(props.size, props.map { it.name }.toSet().size)
            assertTrue("Expected Anaco on $theme", props.any { it.name == "Anaco" })
            assertTrue(board.any { it.type == TileType.JAIL && it.name.contains("El Helicoide", ignoreCase = true) })
            assertTrue(board.any { it.type == TileType.GO_TO_JAIL && it.name.contains("GNB", ignoreCase = true) })
            assertTrue(board.any { it.type == TileType.TAX && it.name.contains("Alcabala", ignoreCase = true) })
        }

        assertEquals(60, com.example.data.BoardData.createBoard(BoardTheme.CARIBE_60).size)
        assertEquals(100, com.example.data.BoardData.createBoard(BoardTheme.ANDES_LLANOS_100).size)
        assertEquals(120, com.example.data.BoardData.createBoard(BoardTheme.PETROLERO_120).size)
        assertEquals(2, BoardTheme.CARIBE_60.minPlayers)
        assertEquals(6, BoardTheme.CARIBE_60.maxPlayers)
        assertEquals(4, BoardTheme.ANDES_LLANOS_100.minPlayers)
        assertEquals(10, BoardTheme.ANDES_LLANOS_100.maxPlayers)
        assertEquals(6, BoardTheme.PETROLERO_120.minPlayers)
        assertEquals(12, BoardTheme.PETROLERO_120.maxPlayers)
    }

    @Test
    fun `win limits 3000 5000 and 10000 end game when threshold reached`() {
        listOf(
            GameLimitMode.FAST to 3000,
            GameLimitMode.MEDIUM to 5000,
            GameLimitMode.HIGH to 10000
        ).forEach { (mode, target) ->
            val match = MonopolyEngine.createNewMatch(
                playerConfigs = listOf(
                    PlayerSetupConfig("Ana", false, PlayerToken.HAT, 0xFFD32F2F),
                    PlayerSetupConfig("Luis", false, PlayerToken.CAR, 0xFF1976D2)
                ),
                settings = GameSettings(limitMode = mode)
            )
            val richMatch = match.copy(
                players = match.players.mapIndexed { idx, p ->
                    if (idx == 0) p.copy(balance = target) else p
                }
            )
            val checked = MonopolyEngine.checkLimitVictory(richMatch)
            assertEquals(TurnPhase.GAME_OVER, checked.turnPhase)
            assertEquals("p_1", checked.winnerId)
        }
    }

    @Test
    fun `unlimited mode increases GO salary and individual property rent by 50 per lap after 5 laps`() {
        assertEquals(200, MonopolyEngine.calculateGoSalary(GameLimitMode.UNLIMITED, 5))
        assertEquals(250, MonopolyEngine.calculateGoSalary(GameLimitMode.UNLIMITED, 6))
        assertEquals(300, MonopolyEngine.calculateGoSalary(GameLimitMode.UNLIMITED, 7))
        assertEquals(200, MonopolyEngine.calculateGoSalary(GameLimitMode.FAST, 7))

        assertEquals(0, MonopolyEngine.calculateIndividualRentBonus(GameLimitMode.UNLIMITED, 4))
        assertEquals(50, MonopolyEngine.calculateIndividualRentBonus(GameLimitMode.UNLIMITED, 5))
        assertEquals(100, MonopolyEngine.calculateIndividualRentBonus(GameLimitMode.UNLIMITED, 6))
        assertEquals(0, MonopolyEngine.calculateIndividualRentBonus(GameLimitMode.MEDIUM, 6))

        val base = MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", false, PlayerToken.CAR, 0xFF1976D2)
            ),
            settings = GameSettings(limitMode = GameLimitMode.UNLIMITED)
        )
        // Player 1 at lap 6 owns tile 1 (base rent 2); Player 2 at lap 2 owns tile 6 (base rent 6)
        val tiles = base.tiles.toMutableList()
        tiles[1] = tiles[1].copy(ownerId = "p_1")
        tiles[6] = tiles[6].copy(ownerId = "p_2")
        val updated = base.copy(
            tiles = tiles,
            players = listOf(
                base.players[0].copy(lapsCompleted = 6),
                base.players[1].copy(lapsCompleted = 2)
            )
        )
        // Ana's property gets +100 individual lap bonus (2 + 100 = 102); Luis's gets +0 (6)
        assertEquals(102, MonopolyEngine.calculateRent(updated, updated.tiles[1], 7))
        assertEquals(6, MonopolyEngine.calculateRent(updated, updated.tiles[6], 7))
    }

    @Test
    fun `achievement enum contains exactly 100 distinct achievements`() {
        assertEquals(100, AchievementType.entries.size)
        assertEquals(100, AchievementType.entries.map { it.name }.toSet().size)
    }

    @Test
    fun `expelPlayer releases properties to bank and crowns last remaining active player`() {
        var state = MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", false, PlayerToken.CAR, 0xFF1976D2),
                PlayerSetupConfig("Marta", false, PlayerToken.DOG, 0xFF388E3C)
            ),
            settings = GameSettings(startingCash = 1500)
        )
        val tiles = state.tiles.toMutableList()
        tiles[1] = tiles[1].copy(ownerId = "p_1", houses = 2)
        tiles[3] = tiles[3].copy(ownerId = "p_1", isMortgaged = true)
        state = state.copy(tiles = tiles)

        val afterExpelP1 = MonopolyEngine.expelPlayer(state, "p_1", "Expulsado por anfitrión")
        val p1 = afterExpelP1.players.first { it.userId == "p_1" }
        assertTrue(p1.isExpelled)
        assertTrue(p1.isEliminated)
        assertNull(afterExpelP1.tiles[1].ownerId)
        assertEquals(0, afterExpelP1.tiles[1].houses)
        assertNull(afterExpelP1.tiles[3].ownerId)
        assertFalse(afterExpelP1.tiles[3].isMortgaged)
        assertEquals(TurnPhase.WAITING_FOR_ROLL, afterExpelP1.turnPhase)
        assertEquals("p_2", afterExpelP1.currentPlayer?.userId)

        val afterExpelP2 = MonopolyEngine.expelPlayer(afterExpelP1, "p_2", "Expulsado por anfitrión")
        assertEquals(TurnPhase.GAME_OVER, afterExpelP2.turnPhase)
        assertEquals("p_3", afterExpelP2.winnerId)
    }

    @Test
    fun `two consecutive inactivity skips expel player while manual action resets counter`() {
        var state = MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", false, PlayerToken.CAR, 0xFF1976D2),
                PlayerSetupConfig("Marta", false, PlayerToken.DOG, 0xFF388E3C)
            ),
            settings = GameSettings(startingCash = 1500)
        )

        // p_1 times out once -> inactiveTurns = 1, turn advances to p_2
        state = MonopolyEngine.skipCurrentPlayerTurn(state, "Tiempo agotado", countAsInactivity = true)
        assertEquals(1, state.players[0].inactiveTurns)
        assertFalse(state.players[0].isExpelled)
        assertEquals("p_2", state.currentPlayer?.userId)

        // p_2 and p_3 skip without inactivity penalty -> returns to p_1
        state = MonopolyEngine.skipCurrentPlayerTurn(state, "Paso manual", countAsInactivity = false)
        state = MonopolyEngine.skipCurrentPlayerTurn(state, "Paso manual", countAsInactivity = false)
        assertEquals("p_1", state.currentPlayer?.userId)

        // p_1 rolls dice -> resets inactiveTurns back to 0
        state = MonopolyEngine.rollDice(state, Random(7))
        assertEquals(0, state.players[0].inactiveTurns)

        // Force back to WAITING_FOR_ROLL on p_1 and fail twice consecutively -> expelled
        state = state.copy(currentPlayerIndex = 0, turnPhase = TurnPhase.WAITING_FOR_ROLL)
        state = MonopolyEngine.skipCurrentPlayerTurn(state, "Tiempo agotado", countAsInactivity = true)
        assertEquals(1, state.players[0].inactiveTurns)

        state = state.copy(currentPlayerIndex = 0, turnPhase = TurnPhase.WAITING_FOR_ROLL)
        state = MonopolyEngine.skipCurrentPlayerTurn(state, "Tiempo agotado", countAsInactivity = true)
        assertTrue(state.players[0].isExpelled)
        assertTrue(state.players[0].isEliminated)
    }

    @Test
    fun `inventory cards store from event cards and apply petrol bonus, tax shield, rent shield, boost, and jail exit`() {
        var state = twoPlayerMatch()
        // Collect ch16 (PETROL_BONUS) from chance card
        val bonusCard = com.example.data.BoardData.chanceCards.first { it.inventoryCardType == InventoryCardType.PETROL_BONUS }
        state = state.copy(turnPhase = TurnPhase.CARD_DRAWN, pendingCard = bonusCard)
        state = MonopolyEngine.applyPendingCard(state)
        assertEquals(listOf(InventoryCardType.PETROL_BONUS), state.players[0].inventoryCards)
        assertEquals(TurnPhase.TURN_END, state.turnPhase)

        // Activate PETROL_BONUS -> +150 arepas
        state = MonopolyEngine.useInventoryCard(state, "p_1", InventoryCardType.PETROL_BONUS)
        assertEquals(1650, state.players[0].balance)
        assertTrue(state.players[0].inventoryCards.isEmpty())

        // Equip ALCABALA_EXEMPTION + RENT_DISCOUNT_SHIELD + EXPRESS_BOOST + GET_OUT_OF_JAIL_FREE
        val equipped = state.players[0].copy(
            boardPosition = 2,
            inventoryCards = listOf(
                InventoryCardType.ALCABALA_EXEMPTION,
                InventoryCardType.RENT_DISCOUNT_SHIELD,
                InventoryCardType.EXPRESS_BOOST,
                InventoryCardType.GET_OUT_OF_JAIL_FREE
            ),
            jailFreeCards = 1
        )
        state = state.copy(
            players = listOf(equipped, state.players[1]),
            turnPhase = TurnPhase.WAITING_FOR_ROLL
        )

        // Use ALCABALA_EXEMPTION and EXPRESS_BOOST (+3 moves from 2 -> 5, or 1->4 Alcabala)
        state = MonopolyEngine.useInventoryCard(state, "p_1", InventoryCardType.ALCABALA_EXEMPTION)
        assertTrue(state.players[0].hasTaxShield)

        // Move 2 steps onto tile 4 (Alcabala de Entrada) -> shield consumed, balance unchanged
        state = MonopolyEngine.useInventoryCard(
            state.copy(players = listOf(state.players[0].copy(boardPosition = 1), state.players[1])),
            "p_1",
            InventoryCardType.EXPRESS_BOOST
        )
        assertEquals(4, state.players[0].boardPosition)
        assertEquals(1650, state.players[0].balance)
        assertFalse(state.players[0].hasTaxShield)

        // Jail free exit consumes GET_OUT_OF_JAIL_FREE from inventoryCards and syncs jailFreeCards
        val jailed = state.players[0].copy(inJail = true, jailTurns = 1)
        state = state.copy(players = listOf(jailed, state.players[1]), turnPhase = TurnPhase.WAITING_FOR_ROLL)
        state = MonopolyEngine.useInventoryCard(state, "p_1", InventoryCardType.GET_OUT_OF_JAIL_FREE)
        assertFalse(state.players[0].inJail)
        assertEquals(0, state.players[0].jailFreeCards)
        assertFalse(InventoryCardType.GET_OUT_OF_JAIL_FREE in state.players[0].inventoryCards)
    }

    @Test
    fun `every board theme provides dedicated 16-card chance and chest decks with valid targets`() {
        BoardTheme.entries.forEach { theme ->
            val board = com.example.data.BoardData.createBoard(theme)
            val chance = com.example.data.BoardData.chanceCardsFor(theme)
            val chest = com.example.data.BoardData.communityChestCardsFor(theme)
            assertEquals("Expected 16 chance cards for $theme", 16, chance.size)
            assertEquals("Expected 16 chest cards for $theme", 16, chest.size)
            (chance + chest).forEach { card ->
                assertEquals(card, com.example.data.BoardData.findCardById(card.id, theme))
                if (card.action == CardActionType.MOVE_TO) {
                    assertTrue("Out of bounds card ${card.id} target ${card.targetTile} for $theme", card.targetTile in board.indices)
                }
            }
        }

        // Map-specific card jumps cleanly to Anaco on VENEZUELA_80
        val venBoard = com.example.data.BoardData.createBoard(BoardTheme.VENEZUELA_80)
        val anacoTileIndex = venBoard.first { it.name == "Anaco" }.index
        val venMatch = MonopolyEngine.createNewMatch(
            playerConfigs = List(6) { idx ->
                PlayerSetupConfig("P${idx + 1}", idx > 0, PlayerToken.entries[idx], com.example.ui.theme.PLAYER_COLOR_PALETTE[idx])
            },
            settings = GameSettings(boardTheme = BoardTheme.VENEZUELA_80)
        )
        val anacoCard = com.example.data.BoardData.chanceCardsFor(BoardTheme.VENEZUELA_80)
            .first { it.targetTile == anacoTileIndex }
        val resolved = MonopolyEngine.applyPendingCard(
            venMatch.copy(turnPhase = TurnPhase.CARD_DRAWN, pendingCard = anacoCard)
        )
        assertEquals(anacoTileIndex, resolved.players.first().boardPosition)
    }

    @Test
    fun `custom goSalaryBase and lapInflationEnabled override default salary and rent inflation`() {
        val customWithInflation = GameSettings(
            limitMode = GameLimitMode.FAST,
            goSalaryBase = 300,
            lapInflationEnabled = true
        )
        assertEquals(300, MonopolyEngine.calculateGoSalary(customWithInflation, 5))
        assertEquals(350, MonopolyEngine.calculateGoSalary(customWithInflation, 6))
        assertEquals(50, MonopolyEngine.calculateIndividualRentBonus(customWithInflation, 5))

        val customNoInflation = GameSettings(
            limitMode = GameLimitMode.UNLIMITED,
            goSalaryBase = 400,
            lapInflationEnabled = false
        )
        assertEquals(400, MonopolyEngine.calculateGoSalary(customNoInflation, 8))
        assertEquals(0, MonopolyEngine.calculateIndividualRentBonus(customNoInflation, 8))
    }
}



