from pathlib import Path

p = Path("firestore.rules")
s = p.read_text()
start = s.find("    match /wallets/{userId} {")
end = s.find("    match /referrals/{referredUid} {", start)
if start < 0 or end < 0:
    raise SystemExit("Could not safely locate wallet and daily claim rules")

block = """    match /wallets/{userId} {
      allow get: if isOwner(userId) || isAdmin();
      allow list: if isAdmin();
      allow create: if isOwner(userId) && isValidId(userId) && isValidWallet(incoming()) &&
                       incoming().userId == request.auth.uid &&
                       incoming().availableCoins <= 10 &&
                       incoming().pendingCoins == 0;
      allow update: if isValidId(userId) && isValidWallet(incoming()) && (
        isAdmin() ||
        (isOwner(userId) &&
         incoming().userId == existing().userId &&
         (incoming().availableCoins - existing().availableCoins) <= 100)
      );
      allow delete: if false;
    }

    match /coin_transactions/{txId} {
      allow get, list: if isSignedIn() && (existing().userId == request.auth.uid || isAdmin());
      allow create: if isSignedIn() && isValidId(txId) &&
                       (incoming().userId == request.auth.uid || isAdmin()) &&
                       incoming().amountCoins is number &&
                       isValidTimestamp(incoming().createdAt);
      allow update, delete: if false;
    }

    // One stable document per user. The server timestamp and 24-hour cooldown
    // prevent changing the phone clock or choosing another day key to repeat the claim.
    match /daily_claims/{userId} {
      allow get: if isOwner(userId);
      allow list: if false;
      allow create: if isOwner(userId) && isValidId(userId) &&
                       incoming().keys().hasOnly(['userId', 'coins', 'lastClaimAt', 'createdAt']) &&
                       incoming().userId == request.auth.uid &&
                       incoming().coins == 5 &&
                       incoming().lastClaimAt == request.time &&
                       incoming().createdAt == request.time;
      allow update: if isOwner(userId) && isValidId(userId) &&
                       incoming().keys().hasOnly(['userId', 'coins', 'lastClaimAt', 'createdAt']) &&
                       incoming().userId == existing().userId &&
                       incoming().coins == 5 &&
                       incoming().lastClaimAt == request.time &&
                       incoming().createdAt == existing().createdAt &&
                       request.time >= existing().lastClaimAt + duration.value(1, 'd');
      allow delete: if false;
    }

"""
p.write_text(s[:start] + block + s[end:])
print("Applied Firestore Spark daily claim rules.")
