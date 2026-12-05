package com.example.data

import android.content.Context
import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class MatchStorage(context: Context) {
    val appContext: Context = context.applicationContext
    private val file = File(appContext.filesDir, "monopolio_saved_match.json")
    private val profileFile = File(appContext.filesDir, "monopolio_user_profile.json")

    fun hasSavedMatch(): Boolean = file.exists() && file.length() > 0L

    fun clearSavedMatch() {
        if (file.exists()) file.delete()
    }

    fun saveUserProfile(profile: UserProfileStats) {
        runCatching {
            val mapStatsObj = JSONObject().apply {
                profile.mapStats.forEach { (themeKey, stats) ->
                    put(themeKey, JSONObject().apply {
                        put("gamesPlayed", stats.gamesPlayed)
                        put("gamesWon", stats.gamesWon)
                        put("highestNetWorth", stats.highestNetWorth)
                    })
                }
            }
            val root = JSONObject().apply {
                put("playerName", profile.playerName)
                put("favoriteToken", profile.favoriteToken.name)
                put("gamesPlayed", profile.gamesPlayed)
                put("gamesWon", profile.gamesWon)
                put("totalPropertiesAccumulated", profile.totalPropertiesAccumulated)
                put("totalPlayTimeMillis", profile.totalPlayTimeMillis)
                put("highestNetWorth", profile.highestNetWorth)
                put("mapStats", mapStatsObj)
            }
            profileFile.writeText(root.toString())
        }
    }

    fun loadUserProfile(): UserProfileStats {
        if (!profileFile.exists()) return UserProfileStats()
        return runCatching {
            val root = JSONObject(profileFile.readText())
            val tokenName = root.optString("favoriteToken", PlayerToken.HAT.name)
            val parsedMapStats = mutableMapOf<String, MapStats>()
            val mapObj = root.optJSONObject("mapStats")
            if (mapObj != null) {
                val keys = mapObj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val entry = mapObj.optJSONObject(key) ?: continue
                    parsedMapStats[key] = MapStats(
                        gamesPlayed = entry.optInt("gamesPlayed", 0).coerceAtLeast(0),
                        gamesWon = entry.optInt("gamesWon", 0).coerceAtLeast(0),
                        highestNetWorth = entry.optInt("highestNetWorth", 0).coerceAtLeast(0)
                    )
                }
            }
            UserProfileStats(
                playerName = root.optString("playerName", "Jugador 1").ifBlank { "Jugador 1" },
                favoriteToken = enumValues<PlayerToken>().firstOrNull { it.name == tokenName } ?: PlayerToken.HAT,
                gamesPlayed = root.optInt("gamesPlayed", 0).coerceAtLeast(0),
                gamesWon = root.optInt("gamesWon", 0).coerceAtLeast(0),
                totalPropertiesAccumulated = root.optInt("totalPropertiesAccumulated", 0).coerceAtLeast(0),
                totalPlayTimeMillis = root.optLong("totalPlayTimeMillis", 0L).coerceAtLeast(0L),
                highestNetWorth = root.optInt("highestNetWorth", 0).coerceAtLeast(0),
                mapStats = parsedMapStats
            )
        }.getOrDefault(UserProfileStats())
    }

    fun saveMatch(state: GameState) {
        if (state.players.isEmpty()) return
        runCatching {
            val root = JSONObject().apply {
                put("matchId", state.matchId)
                put("currentPlayerIndex", state.currentPlayerIndex)
                put("turnPhase", state.turnPhase.name)
                put("dice1", state.dice1)
                put("dice2", state.dice2)
                put("consecutiveDoubles", state.consecutiveDoubles)
                put("rolledDoublesThisTurn", state.rolledDoublesThisTurn)
                put("freeParkingPot", state.freeParkingPot)
                put("debtAmount", state.debtAmount)
                put("debtCreditorId", state.debtCreditorId ?: JSONObject.NULL)
                put("winnerId", state.winnerId ?: JSONObject.NULL)
                put("turnCount", state.turnCount)
                put("startingCash", state.settings.startingCash)
                put("freeParkingPotEnabled", state.settings.freeParkingPotEnabled)
                put("powerSavingMode", state.settings.powerSavingMode)
                put("boardTheme", state.settings.boardTheme.name)
                put("limitMode", state.settings.limitMode.name)
                put("turnTimerSeconds", state.settings.turnTimerSeconds)
                put("goSalaryBase", state.settings.goSalaryBase)
                put("lapInflationEnabled", state.settings.lapInflationEnabled ?: JSONObject.NULL)
                put("elapsedTimeMillis", state.elapsedTimeMillis)

                put("players", JSONArray().apply {
                    state.players.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("token", p.token.name)
                            put("colorHex", p.colorHex)
                            put("isBot", p.isBot)
                            put("cash", p.cash)
                            put("position", p.position)
                            put("inJail", p.inJail)
                            put("jailTurns", p.jailTurns)
                            put("jailFreeCards", p.jailFreeCards)
                            put("isBankrupt", p.isBankrupt)
                            put("lapsCompleted", p.lapsCompleted)
                            put("inactiveTurns", p.inactiveTurns)
                            put("isExpelled", p.isExpelled)
                            put("hasTaxShield", p.hasTaxShield)
                            put("hasRentShield", p.hasRentShield)
                            put("inventoryCards", JSONArray(p.syncedInventoryCards().map { it.name }))
                        })
                    }
                })

                put("tileStates", JSONArray().apply {
                    state.tiles.forEach { t ->
                        put(JSONObject().apply {
                            put("index", t.index)
                            put("ownerId", t.ownerId ?: JSONObject.NULL)
                            put("houses", t.houses)
                            put("isMortgaged", t.isMortgaged)
                        })
                    }
                })

                put("chanceDeckOrder", JSONArray(state.chanceDeckOrder))
                put("chestDeckOrder", JSONArray(state.chestDeckOrder))
                put("logs", JSONArray().apply {
                    state.logs.take(15).forEach { log ->
                        put(JSONObject().apply {
                            put("id", log.id)
                            put("message", log.message)
                            put("accentHex", log.accentHex ?: JSONObject.NULL)
                        })
                    }
                })
            }
            file.writeText(root.toString())
        }
    }

    fun loadMatch(): GameState? {
        if (!file.exists()) return null
        return runCatching {
            val root = JSONObject(file.readText())
            val themeName = root.optString("boardTheme", BoardTheme.CLASSIC_40.name)
            val boardTheme = enumValues<BoardTheme>().firstOrNull { it.name == themeName } ?: BoardTheme.CLASSIC_40
            val limitName = root.optString("limitMode", GameLimitMode.UNLIMITED.name)
            val limitMode = enumValues<GameLimitMode>().firstOrNull { it.name == limitName } ?: GameLimitMode.UNLIMITED

            val baseTiles = BoardData.createBoard(boardTheme).toMutableList()
            val tileStates = root.getJSONArray("tileStates")
            for (i in 0 until tileStates.length()) {
                val obj = tileStates.getJSONObject(i)
                val idx = obj.getInt("index")
                val ownerId = if (obj.isNull("ownerId")) null else obj.getString("ownerId")
                val houses = obj.getInt("houses")
                val isMortgaged = obj.getBoolean("isMortgaged")
                if (idx in baseTiles.indices) {
                    baseTiles[idx] = baseTiles[idx].copy(
                        ownerId = ownerId,
                        houses = houses,
                        isMortgaged = isMortgaged
                    )
                }
            }

            val playersArr = root.getJSONArray("players")
            val players = buildList {
                for (i in 0 until playersArr.length()) {
                    val obj = playersArr.getJSONObject(i)
                    val invArr = obj.optJSONArray("inventoryCards")
                    val invCards = buildList {
                        if (invArr != null) {
                            for (j in 0 until invArr.length()) {
                                val cardName = invArr.optString(j)
                                enumValues<InventoryCardType>().firstOrNull { it.name == cardName }?.let { add(it) }
                            }
                        }
                    }
                    val jailCardsCount = obj.getInt("jailFreeCards")
                    val basePlayer = Player(
                        userId = obj.getString("id"),
                        username = obj.getString("name"),
                        boardPosition = obj.getInt("position").coerceIn(0, (baseTiles.size - 1).coerceAtLeast(0)),
                        balance = obj.getInt("cash"),
                        token = enumValues<PlayerToken>().firstOrNull { it.name == obj.getString("token") } ?: PlayerToken.HAT,
                        colorHex = obj.getLong("colorHex"),
                        isBot = obj.getBoolean("isBot"),
                        inJail = obj.getBoolean("inJail"),
                        jailTurns = obj.getInt("jailTurns"),
                        jailFreeCards = jailCardsCount,
                        isBankrupt = obj.getBoolean("isBankrupt"),
                        lapsCompleted = obj.optInt("lapsCompleted", 0).coerceAtLeast(0),
                        inactiveTurns = obj.optInt("inactiveTurns", 0).coerceIn(0, 2),
                        isExpelled = obj.optBoolean("isExpelled", false),
                        inventoryCards = invCards,
                        hasTaxShield = obj.optBoolean("hasTaxShield", false),
                        hasRentShield = obj.optBoolean("hasRentShield", false)
                    )
                    add(basePlayer.copy(inventoryCards = basePlayer.syncedInventoryCards()))
                }
            }

            val chanceArr = root.optJSONArray("chanceDeckOrder")
            val chanceOrder = buildList {
                if (chanceArr != null) {
                    for (i in 0 until chanceArr.length()) add(chanceArr.getInt(i))
                }
            }.ifEmpty { BoardData.chanceCards.indices.toList() }

            val chestArr = root.optJSONArray("chestDeckOrder")
            val chestOrder = buildList {
                if (chestArr != null) {
                    for (i in 0 until chestArr.length()) add(chestArr.getInt(i))
                }
            }.ifEmpty { BoardData.communityChestCards.indices.toList() }

            val logsArr = root.optJSONArray("logs")
            val logs = buildList {
                if (logsArr != null) {
                    for (i in 0 until logsArr.length()) {
                        val l = logsArr.getJSONObject(i)
                        add(
                            GameLogEntry(
                                id = l.getLong("id"),
                                message = l.getString("message"),
                                accentHex = if (l.isNull("accentHex")) null else l.getLong("accentHex")
                            )
                        )
                    }
                }
            }

            val rawPhase = enumValues<TurnPhase>().firstOrNull { it.name == root.getString("turnPhase") } ?: TurnPhase.WAITING_FOR_ROLL
            val safePhase = if (rawPhase == TurnPhase.AUCTION || rawPhase == TurnPhase.CARD_DRAWN) {
                TurnPhase.TURN_END
            } else rawPhase

            val lapInflation = if (root.has("lapInflationEnabled") && !root.isNull("lapInflationEnabled")) {
                root.optBoolean("lapInflationEnabled")
            } else {
                null
            }

            GameState(
                matchId = root.getString("matchId"),
                tiles = baseTiles,
                players = players,
                currentPlayerIndex = root.getInt("currentPlayerIndex"),
                turnPhase = safePhase,
                dice1 = root.getInt("dice1"),
                dice2 = root.getInt("dice2"),
                consecutiveDoubles = root.getInt("consecutiveDoubles"),
                rolledDoublesThisTurn = root.getBoolean("rolledDoublesThisTurn"),
                freeParkingPot = root.getInt("freeParkingPot"),
                debtAmount = root.getInt("debtAmount"),
                debtCreditorId = if (root.isNull("debtCreditorId")) null else root.getString("debtCreditorId"),
                winnerId = if (root.isNull("winnerId")) null else root.getString("winnerId"),
                turnCount = root.getInt("turnCount"),
                settings = GameSettings(
                    startingCash = root.getInt("startingCash"),
                    freeParkingPotEnabled = root.getBoolean("freeParkingPotEnabled"),
                    powerSavingMode = root.optBoolean("powerSavingMode", false),
                    boardTheme = boardTheme,
                    limitMode = limitMode,
                    turnTimerSeconds = root.optInt("turnTimerSeconds", 30).coerceIn(0, 60),
                    goSalaryBase = root.optInt("goSalaryBase", 200).coerceIn(50, 1000),
                    lapInflationEnabled = lapInflation
                ),
                logs = logs,
                chanceDeckOrder = chanceOrder,
                chestDeckOrder = chestOrder,
                elapsedTimeMillis = root.optLong("elapsedTimeMillis", 0L).coerceAtLeast(0L)
            )
        }.getOrNull()
    }
}
