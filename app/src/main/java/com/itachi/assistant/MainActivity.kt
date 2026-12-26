package com.itachi.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.itachi.assistant.ui.ItachiApp
import com.itachi.assistant.ui.ItachiViewModel
import com.itachi.assistant.ui.theme.ItachiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as ItachiApplication
        setContent {
            ItachiTheme {
                val vm: ItachiViewModel = viewModel(
                    factory = ItachiViewModel.Factory(
                        repository = app.repository,
                        keyStore = app.keyStore,
                        guardian = app.guardian,
                        router = app.router
                    )
                )
                ItachiApp(viewModel = vm)
            }
        }
    }
}
