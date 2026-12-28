package com.example.data

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PsychoViewModel(
    private val repository: PsychoRepository,
    val currentUserId: String,
    private val currentDisplayName: String,
    private val currentUserEmail: String,
    private val currentEmailVerified: Boolean,
    private val pendingSignup: PendingSignupData? = null
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _onboardingDismissed = MutableStateFlow(pendingSignup != null)
    val onboardingDismissed: StateFlow<Boolean> = _onboardingDismissed.asStateFlow()

    private val _bootstrapReady = MutableStateFlow(false)
    val bootstrapReady: StateFlow<Boolean> = _bootstrapReady.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _selectedChatRoomId = MutableStateFlow<String?>(null)
    val selectedChatRoomId: StateFlow<String?> = _selectedChatRoomId.asStateFlow()

    private val _selectedTeamId = MutableStateFlow<String?>(null)

    private fun <T> Flow<T>.asUiState(tag: String, fallback: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val rootError = fsError ?: error
                Log.w("PsychoVM", "Error observing $tag", rootError)
                emit(UiState.Error(extractFirestoreMessage(rootError, fallback)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<PlayerProfile?>> =
        repository.observeProfile(currentUserId).asUiState("profile", "Failed to load profile")

    val directoryState: StateFlow<UiState<List<PublicPlayerCard>>> =
        repository.observeDirectory().asUiState("directory", "Failed to load players")

    val walletState: StateFlow<UiState<WalletAccount?>> =
        repository.observeWallet(currentUserId).asUiState("wallet", "Failed to load wallet")

    val transactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        repository.observeMyTransactions(currentUserId).asUiState("walletTransactions", "Failed to load transactions")

    val publicTeamsState: StateFlow<UiState<List<Team>>> =
        repository.observePublicTeams().asUiState("publicTeams", "Failed to load teams")

    val myTeamsState: StateFlow<UiState<List<Team>>> =
        repository.observeMyTeams(currentUserId).asUiState("myTeams", "Failed to load your teams")

    val tournamentsState: StateFlow<UiState<List<Tournament>>> =
        repository.observeTournaments().asUiState("tournaments", "Failed to load tournaments")

    val chatRoomsState: StateFlow<UiState<List<ChatRoom>>> =
        repository.observeChatRooms(currentUserId).asUiState("chatRooms", "Failed to load chats")

    val notificationsState: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications().asUiState("notifications", "Failed to load announcements")

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> =
        repository.observeLeaderboard().asUiState("leaderboard", "Failed to load leaderboard")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeMessagesState: StateFlow<UiState<List<ChatMessage>>> =
        _selectedChatRoomId
            .flatMapLatest { roomId ->
                if (roomId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeMessages(roomId, currentUserId)
            }
            .asUiState("messages", "Failed to load messages")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeTeamMembersState: StateFlow<UiState<List<TeamMember>>> =
        _selectedTeamId
            .flatMapLatest { teamId ->
                if (teamId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeTeamMembers(teamId)
            }
            .asUiState("teamMembers", "Failed to load roster")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val activeTeamRequestsState: StateFlow<UiState<List<TeamJoinRequest>>> =
        _selectedTeamId
            .flatMapLatest { teamId ->
                if (teamId.isNullOrBlank()) flowOf(emptyList())
                else repository.observeTeamJoinRequests(teamId, currentUserId)
            }
            .asUiState("teamRequests", "Failed to load join requests")

    // Admin-only streams gated behind _isAdmin so non-admins never trigger PERMISSION_DENIED
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminTransactionsState: StateFlow<UiState<List<WalletTransaction>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) flowOf(emptyList()) else repository.observeAllTransactionsAdmin()
            }
            .asUiState("adminTransactions", "Failed to load wallet queue")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminUsersState: StateFlow<UiState<List<PlayerProfile>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) flowOf(emptyList()) else repository.observeAllUsersAdmin()
            }
            .asUiState("adminUsers", "Failed to load players")

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val adminReportsState: StateFlow<UiState<List<ReportItem>>> =
        _isAdmin
            .flatMapLatest { admin ->
                if (!admin) flowOf(emptyList()) else repository.observeReportsAdmin()
            }
            .asUiState("adminReports", "Failed to load reports")

    init {
        viewModelScope.launch {
            repository.ensureUserBootstrapped(currentDisplayName, currentUserEmail, pendingSignup)
                .onFailure { _bannerMessage.value = extractFirestoreMessage(it, "Could not sync player profile.") }
            _isAdmin.value = repository.checkIsAdmin(currentUserEmail, currentEmailVerified)
            _bootstrapReady.value = true
        }
    }

    fun dismissOnboarding() {
        _onboardingDismissed.value = true
    }

    fun completeOnboarding(
        displayName: String,
        freeFireUid: String,
        phoneNumber: String,
        role: PlayerRole,
        onComplete: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            repository.updateProfile(displayName, freeFireUid, phoneNumber, role, null).fold(
                onSuccess = {
                    _onboardingDismissed.value = true
                    _bannerMessage.value = "Welcome to Psycho eSports, ${displayName.trim()}!"
                    onComplete()
                },
                onFailure = { error ->
                    val msg = extractFirestoreMessage(error, "Could not save registration.")
                    onError(msg)
                }
            )
        }
    }

    fun clearBanner() {
        _bannerMessage.value = null
    }

    fun selectChatRoom(roomId: String?) {
        _selectedChatRoomId.value = roomId
    }

    fun selectTeamForManagement(teamId: String?) {
        _selectedTeamId.value = teamId
    }

    private fun showResult(result: Result<*>, successMessage: String) {
        result.fold(
            onSuccess = { _bannerMessage.value = successMessage },
            onFailure = { _bannerMessage.value = extractFirestoreMessage(it, "Action failed. Please try again.") }
        )
    }

    fun updateProfile(
        displayName: String,
        freeFireUid: String,
        phoneNumber: String,
        role: PlayerRole,
        avatarUrl: String? = null
    ) {
        viewModelScope.launch {
            val res = repository.updateProfile(displayName, freeFireUid, phoneNumber, role, avatarUrl)
            showResult(res, "Profile updated.")
        }
    }

    fun createTeam(name: String, tag: String, description: String, visibility: TeamVisibility) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            val res = repository.createTeam(name, tag, description, visibility, profile)
            showResult(res, "Team created.")
        }
    }

    fun joinPublicTeam(team: Team) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            val res = repository.joinPublicTeam(team, profile)
            showResult(res, "Joined ${team.name}.")
        }
    }

    fun requestJoinTeam(team: Team, message: String) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            val res = repository.requestJoinTeam(team, profile, message)
            showResult(res, "Join request sent to ${team.name}.")
        }
    }

    fun reviewJoinRequest(team: Team, req: TeamJoinRequest, approve: Boolean) {
        viewModelScope.launch {
            val res = repository.reviewJoinRequest(team, req, approve)
            showResult(res, if (approve) "Approved ${req.displayName}." else "Rejected ${req.displayName}.")
        }
    }

    fun invitePlayerToTeam(team: Team, player: PublicPlayerCard) {
        viewModelScope.launch {
            val res = repository.invitePlayerToTeam(team, player)
            showResult(res, "Added ${player.displayName} to roster.")
        }
    }

    fun removeTeamMember(team: Team, memberUid: String) {
        viewModelScope.launch {
            val res = repository.removeTeamMember(team, memberUid)
            showResult(res, "Member removed.")
        }
    }

    fun updateMemberRole(teamId: String, memberUid: String, role: PlayerRole) {
        viewModelScope.launch {
            val res = repository.updateTeamMemberRole(teamId, memberUid, role)
            showResult(res, "Role updated to ${role.label}.")
        }
    }

    fun registerTournament(tournament: Tournament) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            val res = repository.registerForTournament(tournament, profile)
            showResult(res, "Registered for ${tournament.title}.")
        }
    }

    fun openDirectChat(other: PublicPlayerCard, onOpened: (String) -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            repository.getOrCreateDirectChat(other, profile).fold(
                onSuccess = { roomId ->
                    _selectedChatRoomId.value = roomId
                    onOpened(roomId)
                },
                onFailure = { _bannerMessage.value = extractFirestoreMessage(it, "Could not open chat.") }
            )
        }
    }

    fun sendMessage(room: ChatRoom, text: String, onSent: () -> Unit) {
        val profile = (profileState.value as? UiState.Success)?.data ?: PlayerProfile(userId = currentUserId, displayName = currentDisplayName)
        viewModelScope.launch {
            repository.sendMessage(room, profile, text).fold(
                onSuccess = { onSent() },
                onFailure = { _bannerMessage.value = extractFirestoreMessage(it, "Failed to send message.") }
            )
        }
    }

    fun submitWalletRequest(type: WalletTxType, amountRupees: Long, upiId: String, referenceId: String) {
        val name = (profileState.value as? UiState.Success)?.data?.displayName ?: currentDisplayName
        viewModelScope.launch {
            val res = repository.submitWalletRequest(name, type, amountRupees, upiId, referenceId)
            showResult(res, "${type.label} request submitted for verification.")
        }
    }

    fun submitReport(targetType: ReportTargetType, targetLabel: String, reason: String) {
        val name = (profileState.value as? UiState.Success)?.data?.displayName ?: currentDisplayName
        viewModelScope.launch {
            val res = repository.submitReport(name, targetType, targetLabel, reason)
            showResult(res, "Report submitted for admin review.")
        }
    }

    // Admin actions
    fun adminCreateTournament(
        title: String,
        mode: TournamentMode,
        mapName: String,
        status: TournamentStatus,
        entryFeeRupees: Long,
        prizePoolRupees: Long,
        maxSlots: Long,
        scheduleLabel: String,
        roomInfo: String,
        rulesSummary: String
    ) {
        viewModelScope.launch {
            val res = repository.adminCreateTournament(
                title, mode, mapName, status, entryFeeRupees, prizePoolRupees, maxSlots, scheduleLabel, roomInfo, rulesSummary
            )
            showResult(res, "Tournament published.")
        }
    }

    fun adminUpdateTournamentResult(tournamentId: String, winnerName: String, status: TournamentStatus, roomInfo: String) {
        viewModelScope.launch {
            val res = repository.adminPublishTournamentResult(tournamentId, winnerName, status, roomInfo)
            showResult(res, "Tournament updated.")
        }
    }

    fun adminProcessWallet(tx: WalletTransaction, approve: Boolean, note: String = "") {
        viewModelScope.launch {
            val res = repository.adminProcessWalletRequest(tx, approve, note)
            showResult(res, if (approve) "Approved and updated wallet." else "Request rejected.")
        }
    }

    fun adminUpdateReport(reportId: String, status: ReportStatus) {
        viewModelScope.launch {
            val res = repository.adminUpdateReportStatus(reportId, status)
            showResult(res, "Report marked ${status.label}.")
        }
    }

    fun adminBroadcastNotification(title: String, body: String, category: NotificationCategory) {
        viewModelScope.launch {
            val res = repository.adminPublishNotification(title, body, category)
            showResult(res, "Announcement broadcast.")
        }
    }

    fun adminToggleBan(targetUid: String, banned: Boolean) {
        viewModelScope.launch {
            val res = repository.adminToggleBanPlayer(targetUid, banned)
            showResult(res, if (banned) "Player suspended." else "Player reinstated.")
        }
    }
}
