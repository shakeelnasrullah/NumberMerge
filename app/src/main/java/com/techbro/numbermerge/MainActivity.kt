package com.techbro.numbermerge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import com.techbro.numbermerge.ui.GameScreen
import com.techbro.numbermerge.ui.theme.Background
import com.techbro.numbermerge.ui.theme.NumberMergeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NumberMergeTheme {
                GameScreen(modifier = Modifier.fillMaxSize().background(Background))
            }
        }
    }
}
