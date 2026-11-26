package org.example.kfdr.ui

import androidx.compose.runtime.Composable

/** Intercepts the system back action (Android back, iOS back gesture) while composed. */
@Composable
expect fun SystemBackHandler(enabled: Boolean = true, onBack: () -> Unit)
