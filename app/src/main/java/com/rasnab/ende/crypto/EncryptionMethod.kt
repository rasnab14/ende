package com.rasnab.ende.crypto

enum class KeyRequirement {
    PASSPHRASE,
    TEXT_KEY,
    SHIFT_NUMBER,
    NONE
}

enum class EncryptionMethod(
    val displayName: String,
    val keyRequirement: KeyRequirement,
    val subtitle: String,
    val description: String
) {
    AES_256_GCM(
        displayName = "AES-256-GCM",
        keyRequirement = KeyRequirement.PASSPHRASE,
        subtitle = "Authenticated encryption with passphrase",
        description = "Recommended for secure encryption. Uses PBKDF2-SHA256 with a random salt and IV, and authenticates the ciphertext."
    ),
    AES_256_CBC(
        displayName = "AES-256-CBC (Legacy)",
        keyRequirement = KeyRequirement.PASSPHRASE,
        subtitle = "Legacy compatibility (Encrypt Online / CryptoJS)",
        description = "Use AES-256-CBC only for compatibility with older Encrypt Online or CryptoJS values. It does not authenticate ciphertext."
    ),
    VIGENERE(
        displayName = "Vigenère Cipher",
        keyRequirement = KeyRequirement.TEXT_KEY,
        subtitle = "Classic polyalphabetic letter cipher",
        description = "Classic cipher that shifts letters using a repeating keyword. Intended for learning and puzzles, not secure protection."
    ),
    CAESAR(
        displayName = "Caesar Cipher",
        keyRequirement = KeyRequirement.SHIFT_NUMBER,
        subtitle = "Classic letter shift (e.g. 3 or 13)",
        description = "Classic cipher that shifts A–Z letters by a fixed number (use 13 for ROT13). Intended for learning, not security."
    ),
    BASE64(
        displayName = "Base64",
        keyRequirement = KeyRequirement.NONE,
        subtitle = "Encoding only (not secure encryption)",
        description = "Converts text to and from Base64 format without a key. This is reversible encoding, not encryption."
    )
}
