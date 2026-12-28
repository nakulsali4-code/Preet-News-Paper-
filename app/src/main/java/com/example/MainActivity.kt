package com.example

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.SuvicharManager
import com.example.suvichar.SuvicharScreenOnService
import com.example.suvichar.SuvicharWidgetProvider
import com.example.ui.AppViewModel
import com.example.ui.PositiveQuotes
import com.example.ui.PreetNewsApp
import com.example.ui.theme.PreetNewsTheme

class MainActivity : FragmentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PositiveQuotes.initialize(applicationContext)
        val initialQuote = SuvicharManager.ensureInitialized(applicationContext)
        if (SuvicharManager.isScreenOnEnabled(applicationContext)) {
            SuvicharScreenOnService.start(applicationContext)
            SuvicharWidgetProvider.updateAll(applicationContext, initialQuote)
        }
        enableEdgeToEdge()
        setContent {
            PreetNewsTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                PreetNewsApp(
                    state = state,
                    toasts = viewModel.toasts,
                    viewModel = viewModel
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }
}
