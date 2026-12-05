package com.example.model

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.*

enum class ColorGroup(val displayName: String, val color: Color) {
    BROWN("Marrón", GroupBrown),
    LIGHT_BLUE("Celeste", GroupLightBlue),
    PINK("Rosa", GroupPink),
    ORANGE("Naranja", GroupOrange),
    RED("Rojo", GroupRed),
    YELLOW("Amarillo", GroupYellow),
    GREEN("Verde", GroupGreen),
    DARK_BLUE("Azul Marino", GroupDarkBlue),
    TEAL("Turquesa", Color(0xFF00897B)),
    AMBER("Ámbar", Color(0xFFFF8F00)),
    CORAL("Coral", Color(0xFFFF7043)),
    INDIGO("Índigo", Color(0xFF3949AB)),
    LIME("Lima", Color(0xFF9E9D24)),
    CRIMSON("Carmesí", Color(0xFFB71C1C)),
    TURQUOISE("Aguamarina", Color(0xFF26C6DA)),
    PLUM("Ciruela", Color(0xFF8E24AA)),
    OCHRE("Ocre", Color(0xFFCA8A04)),
    EMERALD("Esmeralda", Color(0xFF1B5E20)),
    MAGENTA("Fucsia", Color(0xFFD81B60)),
    NAVY("Noche", Color(0xFF0D47A1)),
    MINT("Menta", Color(0xFF4DB6AC)),
    COPPER("Cobre", Color(0xFFBF360C)),
    COBALT("Cobalto", Color(0xFF1E88E5)),
    RUBY("Rubí", Color(0xFFC2185B)),
    GOLD("Dorado", Color(0xFFF9A825)),
    OLIVE("Oliva", Color(0xFF558B2F)),
    SLATE("Pizarra", Color(0xFF546E7A)),
    VIOLET("Violeta", Color(0xFF5E35B1)),
    ROSE("Rosado", Color(0xFFF06292)),
    CYAN("Cian", Color(0xFF0097A7)),
    TERRACOTTA("Terracota", Color(0xFFD84315)),
    FOREST("Bosque", Color(0xFF33691E)),
    BRONZE("Bronce", Color(0xFF8D6E63)),
    SKY("Cielo", Color(0xFF29B6F6)),
    LAVENDER("Lavanda", Color(0xFF9575CD)),
    SAND("Arena", Color(0xFFA1887F)),
    RAILROAD("Estaciones", GroupRailroad),
    UTILITY("Servicios", GroupUtility),
    NONE("Especial", Color.Transparent)
}

enum class TileType {
    GO,
    PROPERTY,
    RAILROAD,
    UTILITY,
    TAX,
    CHANCE,
    COMMUNITY_CHEST,
    JAIL,
    FREE_PARKING,
    GO_TO_JAIL
}

enum class SpaceType {
    PROPERTY,
    TAX,
    EVENT
}

data class Property(
    val name: String = "",
    val type: SpaceType = SpaceType.PROPERTY,
    val price: Int = 0,
    val rentCost: Int = 0,
    val ownerId: String? = null,
    val colorGroup: ColorGroup = ColorGroup.NONE,
    val houseCost: Int = 0,
    val houseCount: Int = 0,
    val hotelCount: Int = 0
) {
    val hasHotel: Boolean get() = hotelCount > 0
    val totalBuildings: Int get() = houseCount + hotelCount
}

data class BoardTile(
    val index: Int,
    val name: String,
    val shortName: String,
    val type: TileType,
    val group: ColorGroup = ColorGroup.NONE,
    val price: Int = 0,
    val houseCost: Int = 0,
    val rents: List<Int> = emptyList(), // [base, 1H, 2H, 3H, 4H, Hotel]
    val taxAmount: Int = 0,
    val ownerId: String? = null,
    val houses: Int = 0, // 0..4 houses, 5 = hotel
    val isMortgaged: Boolean = false
) {
    val mortgageValue: Int get() = price / 2
    val unmortgageCost: Int get() = ((price / 2) * 1.1).toInt()

    fun toProperty(): Property = Property(
        name = name,
        type = when (type) {
            TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY -> SpaceType.PROPERTY
            TileType.TAX -> SpaceType.TAX
            else -> SpaceType.EVENT
        },
        price = price,
        rentCost = rents.getOrElse(houses) { rents.firstOrNull() ?: taxAmount },
        ownerId = ownerId,
        colorGroup = group,
        houseCost = houseCost,
        houseCount = if (houses in 1..4) houses else 0,
        hotelCount = if (houses >= 5) 1 else 0
    )
}

