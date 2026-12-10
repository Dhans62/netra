package io.github.dhans62.netra

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.dhans62.netra.ui.DevicesScreen
import io.github.dhans62.netra.ui.theme.NetraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetraTheme {
                DevicesScreen()
            }
        }
    }
}
