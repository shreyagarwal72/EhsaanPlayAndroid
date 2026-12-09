package com.ehsaan.play.ui.theme

import androidx.compose.runtime.Composable
import com.ehsaan.play.ui.m3e.AppFont
import com.ehsaan.play.ui.m3e.ColorStyle
import com.ehsaan.play.ui.m3e.GSFlexPreset
import com.ehsaan.play.ui.m3e.SpectraExpressiveTheme

enum class EhsaanBaseTheme(val id: String, val label: String) {
    CREAM("cream", "Cream Light"),
    DARK_OLIVE("dark-olive", "Dark Olive"),
    OLED_BLACK("oled-black", "OLED Black")
}

enum class EhsaanColorScheme(val id: String, val label: String, val seedHex: String) {
    ORANGE("orange", "Sunset Orange", "#EA580C"),
    OLIVE("olive", "Cinema Olive", "#4E562F"),
    BLUE("blue", "Ocean Blue", "#2563EB"),
    PINK("pink", "Rose Pink", "#DB2777"),
    PURPLE("purple", "Royal Purple", "#7C3AED"),
    MINT("mint", "Sage Mint", "#059669"),
    MONOCHROME("monochrome", "Monochrome", "#52525B")
}

@Composable
fun EhsaanPlayTheme(
    baseTheme: EhsaanBaseTheme = EhsaanBaseTheme.DARK_OLIVE,
    colorScheme: EhsaanColorScheme = EhsaanColorScheme.ORANGE,
    dynamicColor: Boolean = false,
    bloomEnabled: Boolean = true,
    customPrimaryHex: String = "",
    appFont: AppFont = AppFont.SPECTRA,
    fontPreset: GSFlexPreset = GSFlexPreset.SIGNATURE,
    colorStyle: ColorStyle = ColorStyle.EXPRESSIVE,
    expressiveShapesEnabled: Boolean = true,
    expressiveHeaderEnabled: Boolean = true,
    iconStyleSolid: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = baseTheme != EhsaanBaseTheme.CREAM
    val useAmoled = baseTheme == EhsaanBaseTheme.OLED_BLACK
    val effectiveSeed = customPrimaryHex.ifBlank { colorScheme.seedHex }

    SpectraExpressiveTheme(
        darkTheme = isDark,
        dynamicColor = dynamicColor,
        useAmoled = useAmoled,
        bloomEnabled = bloomEnabled,
        customPrimaryHex = effectiveSeed,
        appFont = appFont,
        fontPreset = fontPreset,
        colorStyle = colorStyle,
        expressiveShapesEnabled = expressiveShapesEnabled,
        expressiveHeaderEnabled = expressiveHeaderEnabled,
        iconStyleSolid = iconStyleSolid,
        content = content
    )
}
