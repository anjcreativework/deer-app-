from pathlib import Path

def replace_once(path, old, new, label):
    p = Path(path)
    s = p.read_text(encoding="utf-8")
    if new in s:
        print("Already applied:", label)
        return
    if old not in s:
        raise SystemExit("Missing safe patch anchor: " + label)
    p.write_text(s.replace(old, new, 1), encoding="utf-8")
    print("Applied:", label)

replace_once(
    "app/src/main/java/com/example/ui/screens/SurveyNetworkScreen.kt",
    '''                    Text("Survey network overview", style = MaterialTheme.typography.titleMedium)
                    Text(overview.toString().take(900), style = MaterialTheme.typography.bodySmall)''',
    '''                    Text("Survey network overview", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Clients", overview.optInt("clients"), Modifier.weight(1f))
                        SurveyOverviewMetric("Pending clients", overview.optInt("pendingClients"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Surveys", overview.optInt("surveys"), Modifier.weight(1f))
                        SurveyOverviewMetric("Pending surveys", overview.optInt("pendingSurveys"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        SurveyOverviewMetric("Responses", overview.optInt("responses"), Modifier.weight(1f))
                        SurveyOverviewMetric("Verified responses", overview.optInt("verifiedResponses"), Modifier.weight(1f))
                    }
                    SurveyOverviewMetric("Pending payouts", overview.optInt("pendingPayouts"), Modifier.fillMaxWidth())''',
    "survey overview metric cards"
)
p = Path("app/src/main/java/com/example/ui/screens/SurveyNetworkScreen.kt")
s = p.read_text(encoding="utf-8")
if "private fun SurveyOverviewMetric(" not in s:
    s += '''

@Composable
private fun SurveyOverviewMetric(label: String, value: Int, modifier: Modifier = Modifier) {
    Card(modifier) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
'''
    p.write_text(s, encoding="utf-8")

# Join reel creator IDs to the existing active user-profile stream.
feed = Path("app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt")
s = feed.read_text(encoding="utf-8")
if "import coil.compose.AsyncImage" not in s:
    s = s.replace("import androidx.compose.ui.unit.sp\n", "import androidx.compose.ui.unit.sp\nimport coil.compose.AsyncImage\n", 1)
if "import com.example.data.UserProfile" not in s:
    s = s.replace("import com.example.data.VideoPost\n", "import com.example.data.UserProfile\nimport com.example.data.VideoPost\n", 1)
feed.write_text(s, encoding="utf-8")
replace_once(
    "app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",
    '''    videos: List<VideoPost>,
    currentUserId: String,
    followingIds: Set<String>,''',
    '''    videos: List<VideoPost>,
    currentUserId: String,
    profiles: List<UserProfile>,
    followingIds: Set<String>,''',
    "FeedScreen accepts active creator profiles"
)
replace_once(
    "app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",
    '''    val filteredVideos = remember(videos, selectedTab, followingIds) {
        if (selectedTab == "following") videos.filter { it.creatorId in followingIds }
        else videos
    }''',
    '''    val creatorAvatarById = remember(profiles) {
        buildMap {
            profiles.forEach { profile ->
                if (profile.userId.isNotBlank()) put(profile.userId, profile.avatarUrl)
                if (profile.id.isNotBlank()) put(profile.id, profile.avatarUrl)
            }
        }
    }
    val filteredVideos = remember(videos, selectedTab, followingIds) {
        if (selectedTab == "following") videos.filter { it.creatorId in followingIds }
        else videos
    }''',
    "map creator IDs to saved avatar URLs"
)
replace_once(
    "app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",
    '''                    video = video,
                    isSelf = video.creatorId == currentUserId,''',
    '''                    video = video,
                    creatorAvatarUrl = creatorAvatarById[video.creatorId].orEmpty(),
                    isSelf = video.creatorId == currentUserId,''',
    "pass creator avatar URL into reel"
)
replace_once(
    "app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",
    '''private fun VideoReelPage(
    video: VideoPost,
    isSelf: Boolean,''',
    '''private fun VideoReelPage(
    video: VideoPost,
    creatorAvatarUrl: String,
    isSelf: Boolean,''',
    "reel page receives creator avatar URL"
)
replace_once(
    "app/src/main/java/com/example/ui/screens/FeedAndUploadScreens.kt",
    '''                NeonAvatar(
                    label = video.creatorName,
                    accentPreset = "cyan",
                    size = 48.dp,
                    modifier = Modifier.clickable { onOpenCreator() }
                )''',
    '''                if (creatorAvatarUrl.isNotBlank()) {
                    AsyncImage(
                        model = creatorAvatarUrl,
                        contentDescription = video.creatorName + " profile photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(48.dp).clip(CircleShape)
                            .background(DeerSurface)
                            .clickable { onOpenCreator() }
                    )
                } else {
                    NeonAvatar(
                        label = video.creatorName,
                        accentPreset = "cyan",
                        size = 48.dp,
                        modifier = Modifier.clickable { onOpenCreator() }
                    )
                }''',
    "show saved creator photo in reel action rail"
)
replace_once(
    "app/src/main/java/com/example/ui/DeerApp.kt",
    '''                                videos = feedVideos,
                                currentUserId = user.uid,
                                followingIds = followingIds,''',
    '''                                videos = feedVideos,
                                currentUserId = user.uid,
                                profiles = activeProfiles,
                                followingIds = followingIds,''',
    "pass active profiles to Reels feed"
)

