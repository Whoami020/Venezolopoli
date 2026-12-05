package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class FirestoreUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "Jugador 1",
    val favoriteToken: String = PlayerToken.HAT.name,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val totalPropertiesAccumulated: Long = 0L,
    val totalPlayTimeMillis: Long = 0L,
    val highestNetWorth: Long = 0L,
    val mapStats: Map<String, Map<String, Long>> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toUserProfileStats(): UserProfileStats {
        val convertedMapStats = mapStats.mapValues { (_, raw) ->
            MapStats(
                gamesPlayed = (raw["gamesPlayed"] ?: 0L).toInt().coerceAtLeast(0),
                gamesWon = (raw["gamesWon"] ?: 0L).toInt().coerceAtLeast(0),
                highestNetWorth = (raw["highestNetWorth"] ?: 0L).toInt().coerceAtLeast(0)
            )
        }
        return UserProfileStats(
            playerName = playerName.ifBlank { "Jugador 1" },
            favoriteToken = enumValues<PlayerToken>().firstOrNull { it.name == favoriteToken } ?: PlayerToken.HAT,
            gamesPlayed = gamesPlayed.toInt().coerceAtLeast(0),
            gamesWon = gamesWon.toInt().coerceAtLeast(0),
            totalPropertiesAccumulated = totalPropertiesAccumulated.toInt().coerceAtLeast(0),
            totalPlayTimeMillis = totalPlayTimeMillis.coerceAtLeast(0L),
            highestNetWorth = highestNetWorth.toInt().coerceAtLeast(0),
            mapStats = convertedMapStats
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreLeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val playerName: String = "Jugador 1",
    val favoriteToken: String = PlayerToken.HAT.name,
    val gamesPlayed: Long = 0L,
    val gamesWon: Long = 0L,
    val totalPropertiesAccumulated: Long = 0L,
    val highestNetWorth: Long = 0L,
    val winRatePercent: Long = 0L,
    val mapStats: Map<String, Map<String, Long>> = emptyMap(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toLeaderboardEntry(): LeaderboardEntry {
        val convertedMapStats = mapStats.mapValues { (_, raw) ->
            MapStats(
                gamesPlayed = (raw["gamesPlayed"] ?: 0L).toInt().coerceAtLeast(0),
                gamesWon = (raw["gamesWon"] ?: 0L).toInt().coerceAtLeast(0),
                highestNetWorth = (raw["highestNetWorth"] ?: 0L).toInt().coerceAtLeast(0)
            )
        }
        return LeaderboardEntry(
            userId = userId.ifBlank { id },
            playerName = playerName.ifBlank { "Jugador" },
            favoriteToken = enumValues<PlayerToken>().firstOrNull { it.name == favoriteToken } ?: PlayerToken.HAT,
            gamesPlayed = gamesPlayed.toInt().coerceAtLeast(0),
            gamesWon = gamesWon.toInt().coerceAtLeast(0),
            totalPropertiesAccumulated = totalPropertiesAccumulated.toInt().coerceAtLeast(0),
            highestNetWorth = highestNetWorth.toInt().coerceAtLeast(0),
            winRatePercent = if (winRatePercent > 0L) {
                winRatePercent.toInt().coerceIn(0, 100)
            } else if (gamesPlayed > 0L) {
                ((gamesWon * 100L) / gamesPlayed).toInt().coerceIn(0, 100)
            } else {
                0
            },
            mapStats = convertedMapStats
        )
    }
}

data class LeaderboardEntry(
    val userId: String,
    val playerName: String,
    val favoriteToken: PlayerToken,
    val gamesPlayed: Int,
    val gamesWon: Int,
    val totalPropertiesAccumulated: Int,
    val highestNetWorth: Int,
    val winRatePercent: Int,
    val mapStats: Map<String, MapStats> = emptyMap()
)

@Keep
@IgnoreExtraProperties
data class LobbyPlayerEntry(
    val userId: String = "",
    val username: String = "",
    val token: String = PlayerToken.HAT.name,
    val colorHex: Long = 0xFFD32F2FL,
    val bot: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class FirestoreOnlineMatch(
    @DocumentId val id: String = "",
    val hostUid: String = "",
    val roomCode: String = "",
    val status: String = "WAITING",
    val memberUids: List<String> = emptyList(),
    val lobbyPlayers: List<Map<String, Any>> = emptyList(),
    val maxPlayers: Long = 4L,
    val startingCash: Long = 1500L,
    val freeParkingPotEnabled: Boolean = true,
    val boardTheme: String = BoardTheme.CLASSIC_40.name,
    val limitMode: String = GameLimitMode.UNLIMITED.name,
    val turnTimerSeconds: Long = 30L,
    val goSalaryBase: Long = 200L,
    val lapInflationEnabled: Boolean? = null,
    val currentPlayerIndex: Long = 0L,
    val turnPhase: String = TurnPhase.WAITING_FOR_ROLL.name,
    val dice1: Long = 1L,
    val dice2: Long = 1L,
    val consecutiveDoubles: Long = 0L,
    val rolledDoublesThisTurn: Boolean = false,
    val freeParkingPot: Long = 0L,
    val debtAmount: Long = 0L,
    val debtCreditorId: String? = null,
    val winnerId: String? = null,
    val turnCount: Long = 1L,
    val chanceDeckOrder: List<Long> = emptyList(),
    val chestDeckOrder: List<Long> = emptyList(),
    val lastLogMessage: String = "",
    val pendingCardId: String? = null,
    val auctionTileIndex: Long? = null,
    val auctionCurrentBid: Long? = null,
    val auctionHighestBidderId: String? = null,
    val auctionActiveBidderIds: List<String>? = null,
    val auctionTurnIndex: Long? = null,
    val pendingTradeFromId: String? = null,
    val pendingTradeToId: String? = null,
    val pendingTradeOfferedTiles: List<Long>? = null,
    val pendingTradeRequestedTiles: List<Long>? = null,
    val pendingTradeOfferedCash: Long? = null,
    val pendingTradeRequestedCash: Long? = null,
    val pendingTradeOfferedJailCards: Long? = null,
    val pendingTradeRequestedJailCards: Long? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun boardThemeEnum(): BoardTheme =
        enumValues<BoardTheme>().firstOrNull { it.name == boardTheme } ?: BoardTheme.CLASSIC_40

    fun limitModeEnum(): GameLimitMode =
        enumValues<GameLimitMode>().firstOrNull { it.name == limitMode } ?: GameLimitMode.UNLIMITED

    fun isLapInflationActive(): Boolean =
        lapInflationEnabled ?: (limitModeEnum() == GameLimitMode.UNLIMITED)

    fun toPendingTradeOrNull(): TradeOffer? {
        val from = pendingTradeFromId?.takeIf { it.isNotBlank() } ?: return null
        val to = pendingTradeToId?.takeIf { it.isNotBlank() } ?: return null
        return TradeOffer(
            fromPlayerId = from,
            toPlayerId = to,
            offeredTileIndices = pendingTradeOfferedTiles.orEmpty().map { it.toInt() },
            requestedTileIndices = pendingTradeRequestedTiles.orEmpty().map { it.toInt() },
            offeredCash = (pendingTradeOfferedCash ?: 0L).toInt().coerceAtLeast(0),
            requestedCash = (pendingTradeRequestedCash ?: 0L).toInt().coerceAtLeast(0),
            offeredJailFreeCards = (pendingTradeOfferedJailCards ?: 0L).toInt().coerceAtLeast(0),
            requestedJailFreeCards = (pendingTradeRequestedJailCards ?: 0L).toInt().coerceAtLeast(0)
        )
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreMatchPlayer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val boardPosition: Long = 0L,
    val balance: Long = 1500L,
    val token: String = PlayerToken.HAT.name,
    val colorHex: Long = 0xFFD32F2FL,
    val seatOrder: Long = 0L,
    val bot: Boolean = false,
    val jailed: Boolean = false,
    val jailTurns: Long = 0L,
    val jailFreeCards: Long = 0L,
    val bankrupt: Boolean = false,
    val lapsCompleted: Long = 0L,
    val inactiveTurns: Long = 0L,
    val expelled: Boolean = false,
    val inventoryCards: List<String> = emptyList(),
    val hasTaxShield: Boolean = false,
    val hasRentShield: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toPlayer(boardSize: Int = 150): Player {
        val parsedCards = inventoryCards.mapNotNull { key ->
            enumValues<InventoryCardType>().firstOrNull { it.name == key }
        }
        val jailCardCount = jailFreeCards.toInt().coerceIn(0, 4)
        val rawPlayer = Player(
            userId = userId,
            username = username.ifBlank { "Jugador" },
            boardPosition = boardPosition.toInt().coerceIn(0, (boardSize - 1).coerceAtLeast(0)),
            balance = balance.toInt(),
            token = enumValues<PlayerToken>().firstOrNull { it.name == token } ?: PlayerToken.HAT,
            colorHex = colorHex,
            isBot = bot,
            inJail = jailed,
            jailTurns = jailTurns.toInt().coerceIn(0, 3),
            jailFreeCards = jailCardCount,
            isBankrupt = bankrupt || expelled,
            lapsCompleted = lapsCompleted.toInt().coerceAtLeast(0),
            inactiveTurns = inactiveTurns.toInt().coerceIn(0, 2),
            isExpelled = expelled,
            inventoryCards = parsedCards,
            hasTaxShield = hasTaxShield,
            hasRentShield = hasRentShield
        )
        return rawPlayer.copy(inventoryCards = rawPlayer.syncedInventoryCards())
    }
}

@Keep
@IgnoreExtraProperties
data class FirestoreMatchProperty(
    @DocumentId val id: String = "",
    val tileIndex: Long = 0L,
    val ownerId: String? = null,
    val houses: Long = 0L,
    val mortgaged: Boolean = false,
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FirestoreChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderColorHex: Long = 0xFFD32F2FL,
    val senderToken: String = PlayerToken.HAT.name,
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    val createdAt: Timestamp? = null
) {
    fun tokenEnum(): PlayerToken =
        enumValues<PlayerToken>().firstOrNull { it.name == senderToken } ?: PlayerToken.HAT
}

enum class AchievementType(
    val title: String,
    val description: String,
    val category: String = "General"
) {
    // Original 6 milestones
    FIRST_PROPERTY("Primera Propiedad Comprada", "Compra tu primera propiedad, estación o servicio en el tablero.", "Propiedades"),
    FIRST_MONOPOLY("Dueño del Barrio", "Reúne todas las propiedades de un mismo grupo de color.", "Construcción"),
    FIRST_HOTEL("Magnate Hotelero", "Construye tu primer hotel en una de tus propiedades.", "Construcción"),
    WEALTH_MAGNATE("Fortuna de Élite", "Alcanza 3000 arepas o más en efectivo o patrimonio neto.", "Riqueza"),
    FIRST_WIN("Primera Victoria", "Gana una partida completa frente a tus rivales.", "Victoria"),
    MAX_CASH_VICTORY("Victoria con Dinero Máximo", "Gana la partida terminando con 2500 arepas o más en efectivo.", "Victoria"),

    // 94 New Achievements (100 Total)
    // Propiedades & Portafolio (18)
    PROPS_2("Doble Título", "Posee 2 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_3("Pequeño Inversionista", "Posee 3 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_5("Cartera Activa", "Posee 5 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_8("Terrateniente Urbano", "Posee 8 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_10("Imperio en Expansión", "Posee 10 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_12("Coleccionista Nacional", "Posee 12 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_15("Señor de las Calles", "Posee 15 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_20("Monopolista Continental", "Posee 20 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_25("Dueño de Medio Mapa", "Posee 25 propiedades al mismo tiempo en una partida.", "Propiedades"),
    PROPS_30("Titán Inmobiliario", "Posee 30 propiedades al mismo tiempo en una partida.", "Propiedades"),
    FIRST_RAILROAD("Pasajero Frecuente", "Compra tu primera estación de metro o tren.", "Propiedades"),
    TWO_RAILROADS("Conexión Regional", "Posee 2 estaciones de tren al mismo tiempo.", "Propiedades"),
    THREE_RAILROADS("Red Ferroviaria", "Posee 3 estaciones de tren al mismo tiempo.", "Propiedades"),
    ALL_RAILROADS("Maestro de los Rieles", "Posee 4 o más estaciones de tren en la partida.", "Propiedades"),
    FIRST_UTILITY("Servicio Esencial", "Adquiere una compañía de servicios básicos.", "Propiedades"),
    BOTH_UTILITIES("Control de Energía y Agua", "Posee 2 compañías de servicios al mismo tiempo.", "Propiedades"),
    OWN_ANACO("Corazón Gasífero de Anaco", "Compra la ciudad de Anaco en el tablero.", "Propiedades"),
    OWN_CARACAS_AND_VALENCIA("Eje Central", "Posee Caracas y Valencia al mismo tiempo.", "Propiedades"),

    // Monopolios & Construcción (14)
    TWO_MONOPOLIES("Doble Monopolio", "Completa 2 grupos de color distintos en una partida.", "Construcción"),
    THREE_MONOPOLIES("Triple Corona Urbana", "Completa 3 grupos de color distintos en una partida.", "Construcción"),
    FOUR_MONOPOLIES("Dominio Multicolor", "Completa 4 grupos de color distintos en una partida.", "Construcción"),
    FIRST_HOUSE("Primera Obra", "Construye tu primera casa en una propiedad.", "Construcción"),
    HOUSES_3("Constructora en Marcha", "Mantén 3 casas construidas al mismo tiempo.", "Construcción"),
    HOUSES_5("Urbanismo Activo", "Mantén 5 casas construidas al mismo tiempo.", "Construcción"),
    HOUSES_8("Barrio Residencial", "Mantén 8 casas construidas al mismo tiempo.", "Construcción"),
    HOUSES_12("Desarrollador Estrella", "Mantén 12 casas construidas al mismo tiempo.", "Construcción"),
    HOUSES_16("Ciudad en Auge", "Mantén 16 casas construidas al mismo tiempo.", "Construcción"),
    HOUSES_20("Metrópolis Vertical", "Mantén 20 casas construidas al mismo tiempo.", "Construcción"),
    HOTELS_2("Cadena Hotelera", "Posee 2 hoteles al mismo tiempo en el tablero.", "Construcción"),
    HOTELS_3("Turismo Cinco Estrellas", "Posee 3 hoteles al mismo tiempo en el tablero.", "Construcción"),
    HOTELS_5("Emporio Hotelero", "Posee 5 hoteles al mismo tiempo en el tablero.", "Construcción"),
    HOTEL_ON_CAPITAL("Gran Hotel Capitalino", "Construye un hotel en Caracas o Valencia.", "Construcción"),

    // Riqueza & Efectivo (14)
    CASH_1800("Bolsa Llena", "Alcanza 1.800 arepas en efectivo.", "Riqueza"),
    CASH_2500("Reserva Estratégica", "Alcanza 2.500 arepas en efectivo.", "Riqueza"),
    CASH_3500("Bóveda de Oro", "Alcanza 3.500 arepas en efectivo.", "Riqueza"),
    CASH_5000("Caudal de Cinco Mil", "Alcanza 5.000 arepas en efectivo.", "Riqueza"),
    CASH_7500("Tesoro Nacional", "Alcanza 7.500 arepas en efectivo.", "Riqueza"),
    CASH_10000("Diez Mil Arepas", "Alcanza 10.000 arepas en efectivo.", "Riqueza"),
    CASH_15000("Multimillonario Criollo", "Alcanza 15.000 arepas en efectivo.", "Riqueza"),
    NET_WORTH_2500("Patrimonio Sólido", "Supera 2.500 arepas de patrimonio neto.", "Riqueza"),
    NET_WORTH_5000("Capital de Alto Nivel", "Supera 5.000 arepas de patrimonio neto.", "Riqueza"),
    NET_WORTH_7500("Gigante Financiero", "Supera 7.500 arepas de patrimonio neto.", "Riqueza"),
    NET_WORTH_10000("Diez Mil de Patrimonio", "Supera 10.000 arepas de patrimonio neto.", "Riqueza"),
    NET_WORTH_15000("Magnate Supremo", "Supera 15.000 arepas de patrimonio neto.", "Riqueza"),
    NET_WORTH_20000("Leyenda Económica", "Supera 20.000 arepas de patrimonio neto.", "Riqueza"),
    PHOENIX_RECOVERY("Ave Fénix", "Baja de 100 arepas y remonta por encima de 1.000.", "Riqueza"),

    // Vueltas & Modo Ilimitado (10)
    LAP_1("Primera Vuelta Completa", "Completa tu primera vuelta pasando por Salida.", "Vueltas"),
    LAP_2("Viajero Constante", "Completa 2 vueltas al tablero en una partida.", "Vueltas"),
    LAP_3("Ruta Consolidada", "Completa 3 vueltas al tablero en una partida.", "Vueltas"),
    LAP_5("Cinco Vueltas", "Completa 5 vueltas en una misma partida.", "Vueltas"),
    LAP_6_INFLATION("Era de Inflación", "Supera las 5 vueltas en modo ilimitado activando subida +50.", "Vueltas"),
    LAP_8("Maratón de Arepas", "Completa 8 vueltas en una misma partida.", "Vueltas"),
    LAP_10("Diez Vueltas de Gloria", "Completa 10 vueltas en una misma partida.", "Vueltas"),
    LAP_15("Viajero Incansable", "Completa 15 vueltas en una misma partida.", "Vueltas"),
    INFINITE_SURVIVOR("Veterano Ilimitado", "Llega al turno 30 jugando en Modo Ilimitado.", "Vueltas"),
    INFINITE_TYCOON("Magnate Sin Límites", "Alcanza 6.000 de patrimonio en Modo Ilimitado.", "Vueltas"),

    // Mapas & Modos de Juego (12)
    PLAY_CLASSIC_40("Clásico Venezolano", "Juega en el tablero original de 40 casillas.", "Mapas"),
    PLAY_VENEZUELA_80("Explorador de 80 Casillas", "Juega en el mapa de 80 casillas de solo ciudades venezolanas.", "Mapas"),
    PLAY_MEGA_150("Conquistador de 150 Casillas", "Juega en el gran circuito de 150 casillas.", "Mapas"),
    SOLO_ADVENTURE("Ruta en Solitario", "Inicia una partida individual de 1 jugador.", "Mapas"),
    CROWDED_TABLE_6("Mesa Multitudinaria", "Juega una partida con 6 o más jugadores.", "Mapas"),
    MEGA_TABLE_8("Cumbre de Ocho", "Juega una partida con 8 o más jugadores.", "Mapas"),
    GRAND_TABLE_12("Liga Completa de 12", "Juega una partida con 12 jugadores en el tablero.", "Mapas"),
    WIN_FAST_3000("Rey del Juego Rápido", "Gana una partida con límite de 3.000 arepas.", "Victoria"),
    WIN_MEDIUM_5000("Campeón del Modo Medio", "Gana una partida con límite de 5.000 arepas.", "Victoria"),
    WIN_HIGH_10000("Emperador del Modo Alto", "Gana una partida con límite de 10.000 arepas.", "Victoria"),
    WIN_VENEZUELA_80("Vencedor de la Ruta 80", "Gana una partida en el tablero de 80 casillas.", "Victoria"),
    WIN_MEGA_150("Soberano de las 150 Casillas", "Gana una partida en el tablero de 150 casillas.", "Victoria"),

    // Táctica, Dados, El Helicoide & Finanzas (16)
    FIRST_DOUBLES("Golpe de Suerte", "Saca dados dobles por primera vez.", "Táctica"),
    DOUBLES_5("Mano Caliente", "Saca dados dobles 5 veces en una misma partida.", "Táctica"),
    EL_HELICOIDE_VISITOR("Visita a El Helicoide", "Cae o ingresa a El Helicoide por primera vez.", "Táctica"),
    EL_HELICOIDE_BAIL("Fianza Pagada", "Paga 50 arepas para salir de El Helicoide.", "Táctica"),
    EL_HELICOIDE_CARD_EXIT("Salvo por la Carta", "Usa una carta para salir gratis de El Helicoide.", "Táctica"),
    EL_HELICOIDE_DOUBLES_EXIT("Escape con Dobles", "Sal de El Helicoide sacando dados dobles.", "Táctica"),
    ALCABALA_PAYER("Contribuyente de Alcabala", "Paga una Alcabala en el tablero.", "Táctica"),
    ALCABALA_500("Aporte Mayor de Alcabalas", "Paga 500 arepas acumulados en Alcabalas.", "Táctica"),
    PARKING_JACKPOT("Premio de Parking", "Cobra el pozo acumulado en Parking Gratuito.", "Táctica"),
    FIRST_AUCTION_WIN("Martillo Ganador", "Gana una propiedad en subasta pública.", "Táctica"),
    AUCTION_3_WINS("Rey de las Subastas", "Gana 3 propiedades en subasta en una partida.", "Táctica"),
    FIRST_TRADE("Trato Cerrado", "Completa tu primer intercambio con otro jugador.", "Táctica"),
    TRADES_3("Negociador Nato", "Completa 3 intercambios en una misma partida.", "Táctica"),
    FIRST_MORTGAGE("Liquidez de Emergencia", "Hipoteca una propiedad para obtener arepas.", "Táctica"),
    FIRST_UNMORTGAGE("Deuda Saldada", "Levanta la hipoteca de una propiedad.", "Táctica"),
    CAUSE_BANKRUPTCY("Golpe Definitivo", "Provoca la bancarrota de un rival en la mesa.", "Táctica"),

    // Trayectoria, Renta & Carrera (10)
    RENT_COLLECT_100("Primeros Alquileres", "Cobra 100 arepas acumulados en alquileres.", "Carrera"),
    RENT_COLLECT_500("Flujo de Caja", "Cobra 500 arepas acumulados en alquileres.", "Carrera"),
    RENT_COLLECT_1500("Renta Imparable", "Cobra 1.500 arepas acumulados en alquileres.", "Carrera"),
    RENT_COLLECT_3000("Recaudador Supremo", "Cobra 3.000 arepas acumulados en alquileres.", "Carrera"),
    CARDS_DRAWN_5("Destino en Cartas", "Roba 5 cartas de Suerte o Caja de Comunidad.", "Carrera"),
    TURN_20("Resistencia Táctica", "Alcanza el turno 20 en una partida.", "Carrera"),
    TURN_50("Batalla Prolongada", "Alcanza el turno 50 en una partida.", "Carrera"),
    CAREER_WINS_3("Tricampeón", "Acumula 3 victorias en tu historial de perfil.", "Carrera"),
    CAREER_WINS_5("Leyenda de la Mesa", "Acumula 5 victorias en tu historial de perfil.", "Carrera"),
    CAREER_PROPS_25("Archivo Histórico", "Acumula 25 propiedades en tu historial total.", "Carrera")
}

@Keep
@IgnoreExtraProperties
data class FirestoreAchievement(
    @DocumentId val id: String = "",
    val userId: String = "",
    val achievementKey: String = "",
    val title: String = "",
    val description: String = "",
    val rewardCashRecord: Long = 0L,
    val unlocked: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun achievementTypeOrNull(): AchievementType? =
        enumValues<AchievementType>().firstOrNull { it.name == achievementKey.ifBlank { id } }
}

data class PlayerAchievementItem(
    val type: AchievementType,
    val unlocked: Boolean,
    val rewardCashRecord: Int = 0,
    val unlockedAtMillis: Long? = null
)


