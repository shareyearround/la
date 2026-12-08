package com.sa2010sl.maxvo.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.sa2010sl.maxvo.R
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * The official "Numio." wordmark, exactly as shipped in the brand files:
 * cream letters for dark screens, dark letters for light screens.
 * Never redraw or recolour it; swap these two PNGs if the brand ever changes.
 */
@Composable
fun OfficialWordmark(dark: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = "SA2010SL",
        color = if (dark) Color.White else Color.Black,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        letterSpacing = (-0.5).sp,
        modifier = modifier
    )
}
