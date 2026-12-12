package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.firebase.configureAppCheck
import com.example.data.local.LocalAppPreferences
import com.example.data.local.UserPreferencesStore
import com.example.ui.NileSpeakApp
import com.example.ui.theme.NileSpeakTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before UI or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val prefsStore = remember(applicationContext) { UserPreferencesStore(applicationContext) }
            val prefs by prefsStore.preferencesFlow.collectAsStateWithLifecycle(initialValue = LocalAppPreferences())

            val darkTheme = when (prefs.darkModePref) {
                "DARK" -> true
                "LIGHT" -> false
                else -> isSystemInDarkTheme()
            }

            NileSpeakTheme(
                darkTheme = darkTheme,
                fontScaleMultiplier = prefs.fontScaleMultiplier,
            ) {
                // Full RTL Arabic layout across the app; English blocks explicitly opt into LTR
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NileSpeakApp(prefsStore = prefsStore)
                }
            }
        }
    }
}
