package com.example.arrowescape.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arrowescape.audio.SoundEffects
import com.example.arrowescape.logic.GameViewModel
import com.example.arrowescape.logic.TapOutcome
import com.example.arrowescape.model.Arrow
import com.example.arrowescape.model.GameUiState
import kotlin.math.min

@Composable
fun GameBoardCanvas(
    state: GameUiState,
    onArrowTap: (Arrow) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "hintPulse")
    val hintPulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
        label = "hintScale"
    )

    val shakeAnim = remember { Animatable(0f) }
    LaunchedEffect(state.blockedArrowId) {
        if (state.blockedArrowId != null) {
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 340
                    -16f at 50
                    16f at 110
                    -12f at 170
                    12f at 230
                    0f at 340
                }
            )
        }
    }

    val flyProgress = remember { mutableStateMapOf<Int, Animatable<Float, *>>() }
    state.escapingArrows.forEach { arrow ->
        val anim = flyProgress.getOrPut(arrow.id) { Animatable(0f) }
        LaunchedEffect(arrow.id) {
            anim.animateTo(1f, animationSpec = tween(400, easing = FastOutSlowInEasing))
            flyProgress.remove(arrow.id)
        }
    }

    var boardMetrics by remember { mutableStateOf(Triple(0f, 0f, 0f)) } // cellSize, startX, startY

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .pointerInput(state.level, state.activeArrows, state.isPaused) {
                detectTapGestures { tapOffset ->
                    val (cellSize, startX, startY) = boardMetrics
                    if (cellSize <= 0f) return@detectTapGestures
                    val col = ((tapOffset.x - startX) / cellSize).toInt()
                    val row = ((tapOffset.y - startY) / cellSize).toInt()
                    val tapped = state.activeArrows.find { it.row == row && it.col == col }
                    if (tapped != null) onArrowTap(tapped)
                }
            }
    ) {
        val padding = 24.dp.toPx()
        val availW = size.width - padding * 2
        val availH = size.height - padding * 2
        val cellSize = min(availW / state.level.cols, availH / state.level.rows)
        val gridW = cellSize * state.level.cols
        val gridH = cellSize * state.level.rows
        val startX = (size.width - gridW) / 2f
        val startY = (size.height - gridH) / 2f
        boardMetrics = Triple(cellSize, startX, startY)

        val tileGap = cellSize * 0.08f
        val tileSize = cellSize - tileGap * 2

        // 1. Draw shape background slots
        state.level.activeCells.forEach { cell ->
            drawRoundRect(
                color = Color(0xFFE2E8F0),
                topLeft = Offset(startX + cell.col * cellSize + tileGap, startY + cell.row * cellSize + tileGap),
                size = Size(tileSize, tileSize),
                cornerRadius = CornerRadius(cellSize * 0.22f)
            )
        }

        // 2. Draw stationary arrows
        state.activeArrows.forEach { arrow ->
            val isBlocked = arrow.id == state.blockedArrowId
            val isHint = arrow.id == state.hintArrowId
            val shakeOffset = if (isBlocked) shakeAnim.value else 0f
            val scale = if (isHint) hintPulse else 1f
            val baseX = startX + arrow.col * cellSize + tileGap + shakeOffset
            val baseY = startY + arrow.row * cellSize + tileGap
            val tileColor = if (isBlocked) Color(0xFFEF4444) else Color(arrow.colorHex)

            drawArrowTile(baseX, baseY, tileSize, scale, tileColor, arrow.direction.angle, isHint)
        }

        // 3. Draw escaping arrows flying off screen
        state.escapingArrows.forEach { arrow ->
            val progress = flyProgress[arrow.id]?.value ?: 0f
            val travelDistance = size.height * 1.2f * progress
            val dx = arrow.direction.dCol * travelDistance
            val dy = arrow.direction.dRow * travelDistance
            val baseX = startX + arrow.col * cellSize + tileGap + dx
            val baseY = startY + arrow.row * cellSize + tileGap + dy

            drawArrowTile(baseX, baseY, tileSize, 1f, Color(arrow.colorHex), arrow.direction.angle, false)
        }
    }
}

