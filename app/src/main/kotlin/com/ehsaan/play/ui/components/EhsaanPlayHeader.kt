package com.ehsaan.play.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.toPath
import com.ehsaan.play.ui.m3e.HeaderActionIcon
import com.ehsaan.play.ui.m3e.PetalHeaderState
import com.ehsaan.play.ui.m3e.PetalMaterialShapes
import com.ehsaan.play.ui.m3e.PetalShapeState
import com.ehsaan.play.ui.m3e.PetalText
import com.ehsaan.play.ui.m3e.PetalTooltipBox
import com.ehsaan.play.ui.m3e.SmoothRoundedShape

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EhsaanPlayHeader(
    visible: Boolean,
    swapSearchAndLists: Boolean,
    onLogoClick: () -> Unit,
    onLogoLongPress: () -> Unit,
    onRandomPick: () -> Unit,
    onOpenImdb: () -> Unit,
    onCornerAction: () -> Unit,
    onCornerLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    containerAlpha: Float = 0.96f
) {
    val scheme = MaterialTheme.colorScheme
    val expressive = PetalHeaderState.enabled
    val shapesEnabled = PetalShapeState.enabled
    val haptics = LocalHapticFeedback.current

    val shape = SmoothRoundedShape(bottomStart = if (expressive) 32.dp else 24.dp, bottomEnd = if (expressive) 32.dp else 24.dp)
    val bgColor = lerp(scheme.surfaceContainer, scheme.primaryContainer, if (expressive) 0.28f else 0.14f)
        .copy(alpha = containerAlpha)

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        Surface(
            color = bgColor,
            shape = shape,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .drawBehind {
                        if (expressive && shapesEnabled) {
                            val composePath = PetalMaterialShapes.Sunny.polygon.toPath().asComposePath()
                            val m = Matrix()
                            val s = size.height * 1.1f
                            m.scale(s, s)
                            composePath.transform(m)
                            m.reset()
                            m.translate(size.width - s * 0.45f, -s * 0.35f)
                            composePath.transform(m)
                            drawPath(composePath, scheme.primary.copy(alpha = 0.08f))
                        }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Brand Wordmark: "EHSAAN" + custom bubble-stroke "PLAY" SVG path
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .combinedClickable(
                            onClick = onLogoClick,
                            onLongClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onLogoLongPress()
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EHSAAN",
                        style = PetalText.pageTitle.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp
                        ),
                        color = scheme.onSurface
                    )
                    Spacer(Modifier.width(5.dp))
                    EhsaanPlayBubbleWordmark(
                        accentColor = scheme.primary,
                        modifier = Modifier
                            .width(64.dp)
                            .height(21.dp)
                    )
                }

                // Right Actions: Random Pick, IMDb, Search/Lists
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PetalTooltipBox(tooltipText = "Random Pick") {
                        HeaderActionIcon(
                            icon = Icons.Rounded.AutoAwesome,
                            contentDescription = "Random Pick",
                            emphasized = true,
                            onClick = onRandomPick
                        )
                    }

                    PetalTooltipBox(tooltipText = "Quick IMDb Lookup") {
                        Surface(
                            onClick = onOpenImdb,
                            shape = CircleShape,
                            color = Color(0xFFF5C518),
                            contentColor = Color(0xFF121212),
                            modifier = Modifier.height(38.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 11.dp)
                            ) {
                                Text(
                                    text = "IMDb",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.3.sp
                                )
                            }
                        }
                    }

                    val cornerIcon = if (swapSearchAndLists) Icons.Rounded.Layers else Icons.Rounded.Search
                    val cornerDesc = if (swapSearchAndLists) "Lists" else "Search"
                    Surface(
                        shape = CircleShape,
                        color = scheme.primaryContainer,
                        contentColor = scheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .combinedClickable(
                                onClick = onCornerAction,
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onCornerLongPress()
                                }
                            )
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = cornerIcon,
                                contentDescription = cornerDesc,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Exact Compose Canvas translation of the `P L A Y` bubble-stroke SVG (`viewBox="0 0 188 60"`)
 * with 3 splash rays from `ehsaan-play-v2.4.8/src/components/layout/Header.tsx`.
 */
@Composable
fun EhsaanPlayBubbleWordmark(
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 188f
        val sy = size.height / 60f
        val strokeMain = Stroke(width = 12.5f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val strokeRay = Stroke(width = 4.6f * sx, cap = StrokeCap.Round)

        // P
        val pPath = Path().apply {
            moveTo(20f * sx, 46f * sy)
            lineTo(20f * sx, 16f * sy)
            lineTo(31f * sx, 16f * sy)
            cubicTo(42f * sx, 16f * sy, 42f * sx, 33f * sy, 31f * sx, 33f * sy)
            lineTo(20f * sx, 33f * sy)
        }
        drawPath(pPath, accentColor, style = strokeMain)

        // L
        val lPath = Path().apply {
            moveTo(64f * sx, 16f * sy)
            lineTo(64f * sx, 46f * sy)
            lineTo(80f * sx, 46f * sy)
        }
        drawPath(lPath, accentColor, style = strokeMain)

        // A
        val aPath = Path().apply {
            moveTo(100f * sx, 46f * sy)
            lineTo(111f * sx, 16f * sy)
            lineTo(122f * sx, 46f * sy)
            moveTo(104f * sx, 37f * sy)
            lineTo(118f * sx, 37f * sy)
        }
        drawPath(aPath, accentColor, style = strokeMain)

        // Y
        val yPath = Path().apply {
            moveTo(142f * sx, 16f * sy)
            lineTo(153f * sx, 32f * sy)
            lineTo(164f * sx, 16f * sy)
            moveTo(153f * sx, 32f * sy)
            lineTo(153f * sx, 46f * sy)
        }
        drawPath(yPath, accentColor, style = strokeMain)

        // 3 Splash Rays
        val rayPath = Path().apply {
            moveTo(171f * sx, 11f * sy); lineTo(176f * sx, 5f * sy)
            moveTo(177f * sx, 17f * sy); lineTo(185f * sx, 14f * sy)
            moveTo(177f * sx, 25f * sy); lineTo(184f * sx, 28f * sy)
        }
        drawPath(rayPath, accentColor, style = strokeRay)
    }
}
