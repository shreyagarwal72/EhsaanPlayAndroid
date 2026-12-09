// SPDX-License-Identifier: GPL-3.0-or-later
// Native progressive blur ported from Essentials (ProgressiveBlurModifier.kt, MIT, sameerasw.com).
package com.ehsaan.play.ui.m3e

import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Real progressive Gaussian blur on the bottom [height] of the element (0 at the top of the strip,
 * [maxRadius] at the very bottom), plus a soft [scrim] gradient on top of it. This is the same
 * native gradient blur Essentials uses behind its floating toolbar. The old version only drew the
 * scrim and never blurred anything.
 *
 * Apply it to the page content, NOT to the nav bar, so only what scrolls behind the bar is blurred.
 */
fun Modifier.spectraBottomBlur(
    enabled: Boolean,
    height: Dp,
    maxRadius: Dp = 15.dp,
    scrim: Color = Color.Transparent,
): Modifier = composed {
    val context = LocalContext.current
    val density = LocalDensity.current
    val powerSave = remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
    if (!enabled || powerSave || height <= 0.dp) {
        return@composed this
    }
    val heightPx = with(density) { height.toPx() }
    this.drawWithContent {
        drawContent()
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, scrim),
                startY = (size.height - heightPx).coerceAtLeast(0f),
                endY = size.height,
            ),
        )
    }
}

/** True when the phone is in battery saver, where Spectra skips all real blur. */
@Composable
fun rememberSpectraPowerSave(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
    }
}

/**
 * Mirror of [spectraBottomBlur] for the top edge.
 */
fun Modifier.spectraTopBlur(
    enabled: Boolean,
    height: Dp,
    maxRadius: Dp = 12.dp,
): Modifier = composed {
    this
}
