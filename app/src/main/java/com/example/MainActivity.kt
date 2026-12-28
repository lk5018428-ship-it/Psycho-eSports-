package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.PendingSignupData
import com.example.data.PsychoRepository
import com.example.data.PsychoViewModel
import com.example.data.UiState
import com.example.data.signOutUser
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.screens.TournamentsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.PsychoEsportsTheme
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.VoidBlack
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    TOURNAMENTS("Matches", Icons.Filled.EmojiEvents, Icons.Outlined.EmojiEvents),
    TEAMS("Teams", Icons.Filled.Groups, Icons.Outlined.Groups),
    CHAT("Chat", Icons.AutoMirrored.Filled.Chat, Icons.AutoMirrored.Outlined.Chat),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            PsychoEsportsTheme {
                AppContent()
            }
        }
    }
}

@Composable
fun AppContent() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingSignup by remember { mutableStateOf<PendingSignupData?>(null) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                pendingSignup = null
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { signupData ->
                pendingSignup = signupData
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = user.uid
        val displayName = user.displayName ?: user.email?.substringBefore("@") ?: "Operator"
        val email = user.email.orEmpty()
        val emailVerified = user.isEmailVerified

        key(uid) {
            AuthenticatedPsychoApp(
                currentUserId = uid,
                currentDisplayName = displayName,
                currentUserEmail = email,
                currentEmailVerified = emailVerified,
                pendingSignup = pendingSignup
            )
        }
    }
}

