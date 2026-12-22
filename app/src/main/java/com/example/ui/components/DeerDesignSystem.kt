package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.data.VideoComment
import com.example.data.VideoPost
import com.example.ui.theme.DeerBorder
import com.example.ui.theme.DeerCyan
import com.example.ui.theme.DeerEmerald
import com.example.ui.theme.DeerError
import com.example.ui.theme.DeerObsidian
import com.example.ui.theme.DeerOnAccent
import com.example.ui.theme.DeerRose
import com.example.ui.theme.DeerSurface
import com.example.ui.theme.DeerSurfaceElevated
import com.example.ui.theme.DeerTextPrimary
import com.example.ui.theme.DeerTextSecondary
import com.example.ui.theme.DeerViolet

@DrawableRes
fun posterDrawableForPreset(preset: String): Int = when (preset) {
    "cyber_city" -> R.drawable.img_feed_cyber_city
    "drift_tunnel" -> R.drawable.img_feed_drift_tunnel
    "auth_hero" -> R.drawable.img_auth_hero
    else -> R.drawable.img_feed_holo_deer
}

fun accentBrushForPreset(preset: String): Brush = when (preset) {
    "violet" -> Brush.linearGradient(listOf(DeerViolet, DeerRose))
    "magenta" -> Brush.linearGradient(listOf(DeerRose, DeerCyan))
    "emerald" -> Brush.linearGradient(listOf(DeerEmerald, DeerCyan))
    else -> Brush.linearGradient(listOf(DeerCyan, DeerViolet))
}

@Composable
fun DeerLogoMark(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .background(DeerObsidian)
            .border(1.5.dp, Brush.linearGradient(listOf(DeerCyan, DeerViolet)), RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(R.drawable.img_app_icon_deer),
            contentDescription = "Deer emblem",
            contentScale = ContentScale.Crop,
            modifier = Modifier.size(size * 0.92f).clip(RoundedCornerShape(size * 0.24f))
        )
    }
}

@Composable
fun NeonAvatar(
    label: String,
    accentPreset: String = "cyan",
    size: Dp = 42.dp,
    modifier: Modifier = Modifier
) {
    val initials = label.trim().take(1).uppercase().ifBlank { "D" }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(DeerSurfaceElevated)
            .border(2.dp, accentBrushForPreset(accentPreset), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.38f).sp
            ),
            color = DeerTextPrimary
        )
    }
}

@Composable
fun VerifiedBadge(size: Dp = 15.dp) {
    Icon(
        imageVector = Icons.Filled.Verified,
        contentDescription = "Verified account",
        tint = DeerCyan,
        modifier = Modifier.size(size)
    )
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = if (onClick != null) modifier.clip(shape).clickable { onClick() } else modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 2.dp
    ) {
        content()
    }
}

@Composable
fun MetricPill(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(color = accent),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ReportDialog(
    targetLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf("Spam", "Harassment", "Copyright", "Misinformation", "Unsafe content", "Other")
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            color = DeerSurface,
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(1.dp, DeerBorder)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Report Content", style = MaterialTheme.typography.titleLarge, color = DeerTextPrimary)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close report dialog", tint = DeerTextSecondary)
                    }
                }
                Text(
                    text = targetLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = DeerTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    reasons.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { reason ->
                                FilterChip(
                                    selected = selectedReason == reason,
                                    onClick = { selectedReason = reason },
                                    label = { Text(reason, maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DeerRose.copy(alpha = 0.2f),
                                        selectedLabelColor = DeerRose
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(400) },
                    label = { Text("Additional details (optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("report_details_input"),
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DeerCyan,
                        unfocusedBorderColor = DeerBorder
                    )
                )
                Spacer(Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("Cancel", color = DeerTextSecondary) }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmit(selectedReason, details) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeerRose, contentColor = DeerTextPrimary),
                        modifier = Modifier.testTag("submit_report_button")
                    ) {
                        Text("Submit Report")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsBottomSheet(
    video: VideoPost,
    comments: List<VideoComment>,
    onDismiss: () -> Unit,
    onPostComment: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var commentText by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DeerSurface,
        contentColor = DeerTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = "${comments.size} Comments",
                style = MaterialTheme.typography.titleLarge,
                color = DeerTextPrimary
            )
            Spacer(Modifier.height(12.dp))
            if (comments.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "Be the first to drop a thought.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DeerTextSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            NeonAvatar(comment.authorName, "violet", size = 34.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "@${comment.authorHandle}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DeerCyan
                                )
                                Text(
                                    comment.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = DeerTextPrimary
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            if (video.allowComments) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = commentText,
                        onValueChange = { commentText = it.take(400) },
                        placeholder = { Text("Add a comment...") },
                        modifier = Modifier.weight(1f).testTag("comment_input"),
                        singleLine = true,
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DeerCyan,
                            unfocusedBorderColor = DeerBorder
                        )
                    )
                    IconButton(
                        onClick = {
                            if (commentText.isNotBlank()) {
                                val toPost = commentText.trim()
                                commentText = ""
                                onPostComment(toPost)
                            }
                        },
                        modifier = Modifier.testTag("post_comment_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Post comment",
                            tint = if (commentText.isNotBlank()) DeerCyan else DeerTextSecondary
                        )
                    }
                }
            } else {
                Text(
                    "Comments are turned off for this reel.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = DeerTextSecondary
                )
            }
        }
    }
}

@Composable
fun PinLockPadOverlay(
    title: String,
    subtitle: String,
    errorText: String? = null,
    onPinComplete: (String) -> Unit,
    onCancel: (() -> Unit)? = null
) {
    var entered by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(DeerViolet.copy(alpha = 0.18f))
                .border(1.5.dp, Brush.linearGradient(listOf(DeerCyan, DeerViolet)), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = DeerCyan, modifier = Modifier.size(30.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = DeerTextPrimary, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = DeerTextSecondary, textAlign = TextAlign.Center)

        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            repeat(4) { idx ->
                val filled = idx < entered.length
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(if (filled) DeerCyan else DeerSurfaceElevated)
                        .border(1.5.dp, if (filled) DeerCyan else DeerBorder, CircleShape)
                )
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(errorText, style = MaterialTheme.typography.bodyMedium, color = DeerError)
        }

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("", "0", "DEL")
        )
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                row.forEach { key ->
                    if (key.isEmpty()) {
                        Spacer(modifier = Modifier.size(68.dp))
                    } else {
                        Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (key == "DEL") {
                                        if (entered.isNotEmpty()) entered = entered.dropLast(1)
                                    } else if (entered.length < 4) {
                                        entered += key
                                        if (entered.length == 4) {
                                            val pin = entered
                                            entered = ""
                                            onPinComplete(pin)
                                        }
                                    }
                                }
                                .testTag("pin_key_$key"),
                            color = DeerSurfaceElevated,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, DeerBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (key == "DEL") {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Delete digit",
                                        tint = DeerTextPrimary
                                    )
                                } else {
                                    Text(
                                        key,
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = DeerTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (onCancel != null) {
            TextButton(onClick = onCancel) {
                Text("Cancel", color = DeerTextSecondary)
            }
        }
    }
}

@Composable
fun PrimaryNeonButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = DeerCyan,
            contentColor = DeerOnAccent,
            disabledContainerColor = DeerSurfaceElevated,
            disabledContentColor = DeerTextSecondary
        )
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}
