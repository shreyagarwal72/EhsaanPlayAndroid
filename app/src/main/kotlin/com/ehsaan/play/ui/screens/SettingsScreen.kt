package com.ehsaan.play.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroup
import com.ehsaan.play.ui.m3e.PetalGroupNavigationRow
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalSettingsSection
import com.ehsaan.play.ui.m3e.PetalSettingsToggleRow
import com.ehsaan.play.ui.m3e.PetalSliderRow
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.SpectraColorPickerDialog
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding
import com.ehsaan.play.ui.theme.EhsaanBaseTheme
import com.ehsaan.play.ui.theme.EhsaanColorScheme
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: UserSettings,
    topPadding: PaddingValues,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onExportBackup: suspend () -> String,
    onImportBackup: (String, (Boolean, String) -> Unit) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showColorPicker by remember { mutableStateOf(false) }
    var showApiKeysSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            top = topPadding.calculateTopPadding() + 12.dp,
            bottom = spectraNavBarContentPadding().calculateBottomPadding() + 24.dp,
            start = 16.dp,
            end = 16.dp
        ),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // 1. Multi-Theme & Appearance
        item {
            PetalSettingsSection(title = "Appearance & Spectra M3E") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(EhsaanBaseTheme.entries.size) { idx ->
                            val mode = EhsaanBaseTheme.entries[idx]
                            PetalFilterChip(
                                selected = settings.baseThemeId == mode.id,
                                onClick = { onUpdateSettings { it.copy(baseThemeId = mode.id) } },
                                label = { Text(mode.label) },
                                leadingIcon = { Icon(Icons.Rounded.DarkMode, null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(EhsaanColorScheme.entries.size) { idx ->
                            val cs = EhsaanColorScheme.entries[idx]
                            val swatch = Color(android.graphics.Color.parseColor(cs.seedHex))
                            val selected = settings.colorSchemeId == cs.id && settings.customPrimaryHex.isBlank()
                            Surface(
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        onUpdateSettings {
                                            it.copy(colorSchemeId = cs.id, customPrimaryHex = "", dynamicColor = false)
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(swatch)
                                    )
                                    Text(cs.label, style = PetalText.badge)
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        PetalGroupNavigationRow(
                            title = "Custom Color Studio",
                            subtitle = settings.customPrimaryHex.ifBlank { "Pick custom seed hex" },
                            icon = Icons.Rounded.ColorLens,
                            variant = PetalBadgeVariant.PRIMARY,
                            position = PetalGroupPosition.TOP,
                            onClick = { showColorPicker = true }
                        )
                        PetalSettingsToggleRow(
                            title = "Material You Dynamic Color",
                            subtitle = "Follow Android wallpaper palette",
                            checked = settings.dynamicColor,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColor = v) } },
                            icon = Icons.Rounded.Palette,
                            position = PetalGroupPosition.MIDDLE
                        )
                        PetalSettingsToggleRow(
                            title = "Ambient Bloom Background",
                            subtitle = "Morphing expressive blur shapes",
                            checked = settings.bloomEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(bloomEnabled = v) } },
                            icon = Icons.Rounded.AutoAwesome,
                            position = PetalGroupPosition.MIDDLE
                        )
                        PetalSettingsToggleRow(
                            title = "Expressive M3E Shapes",
                            subtitle = "Organic polygon badges and headers",
                            checked = settings.expressiveShapesEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(expressiveShapesEnabled = v) } },
                            icon = Icons.Rounded.Category,
                            position = PetalGroupPosition.MIDDLE
                        )
                        PetalSettingsToggleRow(
                            title = "Quantum Launch Animation",
                            subtitle = "Spectra glyph stream on cold start",
                            checked = settings.launchAnimationEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(launchAnimationEnabled = v) } },
                            icon = Icons.Rounded.AutoAwesome,
                            position = PetalGroupPosition.BOTTOM
                        )
                    }
                }
            }
        }

        // 2. Navigation & Layout Tweaks (FancySliders)
        item {
            PetalSettingsSection(title = "Navigation & Tweaks") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PetalSettingsToggleRow(
                        title = "Swap Search & Lists",
                        subtitle = "Move Search into the scalloped bottom navbar",
                        checked = settings.swapSearchAndLists,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(swapSearchAndLists = v) } },
                        icon = Icons.Rounded.SwapHoriz,
                        position = PetalGroupPosition.TOP
                    )
                    PetalSettingsToggleRow(
                        title = "Auto-Hide Header on Scroll",
                        subtitle = "Collapse header when scrolling down",
                        checked = settings.autoHideHeader,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideHeader = v) } },
                        icon = Icons.Rounded.Tune,
                        position = PetalGroupPosition.MIDDLE
                    )
                    PetalSettingsToggleRow(
                        title = "Auto-Hide Bottom Navbar",
                        subtitle = "Slide down scalloped dock on scroll",
                        checked = settings.autoHideNavBar,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(autoHideNavBar = v) } },
                        icon = Icons.Rounded.Tune,
                        position = PetalGroupPosition.MIDDLE
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PetalSliderRow(
                            title = "Watchlist Grid Columns",
                            value = settings.watchlistColumns.toFloat(),
                            onValueChange = { v -> onUpdateSettings { it.copy(watchlistColumns = v.toInt().coerceIn(2, 4)) } },
                            valueRange = 2f..4f,
                            steps = 1,
                            valueLabel = "${settings.watchlistColumns}"
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        PetalSliderRow(
                            title = "Hero Backdrop Opacity",
                            value = settings.heroBackdropOpacity,
                            onValueChange = { v -> onUpdateSettings { it.copy(heroBackdropOpacity = v) } },
                            valueRange = 0.3f..1.0f,
                            valueLabel = "${(settings.heroBackdropOpacity * 100).toInt()}%"
                        )
                    }
                }
            }
        }

        // 3. API Keys & Backup
        item {
            PetalSettingsSection(title = "Providers & Backup") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PetalGroupNavigationRow(
                        title = "TMDB / OMDb / Gemini Keys",
                        subtitle = if (settings.tmdbApiKey.isNotBlank() || settings.omdbApiKey.isNotBlank()) "Configured" else "Tap to configure",
                        icon = Icons.Rounded.Key,
                        variant = PetalBadgeVariant.SECONDARY,
                        position = PetalGroupPosition.TOP,
                        onClick = { showApiKeysSheet = true }
                    )
                    PetalGroupNavigationRow(
                        title = "Export JSON Backup",
                        subtitle = "Copy full Ehsaan Play library to clipboard",
                        icon = Icons.Rounded.Backup,
                        variant = PetalBadgeVariant.TERTIARY,
                        position = PetalGroupPosition.MIDDLE,
                        onClick = {
                            scope.launch {
                                val json = onExportBackup()
                                clipboard.setText(AnnotatedString(json))
                                onShowMessage("Backup JSON copied to clipboard")
                            }
                        }
                    )
                    PetalGroupNavigationRow(
                        title = "Restore JSON Backup",
                        subtitle = "Import Ehsaan Play backup JSON",
                        icon = Icons.Rounded.Restore,
                        variant = PetalBadgeVariant.SURFACE_TONAL,
                        position = PetalGroupPosition.BOTTOM,
                        onClick = { showImportSheet = true }
                    )
                }
            }
        }
    }

    if (showColorPicker) {
        SpectraColorPickerDialog(
            initialHex = settings.customPrimaryHex.ifBlank { "#EA580C" },
            onDismiss = { showColorPicker = false },
            onColorSelected = { hex ->
                onUpdateSettings { it.copy(customPrimaryHex = hex, dynamicColor = false) }
            }
        )
    }

    if (showApiKeysSheet) {
        var tmdb by remember(settings.tmdbApiKey) { mutableStateOf(settings.tmdbApiKey) }
        var omdb by remember(settings.omdbApiKey) { mutableStateOf(settings.omdbApiKey) }
        var gemini by remember(settings.geminiApiKey) { mutableStateOf(settings.geminiApiKey) }
        PetalBottomSheet(
            onDismissRequest = { showApiKeysSheet = false },
            title = "API Providers"
        ) {
            OutlinedTextField(value = tmdb, onValueChange = { tmdb = it }, label = { Text("TMDB API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = omdb, onValueChange = { omdb = it }, label = { Text("OMDb API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = gemini, onValueChange = { gemini = it }, label = { Text("Gemini API Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(16.dp))
            PetalButton(
                onClick = {
                    onUpdateSettings {
                        it.copy(tmdbApiKey = tmdb.trim(), omdbApiKey = omdb.trim(), geminiApiKey = gemini.trim())
                    }
                    showApiKeysSheet = false
                    onShowMessage("API keys saved")
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save Keys")
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showImportSheet) {
        var rawJson by remember { mutableStateOf("") }
        PetalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            title = "Restore Backup JSON"
        ) {
            OutlinedTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                label = { Text("Paste Ehsaan Play Backup JSON") },
                minLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(14.dp))
            PetalButton(
                onClick = {
                    onImportBackup(rawJson) { ok, msg ->
                        onShowMessage(msg)
                        if (ok) showImportSheet = false
                    }
                },
                enabled = rawJson.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restore Library")
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
