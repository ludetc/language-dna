package com.ludet.language_dna.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.ludet.language_dna.data.CsvSentenceExporter
import com.ludet.language_dna.data.LanguageFlagCatalog
import com.ludet.language_dna.model.SentenceItem
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.model.UntranslatedSentence
import com.ludet.language_dna.speech.NativeSpeechRecognizer
import com.ludet.language_dna.speech.TranscriptPunctuator
import com.ludet.language_dna.speech.TtsAudioPlayer
import com.ludet.language_dna.ui.LanguageDnaState
import com.ludet.language_dna.ui.SentencesTab

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SentencesScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    val activeLang = state.activeTargetLanguage
    val langSentences = state.sentencesForActiveLanguage()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SentencesTab.entries.forEachIndexed { index, tab ->
                val count = when (tab) {
                    SentencesTab.TRANSLATED -> langSentences.size
                    SentencesTab.UNTRANSLATED -> state.untranslatedSentences.size
                }
                val label = when (tab) {
                    SentencesTab.TRANSLATED -> "Translated ($count)"
                    SentencesTab.UNTRANSLATED -> "🎙️ Untranslated ($count)"
                }
                SegmentedButton(
                    selected = state.selectedSentencesTab == tab,
                    onClick = { state.selectedSentencesTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(
                        index = index,
                        count = SentencesTab.entries.size
                    ),
                    label = { Text(label, maxLines = 1) }
                )
            }
        }

        when (state.selectedSentencesTab) {
            SentencesTab.TRANSLATED -> TranslatedSentencesSection(
                state = state,
                activeLangName = activeLang.name,
                activeLangFlag = activeLang.flagEmoji
            )
            SentencesTab.UNTRANSLATED -> VoiceCaptureUntranslatedSection(
                state = state
            )
        }
    }
}

