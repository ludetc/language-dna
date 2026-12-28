package com.ludet.language_dna.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.ui.LanguageDnaState

@Composable
fun SentencesScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activeLang = state.activeTargetLanguage
    val langSentences = state.sentencesForActiveLanguage()

    var selectedStatusFilter by remember { mutableStateOf<SentenceStatus?>(null) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var showPasteCsvBox by remember { mutableStateOf(false) }
    var csvTextInput by remember { mutableStateOf("") }

    val csvFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    val count = state.importCsvContent(content)
                    importFeedback = "Imported $count new sentence(s) from CSV into ${activeLang.name}."
                } else {
                    importFeedback = "Selected CSV file was empty."
                }
            }.onFailure { e ->
                importFeedback = "Error reading CSV file: ${e.localizedMessage}"
            }
        }
    }

    val filteredSentences = remember(langSentences, selectedStatusFilter) {
        if (selectedStatusFilter == null) {
            langSentences
        } else {
            langSentences.filter { it.status == selectedStatusFilter }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Upload Sentences (CSV)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Upload a CSV file containing sentences in ${state.nativeLanguageName} and ${activeLang.name} (or specify a 3rd column for target language).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "native,target,language (optional)\n\"Good morning, how are you?\",\"Buenos días, ¿cómo estás?\",Spanish",
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                csvFilePicker.launch(arrayOf("text/*", "text/csv", "text/comma-separated-values", "application/csv", "*/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Choose CSV File")
                        }
                        OutlinedButton(
                            onClick = { showPasteCsvBox = !showPasteCsvBox },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (showPasteCsvBox) "Hide Paste CSV" else "Paste CSV Text")
                        }
                    }

                    if (showPasteCsvBox) {
                        OutlinedTextField(
                            value = csvTextInput,
                            onValueChange = { csvTextInput = it },
                            label = { Text("Paste CSV rows (${state.nativeLanguageName}, ${activeLang.name})") },
                            placeholder = { Text("I love learning languages,Me encanta aprender idiomas") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val added = state.importCsvContent(csvTextInput)
                                importFeedback = "Added $added new sentence(s)."
                                csvTextInput = ""
                                showPasteCsvBox = false
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Import Rows")
                        }
                    }

                    importFeedback?.let { feedback ->
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${activeLang.flagEmoji} ${activeLang.name} Sentences (${filteredSentences.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatusFilter == null,
                    onClick = { selectedStatusFilter = null },
                    label = { Text("All (${langSentences.size})") }
                )
                SentenceStatus.entries.forEach { status ->
                    val count = langSentences.count { it.status == status }
                    FilterChip(
                        selected = selectedStatusFilter == status,
                        onClick = {
                            selectedStatusFilter = if (selectedStatusFilter == status) null else status
                        },
                        label = { Text("${status.label} ($count)") }
                    )
                }
            }
        }

        items(filteredSentences, key = { it.id }) { sentence ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = sentence.targetText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = MaterialTheme.shapes.extraSmall
                        ) {
                            Text(
                                text = sentence.status.label,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = sentence.nativeText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Correct: ${sentence.correctAnswers} • Incorrect: ${sentence.incorrectAnswers} • Sessions: ${sentence.separateSessionsCount}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}
