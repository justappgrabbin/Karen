package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.firebase.configureAppCheck
import com.example.ui.KarenScreen
import com.example.ui.KarenViewModel
import com.example.ui.theme.KarenOsTheme

class MainActivity : ComponentActivity() {
    private val karenViewModel: KarenViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        karenViewModel.handleIncomingShareIntent(intent)
        setContent {
            KarenOsTheme {
                KarenScreen(viewModel = karenViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        karenViewModel.handleIncomingShareIntent(intent)
    }
}