enum class PlayerToken(val label: String) {
    HAT("Sombrero"),
    CAR("Auto"),
    DOG("Perro"),
    SHIP("Barco"),
    BOOT("Bota"),
    CROWN("Corona"),
    DIAMOND("Diamante"),
    ROCKET("Cohete"),
    STAR("Estrella"),
    ANCHOR("Ancla"),
    TRAIN("Tren"),
    BOLT("Rayo")
}

enum class GameLimitMode(
    val displayName: String,
    val targetArepas: Int?,
    val description: String
) {
    FAST("Juego Rápido", 3000, "Meta de 3.000 arepas"),
    MEDIUM("Medio", 5000, "Meta de 5.000 arepas"),
    HIGH("Alto", 10000, "Meta de 10.000 arepas"),
    UNLIMITED("Ilimitado", null, "Sin límite; tras 5 vueltas suben alquileres y Salida +50")
}

enum class BoardTheme(
    val displayName: String,
    val subtitle: String,
    val tileCount: Int,
    val minPlayers: Int,
    val maxPlayers: Int,
    val bottomSideCount: Int,
    val leftSideCount: Int,
    val topSideCount: Int,
    val rightSideCount: Int
) {
    CLASSIC_40(
        displayName = "Clásico (40)",
        subtitle = "Tablero original • 1 a 4 jugadores",
        tileCount = 40,
        minPlayers = 1,
        maxPlayers = 4,
        bottomSideCount = 9,
        leftSideCount = 9,
        topSideCount = 9,
        rightSideCount = 9
    ),
    CARIBE_60(
        displayName = "Caribe (60)",
        subtitle = "Playas, islas y puertos venezolanos • 2 a 6 jugadores",
        tileCount = 60,
        minPlayers = 2,
        maxPlayers = 6,
        bottomSideCount = 14,
        leftSideCount = 14,
        topSideCount = 14,
        rightSideCount = 14
    ),
    VENEZUELA_80(
        displayName = "Ciudades (80)",
        subtitle = "Solo ciudades venezolanas + Anaco • 6 a 8 jugadores",
        tileCount = 80,
        minPlayers = 6,
        maxPlayers = 8,
        bottomSideCount = 19,
        leftSideCount = 19,
        topSideCount = 19,
        rightSideCount = 19
    ),
    ANDES_LLANOS_100(
        displayName = "Andes-Llanos (100)",
        subtitle = "Cordillera andina, páramos y sabanas • 4 a 10 jugadores",
        tileCount = 100,
        minPlayers = 4,
        maxPlayers = 10,
        bottomSideCount = 24,
        leftSideCount = 24,
        topSideCount = 24,
        rightSideCount = 24
    ),
    PETROLERO_120(
        displayName = "Petrolero (120)",
        subtitle = "Faja del Orinoco, refinerías y gas + Anaco • 6 a 12 jugadores",
        tileCount = 120,
        minPlayers = 6,
        maxPlayers = 12,
        bottomSideCount = 29,
        leftSideCount = 29,
        topSideCount = 29,
        rightSideCount = 29
    ),
    MEGA_150(
        displayName = "Mega Ruta (150)",
        subtitle = "Gran circuito nacional + Anaco • 8 a 12 jugadores",
        tileCount = 150,
        minPlayers = 8,
        maxPlayers = 12,
        bottomSideCount = 37,
        leftSideCount = 36,
        topSideCount = 37,
        rightSideCount = 36
    );

    val goIndex: Int get() = 0
    val jailIndex: Int get() = bottomSideCount + 1
    val freeParkingIndex: Int get() = jailIndex + leftSideCount + 1
    val goToJailIndex: Int get() = freeParkingIndex + topSideCount + 1
    val gridColumns: Int get() = bottomSideCount + 2
    val gridRows: Int get() = leftSideCount + 2
    val supportsAutoZoom: Boolean get() = this != CLASSIC_40
}

enum class InventoryCardType(
    val title: String,
    val description: String,
    val badgeLabel: String
) {
    GET_OUT_OF_JAIL_FREE(
        title = "Sal de El Helicoide Gratis",
        description = "Úsala en tu turno mientras estés detenido en El Helicoide para quedar libre sin pagar fianza.",
        badgeLabel = "Libertad"
    ),
    ALCABALA_EXEMPTION(
        title = "Salvoconducto de Alcabala",
        description = "Actívalo para exonerar al 100% tu próxima Alcabala o cancelar una deuda fiscal con el banco.",
        badgeLabel = "Alcabala 0"
    ),
    RENT_DISCOUNT_SHIELD(
        title = "Escudo de Inquilino (50%)",
        description = "Actívalo para pagar solo el 50% de tu próximo alquiler o reducir a la mitad una deuda con un rival.",
        badgeLabel = "Renta -50%"
    ),
    PETROL_BONUS(
        title = "Bono Petrolero (+150)",
        description = "Guarda este bono en tu inventario y canjéalo por 150 arepas del banco cuando más lo necesites.",
        badgeLabel = "+150 arp"
    ),
    EXPRESS_BOOST(
        title = "Tiquete Expreso (+3)",
        description = "Avanza 3 casillas adicionales durante tu turno cobrando Salida si pasas por ella.",
        badgeLabel = "+3 Casillas"
    )
}

