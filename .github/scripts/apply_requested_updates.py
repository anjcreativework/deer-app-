from pathlib import Path
root = Path(".")

def change(path, old, new, label):
    p = root / path
    s = p.read_text()
    if old not in s:
        if new in s:
            print("Already patched:", label)
            return
        raise SystemExit("Patch anchor missing: " + label)
    p.write_text(s.replace(old, new, 1))
    print("Patched:", label)

# Persist marketplace currency codes and format minor units according to each currency.
change(
    "app/src/main/java/com/example/data/DeerModels.kt",
    '    val priceCents: Long = 0L,\n    val posterPreset: String = "cyber_city",',
    '    val priceCents: Long = 0L,\n    val currencyCode: String = "USD",\n    val posterPreset: String = "cyber_city",',
    "marketplace item currency field"
)
change(
    "app/src/main/java/com/example/data/DeerModels.kt",
    '    val priceCents: Long = 0L,\n    val status: String = "requested",',
    '    val priceCents: Long = 0L,\n    val currencyCode: String = "USD",\n    val status: String = "requested",',
    "marketplace order currency field"
)
change(
    "app/src/main/java/com/example/data/DeerModels.kt",
    '''fun formatPrice(cents: Long): String {
    if (cents <= 0L) return "FREE"
    val dollars = cents / 100.0
    return String.format("$%.2f", dollars)
}''',
    '''fun formatPrice(minorUnits: Long, currencyCode: String = "USD"): String {
    if (minorUnits <= 0L) return "FREE"
    val currency = runCatching { java.util.Currency.getInstance(currencyCode) }.getOrNull()
    val digits = (currency?.defaultFractionDigits ?: 2).coerceIn(0, 3)
    val divisor = Math.pow(10.0, digits.toDouble())
    val amount = minorUnits / divisor
    return "${currency?.currencyCode ?: currencyCode} ${String.format(java.util.Locale.US, "%.${digits}f", amount)}"
}''',
    "currency-aware price formatter"
)

repo = "app/src/main/java/com/example/data/CommerceAdminRepository.kt"
s = (root / repo).read_text()
s = s.replace("        priceDollars: Double,\n        posterPreset: String", "        priceAmount: Double,\n        currencyCode: String,\n        posterPreset: String", 1)
s = s.replace(
    '        val cents = (priceDollars * 100.0).toLong().coerceIn(0L, 10_000_000L)\n        val ref = db.collection("marketplace_items").document()',
    '        val cleanCurrency = runCatching { java.util.Currency.getInstance(currencyCode.uppercase()).currencyCode }.getOrElse { "LKR" }\n        val fractionDigits = java.util.Currency.getInstance(cleanCurrency).defaultFractionDigits.coerceIn(0, 3)\n        val minorUnits = (priceAmount * Math.pow(10.0, fractionDigits.toDouble())).toLong().coerceIn(0L, 10_000_000_000L)\n        val ref = db.collection("marketplace_items").document()',
    1
)
s = s.replace('"priceCents" to cents,\n                "posterPreset"', '"priceCents" to minorUnits,\n                "currencyCode" to cleanCurrency,\n                "posterPreset"', 1)
s = s.replace('"priceCents" to item.priceCents,\n                    "status" to "requested",', '"priceCents" to item.priceCents,\n                    "currencyCode" to item.currencyCode,\n                    "status" to "requested",', 1)
(root / repo).write_text(s)

vm = "app/src/main/java/com/example/ui/DeerViewModel.kt"
s = (root / vm).read_text()
s = s.replace("        priceDollars: Double,\n        posterPreset: String,\n        onDone: () -> Unit", "        priceAmount: Double,\n        currencyCode: String,\n        posterPreset: String,\n        onDone: () -> Unit", 1)
s = s.replace("commerceRepo.createMarketplaceItem(profile, title, description, category, priceDollars, posterPreset)", "commerceRepo.createMarketplaceItem(profile, title, description, category, priceAmount, currencyCode, posterPreset)", 1)
(root / vm).write_text(s)

