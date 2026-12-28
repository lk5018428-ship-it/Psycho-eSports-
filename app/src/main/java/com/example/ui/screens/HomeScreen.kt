package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LeaderboardEntry
import com.example.data.NotificationItem
import com.example.data.PlayerProfile
import com.example.data.Tournament
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.WalletAccount
import com.example.data.formatInr
import com.example.ui.components.PsychoAvatar
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoBrandLogo
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoEmptyState
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

@Composable
fun HomeScreen(
    profileState: UiState<PlayerProfile?>,
    walletState: UiState<WalletAccount?>,
    tournamentsState: UiState<List<Tournament>>,
    notificationsState: UiState<List<NotificationItem>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    isAdmin: Boolean,
    onNavigateTournaments: () -> Unit,
    onNavigateTeams: () -> Unit,
    onNavigateChat: () -> Unit,
    onNavigateWallet: () -> Unit,
    onNavigateProfile: () -> Unit,
    onNavigateAdmin: () -> Unit,
    onRegisterTournament: (Tournament) -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val wallet = (walletState as? UiState.Success)?.data
    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()

    val liveMatches = tournaments.filter { it.statusEnum == TournamentStatus.LIVE }
    val upcomingMatches = tournaments.filter { it.statusEnum == TournamentStatus.UPCOMING }
    val previewBanner = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_tournament_banner_1798473709783)
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Brand Header + Admin/Wallet quick pill
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PsychoBrandLogo(size = 40.dp, showWordmark = true)
                PsychoCard(
                    onClick = onNavigateWallet,
                    highlighted = true,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("home_wallet_chip")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccountBalanceWallet,
                            contentDescription = "Wallet Balance",
                            tint = PureWhite,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = formatInr(wallet?.balancePaise ?: 0L),
                            style = MaterialTheme.typography.labelLarge,
                            color = PureWhite
                        )
                    }
                }
            }
        }

        // Player Profile Strip
        item {
            PsychoCard(
                onClick = onNavigateProfile,
                modifier = Modifier.fillMaxWidth().testTag("home_profile_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PsychoAvatar(
                        model = profile?.avatarUrl,
                        size = 52.dp,
                        online = true
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile?.displayName ?: "OPERATOR",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "FF UID: ${profile?.freeFireUid?.ifBlank { "TAP TO SET" } ?: "LOADING..."}",
                            style = MaterialTheme.typography.labelMedium,
                            color = SilverText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PsychoBadge(text = profile?.roleEnum?.label ?: "RUSHER", inverted = true)
                            if (!profile?.teamName.isNullOrBlank()) {
                                PsychoBadge(text = profile?.teamName.orEmpty(), inverted = false)
                            }
                        }
                    }
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = "Open Profile",
                        tint = SilverText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Dramatic Hero Tournament Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(8.dp))
                    .border(1.5.dp, PureWhite, RoundedCornerShape(8.dp))
                    .clickable(onClick = onNavigateTournaments)
            ) {
                AsyncImage(
                    model = R.drawable.img_tournament_banner_1798473709783,
                    contentDescription = "Featured Free Fire India Tournament Banner",
                    placeholder = previewBanner,
                    error = previewBanner,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Black.copy(alpha = 0.25f),
                                    Color.Black.copy(alpha = 0.72f),
                                    VoidBlack.copy(alpha = 0.94f)
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PsychoBadge(text = "SEASON 01 • FREE FIRE INDIA", inverted = true)
                        if (liveMatches.isNotEmpty()) {
                            PsychoBadge(text = "${liveMatches.size} LIVE", inverted = false)
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "PSYCHO CHAMPIONSHIP SERIES",
                            style = MaterialTheme.typography.headlineLarge,
                            color = PureWhite
                        )
                        Text(
                            text = "Solo • Duo • Squad • Clash Squad custom rooms & verified rewards.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PsychoPrimaryButton(
                            text = "Enter Tournaments",
                            onClick = onNavigateTournaments,
                            icon = Icons.Outlined.EmojiEvents,
                            testTag = "hero_enter_tournaments_button"
                        )
                    }
                }
            }
        }

        // Quick Access Buttons
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PsychoSectionHeader(title = "Quick Access")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile("Matches", Icons.Outlined.SportsEsports, onNavigateTournaments, Modifier.weight(1f))
                    QuickAccessTile("Teams", Icons.Outlined.Groups, onNavigateTeams, Modifier.weight(1f))
                    QuickAccessTile("Chat", Icons.AutoMirrored.Outlined.Chat, onNavigateChat, Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickAccessTile("Wallet", Icons.Outlined.AccountBalanceWallet, onNavigateWallet, Modifier.weight(1f))
                    QuickAccessTile("Profile", Icons.Outlined.Leaderboard, onNavigateProfile, Modifier.weight(1f))
                    if (isAdmin) {
                        QuickAccessTile("Admin", Icons.Outlined.AdminPanelSettings, onNavigateAdmin, Modifier.weight(1f), highlighted = true)
                    } else {
                        QuickAccessTile("Ranks", Icons.Outlined.EmojiEvents, onNavigateTournaments, Modifier.weight(1f))
                    }
                }
            }
        }

        // Live Matches
        item {
            PsychoSectionHeader(
                title = "Live Matches",
                actionLabel = "All",
                onActionClick = onNavigateTournaments
            )
        }
        if (liveMatches.isEmpty()) {
            item {
                PsychoEmptyState(
                    icon = Icons.Outlined.SportsEsports,
                    title = "No Live Matches Right Now",
                    subtitle = "Check upcoming Free Fire lobbies or ask an admin to launch a match."
                )
            }
        } else {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(liveMatches, key = { it.id }) { match ->
                        LiveMatchCard(match = match, onClick = onNavigateTournaments)
                    }
                }
            }
        }

        // Upcoming Tournaments
        item {
            PsychoSectionHeader(
                title = "Upcoming Tournaments",
                actionLabel = "View All",
                onActionClick = onNavigateTournaments
            )
        }
        if (upcomingMatches.isEmpty()) {
            item {
                PsychoEmptyState(
                    icon = Icons.Outlined.EmojiEvents,
                    title = "No Upcoming Lobbies",
                    subtitle = "New Solo, Duo, Squad & Clash Squad rooms appear here once published.",
                    actionText = if (isAdmin) "Open Admin Panel" else null,
                    onAction = if (isAdmin) onNavigateAdmin else null
                )
            }
        } else {
            items(upcomingMatches.take(3), key = { it.id }) { tournament ->
                UpcomingTournamentRowCard(
                    tournament = tournament,
                    onRegister = { onRegisterTournament(tournament) },
                    onOpen = onNavigateTournaments
                )
            }
        }

        // Top Leaderboard Snapshot
        if (leaderboard.isNotEmpty()) {
            item {
                PsychoSectionHeader(title = "Top Operatives")
            }
            item {
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    leaderboard.take(3).forEachIndexed { index, entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PsychoBadge(text = "#${index + 1}", inverted = index == 0)
                                Column {
                                    Text(entry.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("${entry.roleEnum.label} • ${entry.kills} Kills", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                            }
                            Text("${entry.points} PTS", style = MaterialTheme.typography.labelLarge, color = PureWhite)
                        }
                    }
                }
            }
        }

        // Broadcast Notifications
        if (notifications.isNotEmpty()) {
            item {
                PsychoSectionHeader(title = "Broadcasts")
            }
            items(notifications.take(3), key = { it.id }) { note ->
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(18.dp).padding(top = 2.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(note.title, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                PsychoBadge(text = note.categoryEnum.label)
                            }
                            Text(note.body, style = MaterialTheme.typography.bodySmall, color = SilverText)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(8.dp)) }
    }
}

