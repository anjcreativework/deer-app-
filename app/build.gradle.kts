import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.anjcreativework.deer"
    minSdk = 24
    targetSdk = 37
    versionCode = providers.gradleProperty("versionCode").orElse("1").get().toInt()
    versionName = providers.gradleProperty("versionName").orElse("1.0").get()

    // DEER AdMob identifiers. Debug builds use Google's official test ad unit.
    buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-7456345102987447~3379702028\"")
    buildConfigField("String", "ADMOB_REWARDED_UNIT_ID", if (project.hasProperty("useProductionAds")) "\"ca-app-pub-7456345102987447/5205945707\"" else "\"ca-app-pub-3940256099942544/5224354917\"")
    // Debug uses Google's official interstitial test unit. Production requires -PadmobInterstitialUnitId=<your-AdMob-interstitial-unit-id>.
    buildConfigField("String", "ADMOB_INTERSTITIAL_UNIT_ID", if (project.hasProperty("useProductionAds")) "\"${project.findProperty("admobInterstitialUnitId") ?: ""}\"" else "\"ca-app-pub-3940256099942544/1033173712\"")
    // Native ads use Google test inventory in debug; production requires two separate AdMob units.
    buildConfigField("String", "ADMOB_NATIVE_FEED_UNIT_ID", if (project.hasProperty("useProductionAds")) "\"${project.findProperty("admobNativeFeedUnitId") ?: ""}\"" else "\"ca-app-pub-3940256099942544/2247696110\"")
    buildConfigField("String", "ADMOB_NATIVE_MARKETPLACE_UNIT_ID", if (project.hasProperty("useProductionAds")) "\"${project.findProperty("admobNativeMarketplaceUnitId") ?: ""}\"" else "\"ca-app-pub-3940256099942544/2247696110\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Do not remove or modify these signingConfigs. They are necessary for building, installing,
  // and updating Android apps in AI Studio.
  signingConfigs {
    create("release") {
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD")
      keyAlias = System.getenv("KEY_ALIAS") ?: "upload"
      keyPassword = System.getenv("KEY_PASSWORD")
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      // Samsung Galaxy Store Managed Signing: the Seller Portal applies the final app signature.\n      // Use -PsamsungManagedSigning to build the AAB without a local release keystore.\n      if (project.hasProperty("samsungManagedSigning")) {\n        signingConfig = null\n      } else {\n        signingConfig = signingConfigs.getByName("release")\n      }
    }
    debug {
      // Do not remove or modify this signingConfig assignment. It is necessary for Android apps in
      // AI Studio.
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation("androidx.media3:media3-exoplayer:1.6.1")
  implementation("androidx.media3:media3-exoplayer-hls:1.6.1")
  implementation("androidx.media3:media3-exoplayer-dash:1.6.1")
  implementation("androidx.media3:media3-session:1.6.1")
  implementation("androidx.media3:media3-ui:1.6.1")
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  // implementation(libs.androidx.navigation.compose)
  // implementation(libs.androidx.room.ktx)
  // implementation(libs.androidx.room.runtime)
  implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.auth)
  implementation("com.google.firebase:firebase-storage")
  implementation("com.google.android.gms:play-services-ads:24.7.0")
  implementation(libs.androidx.credentials)
  implementation(libs.androidx.credentials.play.services)
  implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.10.2")
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  // "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
