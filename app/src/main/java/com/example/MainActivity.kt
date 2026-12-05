package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.data.MatchStorage
import com.example.data.OnlineMatchRepository
import com.example.data.authStateFlow
import com.example.data.signOutFromFirebase
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnlineLobbyScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.theme.MonopolioTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private const val ROUTE_HOME = "home"
private const val ROUTE_GAME = "game"
private const val ROUTE_RULES = "rules"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_ONLINE_LOBBY = "online_lobby"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MonopolioTheme {
                val currentUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsState(initial = Firebase.auth.currentUser)

                if (currentUser == null) {
                    AuthScreen()
                } else {
                    val uid = currentUser!!.uid
                    key(uid) {
                        val context = LocalContext.current
                        val scope = rememberCoroutineScope()
                        val credentialManager = remember(context) { CredentialManager.create(context) }
                        val navController = rememberNavController()

                        val gameViewModel: GameViewModel = viewModel(
                            key = "game_vm_$uid",
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    GameViewModel(
                                        storage = MatchStorage(app),
                                        onlineRepository = OnlineMatchRepository(app),
                                        currentUserId = uid
                                    )
                                }
                            }
                        )
                        val hasSavedMatch by gameViewModel.hasSavedMatch.collectAsState()
                        val userProfile by gameViewModel.userProfile.collectAsState()
                        val userMatchesState by gameViewModel.userMatchesState.collectAsState()
                        val activeOnlineMatch by gameViewModel.activeOnlineMatch.collectAsState()
                        val isOnlineBusy by gameViewModel.isOnlineActionBusy.collectAsState()
                        val onlineError by gameViewModel.onlineError.collectAsState()
                        val chatMessages by gameViewModel.chatMessages.collectAsState()
                        val unreadChatCount by gameViewModel.unreadChatCount.collectAsState()
                        val isSendingChat by gameViewModel.isSendingChat.collectAsState()
                        val achievementsState by gameViewModel.achievementsState.collectAsState()
                        val hasUnseenAchievements by gameViewModel.hasUnseenAchievements.collectAsState()
                        val kickedNotice by gameViewModel.kickedNotice.collectAsState()
                        val leaderboardState by gameViewModel.leaderboardState.collectAsState()

                        NavHost(navController = navController, startDestination = ROUTE_HOME) {
                            composable(ROUTE_HOME) {
                                HomeScreen(
                                    hasSavedMatch = hasSavedMatch,
                                    userProfile = userProfile,
                                    onResumeMatch = {
                                        if (gameViewModel.resumeSavedMatch()) {
                                            navController.navigate(ROUTE_GAME)
                                        }
                                    },
                                    onStartMatch = { configs, settings ->
                                        gameViewModel.startNewMatch(configs, settings)
                                        navController.navigate(ROUTE_GAME)
                                    },
                                    onOpenRules = {
                                        navController.navigate(ROUTE_RULES)
                                    },
                                    onOpenProfile = {
                                        navController.navigate(ROUTE_PROFILE)
                                    },
                                    onOpenOnlineLobby = {
                                        navController.navigate(ROUTE_ONLINE_LOBBY)
                                    },
                                    onSignOut = {
                                        signOutFromFirebase(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeAuthSignOut = {
                                                gameViewModel.stopAllListenersForSignOut()
                                            }
                                        )
                                    },
                                    achievementsState = achievementsState,
                                    hasUnseenAchievements = hasUnseenAchievements,
                                    onMarkAchievementsSeen = gameViewModel::markAchievementsSeen
                                )
                            }
                            composable(ROUTE_ONLINE_LOBBY) {
                                OnlineLobbyScreen(
                                    currentUserId = uid,
                                    userProfile = userProfile,
                                    userMatchesState = userMatchesState,
                                    activeMatch = activeOnlineMatch,
                                    isBusy = isOnlineBusy,
                                    onlineError = onlineError,
                                    onClearError = gameViewModel::clearOnlineError,
                                    onCreateRoom = { cash, maxP, freePot, token, boardTheme, limitMode, colorHex, turnTimerSec, goSalary, lapInflation ->
                                        gameViewModel.createOnlineRoom(
                                            startingCash = cash,
                                            maxPlayers = maxP,
                                            freeParkingPotEnabled = freePot,
                                            token = token,
                                            boardTheme = boardTheme,
                                            limitMode = limitMode,
                                            colorHex = colorHex,
                                            turnTimerSeconds = turnTimerSec,
                                            goSalaryBase = goSalary,
                                            lapInflationEnabled = lapInflation
                                        )
                                    },
                                    onJoinRoom = { code, token, colorHex ->
                                        gameViewModel.joinOnlineRoom(
                                            rawRoomCode = code,
                                            token = token,
                                            colorHex = colorHex
                                        )
                                    },
                                    onOpenRoom = { roomCode ->
                                        gameViewModel.attachOnlineMatch(roomCode)
                                    },
                                    onStartMatch = gameViewModel::startActiveOnlineMatch,
                                    onLeaveWaitingRoom = gameViewModel::leaveOnlineMatch,
                                    onNavigateToActiveMatch = {
                                        navController.navigate(ROUTE_GAME) {
                                            launchSingleTop = true
                                        }
                                    },
                                    onBack = { navController.popBackStack() },
                                    chatMessages = chatMessages,
                                    unreadChatCount = unreadChatCount,
                                    isSendingChat = isSendingChat,
                                    onSetChatOpen = gameViewModel::setChatOpen,
                                    onSendChatMessage = gameViewModel::sendChatMessage,
                                    kickedNotice = kickedNotice,
                                    onDismissKickedNotice = gameViewModel::dismissKickedNotice,
                                    onKickPlayer = gameViewModel::kickLobbyPlayer,
                                    onAddBot = gameViewModel::addOnlineBot,
                                    onRemoveBot = gameViewModel::removeOnlineBot
                                )
                            }
                            composable(ROUTE_GAME) {
                                GameScreen(
                                    viewModel = gameViewModel,
                                    onExitToHome = {
                                        navController.popBackStack(ROUTE_HOME, inclusive = false)
                                    }
                                )
                            }
                            composable(ROUTE_RULES) {
                                RulesScreen(onBack = { navController.popBackStack() })
                            }
                            composable(ROUTE_PROFILE) {
                                ProfileScreen(
                                    profile = userProfile,
                                    leaderboardState = leaderboardState,
                                    currentUserId = uid,
                                    onUpdateProfile = gameViewModel::updateUserProfile,
                                    onResetStats = gameViewModel::resetUserProfileStats,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