data class Player(
    val userId: String = "",
    val username: String = "",
    val boardPosition: Int = 0,
    val balance: Int = 1500,
    val token: PlayerToken = PlayerToken.HAT,
    val colorHex: Long = 0xFFD32F2F,
    val isBot: Boolean = false,
    val inJail: Boolean = false,
    val jailTurns: Int = 0,
    val jailFreeCards: Int = 0,
    val isBankrupt: Boolean = false,
    val lapsCompleted: Int = 0,
    val inactiveTurns: Int = 0,
    val isExpelled: Boolean = false,
    val inventoryCards: List<InventoryCardType> = emptyList(),
    val hasTaxShield: Boolean = false,
    val hasRentShield: Boolean = false
) {
    val id: String get() = userId
    val name: String get() = username
    val position: Int get() = boardPosition
    val cash: Int get() = balance
    val color: Color get() = Color(colorHex)
    val isEliminated: Boolean get() = isBankrupt || isExpelled

    fun syncedInventoryCards(): List<InventoryCardType> {
        val currentJailCount = inventoryCards.count { it == InventoryCardType.GET_OUT_OF_JAIL_FREE }
        return when {
            jailFreeCards > currentJailCount -> {
                inventoryCards + List(jailFreeCards - currentJailCount) { InventoryCardType.GET_OUT_OF_JAIL_FREE }
            }
            jailFreeCards < currentJailCount -> {
                var toRemove = currentJailCount - jailFreeCards
                inventoryCards.filter { card ->
                    if (card == InventoryCardType.GET_OUT_OF_JAIL_FREE && toRemove > 0) {
                        toRemove--
                        false
                    } else {
                        true
                    }
                }
            }
            else -> inventoryCards
        }
    }
}

enum class CardDeckType {
    CHANCE,
    COMMUNITY_CHEST
}

enum class CardActionType {
    COLLECT_BANK,
    PAY_BANK,
    MOVE_TO,
    MOVE_BACK,
    NEAREST_RAILROAD,
    NEAREST_UTILITY,
    GO_TO_JAIL,
    GET_OUT_OF_JAIL_FREE,
    COLLECT_FROM_ALL,
    PAY_ALL_PLAYERS,
    REPAIRS,
    COLLECT_INVENTORY_CARD
}

data class Card(
    val id: String = "",
    val deck: CardDeckType = CardDeckType.CHANCE,
    val title: String = "",
    val description: String = "",
    val action: CardActionType = CardActionType.COLLECT_BANK,
    val amount: Int = 0,
    val targetTile: Int = 0,
    val perHouseCost: Int = 0,
    val perHotelCost: Int = 0,
    val inventoryCardType: InventoryCardType? = null
)

typealias GameCard = Card

enum class TurnPhase {
    WAITING_FOR_ROLL,
    AWAITING_BUY_DECISION,
    AUCTION,
    CARD_DRAWN,
    DEBT_RESOLUTION,
    TURN_END,
    GAME_OVER
}

data class AuctionState(
    val tileIndex: Int,
    val currentBid: Int,
    val highestBidderId: String?,
    val activeBidderIds: List<String>,
    val currentTurnBidderIndex: Int
) {
    val currentBidderId: String?
        get() = activeBidderIds.getOrNull(currentTurnBidderIndex)
}

data class TradeOffer(
    val fromPlayerId: String,
    val toPlayerId: String,
    val offeredTileIndices: List<Int> = emptyList(),
    val requestedTileIndices: List<Int> = emptyList(),
    val offeredCash: Int = 0,
    val requestedCash: Int = 0,
    val offeredJailFreeCards: Int = 0,
    val requestedJailFreeCards: Int = 0
)

data class GameSettings(
    val startingCash: Int = 1500,
    val freeParkingPotEnabled: Boolean = true,
    val powerSavingMode: Boolean = false,
    val boardTheme: BoardTheme = BoardTheme.CLASSIC_40,
    val limitMode: GameLimitMode = GameLimitMode.UNLIMITED,
    val turnTimerSeconds: Int = 30,
    val goSalaryBase: Int = 200,
    val lapInflationEnabled: Boolean? = null
) {
    fun isLapInflationActive(): Boolean =
        lapInflationEnabled ?: (limitMode == GameLimitMode.UNLIMITED)
}

data class PlayerSetupConfig(
    val name: String,
    val isBot: Boolean,
    val token: PlayerToken,
    val colorHex: Long
)

