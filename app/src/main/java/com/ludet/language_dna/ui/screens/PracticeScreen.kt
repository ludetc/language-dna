package com.ludet.language_dna.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.model.StudyMode
import com.ludet.language_dna.speech.TtsAudioPlayer
import com.ludet.language_dna.ui.AppDestination
import com.ludet.language_dna.ui.LanguageDnaState
import kotlinx.coroutines.launch

@Composable
fun PracticeScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audioPlayer = remember(context) { TtsAudioPlayer(context) }

    val activeLang = state.activeTargetLanguage
    val allSentences = state.sentencesForActiveLanguage()

    // In Focus Mode, start with a small group (up to 4 weak/new sentences)
    val practiceQueue = remember(allSentences, state.selectedStudyMode) {
        if (state.selectedStudyMode == StudyMode.FOCUS_MODE) {
            allSentences.sortedBy { it.correctAnswers - it.incorrectAnswers }.take(4)
        } else {
            allSentences
        }
    }

    var currentIndex by remember(practiceQueue) { mutableIntStateOf(0) }
    var isTranslationRevealed by remember(currentIndex) { mutableStateOf(false) }
    var sessionCorrect by remember(state.selectedStudyMode, state.activeTargetLanguageId) { mutableIntStateOf(0) }
    var sessionTotal by remember(state.selectedStudyMode, state.activeTargetLanguageId) { mutableIntStateOf(0) }
    var isGeneratingSpeech by remember { mutableStateOf(false) }
    var isPlayingSpeech by remember { mutableStateOf(false) }
    var speechStatusMessage by remember { mutableStateOf<String?>(null) }
    var isSpeechError by remember { mutableStateOf(false) }

    DisposableEffect(audioPlayer) {
        onDispose { audioPlayer.release() }
    }

    fun stopSpeechPlayback() {
        audioPlayer.stop()
        isPlayingSpeech = false
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Study Mode Selector Tabs
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StudyMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.selectedStudyMode == mode,
                    onClick = {
                        stopSpeechPlayback()
                        state.selectedStudyMode = mode
                    },
                    label = { Text(mode.title) }
                )
            }
        }

        // Session Counter Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${activeLang.flagEmoji} ${activeLang.name} • ${state.selectedStudyMode.title}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Session: $sessionCorrect / $sessionTotal",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }

        if (practiceQueue.isEmpty()) {
            ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "No sentences for ${activeLang.name} yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Upload a CSV file or translate voice sentences in ${state.nativeLanguageName} into ${activeLang.name} to begin practicing.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = { state.currentDestination = AppDestination.SENTENCES }) {
                        Text("Go to Sentences")
                    }
                }
            }
            return@Column
        }

        val currentSentence = practiceQueue[currentIndex % practiceQueue.size]

        ElevatedCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Status: ${currentSentence.status.label}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "Card ${(currentIndex % practiceQueue.size) + 1} of ${practiceQueue.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Target Language Sentence
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = activeLang.name,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = currentSentence.targetText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                // ElevenLabs TTS Play Button (proxied via Cloudflare Worker, cached on-device)
                OutlinedButton(
                    onClick = {
                        if (isPlayingSpeech) {
                            stopSpeechPlayback()
                            return@OutlinedButton
                        }
                        val voiceId = state.effectiveVoiceIdFor(activeLang)
                        val modelId = state.elevenLabsModelId
                        val cachedFile = audioPlayer.getCachedAudio(
                            text = currentSentence.targetText,
                            voiceId = voiceId,
                            modelId = modelId,
                            languageCode = activeLang.code
                        )

                        if (cachedFile != null) {
                            speechStatusMessage = null
                            isSpeechError = false
                            audioPlayer.playFile(
                                file = cachedFile,
                                onPlaybackStarted = { isPlayingSpeech = true },
                                onPlaybackCompleted = { isPlayingSpeech = false },
                                onError = { msg ->
                                    isPlayingSpeech = false
                                    isSpeechError = true
                                    speechStatusMessage = msg
                                }
                            )
                            return@OutlinedButton
                        }

                        if (!state.isWorkerConfigured) {
                            isSpeechError = true
                            speechStatusMessage = "Configure your Cloudflare Worker URL and App Auth Secret in Settings first."
                            return@OutlinedButton
                        }

                        isGeneratingSpeech = true
                        isSpeechError = false
                        speechStatusMessage = null

                        scope.launch {
                            state.synthesizeTargetSpeech(
                                text = currentSentence.targetText,
                                targetLanguage = activeLang
                            ).onSuccess { audioBytes ->
                                val savedFile = audioPlayer.saveToCache(
                                    audioBytes = audioBytes,
                                    text = currentSentence.targetText,
                                    voiceId = voiceId,
                                    modelId = modelId,
                                    languageCode = activeLang.code
                                )
                                isGeneratingSpeech = false
                                audioPlayer.playFile(
                                    file = savedFile,
                                    onPlaybackStarted = { isPlayingSpeech = true },
                                    onPlaybackCompleted = { isPlayingSpeech = false },
                                    onError = { msg ->
                                        isPlayingSpeech = false
                                        isSpeechError = true
                                        speechStatusMessage = msg
                                    }
                                )
                            }.onFailure { err ->
                                isGeneratingSpeech = false
                                isSpeechError = true
                                speechStatusMessage = err.localizedMessage ?: "Failed to generate speech."
                            }
                        }
                    },
                    enabled = !isGeneratingSpeech,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            isGeneratingSpeech -> "⏳ Generating ${activeLang.name} speech…"
                            isPlayingSpeech -> "⏹️ Stop Audio"
                            else -> "🔊 Play ${activeLang.name} Speech"
                        }
                    )
                }

                speechStatusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isSpeechError) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                    )
                }

                // Reveal Native Language Meaning
                if (isTranslationRevealed) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = state.nativeLanguageName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentSentence.nativeText,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }

                    // Thumbs Up / Thumbs Down Grading Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(
                            onClick = {
                                stopSpeechPlayback()
                                state.recordAttempt(currentSentence.id, isCorrect = false)
                                sessionTotal++
                                speechStatusMessage = null
                                isSpeechError = false
                                currentIndex = (currentIndex + 1) % practiceQueue.size
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("👎 Needs Practice")
                        }
                        Button(
                            onClick = {
                                stopSpeechPlayback()
                                state.recordAttempt(currentSentence.id, isCorrect = true)
                                sessionCorrect++
                                sessionTotal++
                                speechStatusMessage = null
                                isSpeechError = false
                                currentIndex = (currentIndex + 1) % practiceQueue.size
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("👍 Got It")
                        }
                    }
                } else {
                    Button(
                        onClick = { isTranslationRevealed = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Reveal ${state.nativeLanguageName} Translation")
                    }
                }

                // Sentence History Metadata
                Text(
                    text = "Attempts: ${currentSentence.totalAttempts} (${currentSentence.correctAnswers}✓ / ${currentSentence.incorrectAnswers}✗) • Sessions: ${currentSentence.separateSessionsCount}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
