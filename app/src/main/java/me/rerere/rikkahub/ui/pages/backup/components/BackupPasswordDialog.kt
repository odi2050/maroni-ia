package me.rerere.rikkahub.ui.pages.backup.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import me.rerere.rikkahub.R

@Composable
internal fun BackupPasswordDialog(
    creating: Boolean,
    onDismiss: () -> Unit,
    onPassword: (CharArray) -> Unit,
) {
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    val valid = if (creating) password.length >= 12 && password == confirmation else password.isNotEmpty()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.maroni_backup_password)) },
        text = {
            Column {
                OutlinedTextField(value = password, onValueChange = { password = it },
                    label = { Text(stringResource(R.string.maroni_backup_password)) },
                    singleLine = true, visualTransformation = PasswordVisualTransformation())
                if (creating) {
                    OutlinedTextField(value = confirmation, onValueChange = { confirmation = it },
                        label = { Text(stringResource(R.string.maroni_backup_confirm_password)) },
                        singleLine = true, visualTransformation = PasswordVisualTransformation())
                    Text(stringResource(R.string.maroni_backup_password_notice))
                }
            }
        },
        confirmButton = {
            TextButton(enabled = valid, onClick = {
                val secret = password.toCharArray()
                password = ""
                confirmation = ""
                onPassword(secret)
            }) { Text(stringResource(R.string.confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}
