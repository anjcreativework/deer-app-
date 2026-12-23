package com.example.ui.screens

import android.net.Uri
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.AdConfig
import com.example.BuildConfig
import com.example.data.CoinTransaction
import com.example.data.DEFAULT_GIFT_CATALOG
import com.example.data.FanSubscription
import com.example.data.GiftOption
import com.example.data.GiftTransaction
import com.example.data.KycVerification
import com.example.data.MonetizationConfig
import com.example.data.PayoutRequest
import com.example.data.ReferralRecord
import com.example.data.SurveyTask
import com.example.data.UserProfile
import com.example.data.Wallet
import com.example.data.coinsToUsd
import com.example.data.formatCoins
import com.example.ui.components.GlassCard
import com.example.ui.components.MetricPill
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback

@Composable
fun MonetizationWalletScreen(
    profile: UserProfile,
    isAdmin: Boolean = false,
    allProfiles: List<UserProfile>,
    wallet: Wallet,
    transactions: List<CoinTransaction>,
    referrals: List<ReferralRecord>,
    surveys: List<SurveyTask>,
    mySurveyClaims: List<com.example.data.SurveyClaim> = emptyList(),
    subscriptions: List<FanSubscription>,
    giftsReceived: List<GiftTransaction>,
    payouts: List<PayoutRequest>,
    kyc: KycVerification?,
    dailyBonusLastClaimAt: Long? = null,
    config: MonetizationConfig,
    adConfig: AdConfig,
    giftBurst: GiftOption?,
    onClearGiftBurst: () -> Unit,
    onBack: () -> Unit,
    onEnsureReferralCode: ((String) -> Unit) -> Unit,
    onClaimDailyBonus: () -> Unit,
    onRedeemReferral: (String) -> Unit,
    onCompleteSurvey: (SurveyTask, String, (Boolean, String?) -> Unit) -> Unit,
    onPrepareRewardedAd: ((String?, String?, String?, String?) -> Unit) -> Unit,
    onRewardedAdCompleted: () -> Unit,
    onSendGift: (UserProfile, GiftOption) -> Unit,
    onSubscribeCreator: (UserProfile, String, Double) -> Unit,
    onRequestPayout: (method: String, accountLabel: String, coins: Double) -> Unit,
    onLoadSecureWallet: ((Double?, String?) -> Unit) -> Unit,
    onRequestBankPayout: (holder: String, bank: String, branch: String, accountNumber: String, coins: Double, onDone: () -> Unit) -> Unit,
    onSubmitKyc: (fullName: String, phone: String, docType: String, last4: String, country: String, selfieOk: Boolean, frontImage: Uri?, backImage: Uri?, onResult: (Boolean) -> Unit) -> Unit,
    onOpenLive: () -> Unit,
    onOpenSurveyNetwork: () -> Unit
) {
    BackHandler { onBack() }

    val clipboard = LocalClipboardManager.current
    val adContext = LocalContext.current
    val adScope = rememberCoroutineScope()
    var dailyBonusClock by remember { mutableStateOf(System.currentTimeMillis()) }
    val dailyBonusRemaining = ((dailyBonusLastClaimAt ?: 0L) + 24L * 60L * 60L * 1000L - dailyBonusClock).coerceAtLeast(0L)
    LaunchedEffect(dailyBonusLastClaimAt) {
        while (dailyBonusLastClaimAt != null && dailyBonusRemaining > 0L) {
            dailyBonusClock = System.currentTimeMillis()
            delay(1000L)
        }
    }
    LaunchedEffect(dailyBonusLastClaimAt) {
        while (dailyBonusLastClaimAt != null &&
            (dailyBonusLastClaimAt + 24L * 60L * 60L * 1000L - System.currentTimeMillis()) > 0L) {
            dailyBonusClock = System.currentTimeMillis()
            delay(1000L)
        }
        dailyBonusClock = System.currentTimeMillis()
    }

    var rewardedAd by remember { mutableStateOf<RewardedAd?>(null) }
    var rewardedAdLoading by remember { mutableStateOf(false) }
    var preparingRewardedAd by remember { mutableStateOf(false) }
    var awaitingRewardVerification by remember { mutableStateOf(false) }
    var rewardBalanceBefore by remember { mutableStateOf(0.0) }
    val rewardedPrefs = remember { adContext.getSharedPreferences("deer_rewarded_ads", Context.MODE_PRIVATE) }
    var rewardedCooldownUntil by remember { mutableStateOf(rewardedPrefs.getLong("cooldown_until", 0L)) }
    var cooldownClock by remember { mutableStateOf(System.currentTimeMillis()) }
    val rewardedCooldownRemaining = (rewardedCooldownUntil - cooldownClock).coerceAtLeast(0L)
    var rewardedAdError by remember { mutableStateOf<String?>(null) }
    fun loadRewardedAd() {
        if (rewardedAdLoading || rewardedAd != null || rewardedCooldownUntil > System.currentTimeMillis()) return
        rewardedAdLoading = true
        rewardedAdError = null
        RewardedAd.load(adContext, BuildConfig.ADMOB_REWARDED_UNIT_ID, AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewardedAd = ad
                    rewardedAdLoading = false
                }
                override fun onAdFailedToLoad(error: LoadAdError) {
                    rewardedAd = null
                    rewardedAdLoading = false
                    rewardedAdError = error.message
                }
            })
    }
    var tab by remember { mutableIntStateOf(0) } // 0=Earn & Monetize, 1=Wallet & Payouts
    var referralCode by remember(profile.referralCode) {
        mutableStateOf(profile.referralCode.ifBlank { "DEER-${profile.userId.take(6).uppercase()}" })
    }
    var redeemInput by remember { mutableStateOf("") }
    var showKycDialog by remember { mutableStateOf(false) }
    var showPayoutDialog by remember { mutableStateOf(false) }
    var secureWalletCoins by remember { mutableStateOf<Double?>(null) }
    var secureWalletError by remember { mutableStateOf<String?>(null) }
    var secureWalletLoading by remember { mutableStateOf(true) }
    var activeSurvey by remember { mutableStateOf<SurveyTask?>(null) }
    var giftRecipient by remember(allProfiles) {
        mutableStateOf(allProfiles.firstOrNull { it.userId != profile.userId })
    }

    LaunchedEffect(adConfig.adsEnabled, adConfig.rewardedEnabled, isAdmin) {
        if ((isAdmin || (adConfig.adsEnabled && adConfig.rewardedEnabled)) &&
            rewardedCooldownUntil <= System.currentTimeMillis()) loadRewardedAd()
    }
    LaunchedEffect(rewardedCooldownUntil) {
        while (rewardedCooldownUntil > System.currentTimeMillis()) {
            cooldownClock = System.currentTimeMillis()
            delay(1000)
        }
        cooldownClock = System.currentTimeMillis()
        if (rewardedCooldownUntil > 0L) {
            rewardedCooldownUntil = 0L
            rewardedPrefs.edit().remove("cooldown_until").apply()
            loadRewardedAd()
        }
    }
    LaunchedEffect(Unit) {
        onEnsureReferralCode { code -> referralCode = code }
        onLoadSecureWallet { balance, error ->
            secureWalletCoins = balance
            secureWalletError = error
            secureWalletLoading = false
        }
    }
    LaunchedEffect(giftBurst) {
        if (giftBurst != null) {
            delay(1800)
            onClearGiftBurst()
        }
    }

    val videoEligible = isAdmin || (
        config.monetizationGlobalEnabled &&
            profile.followersCount >= config.minFollowersVideo &&
            profile.qualifyingViews >= config.minViewsVideo &&
            !profile.monetizationSuspended
        )
    val liveEligible = isAdmin || (
        config.monetizationGlobalEnabled &&
            profile.followersCount >= config.minFollowersLive &&
            !profile.monetizationSuspended
        )

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).statusBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.onBackground)
                    }
                    Text("Creator Monetization", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onBackground)
                }
                Text(
                    "${formatCoins(wallet.availableCoins)} coins",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 12.dp)
                )
            }

            TabRow(
                selectedTabIndex = tab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary
            ) {
                Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Earn & Tools") })
                Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Wallet & Payouts") })
            }

            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("DEER Survey Network", style = MaterialTheme.typography.titleMedium)
                                Text("Browse business-sponsored surveys. Rewards are activated only after server verification.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Button(onClick = onOpenSurveyNetwork, modifier = Modifier.fillMaxWidth()) { Text("Open Survey Offers") }
                            }
                        }
                    }
                    // Daily Bonus + Rewarded Video
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Daily Login Bonus", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "Claim +${formatCoins(config.dailyBonusCoins)} coins once per account each day.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (dailyBonusRemaining > 0L) {
                                    val totalSeconds = (dailyBonusRemaining + 999L) / 1000L
                                    val hours = totalSeconds / 3600L
                                    val minutes = (totalSeconds % 3600L) / 60L
                                    val seconds = totalSeconds % 60L
                                    Text(
                                        "Next daily bonus in %02d:%02d:%02d".format(hours, minutes, seconds),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = onClaimDailyBonus,
                                    enabled = dailyBonusRemaining <= 0L,
                                    modifier = Modifier.fillMaxWidth().testTag("claim_daily_bonus_button")
                                ) {
                                    Text(if (dailyBonusRemaining > 0L) "Bonus already claimed" else "Claim Daily Bonus")
                                }
                            }
                        }
                    }

                    if (isAdmin || (adConfig.adsEnabled && adConfig.rewardedEnabled)) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Icon(Icons.Filled.PlayCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(36.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Rewarded video", style = MaterialTheme.typography.titleMedium)
                                        Text("One verified reward every 30 minutes.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        if (rewardedCooldownRemaining > 0L) {
                                            val totalSeconds = (rewardedCooldownRemaining + 999L) / 1000L
                                            val minutes = totalSeconds / 60L
                                            val seconds = totalSeconds % 60L
                                            Surface(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f), shape = RoundedCornerShape(10.dp)) {
                                                Text("Next video in  %02d:%02d".format(minutes, seconds),
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                        if (rewardedAdError != null) Text("Ad unavailable: " + rewardedAdError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                    }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val activity = adContext.findActivity()
                                            val ad = rewardedAd
                                            if (activity != null && ad != null && !preparingRewardedAd) {
                                                preparingRewardedAd = true
                                                onPrepareRewardedAd { sessionId, userId, serverAdUnitId, error ->
                                                    preparingRewardedAd = false
                                                    if (sessionId.isNullOrBlank() || userId.isNullOrBlank() || serverAdUnitId.isNullOrBlank()) {
                                                        val retryMs = Regex("AD_COOLDOWN:(\\d+)").find(error.orEmpty())?.groupValues?.getOrNull(1)?.toLongOrNull()
                                                        if (retryMs != null && retryMs > 0L) {
                                                            val cooldownUntil = System.currentTimeMillis() + retryMs
                                                            rewardedCooldownUntil = cooldownUntil
                                                            rewardedPrefs.edit().putLong("cooldown_until", cooldownUntil).apply()
                                                        }
                                                        rewardedAdError = if (retryMs != null) "You can watch another rewarded video after the cooldown." else error ?: "Could not prepare secure ad verification."
                                                    } else if (serverAdUnitId != BuildConfig.ADMOB_REWARDED_UNIT_ID && BuildConfig.DEBUG) {
                                                        rewardedAd = null
                                                        ad.show(activity) {
                                                            val cooldownUntil = System.currentTimeMillis() + 30L * 60L * 1000L
                                                            rewardedCooldownUntil = cooldownUntil
                                                            rewardedPrefs.edit().putLong("cooldown_until", cooldownUntil).apply()
                                                            rewardedAdError = null
                                                            loadRewardedAd()
                                                        }
                                                    } else if (serverAdUnitId != BuildConfig.ADMOB_REWARDED_UNIT_ID) {
                                                        rewardedAdError = "Ad unit does not match the secure reward server configuration."
                                                    } else {
                                                        val ssv = ServerSideVerificationOptions.Builder()
                                                            .setUserId(userId)
                                                            .setCustomData(sessionId)
                                                            .build()
                                                        ad.setServerSideVerificationOptions(ssv)
                                                        rewardedAd = null
                                                        rewardBalanceBefore = secureWalletCoins ?: 0.0
                                                        ad.show(activity) {
                                                            // Start the 30-minute cooldown as soon as the user finishes the ad.
                                                            // Coin credit remains exclusively controlled by AdMob SSV verification.
                                                            val cooldownUntil = System.currentTimeMillis() + 30L * 60L * 1000L
                                                            rewardedCooldownUntil = cooldownUntil
                                                            rewardedPrefs.edit().putLong("cooldown_until", cooldownUntil).apply()
                                                            awaitingRewardVerification = true
                                                            onRewardedAdCompleted()
                                                            adScope.launch {
                                                                repeat(10) {
                                                                    delay(2000)
                                                                    onLoadSecureWallet { balance, errorText ->
                                                                        if (balance != null) {
                                                                            secureWalletCoins = balance
                                                                            secureWalletError = null
                                                                            if (balance > rewardBalanceBefore) {
                                                                                awaitingRewardVerification = false
                                                                            }
                                                                        } else if (!errorText.isNullOrBlank()) {
                                                                            secureWalletError = errorText
                                                                        }
                                                                    }
                                                                    if (!awaitingRewardVerification) return@launch
                                                                }
                                                                if (awaitingRewardVerification) {
                                                                    rewardedAdError = "Google verification is taking longer than expected. Refresh your wallet later."
                                                                    awaitingRewardVerification = false
                                                                }
                                                            }
                                                            loadRewardedAd()
                                                        }
                                                    }
                                                }
                                            } else if (ad == null) {
                                                loadRewardedAd()
                                            }
                                        },
                                        enabled = rewardedCooldownRemaining <= 0L && !rewardedAdLoading && !preparingRewardedAd && !awaitingRewardVerification && rewardedAd != null,
                                        modifier = Modifier.fillMaxWidth().testTag("claim_rewarded_ad_button")
                                    ) {
                                        Text(when { rewardedCooldownRemaining > 0L -> "Available in %02d:%02d".format(rewardedCooldownRemaining / 60000L, (rewardedCooldownRemaining / 1000L) % 60L); preparingRewardedAd -> "Preparing…"; awaitingRewardVerification -> "Verifying…"; rewardedAdLoading -> "Loading…"; else -> "Watch video" })
                                    }
                                }
                            }
                        }
                    }

                    // Eligibility Progress
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (videoEligible) Icons.Filled.CheckCircle else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text("Video Content Monetization", style = MaterialTheme.typography.titleMedium)
                                }
                                if (profile.monetizationSuspended && !isAdmin) {
                                    Text("Suspended by admin for policy review.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                } else {
                                    val folProg = (profile.followersCount.toFloat() / config.minFollowersVideo.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                    val viewProg = (profile.qualifyingViews.toFloat() / config.minViewsVideo.coerceAtLeast(1L)).coerceIn(0f, 1f)
                                    Text("Followers: ${profile.followersCount} / ${config.minFollowersVideo}", style = MaterialTheme.typography.labelMedium)
                                    LinearProgressIndicator(progress = { folProg }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)))
                                    Text("Qualifying views: ${profile.qualifyingViews} / ${config.minViewsVideo}", style = MaterialTheme.typography.labelMedium)
                                    LinearProgressIndicator(progress = { viewProg }, modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)))
                                    Text(
                                        if (videoEligible) "Unlocked! Earnings analytics active." else "Auto-unlocks once both thresholds are reached.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (videoEligible) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text("LIVE Monetization (${profile.followersCount}/${config.minFollowersLive} followers)", style = MaterialTheme.typography.labelMedium)
                                        Text(
                                            if (liveEligible) "LIVE streaming, gifts & stars unlocked" else "Reach ${config.minFollowersLive} followers to unlock LIVE",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    OutlinedButton(onClick = onOpenLive) { Text("LIVE") }
                                }
                            }
                        }
                    }

                    // Referral Dashboard
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Invite Friends (+${formatCoins(config.referralBonusCoins)} Coins)", style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(referralCode, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                        IconButton(onClick = { clipboard.setText(AnnotatedString(referralCode)) }) {
                                            Icon(Icons.Filled.ContentCopy, contentDescription = "Copy referral code")
                                        }
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = redeemInput,
                                        onValueChange = { redeemInput = it.uppercase().take(20) },
                                        label = { Text("Enter friend's code") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(onClick = { onRedeemReferral(redeemInput); redeemInput = "" }, enabled = redeemInput.isNotBlank()) {
                                        Text("Apply")
                                    }
                                }
                                Text("${referrals.size} referral(s) tracked. Self-referrals and duplicate accounts are blocked by security rules.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    // Survey Tasks
                    item {
                        Text("Survey & Task Rewards", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
                    }
                    if (surveys.isEmpty()) {
                        item {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Text("No active surveys right now. Admins can publish new reward tasks from the Control Center.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
                            }
                        }
                    } else {
                        items(surveys, key = { it.id }) { task ->
                            val existingClaim = mySurveyClaims.firstOrNull { it.surveyId == task.id }
                            val isPromotion = task.taskType == "promotion"
                            val alreadySubmitted = !isPromotion && existingClaim != null
                            GlassCard(modifier = Modifier.fillMaxWidth(), onClick = {
                                if (isPromotion) runCatching { adContext.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(task.promotionUrl))) }
                                else if (!alreadySubmitted) activeSurvey = task
                            }) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleMedium)
                                        Text(task.description.ifBlank { task.question }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2)
                                        if (isPromotion) Text(task.promotionPlatform.ifBlank { "Promotion" } + " · Open link", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        if (alreadySubmitted) Text(
                                            if (existingClaim?.status == "approved") "Completed · Reward approved"
                                            else if (existingClaim?.status == "rejected") "Rejected · Contact support"
                                            else "Submitted · Awaiting admin review",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                    }
                                    Surface(color = if (alreadySubmitted) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(10.dp)) {
                                        Text(if (isPromotion) "Visit" else if (alreadySubmitted) "Locked" else "+${formatCoins(task.rewardCoins)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Gifts & Stars + Fan Subscriptions
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Virtual Gifts & Stars", style = MaterialTheme.typography.titleMedium)
                                }
                                val target = giftRecipient
                                if (target == null) {
                                    Text("Invite another creator to send gifts or start fan subscriptions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Text("Recipient: @${target.handle}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(DEFAULT_GIFT_CATALOG, key = { it.id }) { gift ->
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceVariant,
                                                shape = RoundedCornerShape(14.dp),
                                                modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { onSendGift(target, gift) }
                                            ) {
                                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(gift.emoji, fontSize = 24.sp)
                                                    Text(gift.name, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                                                    Text("${formatCoins(gift.coins)} c", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { onSubscribeCreator(target, "Inner Circle", 500.0) },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Subscribe to @${target.handle} (500 coins/mo)")
                                    }
                                }
                                Text("Received gifts: ${giftsReceived.size} · Active subscriptions: ${subscriptions.size}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            } else {
                // WALLET & PAYOUTS TAB
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Coin Wallet Balance", style = MaterialTheme.typography.titleMedium)
                                }
                                Text(
                                    "${formatCoins(wallet.availableCoins)} Coins",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "Est. USD Value: $${String.format("%.2f", coinsToUsd(wallet.availableCoins))} · Rate: 10,000 coins = $10 USD",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Pending", formatCoins(wallet.pendingCoins), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                    MetricPill("Lifetime", formatCoins(wallet.totalEarnedCoins), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    MetricPill("Stars", wallet.starsBalance.toString(), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MetricPill("Referrals", formatCoins(wallet.referralCoins), MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                                    MetricPill("Surveys", formatCoins(wallet.surveyCoins), MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                                    MetricPill("Ads", formatCoins(wallet.rewardAdCoins), MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // KYC status + Payout actions
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Text("Identity Verification & Payouts", style = MaterialTheme.typography.titleMedium)
                                }
                                if (kyc?.status == "verified") {
                                    Text(
                                        "✓ KYC VERIFIED",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else if (kyc?.status == "rejected") {
                                    Text("KYC REJECTED", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                                    Text(
                                        "Reason: ${kyc.reviewerNote.ifBlank { "Please contact DEER Support for details." }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    Text(
                                        "KYC status: ${when (kyc?.status) { "pending" -> "Under review"; else -> "Not submitted" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    "Minimum withdrawal: 10,000 coins (USD 10 equivalent)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { showKycDialog = true }, modifier = Modifier.weight(1f).testTag("open_kyc_button")) {
                                        Text(if (kyc == null) "Verify ID" else "Update KYC")
                                    }
                                    Button(onClick = { showPayoutDialog = true }, modifier = Modifier.weight(1f).testTag("request_payout_button")) {
                                        Text("Withdraw")
                                    }
                                }
                                Text(
                                    "Withdrawals are reviewed by DEER Finance. Bank transfers are manual and are sent only after approval. Never share your PIN or OTP.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    item { Text("Withdrawal History", style = MaterialTheme.typography.titleLarge) }
                    if (payouts.isEmpty()) {
                        item { Text("No withdrawal requests yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(payouts, key = { it.id }) { p ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${p.method.uppercase()} · $${String.format("%.2f", p.usdAmount)}", style = MaterialTheme.typography.titleSmall)
                                        Text("${formatCoins(p.coinsRequested)} coins · ${p.accountLabel}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(p.status.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }

                    item { Text("Transaction History", style = MaterialTheme.typography.titleLarge) }
                    if (transactions.isEmpty()) {
                        item { Text("No coin transactions yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tx.description, style = MaterialTheme.typography.bodyMedium)
                                        Text(tx.category.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text("+${formatCoins(tx.amountCoins)}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Gift Animation Burst Overlay
        AnimatedVisibility(
            visible = giftBurst != null,
            enter = fadeIn() + scaleIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            giftBurst?.let { g ->
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    shape = RoundedCornerShape(28.dp),
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                ) {
                    Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(g.emoji, fontSize = 56.sp)
                        Text(g.name, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        Text("${formatCoins(g.coins)} Coins Sent!", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }

    activeSurvey?.takeIf { task -> mySurveyClaims.none { it.surveyId == task.id } }?.let { task ->
        val surveyOptions = remember(task.id, task.options) {
            task.options.map { it.trim() }.filter { it.isNotEmpty() }.ifEmpty { listOf("Yes", "No") }
        }
        var selectedOption by remember(task.id) { mutableStateOf(surveyOptions.first()) }
        var submittingSurvey by remember(task.id) { mutableStateOf(false) }
        var surveySubmitError by remember(task.id) { mutableStateOf<String?>(null) }
        Dialog(onDismissRequest = { if (!submittingSurvey) activeSurvey = null }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(task.title, style = MaterialTheme.typography.titleLarge)
                    Text(task.question, style = MaterialTheme.typography.bodyMedium)
                    surveyOptions.forEach { opt ->
                        FilterChip(selected = selectedOption == opt, onClick = { selectedOption = opt }, label = { Text(opt) }, modifier = Modifier.fillMaxWidth())
                    }
                    if (!surveySubmitError.isNullOrBlank()) {
                        Text(surveySubmitError!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { activeSurvey = null }, enabled = !submittingSurvey) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                submittingSurvey = true
                                surveySubmitError = null
                                onCompleteSurvey(task, selectedOption) { success, error ->
                                    submittingSurvey = false
                                    if (success) activeSurvey = null else surveySubmitError = error
                                }
                            },
                            enabled = !submittingSurvey
                        ) {
                            if (submittingSurvey) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                            else Text("Submit for review")
                        }
                    }
                }
            }
        }
    }

    if (showKycDialog) {
        var fullName by remember { mutableStateOf(kyc?.fullName ?: profile.displayName) }
        var phone by remember { mutableStateOf(kyc?.phoneNumber ?: "") }
        var docType by remember { mutableStateOf(kyc?.idDocumentType ?: "passport") }
        var last4 by remember { mutableStateOf(kyc?.idLastFour ?: "") }
        var country by remember { mutableStateOf(kyc?.country ?: "") }
        var selfieOk by remember { mutableStateOf(kyc?.selfieConfirmed ?: false) }
        var idFrontImageUri by remember { mutableStateOf<Uri?>(null) }
        var idBackImageUri by remember { mutableStateOf<Uri?>(null) }
        var submitting by remember { mutableStateOf(false) }
        val idFrontImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> idFrontImageUri = uri }
        val idBackImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> idBackImageUri = uri }

        Dialog(onDismissRequest = { showKycDialog = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("DEER Identity Verification", style = MaterialTheme.typography.titleLarge)
                    Text("Verify your identity to request withdrawals. Upload clear photos of both sides of your own valid government ID. Your document is stored in restricted Firebase Storage and reviewed by DEER staff.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Legal Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("passport", "national_id", "drivers_license")) { d ->
                            FilterChip(selected = docType == d, onClick = {
                                docType = d
                                if (d != "national_id") idBackImageUri = null
                            }, label = { Text(d.replace("_", " ").uppercase()) })
                        }
                    }
                    OutlinedTextField(value = last4, onValueChange = { last4 = it.filter { c -> c.isDigit() }.take(4) }, label = { Text("Last 4 digits of ID (reference only)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedButton(onClick = { idFrontImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (idFrontImageUri == null) "Upload ID photo — FRONT side" else "Front side selected ✓")
                    }
                    if (docType == "national_id") {
                        OutlinedButton(onClick = { idBackImagePicker.launch("image/*") }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (idBackImageUri == null) "Upload National ID — BACK side" else "Back side selected ✓")
                        }
                    }
                    Text(
                        if (docType == "national_id") "Both sides of the National ID are required. Accepted: clear JPG, PNG or WebP images, up to 8 MB each."
                        else "Upload the FRONT side only. Accepted: clear JPG, PNG or WebP image, up to 8 MB.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(value = country, onValueChange = { country = it }, label = { Text("Country") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = selfieOk, onCheckedChange = { selfieOk = it })
                        Text("I confirm my selfie matches my ID document.", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(onClick = { showKycDialog = false }, enabled = !submitting) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                submitting = true
                                onSubmitKyc(fullName, phone, docType, last4, country, selfieOk, idFrontImageUri, idBackImageUri) { success ->
                                    submitting = false
                                    if (success) showKycDialog = false
                                }
                            },
                            enabled = !submitting && fullName.trim().length >= 3 && phone.trim().length >= 7 && last4.length == 4 && country.isNotBlank() && selfieOk && idFrontImageUri != null && (docType != "national_id" || idBackImageUri != null)
                        ) {
                            if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Submit for review")
                        }
                    }
                }
            }
        }
    }

    if (showPayoutDialog) {
        var method by remember { mutableStateOf("bank_transfer") }
        var account by remember { mutableStateOf("") }
        var holder by remember { mutableStateOf(profile.displayName.ifBlank { profile.handle }) }
        var bank by remember { mutableStateOf("") }
        var branch by remember { mutableStateOf("") }
        var accountNumber by remember { mutableStateOf("") }
        var coinsText by remember { mutableStateOf("10000") }
        val coins = coinsText.toDoubleOrNull() ?: 0.0
        val bankValid = holder.trim().length >= 2 && bank.trim().length >= 2 &&
            branch.trim().isNotEmpty() && accountNumber.filterNot { it.isWhitespace() }.matches(Regex("[A-Za-z0-9-]{6,24}"))

        Dialog(onDismissRequest = { showPayoutDialog = false }) {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(24.dp)) {
                LazyColumn(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item { Text("Bank Withdrawal", style = MaterialTheme.typography.titleLarge) }
                    item {
                        when {
                            secureWalletLoading -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                                Text("Loading secure wallet balance…", style = MaterialTheme.typography.bodyMedium)
                            }
                            secureWalletCoins != null -> Text("Available DEER wallet balance: ${formatCoins(secureWalletCoins!!)} coins", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                            else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Wallet balance could not be loaded: ${secureWalletError ?: "Please try again."}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                                OutlinedButton(onClick = {
                                    secureWalletLoading = true
                                    secureWalletError = null
                                    onLoadSecureWallet { balance, error ->
                                        secureWalletCoins = balance
                                        secureWalletError = error
                                        secureWalletLoading = false
                                    }
                                }) { Text("Retry balance") }
                            }
                        }
                    }
                    item { Text("Your bank details are encrypted. Minimum withdrawal is 10,000 coins. Requests are reviewed manually by DEER Finance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    item { OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Account holder name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = bank, onValueChange = { bank = it }, label = { Text("Bank name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch name") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it.filter { c -> c.isLetterOrDigit() || c == '-' }.take(24) }, label = { Text("Bank account number") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item { OutlinedTextField(value = coinsText, onValueChange = { coinsText = it.filter { c -> c.isDigit() }.take(10) }, label = { Text("Withdrawal coins") }, singleLine = true, modifier = Modifier.fillMaxWidth()) }
                    item {
                        Text("Only submit your own bank account. The request will be reviewed by the finance team; this does not trigger an automatic bank transfer.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            OutlinedButton(onClick = { showPayoutDialog = false }) { Text("Cancel") }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                onRequestBankPayout(holder, bank, branch, accountNumber, coins) {
                                    showPayoutDialog = false
                                    secureWalletLoading = true
                                    onLoadSecureWallet { balance, error ->
                                        secureWalletCoins = balance
                                        secureWalletError = error
                                        secureWalletLoading = false
                                    }
                                }
                            }, enabled = !secureWalletLoading && secureWalletCoins != null && bankValid && coins >= 10000.0 && coins <= (secureWalletCoins ?: 0.0)) { Text("Submit withdrawal") }
                        }
                    }
                }
            }
        }
    }
}

 
private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
