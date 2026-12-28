package com.ludet.language_dna.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.model.SentenceStatus
import com.ludet.language_dna.model.StudyMode
import com.ludet.language_dna.ui.AppDestination
import com.ludet.language_dna.ui.LanguageDnaState

@Composable
fun DashboardScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    val activeLang = state.activeTargetLanguage
    val langSentences = state.sentencesForActiveLanguage()
    val statusCounts = SentenceStatus.entries.associateWith { status ->
        langSentences.count { it.status == status }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Active Language Pair Summary Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Learning Path",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${state.nativeLanguageName} → ${activeLang.flagEmoji} ${activeLang.name}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${langSentences.size} sentences in ${activeLang.name} • ${state.targetLanguages.size} desired languages configured",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        // Cloudflare Worker AI Proxy status banner if not configured yet
        if (!state.isWorkerConfigured) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "AI Backend Proxy Not Configured",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = "Add your Cloudflare Worker URL and App Auth Secret in Settings to enable GPT translations and ElevenLabs speech.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                    OutlinedButton(
                        onClick = { state.currentDestination = AppDestination.SETTINGS }
                    ) {
                        Text("Configure")
                    }
                }
            }
        }

        // Study Mode Launchers
        Text(
            text = "Start Studying",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ElevatedCard(
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = StudyMode.STANDARD_REVIEW.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = StudyMode.STANDARD_REVIEW.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            state.selectedStudyMode = StudyMode.STANDARD_REVIEW
                            state.currentDestination = AppDestination.PRACTICE
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Review")
                    }
                }
            }

            ElevatedCard(
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = StudyMode.FOCUS_MODE.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = StudyMode.FOCUS_MODE.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            state.selectedStudyMode = StudyMode.FOCUS_MODE
                            state.currentDestination = AppDestination.PRACTICE
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Focus Mode")
                    }
                }
            }
        }

        // Overall Mastery Breakdown (Section 16 of GEMINI.md)
        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Long-Term Mastery Breakdown (${activeLang.name})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Sentences progress from New to Mastered across multiple sessions and days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val total = langSentences.size.coerceAtLeast(1)
                SentenceStatus.entries.forEach { status ->
                    val count = statusCounts[status] ?: 0
                    val fraction = count.toFloat() / total.toFloat()

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = status.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "$count / ${langSentences.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        LinearProgressIndicator(
                            progress = { fraction },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { state.currentDestination = AppDestination.SENTENCES },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("CSV / Sentences")
                    }
                    Button(
                        onClick = { state.openVoiceCapture() },
                        modifier = Modifier.weight(1f)
                    ) {
                        val pendingCount = state.untranslatedSentences.size
                        Text(
                            if (pendingCount > 0) "🎙️ Record ($pendingCount)" else "🎙️ Record Voice"
                        )
                    }
                }
            }
        }
    }
}
