package com.ludet.language_dna.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.data.FlagOption
import com.ludet.language_dna.data.LanguageFlagCatalog
import com.ludet.language_dna.model.LanguageProfile
import com.ludet.language_dna.ui.LanguageDnaState

@Composable
fun LanguagesScreen(
    state: LanguageDnaState,
    modifier: Modifier = Modifier
) {
    var nativeLangDraft by remember(state.nativeLanguageName) { mutableStateOf(state.nativeLanguageName) }
    var newDesiredName by remember { mutableStateOf("") }
    var newDesiredCode by remember { mutableStateOf("") }
    var newDesiredFlag by remember { mutableStateOf(LanguageFlagCatalog.DEFAULT_FLAG) }
    var newDesiredVoiceId by remember { mutableStateOf("") }
    var flagManuallyEdited by remember { mutableStateOf(false) }
    var showFlagLookupDialog by remember { mutableStateOf(false) }
    var editingVoiceLanguage by remember { mutableStateOf<LanguageProfile?>(null) }
    var languageToRemove by remember { mutableStateOf<LanguageProfile?>(null) }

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
                                        text = buildString {
                                            append("$sentenceCount sentence(s)")
                                            if (lang.elevenLabsVoiceId.isNotBlank()) {
                                                append(" • Custom voice")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(
                                    onClick = { editingVoiceLanguage = lang }
                                ) {
                                    Text("Voice")
                                }
                                if (state.targetLanguages.size > 1) {
                                    OutlinedButton(
                                        onClick = { languageToRemove = lang }
                                    ) {
                                        Text("Remove")
                                    }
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
                    onValueChange = { updatedName ->
                        newDesiredName = updatedName
                        if (!flagManuallyEdited) {
                            newDesiredFlag = LanguageFlagCatalog.autoResolveFlag(
                                languageName = updatedName,
                                isoCode = newDesiredCode
                            ) ?: LanguageFlagCatalog.DEFAULT_FLAG
                        }
                    },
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
                        onValueChange = { updatedCode ->
                            newDesiredCode = updatedCode
                            if (!flagManuallyEdited) {
                                newDesiredFlag = LanguageFlagCatalog.autoResolveFlag(
                                    languageName = newDesiredName,
                                    isoCode = updatedCode
                                ) ?: LanguageFlagCatalog.DEFAULT_FLAG
                            }
                        },
                        label = { Text("ISO Code (e.g. it, ja)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = newDesiredFlag,
                        onValueChange = { rawInput ->
                            val cleaned = if (
                                newDesiredFlag == LanguageFlagCatalog.DEFAULT_FLAG &&
                                rawInput.contains(LanguageFlagCatalog.DEFAULT_FLAG) &&
                                rawInput.length > LanguageFlagCatalog.DEFAULT_FLAG.length
                            ) {
                                rawInput.replace(LanguageFlagCatalog.DEFAULT_FLAG, "")
                            } else {
                                rawInput
                            }
                            newDesiredFlag = cleaned
                            flagManuallyEdited = cleaned.isNotBlank() && cleaned != LanguageFlagCatalog.DEFAULT_FLAG
                        },
                        label = { Text("Flag Emoji") },
                        placeholder = { Text("Emoji or search") },
                        trailingIcon = {
                            TextButton(
                                onClick = { showFlagLookupDialog = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("🔍")
                            }
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live auto-pulled flag suggestions + Lookup right under Flag Emoji
                val isSearchingFlags = newDesiredName.isNotBlank() ||
                    newDesiredCode.isNotBlank() ||
                    LanguageFlagCatalog.isTextLookupQuery(newDesiredFlag)

                val flagSuggestions = remember(newDesiredName, newDesiredCode, newDesiredFlag) {
                    LanguageFlagCatalog.suggestFlags(
                        languageName = newDesiredName,
                        isoCode = newDesiredCode,
                        flagInput = newDesiredFlag,
                        limit = 12
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when {
                                flagSuggestions.isEmpty() -> "No matching flags — try lookup"
                                isSearchingFlags -> "Matching flags"
                                else -> "Flag suggestions"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(
                            onClick = { showFlagLookupDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Text("Browse all flags")
                        }
                    }

                    if (flagSuggestions.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(flagSuggestions, key = { it.flag }) { option ->
                                FilterChip(
                                    selected = newDesiredFlag == option.flag,
                                    onClick = {
                                        newDesiredFlag = option.flag
                                        flagManuallyEdited = true
                                        if (newDesiredCode.isBlank() && option.isoCode.isNotBlank()) {
                                            newDesiredCode = option.isoCode
                                        }
                                    },
                                    label = { Text("${option.flag} ${option.shortLabel}") }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = newDesiredVoiceId,
                    onValueChange = { newDesiredVoiceId = it },
                    label = { Text("ElevenLabs Voice ID (optional)") },
                    placeholder = { Text("e.g. a Moroccan Darija voice ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = {
                        if (newDesiredName.isNotBlank()) {
                            val resolvedFlag = LanguageFlagCatalog.resolveFinalFlag(
                                flagInput = newDesiredFlag,
                                languageName = newDesiredName,
                                isoCode = newDesiredCode
                            )
                            state.addTargetLanguage(
                                name = newDesiredName,
                                code = newDesiredCode,
                                flagEmoji = resolvedFlag,
                                voiceId = newDesiredVoiceId
                            )
                            newDesiredName = ""
                            newDesiredCode = ""
                            newDesiredFlag = LanguageFlagCatalog.DEFAULT_FLAG
                            newDesiredVoiceId = ""
                            flagManuallyEdited = false
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Add Desired Language")
                }
            }
        }
    }

    languageToRemove?.let { lang ->
        val count = state.sentences.count { it.targetLanguageId == lang.id }
        AlertDialog(
            onDismissRequest = { languageToRemove = null },
            title = { Text("Remove ${lang.flagEmoji} ${lang.name}?") },
            text = {
                Text(
                    "This will permanently remove ${lang.name} along with its $count sentence(s) and any saved speech audio from your phone."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.removeTargetLanguage(lang.id)
                        languageToRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { languageToRemove = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    editingVoiceLanguage?.let { lang ->
        var voiceDraft by remember(lang.id) { mutableStateOf(lang.elevenLabsVoiceId) }
        AlertDialog(
            onDismissRequest = { editingVoiceLanguage = null },
            title = { Text("${lang.flagEmoji} ${lang.name} Voice") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Leave blank to use the default ElevenLabs Voice ID from Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = voiceDraft,
                        onValueChange = { voiceDraft = it },
                        label = { Text("ElevenLabs Voice ID") },
                        placeholder = { Text(state.elevenLabsDefaultVoiceId) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        state.updateTargetLanguageVoiceId(lang.id, voiceDraft)
                        editingVoiceLanguage = null
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingVoiceLanguage = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showFlagLookupDialog) {
        FlagLookupDialog(
            initialQuery = if (LanguageFlagCatalog.isTextLookupQuery(newDesiredFlag)) {
                newDesiredFlag.replace(LanguageFlagCatalog.DEFAULT_FLAG, "").trim()
            } else {
                ""
            },
            selectedFlag = newDesiredFlag,
            onSelect = { option ->
                newDesiredFlag = option.flag
                flagManuallyEdited = true
                if (newDesiredCode.isBlank() && option.isoCode.isNotBlank()) {
                    newDesiredCode = option.isoCode
                }
                showFlagLookupDialog = false
            },
            onDismiss = { showFlagLookupDialog = false }
        )
    }
}

@Composable
private fun FlagLookupDialog(
    initialQuery: String,
    selectedFlag: String,
    onSelect: (FlagOption) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf(initialQuery) }
    val results = remember(searchQuery) {
        LanguageFlagCatalog.search(searchQuery, limit = 300)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Flag Lookup") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search language, country, or code") },
                    placeholder = { Text("e.g. Italian, Brazil, jp, es") },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            TextButton(
                                onClick = { searchQuery = "" },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text("✕")
                            }
                        }
                    } else {
                        null
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (results.isEmpty()) {
                    Text(
                        text = "No flags matched \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(results, key = { "${it.flag}-${it.countryCode}-${it.label}" }) { option ->
                            val isSelected = option.flag == selectedFlag
                            val codeBadge = listOfNotNull(
                                option.isoCode.takeIf { it.isNotBlank() }?.uppercase(),
                                option.countryCode.takeIf {
                                    it.isNotBlank() && !it.equals(option.isoCode, ignoreCase = true)
                                }?.uppercase()
                            ).joinToString(" · ")

                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelect(option) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${option.flag}  ${option.label}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (codeBadge.isNotEmpty()) {
                                        Text(
                                            text = codeBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
