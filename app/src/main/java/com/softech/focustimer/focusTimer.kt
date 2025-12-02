package com.example.focustimer

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.min

enum class TimerMode {
    FOCUS, SHORT_BREAK, LONG_BREAK
}

@Composable
fun TimerScreen(modifier: Modifier) {
    var currentMode by remember { mutableStateOf(TimerMode.FOCUS) }
    var totalSeconds by remember { mutableStateOf(25 * 60) }
    var remainingSeconds by remember { mutableStateOf(totalSeconds) }
    var isRunning by remember { mutableStateOf(false) }
    var lastTickTime by remember { mutableStateOf(System.currentTimeMillis()) }
    var completedSessions by remember { mutableStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    // Settings
    var focusMinutes by remember { mutableStateOf(25) }
    var shortBreakMinutes by remember { mutableStateOf(5) }
    var longBreakMinutes by remember { mutableStateOf(15) }

    // Smooth animated progress
    val progress = remember { derivedStateOf { remainingSeconds.toFloat() / totalSeconds.toFloat() } }
    val animatedProgress by animateFloatAsState(
        targetValue = progress.value,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "progress"
    )

    // Animated gradient shift
    val infinite = rememberInfiniteTransition(label = "gradient")
    val offsetAnim by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "offset"
    )

    // Pulse animation when running
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.02f,
        animationSpec = infiniteRepeatable(
            tween(2000, easing = FastOutSlowInEasing),
            RepeatMode.Reverse
        ),
        label = "pulse"
    )

    // Get colors based on mode
    val modeColors = when (currentMode) {
        TimerMode.FOCUS -> listOf(Color(0xFF667eea), Color(0xFF764ba2))
        TimerMode.SHORT_BREAK -> listOf(Color(0xFF11998e), Color(0xFF38ef7d))
        TimerMode.LONG_BREAK -> listOf(Color(0xFFf093fb), Color(0xFFf5576c))
    }

    // Ticking coroutine
    LaunchedEffect(isRunning, totalSeconds) {
        lastTickTime = System.currentTimeMillis()
        while (isRunning && isActive && remainingSeconds > 0) {
            val now = System.currentTimeMillis()
            val elapsed = (now - lastTickTime).toInt()
            if (elapsed >= 1000) {
                val steps = elapsed / 1000
                remainingSeconds = (remainingSeconds - steps).coerceAtLeast(0)
                lastTickTime = now
            }
            delay(200)
        }
        if (remainingSeconds == 0) {
            isRunning = false
            if (currentMode == TimerMode.FOCUS) {
                completedSessions++
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF0F2027), Color(0xFF203A43), Color(0xFF2C5364)),
                    start = Offset.Zero,
                    end = Offset(1000f * offsetAnim, 1000f * (1 - offsetAnim))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Floating orbs background
        FloatingOrbs(offsetAnim)

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            // Header with settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Focus Timer",
                        fontSize = 24.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Stay productive, stay focused",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
                IconButton(onClick = { showSettings = true }) {
                    Icon(
                        Icons.Default.Settings,
                        contentDescription = "Settings",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Mode selector chips
            ModeSelector(
                currentMode = currentMode,
                onModeChange = { mode ->
                    currentMode = mode
                    isRunning = false
                    totalSeconds = when (mode) {
                        TimerMode.FOCUS -> focusMinutes * 60
                        TimerMode.SHORT_BREAK -> shortBreakMinutes * 60
                        TimerMode.LONG_BREAK -> longBreakMinutes * 60
                    }
                    remainingSeconds = totalSeconds
                }
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Main circular timer
            Box(modifier = Modifier.scale(if (isRunning) pulseScale else 1f)) {
                CircularTimer(
                    progress = animatedProgress,
                    remainingSeconds = remainingSeconds,
                    totalSeconds = totalSeconds,
                    size = 280.dp,
                    colors = modeColors,
                    isRunning = isRunning,
                    onTap = {
                        if (remainingSeconds == 0) {
                            remainingSeconds = totalSeconds
                        }
                        isRunning = !isRunning
                    },
                    onLongPress = {
                        isRunning = false
                        remainingSeconds = totalSeconds
                    }
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Control buttons
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Reset button
                GlassButton(
                    onClick = {
                        isRunning = false
                        remainingSeconds = totalSeconds
                    },
                    icon = Icons.Default.Refresh
                )

                // Play/Pause button (larger)
                FloatingActionButton(
                    onClick = {
                        if (remainingSeconds == 0) remainingSeconds = totalSeconds
                        isRunning = !isRunning
                    },
                    containerColor = Color.White.copy(alpha = 0.2f),
                    modifier = Modifier.size(64.dp)
                ) {
                    Icon(
                        if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (isRunning) "Pause" else "Start",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp)
                    )
                }

                // Skip button
                GlassButton(
                    onClick = {
                        isRunning = false
                        remainingSeconds = 0
                    },
                    icon = Icons.Default.SkipNext
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Stats card
            StatsCard(completedSessions = completedSessions)

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Tap timer to start/pause • Long-press to reset",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }

        // Settings dialog
        if (showSettings) {
            SettingsDialog(
                focusMinutes = focusMinutes,
                shortBreakMinutes = shortBreakMinutes,
                longBreakMinutes = longBreakMinutes,
                onFocusChange = { focusMinutes = it },
                onShortBreakChange = { shortBreakMinutes = it },
                onLongBreakChange = { longBreakMinutes = it },
                onDismiss = { showSettings = false },
                onReset = { completedSessions = 0 }
            )
        }
    }
}

@Composable
fun FloatingOrbs(offset: Float) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val orb1 = Offset(size.width * 0.2f * offset, size.height * 0.3f)
        val orb2 = Offset(size.width * 0.8f * (1 - offset), size.height * 0.7f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF667eea).copy(alpha = 0.1f), Color.Transparent)
            ),
            radius = 200f,
            center = orb1
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF764ba2).copy(alpha = 0.1f), Color.Transparent)
            ),
            radius = 250f,
            center = orb2
        )
    }
}

