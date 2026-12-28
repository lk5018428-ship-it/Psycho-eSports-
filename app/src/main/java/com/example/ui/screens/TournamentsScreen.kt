package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Leaderboard
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LeaderboardEntry
import com.example.data.Tournament
import com.example.data.TournamentMode
import com.example.data.TournamentStatus
import com.example.data.UiState
import com.example.data.formatInr
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoEmptyState
import com.example.ui.components.PsychoOutlinedButton
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.components.PsychoStatBox
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentsScreen(
    tournamentsState: UiState<List<Tournament>>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    onRegisterTournament: (Tournament) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf<TournamentMode?>(null) }
    var selectedTab by remember { mutableStateOf("MATCHES") } // MATCHES | RESULTS | LEADERBOARD
    var detailTournament by remember { mutableStateOf<Tournament?>(null) }

    val allTournaments = (tournamentsState as? UiState.Success)?.data.orEmpty()
    val filtered = allTournaments.filter { t ->
        val modeOk = selectedMode == null || t.modeEnum == selectedMode
        val tabOk = when (selectedTab) {
            "RESULTS" -> t.statusEnum == TournamentStatus.COMPLETED
            else -> t.statusEnum != TournamentStatus.COMPLETED
        }
        modeOk && tabOk
    }
    val leaderboard = (leaderboardState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("TOURNAMENTS", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text("Solo • Duo • Squad • Clash Squad official lobbies.", style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }

        // Section Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("MATCHES" to "Schedule", "RESULTS" to "Results", "LEADERBOARD" to "Leaderboard").forEach { (key, label) ->
                    val active = selectedTab == key
                    Surface(
                        onClick = { selectedTab = key },
                        modifier = Modifier.weight(1f).height(48.dp).testTag("tournament_tab_${key.lowercase()}"),
                        shape = RoundedCornerShape(4.dp),
                        color = if (active) PureWhite else ObsidianCard,
                        border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = label.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) VoidBlack else PureWhite
                            )
                        }
                    }
                }
            }
        }

        if (selectedTab != "LEADERBOARD") {
            // Mode filters
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedMode == null,
                            onClick = { selectedMode = null },
                            label = { Text("ALL MODES", style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureWhite,
                                selectedLabelColor = VoidBlack,
                                containerColor = ObsidianCard,
                                labelColor = PureWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = selectedMode == null,
                                borderColor = StrongBorder,
                                selectedBorderColor = PureWhite
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                    items(TournamentMode.entries) { mode ->
                        val active = selectedMode == mode
                        FilterChip(
                            selected = active,
                            onClick = { selectedMode = if (active) null else mode },
                            label = { Text(mode.label.uppercase(), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PureWhite,
                                selectedLabelColor = VoidBlack,
                                containerColor = ObsidianCard,
                                labelColor = PureWhite
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = active,
                                borderColor = StrongBorder,
                                selectedBorderColor = PureWhite
                            ),
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    PsychoEmptyState(
                        icon = if (selectedTab == "RESULTS") Icons.Outlined.EmojiEvents else Icons.Outlined.SportsEsports,
                        title = if (selectedTab == "RESULTS") "No Published Results Yet" else "No Matching Tournaments",
                        subtitle = "Tournaments created from the Admin Panel appear live across every device."
                    )
                }
            } else {
                items(filtered, key = { it.id }) { tournament ->
                    val progress = if (tournament.maxSlots <= 0L) 0f
                    else (tournament.filledSlots.toFloat() / tournament.maxSlots.toFloat()).coerceIn(0f, 1f)

                    PsychoCard(
                        onClick = { detailTournament = tournament },
                        highlighted = tournament.statusEnum == TournamentStatus.LIVE,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                PsychoBadge(
                                    text = tournament.statusEnum.label,
                                    inverted = tournament.statusEnum == TournamentStatus.LIVE
                                )
                                PsychoBadge(text = tournament.modeEnum.label)
                                PsychoBadge(text = tournament.mapName)
                            }
                            Text(formatInr(tournament.prizePoolPaise), style = MaterialTheme.typography.titleMedium, color = PureWhite)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(tournament.title, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        Text(
                            text = tournament.scheduleLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverText
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PsychoStatBox("Entry", if (tournament.entryFeePaise == 0L) "FREE" else formatInr(tournament.entryFeePaise), Modifier.weight(1f))
                            PsychoStatBox("Slots", "${tournament.filledSlots}/${tournament.maxSlots}", Modifier.weight(1f))
                            PsychoStatBox("Mode", tournament.modeEnum.label.uppercase(), Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = PureWhite,
                            trackColor = CrispBorder
                        )
                        if (tournament.winnerName.isNotBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "CHAMPION: ${tournament.winnerName.uppercase()}",
                                style = MaterialTheme.typography.labelLarge,
                                color = PureWhite
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            PsychoOutlinedButton(
                                text = "Details",
                                onClick = { detailTournament = tournament },
                                modifier = Modifier.weight(1f)
                            )
                            if (tournament.statusEnum == TournamentStatus.UPCOMING) {
                                PsychoPrimaryButton(
                                    text = if (tournament.filledSlots >= tournament.maxSlots) "Full" else "Register",
                                    onClick = { onRegisterTournament(tournament) },
                                    enabled = tournament.filledSlots < tournament.maxSlots,
                                    modifier = Modifier.weight(1f),
                                    testTag = "register_tournament_${tournament.id}"
                                )
                            }
                        }
                    }
                }
            }
        } else {
            item { PsychoSectionHeader(title = "Global Standings") }
            if (leaderboard.isEmpty()) {
                item {
                    PsychoEmptyState(
                        icon = Icons.Outlined.Leaderboard,
                        title = "Leaderboard Empty",
                        subtitle = "Official rankings publish after tournament matches conclude."
                    )
                }
            } else {
                items(leaderboard.indices.toList()) { idx ->
                    val entry = leaderboard[idx]
                    PsychoCard(highlighted = idx < 3, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PsychoBadge(text = "#${idx + 1}", inverted = idx == 0)
                                Column {
                                    Text(entry.displayName, style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                    Text(
                                        text = "${entry.roleEnum.label} • ${entry.teamName.ifBlank { "Free Agent" }} • UID ${entry.freeFireUid.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SilverText
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("${entry.points} PTS", style = MaterialTheme.typography.titleMedium, color = PureWhite)
                                Text("${entry.wins}W • ${entry.kills}K", style = MaterialTheme.typography.labelSmall, color = SilverText)
                            }
                        }
                    }
                }
            }
        }
    }

    val selected = detailTournament
    if (selected != null) {
        ModalBottomSheet(
            onDismissRequest = { detailTournament = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = ObsidianCard,
            contentColor = PureWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PsychoBadge(text = selected.statusEnum.label, inverted = true)
                    PsychoBadge(text = selected.modeEnum.label)
                    PsychoBadge(text = selected.mapName)
                }
                Text(selected.title, style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                Text("Schedule: ${selected.scheduleLabel}", style = MaterialTheme.typography.bodyMedium, color = SilverText)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    PsychoStatBox("Prize Pool", formatInr(selected.prizePoolPaise), Modifier.weight(1f))
                    PsychoStatBox("Entry", if (selected.entryFeePaise == 0L) "FREE" else formatInr(selected.entryFeePaise), Modifier.weight(1f))
                    PsychoStatBox("Slots", "${selected.filledSlots}/${selected.maxSlots}", Modifier.weight(1f))
                }
                if (selected.roomInfo.isNotBlank()) {
                    PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Text("ROOM CREDENTIALS", style = MaterialTheme.typography.labelSmall, color = SilverText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(selected.roomInfo, style = MaterialTheme.typography.labelMedium, color = PureWhite)
                    }
                }
                if (selected.rulesSummary.isNotBlank()) {
                    PsychoCard(modifier = Modifier.fillMaxWidth()) {
                        Text("MATCH RULES", style = MaterialTheme.typography.labelSmall, color = SilverText)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(selected.rulesSummary, style = MaterialTheme.typography.bodySmall, color = PureWhite)
                    }
                }
                if (selected.winnerName.isNotBlank()) {
                    PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                        Text("OFFICIAL WINNER", style = MaterialTheme.typography.labelSmall, color = SilverText)
                        Text(selected.winnerName, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                    }
                }
                if (selected.statusEnum == TournamentStatus.UPCOMING) {
                    PsychoPrimaryButton(
                        text = "Confirm Registration",
                        onClick = {
                            onRegisterTournament(selected)
                            detailTournament = null
                        },
                        enabled = selected.filledSlots < selected.maxSlots,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
