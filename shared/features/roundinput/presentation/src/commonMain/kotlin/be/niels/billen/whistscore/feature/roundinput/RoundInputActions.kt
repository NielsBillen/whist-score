package be.niels.billen.whistscore.feature.roundinput

import be.niels.billen.whistscore.feature.core.Round

data class RoundInputActions(
    val onCancel: () -> Unit,
    val onSave: (Round) -> Unit,
    val onDelete: (() -> Unit)? = null,
)