@Composable
fun ModeSelector(currentMode: TimerMode, onModeChange: (TimerMode) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        TimerMode.values().forEach { mode ->
            val isSelected = currentMode == mode
            val label = when (mode) {
                TimerMode.FOCUS -> "Focus"
                TimerMode.SHORT_BREAK -> "Short Break"
                TimerMode.LONG_BREAK -> "Long Break"
            }

            FilterChip(
                selected = isSelected,
                onClick = { onModeChange(mode) },
                label = { Text(label, fontSize = 13.sp) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Color.White.copy(alpha = 0.1f),
                    selectedContainerColor = Color.White.copy(alpha = 0.3f),
                    labelColor = Color.White.copy(alpha = 0.7f),
                    selectedLabelColor = Color.White
                ),
                border = null
            )
        }
    }
}

@Composable
fun GlassButton(onClick: () -> Unit, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
    }
}

@Composable
fun StatsCard(completedSessions: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(80.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White.copy(alpha = 0.1f)
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem("🔥", "Sessions", completedSessions.toString())
            Divider(
                modifier = Modifier
                    .height(40.dp)
                    .width(1.dp),
                color = Color.White.copy(alpha = 0.2f)
            )
            StatItem("⏱️", "Today", completedSessions.toString())
            Divider(
                modifier = Modifier
                    .height(40.dp)
                    .width(1.dp),
                color = Color.White.copy(alpha = 0.2f)
            )
            StatItem("🎯", "Streak", "${completedSessions / 4}")
        }
    }
}

@Composable
fun StatItem(emoji: String, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = emoji, fontSize = 20.sp)
        Text(text = value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Text(text = label, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
    }
}

@Composable
fun CircularTimer(
    progress: Float,
    remainingSeconds: Int,
    totalSeconds: Int,
    size: Dp,
    colors: List<Color>,
    isRunning: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit
) {
    val stroke = with(LocalDensity.current) { 20.dp.toPx() }
    Box(
        modifier = Modifier
            .size(size)
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onTap() }, onLongPress = { onLongPress() })
            },
        contentAlignment = Alignment.Center
    ) {
        // Glow effect
        if (isRunning) {
            Box(
                modifier = Modifier
                    .size(size + 20.dp)
                    .blur(30.dp)
                    .background(
                        brush = Brush.radialGradient(colors),
                        shape = CircleShape
                    )
            )
        }

        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = this.size.minDimension
                val h = this.size.minDimension
                val diameter = min(w, h)
                val radius = diameter / 2f
                val arcRect = androidx.compose.ui.geometry.Rect(
                    center.x - radius + stroke / 2f,
                    center.y - radius + stroke / 2f,
                    center.x + radius - stroke / 2f,
                    center.y + radius - stroke / 2f
                )

                // Track
                drawArc(
                    color = Color.White.copy(alpha = 0.1f),
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(arcRect.left, arcRect.top),
                    size = Size(arcRect.width, arcRect.height),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Progress arc with gradient
                val sweep = 360f * progress.coerceIn(0f, 1f)
                drawArc(
                    brush = Brush.sweepGradient(colors + colors[0]),
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = Offset(arcRect.left, arcRect.top),
                    size = Size(arcRect.width, arcRect.height),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // Progress knob
                val angleRad = Math.toRadians((sweep - 90.0)).toFloat()
                val knobRadius = stroke * 0.8f
                val cx = center.x + (radius - stroke / 2f) * kotlin.math.cos(angleRad)
                val cy = center.y + (radius - stroke / 2f) * kotlin.math.sin(angleRad)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color.White.copy(alpha = 0.8f))
                    ),
                    radius = knobRadius,
                    center = Offset(cx, cy)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = formatDuration(remainingSeconds),
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (isRunning) "In Progress" else "Paused",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun SettingsDialog(
    focusMinutes: Int,
    shortBreakMinutes: Int,
    longBreakMinutes: Int,
    onFocusChange: (Int) -> Unit,
    onShortBreakChange: (Int) -> Unit,
    onLongBreakChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onReset: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Timer Settings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                TimeSlider("Focus Duration", focusMinutes, 1, 60, onFocusChange)
                TimeSlider("Short Break", shortBreakMinutes, 1, 15, onShortBreakChange)
                TimeSlider("Long Break", longBreakMinutes, 5, 30, onLongBreakChange)

                Divider()

                TextButton(
                    onClick = {
                        onReset()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Reset All Statistics")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun TimeSlider(label: String, value: Int, min: Int, max: Int, onValueChange: (Int) -> Unit) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 14.sp)
            Text("$value min", fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = max - min - 1
        )
    }
}

fun formatDuration(totalSeconds: Int): String {
    val s = totalSeconds % 60
    val m = (totalSeconds / 60) % 60
    val h = totalSeconds / 3600
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}