icon = Path("app/src/main/res/drawable/ic_google_g.xml")
icon.parent.mkdir(parents=True, exist_ok=True)
icon.write_text('''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="24" android:viewportHeight="24">
    <path android:fillColor="#4285F4" android:pathData="M22.56,12.25c0,-0.78 -0.07,-1.53 -0.2,-2.25H12v4.26h5.92c-0.26,1.37 -1.04,2.53 -2.21,3.31v2.77h3.57c2.08,-1.92 3.28,-4.74 3.28,-8.09z"/>
    <path android:fillColor="#34A853" android:pathData="M12,23c2.97,0 5.46,-0.98 7.28,-2.66l-3.57,-2.77c-0.98,0.66 -2.23,1.06 -3.71,1.06 -2.86,0 -5.29,-1.93 -6.16,-4.53H2.18v2.84C3.99,20.53 7.7,23 12,23z"/>
    <path android:fillColor="#FBBC05" android:pathData="M5.84,14.09c-0.22,-0.66 -0.35,-1.36 -0.35 -2.09s0.13,-1.43 0.35,-2.09V7.07H2.18C1.43,8.55 1,10.22 1,12s0.43,3.45 1.18,4.93l2.85,-2.22 0.81,-0.62z"/>
    <path android:fillColor="#EA4335" android:pathData="M12,5.38c1.62,0 3.06,0.56 4.21,1.64l3.15,-3.15C17.45,2.09 14.97,1 12,1 7.7,1 3.99,3.47 2.18,7.07l3.66,2.84c0.87,-2.6 3.3,-4.53 6.16,-4.53z"/>
</vector>
''', encoding="utf-8")

p = Path("app/src/main/java/com/example/ui/screens/AuthAndOnboardingScreens.kt")
s = p.read_text(encoding="utf-8")
if "import androidx.compose.foundation.Image" not in s:
    s = s.replace("import androidx.compose.foundation.BorderStroke\n", "import androidx.compose.foundation.BorderStroke\nimport androidx.compose.foundation.Image\n", 1)
if "import androidx.compose.ui.graphics.Color" not in s:
    s = s.replace("import androidx.compose.ui.graphics.Brush\n", "import androidx.compose.ui.graphics.Brush\nimport androidx.compose.ui.graphics.Color\n", 1)
old_style = '''                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DeerCyan,
                        contentColor = DeerOnAccent
                    ),'''
new_style = '''                    shape = RoundedCornerShape(6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF1F1F1F),
                        disabledContainerColor = Color.White.copy(alpha = 0.78f),
                        disabledContentColor = Color(0xFF5F6368)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp, pressedElevation = 2.dp),
                    border = BorderStroke(1.dp, Color(0xFF747775)),'''
if new_style not in s:
    if old_style not in s:
        raise SystemExit("Missing safe patch anchor: Google button style")
    s = s.replace(old_style, new_style, 1)
old_body = '''                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = DeerOnAccent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(
                            "Continue with Google",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }'''
new_body = '''                        CircularProgressIndicator(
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
                    }'''
if new_body not in s:
    if old_body not in s:
        raise SystemExit("Missing safe patch anchor: Google button content")
    s = s.replace(old_body, new_body, 1)
p.write_text(s, encoding="utf-8")
print("All requested DEER UI changes applied.")
