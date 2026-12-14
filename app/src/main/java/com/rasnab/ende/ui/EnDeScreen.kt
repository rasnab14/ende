package com.rasnab.ende.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.rasnab.ende.crypto.EncryptionMethod
import com.rasnab.ende.crypto.KeyRequirement
import com.rasnab.ende.ui.theme.EnDeTheme
import kotlinx.coroutines.launch

@Composable
fun EnDeScreen(
    uiState: EnDeUiState,
    onSelectMode: (EnDeMode) -> Unit,
    onSelectMethod: (EncryptionMethod) -> Unit,
    onUpdateKey: (String) -> Unit,
    onToggleKeyVisibility: () -> Unit,
    onUpdateInputText: (String) -> Unit,
    onClearInput: () -> Unit,
    onProcess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val panel = uiState.activePanel
    val isEncrypt = uiState.activeMode == EnDeMode.ENCRYPT

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            EnDeFooterNavigation(
                activeMode = uiState.activeMode,
                onSelectMode = onSelectMode
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 488.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Text(
                    text = if (isEncrypt) "Encrypt text" else "Decrypt text",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                FieldLabel(
                    text = if (isEncrypt) "Encryption method" else "Decryption method"
                )
                Spacer(modifier = Modifier.height(4.dp))
                MethodDropdown(
                    selectedMethod = panel.method,
                    onSelectMethod = onSelectMethod
                )

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = panel.method.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (panel.method.keyRequirement != KeyRequirement.NONE) {
                    Spacer(modifier = Modifier.height(12.dp))
                    KeyInputField(
                        keyRequirement = panel.method.keyRequirement,
                        value = panel.key,
                        isKeyVisible = panel.isKeyVisible,
                        onValueChange = onUpdateKey,
                        onToggleVisibility = onToggleKeyVisibility
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FieldLabel(
                        text = if (isEncrypt) "Text to encrypt" else "Text to decrypt"
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(
                            onClick = {
                                val pasted = readFromClipboard(context)
                                if (pasted != null) {
                                    onUpdateInputText(pasted)
                                } else {
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Clipboard is empty")
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Paste",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (panel.inputText.isNotEmpty()) {
                            TextButton(
                                onClick = onClearInput,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = panel.inputText,
                    onValueChange = onUpdateInputText,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 7,
                    placeholder = {
                        Text(
                            text = "Paste text here",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = wireFrameTextFieldColors()
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onProcess,
                    enabled = !panel.isProcessing,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp),
                    modifier = Modifier.semantics {
                        contentDescription = if (isEncrypt) "Run encryption" else "Run decryption"
                    }
                ) {
                    if (panel.isProcessing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = if (isEncrypt) "Encrypt" else "Decrypt",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (panel.errorMessage != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = panel.errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 36.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FieldLabel(
                        text = if (isEncrypt) "Encrypted result" else "Decrypted result"
                    )
                    if (panel.resultText.isNotEmpty()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    copyToClipboard(context, panel.resultText)
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Copied to clipboard")
                                    }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = EnDeIcons.ContentCopy,
                                    contentDescription = "Copy result",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            IconButton(
                                onClick = { shareText(context, panel.resultText) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = EnDeIcons.Share,
                                    contentDescription = "Share result",
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                OutlinedTextField(
                    value = panel.resultText,
                    onValueChange = {},
                    readOnly = true,
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 7,
                    placeholder = {
                        Text(
                            text = if (isEncrypt) {
                                "Your encrypted result will appear here"
                            } else {
                                "Your decrypted result will appear here"
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    shape = RoundedCornerShape(8.dp),
                    colors = wireFrameTextFieldColors()
                )
            }
        }
    }
}

@Composable
private fun EnDeFooterNavigation(
    activeMode: EnDeMode,
    onSelectMode: (EnDeMode) -> Unit
) {
    Column {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            val itemColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                selectedTextColor = MaterialTheme.colorScheme.onSurface,
                indicatorColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )

            NavigationBarItem(
                selected = activeMode == EnDeMode.ENCRYPT,
                onClick = { onSelectMode(EnDeMode.ENCRYPT) },
                icon = {
                    Icon(
                        imageVector = EnDeIcons.Lock,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = "Encrypt",
                        maxLines = 1,
                        fontWeight = if (activeMode == EnDeMode.ENCRYPT) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = itemColors,
                modifier = Modifier.semantics {
                    contentDescription = "Encrypt tab"
                }
            )

            NavigationBarItem(
                selected = activeMode == EnDeMode.DECRYPT,
                onClick = { onSelectMode(EnDeMode.DECRYPT) },
                icon = {
                    Icon(
                        imageVector = EnDeIcons.LockOpen,
                        contentDescription = null
                    )
                },
                label = {
                    Text(
                        text = "Decrypt",
                        maxLines = 1,
                        fontWeight = if (activeMode == EnDeMode.DECRYPT) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = itemColors,
                modifier = Modifier.semantics {
                    contentDescription = "Decrypt tab"
                }
            )
        }
    }
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
private fun MethodDropdown(
    selectedMethod: EncryptionMethod,
    onSelectMethod: (EncryptionMethod) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedMethod.displayName,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            trailingIcon = {
                Icon(
                    imageVector = EnDeIcons.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.rotate(if (expanded) 180f else 0f),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            shape = RoundedCornerShape(8.dp),
            colors = wireFrameTextFieldColors()
        )

        Box(
            modifier = Modifier
                .matchParentSize()
                .semantics {
                    role = Role.DropdownList
                    contentDescription = "Method: ${selectedMethod.displayName}"
                }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClickLabel = "Choose encryption method",
                    onClick = { expanded = true }
                )
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            EncryptionMethod.entries.forEach { method ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(
                                text = method.displayName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (method == selectedMethod) FontWeight.SemiBold else FontWeight.Normal
                            )
                            Text(
                                text = method.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    onClick = {
                        expanded = false
                        onSelectMethod(method)
                    }
                )
            }
        }
    }
}

@Composable
private fun KeyInputField(
    keyRequirement: KeyRequirement,
    value: String,
    isKeyVisible: Boolean,
    onValueChange: (String) -> Unit,
    onToggleVisibility: () -> Unit
) {
    val label: String
    val placeholder: String
    val keyboardType: KeyboardType
    val isPassword: Boolean

    when (keyRequirement) {
        KeyRequirement.PASSPHRASE -> {
            label = "Passphrase"
            placeholder = "Enter passphrase"
            keyboardType = KeyboardType.Password
            isPassword = true
        }
        KeyRequirement.TEXT_KEY -> {
            label = "Key"
            placeholder = "Enter keyword (e.g. LEMON)"
            keyboardType = KeyboardType.Text
            isPassword = false
        }
        KeyRequirement.SHIFT_NUMBER -> {
            label = "Shift"
            placeholder = "Enter shift number (e.g. 3 or 13)"
            keyboardType = KeyboardType.Number
            isPassword = false
        }
        KeyRequirement.NONE -> return
    }

    FieldLabel(text = label)
    Spacer(modifier = Modifier.height(4.dp))

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        placeholder = {
            Text(
                text = placeholder,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        visualTransformation = if (isPassword && !isKeyVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        trailingIcon = if (isPassword) {
            {
                IconButton(onClick = onToggleVisibility) {
                    Icon(
                        imageVector = if (isKeyVisible) EnDeIcons.VisibilityOff else EnDeIcons.Visibility,
                        contentDescription = if (isKeyVisible) "Hide passphrase" else "Show passphrase",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else null,
        shape = RoundedCornerShape(8.dp),
        colors = wireFrameTextFieldColors()
    )
}

@Composable
private fun wireFrameTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.outline,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
    focusedContainerColor = Color.Transparent,
    unfocusedContainerColor = Color.Transparent,
    cursorColor = MaterialTheme.colorScheme.primary
)

private fun readFromClipboard(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0).coerceToText(context)?.toString()?.takeIf { it.isNotEmpty() }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText("EnDe Result", text))
}

private fun shareText(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share result"))
}

@Preview(name = "Encrypt Screen (Light)", showSystemUi = true)
@Composable
private fun EnDeEncryptLightPreview() {
    EnDeTheme(darkTheme = false) {
        EnDeScreen(
            uiState = EnDeUiState(activeMode = EnDeMode.ENCRYPT),
            onSelectMode = {},
            onSelectMethod = {},
            onUpdateKey = {},
            onToggleKeyVisibility = {},
            onUpdateInputText = {},
            onClearInput = {},
            onProcess = {}
        )
    }
}

@Preview(name = "Decrypt Screen (Dark)", showSystemUi = true)
@Composable
private fun EnDeDecryptDarkPreview() {
    EnDeTheme(darkTheme = true) {
        EnDeScreen(
            uiState = EnDeUiState(
                activeMode = EnDeMode.DECRYPT,
                decryptPanel = PanelUiState(
                    method = EncryptionMethod.AES_256_GCM,
                    inputText = "U2FsdGVkX1...",
                    resultText = "Hello EnDe!"
                )
            ),
            onSelectMode = {},
            onSelectMethod = {},
            onUpdateKey = {},
            onToggleKeyVisibility = {},
            onUpdateInputText = {},
            onClearInput = {},
            onProcess = {}
        )
    }
}
