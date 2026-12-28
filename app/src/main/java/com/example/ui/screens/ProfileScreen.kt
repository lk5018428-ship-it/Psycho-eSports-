package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.example.data.PlayerProfile
import com.example.data.PlayerRole
import com.example.data.ReportTargetType
import com.example.data.UiState
import com.example.ui.components.PsychoAvatar
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoOutlinedButton
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoSectionHeader
import com.example.ui.components.PsychoStatBox
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack
import java.util.Locale

@Composable
fun ProfileScreen(
    profileState: UiState<PlayerProfile?>,
    isAdmin: Boolean,
    onSaveProfile: (String, String, String, PlayerRole, String?) -> Unit,
    onSubmitReport: (ReportTargetType, String, String) -> Unit,
    onOpenWallet: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf("") }
    var freeFireUid by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(PlayerRole.RUSHER) }
    var pickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.userId, profile?.displayName, profile?.freeFireUid, profile?.phoneNumber, profile?.mainRole) {
        if (profile != null) {
            displayName = profile.displayName
            freeFireUid = profile.freeFireUid
            phone = profile.phoneNumber
            selectedRole = profile.roleEnum
        }
    }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pickedPhotoUri = uri
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 760.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text("PROFILE", style = MaterialTheme.typography.headlineLarge, color = PureWhite)
                Text("Free Fire identity, combat role, stats & achievements.", style = MaterialTheme.typography.bodySmall, color = SilverText)
            }
        }

        // Identity Hero
        item {
            PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    PsychoAvatar(
                        model = pickedPhotoUri ?: profile?.avatarUrl,
                        size = 72.dp,
                        online = true,
                        modifier = Modifier.clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(profile?.displayName ?: "OPERATOR", style = MaterialTheme.typography.headlineMedium, color = PureWhite)
                        Text(profile?.email.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SilverText)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PsychoBadge(text = selectedRole.label, inverted = true)
                            if (!profile?.teamName.isNullOrBlank()) {
                                PsychoBadge(text = profile?.teamName.orEmpty())
                            }
                            if (isAdmin) {
                                PsychoBadge(text = "ADMIN", inverted = true)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                PsychoOutlinedButton(
                    text = "Select Photo",
                    icon = Icons.Outlined.CameraAlt,
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Match Stats & Win Rate
        item { PsychoSectionHeader(title = "Combat Statistics") }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PsychoStatBox("Matches", "${profile?.matchesPlayed ?: 0}", Modifier.weight(1f))
                PsychoStatBox("Wins", "${profile?.wins ?: 0}", Modifier.weight(1f))
                PsychoStatBox("Kills", "${profile?.kills ?: 0}", Modifier.weight(1f))
                PsychoStatBox(
                    "Win Rate",
                    String.format(Locale.US, "%.0f%%", profile?.winRatePercent ?: 0.0),
                    Modifier.weight(1f)
                )
            }
        }

        // Role Selector
        item { PsychoSectionHeader(title = "Select Free Fire Role") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PlayerRole.entries.forEach { role ->
                    val active = selectedRole == role
                    Surface(
                        onClick = { selectedRole = role },
                        shape = RoundedCornerShape(6.dp),
                        color = if (active) PureWhite else ObsidianCard,
                        border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder),
                        modifier = Modifier.fillMaxWidth().testTag("role_option_${role.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = role.label.uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) VoidBlack else PureWhite
                                )
                                Text(
                                    text = role.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (active) VoidBlack.copy(alpha = 0.78f) else SilverText
                                )
                            }
                            if (active) {
                                PsychoBadge(text = "ACTIVE", inverted = false)
                            }
                        }
                    }
                }
            }
        }

        // Editable Profile Details
        item { PsychoSectionHeader(title = "Player Details") }
        item {
            PsychoCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PsychoTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = "Username / IGN",
                        placeholder = "Your in-game name"
                    )
                    PsychoTextField(
                        value = freeFireUid,
                        onValueChange = { freeFireUid = it.filter { ch -> ch.isDigit() }.take(15) },
                        label = "Free Fire India UID",
                        placeholder = "e.g. 1234567890"
                    )
                    PsychoTextField(
                        value = phone,
                        onValueChange = { phone = it.take(16) },
                        label = "Mobile Number (Optional)",
                        placeholder = "+91 XXXXX XXXXX"
                    )
                    PsychoPrimaryButton(
                        text = "Save Profile",
                        icon = Icons.Outlined.Save,
                        onClick = {
                            onSaveProfile(displayName, freeFireUid, phone, selectedRole, null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "save_profile_button"
                    )
                }
            }
        }

        // Achievements
        item { PsychoSectionHeader(title = "Achievements") }
        item {
            val achievements = profile?.achievements.orEmpty().ifEmpty { listOf("Verified Recruit") }
            PsychoCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    achievements.take(3).forEach { badge ->
                        PsychoBadge(text = badge, inverted = true)
                    }
                }
            }
        }

        // Wallet shortcut
        item {
            PsychoOutlinedButton(
                text = "Open Wallet & Ledger",
                icon = Icons.Outlined.AccountBalanceWallet,
                onClick = onOpenWallet,
                modifier = Modifier.fillMaxWidth(),
                testTag = "profile_open_wallet_button"
            )
        }

        // Admin Panel Entry (visible for Admins only)
        if (isAdmin) {
            item {
                PsychoPrimaryButton(
                    text = "Open Admin Panel",
                    icon = Icons.Outlined.AdminPanelSettings,
                    onClick = onOpenAdmin,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "open_admin_panel_button"
                )
            }
        }

        // Report & Sign Out
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PsychoOutlinedButton(
                    text = "Report Issue",
                    icon = Icons.Outlined.Flag,
                    onClick = { showReportDialog = true },
                    modifier = Modifier.weight(1f)
                )
                PsychoOutlinedButton(
                    text = "Sign Out",
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    onClick = onSignOut,
                    modifier = Modifier.weight(1f),
                    testTag = "sign_out_button"
                )
            }
        }
        item { Spacer(modifier = Modifier.height(10.dp)) }
    }

    if (showReportDialog) {
        var targetType by remember { mutableStateOf(ReportTargetType.PLAYER) }
        var targetLabel by remember { mutableStateOf("") }
        var reason by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = ObsidianCard,
            titleContentColor = PureWhite,
            title = { Text("SUBMIT REPORT", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ReportTargetType.entries.forEach { t ->
                            val active = targetType == t
                            Surface(
                                onClick = { targetType = t },
                                shape = RoundedCornerShape(4.dp),
                                color = if (active) PureWhite else VoidBlack,
                                border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder)
                            ) {
                                Text(
                                    text = t.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) VoidBlack else PureWhite,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                    PsychoTextField(value = targetLabel, onValueChange = { targetLabel = it }, label = "Target Name / UID")
                    PsychoTextField(value = reason, onValueChange = { reason = it }, label = "Reason", singleLine = false, maxLines = 3)
                }
            },
            confirmButton = {
                PsychoPrimaryButton(
                    text = "Send Report",
                    onClick = {
                        onSubmitReport(targetType, targetLabel, reason)
                        showReportDialog = false
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("CANCEL", color = SilverText) }
            }
        )
    }
}
