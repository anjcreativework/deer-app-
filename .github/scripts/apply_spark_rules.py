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


# DEER HTML5 Games: explicit collection permissions (default deny remains intact).
if "match /html5_games/{gameId}" not in s:
    anchor = "    // --- GLOBAL CONFIGS ---"
    if anchor not in s:
        raise SystemExit("Could not locate safe Firestore rules insertion point")
    games_rules = """    // --- HTML5 GAMES ---
    match /html5_games/{gameId} {
      allow get: if isSignedIn() && isValidId(gameId) &&
                    (isAdmin() || existing().status == 'approved' ||
                     existing().publisherId == request.auth.uid);
      allow list: if isSignedIn() &&
                     (isAdmin() || existing().status == 'approved' ||
                      existing().publisherId == request.auth.uid);
      allow create: if isSignedIn() && isValidId(gameId) &&
                       incoming().publisherId == request.auth.uid &&
                       incoming().title is string && incoming().title.size() >= 1 && incoming().title.size() <= 70 &&
                       incoming().description is string && incoming().description.size() >= 1 && incoming().description.size() <= 400 &&
                       incoming().category in ['Arcade', 'Puzzle', 'Racing', 'Strategy', 'Casual'] &&
                       incoming().publisherName is string && incoming().publisherName.size() <= 160 &&
                       incoming().sourceType in ['url', 'zip', 'both'] &&
                       incoming().sourceUrl is string && incoming().sourceUrl.size() <= 2048 &&
                       incoming().zipObject is string && incoming().zipObject.size() <= 512 &&
                       incoming().playUrl == '' &&
                       incoming().status == 'pending' &&
                       incoming().playCount == 0 &&
                       incoming().createdAt == request.time &&
                       incoming().updatedAt == request.time &&
                       incoming().keys().hasOnly(['title', 'description', 'category', 'publisherId', 'publisherName', 'sourceType', 'sourceUrl', 'zipObject', 'playUrl', 'status', 'playCount', 'createdAt', 'updatedAt']);
      allow update: if isAdmin() && isValidId(gameId) &&
                       incoming().publisherId == existing().publisherId &&
                       incoming().createdAt == existing().createdAt &&
                       incoming().diff(existing()).affectedKeys().hasOnly(['status', 'playUrl', 'updatedAt', 'reviewedBy']) &&
                       incoming().status in ['approved', 'rejected', 'suspended'];
      allow update: if isSignedIn() && existing().status == 'approved' &&
                       incoming().publisherId == existing().publisherId &&
                       incoming().diff(existing()).affectedKeys().hasOnly(['playCount', 'lastPlayedAt']) &&
                       incoming().playCount == existing().playCount + 1 &&
                       incoming().lastPlayedAt == request.time;
      allow delete: if isAdmin() && isValidId(gameId);
    }

    match /game_invites/{inviteId} {
      allow create: if isSignedIn() && isValidId(inviteId) &&
                       incoming().gameId is string && incoming().gameId.size() >= 1 && incoming().gameId.size() <= 128 &&
                       incoming().inviterId == request.auth.uid &&
                       incoming().channel == 'share_sheet' &&
                       incoming().createdAt == request.time &&
                       incoming().keys().hasOnly(['gameId', 'inviterId', 'createdAt', 'channel']);
      allow get, list: if isAdmin() || (isSignedIn() && existing().inviterId == request.auth.uid);
      allow update, delete: if false;
    }

"""
    s = s.replace(anchor, games_rules + anchor, 1)
    p.write_text(s)
    print("Applied DEER HTML5 Games Firestore rules.")


# Keep the Explore tab label short and consistent with the requested DEER UI.
entertainment = Path("app/src/main/java/com/example/ui/screens/EntertainmentScreen.kt")
if entertainment.exists():
    content = entertainment.read_text()
    updated = content.replace('"HTML5 Games"', '"Game"')
    if updated != content:
        entertainment.write_text(updated)
        print("Renamed Explore tab from HTML5 Games to Game.")
