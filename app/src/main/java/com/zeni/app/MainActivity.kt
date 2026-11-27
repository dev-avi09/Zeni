package com.zeni.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.zeni.app.presentation.navigation.ZeniNavigation
import com.zeni.app.presentation.theme.ZeniTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ZeniTheme {
                ZeniNavigation()
            }
        }
    }
}
