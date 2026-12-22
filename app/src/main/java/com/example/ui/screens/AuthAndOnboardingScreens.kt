package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.data.sanitizeHandle
import com.example.ui.components.DeerLogoMark
import com.example.ui.components.PrimaryNeonButton
import com.example.ui.theme.DeerBorder
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerError
import com.example.ui.theme.DeerObsidian
import com.example.ui.theme.DeerOnAccent
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerSurfaceElevated
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.example.ui.theme.DeerViolet

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = scope
        )
    }

    Box(modifier = Modifier.fillMaxSize().background(DeerObsidian)) {
        Image(
            painter = painterResource(R.drawable.img_auth_hero),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            DeerObsidian.copy(alpha = 0.25f),
                            DeerObsidian.copy(alpha = 0.72f),
                            DeerObsidian.copy(alpha = 0.96f)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
                .widthIn(max = 520.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DeerLogoMark(size = 42.dp)
                    Text(
                        "DEER",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = DeerTextPrimary
                    )
                }
                Surface(
                    color = DeerCyan.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, DeerCyan.copy(alpha = 0.4f))
                ) {
                    Text(
                        "NEXT-GEN",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeerCyan,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Create at the speed of light.",
                    style = MaterialTheme.typography.displayLarge,
                    color = DeerTextPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Vertical short-video feeds, PIN-locked direct messaging, creator analytics, marketplace drops, and live moderation.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = DeerTextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FeatureChip(Icons.Filled.PlayCircle, "Reels", Modifier.weight(1f))
                    FeatureChip(Icons.Filled.Lock, "Chat Lock", Modifier.weight(1f))
                    FeatureChip(Icons.Filled.Storefront, "Market", Modifier.weight(1f))
                    FeatureChip(Icons.Filled.Shield, "Admin", Modifier.weight(1f))
                }

                Spacer(Modifier.height(26.dp))

                if (!errorMsg.isNullOrBlank()) {
                    Surface(
                        color = DeerError.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, DeerError.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                    ) {
                        Text(
                            text = errorMsg ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = DeerError,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Button(
                    onClick = {
                        errorMsg = null
                        isLoading = true
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMsg = msg
                            },
                            scope = scope,
                            onAuthCancelled = { isLoading = false }
                        )
                    },
                    enabled = !isLoading,
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                        disabledContainerColor = Color.White.copy(alpha = 0.78f),
                        disabledContentColor = Color(0xFF5F6368)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 2.dp),
                    border = BorderStroke(1.dp, Color(0xFF747775)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = Color(0xFF1F1F1F),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.ic_google_g),
                            contentDescription = "Google",
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            "Continue with Google",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                            color = Color(0xFF1F1F1F)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Secured by Firebase Authentication & zero-trust Firestore rules",
                    style = MaterialTheme.typography.labelSmall,
                    color = DeerTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = DeerSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, DeerBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = DeerCyan, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = DeerTextPrimary, maxLines = 1)
        }
    }
}

@Composable
fun OnboardingProfileScreen(
    suggestedName: String,
    suggestedHandle: String,
    isSaving: Boolean = false,
    saveError: String? = null,
    onSave: (handle: String, displayName: String, bio: String, accentPreset: String) -> Unit
) {
    var displayName by remember { mutableStateOf(suggestedName.ifBlank { "Deer Creator" }) }
    var handle by remember { mutableStateOf(sanitizeHandle(suggestedHandle)) }
    var bio by remember { mutableStateOf("Exploring the future on Deer.") }
    var accent by remember { mutableStateOf("cyan") }
    val presets = listOf("cyan", "violet", "magenta", "emerald")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeerObsidian)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            DeerLogoMark(size = 64.dp)
            Text("Claim Your Deer ID", style = MaterialTheme.typography.headlineLarge, color = DeerTextPrimary)
            Text(
                "Set your public handle and futuristic profile badge to enter the feed.",
                style = MaterialTheme.typography.bodyMedium,
                color = DeerTextSecondary,
                textAlign = TextAlign.Center
            )

            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(50) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeerCyan,
                    unfocusedBorderColor = DeerBorder
                )
            )
            OutlinedTextField(
                value = handle,
                onValueChange = { handle = it.lowercase().replace(Regex("[^a-z0-9_\\.]"), "").take(28) },
                label = { Text("Handle (@)") },
                prefix = { Text("@", color = DeerCyan) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_handle_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeerCyan,
                    unfocusedBorderColor = DeerBorder
                )
            )
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(200) },
                label = { Text("Bio") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("onboarding_bio_input"),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = DeerCyan,
                    unfocusedBorderColor = DeerBorder
                )
            )

            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Profile Ring Accent", style = MaterialTheme.typography.labelLarge, color = DeerTextSecondary)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        FilterChip(
                            selected = accent == preset,
                            onClick = { accent = preset },
                            label = { Text(preset.replaceFirstChar { it.uppercase() }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DeerViolet.copy(alpha = 0.25f),
                                selectedLabelColor = DeerCyan
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            if (!saveError.isNullOrBlank()) {
                Text(
                    text = saveError,
                    color = DeerError,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_save_error")
                )
            }
            if (isSaving) {
                CircularProgressIndicator(color = DeerCyan)
                Text("Creating your Deer profile…", color = DeerTextSecondary)
            }
            PrimaryNeonButton(
                text = if (isSaving) "Creating Profile…" else "Launch Deer",
                onClick = { if (!isSaving) onSave(sanitizeHandle(handle), displayName, bio, accent) },
                enabled = !isSaving && displayName.trim().isNotEmpty() && handle.trim().length >= 2,
                modifier = Modifier.fillMaxWidth().testTag("complete_onboarding_button")
            )
        }
    }
}
