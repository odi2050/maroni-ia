package me.rerere.rikkahub.ui.components.ui

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.rerere.rikkahub.R
import me.rerere.rikkahub.data.ai.mcp.McpAppRpc

@Composable
internal fun McpAppConfirmation(
    serverName: String,
    request: McpAppRpc.Request,
    onDecision: (Boolean) -> Unit,
) {
    AlertDialog(
        onDismissRequest = { onDecision(false) },
        title = { Text(stringResource(R.string.maroni_mcp_confirm_title)) },
        text = {
            Text("$serverName\n\n${request.method}\n\n${request.params}")
        },
        confirmButton = {
            TextButton(onClick = { onDecision(true) }) {
                Text(stringResource(R.string.maroni_mcp_allow_once))
            }
        },
        dismissButton = {
            TextButton(onClick = { onDecision(false) }) {
                Text(stringResource(R.string.maroni_mcp_deny))
            }
        },
    )
}
