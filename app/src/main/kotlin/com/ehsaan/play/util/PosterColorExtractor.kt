package com.ehsaan.play.util

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.QuantizerCelebi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * PixelMusicApp-derived `QuantizerCelebi` + `Hct` ambient color extractor
 * for PosterAmbientGlow on MediaDetailScreen.
 */
object PosterColorExtractor {
    suspend fun extractAmbientColor(bitmap: Bitmap): Color? = withContext(Dispatchers.Default) {
        runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
            val pixels = IntArray(scaled.width * scaled.height)
            scaled.getPixels(pixels, 0, scaled.width, 0, 0, scaled.width, scaled.height)
            val quantized = QuantizerCelebi.quantize(pixels, 16)
            val bestEntry = quantized.entries
                .map { (argb, count) ->
                    val hct = Hct.fromInt(argb)
                    val score = count * (1.0 + hct.chroma / 40.0)
                    argb to score
                }
                .maxByOrNull { it.second }
                ?: return@runCatching null
            Color(bestEntry.first)
        }.getOrNull()
    }
}
