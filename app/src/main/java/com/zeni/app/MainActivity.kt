package com.zeni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zeni.app.domain.model.ThemeMode
import com.zeni.app.presentation.navigation.ZeniNavigation
import com.zeni.app.presentation.theme.ZeniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val preferences = ZeniApplication.container(this).userPreferencesRepository
        setContent {
            val themeModeFlow = remember { preferences.themeMode }
            val themeMode by themeModeFlow.collectAsStateWithLifecycle(ThemeMode.SYSTEM)
            ZeniTheme(themeMode = themeMode) {
                ZeniNavigation()
            }
        }
    }
}
