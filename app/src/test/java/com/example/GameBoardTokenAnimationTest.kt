package com.example

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.example.data.BoardData
import com.example.model.GameSettings
import com.example.model.Player
import com.example.model.PlayerSetupConfig
import com.example.model.PlayerToken
import com.example.model.UserProfileStats
import com.example.ui.components.GameBoardGrid
import com.example.ui.components.tileCenterNormalized
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MonopolioTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GameBoardTokenAnimationTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tileCenterNormalized maps all 40 tiles clockwise around board perimeter`() {
        val go = tileCenterNormalized(0)
        val jail = tileCenterNormalized(10)
        val freeParking = tileCenterNormalized(20)
        val goToJail = tileCenterNormalized(30)

        // Bottom-right (0), Bottom-left (10), Top-left (20), Top-right (30)
        assertTrue(go.x > 0.85f && go.y > 0.85f)
        assertTrue(jail.x < 0.15f && jail.y > 0.85f)
        assertTrue(freeParking.x < 0.15f && freeParking.y < 0.15f)
        assertTrue(goToJail.x > 0.85f && goToJail.y < 0.15f)

        // Bottom row progresses strictly right-to-left (0 -> 10)
        for (i in 0 until 10) {
            val curr = tileCenterNormalized(i)
            val next = tileCenterNormalized(i + 1)
            assertTrue("Tile $i -> ${i + 1} should move left", next.x < curr.x)
            assertEquals(curr.y, next.y, 0.001f)
        }

        // Left column progresses strictly bottom-to-top (10 -> 20)
        for (i in 10 until 20) {
            val curr = tileCenterNormalized(i)
            val next = tileCenterNormalized(i + 1)
            assertTrue("Tile $i -> ${i + 1} should move up", next.y < curr.y)
            assertEquals(curr.x, next.x, 0.001f)
        }

        // Top row progresses strictly left-to-right (20 -> 30)
        for (i in 20 until 30) {
            val curr = tileCenterNormalized(i)
            val next = tileCenterNormalized(i + 1)
            assertTrue("Tile $i -> ${i + 1} should move right", next.x > curr.x)
            assertEquals(curr.y, next.y, 0.001f)
        }

        // Right column progresses strictly top-to-bottom (30 -> 39)
        for (i in 30 until 39) {
            val curr = tileCenterNormalized(i)
            val next = tileCenterNormalized(i + 1)
            assertTrue("Tile $i -> ${i + 1} should move down", next.y > curr.y)
            assertEquals(curr.x, next.x, 0.001f)
        }
    }

    @Test
    fun `player token animates smoothly through intermediate positions instead of instant jump`() {
        composeRule.mainClock.autoAdvance = false
        var playerPos by mutableIntStateOf(0)
        val tiles = BoardData.createInitialBoard()

        composeRule.setContent {
            MonopolioTheme {
                GameBoardGrid(
                    tiles = tiles,
                    players = listOf(
                        Player(
                            userId = "p_1",
                            username = "Ana",
                            boardPosition = playerPos,
                            token = PlayerToken.HAT,
                            colorHex = 0xFFD32F2F
                        )
                    ),
                    modifier = Modifier.size(360.dp)
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        val tile0Bounds = composeRule.onNodeWithTag("board_tile_0").getUnclippedBoundsInRoot()
        val tile5Bounds = composeRule.onNodeWithTag("board_tile_5").getUnclippedBoundsInRoot()
        val startTokenBounds = composeRule.onNodeWithTag("player_token_p_1").getUnclippedBoundsInRoot()
        val startCenterX = (startTokenBounds.left + startTokenBounds.right) / 2f
        val tile0CenterX = (tile0Bounds.left + tile0Bounds.right) / 2f
        val tile5CenterX = (tile5Bounds.left + tile5Bounds.right) / 2f

        // Starts centered on tile 0
        assertEquals(tile0CenterX.value, startCenterX.value, 6f)

        // Move player from tile 0 to tile 5 and step animation (~260ms of ~560ms total)
        composeRule.runOnUiThread { playerPos = 5 }
        composeRule.mainClock.advanceTimeByFrame()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        repeat(16) {
            composeRule.mainClock.advanceTimeByFrame()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        }

        val midTokenBounds = composeRule.onNodeWithTag("player_token_p_1").getUnclippedBoundsInRoot()
        val midCenterX = (midTokenBounds.left + midTokenBounds.right) / 2f

        // Mid-animation X must be strictly between tile 0 and tile 5 (not an instant jump)
        assertTrue(
            "Expected midCenterX ($midCenterX) to be between tile5CenterX ($tile5CenterX) and tile0CenterX ($tile0CenterX)",
            midCenterX.value > tile5CenterX.value + 4f && midCenterX.value < tile0CenterX.value - 4f
        )

        // Finish full animation and verify token settles on tile 5
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        val endTokenBounds = composeRule.onNodeWithTag("player_token_p_1").getUnclippedBoundsInRoot()
        val endCenterX = (endTokenBounds.left + endTokenBounds.right) / 2f
        assertEquals(tile5CenterX.value, endCenterX.value, 6f)
    }

    @Test
    fun `home screen enforces unique avatar picker per player and board displays chosen avatar icon`() {
        var startedConfigs: List<PlayerSetupConfig> = emptyList()

        composeRule.setContent {
            MonopolioTheme {
                HomeScreen(
                    hasSavedMatch = false,
                    userProfile = UserProfileStats(playerName = "Diego", favoriteToken = PlayerToken.HAT),
                    onResumeMatch = {},
                    onStartMatch = { configs, _ -> startedConfigs = configs },
                    onOpenRules = {}
                )
            }
        }

        // Open avatar picker for Player 1 (index 0)
        composeRule.onNodeWithTag("player_token_0").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Tokens already held by Player 2 (CAR) and Player 3 (DOG) must be disabled
        composeRule.onNodeWithTag("avatar_option_CAR").assertIsNotEnabled()
        composeRule.onNodeWithTag("avatar_option_DOG").assertIsNotEnabled()
        composeRule.onNodeWithTag("avatar_option_DIAMOND").assertIsEnabled()

        // Select DIAMOND for Player 1 and start match
        composeRule.onNodeWithTag("avatar_option_DIAMOND").performClick()
        composeRule.onNodeWithTag("start_game_button").performScrollTo().performClick()

        assertEquals(3, startedConfigs.size)
        assertEquals(PlayerToken.DIAMOND, startedConfigs[0].token)
        assertEquals(3, startedConfigs.map { it.token }.toSet().size)
    }

    @Test
    fun `board token renders chosen unique avatar icon`() {
        composeRule.setContent {
            MonopolioTheme {
                GameBoardGrid(
                    tiles = BoardData.createInitialBoard(),
                    players = listOf(
                        Player(
                            userId = "p_1",
                            username = "Diego",
                            boardPosition = 0,
                            token = PlayerToken.DIAMOND,
                            colorHex = 0xFFD32F2F
                        )
                    ),
                    modifier = Modifier.size(360.dp)
                )
            }
        }
        composeRule.onNodeWithTag("player_token_p_1").assertExists()
        composeRule.onNodeWithContentDescription("Diego (Diamante) en casilla 0").assertExists()
    }

    @Test
    fun `property tiles display dynamic house and hotel icon badges over board grid`() {
        var tilesState by mutableStateOf(BoardData.createInitialBoard())

        composeRule.setContent {
            MonopolioTheme {
                GameBoardGrid(
                    tiles = tilesState,
                    modifier = Modifier.size(360.dp)
                )
            }
        }

        // Unbuilt properties have no badge
        composeRule.onNodeWithTag("property_badge_1").assertDoesNotExist()
        composeRule.onNodeWithTag("property_badge_3").assertDoesNotExist()

        // Build 3 houses on tile 1 (Ronda de Valencia) and 1 house on tile 3
        composeRule.runOnUiThread {
            tilesState = tilesState.map { tile ->
                when (tile.index) {
                    1 -> tile.copy(ownerId = "p_1", houses = 3)
                    3 -> tile.copy(ownerId = "p_1", houses = 1)
                    else -> tile
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("property_badge_1").assertExists()
        composeRule.onNodeWithContentDescription("3 casas en Tucupita").assertExists()
        composeRule.onNodeWithTag("property_badge_3").assertExists()
        composeRule.onNodeWithContentDescription("1 casa en San Fernando de Apure").assertExists()

        // Upgrade tile 1 to a hotel (houses = 5) and sell tile 3 back to 0
        composeRule.runOnUiThread {
            tilesState = tilesState.map { tile ->
                when (tile.index) {
                    1 -> tile.copy(houses = 5)
                    3 -> tile.copy(houses = 0)
                    else -> tile
                }
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("property_badge_1").assertExists()
        composeRule.onNodeWithContentDescription("1 hotel en Tucupita").assertExists()
        composeRule.onNodeWithTag("property_badge_3").assertDoesNotExist()
    }

    @Test
    fun `token animation reports moving state and defers game screen buy dialog until landing`() {
        composeRule.mainClock.autoAdvance = false
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewModel = com.example.viewmodel.GameViewModel(com.example.data.MatchStorage(context))
        viewModel.startNewMatch(
            configs = listOf(
                PlayerSetupConfig("Ana", isBot = false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", isBot = false, PlayerToken.CAR, 0xFF1976D2)
            ),
            settings = GameSettings(startingCash = 1500)
        )
        viewModel.setTurnTimerEnabled(false)

        composeRule.setContent {
            MonopolioTheme {
                com.example.ui.screens.GameScreen(
                    viewModel = viewModel,
                    onExitToHome = {}
                )
            }
        }
        composeRule.mainClock.advanceTimeByFrame()

        // Move player to tile 1 (Ronda de Valencia) and trigger AWAITING_BUY_DECISION via dice update
        composeRule.runOnUiThread {
            viewModel.updatePlayerPosition("p_1", com.example.model.Dice(firstDie = 3, secondDie = 3))
        }
        composeRule.mainClock.advanceTimeByFrame()
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

        // Step a few frames mid-movement: token_moving_banner should be visible
        repeat(6) {
            composeRule.mainClock.advanceTimeByFrame()
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        }
        composeRule.onNodeWithTag("token_moving_banner").assertExists()
        composeRule.onNodeWithTag("buy_property_button").assertDoesNotExist()

        // Finish full animation -> moving banner clears
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("token_moving_banner").assertDoesNotExist()
    }

    @Test
    fun `achievements side panel opens from game screen and displays milestones`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val viewModel = com.example.viewmodel.GameViewModel(com.example.data.MatchStorage(context))
        viewModel.startNewMatch(
            configs = listOf(
                PlayerSetupConfig("Ana", isBot = false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", isBot = false, PlayerToken.CAR, 0xFF1976D2)
            ),
            settings = GameSettings(startingCash = 1500)
        )
        viewModel.setTurnTimerEnabled(false)
        viewModel.updatePlayerPosition("p_1", com.example.model.Dice(firstDie = 1, secondDie = 0))
        viewModel.purchaseCurrentProperty("p_1")

        composeRule.setContent {
            MonopolioTheme {
                com.example.ui.screens.GameScreen(
                    viewModel = viewModel,
                    onExitToHome = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("open_achievements_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("achievements_side_panel").assertExists()
        composeRule.onNodeWithTag("achievement_card_FIRST_PROPERTY").assertExists()
        composeRule.onNodeWithTag("achievements_list")
            .performScrollToNode(hasTestTag("achievement_card_MAX_CASH_VICTORY"))
        composeRule.onNodeWithTag("achievement_card_MAX_CASH_VICTORY").assertExists()
    }

    @Test
    fun `insufficient arepas dialog offers skip auction button to continue turn peacefully`() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val storage = com.example.data.MatchStorage(context)
        val base = com.example.engine.MonopolyEngine.createNewMatch(
            playerConfigs = listOf(
                PlayerSetupConfig("Ana", isBot = false, PlayerToken.HAT, 0xFFD32F2F),
                PlayerSetupConfig("Luis", isBot = false, PlayerToken.CAR, 0xFF1976D2)
            ),
            settings = GameSettings(startingCash = 50)
        )
        val awaitingBuy = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(boardPosition = 1, balance = 50) else p
            },
            turnPhase = com.example.model.TurnPhase.AWAITING_BUY_DECISION
        )
        storage.saveMatch(awaitingBuy)

        val viewModel = com.example.viewmodel.GameViewModel(storage)
        assertTrue(viewModel.resumeSavedMatch())
        viewModel.setTurnTimerEnabled(false)

        composeRule.setContent {
            MonopolioTheme {
                com.example.ui.screens.GameScreen(
                    viewModel = viewModel,
                    onExitToHome = {}
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("buy_property_button").assertIsNotEnabled()
        composeRule.onNodeWithTag("skip_auction_button").assertExists().assertIsEnabled()
        composeRule.onNodeWithTag("skip_auction_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("skip_auction_button").assertDoesNotExist()
        composeRule.onNodeWithTag("end_turn_button").assertExists().assertIsEnabled()
        assertEquals(com.example.model.TurnPhase.TURN_END, viewModel.gameState.value.turnPhase)
    }
}
