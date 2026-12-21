from pathlib import Path

root = Path(".")
gradle = root / "app/build.gradle.kts"
manifest = root / "app/src/main/AndroidManifest.xml"
activity = root / "app/src/main/java/com/example/MainActivity.kt"

text = gradle.read_text()
if 'com.google.android.gms:play-services-ads' not in text:
    text = text.replace('  implementation(libs.firebase.auth)\n',
                        '  implementation(libs.firebase.auth)\n  implementation("com.google.android.gms:play-services-ads:24.7.0")\n')
if 'ADMOB_APP_ID' not in text:
    anchor = '    versionName = "1.0"\n'
    fields = '''    versionName = "1.0"

    // DEER AdMob identifiers. Debug builds use Google's official test rewarded unit.
    buildConfigField("String", "ADMOB_APP_ID", "\\\"ca-app-pub-7456345102987447~3379702028\\\"")
    buildConfigField("String", "ADMOB_REWARDED_UNIT_ID", if (project.hasProperty("useProductionAds")) "\\\"ca-app-pub-7456345102987447/5205945707\\\"" else "\\\"ca-app-pub-3940256099942544/5224354917\\\"")
'''
    if anchor not in text:
        raise SystemExit("Expected versionName anchor missing in app/build.gradle.kts")
    text = text.replace(anchor, fields, 1)
gradle.write_text(text)

text = manifest.read_text()
if 'com.google.android.gms.ads.APPLICATION_ID' not in text:
    anchor = '    <application\n'
    meta = '''    <application
        android:usesCleartextTraffic="false">
        <meta-data
            android:name="com.google.android.gms.ads.APPLICATION_ID"
            android:value="ca-app-pub-7456345102987447~3379702028" />
'''
    if anchor not in text:
        raise SystemExit("Expected application tag missing in AndroidManifest.xml")
    text = text.replace(anchor, meta, 1)
manifest.write_text(text)

text = activity.read_text()
if 'import com.google.android.gms.ads.MobileAds' not in text:
    text = text.replace('import androidx.activity.ComponentActivity\n',
                        'import androidx.activity.ComponentActivity\nimport com.google.android.gms.ads.MobileAds\n')
if 'MobileAds.initialize(this)' not in text:
    text = text.replace('        ThemePreferences.init(this)\n',
                        '        ThemePreferences.init(this)\n        // Initialize Google Mobile Ads SDK; rewards remain server-verified only.\n        MobileAds.initialize(this)\n')
activity.write_text(text)
print("AdMob SDK configuration applied.")
