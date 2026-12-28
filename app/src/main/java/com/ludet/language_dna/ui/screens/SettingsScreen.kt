package com.ludet.language_dna.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.ui.LanguageDnaState
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    var workerUrlDraft by remember(state.workerBaseUrl) { mutableStateOf(state.workerBaseUrl) }
    var appSecretDraft by remember(state.workerAppSecret) { mutableStateOf(state.workerAppSecret) }
    var voiceIdDraft by remember(state.elevenLabsDefaultVoiceId) {
        mutableStateOf(state.elevenLabsDefaultVoiceId)
    }
    var modelIdDraft by remember(state.elevenLabsModelId) {
        mutableStateOf(state.elevenLabsModelId)
    }
    var showSecret by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var isTestingConnection by remember { mutableStateOf(false) }
    var showResetProgressConfirm by remember { mutableStateOf(false) }
    var resetFeedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "AI Backend Proxy (Cloudflare Worker)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "OpenAI (gpt-6-sol translation) and ElevenLabs (target-language speech) are proxied through your Cloudflare Worker with HMAC request signing so API keys stay off the device.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = workerUrlDraft,
                    onValueChange = {
                        workerUrlDraft = it
                        statusMessage = null
                    },
                    label = { Text("Cloudflare Worker URL") },
                    placeholder = { Text("https://languagedna-ai-proxy.<subdomain>.workers.dev") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = appSecretDraft,
                    onValueChange = {
                        appSecretDraft = it
                        statusMessage = null
                    },
                    label = { Text("App Auth Secret (APP_AUTH_SECRET)") },
                    placeholder = { Text("Shared HMAC secret configured in Cloudflare") },
                    singleLine = true,
                    visualTransformation = if (showSecret) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = modelIdDraft,
                    onValueChange = {
                        modelIdDraft = it
                        statusMessage = null
                    },
                    label = { Text("ElevenLabs Model ID") },
                    placeholder = { Text("eleven_v4 (or eleven_v3)") },
                    supportingText = {
                        Text("Both eleven_v4 and eleven_v3 support Arabic / Moroccan Darija.")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = voiceIdDraft,
                    onValueChange = {
                        voiceIdDraft = it
                        statusMessage = null
                    },
                    label = { Text("Default ElevenLabs Voice ID") },
                    placeholder = { Text(LanguageDnaState.DEFAULT_ELEVENLABS_VOICE_ID) },
                    supportingText = {
                        Text("You can override this per language (e.g. a Darija voice) in the Languages tab.")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showSecret = !showSecret },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (showSecret) "Hide Secret" else "Show Secret")
                    }
                    Button(
                        onClick = {
                            state.saveWorkerSettings(
                                baseUrl = workerUrlDraft,
                                appSecret = appSecretDraft,
                                defaultVoiceId = voiceIdDraft,
                                modelId = modelIdDraft
                            )
                            isErrorStatus = false
                            statusMessage = "Worker proxy settings saved."
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Settings")
                    }
                }

                OutlinedButton(
                    onClick = {
                        state.saveWorkerSettings(
                            baseUrl = workerUrlDraft,
                            appSecret = appSecretDraft,
                            defaultVoiceId = voiceIdDraft,
                            modelId = modelIdDraft
                        )
                        isTestingConnection = true
                        statusMessage = null
                        scope.launch {
                            state.testWorkerConnection()
                                .onSuccess { info ->
                                    isErrorStatus = false
                                    statusMessage = "Connected to ${info.service} • GPT: ${info.openaiModel} • TTS: ${info.elevenLabsModel}"
                                }
                                .onFailure { err ->
                                    isErrorStatus = true
                                    statusMessage = "Connection failed: ${err.localizedMessage ?: "Unknown error"}"
                                }
                            isTestingConnection = false
                        }
                    },
                    enabled = !isTestingConnection && workerUrlDraft.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isTestingConnection) "Testing Connection…" else "Test Worker Connection")
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isErrorStatus) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Spaced Mastery Progression Rules",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "• Stage 1 (Learning): Recall within current session\n" +
                        "• Stage 2 (Familiar): Recall in a later session on another day\n" +
                        "• Stage 3 (Consolidating): Recall after several days\n" +
                        "• Stage 4–5 (Mastered): Recall after 1–2+ weeks with increasing intervals",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Study Progress",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Restart your mastery tracking from scratch. All sentences will return to New while keeping your languages, sentences, saved audio, and Worker settings.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showResetProgressConfirm = true },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset All Study Progress")
                }
                resetFeedback?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }

    if (showResetProgressConfirm) {
        AlertDialog(
            onDismissRequest = { showResetProgressConfirm = false },
            title = { Text("Reset All Study Progress?") },
            text = {
                Text(
                    "This will reset all ${state.sentences.size} sentence(s) back to New and clear your attempt history so you can start from scratch. Your languages, sentences, saved audio, and Worker settings will be kept."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.resetAllProgress()
                        showResetProgressConfirm = false
                        resetFeedback = "All study progress has been reset to New."
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Reset Progress")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetProgressConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
