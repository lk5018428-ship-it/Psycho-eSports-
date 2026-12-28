package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PendingSignupData(
    val displayName: String,
    val freeFireUid: String,
    val phoneNumber: String,
    val mainRole: PlayerRole
)

enum class PlayerRole(val label: String, val tagline: String) {
    RUSHER("Rusher", "First-contact fragger & close-range entry"),
    SNIPER("Sniper", "Long-range precision & zone lock"),
    SUPPORT("Support", "Utility master, revives & cover fire"),
    IGL("IGL", "Tactical caller & rotation architect"),
    CAPTAIN("Captain", "Squad leader & tournament roster head");

    companion object {
        fun fromRaw(raw: String?): PlayerRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RUSHER
    }
}

enum class TournamentMode(val label: String) {
    SOLO("Solo"),
    DUO("Duo"),
    SQUAD("Squad"),
    CLASH_SQUAD("Clash Squad");

    companion object {
        fun fromRaw(raw: String?): TournamentMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SQUAD
    }
}

enum class TournamentStatus(val label: String) {
    LIVE("LIVE"),
    UPCOMING("UPCOMING"),
    COMPLETED("COMPLETED");

    companion object {
        fun fromRaw(raw: String?): TournamentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: UPCOMING
    }
}

enum class TeamVisibility(val label: String) {
    PUBLIC("Public"),
    PRIVATE("Private");

    companion object {
        fun fromRaw(raw: String?): TeamVisibility =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PUBLIC
    }
}

enum class WalletTxType(val label: String) {
    DEPOSIT_REQUEST("Deposit"),
    WITHDRAW_REQUEST("Withdraw"),
    TOURNAMENT_REWARD("Reward"),
    ENTRY_FEE("Entry Fee");

    companion object {
        fun fromRaw(raw: String?): WalletTxType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT_REQUEST
    }
}

enum class WalletTxStatus(val label: String) {
    PENDING_VERIFICATION("PENDING"),
    APPROVED("APPROVED"),
    REJECTED("REJECTED");

    companion object {
        fun fromRaw(raw: String?): WalletTxStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_VERIFICATION
    }
}

enum class ReportTargetType(val label: String) {
    PLAYER("Player"),
    TEAM("Team"),
    MATCH("Match"),
    CHAT("Chat");

    companion object {
        fun fromRaw(raw: String?): ReportTargetType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLAYER
    }
}

enum class ReportStatus(val label: String) {
    OPEN("OPEN"),
    RESOLVED("RESOLVED"),
    DISMISSED("DISMISSED");

    companion object {
        fun fromRaw(raw: String?): ReportStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OPEN
    }
}

enum class NotificationCategory(val label: String) {
    TOURNAMENT("Tournament"),
    TEAM("Team"),
    WALLET("Wallet"),
    SYSTEM("System");

    companion object {
        fun fromRaw(raw: String?): NotificationCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val freeFireUid: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val mainRole: String = PlayerRole.RUSHER.name,
    val teamId: String = "",
    val teamName: String = "",
    val matchesPlayed: Long = 0L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val achievements: List<String> = emptyList(),
    val avatarUrl: String = "",
    val online: Boolean = true,
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = PlayerRole.fromRaw(mainRole)
    val winRatePercent: Double
        get() = if (matchesPlayed <= 0L) 0.0 else (wins.toDouble() / matchesPlayed.toDouble()) * 100.0
}

@Keep
@IgnoreExtraProperties
data class PublicPlayerCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Player",
    val freeFireUid: String = "",
    val mainRole: String = PlayerRole.RUSHER.name,
    val teamId: String = "",
    val teamName: String = "",
    val matchesPlayed: Long = 0L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val online: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = PlayerRole.fromRaw(mainRole)
}

