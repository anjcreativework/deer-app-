from pathlib import Path
import json

def patch(rel, pairs):
    p = Path(rel)
    s = p.read_text(encoding="utf-8")
    for old, new, label in pairs:
        if old not in s:
            if new in s or (label == "KYC validation" and "require(selfieConfirmed)" in s) or (label == "KYC file validation" and "uploadedSize" in s):
                continue
            raise SystemExit(f"Missing patch target in {rel}: {label}")
        s = s.replace(old, new, 1)
    p.write_text(s, encoding="utf-8")
    print("PATCHED", rel)

patch("app/src/main/java/com/example/data/MonetizationRepository.kt", [
("auth.currentUser?.getIdToken(false)?.await()?.token", "auth.currentUser?.getIdToken(true)?.await()?.token", "force refresh secure API token"),
('''        require(selfieConfirmed) { "Please confirm the ID/selfie details." }''', '''        require(fullName.trim().length >= 3) { "Enter your full legal name as shown on the ID." }
        require(phone.trim().length >= 7) { "Enter a valid mobile number." }
        require(idLastFour.filter { it.isDigit() }.length == 4) { "Enter the last 4 digits of your ID." }
        require(country.trim().isNotBlank()) { "Enter your country." }
        require(selfieConfirmed) { "Please confirm that the ID belongs to you." }''', "KYC validation"),
('''        require((upload.metadata?.sizeBytes ?: 0L) <= 8L * 1024L * 1024L) { "ID photo must be 8 MB or smaller." }''', '''        val uploadedSize = upload.metadata?.sizeBytes ?: 0L
        require(uploadedSize in 1L..(8L * 1024L * 1024L)) { "ID photo must be larger than 0 bytes and no more than 8 MB." }
        val contentType = upload.metadata?.contentType.orEmpty()
        require(contentType in listOf("image/jpeg", "image/png", "image/webp")) { "Upload the ID as a JPG, PNG or WebP image." }''', "KYC file validation"),

])

patch("app/src/main/java/com/example/ui/screens/SurveyNetworkScreen.kt", [
("user.getIdToken(false)", "user.getIdToken(true)", "force refresh admin API token"),
("""            } catch (e: Exception) { message = e.message ?: "Could not load survey network." }
            loading = false""",
"""            } catch (e: Exception) {
                surveys = emptyList()
                clients = emptyList()
                payouts = emptyList()
                overview = JSONObject()
                val detail = e.message ?: "Could not load survey network."
                message = if (detail.contains("401") || detail.contains("UNAUTHORIZED", ignoreCase = true)) {
                    "Sign-in token was rejected. Please sign out, sign in again, then refresh."
                } else detail
            }
            loading = false""", "show API authentication failure")
])