screen = "app/src/main/java/com/example/ui/screens/CreatorMarketplaceAdminScreens.kt"
s = (root / screen).read_text()
s = s.replace("import androidx.compose.material3.FilterChip\n", "import androidx.compose.material3.FilterChip\nimport androidx.compose.material3.DropdownMenu\nimport androidx.compose.material3.DropdownMenuItem\n", 1)
s = s.replace("import androidx.compose.foundation.layout.height\n", "import androidx.compose.foundation.layout.height\nimport androidx.compose.foundation.layout.heightIn\n", 1)
s = s.replace("import com.example.data.formatPrice\n", "import com.example.data.formatPrice\nimport java.util.Currency\n", 1)
s = s.replace(
    "onCreateListing: (title: String, desc: String, category: String, price: Double, preset: String) -> Unit,",
    "onCreateListing: (title: String, desc: String, category: String, price: Double, currencyCode: String, preset: String) -> Unit,",
    1
)
s = s.replace("formatPrice(ord.priceCents)", "formatPrice(ord.priceCents, ord.currencyCode)")
s = s.replace("formatPrice(item.priceCents)", "formatPrice(item.priceCents, item.currencyCode)")
s = s.replace(
    "onCreate = { title, desc, cat, price, preset ->\n                onCreateListing(title, desc, cat, price, preset)",
    "onCreate = { title, desc, cat, price, currencyCode, preset ->\n                onCreateListing(title, desc, cat, price, currencyCode, preset)",
    1
)
s = s.replace(
    '''    onCreate: (String, String, String, Double, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LUTs") }
    var priceText by remember { mutableStateOf("14.99") }
    var preset by remember { mutableStateOf("holo_deer") }''',
    '''    onCreate: (String, String, String, Double, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("LUTs") }
    var priceText by remember { mutableStateOf("14.99") }
    var currencyCode by remember { mutableStateOf("LKR") }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    val currencies = remember { Currency.getAvailableCurrencies().filter { it.currencyCode.length == 3 }.sortedBy { it.currencyCode } }
    var preset by remember { mutableStateOf("holo_deer") }''',
    1
)
old = '''                OutlinedTextField(value = priceText, onValueChange = { priceText = it }, label = { Text("Price (USD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())'''
new = '''                OutlinedTextField(value = priceText, onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' }.take(14) }, label = { Text("Price ($currencyCode)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { currencyMenuExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Currency: $currencyCode  ▾")
                    }
                    DropdownMenu(expanded = currencyMenuExpanded, onDismissRequest = { currencyMenuExpanded = false }, modifier = Modifier.heightIn(max = 360.dp)) {
                        currencies.forEach { currency ->
                            DropdownMenuItem(
                                text = { Text("${currency.currencyCode} — ${currency.getDisplayName(java.util.Locale.ENGLISH)}") },
                                onClick = { currencyCode = currency.currencyCode; currencyMenuExpanded = false }
                            )
                        }
                    }
                }'''
if old not in s and "Currency: $currencyCode" not in s:
    raise SystemExit("Marketplace price field patch anchor missing")
s = s.replace(old, new, 1)
s = s.replace(
    "onClick = { onCreate(title, desc, category, priceText.toDoubleOrNull() ?: 0.0, preset) },",
    "onClick = { onCreate(title, desc, category, priceText.toDoubleOrNull() ?: 0.0, currencyCode, preset) },",
    1
)
(root / screen).write_text(s)

app = "app/src/main/java/com/example/ui/DeerApp.kt"
s = (root / app).read_text()
s = s.replace(
    "onCreateListing = { t, d, c, p, pr -> vm.createListing(t, d, c, p, pr) {} },",
    "onCreateListing = { t, d, c, p, currency, pr -> vm.createListing(t, d, c, p, currency, pr) {} },",
    1
)
(root / app).write_text(s)

change(
    "app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt",
    "Claim +${formatCoins(config.dailyBonusCoins)} coins once per account each day (server-timestamp checked).",
    "Claim +${formatCoins(config.dailyBonusCoins)} coins once per account each day.",
    "remove internal timestamp note from bonus copy"
)

colors = "app/src/main/res/values/colors.xml"
s = (root / colors).read_text()
if "deer_splash_bg" not in s:
    s = s.replace("</resources>", '    <color name="deer_splash_bg">#FF070A13</color>\n</resources>')
(root / colors).write_text(s)

theme = "app/src/main/res/values/themes.xml"
s = (root / theme).read_text()
s = s.replace(
    '<item name="android:windowBackground">@color/deer_obsidian</item>',
    '<item name="android:windowBackground">@color/deer_splash_bg</item>',
    1
)
(root / theme).write_text(s)
print("Requested marketplace, monetization label and splash background changes applied.")