@Composable
private fun TranslatedSentencesSection(
    state: LanguageDnaState,
    activeLangName: String,
    activeLangFlag: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioPlayer = remember { TtsAudioPlayer() }
    val activeLang = state.activeTargetLanguage
    val langSentences = state.sentencesForActiveLanguage()

    var selectedStatusFilter by remember { mutableStateOf<SentenceStatus?>(null) }
    var importFeedback by remember { mutableStateOf<String?>(null) }
    var showPasteCsvBox by remember { mutableStateOf(false) }
    var csvTextInput by remember { mutableStateOf("") }
    var playingSentenceId by remember { mutableStateOf<String?>(null) }
    var generatingSentenceId by remember { mutableStateOf<String?>(null) }
    var audioErrorMessage by remember { mutableStateOf<String?>(null) }
    var sentenceToDelete by remember { mutableStateOf<SentenceItem?>(null) }

    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    fun stopAudio() {
        audioPlayer.stop()
        playingSentenceId = null
    }

    val csvFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    val count = state.importCsvContent(content)
                    importFeedback = "Imported $count new sentence(s) from CSV into $activeLangName."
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
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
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
                        text = "Upload a CSV file containing sentences in ${state.nativeLanguageName} and $activeLangName (or specify a 3rd column for target language).",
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
                                csvFilePicker.launch(
                                    arrayOf(
                                        "text/*",
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/csv",
                                        "*/*"
                                    )
                                )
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
                            label = { Text("Paste CSV rows (${state.nativeLanguageName}, $activeLangName)") },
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
                text = "$activeLangFlag $activeLangName Sentences (${filteredSentences.size})",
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
            audioErrorMessage?.let { err ->
                Text(
                    text = err,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        items(filteredSentences, key = { it.id }) { sentence ->
            val storedFile = state.getStoredAudioFile(sentence)
            val isThisPlaying = playingSentenceId == sentence.id
            val isThisGenerating = generatingSentenceId == sentence.id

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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (isThisPlaying) {
                                    stopAudio()
                                    return@TextButton
                                }
                                stopAudio()
                                audioErrorMessage = null

                                if (storedFile != null) {
                                    audioPlayer.playFile(
                                        file = storedFile,
                                        onPlaybackStarted = { playingSentenceId = sentence.id },
                                        onPlaybackCompleted = {
                                            if (playingSentenceId == sentence.id) {
                                                playingSentenceId = null
                                            }
                                        },
                                        onError = { msg ->
                                            if (playingSentenceId == sentence.id) {
                                                playingSentenceId = null
                                            }
                                            audioErrorMessage = msg
                                        }
                                    )
                                    return@TextButton
                                }

                                if (!state.isWorkerConfigured) {
                                    audioErrorMessage = "Configure your Cloudflare Worker URL and App Auth Secret in Settings first."
                                    return@TextButton
                                }

                                generatingSentenceId = sentence.id
                                scope.launch {
                                    state.ensureSentenceAudio(
                                        sentence = sentence,
                                        targetLanguage = activeLang
                                    ).onSuccess { savedFile ->
                                        generatingSentenceId = null
                                        audioPlayer.playFile(
                                            file = savedFile,
                                            onPlaybackStarted = { playingSentenceId = sentence.id },
                                            onPlaybackCompleted = {
                                                if (playingSentenceId == sentence.id) {
                                                    playingSentenceId = null
                                                }
                                            },
                                            onError = { msg ->
                                                if (playingSentenceId == sentence.id) {
                                                    playingSentenceId = null
                                                }
                                                audioErrorMessage = msg
                                            }
                                        )
                                    }.onFailure { err ->
                                        generatingSentenceId = null
                                        audioErrorMessage = err.localizedMessage ?: "Failed to generate speech."
                                    }
                                }
                            },
                            enabled = generatingSentenceId == null,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text(
                                when {
                                    isThisGenerating -> "⏳ Saving audio…"
                                    isThisPlaying -> "⏹️ Stop"
                                    storedFile != null -> "🔊 Listen"
                                    else -> "🔊 Generate & Listen"
                                }
                            )
                        }

                        TextButton(
                            onClick = { sentenceToDelete = sentence },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Remove")
                        }
                    }
                }
            }
        }
    }

    sentenceToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { sentenceToDelete = null },
            title = { Text("Remove Sentence?") },
            text = {
                Text(
                    "Remove \"${item.targetText}\" (${item.nativeText}) and its saved audio from $activeLangName?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (playingSentenceId == item.id) {
                            stopAudio()
                        }
                        state.removeSentence(item.id)
                        sentenceToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { sentenceToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun VoiceCaptureUntranslatedSection(
    state: LanguageDnaState
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val activeLang = state.activeTargetLanguage
    val localeTag = remember(state.nativeLanguageName) {
        LanguageFlagCatalog.resolveLocaleTag(state.nativeLanguageName)
    }

    var isListening by remember { mutableStateOf(false) }
    var transcriptDraft by remember { mutableStateOf("") }
    var autoSaveSpoken by remember { mutableStateOf(true) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isErrorStatus by remember { mutableStateOf(false) }
    var exportFeedback by remember { mutableStateOf<String?>(null) }
    var isBatchTranslating by remember { mutableStateOf(false) }
    var isExportError by remember { mutableStateOf(false) }
    var editingSentence by remember { mutableStateOf<UntranslatedSentence?>(null) }
    var translatingSentence by remember { mutableStateOf<UntranslatedSentence?>(null) }
    var showClearConfirm by remember { mutableStateOf(false) }

    val latestAutoSave by rememberUpdatedState(autoSaveSpoken)
    val latestTargetLangName by rememberUpdatedState(activeLang.name)

    fun handleRecognizedTranscript(text: String) {
        val clean = TranscriptPunctuator.format(text, localeTag)
        if (clean.isEmpty()) return
        if (latestAutoSave) {
            val added = state.addUntranslatedSentence(
                nativeText = clean,
                targetLanguageName = latestTargetLangName
            )
            transcriptDraft = ""
            isErrorStatus = false
            statusMessage = if (added) {
                "Saved: \"$clean\""
            } else {
                "Already in untranslated library: \"$clean\""
            }
        } else {
            transcriptDraft = clean
            isErrorStatus = false
            statusMessage = "Transcribed — review or edit below, then tap Save."
        }
    }

    val speechRecognizer = remember(context) {
        NativeSpeechRecognizer(
            context = context,
            onListeningChanged = { listening -> isListening = listening },
            onPartialResult = { partial ->
                transcriptDraft = partial
                isErrorStatus = false
            },
            onFinalResult = { finalTranscript ->
                handleRecognizedTranscript(finalTranscript)
            },
            onError = { message ->
                isErrorStatus = true
                statusMessage = message
            }
        )
    }

    DisposableEffect(speechRecognizer) {
        onDispose { speechRecognizer.destroy() }
    }

    val systemVoiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
            if (!spoken.isNullOrEmpty()) {
                handleRecognizedTranscript(spoken)
            }
        }
    }

    fun launchSystemVoicePrompt() {
        val intent = NativeSpeechRecognizer.buildRecognizerIntent(
            localeTag = localeTag,
            prompt = "Speak a sentence in ${state.nativeLanguageName}"
        )
        runCatching {
            systemVoiceLauncher.launch(intent)
        }.onFailure {
            isErrorStatus = true
            statusMessage = "No voice input app available on this device."
        }
    }

    fun startVoiceCapture() {
        statusMessage = null
        isErrorStatus = false
        if (speechRecognizer.isInlineRecognitionAvailable()) {
            speechRecognizer.startListening(localeTag)
        } else {
            launchSystemVoicePrompt()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startVoiceCapture()
        } else {
            isErrorStatus = true
            statusMessage = "Microphone permission denied. Grant permission to record voice."
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val csvData = state.exportUntranslatedCsv()
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(csvData.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open file for writing.")
            }.onSuccess {
                exportFeedback = "Exported ${state.untranslatedSentences.size} untranslated sentence(s) to CSV."
            }.onFailure { e ->
                exportFeedback = "Export failed: ${e.localizedMessage}"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // Voice Recording Card
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Voice to Text (${state.nativeLanguageName})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Speak sentences in ${state.nativeLanguageName} ($localeTag) to transcribe and collect them for translation into ${activeLang.flagEmoji} ${activeLang.name}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (isListening) {
                                    speechRecognizer.stopListening()
                                } else {
                                    val hasPermission = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (hasPermission) {
                                        startVoiceCapture()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            colors = if (isListening) {
                                ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            } else {
                                ButtonDefaults.buttonColors()
                            },
                            modifier = Modifier.weight(1.4f)
                        ) {
                            Text(if (isListening) "⏹️ Stop Recording" else "🎙️ Record Voice")
                        }

                        OutlinedButton(
                            onClick = {
                                if (isListening) speechRecognizer.cancel()
                                launchSystemVoicePrompt()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("System Mic")
                        }
                    }

                    if (isListening) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Listening in ${state.nativeLanguageName}… speak clearly.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    OutlinedTextField(
                        value = transcriptDraft,
                        onValueChange = { transcriptDraft = it },
                        label = { Text("Transcribed ${state.nativeLanguageName} sentence") },
                        placeholder = { Text("Speak above or type a sentence to save...") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Switch(
                                checked = autoSaveSpoken,
                                onCheckedChange = { autoSaveSpoken = it }
                            )
                            Text(
                                text = "Auto-save recordings",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Button(
                            onClick = {
                                val added = state.addUntranslatedSentence(
                                    nativeText = transcriptDraft,
                                    targetLanguageName = activeLang.name
                                )
                                if (added) {
                                    statusMessage = "Added to untranslated library."
                                    isErrorStatus = false
                                    transcriptDraft = ""
                                } else if (transcriptDraft.isNotBlank()) {
                                    statusMessage = "This sentence is already in your untranslated library."
                                    isErrorStatus = false
                                }
                            },
                            enabled = transcriptDraft.isNotBlank()
                        ) {
                            Text("Save")
                        }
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
        }

        // Untranslated Library Header & CSV Export Card
        item {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Untranslated Library (${state.untranslatedSentences.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (state.untranslatedSentences.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearConfirm = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text("Clear All")
                            }
                        }
                    }

                    Text(
                        text = "Translate with GPT and save ElevenLabs speech permanently on your phone, or export to CSV.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            if (!state.isWorkerConfigured) {
                                isExportError = true
                                exportFeedback = "Configure your Cloudflare Worker URL and App Auth Secret in Settings first."
                                return@Button
                            }
                            isBatchTranslating = true
                            isExportError = false
                            exportFeedback = null
                            scope.launch {
                                state.translateAllUntranslated()
                                    .onSuccess { summary ->
                                        isExportError = false
                                        exportFeedback = if (summary.audioFailedCount > 0) {
                                            "Translated ${summary.translatedCount} sentence(s); saved ${summary.audioSavedCount} audio clip(s) (${summary.audioFailedCount} will generate on first play)."
                                        } else {
                                            "Translated ${summary.translatedCount} sentence(s) & saved ${summary.audioSavedCount} audio clip(s) on phone!"
                                        }
                                    }
                                    .onFailure { err ->
                                        isExportError = true
                                        exportFeedback = "AI translation failed: ${err.localizedMessage ?: "Unknown error"}"
                                    }
                                isBatchTranslating = false
                            }
                        },
                        enabled = state.untranslatedSentences.isNotEmpty() && !isBatchTranslating,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (isBatchTranslating) {
                                "⏳ Translating & saving speech…"
                            } else {
                                "✨ Translate All + Save Speech (${state.untranslatedSentences.size})"
                            }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val fileName = CsvSentenceExporter.suggestedFileName(activeLang.name)
                                csvExportLauncher.launch(fileName)
                            },
                            enabled = state.untranslatedSentences.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("📤 Export CSV")
                        }

                        OutlinedButton(
                            onClick = {
                                val csvData = state.exportUntranslatedCsv()
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Untranslated Sentences CSV")
                                    putExtra(Intent.EXTRA_TEXT, csvData)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, "Share Untranslated CSV")
                                    )
                                }.onFailure {
                                    isExportError = true
                                    exportFeedback = "No app available to share CSV."
                                }
                            },
                            enabled = state.untranslatedSentences.isNotEmpty(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Share CSV")
                        }
                    }

                    exportFeedback?.let { feedback ->
                        Text(
                            text = feedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isExportError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        if (state.untranslatedSentences.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "No untranslated sentences yet",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Tap Record Voice above to capture sentences in ${state.nativeLanguageName}. They will appear here ready for CSV export.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(state.untranslatedSentences, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = item.nativeText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                shape = MaterialTheme.shapes.extraSmall
                            ) {
                                Text(
                                    text = "Untranslated",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        val targetLabel = item.targetLanguageName.ifBlank { activeLang.name }
                        Text(
                            text = "${item.nativeLanguage} → $targetLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = { editingSentence = item }) {
                                Text("Edit")
                            }
                            TextButton(onClick = { translatingSentence = item }) {
                                Text("Translate")
                            }
                            TextButton(onClick = { state.removeUntranslatedSentence(item.id) }) {
                                Text("Remove")
                            }
                        }
                    }
                }
            }
        }
    }

    editingSentence?.let { item ->
        var draft by remember(item.id) { mutableStateOf(item.nativeText) }
        AlertDialog(
            onDismissRequest = { editingSentence = null },
            title = { Text("Edit Sentence") },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text(item.nativeLanguage) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.updateUntranslatedSentence(item.id, draft)
                        editingSentence = null
                    },
                    enabled = draft.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingSentence = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    translatingSentence?.let { item ->
        val targetName = item.targetLanguageName.ifBlank { activeLang.name }
        val sourceName = item.nativeLanguage.ifBlank { state.nativeLanguageName }
        var translationDraft by remember(item.id) { mutableStateOf("") }
        var isTranslatingSingle by remember(item.id) { mutableStateOf(false) }
        var isSavingWithAudio by remember(item.id) { mutableStateOf(false) }
        var translationError by remember(item.id) { mutableStateOf<String?>(null) }
        val isBusy = isTranslatingSingle || isSavingWithAudio

        AlertDialog(
            onDismissRequest = { if (!isBusy) translatingSentence = null },
            title = { Text("Add $targetName Translation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = item.nativeText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    OutlinedButton(
                        onClick = {
                            if (!state.isWorkerConfigured) {
                                translationError = "Configure Worker URL & App Auth Secret in Settings first."
                                return@OutlinedButton
                            }
                            isTranslatingSingle = true
                            translationError = null
                            scope.launch {
                                state.translateSentence(
                                    nativeText = item.nativeText,
                                    sourceLanguage = sourceName,
                                    targetLanguage = targetName
                                ).onSuccess { translated ->
                                    translationDraft = translated
                                }.onFailure { err ->
                                    translationError = err.localizedMessage ?: "Translation failed."
                                }
                                isTranslatingSingle = false
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isTranslatingSingle) "⏳ Translating…" else "✨ Auto-Translate with GPT")
                    }
                    OutlinedTextField(
                        value = translationDraft,
                        onValueChange = {
                            translationDraft = it
                            translationError = null
                        },
                        label = { Text("$targetName translation") },
                        minLines = 2,
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    )
                    translationError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSavingWithAudio = true
                        translationError = null
                        scope.launch {
                            val result = state.promoteUntranslatedSentenceWithAudio(
                                id = item.id,
                                targetText = translationDraft
                            )
                            isSavingWithAudio = false
                            if (result.promoted) {
                                isExportError = !result.audioSaved && result.audioError != null
                                exportFeedback = when {
                                    result.audioSaved -> "Saved translation & ElevenLabs audio permanently on phone."
                                    result.audioError != null -> "Saved translation (audio will retry on first play: ${result.audioError})."
                                    else -> "Moved translation to Study Deck."
                                }
                                translatingSentence = null
                            }
                        }
                    },
                    enabled = translationDraft.isNotBlank() && !isBusy
                ) {
                    Text(if (isSavingWithAudio) "⏳ Saving Audio…" else "Save to Study Deck")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { translatingSentence = null },
                    enabled = !isBusy
                ) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear Untranslated Library?") },
            text = {
                Text("This will remove all ${state.untranslatedSentences.size} untranslated sentence(s). Export them to CSV first if you want to keep a copy.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.clearUntranslatedSentences()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
