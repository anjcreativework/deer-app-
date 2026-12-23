package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import coil.compose.AsyncImage
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import coil.request.ImageRequest
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.tasks.await
import com.example.data.AdConfig
import com.example.data.AuditLog
import com.example.data.DatingProfile
import com.example.data.KycVerification
import com.example.data.LiveSession
import com.example.data.MarketplaceItem
import com.example.data.ModerationReport
import com.example.data.MonetizationConfig
import com.example.data.PayoutRequest
import com.example.data.PlatformConfig
import com.example.data.SocialPost
import com.example.data.StickerItem
import com.example.data.SurveyTask
import com.example.data.SurveyClaim
import com.example.data.UserProfile
import com.example.data.VideoPost
import com.example.data.Wallet
import com.example.data.coinsToUsd
import com.example.data.formatCoins
import com.example.data.formatPrice
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricPill

private val ADMIN_SECTIONS = listOf(
    "Overview", "Users", "Creators", "Videos", "Posts",
    "Dating", "Chat Mod", "Reports", "Monetization", "Wallets",
    "Payouts", "KYC", "AdMob", "Surveys", "Referrals",
    "LIVE", "Stickers", "Communities", "Marketplace", "Settings", "Audit Logs"
)

@Composable
fun AdminControlCenterScreen(
    isAdmin: Boolean,
    adminProfile: UserProfile,
    profiles: List<UserProfile>,
    videos: List<VideoPost>,
    posts: List<SocialPost>,
    datingProfiles: List<DatingProfile>,
    reports: List<ModerationReport>,
    wallets: List<Wallet>,
    payouts: List<PayoutRequest>,
    kycList: List<KycVerification>,
    surveys: List<SurveyTask>,
    surveyClaims: List<SurveyClaim>,
    liveSessions: List<LiveSession>,
    stickers: List<StickerItem>,
    marketplaceItems: List<MarketplaceItem>,
    communities: List<com.example.data.CommunitySpace> = emptyList(),
    auditLogs: List<AuditLog>,
    monetizationConfig: MonetizationConfig,
    adConfig: AdConfig,
    platformConfig: PlatformConfig,
    onBack: () -> Unit,
    onToggleVerify: (UserProfile) -> Unit,
    onToggleSuspend: (UserProfile) -> Unit,
    onToggleMonetizationSuspend: (UserProfile) -> Unit,
    onSetVideoStatus: (VideoPost, String) -> Unit,
    onSetPostStatus: (String, String) -> Unit,
    onModerateReport: (ModerationReport, String, String, Boolean) -> Unit,
    onSaveMonetizationConfig: (MonetizationConfig) -> Unit,
    onSaveAdConfig: (AdConfig) -> Unit,
    onReviewPayout: (PayoutRequest, String, String) -> Unit,
    onReviewKyc: (KycVerification, String, String) -> Unit,
    onCreateSurvey: (title: String, desc: String, q: String, optionsCsv: String, reward: Double, taskType: String, promotionUrl: String, promotionPlatform: String) -> Unit,
    onReviewSurveyClaim: (SurveyClaim, String) -> Unit,
    onEndLive: (String) -> Unit,
    onAddSticker: (label: String, category: String, symbol: String, kind: String) -> Unit,
    onReviewCommunityMonetization: (com.example.data.CommunitySpace, Boolean) -> Unit = { _, _ -> },
    onSavePlatformConfig: (announcement: String, uploads: Boolean, market: Boolean, maint: Boolean) -> Unit
) {
    BackHandler { onBack() }
    var expandedKycUserId by remember { mutableStateOf<String?>(null) }

    if (!isAdmin) {
        Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(8.dp))
            Text("Admin access required", style = MaterialTheme.typography.headlineSmall)
            Text("Only verified administrators can open the Deer Control Center.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Button(onClick = onBack) { Text("Return") }
        }
        return
    }

    var section by remember { mutableStateOf("Overview") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
            }
            Text("Admin Control Center", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ADMIN_SECTIONS) { s ->
                FilterChip(selected = section == s, onClick = { section = s }, label = { Text(s) })
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (section) {
                "Overview" -> {
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricPill("Users", profiles.size.toString(), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                            MetricPill("Posts", posts.size.toString(), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                            MetricPill("Reports", reports.count { it.status == "pending" }.toString(), MaterialTheme.colorScheme.error, Modifier.weight(1f))
                        }
                    }
                    item {
                        val totalCoins = wallets.sumOf { it.availableCoins }
                        val pendingUsd = payouts.filter { it.status == "pending" }.sumOf { it.usdAmount }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Financial Analytics", style = MaterialTheme.typography.titleMedium)
                                Text("Circulating coins: ${formatCoins(totalCoins)} ($${String.format("%.2f", coinsToUsd(totalCoins))})")
                                Text("Pending payouts: ${payouts.count { it.status == "pending" }} ($${String.format("%.2f", pendingUsd)})")
                                Text("Pending KYC reviews: ${kycList.count { it.status == "pending" }}")
                                Text("Active LIVE streams: ${liveSessions.size} · Surveys: ${surveys.size}")
                            }
                        }
                    }
                    item {
                        Text("Signed in as admin @${adminProfile.handle} — actions append immutable audit logs.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                "Users" -> items(profiles, key = { it.userId }) { u ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${u.displayName} (@${u.handle})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("Status: ${u.accountStatus} · Verified: ${u.verified} · Followers: ${u.followersCount}", style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onToggleVerify(u) }) { Text(if (u.verified) "Unverify" else "Verify") }
                                OutlinedButton(onClick = { onToggleSuspend(u) }) { Text(if (u.accountStatus == "active") "Suspend" else "Restore") }
                            }
                        }
                    }
                }
                "Creators" -> items(profiles, key = { "cr_${it.userId}" }) { u ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("@${u.handle}", style = MaterialTheme.typography.titleSmall)
                                Text("Followers: ${u.followersCount} · Views: ${u.qualifyingViews} · Suspended: ${u.monetizationSuspended}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onToggleMonetizationSuspend(u) }) {
                                Text(if (u.monetizationSuspended) "Restore" else "Suspend")
                            }
                        }
                    }
                }
                "Videos" -> items(videos, key = { it.id }) { v ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(v.caption.ifBlank { "(untitled)" }, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                                Text("@${v.creatorHandle} · ${v.status}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onSetVideoStatus(v, if (v.status == "active") "removed" else "active") }) {
                                Text(if (v.status == "active") "Hide" else "Restore")
                            }
                        }
                    }
                }
                "Posts" -> items(posts, key = { it.id }) { p ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(p.text.ifBlank { "[Photo Post]" }, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                                Text("@${p.authorHandle} · ${p.visibility} · ${p.status}", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onSetPostStatus(p.id, if (p.status == "active") "removed" else "active") }) {
                                Text(if (p.status == "active") "Remove" else "Restore")
                            }
                        }
                    }
                }
                "Dating" -> items(datingProfiles, key = { it.userId }) { d ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("${d.displayName}, ${d.age} (@${d.handle})", style = MaterialTheme.typography.titleSmall)
                            Text("18+ confirmed: ${d.adultConfirmed} · City: ${d.city} · Status: ${d.status}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                "Chat Mod" -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "End-user private chat messages stay protected by participant-only Firestore rules. Review flagged chats through Reports.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                "Reports" -> items(reports, key = { it.id }) { r ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("${r.targetType.uppercase()} · ${r.reason} (${r.status})", style = MaterialTheme.typography.titleSmall)
                            Text(r.targetLabel, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = { onModerateReport(r, "dismissed", "No violation", false) }) { Text("Dismiss") }
                                Button(onClick = { onModerateReport(r, "actioned", "Removed by admin", true) }) { Text("Action") }
                            }
                        }
                    }
                }
                "Monetization" -> item {
                    var globalOn by remember(monetizationConfig) { mutableStateOf(monetizationConfig.monetizationGlobalEnabled) }
                    var giftsOn by remember(monetizationConfig) { mutableStateOf(monetizationConfig.giftsEnabled) }
                    var subsOn by remember(monetizationConfig) { mutableStateOf(monetizationConfig.subscriptionsEnabled) }
                    var daily by remember(monetizationConfig) { mutableStateOf(monetizationConfig.dailyBonusCoins.toString()) }
                    var ref by remember(monetizationConfig) { mutableStateOf(monetizationConfig.referralBonusCoins.toString()) }
                    var minFol by remember(monetizationConfig) { mutableStateOf(monetizationConfig.minFollowersVideo.toString()) }
                    var minViews by remember(monetizationConfig) { mutableStateOf(monetizationConfig.minViewsVideo.toString()) }
                    var minLive by remember(monetizationConfig) { mutableStateOf(monetizationConfig.minFollowersLive.toString()) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdminToggle("Global Monetization", globalOn) { globalOn = it }
                            AdminToggle("Virtual Gifts & Stars", giftsOn) { giftsOn = it }
                            AdminToggle("Fan Subscriptions", subsOn) { subsOn = it }
                            OutlinedTextField(value = daily, onValueChange = { daily = it }, label = { Text("Daily bonus coins") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = ref, onValueChange = { ref = it }, label = { Text("Referral bonus coins") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = minFol, onValueChange = { minFol = it }, label = { Text("Min followers (video)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = minViews, onValueChange = { minViews = it }, label = { Text("Min views (video)") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = minLive, onValueChange = { minLive = it }, label = { Text("Min followers (LIVE)") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                onSaveMonetizationConfig(
                                    monetizationConfig.copy(
                                        monetizationGlobalEnabled = globalOn,
                                        giftsEnabled = giftsOn,
                                        subscriptionsEnabled = subsOn,
                                        dailyBonusCoins = daily.toDoubleOrNull() ?: 5.0,
                                        referralBonusCoins = ref.toDoubleOrNull() ?: 8.0,
                                        minFollowersVideo = minFol.toLongOrNull() ?: 1000L,
                                        minViewsVideo = minViews.toLongOrNull() ?: 10000L,
                                        minFollowersLive = minLive.toLongOrNull() ?: 20L
                                    )
                                )
                            }, modifier = Modifier.fillMaxWidth()) { Text("Save Monetization Config") }
                        }
                    }
                }
                "Wallets" -> items(wallets, key = { it.id.ifBlank { it.userId } }) { w ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(w.userId.take(12), style = MaterialTheme.typography.titleSmall)
                            Text("${formatCoins(w.availableCoins)} c ($${String.format("%.2f", coinsToUsd(w.availableCoins))})", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                "Payouts" -> items(payouts, key = { it.id }) { p ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("@${p.userHandle} · ${p.method.uppercase()} · $${String.format("%.2f", p.usdAmount)}", style = MaterialTheme.typography.titleSmall)
                            Text("${p.accountLabel} · Status: ${p.status}", style = MaterialTheme.typography.bodySmall)
                            if (p.status == "pending") {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { onReviewPayout(p, "rejected", "Compliance review") }) { Text("Reject") }
                                    Button(onClick = { onReviewPayout(p, "approved", "Approved for transfer") }) { Text("Approve") }
                                }
                            }
                        }
                    }
                }
                "KYC" -> items(kycList.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }, key = { it.userId }) { k ->
                    val orderedProfiles = profiles.sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                    val userNumber = orderedProfiles.indexOfFirst { it.userId == k.userId }.let { if (it >= 0) it + 1 else kycList.indexOfFirst { entry -> entry.userId == k.userId } + 1 }
                    val expanded = expandedKycUserId == k.userId
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    expandedKycUserId = if (expanded) null else k.userId
                                },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text("User $userNumber", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                    Text("@${k.userHandle} · ${k.status.uppercase()}", style = MaterialTheme.typography.bodyMedium)
                                }
                                Text(if (expanded) "Hide details ▲" else "View details ▼", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                            if (expanded) {
                                Text(k.fullName, style = MaterialTheme.typography.titleSmall)
                                Text("${k.idDocumentType.replace("_", " ").uppercase()} · ID ending ${k.idLastFour} · ${k.country} · ${k.phoneNumber}", style = MaterialTheme.typography.bodySmall)
                                if (k.idDocumentKey.isNotBlank()) {
                                    Text("Front of ID", style = MaterialTheme.typography.labelMedium)
                                    PrivateKycImage(k.idDocumentKey, "Submitted government ID front")
                                } else if (k.idDocumentUrl.isNotBlank()) {
                                    AsyncImage(model = k.idDocumentUrl, contentDescription = "Legacy submitted government ID", modifier = Modifier.fillMaxWidth().height(190.dp))
                                } else {
                                    Text("ID image not uploaded", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                }
                                if (k.idBackDocumentKey.isNotBlank()) {
                                    Text("Back of ID", style = MaterialTheme.typography.labelMedium)
                                    PrivateKycImage(k.idBackDocumentKey, "Submitted government ID back")
                                } else if (k.idBackDocumentUrl.isNotBlank()) {
                                    AsyncImage(model = k.idBackDocumentUrl, contentDescription = "Legacy submitted government ID back", modifier = Modifier.fillMaxWidth().height(190.dp))
                                }
                                if (k.status == "verified") {
                                    Text("✓ KYC VERIFIED", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                                } else {
                                    var showRejectDialog by remember(k.userId) { mutableStateOf(false) }
                                    var rejectReason by remember(k.userId) { mutableStateOf("Document is unclear or unreadable") }
                                    if (showRejectDialog) {
                                        androidx.compose.material3.AlertDialog(
                                            onDismissRequest = { showRejectDialog = false },
                                            title = { Text("Reject KYC application") },
                                            text = {
                                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                    Text("Select a rejection reason. The user will see this reason.")
                                                    listOf(
                                                        "Document is unclear or unreadable",
                                                        "Expired identity document",
                                                        "Name does not match the submitted ID",
                                                        "ID number does not match the document",
                                                        "Front or back side is missing",
                                                        "Document appears altered or invalid",
                                                        "Selfie does not match the ID photo",
                                                        "Document type is not accepted",
                                                        "Duplicate ID already used by another account",
                                                        "Other — contact DEER Support"
                                                    ).forEach { reason ->
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            androidx.compose.material3.RadioButton(selected = rejectReason == reason, onClick = { rejectReason = reason })
                                                            Text(reason, style = MaterialTheme.typography.bodyMedium)
                                                        }
                                                    }
                                                }
                                            },
                                            confirmButton = {
                                                Button(onClick = {
                                                    onReviewKyc(k, "rejected", rejectReason)
                                                    showRejectDialog = false
                                                }) { Text("Confirm Reject") }
                                            },
                                            dismissButton = {
                                                OutlinedButton(onClick = { showRejectDialog = false }) { Text("Cancel") }
                                            }
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { showRejectDialog = true }) { Text("Reject") }
                                        Button(onClick = { onReviewKyc(k, "verified", "Identity verified") }) { Text("Verify") }
                                    }
                                }
                            }
                        }
                    }
                }
                "AdMob" -> item {
                    var adsOn by remember(adConfig) { mutableStateOf(adConfig.adsEnabled) }
                    var banner by remember(adConfig) { mutableStateOf(adConfig.bannerEnabled) }
                    var native by remember(adConfig) { mutableStateOf(adConfig.nativeFeedEnabled) }
                    var inter by remember(adConfig) { mutableStateOf(adConfig.interstitialEnabled) }
                    var rewarded by remember(adConfig) { mutableStateOf(adConfig.rewardedEnabled) }
                    var maxHr by remember(adConfig) { mutableStateOf(adConfig.maxAdsPerHour.toString()) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("AdMob Placement Controls", style = MaterialTheme.typography.titleMedium)
                            AdminToggle("Ads Master Switch", adsOn) { adsOn = it }
                            AdminToggle("Banner Ads", banner) { banner = it }
                            AdminToggle("Native Feed Ads", native) { native = it }
                            AdminToggle("Interstitial Frequency Cap", inter) { inter = it }
                            AdminToggle("Rewarded Video (1.50 coins)", rewarded) { rewarded = it }
                            OutlinedTextField(value = maxHr, onValueChange = { maxHr = it.filter { c -> c.isDigit() } }, label = { Text("Max ads per hour") }, modifier = Modifier.fillMaxWidth())
                            Button(onClick = {
                                onSaveAdConfig(adConfig.copy(adsEnabled = adsOn, bannerEnabled = banner, nativeFeedEnabled = native, interstitialEnabled = inter, rewardedEnabled = rewarded, maxAdsPerHour = maxHr.toLongOrNull() ?: 6L))
                            }, modifier = Modifier.fillMaxWidth()) { Text("Save AdMob Config") }
                        }
                    }
                }
                "Surveys" -> item {
                    val pendingClaims = surveyClaims.filter { it.status == "pending_review" }
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Manual survey approvals", style = MaterialTheme.typography.titleMedium)
                                Text("${pendingClaims.size} submissions awaiting review. Coins are credited only after approval.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        pendingClaims.forEach { claim ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Survey submission", style = MaterialTheme.typography.titleSmall)
                                    Text("User: ${claim.userId}", style = MaterialTheme.typography.bodySmall)
                                    Text("Survey: ${claim.surveyId}", style = MaterialTheme.typography.bodySmall)
                                    Text("Answer: ${claim.answer}", style = MaterialTheme.typography.bodyMedium)
                                    Text("Reward: ${formatCoins(claim.rewardCoins)} coins", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onReviewSurveyClaim(claim, "rejected") }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                        Button(onClick = { onReviewSurveyClaim(claim, "approved") }, modifier = Modifier.weight(1f)) { Text("Approve & credit") }
                                    }
                                }
                            }
                        }
                    }
                    var title by remember { mutableStateOf("") }
                    var q by remember { mutableStateOf("") }
                    var opts by remember { mutableStateOf("Daily, Weekly, Monthly") }
                    var reward by remember { mutableStateOf("5") }
                    var taskType by remember { mutableStateOf("poll") }
                    var promotionUrl by remember { mutableStateOf("") }
                    var promotionPlatform by remember { mutableStateOf("Website") }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Create Survey / Promotion (${surveys.size} active)", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(selected = taskType == "poll", onClick = { taskType = "poll" }, label = { Text("Poll") })
                                FilterChip(selected = taskType == "promotion", onClick = { taskType = "promotion" }, label = { Text("App / Website Promotion") })
                            }
                            OutlinedTextField(value = title, onValueChange = { title = it.take(80) }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth())
                            OutlinedTextField(value = q, onValueChange = { q = it.take(240) }, label = { Text(if (taskType == "poll") "Poll question" else "Promotion description") }, modifier = Modifier.fillMaxWidth())
                            if (taskType == "poll") {
                                OutlinedTextField(value = opts, onValueChange = { opts = it }, label = { Text("Poll options (comma separated, 2–6)") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = reward, onValueChange = { reward = it.filter { ch -> ch.isDigit() || ch == '.' }.take(6) }, label = { Text("Reward coins (admin review required)") }, modifier = Modifier.fillMaxWidth())
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("Website", "Android App", "iOS App").forEach { platform ->
                                        FilterChip(selected = promotionPlatform == platform, onClick = { promotionPlatform = platform }, label = { Text(platform) })
                                    }
                                }
                                OutlinedTextField(value = promotionUrl, onValueChange = { promotionUrl = it.take(500) }, label = { Text("HTTPS promotion URL") }, modifier = Modifier.fillMaxWidth())
                                Text("Promotions open the supplied link. Do not promise coins for visits or installs without a verified tracking provider.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = {
                                if (title.isNotBlank() && q.isNotBlank() && (taskType == "poll" || promotionUrl.startsWith("https://", true))) {
                                    onCreateSurvey(title, q, q, opts, reward.toDoubleOrNull() ?: 5.0, taskType, promotionUrl, promotionPlatform)
                                    title = ""; q = ""; promotionUrl = ""
                                }
                            }, modifier = Modifier.fillMaxWidth()) { Text(if (taskType == "poll") "Publish Poll" else "Publish Promotion") }
                        }
                    }
                }
                "Referrals" -> item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Referral fraud guards active in Firestore rules: self-referrals denied, duplicate referredUid documents denied, reward rate = ${monetizationConfig.referralBonusCoins} coins.",
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
                "LIVE" -> items(liveSessions, key = { it.id }) { s ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, style = MaterialTheme.typography.titleSmall)
                                Text("@${s.hostHandle} · ${s.viewersCount} viewers", style = MaterialTheme.typography.bodySmall)
                            }
                            OutlinedButton(onClick = { onEndLive(s.id) }) { Text("End") }
                        }
                    }
                }
                "Stickers" -> {
                    item {
                        var label by remember { mutableStateOf("") }
                        var cat by remember { mutableStateOf("Deer") }
                        var sym by remember { mutableStateOf("🦌") }
                        var kind by remember { mutableStateOf("sticker") }
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Add Sticker / GIF (${stickers.size} total)", style = MaterialTheme.typography.titleMedium)
                                OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, modifier = Modifier.fillMaxWidth())
                                OutlinedTextField(value = sym, onValueChange = { sym = it.take(8) }, label = { Text("Symbol / Emoji") }, modifier = Modifier.fillMaxWidth())
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(selected = kind == "sticker", onClick = { kind = "sticker" }, label = { Text("Sticker") })
                                    FilterChip(selected = kind == "gif", onClick = { kind = "gif" }, label = { Text("GIF") })
                                }
                                Button(onClick = {
                                    if (label.isNotBlank() && sym.isNotBlank()) {
                                        onAddSticker(label, cat, sym, kind)
                                        label = ""
                                    }
                                }, modifier = Modifier.fillMaxWidth()) { Text("Add to Pack") }
                            }
                        }
                    }
                }
                "Communities" -> {
                    val pending = communities.filter { it.monetizationStatus == "pending_review" }
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Groups & Pages", style = MaterialTheme.typography.titleMedium)
                                Text("${communities.size} communities · ${pending.size} monetization requests awaiting review", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(communities, key = { it.id }) { community ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(community.name, style = MaterialTheme.typography.titleSmall)
                                Text("${community.type.uppercase()} · @${community.slug} · ${community.category}", style = MaterialTheme.typography.bodySmall)
                                Text("Monetization: ${community.monetizationStatus}", color = MaterialTheme.colorScheme.secondary)
                                if (community.monetizationStatus == "pending_review") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { onReviewCommunityMonetization(community, false) }, modifier = Modifier.weight(1f)) { Text("Reject") }
                                        Button(onClick = { onReviewCommunityMonetization(community, true) }, modifier = Modifier.weight(1f)) { Text("Approve") }
                                    }
                                } else if (community.monetizationEnabled) {
                                    OutlinedButton(onClick = { onReviewCommunityMonetization(community, false) }) { Text("Disable monetization") }
                                }
                            }
                        }
                    }
                }
                "Marketplace" -> items(marketplaceItems, key = { it.id }) { m ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(m.title, style = MaterialTheme.typography.titleSmall)
                                Text("@${m.sellerHandle} · ${m.category}", style = MaterialTheme.typography.bodySmall)
                                val available = (m.stockQuantity - m.soldCount - m.reservedCount).coerceAtLeast(0L)
                                Text("Quantity: ${m.stockQuantity} · Sold: ${m.soldCount} · Reserved: ${m.reservedCount} · Available: ${available}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatPrice(m.priceCents, m.currencyCode), color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                "Settings" -> item {
                    var ann by remember(platformConfig) { mutableStateOf(platformConfig.announcement) }
                    var uploads by remember(platformConfig) { mutableStateOf(platformConfig.uploadsEnabled) }
                    var market by remember(platformConfig) { mutableStateOf(platformConfig.marketplaceEnabled) }
                    var maint by remember(platformConfig) { mutableStateOf(platformConfig.maintenanceMode) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = ann, onValueChange = { ann = it }, label = { Text("Announcement banner") }, modifier = Modifier.fillMaxWidth())
                            AdminToggle("Uploads enabled", uploads) { uploads = it }
                            AdminToggle("Marketplace enabled", market) { market = it }
                            AdminToggle("Maintenance mode", maint) { maint = it }
                            Button(onClick = { onSavePlatformConfig(ann, uploads, market, maint) }, modifier = Modifier.fillMaxWidth()) { Text("Save Settings") }
                        }
                    }
                }
                "Audit Logs" -> items(auditLogs, key = { it.id }) { a ->
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("${a.action} · ${a.targetType}/${a.targetId.take(10)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                            Text("@${a.adminHandle}: ${a.note}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}


@Composable
private fun PrivateKycImage(objectKey: String, description: String) {
    val context = LocalContext.current
    var imageRequest by remember(objectKey) { mutableStateOf<ImageRequest?>(null) }
    LaunchedEffect(objectKey) {
        val token = runCatching { Firebase.auth.currentUser?.getIdToken(true)?.await()?.token }.getOrNull()
        if (!token.isNullOrBlank()) {
            val encodedKey = android.net.Uri.encode(objectKey)
            imageRequest = ImageRequest.Builder(context)
                .data("https://deer-kyc-api.asampathdk.workers.dev/v1/kyc/file?key=$encodedKey")
                .addHeader("Authorization", "Bearer $token")
                .crossfade(true)
                .build()
        }
    }
    if (imageRequest != null) {
        AsyncImage(model = imageRequest, contentDescription = description, modifier = Modifier.fillMaxWidth().height(190.dp))
    } else {
        Text("Loading private ID preview…", style = MaterialTheme.typography.bodySmall)
    }
}
