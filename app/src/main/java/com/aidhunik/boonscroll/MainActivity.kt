package com.aidhunik.boonscroll

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import com.aidhunik.boonscroll.ui.navigation.AppNavHost
import com.aidhunik.boonscroll.ui.theme.BoonScrollTheme

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BoonScrollTheme {
                AppNavHost()
            }
        }
    }
}
