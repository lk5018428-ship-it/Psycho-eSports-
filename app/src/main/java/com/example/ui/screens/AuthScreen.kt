package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.R
import com.example.data.PendingSignupData
import com.example.data.PlayerRole
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.ui.components.PsychoBadge
import com.example.ui.components.PsychoCard
import com.example.ui.components.PsychoPrimaryButton
import com.example.ui.components.PsychoTextField
import com.example.ui.theme.CrispBorder
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.ObsidianCard
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SilverText
import com.example.ui.theme.StrongBorder
import com.example.ui.theme.VoidBlack

private enum class AuthMode(val label: String) {
    SIGN_IN("Sign In"),
    SIGN_UP("Create Account")
}

@Composable
fun AuthScreen(
    onAuthSuccess: (PendingSignupData?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var mode by remember { mutableStateOf(AuthMode.SIGN_IN) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Create Account registration fields (applied immediately upon Google Sign-In)
    var gamerName by remember { mutableStateOf("") }
    var freeFireUid by remember { mutableStateOf("") }
    var mobileNumber by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf(PlayerRole.RUSHER) }
    var acceptedRules by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { onAuthSuccess(null) },
            onUnauthenticated = { /* Stay on AuthScreen */ },
            scope = scope
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_auth_hero_1798473710542)
    } else null
    val logoPreview = if (LocalInspectionMode.current) {
        painterResource(R.drawable.psycho_launcher_icon_1798473709075)
    } else null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        AsyncImage(
            model = R.drawable.img_auth_hero_1798473710542,
            contentDescription = "Psycho eSports Arena Background",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.65f),
                            MatteBlack.copy(alpha = 0.88f),
                            VoidBlack
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Spacer(modifier = Modifier.height(6.dp))

            // Brand Header
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AsyncImage(
                    model = R.drawable.psycho_launcher_icon_1798473709075,
                    contentDescription = "Psycho eSports Crest",
                    placeholder = logoPreview,
                    error = logoPreview,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(76.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .border(2.dp, PureWhite, RoundedCornerShape(14.dp))
                )
                Spacer(modifier = Modifier.height(14.dp))
                PsychoBadge(text = "Free Fire India • Official Arena", inverted = true)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "PSYCHO eSPORTS",
                    style = MaterialTheme.typography.displayMedium,
                    color = PureWhite,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "DOMINATE THE LOBBY. ZERO EXCUSES.",
                    style = MaterialTheme.typography.labelMedium,
                    color = SilverText,
                    textAlign = TextAlign.Center
                )
            }

            // Mode Switcher (Sign In / Create Account)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AuthMode.entries.forEach { tab ->
                    val active = mode == tab
                    Surface(
                        onClick = {
                            mode = tab
                            errorMessage = null
                        },
                        shape = RoundedCornerShape(4.dp),
                        color = if (active) PureWhite else ObsidianCard,
                        border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_tab_${tab.name.lowercase()}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) VoidBlack else PureWhite
                            )
                        }
                    }
                }
            }

            // Auth Card
            PsychoCard(
                highlighted = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
            ) {
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "auth_mode_transition"
                ) { currentMode ->
                    if (currentMode == AuthMode.SIGN_IN) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = "RETURNING OPERATOR",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Sign in with Google to restore your Free Fire UID, squad roster, live chats, tournaments, and verified wallet ledger.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText
                            )
                            PsychoPrimaryButton(
                                text = "Sign in with Google",
                                onClick = {
                                    errorMessage = null
                                    isLoading = true
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess(null)
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            errorMessage = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLoading = false }
                                    )
                                },
                                loading = isLoading,
                                icon = Icons.Outlined.Shield,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "google_sign_in_button"
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "NEW PLAYER REGISTRATION",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite
                            )
                            Text(
                                text = "Fill in your Free Fire India profile details, then link your Google account to create your verified player card.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SilverText
                            )

                            PsychoTextField(
                                value = gamerName,
                                onValueChange = { gamerName = it.take(30) },
                                label = "Username / IGN *",
                                placeholder = "e.g. PsychoVortex",
                                leadingIcon = Icons.Outlined.Person,
                                testTag = "signup_ign_input"
                            )

                            PsychoTextField(
                                value = freeFireUid,
                                onValueChange = { freeFireUid = it.filter { ch -> ch.isDigit() }.take(15) },
                                label = "Free Fire India UID *",
                                placeholder = "6–15 digit UID",
                                leadingIcon = Icons.Outlined.Badge,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                testTag = "signup_ff_uid_input"
                            )

                            PsychoTextField(
                                value = mobileNumber,
                                onValueChange = { mobileNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                                label = "Mobile Number (Optional)",
                                placeholder = "+91 98765 43210",
                                leadingIcon = Icons.Outlined.Phone,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                testTag = "signup_phone_input"
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "SELECT MAIN ROLE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverText
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PlayerRole.entries) { role ->
                                        val active = selectedRole == role
                                        Surface(
                                            onClick = { selectedRole = role },
                                            shape = RoundedCornerShape(4.dp),
                                            color = if (active) PureWhite else VoidBlack,
                                            border = BorderStroke(1.dp, if (active) PureWhite else StrongBorder),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("signup_role_${role.name.lowercase()}")
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = role.label.uppercase(),
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (active) VoidBlack else PureWhite
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = selectedRole.tagline,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SilverText
                                )
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { acceptedRules = !acceptedRules }
                                    .padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Checkbox(
                                    checked = acceptedRules,
                                    onCheckedChange = { acceptedRules = it },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = PureWhite,
                                        checkmarkColor = VoidBlack,
                                        uncheckedColor = StrongBorder
                                    )
                                )
                                Text(
                                    text = "I agree to fair-play rules (no hacks, no emulators).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SilverText
                                )
                            }

                            PsychoPrimaryButton(
                                text = "Create Account with Google",
                                onClick = {
                                    val cleanName = gamerName.trim()
                                    val cleanUid = freeFireUid.trim()
                                    val cleanPhone = mobileNumber.trim()
                                    when {
                                        cleanName.length < 2 -> {
                                            errorMessage = "Enter a valid IGN / Username (at least 2 characters)."
                                        }
                                        cleanUid.length < 6 -> {
                                            errorMessage = "Enter your Free Fire India UID (6–15 digits)."
                                        }
                                        !acceptedRules -> {
                                            errorMessage = "Please accept the fair-play rules to register."
                                        }
                                        else -> {
                                            errorMessage = null
                                            isLoading = true
                                            val signupData = PendingSignupData(
                                                displayName = cleanName,
                                                freeFireUid = cleanUid,
                                                phoneNumber = cleanPhone,
                                                mainRole = selectedRole
                                            )
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                onAuthSuccess = {
                                                    isLoading = false
                                                    onAuthSuccess(signupData)
                                                },
                                                onAuthError = { msg ->
                                                    isLoading = false
                                                    errorMessage = msg
                                                },
                                                scope = scope,
                                                onAuthCancelled = { isLoading = false }
                                            )
                                        }
                                    }
                                },
                                loading = isLoading,
                                icon = Icons.Outlined.Shield,
                                modifier = Modifier.fillMaxWidth(),
                                testTag = "create_account_google_button"
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(VoidBlack, RoundedCornerShape(4.dp))
                            .border(1.dp, PureWhite, RoundedCornerShape(4.dp))
                            .padding(10.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = PureWhite
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, CrispBorder, RoundedCornerShape(4.dp))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = SilverText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Secured by Firebase Google Sign-In. Email/Password & Mobile OTP require manual setup in Firebase Console.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SilverText
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
