package com.biriri.paints

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.toArgb
import com.biriri.paints.ui.StudioScreen
import com.biriri.paints.ui.theme.QuartoVerde
import com.biriri.paints.ui.theme.QuartoVerdeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = QuartoVerde.Background.toArgb()
        window.navigationBarColor = QuartoVerde.Background.toArgb()

        setContent {
            QuartoVerdeTheme {
                StudioScreen()
            }
        }
    }
}
