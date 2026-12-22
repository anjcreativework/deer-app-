package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import com.google.android.gms.ads.MobileAds
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DeerApp
import com.example.ui.theme.DeerTheme
import com.example.ui.theme.ThemePreferences

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ThemePreferences.init(this)
        // Initialize Google Mobile Ads SDK; reward credit remains server-verified only.
        MobileAds.initialize(this)
        enableEdgeToEdge()
        setContent {
            val themeMode by ThemePreferences.themeMode.collectAsStateWithLifecycle()
            DeerTheme(themeMode = themeMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DeerApp()
                }
            }
        }
    }
}
