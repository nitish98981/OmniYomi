package com.omniyomi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.omniyomi.app.ui.OmniYomiApp
import com.omniyomi.app.ui.theme.OmniYomiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OmniYomiTheme {
                OmniYomiApp()
            }
        }
    }
}