patch("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt", [
("import androidx.compose.material3.Checkbox\n", "import androidx.compose.material3.Checkbox\nimport androidx.compose.material3.CircularProgressIndicator\n", "progress import"),
("onSubmitKyc: (fullName: String, phone: String, docType: String, last4: String, country: String, selfieOk: Boolean, idImage: Uri?) -> Unit,", "onSubmitKyc: (fullName: String, phone: String, docType: String, last4: String, country: String, selfieOk: Boolean, idImage: Uri?, onResult: (Boolean) -> Unit) -> Unit,", "KYC result callback"),
("""    var secureWalletCoins by remember { mutableStateOf<Double?>(null) }
    var secureWalletError by remember { mutableStateOf<String?>(null)""",
"""    var secureWalletCoins by remember { mutableStateOf<Double?>(null) }
    var secureWalletError by remember { mutableStateOf<String?>(null) }
    var secureWalletLoading by remember { mutableStateOf(true) }""", "wallet loading state"),
("onLoadSecureWallet { balance, error -> secureWalletCoins = balance; secureWalletError = error }",
"""onLoadSecureWallet { balance, error ->
            secureWalletCoins = balance
            secureWalletError = error
            secureWalletLoading = false
        }""", "wallet initial result"),
('"Payouts are reviewed by DEER. Bank transfers are processed manually after approval. Keep your ID and bank details accurate."', '"Withdrawals are reviewed by DEER Finance. Bank transfers are manual and are sent only after approval. Never share your PIN or OTP."', "payout notice"),
("""        var selfieOk by remember { mutableStateOf(kyc?.selfieConfirmed ?: false) }
        var idImageUri by remember { mutableStateOf<Uri?>(null) }
        val idImagePicker""",
"""        var selfieOk by remember { mutableStateOf(kyc?.selfieConfirmed ?: false) }
        var idImageUri by remember { mutableStateOf<Uri?>(null) }
        var submitting by remember { mutableStateOf(false) }
        val idImagePicker""", "KYC submission state"),
('Text("Submit a clear photo of your government-issued ID. Your details are sent securely for manual review."', 'Text("Verify your identity to request withdrawals. Upload the front of your own valid government ID. Your document is stored in restricted Firebase Storage and reviewed by DEER staff."', "KYC instructions"),
("""                        OutlinedButton(onClick = { showKycDialog = false }) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { onSubmitKyc(fullName, phone, docType, last4, country, selfieOk, idImageUri); showKycDialog = false },
                            enabled = fullName.isNotBlank() && phone.isNotBlank() && last4.length == 4 && country.isNotBlank() && selfieOk && idImageUri != null
                        ) { Text("Submit") }""",
"""                        OutlinedButton(onClick = { showKycDialog = false }, enabled = !submitting) { Text("Cancel") }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                submitting = true
                                onSubmitKyc(fullName, phone, docType, last4, country, selfieOk, idImageUri) { success ->
                                    submitting = false
                                    if (success) showKycDialog = false
                                }
                            },
                            enabled = !submitting && fullName.trim().length >= 3 && phone.trim().length >= 7 && last4.length == 4 && country.isNotBlank() && selfieOk && idImageUri != null
                        ) {
                            if (submitting) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp) else Text("Submit for review")
                        }""", "KYC keep open on failure"),
("""                    item { Text(when { secureWalletCoins != null -> "Available DEER wallet balance: ${formatCoins(secureWalletCoins!!)} coins"; secureWalletError != null -> "Wallet balance unavailable: $secureWalletError"; else -> "Checking secure wallet balance…" }, style = MaterialTheme.typography.bodyMedium, color = if (secureWalletError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary) }
                    item { Text("Bank account details are encrypted before being stored. Minimum withdrawal: 10,000 coins.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }""",
"""                    item {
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
                    item { Text("Your bank details are encrypted. Minimum withdrawal is 10,000 coins. Requests are reviewed manually by DEER Finance.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }""", "wallet error and retry UI"),
("""                                    showPayoutDialog = false
                                    onLoadSecureWallet { balance, error -> secureWalletCoins = balance; secureWalletError = error }""",
"""                                    showPayoutDialog = false
                                    secureWalletLoading = true
                                    onLoadSecureWallet { balance, error ->
                                        secureWalletCoins = balance
                                        secureWalletError = error
                                        secureWalletLoading = false
                                    }""", "refresh after withdrawal"),
("}, enabled = secureWalletCoins != null && bankValid && coins >= 10000.0 && coins <= (secureWalletCoins ?: 0.0))",
"}, enabled = !secureWalletLoading && secureWalletCoins != null && bankValid && coins >= 10000.0 && coins <= (secureWalletCoins ?: 0.0))", "disable submit while balance unavailable")
])

# Keep wallet dialogs inside the root Box composable.
wallet_path = Path("app/src/main/java/com/example/ui/screens/MonetizationWalletScreen.kt")
wallet_source = wallet_path.read_text(encoding="utf-8")
box_close = "        }\n    }\n\n    activeSurvey?.let { task ->"
if box_close in wallet_source:
    wallet_source = wallet_source.replace(box_close, "        }\n\n    activeSurvey?.let { task ->", 1)
    final_close = "\n    }\n}"
    pos = wallet_source.rfind(final_close)
    if pos < 0:
        raise SystemExit("Could not relocate wallet root Box closing brace")
    wallet_source = wallet_source[:pos] + "\n    }" + wallet_source[pos:]
    wallet_path.write_text(wallet_source, encoding="utf-8")
    print("PATCHED wallet dialog composable scope")
elif "activeSurvey?.let { task ->" in wallet_source and wallet_source.rfind("\n    }\n}") > wallet_source.index("activeSurvey?.let { task ->"):
    print("Wallet dialog composable scope already patched")
else:
    raise SystemExit("Wallet dialog composable scope anchor missing")

patch("app/src/main/java/com/example/ui/DeerPlatformViewModel.kt", [
("""        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.submitKyc(profile, fullName, phone, docType, idLastFour, country, selfieConfirmed, idImage)
                .onSuccess {
                    emitToast("Identity verification submitted")
                    onDone()
                }
                .onFailure { emitToast(friendlyError(it, "Could not submit verification")) }
        }
    }""",
"""        onResult: (Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            monetizationRepo.submitKyc(profile, fullName, phone, docType, idLastFour, country, selfieConfirmed, idImage)
                .onSuccess {
                    emitToast("Identity document uploaded. Verification is pending review.")
                    onResult(true)
                }
                .onFailure {
                    emitToast(friendlyError(it, "Could not submit verification"))
                    onResult(false)
                }
        }
    }""", "KYC result callback")
])

patch("app/src/main/java/com/example/ui/DeerApp.kt", [
("onSubmitKyc = { fn, ph, dt, l4, co, ok, image -> platformVm.submitKyc(safeProfile, fn, ph, dt, l4, co, ok, image) },",
 "onSubmitKyc = { fn, ph, dt, l4, co, ok, image, result -> platformVm.submitKyc(safeProfile, fn, ph, dt, l4, co, ok, image, result) },", "wire KYC result callback")
])

cfg = Path("firebase.json")
data = json.loads(cfg.read_text(encoding="utf-8"))
data["storage"] = {"rules": "storage.rules"}
cfg.write_text(json.dumps(data, indent=2) + "\n", encoding="utf-8")
print("PATCHED firebase.json")
