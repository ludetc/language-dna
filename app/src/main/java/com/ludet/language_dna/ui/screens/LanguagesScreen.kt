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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.ui.LanguageDnaState

@Composable
fun LanguagesScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    var nativeLangDraft by remember(state.nativeLanguageName) { mutableStateOf(state.nativeLanguageName) }
    var newDesiredName by remember { mutableStateOf("") }
    var newDesiredCode by remember { mutableStateOf("") }
    var newDesiredFlag by remember { mutableStateOf("🌐") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Native Language Card
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Native Language",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Your reference language for sentence translations.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = nativeLangDraft,
                        onValueChange = { nativeLangDraft = it },
                        label = { Text("Native Language") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { state.saveNativeLanguage(nativeLangDraft) }
                    ) {
                        Text("Save")
                    }
                }
            }
        }

        // Desired Languages List
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Desired Languages (${state.targetLanguages.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "You can learn multiple desired languages. Select the active language below:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                state.targetLanguages.forEach { lang ->
                    val isSelected = lang.id == state.activeTargetLanguageId
                    val sentenceCount = state.sentences.count { it.targetLanguageId == lang.id }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { state.activeTargetLanguageId = lang.id }
                                )
                                Column {
                                    Text(
                                        text = "${lang.flagEmoji} ${lang.name} (${lang.code.uppercase()})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "$sentenceCount sentence(s)",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            if (state.targetLanguages.size > 1) {
                                OutlinedButton(
                                    onClick = { state.removeTargetLanguage(lang.id) }
                                ) {
                                    Text("Remove")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Add Desired Language Card
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Add Another Desired Language",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = newDesiredName,
                    onValueChange = { newDesiredName = it },
                    label = { Text("Language Name (e.g. Italian, Japanese)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newDesiredCode,
                        onValueChange = { newDesiredCode = it },
                        label = { Text("ISO Code (e.g. it, ja)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newDesiredFlag,
                        onValueChange = { newDesiredFlag = it },
                        label = { Text("Flag Emoji") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Button(
                    onClick = {
                        if (newDesiredName.isNotBlank()) {
                            state.addTargetLanguage(
                                name = newDesiredName,
                                code = newDesiredCode,
                                flagEmoji = newDesiredFlag
                            )
                            newDesiredName = ""
                            newDesiredCode = ""
                            newDesiredFlag = "🌐"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Desired Language")
                }
            }
        }
    }
}