data class Dice(
    val firstDie: Int = 1,
    val secondDie: Int = 1
) {
    val total: Int get() = firstDie + secondDie
    val isDoubles: Boolean get() = firstDie == secondDie
}

data class GameLogEntry(
    val id: Long,
    val message: String,
    val accentHex: Long? = null,
    val timestampMs: Long = System.currentTimeMillis()
)

data class PlayerWealthBreakdown(
    val playerId: String,
    val playerName: String,
    val colorHex: Long,
    val cash: Int,
    val propertyWorth: Int,
    val buildingWorth: Int,
    val isBankrupt: Boolean
) {
    val totalWealth: Int
        get() = if (isBankrupt) 0 else (cash + propertyWorth + buildingWorth).coerceAtLeast(0)
}

data class WealthSnapshot(
    val stepIndex: Int,
    val turnNumber: Int,
    val wealthByPlayerId: Map<String, Int>
)

data class MapStats(
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val highestNetWorth: Int = 0
) {
    val winRatePercent: Int
        get() = if (gamesPlayed <= 0) 0 else kotlin.math.round((gamesWon * 100.0) / gamesPlayed).toInt().coerceIn(0, 100)
}

data class UserProfileStats(
    val playerName: String = "Jugador 1",
    val favoriteToken: PlayerToken = PlayerToken.HAT,
    val gamesPlayed: Int = 0,
    val gamesWon: Int = 0,
    val totalPropertiesAccumulated: Int = 0,
    val totalPlayTimeMillis: Long = 0L,
    val highestNetWorth: Int = 0,
    val mapStats: Map<String, MapStats> = emptyMap()
) {
    val winRatePercent: Int
        get() = if (gamesPlayed <= 0) 0 else ((gamesWon * 100f) / gamesPlayed).toInt().coerceIn(0, 100)

    val averagePlayTimeMillis: Long
        get() = if (gamesPlayed <= 0) 0L else totalPlayTimeMillis / gamesPlayed
}

data class GameState(
    val matchId: String = "",
    val tiles: List<BoardTile> = emptyList(),
    val players: List<Player> = emptyList(),
    val currentPlayerIndex: Int = 0,
    val turnPhase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
    val dice1: Int = 1,
    val dice2: Int = 1,
    val consecutiveDoubles: Int = 0,
    val rolledDoublesThisTurn: Boolean = false,
    val freeParkingPot: Int = 0,
    val pendingCard: Card? = null,
    val auction: AuctionState? = null,
    val pendingTrade: TradeOffer? = null,
    val debtAmount: Int = 0,
    val debtCreditorId: String? = null, // null = Bank
    val settings: GameSettings = GameSettings(),
    val logs: List<GameLogEntry> = emptyList(),
    val winnerId: String? = null,
    val turnCount: Int = 1,
    val chanceDeckOrder: List<Int> = emptyList(),
    val chestDeckOrder: List<Int> = emptyList(),
    val elapsedTimeMillis: Long = 0L,
    // Milestone tracking counters (for 100 achievements)
    val doublesRolledByPlayer: Map<String, Int> = emptyMap(),
    val helicoideVisitsByPlayer: Map<String, Int> = emptyMap(),
    val bailPaidByPlayer: Map<String, Int> = emptyMap(),
    val jailCardExitByPlayer: Map<String, Int> = emptyMap(),
    val jailDoublesExitByPlayer: Map<String, Int> = emptyMap(),
    val taxesPaidByPlayer: Map<String, Int> = emptyMap(),
    val freeParkingCollectedByPlayer: Map<String, Int> = emptyMap(),
    val auctionsWonByPlayer: Map<String, Int> = emptyMap(),
    val tradesCompletedByPlayer: Map<String, Int> = emptyMap(),
    val cardsDrawnByPlayer: Map<String, Int> = emptyMap(),
    val rentCollectedByPlayer: Map<String, Int> = emptyMap(),
    val mortgagedCountByPlayer: Map<String, Int> = emptyMap(),
    val unmortgagedCountByPlayer: Map<String, Int> = emptyMap(),
    val bankruptciesCausedByPlayer: Map<String, Int> = emptyMap(),
    val lowestCashSeenByPlayer: Map<String, Int> = emptyMap()
) {
    val currentPlayer: Player?
        get() = players.getOrNull(currentPlayerIndex)

    val currentTile: BoardTile?
        get() = currentPlayer?.let { tiles.getOrNull(it.position) }

    val boardSize: Int
        get() = if (tiles.isNotEmpty()) tiles.size else settings.boardTheme.tileCount
}

fun formatArepas(amount: Int): String = if (amount == 1) "1 arepa" else "$amount arepas"

fun formatArepasLong(amount: Long): String = if (amount == 1L) "1 arepa" else "$amount arepas"

fun formatArepasCompact(amount: Int): String = "$amount arp"


