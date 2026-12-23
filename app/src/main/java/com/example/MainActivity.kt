package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.GameRoom
import com.example.data.LudoRepository
import com.example.data.SettingsStore
import com.example.data.UiState
import com.example.game.GameMode
import com.example.game.GameRules
import com.example.game.OfflineGameController
import com.example.game.SoundManager
import com.example.ui.LudoCloudViewModel
import com.example.ui.components.RoyalGradientBackdrop
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthWelcomeScreen
import com.example.ui.screens.GameBoardScreen
import com.example.ui.screens.HomeLobbyScreen
import com.example.ui.screens.OnlineMultiplayerScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RanksAndHistoryScreen
import com.example.ui.theme.CrownGold
import com.example.ui.theme.LudoCrownTheme
import com.example.ui.theme.RoyalIndigo
import com.example.ui.theme.RoyalIndigoElevated
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LudoCrownTheme {
                LudoCrownApp()
            }
        }
    }
}

private enum class ActiveOverlay {
    NONE, OFFLINE_GAME, ONLINE_GAME, ADMIN_CONSOLE
}

@Composable
private fun LudoCrownApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember(context) { SettingsStore(context) }
    val localPrefs by settingsStore.prefsFlow.collectAsStateWithLifecycle(
        initialValue = com.example.data.LocalPrefs()
    )
    val soundManager = remember(context) { SoundManager(context) }

    LaunchedEffect(localPrefs.soundEnabled, localPrefs.musicEnabled, localPrefs.hapticsEnabled) {
        soundManager.soundEnabled = localPrefs.soundEnabled
        soundManager.musicEnabled = localPrefs.musicEnabled
        soundManager.hapticsEnabled = localPrefs.hapticsEnabled
    }
    DisposableEffect(Unit) {
        onDispose { soundManager.release() }
    }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Allow users to enjoy Offline Mode without sign-in; ZERO Firestore queries run when signed out!
    var guestOfflineActive by remember { mutableStateOf(false) }
    var activeOverlay by remember { mutableStateOf(ActiveOverlay.NONE) }
    var rules by remember { mutableStateOf(GameRules()) }
    var currentTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = { guestOfflineActive = false },
            onUnauthenticated = { /* stay on AuthWelcomeScreen or offline guest */ }
        )
    }

    val user = currentUser
    if (user == null) {
        if (!guestOfflineActive) {
            AuthWelcomeScreen(
                onAuthSuccess = { guestOfflineActive = false },
                onPlayOffline = {
                    guestOfflineActive = true
                    currentTab = 0
                    activeOverlay = ActiveOverlay.NONE
                }
            )
        } else {
            val offlineController = remember(soundManager) {
                OfflineGameController(
                    scope = scope,
                    soundManager = soundManager,
                    onMatchFinished = { _, won, _, captures, _, coinsDelta, _ ->
                        scope.launch { settingsStore.recordOfflineMatch(won, captures, coinsDelta) }
                    }
                )
            }
            DisposableEffect(offlineController) { onDispose { offlineController.cancel() } }
            val offlineState by offlineController.state.collectAsStateWithLifecycle()
            val offlineRolling by offlineController.isDiceRolling.collectAsStateWithLifecycle()

            if (activeOverlay == ActiveOverlay.OFFLINE_GAME) {
                GameBoardScreen(
                    gameState = offlineState,
                    isDiceRolling = offlineRolling,
                    soundEnabled = localPrefs.soundEnabled,
                    onToggleSound = { scope.launch { settingsStore.setSound(!localPrefs.soundEnabled) } },
                    onRollDice = { offlineController.rollDice() },
                    onSelectMove = { offlineController.selectMove(it) },
                    onPlayAgain = { offlineController.startNewGame(offlineState.mode, localPrefs.localName, rules) },
                    onExit = {
                        offlineController.cancel()
                        activeOverlay = ActiveOverlay.NONE
                    }
                )
            } else {
                GuestOfflineScaffold(
                    currentTab = currentTab,
                    onTabSelected = { currentTab = it },
                    localPrefs = localPrefs,
                    rules = rules,
                    onRulesChange = { rules = it },
                    onStartOffline = { mode ->
                        offlineController.startNewGame(mode, localPrefs.localName, rules)
                        activeOverlay = ActiveOverlay.OFFLINE_GAME
                    },
                    onRequestSignIn = {
                        guestOfflineActive = false
                        activeOverlay = ActiveOverlay.NONE
                    },
                    settingsStore = settingsStore
                )
            }
        }
    } else {
        // Authenticated session strictly keyed by UID
        key(user.uid) {
            val cloudVm: LudoCloudViewModel = viewModel(
                key = user.uid,
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                        LudoCloudViewModel(
                            repository = LudoRepository(db),
                            currentUserId = user.uid,
                            initialDisplayName = user.displayName ?: localPrefs.localName
                        )
                    }
                }
            )
            AuthenticatedAppContent(
                cloudVm = cloudVm,
                localPrefs = localPrefs,
                settingsStore = settingsStore,
                soundManager = soundManager,
                credentialManager = credentialManager,
                rules = rules,
                onRulesChange = { rules = it },
                currentTab = currentTab,
                onTabSelected = { currentTab = it },
                activeOverlay = activeOverlay,
                onOverlayChange = { activeOverlay = it }
            )
        }
    }
}

