package com.sa2010sl.maxvo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.sa2010sl.maxvo.ui.BoostScreen
import com.sa2010sl.maxvo.ui.sa2010slBoostTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            sa2010slBoostTheme {
                BoostScreen()
            }
        }
    }
}
