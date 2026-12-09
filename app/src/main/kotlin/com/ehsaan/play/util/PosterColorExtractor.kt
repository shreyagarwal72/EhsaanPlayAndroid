package com.ehsaan.play.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.QuantizerCelebi
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFruitSalad
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class PosterPaletteStyle {
    EXPRESSIVE,
    VIBRANT,
    TONAL_SPOT,
    FRUIT_SALAD,
    MONOCHROME
}

data class PosterPalette(
    val seed: Color,
    val primary: Color,
    val primaryContainer: Color,
    val secondaryContainer: Color,
    val tertiaryContainer: Color
)

/**
 * PixelMusicApp-derived `QuantizerCelebi` + `Hct` + `DynamicScheme` poster palette extractor.
 */
object PosterColorExtractor {
    suspend fun extractPalette(
        bitmap: Bitmap,
        isDark: Boolean,
        style: PosterPaletteStyle = PosterPaletteStyle.EXPRESSIVE
    ): PosterPalette? = withContext(Dispatchers.Default) {
        runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            val quantized = QuantizerCelebi.quantize(pixels, 16)
            val bestArgb = quantized.entries
                .map { (argb, count) ->
                    val hct = Hct.fromInt(argb)
                    val score = count * (1.0 + hct.chroma / 40.0)
                    argb to score
                }
                .maxByOrNull { it.second }
                ?.first ?: return@runCatching null

            val hct = Hct.fromInt(bestArgb)
            val scheme = when (style) {
                PosterPaletteStyle.EXPRESSIVE -> SchemeExpressive(hct, isDark, 0.0)
                PosterPaletteStyle.VIBRANT -> SchemeVibrant(hct, isDark, 0.0)
                PosterPaletteStyle.TONAL_SPOT -> SchemeTonalSpot(hct, isDark, 0.0)
                PosterPaletteStyle.FRUIT_SALAD -> SchemeFruitSalad(hct, isDark, 0.0)
                PosterPaletteStyle.MONOCHROME -> SchemeMonochrome(hct, isDark, 0.0)
            }
            PosterPalette(
                seed = Color(bestArgb),
                primary = Color(scheme.primary),
                primaryContainer = Color(scheme.primaryContainer),
                secondaryContainer = Color(scheme.secondaryContainer),
                tertiaryContainer = Color(scheme.tertiaryContainer)
            )
        }.getOrNull()
    }
}
