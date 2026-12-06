package com.uv.picnexa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.uv.picnexa.core.navigation.PicnexaNavHost
import com.uv.picnexa.core.theme.AppThemeController
import com.uv.picnexa.core.theme.PicnexaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppThemeController.init(this)
        setContent {
            val isDark by AppThemeController.isDarkTheme.collectAsState()
            PicnexaTheme(darkTheme = isDark) {
                PicnexaNavHost(
                    onToggleTheme = {
                        AppThemeController.setDarkTheme(this, !isDark)
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview(showBackground = true)
fun MainActivityPreview() {
    PicnexaTheme {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = { Text("PICNEXA") }
                )
            }
        ) { paddingValues ->
            Card(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(16.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Text(
                    text = "PICNEXA\nEvery Picture. Smarter Memories.",
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}
