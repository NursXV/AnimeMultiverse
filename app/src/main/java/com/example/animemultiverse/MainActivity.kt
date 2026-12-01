package com.example.animemultiverse

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.example.animemultiverse.ui.battle.BattleScreen
import com.example.animemultiverse.ui.theme.AnimeMultiverseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AnimeMultiverseTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    BattleScreen(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BattleScreenHostPreview() {
    AnimeMultiverseTheme {
        BattleScreen(modifier = Modifier.fillMaxSize())
    }
}