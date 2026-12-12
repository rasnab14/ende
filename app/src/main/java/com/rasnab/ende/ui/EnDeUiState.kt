package com.rasnab.ende.ui

import com.rasnab.ende.crypto.EncryptionMethod

enum class EnDeMode {
    ENCRYPT,
    DECRYPT
}

data class PanelUiState(
    val method: EncryptionMethod = EncryptionMethod.AES_256_GCM,
    val key: String = "",
    val isKeyVisible: Boolean = false,
    val inputText: String = "",
    val resultText: String = "",
    val errorMessage: String? = null,
    val isProcessing: Boolean = false
)

data class EnDeUiState(
    val activeMode: EnDeMode = EnDeMode.ENCRYPT,
    val encryptPanel: PanelUiState = PanelUiState(),
    val decryptPanel: PanelUiState = PanelUiState()
) {
    val activePanel: PanelUiState
        get() = when (activeMode) {
            EnDeMode.ENCRYPT -> encryptPanel
            EnDeMode.DECRYPT -> decryptPanel
        }
}
