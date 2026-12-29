package com.example.ui.dpdp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.MainViewModel
import com.example.ui.screens.ParentalConsentScreen
import com.example.ui.theme.MyApplicationTheme

/**
 * Dedicated Parental Consent Activity for Minors (<18) under Section 9 of DPDP Act 2023 & Rule 10.
 * Can be launched directly via Intent or system actions.
 */
class ParentalConsentActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                ParentalConsentScreen(
                    viewModel = viewModel,
                    onBack = { finish() }
                )
            }
        }
    }
}
