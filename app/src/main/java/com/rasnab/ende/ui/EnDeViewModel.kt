package com.rasnab.ende.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rasnab.ende.crypto.CryptoEngine
import com.rasnab.ende.crypto.CryptoException
import com.rasnab.ende.crypto.EncryptionMethod
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EnDeViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(EnDeUiState())
    val uiState: StateFlow<EnDeUiState> = _uiState.asStateFlow()

    fun selectMode(mode: EnDeMode) {
        _uiState.update { it.copy(activeMode = mode) }
    }

    fun selectMethod(method: EncryptionMethod) {
        updateActivePanel { panel ->
            if (panel.method == method) panel
            else panel.copy(
                method = method,
                key = "",
                isKeyVisible = false,
                resultText = "",
                errorMessage = null
            )
        }
    }

    fun updateKey(key: String) {
        updateActivePanel { it.copy(key = key, errorMessage = null) }
    }

    fun toggleKeyVisibility() {
        updateActivePanel { it.copy(isKeyVisible = !it.isKeyVisible) }
    }

    fun updateInputText(text: String) {
        updateActivePanel { it.copy(inputText = text, errorMessage = null) }
    }

    fun clearInput() {
        updateActivePanel {
            it.copy(inputText = "", resultText = "", errorMessage = null)
        }
    }

    fun process() {
        val currentMode = _uiState.value.activeMode
        val snapshot = _uiState.value.activePanel
        if (snapshot.isProcessing) return

        updatePanel(currentMode) { it.copy(isProcessing = true, errorMessage = null) }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching {
                    when (currentMode) {
                        EnDeMode.ENCRYPT -> CryptoEngine.encrypt(
                            method = snapshot.method,
                            text = snapshot.inputText,
                            key = snapshot.key
                        )
                        EnDeMode.DECRYPT -> CryptoEngine.decrypt(
                            method = snapshot.method,
                            text = snapshot.inputText,
                            key = snapshot.key
                        )
                    }
                }
            }

            updatePanel(currentMode) { panel ->
                outcome.fold(
                    onSuccess = { output ->
                        panel.copy(
                            resultText = output,
                            errorMessage = null,
                            isProcessing = false
                        )
                    },
                    onFailure = { throwable ->
                        val message = (throwable as? CryptoException)?.message
                            ?: throwable.message
                            ?: "Operation failed."
                        panel.copy(
                            errorMessage = message,
                            isProcessing = false
                        )
                    }
                )
            }
        }
    }

    private inline fun updateActivePanel(transform: (PanelUiState) -> PanelUiState) {
        updatePanel(_uiState.value.activeMode, transform)
    }

    private inline fun updatePanel(
        mode: EnDeMode,
        transform: (PanelUiState) -> PanelUiState
    ) {
        _uiState.update { state ->
            when (mode) {
                EnDeMode.ENCRYPT -> state.copy(encryptPanel = transform(state.encryptPanel))
                EnDeMode.DECRYPT -> state.copy(decryptPanel = transform(state.decryptPanel))
            }
        }
    }
}
