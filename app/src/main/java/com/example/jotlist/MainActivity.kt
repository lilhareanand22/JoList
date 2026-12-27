package com.example.jotlist

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.jotlist.ui.JotListNavHost
import com.example.jotlist.ui.theme.JotListTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            JotListTheme {
                // Keeps the theme's background behind the screens while they change.
                Surface(modifier = Modifier.fillMaxSize()) { JotListNavHost() }
            }
        }
    }
}
