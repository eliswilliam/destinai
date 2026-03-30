package br.com.destinai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.com.destinai.presentation.screens.DestinaiRootScreen
import br.com.destinai.presentation.theme.DestinaiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as DestinaiApp).container
        setContent {
            DestinaiTheme {
                val viewModel = remember { appContainer.createMainViewModel() }
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                DestinaiRootScreen(
                    uiState = uiState,
                    onEvent = viewModel::onEvent,
                    uiEffect = viewModel.uiEffect
                )
            }
        }
    }
}
