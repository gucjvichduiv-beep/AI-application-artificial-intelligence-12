package com.example.ui.legal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.MainViewModel
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.theme.MyApplicationTheme

/**
 * Dedicated Privacy Policy Activity under India DPDP Act 2023.
 * Can be launched directly via Intent or system actions.
 */
class PrivacyPolicyActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                PrivacyPolicyScreen(
                    viewModel = viewModel,
                    onBack = { finish() }
                )
            }
        }
    }
}
