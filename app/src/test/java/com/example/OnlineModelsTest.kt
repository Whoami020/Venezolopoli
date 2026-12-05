package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MatchStorage
import com.example.model.AchievementType
import com.example.model.Dice
import com.example.model.FirestoreAchievement
import com.example.model.FirestoreChatMessage
import com.example.model.FirestoreMatchPlayer
import com.example.model.FirestoreUserProfile
import com.example.model.GameSettings
import com.example.model.PlayerSetupConfig
import com.example.model.PlayerToken
import com.example.model.UiState
import com.example.viewmodel.GameViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineModelsTest {

    @Test
    fun `firestore user profile maps cleanly to UserProfileStats`() {
        val remote = FirestoreUserProfile(
            id = "uid_1",
            userId = "uid_1",
            playerName = "Lucia",
            favoriteToken = PlayerToken.ROCKET.name,
            gamesPlayed = 8L,
            gamesWon = 5L,
            totalPropertiesAccumulated = 42L,
            totalPlayTimeMillis = 960_000L,
            highestNetWorth = 3800L
        )
        val mapped = remote.toUserProfileStats()
        assertEquals("Lucia", mapped.playerName)
        assertEquals(PlayerToken.ROCKET, mapped.favoriteToken)
        assertEquals(8, mapped.gamesPlayed)
        assertEquals(5, mapped.gamesWon)
        assertEquals(42, mapped.totalPropertiesAccumulated)
        assertEquals(960_000L, mapped.totalPlayTimeMillis)
        assertEquals(3800, mapped.highestNetWorth)
    }

    @Test
    fun `firestore match player maps position, balance, and jail state`() {
        val remotePlayer = FirestoreMatchPlayer(
            id = "uid_2",
            userId = "uid_2",
            username = "Carlos",
            boardPosition = 24L,
            balance = 1950L,
            token = PlayerToken.CROWN.name,
            colorHex = 0xFF1976D2L,
            seatOrder = 1L,
            jailed = true,
            jailTurns = 2L,
            jailFreeCards = 1L,
            bankrupt = false
        )
        val player = remotePlayer.toPlayer()
        assertEquals("uid_2", player.userId)
        assertEquals("Carlos", player.username)
        assertEquals(24, player.boardPosition)
        assertEquals(1950, player.balance)
        assertEquals(PlayerToken.CROWN, player.token)
        assertTrue(player.inJail)
        assertEquals(2, player.jailTurns)
        assertEquals(1, player.jailFreeCards)
        assertFalse(player.isBankrupt)
        assertFalse(player.isBot)
    }

    @Test
    fun `firestore chat message resolves valid and fallback token`() {
        val valid = FirestoreChatMessage(
            id = "m1",
            senderUid = "u1",
            senderName = "Ana",
            senderToken = PlayerToken.SHIP.name,
            text = "¡Buena jugada!"
        )
        assertEquals(PlayerToken.SHIP, valid.tokenEnum())

        val invalid = FirestoreChatMessage(
            id = "m2",
            senderUid = "u2",
            senderName = "Luis",
            senderToken = "UNKNOWN",
            text = "Hola"
        )
        assertEquals(PlayerToken.HAT, invalid.tokenEnum())
    }

    @Test
    fun `local match without online repository allows non-bot human turn`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(MatchStorage(context))
        vm.startNewMatch(
            configs = listOf(
                PlayerSetupConfig("Jugador 1", isBot = false, PlayerToken.HAT, 0xFFD32F2FL),
                PlayerSetupConfig("Sofía (IA)", isBot = true, PlayerToken.CAR, 0xFF1976D2L)
            ),
            settings = GameSettings(startingCash = 1500)
        )
        assertFalse(vm.isOnlineMatch)
        assertTrue(vm.isLocalPlayerTurn())
        vm.setChatOpen(true)
        assertEquals(0, vm.unreadChatCount.value)
    }

    @Test
    fun `firestore achievement resolves valid and unknown keys safely`() {
        val valid = FirestoreAchievement(
            id = "FIRST_PROPERTY",
            userId = "u1",
            achievementKey = "FIRST_PROPERTY",
            title = "Primera Propiedad Comprada",
            unlocked = true
        )
        assertEquals(AchievementType.FIRST_PROPERTY, valid.achievementTypeOrNull())

        val fallback = FirestoreAchievement(id = "MAX_CASH_VICTORY", achievementKey = "")
        assertEquals(AchievementType.MAX_CASH_VICTORY, fallback.achievementTypeOrNull())
    }

    @Test
    fun `game viewmodel unlocks first property and max cash victory milestones`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val vm = GameViewModel(MatchStorage(context))
        vm.startNewMatch(
            configs = listOf(
                PlayerSetupConfig("Jugador 1", isBot = false, PlayerToken.HAT, 0xFFD32F2FL),
                PlayerSetupConfig("Sofía (IA)", isBot = true, PlayerToken.CAR, 0xFF1976D2L)
            ),
            settings = GameSettings(startingCash = 1500)
        )
        vm.setTurnTimerEnabled(false)

        // Move to tile 1 (Ronda de Valencia) and purchase first property
        vm.updatePlayerPosition("p_1", Dice(firstDie = 1, secondDie = 0))
        assertTrue(vm.purchaseCurrentProperty("p_1"))

        // Acquire cash via trade so balance exceeds $2,500 (1440 + 1600 = 3040)
        assertTrue(
            vm.proposePlayerTrade(
                fromPlayerId = "p_2",
                toPlayerId = "p_1",
                offeredCash = 1400,
                requestedTileIndices = emptyList()
            )
        )
        assertTrue(vm.acceptPendingTrade())
        // Pass GO once (+$200) -> 3040 cash
        vm.updatePlayerPosition("p_1", Dice(firstDie = 20, secondDie = 0))
        vm.updatePlayerPosition("p_1", Dice(firstDie = 20, secondDie = 0))

        // Eliminate opponent so primary player wins with >= 3000 cash
        assertTrue(vm.eliminateBankruptPlayer("p_2"))

        val state = vm.achievementsState.value
        assertTrue(state is UiState.Success)
        val items = (state as UiState.Success).data.associateBy { it.type }
        assertTrue(items.getValue(AchievementType.FIRST_PROPERTY).unlocked)
        assertTrue(items.getValue(AchievementType.FIRST_WIN).unlocked)
        assertTrue(items.getValue(AchievementType.MAX_CASH_VICTORY).unlocked)
        assertTrue(items.getValue(AchievementType.WEALTH_MAGNATE).unlocked)
    }

    @Test
    fun `firestore online match maps board theme, limit mode, laps, and pending trade`() {
        val remoteMatch = com.example.model.FirestoreOnlineMatch(
            roomCode = "ROOM80",
            boardTheme = com.example.model.BoardTheme.VENEZUELA_80.name,
            limitMode = com.example.model.GameLimitMode.HIGH.name,
            pendingTradeFromId = "u1",
            pendingTradeToId = "u2",
            pendingTradeOfferedTiles = listOf(79L),
            pendingTradeRequestedTiles = listOf(12L),
            pendingTradeOfferedCash = 300L,
            pendingTradeRequestedCash = 0L,
            pendingTradeOfferedJailCards = 1L,
            pendingTradeRequestedJailCards = 0L
        )
        assertEquals(com.example.model.BoardTheme.VENEZUELA_80, remoteMatch.boardThemeEnum())
        assertEquals(com.example.model.GameLimitMode.HIGH, remoteMatch.limitModeEnum())
        val trade = remoteMatch.toPendingTradeOrNull()
        assertEquals("u1", trade?.fromPlayerId)
        assertEquals("u2", trade?.toPlayerId)
        assertEquals(listOf(79), trade?.offeredTileIndices)
        assertEquals(listOf(12), trade?.requestedTileIndices)
        assertEquals(300, trade?.offeredCash)
        assertEquals(1, trade?.offeredJailFreeCards)

        val remotePlayer = FirestoreMatchPlayer(
            userId = "u1",
            username = "AnacoPro",
            boardPosition = 149L,
            lapsCompleted = 7L,
            balance = 5200L
        )
        val mapped = remotePlayer.toPlayer(boardSize = 150)
        assertEquals(149, mapped.boardPosition)
        assertEquals(7, mapped.lapsCompleted)
    }

    @Test
    fun `map stats, leaderboard entry, custom rules, and online bot player map accurately`() {
        val remoteProfile = FirestoreUserProfile(
            id = "u_rank",
            userId = "u_rank",
            playerName = "Camila",
            favoriteToken = PlayerToken.STAR.name,
            gamesPlayed = 5L,
            gamesWon = 3L,
            highestNetWorth = 6400L,
            mapStats = mapOf(
                com.example.model.BoardTheme.CARIBE_60.name to mapOf(
                    "gamesPlayed" to 3L,
                    "gamesWon" to 2L,
                    "highestNetWorth" to 6400L
                )
            )
        )
        val localStats = remoteProfile.toUserProfileStats()
        val caribeStats = localStats.mapStats[com.example.model.BoardTheme.CARIBE_60.name]
        assertEquals(3, caribeStats?.gamesPlayed)
        assertEquals(2, caribeStats?.gamesWon)
        assertEquals(67, caribeStats?.winRatePercent)
        assertEquals(6400, caribeStats?.highestNetWorth)

        val leaderboardEntry = com.example.model.FirestoreLeaderboardEntry(
            id = "u_rank",
            userId = "u_rank",
            playerName = "Camila",
            favoriteToken = PlayerToken.STAR.name,
            gamesPlayed = 5L,
            gamesWon = 3L,
            highestNetWorth = 6400L
        ).toLeaderboardEntry()
        assertEquals(60, leaderboardEntry.winRatePercent)
        assertEquals(PlayerToken.STAR, leaderboardEntry.favoriteToken)

        val customMatch = com.example.model.FirestoreOnlineMatch(
            roomCode = "CUST01",
            limitMode = com.example.model.GameLimitMode.FAST.name,
            turnTimerSeconds = 45L,
            goSalaryBase = 300L,
            lapInflationEnabled = true
        )
        assertTrue(customMatch.isLapInflationActive())
        assertEquals(45L, customMatch.turnTimerSeconds)
        assertEquals(300L, customMatch.goSalaryBase)

        val botPlayer = FirestoreMatchPlayer(
            userId = "bot_1",
            username = "Sofía (IA)",
            bot = true
        ).toPlayer()
        assertTrue(botPlayer.isBot)
    }
}


