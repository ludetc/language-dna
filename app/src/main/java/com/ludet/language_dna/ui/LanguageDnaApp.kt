package com.ludet.language_dna.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ludet.language_dna.R
import com.ludet.language_dna.ui.screens.DashboardScreen
import com.ludet.language_dna.ui.screens.LanguagesScreen
import com.ludet.language_dna.ui.screens.PracticeScreen
import com.ludet.language_dna.ui.screens.SentencesScreen
import com.ludet.language_dna.ui.screens.SettingsScreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageDnaApp() {
    val context = LocalContext.current
    val appState = remember { LanguageDnaState(context) }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_brand_logo),
                            contentDescription = "LanguageDNA logo",
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = "LanguageDNA",
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    Box {
                        val activeLang = appState.activeTargetLanguage
                        OutlinedButton(
                            onClick = { languageMenuExpanded = true }
                        ) {
                            Text("${activeLang.flagEmoji} ${activeLang.name} ▾")
                        }
                        DropdownMenu(
                            expanded = languageMenuExpanded,
                            onDismissRequest = { languageMenuExpanded = false }
                        ) {
                            appState.targetLanguages.forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Text("${lang.flagEmoji} ${lang.name} (${lang.code.uppercase()})")
                                    },
                                    onClick = {
                                        appState.activeTargetLanguageId = lang.id
                                        languageMenuExpanded = false
                                    }
                                )
                            }
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("+ Manage Desired Languages") },
                                onClick = {
                                    languageMenuExpanded = false
                                    appState.currentDestination = AppDestination.LANGUAGES
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            NavigationBar {
                AppDestination.entries.forEach { destination ->
                    NavigationBarItem(
                        selected = appState.currentDestination == destination,
                        onClick = { appState.currentDestination = destination },
                        icon = {
                            val iconEmoji = when (destination) {
                                AppDestination.DASHBOARD -> "🏠"
                                AppDestination.PRACTICE -> "🎯"
                                AppDestination.SENTENCES -> "📄"
                                AppDestination.LANGUAGES -> "🌍"
                                AppDestination.SETTINGS -> "⚙️"
                            }
                            Text(iconEmoji)
                        },
                        label = { Text(destination.label) }
                    )
                }
            }
        }
    ) { innerPadding ->
        val contentModifier = Modifier.padding(innerPadding)
        when (appState.currentDestination) {
            AppDestination.DASHBOARD -> DashboardScreen(state = appState, modifier = contentModifier)
            AppDestination.PRACTICE -> PracticeScreen(state = appState, modifier = contentModifier)
            AppDestination.SENTENCES -> SentencesScreen(state = appState, modifier = contentModifier)
            AppDestination.LANGUAGES -> LanguagesScreen(state = appState, modifier = contentModifier)
            AppDestination.SETTINGS -> SettingsScreen(state = appState, modifier = contentModifier)
        }
    }
}
