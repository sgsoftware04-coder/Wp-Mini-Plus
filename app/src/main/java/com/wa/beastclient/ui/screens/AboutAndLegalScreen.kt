package com.wa.beastclient.ui.screens

import androidx.compose.runtime.Composable

@Composable
fun AboutAndLegalScreen(
    initialSectionKey: String? = null,
    onBack: () -> Unit
) {
    AboutScreen(
        initialSectionKey = initialSectionKey,
        onBack = onBack
    )
}