// Enforce a 30-minute rewarded-ad cooldown in the client UI. The Cloudflare
// Worker remains authoritative; this local timer only mirrors verified credits.
wallet = "app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt"
s = (root / wallet).read_text()
def patch_rewarded(old_text, new_text, label):
    global s
    if new_text in s:
        print("Already applied:", label)
        return
    if old_text not in s:
        raise SystemExit("Rewarded cooldown patch anchor missing: " + label)
    s = s.replace(old_text, new_text, 1)
    print("Patched:", label)

patch_rewarded(
'''    var awaitingRewardVerification by remember { mutableStateOf(false) }
    var rewardBalanceBefore by remember { mutableStateOf(0.0) }
    var rewardedAdError by remember { mutableStateOf<String?>(null) }''',
'''    var awaitingRewardVerification by remember { mutableStateOf(false) }
    var rewardBalanceBefore by remember { mutableStateOf(0.0) }
    val rewardedPrefs = remember { adContext.getSharedPreferences("deer_rewarded_ads", Context.MODE_PRIVATE) }
    var rewardedCooldownUntil by remember { mutableStateOf(rewardedPrefs.getLong("cooldown_until", 0L)) }
    var cooldownClock by remember { mutableStateOf(System.currentTimeMillis()) }
    val rewardedCooldownRemaining = (rewardedCooldownUntil - cooldownClock).coerceAtLeast(0L)
    var rewardedAdError by remember { mutableStateOf<String?>(null) }''',
"persist 30-minute rewarded cooldown")
patch_rewarded(
'''    fun loadRewardedAd() {
        if (rewardedAdLoading || rewardedAd != null) return''',
'''    fun loadRewardedAd() {
        if (rewardedAdLoading || rewardedAd != null || rewardedCooldownUntil > System.currentTimeMillis()) return''',
"do not preload during rewarded cooldown")
patch_rewarded(
'''    LaunchedEffect(adConfig.adsEnabled, adConfig.rewardedEnabled, isAdmin) {
        if (isAdmin || (adConfig.adsEnabled && adConfig.rewardedEnabled)) loadRewardedAd()
    }''',
'''    LaunchedEffect(adConfig.adsEnabled, adConfig.rewardedEnabled, isAdmin) {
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
    }''',
"restore and tick rewarded cooldown")
patch_rewarded(
'''                                                                            if (balance > rewardBalanceBefore) awaitingRewardVerification = false''',
'''                                                                            if (balance > rewardBalanceBefore) {
                                                                                awaitingRewardVerification = false
                                                                                val cooldownUntil = System.currentTimeMillis() + 30L * 60L * 1000L
                                                                                rewardedCooldownUntil = cooldownUntil
                                                                                rewardedPrefs.edit().putLong("cooldown_until", cooldownUntil).apply()
                                                                            }''',
"start cooldown only after verified wallet credit")
patch_rewarded(
'''                                        if (rewardedAdError != null) Text("Ad unavailable: " + rewardedAdError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)''',
'''                                        if (rewardedCooldownRemaining > 0L) {
                                            val totalSeconds = (rewardedCooldownRemaining + 999L) / 1000L
                                            val minutes = totalSeconds / 60L
                                            val seconds = totalSeconds % 60L
                                            Text("Next rewarded video in %02d:%02d".format(minutes, seconds),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (rewardedAdError != null) Text("Ad unavailable: " + rewardedAdError, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)''',
"show rewarded cooldown countdown")
patch_rewarded(
'''enabled = !rewardedAdLoading && !preparingRewardedAd && !awaitingRewardVerification && rewardedAd != null,''',
'''enabled = rewardedCooldownRemaining <= 0L && !rewardedAdLoading && !preparingRewardedAd && !awaitingRewardVerification && rewardedAd != null,''',
"disable rewarded button during cooldown")
patch_rewarded(
'''Text(when { preparingRewardedAd -> "Preparing…"; awaitingRewardVerification -> "Verifying…"; rewardedAdLoading -> "Loading…"; else -> "Watch video" })''',
'''Text(when { rewardedCooldownRemaining > 0L -> "Available in %02d:%02d".format(rewardedCooldownRemaining / 60000L, (rewardedCooldownRemaining / 1000L) % 60L); preparingRewardedAd -> "Preparing…"; awaitingRewardVerification -> "Verifying…"; rewardedAdLoading -> "Loading…"; else -> "Watch video" })''',
"show remaining cooldown on rewarded button")
(root / wallet).write_text(s)
print("Rewarded-video 30-minute cooldown UI patch applied.")