@Composable
private fun GuestOfflineScaffold(
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    localPrefs: com.example.data.LocalPrefs,
    rules: GameRules,
    onRulesChange: (GameRules) -> Unit,
    onStartOffline: (GameMode) -> Unit,
    onRequestSignIn: () -> Unit,
    settingsStore: SettingsStore
) {
    val scope = rememberCoroutineScope()
    RoyalGradientBackdrop {
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = {
                NavigationBar(containerColor = RoyalIndigo) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { onTabSelected(0) },
                        icon = { Icon(if (currentTab == 0) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = "Home") },
                        label = { Text("Play") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated)
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { onTabSelected(1) },
                        icon = { Icon(if (currentTab == 1) Icons.Rounded.Person else Icons.Outlined.Person, contentDescription = "Profile") },
                        label = { Text("Profile") },
                        colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated)
                    )
                }
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                if (currentTab == 0) {
                    HomeLobbyScreen(
                        displayName = localPrefs.localName,
                        avatarIndex = localPrefs.avatarIndex,
                        coins = localPrefs.localCoins.toLong(),
                        isSignedIn = false,
                        rules = rules,
                        onRulesChange = onRulesChange,
                        onStartOffline = onStartOffline,
                        onOpenOnlineTab = onRequestSignIn,
                        onClaimDailyReward = onRequestSignIn,
                        onOpenProfileTab = { onTabSelected(1) },
                        onRequestSignIn = onRequestSignIn
                    )
                } else {
                    ProfileSettingsScreen(
                        displayName = localPrefs.localName,
                        avatarIndex = localPrefs.avatarIndex,
                        coins = localPrefs.localCoins.toLong(),
                        wins = localPrefs.localWins.toLong(),
                        matchesPlayed = localPrefs.localMatches.toLong(),
                        captures = localPrefs.localCaptures.toLong(),
                        soundEnabled = localPrefs.soundEnabled,
                        musicEnabled = localPrefs.musicEnabled,
                        hapticsEnabled = localPrefs.hapticsEnabled,
                        isAdmin = false,
                        isSignedIn = false,
                        onSaveProfile = { n, a -> scope.launch { settingsStore.setProfile(n, a) } },
                        onToggleSound = { scope.launch { settingsStore.setSound(it) } },
                        onToggleMusic = { scope.launch { settingsStore.setMusic(it) } },
                        onToggleHaptics = { scope.launch { settingsStore.setHaptics(it) } },
                        onOpenAdminConsole = {},
                        onSignOut = onRequestSignIn
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppContent(
    cloudVm: LudoCloudViewModel,
    localPrefs: com.example.data.LocalPrefs,
    settingsStore: SettingsStore,
    soundManager: SoundManager,
    credentialManager: CredentialManager,
    rules: GameRules,
    onRulesChange: (GameRules) -> Unit,
    currentTab: Int,
    onTabSelected: (Int) -> Unit,
    activeOverlay: ActiveOverlay,
    onOverlayChange: (ActiveOverlay) -> Unit
) {
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by cloudVm.profileState.collectAsStateWithLifecycle()
    val leaderboardState by cloudVm.leaderboardState.collectAsStateWithLifecycle()
    val historyState by cloudVm.historyState.collectAsStateWithLifecycle()
    val publicRoomsState by cloudVm.publicRoomsState.collectAsStateWithLifecycle()
    val myRoomsState by cloudVm.myRoomsState.collectAsStateWithLifecycle()
    val activeRoomState by cloudVm.activeRoomState.collectAsStateWithLifecycle()
    val adminRoomsState by cloudVm.adminRoomsState.collectAsStateWithLifecycle()
    val adminLogsState by cloudVm.adminLogsState.collectAsStateWithLifecycle()
    val actionMessage by cloudVm.actionMessage.collectAsStateWithLifecycle()
    val isBusy by cloudVm.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        cloudVm.clearMessage()
    }

    val profile = (profileState as? UiState.Success)?.data
    val displayName = profile?.displayName ?: localPrefs.localName
    val avatarIndex = (profile?.avatarIndex ?: localPrefs.avatarIndex.toLong()).toInt()
    val coins = profile?.coins ?: localPrefs.localCoins.toLong()
    val wins = profile?.wins ?: 0L
    val matchesPlayed = profile?.matchesPlayed ?: 0L
    val captures = profile?.captures ?: 0L

    val offlineController = remember(soundManager, cloudVm.currentUserId) {
        OfflineGameController(
            scope = scope,
            soundManager = soundManager,
            onMatchFinished = { mode, won, rank, caps, sixes, coinsDelta, oppSummary ->
                scope.launch { settingsStore.recordOfflineMatch(won, caps, coinsDelta) }
                cloudVm.recordMatchResult(
                    mode = mode.firestoreValue,
                    result = if (won) (if (mode.isTeamMode) "TEAM_WIN" else "WIN") else "LOSS",
                    playerCount = mode.playerCount,
                    rank = rank,
                    captures = caps,
                    sixesRolled = sixes,
                    coinsDelta = coinsDelta,
                    opponentSummary = oppSummary
                )
            }
        )
    }
    DisposableEffect(offlineController) { onDispose { offlineController.cancel() } }

    val offlineState by offlineController.state.collectAsStateWithLifecycle()
    val offlineRolling by offlineController.isDiceRolling.collectAsStateWithLifecycle()

    var onlineRolling by remember { mutableStateOf(false) }

    when (activeOverlay) {
        ActiveOverlay.OFFLINE_GAME -> {
            GameBoardScreen(
                gameState = offlineState,
                isDiceRolling = offlineRolling,
                soundEnabled = localPrefs.soundEnabled,
                onToggleSound = { scope.launch { settingsStore.setSound(!localPrefs.soundEnabled) } },
                onRollDice = { offlineController.rollDice() },
                onSelectMove = { offlineController.selectMove(it) },
                onPlayAgain = { offlineController.startNewGame(offlineState.mode, displayName, rules) },
                onExit = {
                    offlineController.cancel()
                    onOverlayChange(ActiveOverlay.NONE)
                }
            )
        }
        ActiveOverlay.ONLINE_GAME -> {
            val room: GameRoom? = (activeRoomState as? UiState.Success)?.data
            if (room != null) {
                val boardState = remember(room) { LudoRepository.roomToGameState(room) }
                GameBoardScreen(
                    gameState = boardState,
                    isDiceRolling = onlineRolling,
                    soundEnabled = localPrefs.soundEnabled,
                    myUid = cloudVm.currentUserId,
                    isOnlineWaiting = room.status == "WAITING",
                    isHost = room.hostUid == cloudVm.currentUserId,
                    onStartWaitingRoom = { cloudVm.startRoomNow(room.roomCode) },
                    onToggleSound = { scope.launch { settingsStore.setSound(!localPrefs.soundEnabled) } },
                    onRollDice = {
                        scope.launch {
                            onlineRolling = true
                            soundManager.playDiceRoll()
                            delay(340)
                            cloudVm.rollRoomDice(room.roomCode) { onlineRolling = false }
                            delay(250)
                            onlineRolling = false
                        }
                    },
                    onSelectMove = { move ->
                        soundManager.playHop()
                        cloudVm.moveRoomToken(room.roomCode, move)
                    },
                    onPlayAgain = {
                        onOverlayChange(ActiveOverlay.NONE)
                        onTabSelected(1)
                    },
                    onExit = {
                        cloudVm.selectRoom(null)
                        onOverlayChange(ActiveOverlay.NONE)
                    }
                )
            } else {
                onOverlayChange(ActiveOverlay.NONE)
            }
        }
        ActiveOverlay.ADMIN_CONSOLE -> {
            AdminDashboardScreen(
                roomsState = adminRoomsState,
                logsState = adminLogsState,
                onToggleCustomDice = { code, enabled -> cloudVm.adminToggleCustomDice(code, enabled) },
                onSetForcedDice = { code, value -> cloudVm.adminSetForcedDice(code, value) },
                onUpdateRules = { code, f, e, t, s -> cloudVm.adminUpdateRules(code, f, e, t, s) },
                onBack = { onOverlayChange(ActiveOverlay.NONE) }
            )
        }
        ActiveOverlay.NONE -> {
            RoyalGradientBackdrop {
                Scaffold(
                    containerColor = Color.Transparent,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar(containerColor = RoyalIndigo) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { onTabSelected(0) },
                                icon = { Icon(if (currentTab == 0) Icons.Rounded.Home else Icons.Outlined.Home, contentDescription = "Home") },
                                label = { Text("Play") },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated),
                                modifier = Modifier.testTag("nav_home")
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { onTabSelected(1) },
                                icon = { Icon(if (currentTab == 1) Icons.Rounded.Public else Icons.Outlined.Public, contentDescription = "Online") },
                                label = { Text("Online") },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated),
                                modifier = Modifier.testTag("nav_online")
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { onTabSelected(2) },
                                icon = { Icon(if (currentTab == 2) Icons.Rounded.EmojiEvents else Icons.Outlined.EmojiEvents, contentDescription = "Ranks") },
                                label = { Text("Ranks") },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated),
                                modifier = Modifier.testTag("nav_ranks")
                            )
                            NavigationBarItem(
                                selected = currentTab == 3,
                                onClick = { onTabSelected(3) },
                                icon = { Icon(if (currentTab == 3) Icons.Rounded.Person else Icons.Outlined.Person, contentDescription = "Profile") },
                                label = { Text("Profile") },
                                colors = NavigationBarItemDefaults.colors(selectedIconColor = CrownGold, indicatorColor = RoyalIndigoElevated),
                                modifier = Modifier.testTag("nav_profile")
                            )
                        }
                    }
                ) { padding ->
                    Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                        when (currentTab) {
                            0 -> HomeLobbyScreen(
                                displayName = displayName,
                                avatarIndex = avatarIndex,
                                coins = coins,
                                isSignedIn = true,
                                rules = rules,
                                onRulesChange = onRulesChange,
                                onStartOffline = { mode ->
                                    offlineController.startNewGame(mode, displayName, rules)
                                    onOverlayChange(ActiveOverlay.OFFLINE_GAME)
                                },
                                onOpenOnlineTab = { onTabSelected(1) },
                                onClaimDailyReward = { cloudVm.claimDailyReward() },
                                onOpenProfileTab = { onTabSelected(3) },
                                onRequestSignIn = {}
                            )
                            1 -> OnlineMultiplayerScreen(
                                publicRoomsState = publicRoomsState,
                                myRoomsState = myRoomsState,
                                isBusy = isBusy,
                                onCreateRoom = { visibility, mode ->
                                    cloudVm.createOnlineRoom(visibility, mode, displayName, rules) {
                                        onOverlayChange(ActiveOverlay.ONLINE_GAME)
                                    }
                                },
                                onJoinByCode = { code ->
                                    cloudVm.joinOnlineRoom(code, displayName) {
                                        onOverlayChange(ActiveOverlay.ONLINE_GAME)
                                    }
                                },
                                onOpenExistingRoom = { code ->
                                    cloudVm.selectRoom(code)
                                    onOverlayChange(ActiveOverlay.ONLINE_GAME)
                                }
                            )
                            2 -> RanksAndHistoryScreen(
                                currentUserId = cloudVm.currentUserId,
                                leaderboardState = leaderboardState,
                                historyState = historyState
                            )
                            3 -> ProfileSettingsScreen(
                                displayName = displayName,
                                avatarIndex = avatarIndex,
                                coins = coins,
                                wins = wins,
                                matchesPlayed = matchesPlayed,
                                captures = captures,
                                soundEnabled = localPrefs.soundEnabled,
                                musicEnabled = localPrefs.musicEnabled,
                                hapticsEnabled = localPrefs.hapticsEnabled,
                                isAdmin = cloudVm.isAdmin,
                                isSignedIn = true,
                                onSaveProfile = { n, a ->
                                    scope.launch { settingsStore.setProfile(n, a) }
                                    cloudVm.updateProfile(n, a.toLong())
                                },
                                onToggleSound = { scope.launch { settingsStore.setSound(it) } },
                                onToggleMusic = { scope.launch { settingsStore.setMusic(it) } },
                                onToggleHaptics = { scope.launch { settingsStore.setHaptics(it) } },
                                onOpenAdminConsole = { onOverlayChange(ActiveOverlay.ADMIN_CONSOLE) },
                                onSignOut = {
                                    signOutUser(credentialManager, scope) {
                                        onOverlayChange(ActiveOverlay.NONE)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
