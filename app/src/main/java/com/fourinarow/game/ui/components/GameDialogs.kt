package com.fourinarow.game.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fourinarow.game.engine.AiDifficulty
import com.fourinarow.game.engine.GameMode
import com.fourinarow.game.engine.Player

@Composable
fun RenamePlayersDialog(
    mode: GameMode,
    initialRedName: String,
    initialYellowName: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit
) {
    var redName by remember(initialRedName) { mutableStateOf(initialRedName) }
    var yellowName by remember(initialYellowName) { mutableStateOf(initialYellowName) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (mode == GameMode.VS_AI) "Your Name" else "Player Names",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    DiscBadge(player = Player.RED, size = 26.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                    OutlinedTextField(
                        value = redName,
                        onValueChange = { redName = it.take(16) },
                        label = { Text(if (mode == GameMode.VS_AI) "Your Name" else "Red Player") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (mode == GameMode.TWO_PLAYER) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DiscBadge(player = Player.YELLOW, size = 26.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        OutlinedTextField(
                            value = yellowName,
                            onValueChange = { yellowName = it.take(16) },
                            label = { Text("Yellow Player") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(onClick = { onSave(redName, yellowName) }) {
                Text("Save")
            }
        }
    )
}

@Composable
fun ResetMatchDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Reset Match?",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = "This will clear the current board and reset all match scores back to Round 1.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError
                )
            ) {
                Text("Reset")
            }
        }
    )
}

@Composable
fun ChangeDifficultyDialog(
    targetDifficulty: AiDifficulty,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Switch AI to ${targetDifficulty.label}?",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = "Changing difficulty mid-game will restart the current round.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        confirmButton = {
            Button(onClick = onConfirm) {
                Text("Switch & Restart")
            }
        }
    )
}

@Composable
fun PlayGamesDialog(
    playGamesState: com.fourinarow.game.playgames.PlayGamesState,
    onDismiss: () -> Unit,
    onSignInClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Google Play Games",
                style = MaterialTheme.typography.titleMedium
            )
        },
        text = {
            Text(
                text = when {
                    playGamesState.isSignedIn && !playGamesState.playerName.isNullOrBlank() ->
                        "Signed in as ${playGamesState.playerName}. You're connected to Google Play Games Services."
                    playGamesState.isSignedIn ->
                        "Connected to Google Play Games Services."
                    else ->
                        "Sign in with Google Play Games to connect your gamer profile. Achievements and leaderboards are coming soon!"
                },
                style = MaterialTheme.typography.bodyMedium
            )
        },
        dismissButton = if (!playGamesState.isSignedIn) {
            {
                TextButton(onClick = onDismiss) {
                    Text("Not now")
                }
            }
        } else {
            null
        },
        confirmButton = {
            if (playGamesState.isSignedIn) {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            } else {
                Button(onClick = onSignInClick) {
                    Text("Sign in")
                }
            }
        }
    )
}
