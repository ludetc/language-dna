package com.ludet.language_dna.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.ui.LanguageDnaState

@Composable
fun SettingsScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    var apiKeyDraft by remember(state.elevenLabsApiKey) { mutableStateOf(state.elevenLabsApiKey) }
    var voiceIdDraft by remember(state.elevenLabsDefaultVoiceId) { mutableStateOf(state.elevenLabsDefaultVoiceId) }
    var showApiKey by remember { mutableStateOf(false) }
    var savedMessage by remember { mutableStateOf<String?>(null) }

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
                    text = "ElevenLabs Speech Configuration",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Enter your ElevenLabs API key to synthesize natural speech for your desired languages.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = {
                        apiKeyDraft = it
                        savedMessage = null
                    },
                    label = { Text("ElevenLabs API Key") },
                    placeholder = { Text("xi-api-key...") },
                    singleLine = true,
                    visualTransformation = if (showApiKey) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = voiceIdDraft,
                    onValueChange = {
                        voiceIdDraft = it
                        savedMessage = null
                    },
                    label = { Text("Default ElevenLabs Voice ID") },
                    placeholder = { Text("21m00Tcm4TlvDq8ikWAM") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showApiKey = !showApiKey },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(if (showApiKey) "Hide Key" else "Show Key")
                    }
                    Button(
                        onClick = {
                            state.saveElevenLabsSettings(apiKeyDraft, voiceIdDraft)
                            savedMessage = "ElevenLabs API settings saved!"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Settings")
                    }
                }

                savedMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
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
    }
}
