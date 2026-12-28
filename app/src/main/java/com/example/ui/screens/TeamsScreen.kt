package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.PlayerRole
import com.example.data.PublicPlayerCard
import com.example.data.Team
import com.example.data.TeamJoinRequest
import com.example.data.TeamMember
import com.example.data.TeamVisibility
import com.example.data.UiState
import com.example.ui.components.PsychoAvatar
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

@Composable
fun TeamsScreen(
    currentUserId: String,
    myTeamsState: UiState<List<Team>>,
    publicTeamsState: UiState<List<Team>>,
    teamMembersState: UiState<List<TeamMember>>,
    teamRequestsState: UiState<List<TeamJoinRequest>>,
    directoryState: UiState<List<PublicPlayerCard>>,
    onSelectTeamForManagement: (String?) -> Unit,
    onCreateTeam: (String, String, String, TeamVisibility) -> Unit,
    onJoinPublicTeam: (Team) -> Unit,
    onRequestJoinTeam: (Team, String) -> Unit,
    onReviewRequest: (Team, TeamJoinRequest, Boolean) -> Unit,
    onInvitePlayer: (Team, PublicPlayerCard) -> Unit,
    onRemoveMember: (Team, String) -> Unit,
    onUpdateMemberRole: (String, String, PlayerRole) -> Unit,
    onOpenTeamChat: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val myTeams = (myTeamsState as? UiState.Success)?.data.orEmpty()
    val activeTeam = myTeams.firstOrNull()
    val publicTeams = (publicTeamsState as? UiState.Success)?.data.orEmpty()
    val members = (teamMembersState as? UiState.Success)?.data.orEmpty()
    val joinRequests = (teamRequestsState as? UiState.Success)?.data.orEmpty()
    val directory = (directoryState as? UiState.Success)?.data.orEmpty()

    var showCreateDialog by remember { mutableStateOf(false) }
    var showInviteDialog by remember { mutableStateOf(false) }
    var requestDialogTeam by remember { mutableStateOf<Team?>(null) }

    LaunchedEffect(activeTeam?.id) {
        onSelectTeamForManagement(activeTeam?.id)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("TEAMS", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                    Text("Create, recruit & manage Free Fire squads.", style = MaterialTheme.typography.bodySmall, color = SilverText)
                }
                PsychoPrimaryButton(
                    text = "Create",
                    icon = Icons.Outlined.Add,
                    onClick = { showCreateDialog = true },
                    testTag = "create_team_button"
                )
            }
        }

        // My Active Team
        if (activeTeam != null) {
            val isCaptain = activeTeam.captainId == currentUserId
            item {
                PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PsychoBadge(text = activeTeam.tag, inverted = true)
                            PsychoBadge(text = activeTeam.visibilityEnum.label)
                            if (isCaptain) PsychoBadge(text = "CAPTAIN")
                        }
                        Text(
                            text = activeTeam.teamCode,
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(activeTeam.name, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                    if (activeTeam.description.isNotBlank()) {
                        Text(activeTeam.description, style = MaterialTheme.typography.bodySmall, color = SilverText)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PsychoPrimaryButton(
                            text = "Team Chat",
                            icon = Icons.AutoMirrored.Outlined.Chat,
                            onClick = { onOpenTeamChat("team_${activeTeam.id}") },
                            modifier = Modifier.weight(1f)
                        )
                        if (isCaptain) {
                            PsychoOutlinedButton(
                                text = "Invite",
                                icon = Icons.Outlined.PersonAdd,
                                onClick = { showInviteDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Pending Join Requests (Captain only)
            if (isCaptain && joinRequests.isNotEmpty()) {
                item { PsychoSectionHeader(title = "Join Requests (${joinRequests.size})") }
                items(joinRequests, key = { it.id }) { req ->
                    PsychoCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.displayName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text(
                                    text = "${req.roleEnum.label} • FF UID ${req.freeFireUid.ifBlank { "—" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverText
                                )
                                if (req.message.isNotBlank()) {
                                    Text("\"${req.message}\"", style = MaterialTheme.typography.bodySmall, color = SilverText)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PsychoOutlinedButton(
                                text = "Reject",
                                onClick = { onReviewRequest(activeTeam, req, false) },
                                modifier = Modifier.weight(1f)
                            )
                            PsychoPrimaryButton(
                                text = "Approve",
                                onClick = { onReviewRequest(activeTeam, req, true) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Roster Members
            item { PsychoSectionHeader(title = "Squad Roster (${members.size}/12)") }
            items(members, key = { it.userId }) { member ->
                var roleMenuExpanded by remember { mutableStateOf(false) }
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PsychoAvatar(size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(member.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("FF UID: ${member.freeFireUid.ifBlank { "—" }}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                        }
                        PsychoBadge(text = member.roleEnum.label, inverted = member.userId == activeTeam.captainId)
                        if (isCaptain && member.userId != activeTeam.captainId) {
                            TextButton(onClick = { roleMenuExpanded = true }) {
                                Text("ROLE", style = MaterialTheme.typography.labelSmall, color = PureWhite)
                            }
                            DropdownMenu(
                                expanded = roleMenuExpanded,
                                onDismissRequest = { roleMenuExpanded = false },
                                containerColor = ObsidianCard
                            ) {
                                PlayerRole.entries.forEach { role ->
                                    DropdownMenuItem(
                                        text = { Text(role.label, color = PureWhite) },
                                        onClick = {
                                            roleMenuExpanded = false
                                            onUpdateMemberRole(activeTeam.id, member.userId, role)
                                        }
                                    )
                                }
                            }
                            IconButton(onClick = { onRemoveMember(activeTeam, member.userId) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove ${member.displayName}",
                                    tint = PureWhite
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item {
                PsychoEmptyState(
                    icon = Icons.Outlined.Groups,
                    title = "You're a Free Agent",
                    subtitle = "Create your own squad with a custom Team ID or join an open roster below.",
                    actionText = "Create Squad",
                    onAction = { showCreateDialog = true }
                )
            }
        }

        // Public Teams Directory
        item { PsychoSectionHeader(title = "Public Squads") }
        val browseTeams = publicTeams.filter { it.id != activeTeam?.id }
        if (browseTeams.isEmpty()) {
            item {
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No other public squads listed yet. Create one to get started.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SilverText
                    )
                }
            }
        } else {
            items(browseTeams, key = { it.id }) { team ->
                val alreadyMember = currentUserId in team.memberUids
                PsychoCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PsychoBadge(text = team.tag, inverted = true)
                            PsychoBadge(text = team.teamCode)
                        }
                        Text("${team.memberCount}/12", style = MaterialTheme.typography.labelMedium, color = SilverText)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(team.name, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                    Text("Captain: ${team.captainName} • ${team.wins} Wins", style = MaterialTheme.typography.bodySmall, color = SilverText)
                    Spacer(modifier = Modifier.height(10.dp))
                    if (!alreadyMember) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            PsychoOutlinedButton(
                                text = "Request",
                                onClick = { requestDialogTeam = team },
                                modifier = Modifier.weight(1f)
                            )
                            PsychoPrimaryButton(
                                text = "Join",
                                onClick = { onJoinPublicTeam(team) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    } else {
                        PsychoBadge(text = "JOINED", inverted = true)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var tag by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var isPrivate by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            textContentColor = PureWhite,
            title = { Text("CREATE SQUAD", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PsychoTextField(value = name, onValueChange = { name = it }, label = "Team Name", placeholder = "e.g. Psycho Dominators")
                    PsychoTextField(value = tag, onValueChange = { tag = it.take(6) }, label = "Tag (2–6 chars)", placeholder = "PSY")
                    PsychoTextField(value = description, onValueChange = { description = it }, label = "Bio", singleLine = false, maxLines = 2)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Private Team", style = MaterialTheme.typography.titleSmall, color = PureWhite)
                            Text("Requires captain approval", style = MaterialTheme.typography.labelSmall, color = SilverText)
                        }
                        Switch(
                            checked = isPrivate,
                            onCheckedChange = { isPrivate = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = VoidBlack,
                                checkedTrackColor = PureWhite,
                                uncheckedThumbColor = PureWhite,
                                uncheckedTrackColor = StrongBorder
                            )
                        )
                    }
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Create",
                    onClick = {
                        onCreateTeam(
                            name,
                            tag,
                            description,
                            if (isPrivate) TeamVisibility.PRIVATE else TeamVisibility.PUBLIC
                        )
                        showCreateDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("CANCEL", color = SilverText)
                }
            }
        )
    }

    if (showInviteDialog && activeTeam != null) {
        val candidates = directory.filter { it.userId !in activeTeam.memberUids }
        AlertDialog(
            onDismissRequest = { showInviteDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = { Text("INVITE PLAYERS", style = MaterialTheme.typography.titleLarge) },
            text = {
                if (candidates.isEmpty()) {
                    Text("No available players found in the directory yet.", style = MaterialTheme.typography.bodySmall, color = SilverText)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        candidates.take(8).forEach { player ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(player.displayName, style = MaterialTheme.typography.titleSmall, color = PureWhite)
                                    Text("${player.roleEnum.label} • ${player.freeFireUid.ifBlank { "No UID" }}", style = MaterialTheme.typography.labelSmall, color = SilverText)
                                }
                                TextButton(onClick = {
                                    onInvitePlayer(activeTeam, player)
                                    showInviteDialog = false
                                }) {
                                    Text("ADD", color = PureWhite, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showInviteDialog = false }) { Text("DONE", color = PureWhite) }
            }
        )
    }

    val reqTarget = requestDialogTeam
    if (reqTarget != null) {
        var note by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { requestDialogTeam = null },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = { Text("REQUEST TO JOIN", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sending request to ${reqTarget.name} captain.", style = MaterialTheme.typography.bodySmall, color = SilverText)
                    PsychoTextField(value = note, onValueChange = { note = it }, label = "Message (optional)", singleLine = false, maxLines = 2)
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Send",
                    onClick = {
                        onRequestJoinTeam(reqTarget, note)
                        requestDialogTeam = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { requestDialogTeam = null }) { Text("CANCEL", color = SilverText) }
            }
        )
    }
}
