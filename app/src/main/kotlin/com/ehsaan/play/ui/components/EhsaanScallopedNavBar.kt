package com.ehsaan.play.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ehsaan.play.ui.m3e.PetalSpring
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.utils.Sfx
import com.ehsaan.play.utils.SpectraSounds
import kotlin.math.roundToInt

enum class NavTab(val id: String, val label: String) {
    HOME("home", "Home"),
    WATCHLIST("watchlist", "Watchlist"),
    LISTS("lists", "Lists"),
    SETTINGS("settings", "Settings")
}

data class GenreMixBarAction(
    val genreCount: Int,
    val selectedCount: Int,
    val onClear: () -> Unit,
    val onGenerate: () -> Unit
)

/**
 * Exact 1:1 Compose implementation of Ehsaan Play's 4-pod Scalloped Metaball Dock (`248x64`)
 * with sliding `48.dp` spring active circle, scroll auto-hide, long-press Magix & Swap triggers,
 * and Liquid Morph Mix Mode pill transition.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EhsaanScallopedNavBar(
    activeTab: NavTab,
    visible: Boolean,
    swapSearchAndLists: Boolean,
    genreMixAction: GenreMixBarAction?,
    onSelectTab: (NavTab) -> Unit,
    onOpenSearch: () -> Unit,
    onLongPressHomeMagix: () -> Unit,
    onLongPressSwapNav: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isMixing = genreMixAction != null && genreMixAction.genreCount > 0
    val effectiveVisible = visible || isMixing

    val scheme = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current

    val dockWidth by animateDpAsState(
        targetValue = if (isMixing) 372.dp else 248.dp,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "dockWidth"
    )

    val activeIndex = when {
        activeTab == NavTab.HOME -> 0
        activeTab == NavTab.WATCHLIST -> 1
        activeTab == NavTab.LISTS && !swapSearchAndLists -> 2
        activeTab == NavTab.SETTINGS -> 3
        else -> 0
    }

    val indicatorOffsetPx by animateFloatAsState(
        targetValue = with(density) { (activeIndex * 62).dp.toPx() },
        animationSpec = PetalSpring.spatial(),
        label = "indicatorX"
    )

    AnimatedVisibility(
        visible = effectiveVisible,
        enter = fadeIn() + slideInVertically { it },
        exit = fadeOut() + slideOutVertically { it },
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = isMixing,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "navDockOrMix"
            ) { mixing ->
                if (mixing && genreMixAction != null) {
                    // State B: Liquid Morph Mix Mode Pill
                    Surface(
                        shape = CircleShape,
                        color = scheme.surfaceContainerHigh,
                        tonalElevation = 6.dp,
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .widthIn(max = 390.dp)
                            .padding(horizontal = 16.dp)
                            .height(64.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            IconButton(onClick = genreMixAction.onClear) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear Mix",
                                    tint = scheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Mix Mode",
                                    style = PetalText.badge,
                                    color = scheme.primary
                                )
                                Text(
                                    text = "${genreMixAction.genreCount} Genres Selected",
                                    style = PetalText.rowSubtitle,
                                    color = scheme.onSurface
                                )
                            }
                            Button(
                                onClick = genreMixAction.onGenerate,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text("Top ${genreMixAction.selectedCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // State A: Exact 248x64 4-Pod Scalloped Metaball Dock
                    Box(
                        modifier = Modifier
                            .width(dockWidth)
                            .height(64.dp)
                    ) {
                        val containerColor = scheme.surfaceContainerHigh
                        val borderColor = scheme.outlineVariant.copy(alpha = 0.65f)

                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val sx = size.width / 248f
                            val sy = size.height / 64f
                            val dockPath = Path().apply {
                                moveTo(31f * sx, 5f * sy)
                                cubicTo(46f * sx, 5f * sy, 52f * sx, 12f * sy, 62f * sx, 12f * sy)
                                cubicTo(72f * sx, 12f * sy, 78f * sx, 5f * sy, 93f * sx, 5f * sy)
                                cubicTo(108f * sx, 5f * sy, 114f * sx, 12f * sy, 124f * sx, 12f * sy)
                                cubicTo(134f * sx, 12f * sy, 140f * sx, 5f * sy, 155f * sx, 5f * sy)
                                cubicTo(170f * sx, 5f * sy, 176f * sx, 12f * sy, 186f * sx, 12f * sy)
                                cubicTo(196f * sx, 12f * sy, 202f * sx, 5f * sy, 217f * sx, 5f * sy)
                                cubicTo(231.91f * sx, 5f * sy, 244f * sx, 17.09f * sy, 244f * sx, 32f * sy)
                                cubicTo(244f * sx, 46.91f * sy, 231.91f * sx, 59f * sy, 217f * sx, 59f * sy)
                                cubicTo(202f * sx, 59f * sy, 196f * sx, 52f * sy, 186f * sx, 52f * sy)
                                cubicTo(176f * sx, 52f * sy, 170f * sx, 59f * sy, 155f * sx, 59f * sy)
                                cubicTo(140f * sx, 59f * sy, 134f * sx, 52f * sy, 124f * sx, 52f * sy)
                                cubicTo(114f * sx, 52f * sy, 108f * sx, 59f * sy, 93f * sx, 59f * sy)
                                cubicTo(78f * sx, 59f * sy, 72f * sx, 52f * sy, 62f * sx, 52f * sy)
                                cubicTo(52f * sx, 52f * sy, 46f * sx, 59f * sy, 31f * sx, 59f * sy)
                                cubicTo(16.09f * sx, 59f * sy, 4f * sx, 46.91f * sy, 4f * sx, 32f * sy)
                                cubicTo(4f * sx, 17.09f * sy, 16.09f * sx, 5f * sy, 31f * sx, 5f * sy)
                                close()
                            }
                            drawPath(dockPath, color = containerColor)
                            drawPath(dockPath, color = borderColor, style = Stroke(width = 1.2.dp.toPx()))
                        }

                        // Sliding 48.dp Active Circle Indicator
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(indicatorOffsetPx.roundToInt(), 0) }
                                .padding(start = 7.dp, top = 8.dp)
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(scheme.primaryContainer)
                        )

                        // 4 Pod Buttons
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PodNavButton(
                                icon = Icons.Rounded.Home,
                                label = "Home",
                                selected = activeTab == NavTab.HOME,
                                onClick = {
                                    SpectraSounds.play(Sfx.NAV)
                                    onSelectTab(NavTab.HOME)
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressHomeMagix()
                                }
                            )
                            PodNavButton(
                                icon = Icons.Rounded.Bookmark,
                                label = "Watchlist",
                                selected = activeTab == NavTab.WATCHLIST,
                                onClick = {
                                    SpectraSounds.play(Sfx.NAV)
                                    onSelectTab(NavTab.WATCHLIST)
                                }
                            )
                            PodNavButton(
                                icon = if (swapSearchAndLists) Icons.Rounded.Search else Icons.Rounded.Layers,
                                label = if (swapSearchAndLists) "Search" else "Lists",
                                selected = !swapSearchAndLists && activeTab == NavTab.LISTS,
                                onClick = {
                                    SpectraSounds.play(Sfx.NAV)
                                    if (swapSearchAndLists) onOpenSearch() else onSelectTab(NavTab.LISTS)
                                },
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressSwapNav()
                                }
                            )
                            PodNavButton(
                                icon = Icons.Rounded.Settings,
                                label = "Settings",
                                selected = activeTab == NavTab.SETTINGS,
                                onClick = {
                                    SpectraSounds.play(Sfx.NAV)
                                    onSelectTab(NavTab.SETTINGS)
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PodNavButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.12f else 1.0f,
        animationSpec = PetalSpring.bouncy(),
        label = "podScale"
    )
    Box(
        modifier = Modifier
            .width(62.dp)
            .height(64.dp)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
                onLongClick = onLongClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
            modifier = Modifier
                .size(24.dp)
                .scale(iconScale)
        )
    }
}
