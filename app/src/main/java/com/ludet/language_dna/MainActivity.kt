package com.ludet.language_dna

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.ludet.language_dna.ui.LanguageDnaApp
import com.ludet.language_dna.ui.theme.LanguageDNATheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LanguageDNATheme {
                LanguageDnaApp()
            }
        }
    }
}
