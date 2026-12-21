from pathlib import Path
import re

p = Path("app/src/main/java/com/example/data/MonetizationRepository.kt")
s = p.read_text()
pattern = re.compile(r'    suspend fun claimDailyBonus\\(bonusCoins: Double\\): Result<Unit> = runWrite\\(OperationType.CREATE, "daily_claims"\\) \\{.*?\\n    \\}\\n\\n    suspend fun redeemReferralCode\\(', re.S)
replacement = """    suspend fun claimDailyBonus(bonusCoins: Double): Result<Unit> = runWrite(OperationType.CREATE, "daily_claims") {
        val uid = requireUserId()
        // Fixed reward: Firestore Rules enforce the same amount and 24-hour cooldown.
        val reward = 5.0
        val claimRef = db.collection("daily_claims").document(uid)
        val claimSnap = claimRef.get().await()
        val lastClaimAt = claimSnap.getTimestamp("lastClaimAt")?.toDate()?.time
        if (lastClaimAt != null && System.currentTimeMillis() < lastClaimAt + 24L * 60L * 60L * 1000L) {
            error("Daily bonus already claimed. Please try again after 24 hours.")
        }

        val walletRef = db.collection("wallets").document(uid)
        val walletSnap = walletRef.get().await()
        val currentAvailable = walletSnap.getDouble("availableCoins") ?: 0.0
        val currentTotal = walletSnap.getDouble("totalEarnedCoins") ?: 0.0
        val batch = db.batch()
        val claimData = mapOf(
            "userId" to uid,
            "coins" to reward,
            "lastClaimAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (claimSnap.exists()) {
            batch.update(claimRef, mapOf(
                "coins" to reward,
                "lastClaimAt" to FieldValue.serverTimestamp()
            ))
        } else {
            batch.set(claimRef, claimData)
        }

        if (!walletSnap.exists()) {
            batch.set(walletRef, mapOf(
                "userId" to uid,
                "availableCoins" to reward,
                "pendingCoins" to 0.0,
                "totalEarnedCoins" to reward,
                "starsBalance" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        } else {
            batch.update(walletRef, mapOf(
                "availableCoins" to currentAvailable + reward,
                "totalEarnedCoins" to currentTotal + reward,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
        }

        val txRef = db.collection("coin_transactions").document()
        batch.set(txRef, mapOf(
            "userId" to uid,
            "category" to "daily_bonus",
            "description" to "Daily Login Bonus",
            "amountCoins" to reward,
            "status" to "credited",
            "createdAt" to FieldValue.serverTimestamp()
        ))
        batch.commit().await()
    }

    suspend fun redeemReferralCode("""
s2, n = pattern.subn(replacement, s, count=1)
if n != 1:
    raise SystemExit(f"Could not safely patch claimDailyBonus; matches={n}")
p.write_text(s2)
print("Applied Firebase Spark daily bonus patch.")
