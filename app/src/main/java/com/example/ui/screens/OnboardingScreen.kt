package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.PlayerProfile
import com.example.data.PlayerRole
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoBrandLogo
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoOutlinedButton
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

@Composable
fun OnboardingScreen(
    initialProfile: PlayerProfile,
    onComplete: (String, String, String, PlayerRole, () -> Unit, (String) -> Unit) -> Unit,
    onSkip: () -> Unit,
    onSignOut: () -> Unit
) {
    var displayName by remember(initialProfile.userId) { mutableStateOf(initialProfile.displayName) }
    var freeFireUid by remember(initialProfile.userId) { mutableStateOf(initialProfile.freeFireUid) }
    var phone by remember(initialProfile.userId) { mutableStateOf(initialProfile.phoneNumber) }
    var selectedRole by remember(initialProfile.userId) { mutableStateOf(initialProfile.roleEnum) }
    var acceptedTerms by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PsychoBrandLogo(size = 36.dp, showWordmark = true)
                PsychoBadge(text = "STEP 2/2", inverted = true)
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "COMPLETE PLAYER SIGN UP",
                    style = MaterialTheme.typography.headlineLarge,
                    color = PureWhite
                )
                Text(
                    text = "Link your Free Fire India UID and combat role to join tournaments, teams, and squad chat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SilverText
                )
            }

            PsychoCard(highlighted = true, modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PsychoTextField(
                        value = displayName,
                        onValueChange = { displayName = it.take(30) },
                        label = "Username / IGN *",
                        placeholder = "Your in-game name",
                        leadingIcon = Icons.Outlined.Person,
                        testTag = "onboarding_ign_input"
                    )
                    PsychoTextField(
                        value = freeFireUid,
                        onValueChange = { freeFireUid = it.filter { ch -> ch.isDigit() }.take(15) },
                        label = "Free Fire India UID *",
                        placeholder = "6–15 digit UID",
                        leadingIcon = Icons.Outlined.Badge,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        testTag = "onboarding_ff_uid_input"
                    )
                    PsychoTextField(
                        value = phone,
                        onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                        label = "Mobile Number (Optional)",
                        placeholder = "+91 98765 43210",
                        leadingIcon = Icons.Outlined.Phone,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        testTag = "onboarding_phone_input"
                    )

                    Text(
                        text = "CHOOSE YOUR MAIN ROLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverText
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PlayerRole.entries.forEach { role ->
                            val active = selectedRole == role
                            Surface(
                                onClick = { selectedRole = role },
                                shape = RoundedCornerShape(6.dp),
                                color = if (active) PureWhite else ObsidianCard,
                                border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_role_${role.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = role.label.uppercase(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (active) VoidBlack else PureWhite
                                        )
                                        Text(
                                            text = role.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (active) VoidBlack.copy(alpha = 0.78f) else SilverText
                                        )
                                    }
                                    if (active) PsychoBadge(text = "SELECTED", inverted = false)
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { acceptedTerms = !acceptedTerms },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Checkbox(
                            checked = acceptedTerms,
                            onCheckedChange = { acceptedTerms = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = PureWhite,
                                checkmarkColor = VoidBlack,
                                uncheckedColor = StrongBorder
                            )
                        )
                        Text(
                            text = "I confirm my UID is accurate and accept fair-play rules.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SilverText
                        )
                    }

                    if (errorMsg != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(VoidBlack, RoundedCornerShape(4.dp))
                                .border(1.dp, PureWhite, RoundedCornerShape(4.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                text = errorMsg.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite
                            )
                        }
                    }

                    PsychoPrimaryButton(
                        text = "Enter Arena",
                        icon = Icons.Outlined.RocketLaunch,
                        loading = saving,
                        onClick = {
                            val cleanName = displayName.trim()
                            val cleanUid = freeFireUid.trim()
                            when {
                                cleanName.length < 2 -> errorMsg = "Enter a valid IGN (at least 2 characters)."
                                cleanUid.length < 6 -> errorMsg = "Enter your Free Fire India UID (6–15 digits)."
                                !acceptedTerms -> errorMsg = "Please accept the fair-play rules."
                                else -> {
                                    errorMsg = null
                                    saving = true
                                    onComplete(
                                        cleanName,
                                        cleanUid,
                                        phone.trim(),
                                        selectedRole,
                                        { saving = false },
                                        { msg ->
                                            saving = false
                                            errorMsg = msg
                                        }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTag = "onboarding_submit_button"
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onSkip, modifier = Modifier.testTag("onboarding_skip_button")) {
                    Text("SKIP FOR NOW", style = MaterialTheme.typography.labelLarge, color = SilverText)
                }
                PsychoOutlinedButton(
                    text = "Switch Account",
                    icon = Icons.AutoMirrored.Outlined.Logout,
                    onClick = onSignOut
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
