package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.NotificationCategory
import com.example.data.PlayerProfile
import com.example.data.ReportItem
import com.example.data.ReportStatus
import com.example.data.Tournament
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.WalletTransaction
import com.example.data.WalletTxStatus
import com.example.data.formatInr
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoEmptyState
import com.example.ui.components.PsychoOutlinedButton
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

private enum class AdminTab(val label: String) {
    TOURNAMENTS("Tournaments"),
    WALLET("Wallet"),
    PLAYERS("Players"),
    REPORTS("Reports"),
    ALERTS("Alerts")
}

@Composable
fun AdminScreen(
    tournamentsState: UiState<List<Tournament>>,
    adminTransactionsState: UiState<List<WalletTransaction>>,
    adminUsersState: UiState<List<PlayerProfile>>,
    adminReportsState: UiState<List<ReportItem>>,
    onBack: () -> Unit,
    onCreateTournament: (String, TournamentMode, String, TournamentStatus, Long, Long, Long, String, String, String) -> Unit,
    onUpdateTournamentResult: (String, String, TournamentStatus, String) -> Unit,
    onProcessWallet: (WalletTransaction, Boolean, String) -> Unit,
    onUpdateReport: (String, ReportStatus) -> Unit,
    onBroadcastNotification: (String, String, NotificationCategory) -> Unit,
    onToggleBan: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(AdminTab.TOURNAMENTS) }
    var showCreateTournament by remember { mutableStateOf(false) }
    var editingTournament by remember { mutableStateOf<Tournament?>(null) }

    val tournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val transactions = (adminTransactionsState as? UiState.Success)?.data.orEmpty()
    val players = (adminUsersState as? UiState.Success)?.data.orEmpty()
    val reports = (adminReportsState as? UiState.Success)?.data.orEmpty()

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = PureWhite)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("ADMIN PANEL", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text("Control center • PSYCHO eSports", style = MaterialTheme.typography.labelSmall, color = SilverText)
            }
            PsychoBadge(text = "ROOT", inverted = true)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminTab.entries) { tab ->
                val active = activeTab == tab
                Surface(
                    onClick = { activeTab = tab },
                    shape = RoundedCornerShape(4.dp),
                    color = if (active) PureWhite else ObsidianCard,
                    border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (active) VoidBlack else PureWhite
                        )
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (activeTab) {
                AdminTab.TOURNAMENTS -> {
                    item {
                        PsychoPrimaryButton(
                            text = "Publish Tournament",
                            icon = Icons.Outlined.Add,
                            onClick = { showCreateTournament = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    items(tournaments, key = { it.id }) { t ->
                        PsychoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PsychoBadge(text = t.statusEnum.label, inverted = t.statusEnum == TournamentStatus.LIVE)
                                Text(formatInr(t.prizePoolPaise), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(t.title, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("${t.modeEnum.label} • ${t.filledSlots}/${t.maxSlots} slots", style = MaterialTheme.typography.bodySmall, color = SilverText)
                            Spacer(modifier = Modifier.height(8.dp))
                            PsychoOutlinedButton(
                                text = "Update Status / Result",
                                onClick = { editingTournament = t },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                AdminTab.WALLET -> {
                    val pending = transactions.filter { it.statusEnum == WalletTxStatus.PENDING_VERIFICATION }
                    item { PsychoSectionHeader(title = "Pending Verification (${pending.size})") }
                    if (pending.isEmpty()) {
                        item {
                            PsychoEmptyState(
                                icon = Icons.Outlined.Notifications,
                                title = "All Caught Up",
                                subtitle = "No pending UPI deposit or withdrawal requests."
                            )
                        }
                    } else {
                        items(pending, key = { it.id }) { tx ->
                            PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${tx.displayName} • ${tx.typeEnum.label}", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text(formatInr(tx.amountPaise), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                }
                                Text("UPI: ${tx.upiId} • UTR: ${tx.referenceId.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PsychoOutlinedButton(
                                        text = "Reject",
                                        onClick = { onProcessWallet(tx, false, "Verification failed") },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PsychoPrimaryButton(
                                        text = "Approve",
                                        onClick = { onProcessWallet(tx, true, "UPI payment verified") },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                AdminTab.PLAYERS -> {
                    item { PsychoSectionHeader(title = "Registered Players (${players.size})") }
                    items(players, key = { it.userId }) { p ->
                        PsychoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("${p.roleEnum.label} • FF UID ${p.freeFireUid.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                                PsychoOutlinedButton(
                                    text = if (p.banned) "Unban" else "Ban",
                                    onClick = { onToggleBan(p.userId, !p.banned) }
                                )
                            }
                        }
                    }
                }

                AdminTab.REPORTS -> {
                    item { PsychoSectionHeader(title = "Moderation Queue (${reports.size})") }
                    items(reports, key = { it.id }) { rep ->
                        PsychoCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                PsychoBadge(text = rep.targetTypeEnum.label, inverted = true)
                                PsychoBadge(text = rep.statusEnum.label)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(rep.targetLabel, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                            Text("By ${rep.reporterName}: ${rep.reason}", style = MaterialTheme.typography.bodySmall, color = SilverText)
                            if (rep.statusEnum == ReportStatus.OPEN) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    PsychoOutlinedButton(
                                        text = "Dismiss",
                                        onClick = { onUpdateReport(rep.id, ReportStatus.DISMISSED) },
                                        modifier = Modifier.weight(1f)
                                    )
                                    PsychoPrimaryButton(
                                        text = "Resolve",
                                        onClick = { onUpdateReport(rep.id, ReportStatus.RESOLVED) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }

                AdminTab.ALERTS -> {
                    item {
                        var title by remember { mutableStateOf("") }
                        var body by remember { mutableStateOf("") }
                        var cat by remember { mutableStateOf(NotificationCategory.TOURNAMENT) }
                        PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("BROADCAST ANNOUNCEMENT", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    NotificationCategory.entries.forEach { c ->
                                        val active = cat == c
                                        Surface(
                                            onClick = { cat = c },
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (active) PureWhite else VoidBlack,
                                            border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder)
                                        ) {
                                            Text(
                                                text = c.label.uppercase(),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) VoidBlack else PureWhite,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }
                                PsychoTextField(value = title, onValueChange = { title = it }, label = "Headline")
                                PsychoTextField(value = body, onValueChange = { body = it }, label = "Message", singleLine = false, maxLines = 3)
                                PsychoPrimaryButton(
                                    text = "Broadcast to All Players",
                                    onClick = {
                                        onBroadcastNotification(title, body, cat)
                                        title = ""
                                        body = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateTournament) {
        var title by remember { mutableStateOf("") }
        var mapName by remember { mutableStateOf("Bermuda") }
        var mode by remember { mutableStateOf(TournamentMode.SQUAD) }
        var entry by remember { mutableStateOf("0") }
        var prize by remember { mutableStateOf("5000") }
        var slots by remember { mutableStateOf("48") }
        var schedule by remember { mutableStateOf("Tonight • 9:00 PM IST") }
        var roomInfo by remember { mutableStateOf("") }
        var rules by remember { mutableStateOf("No emulators. Standard Free Fire India scoring.") }

        AlertDialog(
            onDismissRequest = { showCreateTournament = false },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = { Text("NEW TOURNAMENT", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PsychoTextField(value = title, onValueChange = { title = it }, label = "Title")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(TournamentMode.entries) { m ->
                            val active = mode == m
                            Surface(
                                onClick = { mode = m },
                                shape = RoundedCornerShape(4.dp),
                                color = if (active) PureWhite else VoidBlack,
                                border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder)
                            ) {
                                Text(
                                    text = m.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) VoidBlack else PureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PsychoTextField(value = entry, onValueChange = { entry = it.filter { c -> c.isDigit() } }, label = "Entry ₹", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        PsychoTextField(value = prize, onValueChange = { prize = it.filter { c -> c.isDigit() } }, label = "Prize ₹", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        PsychoTextField(value = slots, onValueChange = { slots = it.filter { c -> c.isDigit() } }, label = "Slots", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    PsychoTextField(value = mapName, onValueChange = { mapName = it }, label = "Map")
                    PsychoTextField(value = schedule, onValueChange = { schedule = it }, label = "Schedule")
                    PsychoTextField(value = roomInfo, onValueChange = { roomInfo = it }, label = "Room ID / Pass")
                    PsychoTextField(value = rules, onValueChange = { rules = it }, label = "Rules")
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Publish",
                    onClick = {
                        onCreateTournament(
                            title,
                            mode,
                            mapName,
                            TournamentStatus.UPCOMING,
                            entry.toLongOrNull() ?: 0L,
                            prize.toLongOrNull() ?: 0L,
                            slots.toLongOrNull() ?: 48L,
                            schedule,
                            roomInfo,
                            rules
                        )
                        showCreateTournament = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateTournament = false }) { Text("CANCEL", color = SilverText) }
            }
        )
    }

    val editTarget = editingTournament
    if (editTarget != null) {
        var winner by remember { mutableStateOf(editTarget.winnerName) }
        var roomInfo by remember { mutableStateOf(editTarget.roomInfo) }
        var status by remember { mutableStateOf(editTarget.statusEnum) }

        AlertDialog(
            onDismissRequest = { editingTournament = null },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = { Text("UPDATE MATCH", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TournamentStatus.entries.forEach { s ->
                            val active = status == s
                            Surface(
                                onClick = { status = s },
                                shape = RoundedCornerShape(4.dp),
                                color = if (active) PureWhite else VoidBlack,
                                border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder)
                            ) {
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) VoidBlack else PureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    PsychoTextField(value = roomInfo, onValueChange = { roomInfo = it }, label = "Room ID & Password")
                    PsychoTextField(value = winner, onValueChange = { winner = it }, label = "Winner Squad / Player")
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Save",
                    onClick = {
                        onUpdateTournamentResult(editTarget.id, winner, status, roomInfo)
                        editingTournament = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { editingTournament = null }) { Text("CANCEL", color = SilverText) }
            }
        )
    }
}
