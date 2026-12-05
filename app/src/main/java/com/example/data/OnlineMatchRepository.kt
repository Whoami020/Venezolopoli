package com.example.data

import android.content.Context
import com.example.R
import com.example.model.*
import com.example.ui.theme.PLAYER_COLOR_PALETTE
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OnlineMatchRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de acceder a Firestore.")
    }

    fun observeUserProfile(userId: String): Flow<FirestoreUserProfile?> = flow {
        val uid = requireUserId()
        require(uid == userId) { "No autorizado para leer otro perfil." }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        FirestoreUserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    private fun serializeMapStats(mapStats: Map<String, MapStats>): Map<String, Map<String, Long>> {
        return mapStats.entries
            .take(6)
            .associate { (themeKey, stats) ->
                themeKey to mapOf(
                    "gamesPlayed" to stats.gamesPlayed.coerceAtLeast(0).toLong(),
                    "gamesWon" to stats.gamesWon.coerceAtLeast(0).toLong(),
                    "highestNetWorth" to stats.highestNetWorth.coerceAtLeast(0).toLong()
                )
            }
    }

    suspend fun saveUserProfile(profile: UserProfileStats): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Usuario no autenticado."))
        val path = "users/$uid"
        return try {
            val sanitizedName = profile.playerName.trim().ifBlank { "Jugador 1" }.take(30)
            val safePlayed = profile.gamesPlayed.coerceAtLeast(0).toLong()
            val safeWon = profile.gamesWon.coerceIn(0, profile.gamesPlayed.coerceAtLeast(0)).toLong()
            val safeProps = profile.totalPropertiesAccumulated.coerceAtLeast(0).toLong()
            val safePlayTime = profile.totalPlayTimeMillis.coerceAtLeast(0L)
            val safeNetWorth = profile.highestNetWorth.coerceAtLeast(0).toLong()
            val safeMapStats = serializeMapStats(profile.mapStats)

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "playerName" to sanitizedName,
                    "favoriteToken" to profile.favoriteToken.name,
                    "gamesPlayed" to safePlayed,
                    "gamesWon" to safeWon,
                    "totalPropertiesAccumulated" to safeProps,
                    "totalPlayTimeMillis" to safePlayTime,
                    "highestNetWorth" to safeNetWorth,
                    "mapStats" to safeMapStats,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "playerName" to sanitizedName,
                        "favoriteToken" to profile.favoriteToken.name,
                        "gamesPlayed" to safePlayed,
                        "gamesWon" to safeWon,
                        "totalPropertiesAccumulated" to safeProps,
                        "totalPlayTimeMillis" to safePlayTime,
                        "highestNetWorth" to safeNetWorth,
                        "mapStats" to safeMapStats,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Upsert signed-in global leaderboard summary (best effort inside try)
            val leaderboardRef = db.collection("leaderboard").document(uid)
            val leaderboardExisting = leaderboardRef.get().await()
            val winRate = if (safePlayed <= 0L) 0L else ((safeWon * 100L) / safePlayed).coerceIn(0L, 100L)
            if (!leaderboardExisting.exists()) {
                leaderboardRef.set(
                    mapOf(
                        "userId" to uid,
                        "playerName" to sanitizedName,
                        "favoriteToken" to profile.favoriteToken.name,
                        "gamesPlayed" to safePlayed,
                        "gamesWon" to safeWon,
                        "totalPropertiesAccumulated" to safeProps,
                        "highestNetWorth" to safeNetWorth,
                        "winRatePercent" to winRate,
                        "mapStats" to safeMapStats,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                leaderboardRef.update(
                    mapOf(
                        "playerName" to sanitizedName,
                        "favoriteToken" to profile.favoriteToken.name,
                        "gamesPlayed" to safePlayed,
                        "gamesWon" to safeWon,
                        "totalPropertiesAccumulated" to safeProps,
                        "highestNetWorth" to safeNetWorth,
                        "winRatePercent" to winRate,
                        "mapStats" to safeMapStats,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeLeaderboard(limit: Long = 25L): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        val path = "leaderboard"
        emitAll(
            db.collection(path)
                .limit(limit.coerceIn(5L, 50L))
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreLeaderboardEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).map { it.toLeaderboardEntry() }
                        .sortedWith(
                            compareByDescending<LeaderboardEntry> { it.gamesWon }
                                .thenByDescending { it.highestNetWorth }
                                .thenByDescending { it.winRatePercent }
                                .thenBy { it.playerName }
                        )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserAchievements(userId: String): Flow<List<FirestoreAchievement>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "No autorizado para leer logros de otro usuario." }
        val path = "users/$uid/achievements"
        emitAll(
            db.collection("users").document(uid)
                .collection("achievements")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreAchievement::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun unlockAchievement(
        type: AchievementType,
        cashOrWorthRecord: Int
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Usuario no autenticado."))
        val path = "users/$uid/achievements/${type.name}"
        return try {
            val docRef = db.collection("users").document(uid)
                .collection("achievements").document(type.name)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.success(false)
            }
            val payload = mapOf(
                "userId" to uid,
                "achievementKey" to type.name,
                "title" to type.title.take(60),
                "description" to type.description.take(160),
                "rewardCashRecord" to cashOrWorthRecord.coerceAtLeast(0).toLong(),
                "unlocked" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeUserMatches(userId: String): Flow<List<FirestoreOnlineMatch>> = flow {
        val uid = requireUserId()
        require(uid == userId) { "Consulta debe filtrarse al usuario autenticado." }
        val path = "online_matches"
        emitAll(
            db.collection(path)
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreOnlineMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatch(matchId: String): Flow<FirestoreOnlineMatch?> = flow {
        val uid = requireUserId()
        val cleanId = matchId.trim()
        require(cleanId.isNotBlank()) { "El código de sala no puede estar vacío." }
        val path = "online_matches/$cleanId"
        emitAll(
            db.collection("online_matches").document(cleanId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        FirestoreOnlineMatch::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchPlayers(matchId: String): Flow<List<FirestoreMatchPlayer>> = flow {
        val uid = requireUserId()
        val path = "online_matches/$matchId/players"
        emitAll(
            db.collection("online_matches").document(matchId)
                .collection("players")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreMatchPlayer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.seatOrder }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchProperties(matchId: String): Flow<List<FirestoreMatchProperty>> = flow {
        val uid = requireUserId()
        val path = "online_matches/$matchId/properties"
        emitAll(
            db.collection("online_matches").document(matchId)
                .collection("properties")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreMatchProperty::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.tileIndex }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeMatchMessages(matchId: String): Flow<List<FirestoreChatMessage>> = flow {
        val uid = requireUserId()
        val cleanId = matchId.trim()
        require(cleanId.isNotBlank()) { "El código de sala no puede estar vacío." }
        val path = "online_matches/$cleanId/messages"
        emitAll(
            db.collection("online_matches").document(cleanId)
                .collection("messages")
                .whereArrayContains("memberUids", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FirestoreChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<FirestoreChatMessage> {
                            it.createdAt?.toDate()?.time ?: Long.MAX_VALUE
                        }.thenBy { it.id }
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun sendChatMessage(
        matchId: String,
        senderName: String,
        senderToken: PlayerToken,
        senderColorHex: Long,
        rawText: String,
        memberUids: List<String> = emptyList()
    ): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val cleanId = matchId.trim()
        val cleanText = rawText.trim()
        if (cleanText.isEmpty()) {
            return Result.failure(IllegalArgumentException("Escribe un mensaje antes de enviar."))
        }
        if (cleanText.length > 280) {
            return Result.failure(IllegalArgumentException("El mensaje no puede superar los 280 caracteres."))
        }
        val path = "online_matches/$cleanId/messages"
        return try {
            val matchRef = db.collection("online_matches").document(cleanId)
            val resolvedMembers = memberUids.ifEmpty {
                val snap = matchRef.get().await()
                val match = snap.toObject(
                    FirestoreOnlineMatch::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                match?.memberUids.orEmpty()
            }
            if (uid !in resolvedMembers) {
                return Result.failure(IllegalStateException("No perteneces a esta sala online."))
            }
            val cleanSenderName = senderName.trim().ifBlank { "Jugador" }.take(30)
            val msgRef = matchRef.collection("messages").document()
            msgRef.set(
                mapOf(
                    "senderUid" to uid,
                    "senderName" to cleanSenderName,
                    "senderColorHex" to senderColorHex,
                    "senderToken" to senderToken.name,
                    "text" to cleanText,
                    "memberUids" to resolvedMembers,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun createOnlineRoom(
        playerName: String,
        token: PlayerToken,
        startingCash: Int,
        maxPlayers: Int,
        freeParkingPotEnabled: Boolean,
        boardTheme: BoardTheme = BoardTheme.CLASSIC_40,
        limitMode: GameLimitMode = GameLimitMode.UNLIMITED,
        colorHex: Long = PLAYER_COLOR_PALETTE.first(),
        turnTimerSeconds: Int = 30,
        goSalaryBase: Int = 200,
        lapInflationEnabled: Boolean = (limitMode == GameLimitMode.UNLIMITED)
    ): Result<String> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val roomCode = generateRoomCode()
        val path = "online_matches/$roomCode"
        return try {
            val cleanName = playerName.trim().ifBlank { "Jugador 1" }.take(30)
            val minOnlinePlayers = maxOf(2, boardTheme.minPlayers)
            val safeMaxPlayers = maxPlayers.coerceIn(minOnlinePlayers, boardTheme.maxPlayers).toLong()
            val safeCash = startingCash.coerceIn(500, 10000).toLong()
            val safeTimer = if (turnTimerSeconds in listOf(0, 15, 30, 45)) turnTimerSeconds.toLong() else 30L
            val safeGoSalary = if (goSalaryBase in listOf(150, 200, 300, 400)) goSalaryBase.toLong() else 200L
            val chanceOrder = BoardData.chanceCardsFor(boardTheme).indices.shuffled().map { it.toLong() }
            val chestOrder = BoardData.communityChestCardsFor(boardTheme).indices.shuffled().map { it.toLong() }
            val hostColor = if (colorHex != 0L) colorHex else PLAYER_COLOR_PALETTE.first()

            val payload = mapOf(
                "hostUid" to uid,
                "roomCode" to roomCode,
                "status" to "WAITING",
                "memberUids" to listOf(uid),
                "lobbyPlayers" to listOf(
                    mapOf(
                        "userId" to uid,
                        "username" to cleanName,
                        "token" to token.name,
                        "colorHex" to hostColor,
                        "bot" to false
                    )
                ),
                "maxPlayers" to safeMaxPlayers,
                "startingCash" to safeCash,
                "freeParkingPotEnabled" to freeParkingPotEnabled,
                "boardTheme" to boardTheme.name,
                "limitMode" to limitMode.name,
                "turnTimerSeconds" to safeTimer,
                "goSalaryBase" to safeGoSalary,
                "lapInflationEnabled" to lapInflationEnabled,
                "currentPlayerIndex" to 0L,
                "turnPhase" to TurnPhase.WAITING_FOR_ROLL.name,
                "dice1" to 1L,
                "dice2" to 1L,
                "consecutiveDoubles" to 0L,
                "rolledDoublesThisTurn" to false,
                "freeParkingPot" to 0L,
                "debtAmount" to 0L,
                "turnCount" to 1L,
                "chanceDeckOrder" to chanceOrder,
                "chestDeckOrder" to chestOrder,
                "lastLogMessage" to "Sala $roomCode creada por $cleanName (${boardTheme.displayName}).",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("online_matches").document(roomCode).set(payload).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinOnlineRoom(
        rawRoomCode: String,
        playerName: String,
        preferredToken: PlayerToken,
        preferredColorHex: Long? = null
    ): Result<String> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val roomCode = rawRoomCode.trim().uppercase()
        if (!roomCode.matches(Regex("^[A-Z0-9]{4,16}$"))) {
            return Result.failure(IllegalArgumentException("Código de sala inválido (usa 4–16 letras o números)."))
        }
        val path = "online_matches/$roomCode"
        return try {
            val docRef = db.collection("online_matches").document(roomCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("No existe ninguna sala con código $roomCode."))
            }
            val match = snap.toObject(
                FirestoreOnlineMatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Datos de sala inválidos."))

            if (uid in match.memberUids) {
                return Result.success(roomCode)
            }
            if (match.status != "WAITING") {
                return Result.failure(IllegalStateException("La sala $roomCode ya ha comenzado."))
            }
            if (match.lobbyPlayers.size >= match.maxPlayers.toInt()) {
                return Result.failure(IllegalStateException("La sala $roomCode está llena."))
            }

            val cleanName = playerName.trim().ifBlank { "Jugador ${match.lobbyPlayers.size + 1}" }.take(30)
            val usedTokens = match.lobbyPlayers.mapNotNull { it["token"] as? String }.toSet()
            val chosenToken = if (preferredToken.name !in usedTokens) {
                preferredToken
            } else {
                PlayerToken.entries.firstOrNull { it.name !in usedTokens } ?: preferredToken
            }
            val usedColors = match.lobbyPlayers.mapNotNull { (it["colorHex"] as? Number)?.toLong() }.toSet()
            val seatColor = when {
                preferredColorHex != null && preferredColorHex !in usedColors -> preferredColorHex
                else -> PLAYER_COLOR_PALETTE.firstOrNull { it !in usedColors }
                    ?: PLAYER_COLOR_PALETTE.getOrElse(match.lobbyPlayers.size % PLAYER_COLOR_PALETTE.size) { PLAYER_COLOR_PALETTE.last() }
            }

            val updatedLobby = match.lobbyPlayers + mapOf(
                "userId" to uid,
                "username" to cleanName,
                "token" to chosenToken.name,
                "colorHex" to seatColor,
                "bot" to false
            )
            docRef.update(
                mapOf(
                    "memberUids" to (match.memberUids + uid),
                    "lobbyPlayers" to updatedLobby,
                    "lastLogMessage" to "$cleanName se unió a la sala.".take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(roomCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addBotToWaitingRoom(roomCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val cleanCode = roomCode.trim().uppercase()
        val path = "online_matches/$cleanCode"
        return try {
            val docRef = db.collection("online_matches").document(cleanCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("La sala $cleanCode no existe."))
            }
            val match = snap.toObject(
                FirestoreOnlineMatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Datos de sala inválidos."))

            if (match.hostUid != uid) {
                return Result.failure(IllegalStateException("Solo el anfitrión puede añadir bots."))
            }
            if (match.status != "WAITING") {
                return Result.failure(IllegalStateException("La sala ya está en curso."))
            }
            if (match.lobbyPlayers.size >= match.maxPlayers.toInt()) {
                return Result.failure(IllegalStateException("La sala alcanzó el límite de ${match.maxPlayers} jugadores."))
            }

            val existingIds = match.lobbyPlayers.mapNotNull { it["userId"] as? String }.toSet()
            var botNum = 1
            while ("bot_$botNum" in existingIds) botNum++
            val botUid = "bot_$botNum"
            val botName = "Bot IA $botNum"

            val usedTokens = match.lobbyPlayers.mapNotNull { it["token"] as? String }.toSet()
            val botToken = PlayerToken.entries.firstOrNull { it.name !in usedTokens }
                ?: PlayerToken.entries[match.lobbyPlayers.size % PlayerToken.entries.size]
            val usedColors = match.lobbyPlayers.mapNotNull { (it["colorHex"] as? Number)?.toLong() }.toSet()
            val botColor = PLAYER_COLOR_PALETTE.firstOrNull { it !in usedColors }
                ?: PLAYER_COLOR_PALETTE.getOrElse(match.lobbyPlayers.size % PLAYER_COLOR_PALETTE.size) { PLAYER_COLOR_PALETTE.last() }

            val updatedLobby = match.lobbyPlayers + mapOf(
                "userId" to botUid,
                "username" to botName,
                "token" to botToken.name,
                "colorHex" to botColor,
                "bot" to true
            )
            docRef.update(
                mapOf(
                    "lobbyPlayers" to updatedLobby,
                    "lastLogMessage" to "$botName se sumó a la sala.".take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeBotFromWaitingRoom(roomCode: String, botUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val cleanCode = roomCode.trim().uppercase()
        val path = "online_matches/$cleanCode"
        return try {
            val docRef = db.collection("online_matches").document(cleanCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("La sala $cleanCode no existe."))
            }
            val match = snap.toObject(
                FirestoreOnlineMatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Datos de sala inválidos."))

            if (match.hostUid != uid) {
                return Result.failure(IllegalStateException("Solo el anfitrión puede quitar bots."))
            }
            if (match.status != "WAITING") {
                return Result.failure(IllegalStateException("La sala ya está en curso."))
            }
            val botEntry = match.lobbyPlayers.firstOrNull { (it["userId"] as? String) == botUid }
                ?: return Result.success(Unit)
            val botName = (botEntry["username"] as? String).orEmpty().ifBlank { "Bot IA" }
            val updatedLobby = match.lobbyPlayers.filter { (it["userId"] as? String) != botUid }
            docRef.update(
                mapOf(
                    "lobbyPlayers" to updatedLobby,
                    "lastLogMessage" to "$botName salió de la sala.".take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startOnlineMatch(match: FirestoreOnlineMatch): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        if (match.hostUid != uid) {
            return Result.failure(IllegalStateException("Solo el anfitrión puede iniciar la partida."))
        }
        val theme = match.boardThemeEnum()
        val requiredMinPlayers = maxOf(2, theme.minPlayers)
        if (match.lobbyPlayers.size < requiredMinPlayers) {
            return Result.failure(
                IllegalStateException("El mapa ${theme.displayName} requiere al menos $requiredMinPlayers participantes (humanos + bots IA).")
            )
        }
        val path = "online_matches/${match.roomCode}"
        return try {
            val batch = db.batch()
            val matchRef = db.collection("online_matches").document(match.roomCode)
            val memberUids = match.memberUids
            val chanceOrder = BoardData.chanceCardsFor(theme).indices.shuffled().map { it.toLong() }
            val chestOrder = BoardData.communityChestCardsFor(theme).indices.shuffled().map { it.toLong() }

            batch.update(
                matchRef,
                mapOf(
                    "status" to "ACTIVE",
                    "turnPhase" to TurnPhase.WAITING_FOR_ROLL.name,
                    "currentPlayerIndex" to 0L,
                    "turnCount" to 1L,
                    "chanceDeckOrder" to chanceOrder,
                    "chestDeckOrder" to chestOrder,
                    "lastLogMessage" to "¡Partida online iniciada en ${theme.displayName} con ${match.lobbyPlayers.size} jugadores!".take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            match.lobbyPlayers.forEachIndexed { index, entry ->
                val playerUid = entry["userId"] as? String ?: memberUids.getOrNull(index) ?: return@forEachIndexed
                val isBot = (entry["bot"] as? Boolean) == true || playerUid.startsWith("bot_")
                val username = (entry["username"] as? String).orEmpty().ifBlank { "Jugador ${index + 1}" }.take(30)
                val tokenName = (entry["token"] as? String).orEmpty().ifBlank {
                    PlayerToken.entries[index % PlayerToken.entries.size].name
                }
                val colorHex = (entry["colorHex"] as? Number)?.toLong()
                    ?: PLAYER_COLOR_PALETTE.getOrElse(index % PLAYER_COLOR_PALETTE.size) { PLAYER_COLOR_PALETTE.first() }
                val playerRef = matchRef.collection("players").document(playerUid)
                batch.set(
                    playerRef,
                    mapOf(
                        "userId" to playerUid,
                        "username" to username,
                        "boardPosition" to 0L,
                        "balance" to match.startingCash,
                        "token" to tokenName,
                        "colorHex" to colorHex,
                        "seatOrder" to index.toLong(),
                        "bot" to isBot,
                        "jailed" to false,
                        "jailTurns" to 0L,
                        "jailFreeCards" to 0L,
                        "bankrupt" to false,
                        "lapsCompleted" to 0L,
                        "inactiveTurns" to 0L,
                        "expelled" to false,
                        "inventoryCards" to emptyList<String>(),
                        "hasTaxShield" to false,
                        "hasRentShield" to false,
                        "memberUids" to memberUids,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            BoardData.createBoard(theme)
                .filter { it.type in listOf(TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY) }
                .forEach { tile ->
                    val propRef = matchRef.collection("properties").document(tile.index.toString())
                    batch.set(
                        propRef,
                        mapOf(
                            "tileIndex" to tile.index.toLong(),
                            "houses" to 0L,
                            "mortgaged" to false,
                            "memberUids" to memberUids,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun syncGameState(matchId: String, previous: GameState, updated: GameState): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val path = "online_matches/$matchId"
        return try {
            val batch = db.batch()
            val matchRef = db.collection("online_matches").document(matchId)
            val isFinished = updated.turnPhase == TurnPhase.GAME_OVER
            val maxBoardIdx = (updated.boardSize - 1).coerceAtLeast(39)
            val trade = updated.pendingTrade

            val matchUpdate = mutableMapOf<String, Any>(
                "status" to if (isFinished) "FINISHED" else "ACTIVE",
                "currentPlayerIndex" to updated.currentPlayerIndex.toLong(),
                "turnPhase" to updated.turnPhase.name,
                "dice1" to updated.dice1.coerceIn(1, 6).toLong(),
                "dice2" to updated.dice2.coerceIn(1, 6).toLong(),
                "consecutiveDoubles" to updated.consecutiveDoubles.coerceIn(0, 3).toLong(),
                "rolledDoublesThisTurn" to updated.rolledDoublesThisTurn,
                "freeParkingPot" to updated.freeParkingPot.coerceAtLeast(0).toLong(),
                "debtAmount" to updated.debtAmount.coerceAtLeast(0).toLong(),
                "debtCreditorId" to (updated.debtCreditorId ?: FieldValue.delete()),
                "winnerId" to (updated.winnerId ?: FieldValue.delete()),
                "turnCount" to updated.turnCount.coerceAtLeast(1).toLong(),
                "chanceDeckOrder" to updated.chanceDeckOrder.map { it.toLong() },
                "chestDeckOrder" to updated.chestDeckOrder.map { it.toLong() },
                "lastLogMessage" to (updated.logs.firstOrNull()?.message ?: "").take(240),
                "pendingCardId" to (updated.pendingCard?.id ?: FieldValue.delete()),
                "auctionTileIndex" to (updated.auction?.tileIndex?.coerceIn(0, maxBoardIdx)?.toLong() ?: FieldValue.delete()),
                "auctionCurrentBid" to (updated.auction?.currentBid?.toLong() ?: FieldValue.delete()),
                "auctionHighestBidderId" to (updated.auction?.highestBidderId ?: FieldValue.delete()),
                "auctionActiveBidderIds" to (updated.auction?.activeBidderIds ?: FieldValue.delete()),
                "auctionTurnIndex" to (updated.auction?.currentTurnBidderIndex?.toLong() ?: FieldValue.delete()),
                "pendingTradeFromId" to (trade?.fromPlayerId ?: FieldValue.delete()),
                "pendingTradeToId" to (trade?.toPlayerId ?: FieldValue.delete()),
                "pendingTradeOfferedTiles" to (trade?.offeredTileIndices?.map { it.toLong() } ?: FieldValue.delete()),
                "pendingTradeRequestedTiles" to (trade?.requestedTileIndices?.map { it.toLong() } ?: FieldValue.delete()),
                "pendingTradeOfferedCash" to (trade?.offeredCash?.toLong() ?: FieldValue.delete()),
                "pendingTradeRequestedCash" to (trade?.requestedCash?.toLong() ?: FieldValue.delete()),
                "pendingTradeOfferedJailCards" to (trade?.offeredJailFreeCards?.toLong() ?: FieldValue.delete()),
                "pendingTradeRequestedJailCards" to (trade?.requestedJailFreeCards?.toLong() ?: FieldValue.delete()),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.update(matchRef, matchUpdate)

            val prevPlayersById = previous.players.associateBy { it.userId }
            updated.players.forEach { p ->
                val prevP = prevPlayersById[p.userId]
                if (prevP != p) {
                    val pRef = matchRef.collection("players").document(p.userId)
                    batch.update(
                        pRef,
                        mapOf(
                            "username" to p.username.take(30),
                            "boardPosition" to p.boardPosition.coerceIn(0, maxBoardIdx).toLong(),
                            "balance" to p.balance.toLong(),
                            "token" to p.token.name,
                            "jailed" to p.inJail,
                            "jailTurns" to p.jailTurns.coerceIn(0, 3).toLong(),
                            "jailFreeCards" to p.jailFreeCards.coerceIn(0, 4).toLong(),
                            "bankrupt" to p.isBankrupt,
                            "lapsCompleted" to p.lapsCompleted.coerceAtLeast(0).toLong(),
                            "inactiveTurns" to p.inactiveTurns.coerceIn(0, 2).toLong(),
                            "expelled" to p.isExpelled,
                            "inventoryCards" to p.syncedInventoryCards().take(16).map { it.name },
                            "hasTaxShield" to p.hasTaxShield,
                            "hasRentShield" to p.hasRentShield,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }

            val prevTilesByIndex = previous.tiles.associateBy { it.index }
            updated.tiles
                .filter { it.type in listOf(TileType.PROPERTY, TileType.RAILROAD, TileType.UTILITY) }
                .forEach { tile ->
                    val prevTile = prevTilesByIndex[tile.index]
                    if (prevTile != tile) {
                        val propRef = matchRef.collection("properties").document(tile.index.toString())
                        batch.update(
                            propRef,
                            mapOf(
                                "ownerId" to (tile.ownerId ?: FieldValue.delete()),
                                "houses" to tile.houses.coerceIn(0, 5).toLong(),
                                "mortgaged" to tile.isMortgaged,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$path (by $uid)")
            Result.failure(e)
        }
    }

    suspend fun kickPlayerFromWaitingRoom(roomCode: String, targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        if (targetUid == uid) {
            return Result.failure(IllegalArgumentException("El anfitrión no puede expulsarse a sí mismo."))
        }
        val cleanCode = roomCode.trim().uppercase()
        val path = "online_matches/$cleanCode"
        return try {
            val docRef = db.collection("online_matches").document(cleanCode)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("La sala $cleanCode no existe."))
            }
            val match = snap.toObject(
                FirestoreOnlineMatch::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ) ?: return Result.failure(IllegalStateException("Datos de sala inválidos."))

            if (match.hostUid != uid) {
                return Result.failure(IllegalStateException("Solo el anfitrión puede expulsar jugadores."))
            }
            if (match.status != "WAITING") {
                return Result.failure(IllegalStateException("La sala ya está en curso."))
            }
            if (targetUid !in match.memberUids) {
                return Result.success(Unit)
            }
            val targetName = (match.lobbyPlayers.firstOrNull { (it["userId"] as? String) == targetUid }
                ?.get("username") as? String)
                ?.takeIf { it.isNotBlank() }
                ?: "Jugador"
            val updatedMembers = match.memberUids.filter { it != targetUid }
            val updatedLobby = match.lobbyPlayers.filter { (it["userId"] as? String) != targetUid }
            docRef.update(
                mapOf(
                    "memberUids" to updatedMembers,
                    "lobbyPlayers" to updatedLobby,
                    "lastLogMessage" to "$targetName fue expulsado de la sala por el anfitrión.".take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteWaitingRoom(roomCode: String): Result<Unit> {
        val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("Debes iniciar sesión con Google."))
        val path = "online_matches/$roomCode"
        return try {
            val docRef = db.collection("online_matches").document(roomCode)
            val snap = docRef.get().await()
            if (snap.exists() && snap.getString("hostUid") == uid && snap.getString("status") == "WAITING") {
                docRef.delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return buildString(6) {
            repeat(6) { append(chars.random()) }
        }
    }
}