private fun DrawScope.drawArrowTile(
    x: Float,
    y: Float,
    sizePx: Float,
    scale: Float,
    color: Color,
    angle: Float,
    highlight: Boolean
) {
    val scaledSize = sizePx * scale
    val offsetAdjust = (scaledSize - sizePx) / 2f
    val topLeft = Offset(x - offsetAdjust, y - offsetAdjust)
    val center = Offset(topLeft.x + scaledSize / 2f, topLeft.y + scaledSize / 2f)

    if (highlight) {
        drawRoundRect(
            color = Color(0xFFFACC15),
            topLeft = Offset(topLeft.x - 6f, topLeft.y - 6f),
            size = Size(scaledSize + 12f, scaledSize + 12f),
            cornerRadius = CornerRadius(scaledSize * 0.25f)
        )
    }

    drawRoundRect(
        color = color,
        topLeft = topLeft,
        size = Size(scaledSize, scaledSize),
        cornerRadius = CornerRadius(scaledSize * 0.22f)
    )

    rotate(degrees = angle, pivot = center) {
        val arrowR = scaledSize * 0.28f
        val path = Path().apply {
            moveTo(center.x, center.y - arrowR)
            lineTo(center.x + arrowR, center.y + arrowR * 0.2f)
            moveTo(center.x, center.y - arrowR)
            lineTo(center.x - arrowR, center.y + arrowR * 0.2f)
            moveTo(center.x, center.y - arrowR)
            lineTo(center.x, center.y + arrowR)
        }
        drawPath(
            path = path,
            color = Color.White,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = scaledSize * 0.11f,
                cap = StrokeCap.Round
            )
        )
    }
}

@Composable
fun ArrowEscapeScreen(
    viewModel: GameViewModel,
    onQuitApp: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val haptics = LocalHapticFeedback.current
    val soundEffects = remember { SoundEffects() }

    DisposableEffect(Unit) {
        onDispose { soundEffects.release() }
    }

    LaunchedEffect(state.isLevelComplete) {
        if (state.isLevelComplete && state.soundEnabled) {
            soundEffects.playWin()
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFFF4F6FB)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top HUD Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "LEVEL ${state.level.levelNumber}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6366F1)
                    )
                    Text(
                        text = state.level.name,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF1E293B)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { viewModel.toggleSound() }) {
                        Icon(
                            imageVector = if (state.soundEnabled) Icons.AutoMirrored.Filled.VolumeUp
                            else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = "Toggle Sound"
                        )
                    }
                    FilledTonalIconButton(onClick = { viewModel.setPaused(true) }) {
                        Icon(Icons.Default.Pause, contentDescription = "Pause or Stop Game")
                    }
                }
            }

            // Main Playable Canvas
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                GameBoardCanvas(
                    state = state,
                    onArrowTap = { arrow ->
                        if (state.soundEnabled) soundEffects.playTap()
                        viewModel.onArrowTapped(arrow) { outcome ->
                            when (outcome) {
                                TapOutcome.ESCAPED -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (state.soundEnabled) soundEffects.playEscape()
                                }
                                TapOutcome.BLOCKED -> {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (state.soundEnabled) soundEffects.playBlocked()
                                }
                                TapOutcome.IGNORED -> Unit
                            }
                        }
                    }
                )
            }

            // Bottom Action Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { viewModel.undo() },
                    enabled = state.undoStack.isNotEmpty(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF475569))
                ) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Undo")
                }

                Button(
                    onClick = { viewModel.requestHint() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                ) {
                    Icon(Icons.Default.Lightbulb, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Hint")
                }

                Button(
                    onClick = { viewModel.restartLevel() },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4F46E5))
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Restart")
                }
            }
        }

        // Pause / Stop / Quit Dialog
        if (state.isPaused) {
            AlertDialog(
                onDismissRequest = { viewModel.setPaused(false) },
                title = { Text("Game Paused", fontWeight = FontWeight.Bold) },
                text = { Text("Choose an option to continue, restart, or stop the game.") },
                confirmButton = {
                    Button(onClick = { viewModel.setPaused(false) }) {
                        Text("Resume")
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { viewModel.restartLevel() }) {
                            Text("Restart")
                        }
                        TextButton(onClick = onQuitApp) {
                            Text("Stop & Quit", color = Color(0xFFEF4444))
                        }
                    }
                }
            )
        }

        // Level Complete Celebration Dialog
        if (state.isLevelComplete) {
            AlertDialog(
                onDismissRequest = {},
                title = {
                    Text(
                        text = "Level ${state.level.levelNumber} Complete!",
                        fontWeight = FontWeight.ExtraBold
                    )
                },
                text = {
                    Text("All arrows escaped cleanly. Ready for the next challenge?")
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.nextLevel() },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
                    ) {
                        Text("Next Level")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onQuitApp) {
                        Text("Quit Game")
                    }
                }
            )
        }
    }
}
