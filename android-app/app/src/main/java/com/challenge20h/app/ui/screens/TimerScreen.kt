package com.challenge20h.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.challenge20h.app.data.local.ChallengeStatus
import com.challenge20h.app.service.TimerForegroundService
import com.challenge20h.app.ui.theme.AmberGold
import com.challenge20h.app.ui.theme.ElectricCyan
import com.challenge20h.app.ui.theme.EmeraldDone
import com.challenge20h.app.ui.theme.SurfaceCard
import com.challenge20h.app.ui.theme.SurfaceElevated
import com.challenge20h.app.ui.theme.TextSecondary
import com.challenge20h.app.ui.viewmodel.ChallengeUiState

@Composable
fun TimerScreen(
    state: ChallengeUiState,
    onStartPause: (String) -> Unit,
    onReset: () -> Unit,
    onToggleMode: () -> Unit,
    onCreateChallenge: (String, String) -> Unit
) {
    val active = state.activeChallenge
    var showCreateDialog by remember { mutableStateOf(false) }
    var showPauseNoteDialog by remember { mutableStateOf(false) }
    var sessionNote by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CloudOff,
                        contentDescription = "Offline ready",
                        tint = EmeraldDone,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "OFFLINE-FIRST 20H CHALLENGE",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldDone,
                        letterSpacing = 1.2.sp
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = active?.title ?: "20-Hour Challenge",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.background(SurfaceElevated, CircleShape)
            ) {
                Icon(Icons.Default.Add, contentDescription = "New 20h Challenge", tint = ElectricCyan)
            }
        }

        Spacer(Modifier.height(24.dp))

        if (active != null) {
            val elapsedMs = active.currentElapsedMs(state.nowMs)
            val remainingMs = active.remainingMs(state.nowMs)
            val progress = active.progressFraction(state.nowMs)
            val isRunning = active.status == ChallengeStatus.RUNNING
            val isCompleted = active.status == ChallengeStatus.COMPLETED

            // Mode toggle chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !state.showRemainingMode,
                    onClick = { if (state.showRemainingMode) onToggleMode() },
                    label = { Text("Elapsed") }
                )
                FilterChip(
                    selected = state.showRemainingMode,
                    onClick = { if (!state.showRemainingMode) onToggleMode() },
                    label = { Text("Remaining") }
                )
            }

            Spacer(Modifier.height(20.dp))

            // Circular 20-Hour Progress Ring
            Box(
                modifier = Modifier.size(270.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 18.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = SurfaceElevated,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )

                    val sweep = (progress * 360f).coerceIn(0f, 360f)
                    drawArc(
                        brush = Brush.sweepGradient(
                            colors = if (isCompleted) listOf(EmeraldDone, ElectricCyan, EmeraldDone)
                            else listOf(ElectricCyan, AmberGold, ElectricCyan)
                        ),
                        startAngle = -90f,
                        sweepAngle = sweep,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (state.showRemainingMode) "TIME LEFT" else "ELAPSED",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        letterSpacing = 1.5.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = TimerForegroundService.formatHms(
                            if (state.showRemainingMode) remainingMs else elapsedMs
                        ),
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isCompleted) EmeraldDone else MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = String.format("%.1f%% of 20:00:00", progress * 100f),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricCyan
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Primary Controls
            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.height(54.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset")
                    Spacer(Modifier.width(6.dp))
                    Text("Reset")
                }

                Button(
                    onClick = {
                        if (isRunning) {
                            showPauseNoteDialog = true
                        } else {
                            onStartPause("")
                        }
                    },
                    enabled = !isCompleted,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) AmberGold else ElectricCyan
                    ),
                    modifier = Modifier
                        .height(54.dp)
                        .width(170.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when {
                            isCompleted -> "Completed"
                            isRunning -> "Pause"
                            elapsedMs > 0L -> "Resume"
                            else -> "Start 20H"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Milestones Card
            val elapsedHours = elapsedMs / 3_600_000.0
            val milestones = listOf(1, 5, 10, 15, 20)
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = SurfaceCard),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "20-Hour Milestones",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        milestones.forEach { hour ->
                            val reached = elapsedHours >= hour
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = "${hour}h milestone",
                                    tint = if (reached) EmeraldDone else SurfaceElevated,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "${hour}h",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (reached) EmeraldDone else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPauseNoteDialog) {
        AlertDialog(
            onDismissRequest = { showPauseNoteDialog = false },
            title = { Text("Pause & Log Offline Session") },
            text = {
                OutlinedTextField(
                    value = sessionNote,
                    onValueChange = { sessionNote = it },
                    label = { Text("Optional session note") },
                    singleLine = false,
                    maxLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    onStartPause(sessionNote)
                    sessionNote = ""
                    showPauseNoteDialog = false
                }) { Text("Save & Pause") }
            },
            dismissButton = {
                TextButton(onClick = { showPauseNoteDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showCreateDialog) {
        var newTitle by remember { mutableStateOf("") }
        var newCategory by remember { mutableStateOf("Skill Mastery") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New 20-Hour Challenge") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = newTitle,
                        onValueChange = { newTitle = it },
                        label = { Text("Challenge name (e.g., Learn Guitar)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newCategory,
                        onValueChange = { newCategory = it },
                        label = { Text("Category") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onCreateChallenge(newTitle, newCategory)
                    showCreateDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