@Keep
@IgnoreExtraProperties
data class WalletAccount(
    @DocumentId val id: String = "",
    val userId: String = "",
    val balancePaise: Long = 0L,
    val totalDepositedPaise: Long = 0L,
    val totalWithdrawnPaise: Long = 0L,
    val totalRewardsPaise: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val type: String = WalletTxType.DEPOSIT_REQUEST.name,
    val amountPaise: Long = 0L,
    val upiId: String = "",
    val referenceId: String = "",
    val status: String = WalletTxStatus.PENDING_VERIFICATION.name,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val typeEnum: WalletTxType get() = WalletTxType.fromRaw(type)
    val statusEnum: WalletTxStatus get() = WalletTxStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class Team(
    @DocumentId val id: String = "",
    val teamCode: String = "",
    val name: String = "",
    val tag: String = "",
    val description: String = "",
    val captainId: String = "",
    val captainName: String = "",
    val visibility: String = TeamVisibility.PUBLIC.name,
    val memberUids: List<String> = emptyList(),
    val memberCount: Long = 1L,
    val wins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val visibilityEnum: TeamVisibility get() = TeamVisibility.fromRaw(visibility)
}

@Keep
@IgnoreExtraProperties
data class TeamMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val freeFireUid: String = "",
    val role: String = PlayerRole.RUSHER.name,
    @ServerTimestamp val joinedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = PlayerRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class TeamJoinRequest(
    @DocumentId val id: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val captainId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val freeFireUid: String = "",
    val mainRole: String = PlayerRole.RUSHER.name,
    val message: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = PlayerRole.fromRaw(mainRole)
}

@Keep
@IgnoreExtraProperties
data class Tournament(
    @DocumentId val id: String = "",
    val title: String = "",
    val mode: String = TournamentMode.SQUAD.name,
    val mapName: String = "Bermuda",
    val status: String = TournamentStatus.UPCOMING.name,
    val entryFeePaise: Long = 0L,
    val prizePoolPaise: Long = 0L,
    val maxSlots: Long = 48L,
    val filledSlots: Long = 0L,
    val scheduleLabel: String = "",
    val roomInfo: String = "",
    val rulesSummary: String = "",
    val winnerName: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val modeEnum: TournamentMode get() = TournamentMode.fromRaw(mode)
    val statusEnum: TournamentStatus get() = TournamentStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class TournamentRegistration(
    @DocumentId val id: String = "",
    val tournamentId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val freeFireUid: String = "",
    val teamId: String = "",
    val teamName: String = "",
    val mode: String = TournamentMode.SQUAD.name,
    val status: String = "REGISTERED",
    val placement: Long = 0L,
    val kills: Long = 0L,
    val points: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatRoom(
    @DocumentId val id: String = "",
    val type: String = "TEAM",
    val title: String = "",
    val teamId: String = "",
    val memberUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastSenderName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val roomId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderRole: String = PlayerRole.RUSHER.name,
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReportItem(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val reporterName: String = "",
    val targetType: String = ReportTargetType.PLAYER.name,
    val targetLabel: String = "",
    val reason: String = "",
    val status: String = ReportStatus.OPEN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val targetTypeEnum: ReportTargetType get() = ReportTargetType.fromRaw(targetType)
    val statusEnum: ReportStatus get() = ReportStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = NotificationCategory.SYSTEM.name,
    val targetScope: String = "ALL",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val categoryEnum: NotificationCategory get() = NotificationCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val freeFireUid: String = "",
    val mainRole: String = PlayerRole.RUSHER.name,
    val teamName: String = "",
    val matchesPlayed: Long = 0L,
    val wins: Long = 0L,
    val kills: Long = 0L,
    val points: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val roleEnum: PlayerRole get() = PlayerRole.fromRaw(mainRole)
}

fun formatInr(paise: Long): String {
    val rupees = paise / 100.0
    return if (paise % 100L == 0L) {
        String.format(Locale.US, "₹%,d", paise / 100L)
    } else {
        String.format(Locale.US, "₹%,.2f", rupees)
    }
}