@Composable
private fun QuickAccessTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    PsychoCard(
        onClick = onClick,
        highlighted = highlighted,
        contentPadding = PaddingValues(vertical = 14.dp, horizontal = 8.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = PureWhite,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = PureWhite,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LiveMatchCard(
    match: Tournament,
    onClick: () -> Unit
) {
    PsychoCard(
        onClick = onClick,
        highlighted = true,
        modifier = Modifier.width(260.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PsychoBadge(text = "LIVE NOW", inverted = true)
            PsychoBadge(text = match.modeEnum.label)
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = match.title,
            style = MaterialTheme.typography.titleMedium,
            color = PureWhite,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "${match.mapName} • ${match.scheduleLabel}",
            style = MaterialTheme.typography.bodySmall,
            color = SilverText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("PRIZE POOL", style = MaterialTheme.typography.labelSmall, color = SilverText)
            Text(formatInr(match.prizePoolPaise), style = MaterialTheme.typography.labelLarge, color = PureWhite)
        }
    }
}

@Composable
private fun UpcomingTournamentRowCard(
    tournament: Tournament,
    onRegister: () -> Unit,
    onOpen: () -> Unit
) {
    val progress = if (tournament.maxSlots <= 0L) 0f
    else (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)

    PsychoCard(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PsychoBadge(text = tournament.modeEnum.label, inverted = true)
                PsychoBadge(text = tournament.mapName)
            }
            Text(
                text = formatInr(tournament.prizePoolPaise),
                style = MaterialTheme.typography.titleMedium,
                color = PureWhite
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(tournament.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
        Text(
            text = "${tournament.scheduleLabel} • Entry ${if (tournament.entryFeePaise == 0L) "FREE" else formatInr(tournament.entryFeePaise)}",
            style = MaterialTheme.typography.bodySmall,
            color = SilverText
        )
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = PureWhite,
            trackColor = CrispBorder
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${tournament.filledSlots}/${tournament.maxSlots} SLOTS",
                style = MaterialTheme.typography.labelSmall,
                color = SilverText
            )
            PsychoPrimaryButton(
                text = "Register",
                onClick = onRegister,
                enabled = tournament.filledSlots < tournament.maxSlots
            )
        }
    }
}
