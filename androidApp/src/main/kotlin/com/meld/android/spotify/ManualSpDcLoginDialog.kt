/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.meld.android.spotify

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.action_login
import com.metrolist.shared.generated.resources.cancel
import com.metrolist.shared.generated.resources.spotify_login_manual_hint
import com.metrolist.shared.generated.resources.spotify_login_manual_instructions
import com.metrolist.shared.generated.resources.spotify_login_manual_invalid
import com.metrolist.shared.generated.resources.spotify_login_manual_title
import org.jetbrains.compose.resources.stringResource

/**
 * Dialog for manual sp_dc cookie login, useful on Android TV when the embedded
 * WebView cannot complete Spotify's sign-in flow.
 */
@Composable
internal fun ManualSpDcLoginDialog(
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit,
) {
    var spDcInput by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.spotify_login_manual_title)) },
        text = {
            Column {
                Text(
                    text = stringResource(Res.string.spotify_login_manual_instructions),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = spDcInput,
                    onValueChange = {
                        spDcInput = it
                        validationError = false
                    },
                    label = { Text(stringResource(Res.string.spotify_login_manual_hint)) },
                    isError = validationError,
                    supportingText =
                        if (validationError) {
                            {
                                Text(
                                    stringResource(Res.string.spotify_login_manual_invalid),
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        } else {
                            null
                        },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = spDcInput.trim()
                    if (isValidSpDc(trimmed)) {
                        onSubmit(trimmed)
                    } else {
                        validationError = true
                    }
                },
            ) {
                Text(stringResource(Res.string.action_login))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}

/**
 * Basic validation for sp_dc cookie values.
 * Real sp_dc tokens are long Base62-like strings, typically 200+ chars.
 */
private fun isValidSpDc(value: String): Boolean =
    value.length >= 50 && value.all { it.isLetterOrDigit() || it == '-' || it == '_' }