@Composable
private fun AuthenticatedPsychoApp(
    currentUserId: String,
    currentDisplayName: String,
    currentUserEmail: String,
    currentEmailVerified: Boolean,
    pendingSignup: PendingSignupData?
) {
    val vm: PsychoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                PsychoViewModel(
                    repository = PsychoRepository(db),
                    currentUserId = currentUserId,
                    currentDisplayName = currentDisplayName,
                    currentUserEmail = currentUserEmail,
                    currentEmailVerified = currentEmailVerified,
                    pendingSignup = pendingSignup
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val bootstrapReady by vm.bootstrapReady.collectAsStateWithLifecycle()
    val onboardingDismissed by vm.onboardingDismissed.collectAsStateWithLifecycle()
    val bannerMessage by vm.bannerMessage.collectAsStateWithLifecycle()
    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val directoryState by vm.directoryState.collectAsStateWithLifecycle()
    val walletState by vm.walletState.collectAsStateWithLifecycle()
    val transactionsState by vm.transactionsState.collectAsStateWithLifecycle()
    val publicTeamsState by vm.publicTeamsState.collectAsStateWithLifecycle()
    val myTeamsState by vm.myTeamsState.collectAsStateWithLifecycle()
    val tournamentsState by vm.tournamentsState.collectAsStateWithLifecycle()
    val chatRoomsState by vm.chatRoomsState.collectAsStateWithLifecycle()
    val notificationsState by vm.notificationsState.collectAsStateWithLifecycle()
    val leaderboardState by vm.leaderboardState.collectAsStateWithLifecycle()
    val selectedChatRoomId by vm.selectedChatRoomId.collectAsStateWithLifecycle()
    val activeMessagesState by vm.activeMessagesState.collectAsStateWithLifecycle()
    val activeTeamMembersState by vm.activeTeamMembersState.collectAsStateWithLifecycle()
    val activeTeamRequestsState by vm.activeTeamRequestsState.collectAsStateWithLifecycle()
    val adminTransactionsState by vm.adminTransactionsState.collectAsStateWithLifecycle()
    val adminUsersState by vm.adminUsersState.collectAsStateWithLifecycle()
    val adminReportsState by vm.adminReportsState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showAdminScreen by remember { mutableStateOf(false) }
    var showWalletScreen by remember { mutableStateOf(false) }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearBanner()
        }
    }

    val loadedProfile = (profileState as? UiState.Success)?.data
    val needsOnboarding = bootstrapReady &&
        !onboardingDismissed &&
        loadedProfile != null &&
        loadedProfile.freeFireUid.isBlank()

    if (needsOnboarding && loadedProfile != null) {
        OnboardingScreen(
            initialProfile = loadedProfile,
            onComplete = vm::completeOnboarding,
            onSkip = vm::dismissOnboarding,
            onSignOut = {
                signOutUser(credentialManager = credentialManager, scope = scope)
            }
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MatteBlack,
            contentColor = PureWhite,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = PureWhite,
                        contentColor = VoidBlack
                    )
                }
            },
            bottomBar = {
                if (!useRail && !showAdminScreen && !showWalletScreen && selectedChatRoomId == null) {
                    NavigationBar(
                        containerColor = VoidBlack,
                        contentColor = PureWhite,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VoidBlack,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = PureWhite,
                                    unselectedIconColor = SilverText,
                                    unselectedTextColor = SilverText
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !showAdminScreen && !showWalletScreen) {
                    NavigationRail(
                        containerColor = VoidBlack,
                        contentColor = PureWhite,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VoidBlack,
                                    selectedTextColor = PureWhite,
                                    indicatorColor = PureWhite,
                                    unselectedIconColor = SilverText,
                                    unselectedTextColor = SilverText
                                )
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    if (showAdminScreen && isAdmin) {
                        AdminScreen(
                            tournamentsState = tournamentsState,
                            adminTransactionsState = adminTransactionsState,
                            adminUsersState = adminUsersState,
                            adminReportsState = adminReportsState,
                            onBack = { showAdminScreen = false },
                            onCreateTournament = vm::adminCreateTournament,
                            onUpdateTournamentResult = vm::adminUpdateTournamentResult,
                            onProcessWallet = vm::adminProcessWallet,
                            onUpdateReport = vm::adminUpdateReport,
                            onBroadcastNotification = vm::adminBroadcastNotification,
                            onToggleBan = vm::adminToggleBan
                        )
                    } else if (showWalletScreen) {
                        androidx.activity.compose.BackHandler { showWalletScreen = false }
                        WalletScreen(
                            walletState = walletState,
                            transactionsState = transactionsState,
                            onSubmitWalletRequest = vm::submitWalletRequest,
                            onBack = { showWalletScreen = false }
                        )
                    } else {
                        when (currentTab) {
                            AppTab.HOME -> HomeScreen(
                                profileState = profileState,
                                walletState = walletState,
                                tournamentsState = tournamentsState,
                                notificationsState = notificationsState,
                                leaderboardState = leaderboardState,
                                isAdmin = isAdmin,
                                onNavigateTournaments = { currentTab = AppTab.TOURNAMENTS },
                                onNavigateTeams = { currentTab = AppTab.TEAMS },
                                onNavigateChat = { currentTab = AppTab.CHAT },
                                onNavigateWallet = { showWalletScreen = true },
                                onNavigateProfile = { currentTab = AppTab.PROFILE },
                                onNavigateAdmin = { if (isAdmin) showAdminScreen = true },
                                onRegisterTournament = vm::registerTournament
                            )

                            AppTab.TOURNAMENTS -> TournamentsScreen(
                                tournamentsState = tournamentsState,
                                leaderboardState = leaderboardState,
                                onRegisterTournament = vm::registerTournament
                            )

                            AppTab.TEAMS -> TeamsScreen(
                                currentUserId = currentUserId,
                                myTeamsState = myTeamsState,
                                publicTeamsState = publicTeamsState,
                                teamMembersState = activeTeamMembersState,
                                teamRequestsState = activeTeamRequestsState,
                                directoryState = directoryState,
                                onSelectTeamForManagement = vm::selectTeamForManagement,
                                onCreateTeam = vm::createTeam,
                                onJoinPublicTeam = vm::joinPublicTeam,
                                onRequestJoinTeam = vm::requestJoinTeam,
                                onReviewRequest = vm::reviewJoinRequest,
                                onInvitePlayer = vm::invitePlayerToTeam,
                                onRemoveMember = vm::removeTeamMember,
                                onUpdateMemberRole = vm::updateMemberRole,
                                onOpenTeamChat = { roomId ->
                                    vm.selectChatRoom(roomId)
                                    currentTab = AppTab.CHAT
                                }
                            )

                            AppTab.CHAT -> ChatScreen(
                                currentUserId = currentUserId,
                                chatRoomsState = chatRoomsState,
                                directoryState = directoryState,
                                selectedRoomId = selectedChatRoomId,
                                messagesState = activeMessagesState,
                                onSelectRoom = vm::selectChatRoom,
                                onStartDirectChat = { other -> vm.openDirectChat(other) {} },
                                onSendMessage = vm::sendMessage
                            )

                            AppTab.PROFILE -> ProfileScreen(
                                profileState = profileState,
                                isAdmin = isAdmin,
                                onSaveProfile = vm::updateProfile,
                                onSubmitReport = vm::submitReport,
                                onOpenWallet = { showWalletScreen = true },
                                onOpenAdmin = { if (isAdmin) showAdminScreen = true },
                                onSignOut = {
                                    signOutUser(credentialManager = credentialManager, scope = scope)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
