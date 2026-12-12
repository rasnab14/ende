package com.rasnab.ende

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.rasnab.ende.ui.EnDeScreen
import com.rasnab.ende.ui.EnDeViewModel
import com.rasnab.ende.ui.theme.EnDeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: EnDeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EnDeTheme {
                val uiState by viewModel.uiState.collectAsState()
                EnDeScreen(
                    uiState = uiState,
                    onSelectMode = viewModel::selectMode,
                    onSelectMethod = viewModel::selectMethod,
                    onUpdateKey = viewModel::updateKey,
                    onToggleKeyVisibility = viewModel::toggleKeyVisibility,
                    onUpdateInputText = viewModel::updateInputText,
                    onClearInput = viewModel::clearInput,
                    onProcess = viewModel::process
                )
            }
        }
    }
}
