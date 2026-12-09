package com.ehsaan.play.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.ehsaan.play.data.model.UserSettings
import com.ehsaan.play.ui.m3e.AppFont
import com.ehsaan.play.ui.m3e.GSFlexPreset
import com.ehsaan.play.ui.m3e.PetalBadgeVariant
import com.ehsaan.play.ui.m3e.PetalBlurMethod
import com.ehsaan.play.ui.m3e.PetalBlurPrefs
import com.ehsaan.play.ui.m3e.PetalBottomSheet
import com.ehsaan.play.ui.m3e.PetalButton
import com.ehsaan.play.ui.m3e.PetalFilterChip
import com.ehsaan.play.ui.m3e.PetalGroupNavigationRow
import com.ehsaan.play.ui.m3e.PetalGroupPosition
import com.ehsaan.play.ui.m3e.PetalHeroCard
import com.ehsaan.play.ui.m3e.PetalSettingsSection
import com.ehsaan.play.ui.m3e.PetalSettingsToggleRow
import com.ehsaan.play.ui.m3e.PetalSliderRow
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTonalButton
import com.ehsaan.play.ui.m3e.SpectraColorPickerDialog
import com.ehsaan.play.ui.m3e.spectraNavBarContentPadding
import com.ehsaan.play.ui.theme.EhsaanBaseTheme
import com.ehsaan.play.ui.theme.EhsaanColorScheme
import com.ehsaan.play.util.PosterPaletteStyle
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settings: UserSettings,
    topPadding: PaddingValues,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onExportBackup: suspend () -> String,
    onExportTransferCode: suspend () -> String,
    onImportBackup: (String, (Boolean, String) -> Unit) -> Unit,
    onSyncSupabase: ((Boolean, String) -> Unit) -> Unit,
    onPullSupabase: ((Boolean, String) -> Unit) -> Unit,
    onGenerateQr: suspend (String) -> Bitmap?,
    onOpenStartGuide: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showColorPicker by remember { mutableStateOf(false) }
    var showApiKeysSheet by remember { mutableStateOf(false) }
    var showImportSheet by remember { mutableStateOf(false) }
    var showTransferSheet by remember { mutableStateOf(false) }
    var showSupabaseSheet by remember { mutableStateOf(false) }
    var showAboutSheet by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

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
                            title = "Expressive Material Shapes",
                            subtitle = "Toggle organic M3E polygons vs clean rounded corners",
                            checked = settings.expressiveShapesEnabled,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(expressiveShapesEnabled = v) } },
                            icon = Icons.Rounded.Category,
                            position = PetalGroupPosition.MIDDLE
                        )
                        PetalSettingsToggleRow(
                            title = "Poster-Driven Detail Theme",
                            subtitle = "Adapt detail screen colors from movie poster",
                            checked = settings.usePosterThemeOnDetail,
                            onCheckedChange = { v -> onUpdateSettings { it.copy(usePosterThemeOnDetail = v) } },
                            icon = Icons.Rounded.Palette,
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

                    Text("Font Family & Variable Preset", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AppFont.entries.size) { idx ->
                            val f = AppFont.entries[idx]
                            PetalFilterChip(
                                selected = settings.appFontId == f.name,
                                onClick = { onUpdateSettings { it.copy(appFontId = f.name) } },
                                label = { Text(f.label) }
                            )
                        }
                    }
                    if (settings.appFontId == AppFont.SPECTRA.name) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(GSFlexPreset.entries.size) { idx ->
                                val p = GSFlexPreset.entries[idx]
                                PetalFilterChip(
                                    selected = settings.fontPresetId == p.name,
                                    onClick = { onUpdateSettings { it.copy(fontPresetId = p.name) } },
                                    label = { Text(p.label) }
                                )
                            }
                        }
                    }
                    Text("Poster Palette Style", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(PosterPaletteStyle.entries.size) { idx ->
                            val ps = PosterPaletteStyle.entries[idx]
                            PetalFilterChip(
                                selected = settings.posterPaletteStyle == ps.name,
                                onClick = { onUpdateSettings { it.copy(posterPaletteStyle = ps.name) } },
                                label = { Text(ps.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }

                    val blurSp = remember(context) { context.getSharedPreferences("ehsaan_play_prefs", Context.MODE_PRIVATE) }
                    var blurEnabled by remember { mutableStateOf(blurSp.getBoolean(PetalBlurPrefs.KEY_ENABLED, true)) }
                    var blurMethodId by remember { mutableStateOf(blurSp.getString(PetalBlurPrefs.KEY_METHOD, PetalBlurMethod.AUTO.id) ?: PetalBlurMethod.AUTO.id) }
                    Text("Window Blur Engine", style = PetalText.badge, color = MaterialTheme.colorScheme.primary)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            PetalFilterChip(
                                selected = blurEnabled,
                                onClick = {
                                    blurEnabled = !blurEnabled
                                    blurSp.edit().putBoolean(PetalBlurPrefs.KEY_ENABLED, blurEnabled).apply()
                                },
                                label = { Text(if (blurEnabled) "Blur: On" else "Blur: Off") }
                            )
                        }
                        items(PetalBlurMethod.entries.size) { idx ->
                            val m = PetalBlurMethod.entries[idx]
                            PetalFilterChip(
                                selected = blurMethodId == m.id,
                                onClick = {
                                    blurMethodId = m.id
                                    blurSp.edit().putString(PetalBlurPrefs.KEY_METHOD, m.id).apply()
                                },
                                label = { Text(m.label) }
                            )
                        }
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
                        subtitle = "Move Search into the header or bottom bar",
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

        // 3. Providers, Sync, Device Transfer & Backup
        item {
            PetalSettingsSection(title = "Sync, Providers & Backup") {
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
                        title = "Device Transfer (QR & Delta)",
                        subtitle = "Generate QR code or transfer JSON",
                        icon = Icons.Rounded.QrCode2,
                        variant = PetalBadgeVariant.PRIMARY,
                        position = PetalGroupPosition.MIDDLE,
                        onClick = { showTransferSheet = true }
                    )
                    PetalGroupNavigationRow(
                        title = "Supabase Cloud Sync",
                        subtitle = if (settings.supabaseUrl.isNotBlank()) "Connected" else "BYO Supabase project",
                        icon = Icons.Rounded.CloudSync,
                        variant = PetalBadgeVariant.TERTIARY,
                        position = PetalGroupPosition.MIDDLE,
                        onClick = { showSupabaseSheet = true }
                    )
                    PetalGroupNavigationRow(
                        title = "Export JSON Backup",
                        subtitle = "Copy full Ehsaan Play library to clipboard",
                        icon = Icons.Rounded.Backup,
                        variant = PetalBadgeVariant.SURFACE_TONAL,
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

        // 4. Guide & About
        item {
            PetalSettingsSection(title = "Guide & About") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    PetalGroupNavigationRow(
                        title = "Start Guide",
                        subtitle = "Tour EHSAAN PLAY features",
                        icon = Icons.Rounded.HelpOutline,
                        variant = PetalBadgeVariant.PRIMARY,
                        position = PetalGroupPosition.TOP,
                        onClick = onOpenStartGuide
                    )
                    PetalGroupNavigationRow(
                        title = "About & License",
                        subtitle = "v1.0.0 • Spectra M3E • GNU GPL-3.0",
                        icon = Icons.Rounded.Description,
                        variant = PetalBadgeVariant.SURFACE_TONAL,
                        position = PetalGroupPosition.BOTTOM,
                        onClick = { showAboutSheet = true }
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

    if (showTransferSheet) {
        var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
        var transferCode by remember { mutableStateOf("") }
        LaunchedEffect(Unit) {
            val code = onExportTransferCode()
            transferCode = code
            qrBitmap = onGenerateQr(code)
        }
        PetalBottomSheet(
            onDismissRequest = { showTransferSheet = false },
            title = "Device Transfer"
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val bmp = qrBitmap
                if (bmp != null) {
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Transfer QR",
                            modifier = Modifier
                                .padding(12.dp)
                                .size(200.dp)
                        )
                    }
                } else if (transferCode.isNotEmpty()) {
                    Text(
                        "Library is too large for a single QR (${transferCode.length} chars). Use Share or Copy Transfer Code below.",
                        style = PetalText.rowSubtitle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PetalTonalButton(
                        onClick = {
                            scope.launch {
                                val code = transferCode.ifBlank { onExportTransferCode() }
                                clipboard.setText(AnnotatedString(code))
                                onShowMessage("Compressed EP1 transfer code copied")
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Code")
                    }
                    PetalButton(
                        onClick = {
                            scope.launch {
                                val json = onExportBackup()
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_TEXT, json)
                                    putExtra(Intent.EXTRA_SUBJECT, "EHSAAN PLAY Backup")
                                }
                                context.startActivity(Intent.createChooser(share, "Share EHSAAN PLAY Backup"))
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Share JSON")
                    }
                }
                PetalTonalButton(
                    onClick = {
                        showTransferSheet = false
                        showImportSheet = true
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Receive / Import EP1 Code or JSON")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showSupabaseSheet) {
        var url by remember(settings.supabaseUrl) { mutableStateOf(settings.supabaseUrl) }
        var key by remember(settings.supabaseAnonKey) { mutableStateOf(settings.supabaseAnonKey) }
        PetalBottomSheet(
            onDismissRequest = { showSupabaseSheet = false },
            title = "Supabase Cloud Sync"
        ) {
            OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Supabase Project URL") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(value = key, onValueChange = { key = it }, label = { Text("Supabase Anon Key") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PetalTonalButton(
                    onClick = {
                        onUpdateSettings { it.copy(supabaseUrl = url.trim(), supabaseAnonKey = key.trim()) }
                        onPullSupabase { _, msg -> onShowMessage(msg) }
                        showSupabaseSheet = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Pull Cloud")
                }
                PetalButton(
                    onClick = {
                        onUpdateSettings { it.copy(supabaseUrl = url.trim(), supabaseAnonKey = key.trim()) }
                        onSyncSupabase { _, msg -> onShowMessage(msg) }
                        showSupabaseSheet = false
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Push Cloud")
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showImportSheet) {
        var rawJson by remember { mutableStateOf("") }
        PetalBottomSheet(
            onDismissRequest = { showImportSheet = false },
            title = "Restore Backup or EP1 Code"
        ) {
            OutlinedTextField(
                value = rawJson,
                onValueChange = { rawJson = it },
                label = { Text("Paste JSON or EP1:... transfer code") },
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

    if (showAboutSheet) {
        PetalBottomSheet(
            onDismissRequest = { showAboutSheet = false },
            title = "EHSAAN PLAY"
        ) {
            PetalHeroCard {
                Text("Personal Cinema Journal v1.0.0", style = PetalText.rowTitle)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Built with Spectra M3E Design System, Petal Predictive Back, Quantum Launch, and Material 3 Expressive components. Licensed under GNU GPL-3.0.",
                    style = PetalText.rowSubtitle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
