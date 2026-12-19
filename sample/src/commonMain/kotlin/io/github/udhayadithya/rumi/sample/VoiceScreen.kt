package io.github.udhayadithya.rumi.sample

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.udhayadithya.rumi.core.VoicePhase
import io.github.udhayadithya.rumi.core.VoiceSessionStatus
import io.github.udhayadithya.rumi.core.clampAudioLevel
import io.github.udhayadithya.rumi.material3.AudioWaveform
import io.github.udhayadithya.rumi.material3.VoiceOrb
import io.github.udhayadithya.rumi.material3.VoiceSessionBar
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private val ScreenPadding = 16.dp
private val SectionSpacing = 16.dp
private val CompactSpacing = 8.dp
private val OrbSize = 168.dp

@Composable
internal fun VoiceScreen(modifier: Modifier = Modifier) {
    var phase by remember { mutableStateOf(VoicePhase.Idle) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var transcript by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val countsTime =
        phase == VoicePhase.Listening ||
            phase == VoicePhase.Thinking ||
            phase == VoicePhase.Speaking ||
            phase == VoicePhase.Connecting
    LaunchedEffect(phase) {
        if (countsTime) {
            while (true) {
                delay(1_000)
                elapsedSeconds += 1
            }
        }
    }

    val status =
        VoiceSessionStatus(
            phase = phase,
            elapsedSeconds = elapsedSeconds,
            inputLevel = inputLevelFor(phase),
            outputLevel = outputLevelFor(phase),
            title = "Rumi voice",
            transcript = transcript,
            errorMessage = errorMessage,
        )

    fun moveTo(next: VoicePhase) {
        phase = next
        errorMessage = null
        transcript =
            when (next) {
                VoicePhase.Listening -> "Listening for your question..."
                VoicePhase.Thinking -> "Thinking through the request..."
                VoicePhase.Speaking -> "Sharing the short answer now."
                VoicePhase.Muted -> "Microphone muted. Tap Unmute to continue."
                VoicePhase.Error -> null
                VoicePhase.Ended -> "Session ended. Transcript saved to the thread."
                VoicePhase.Idle, VoicePhase.Connecting -> null
            }
        if (next == VoicePhase.Error) {
            errorMessage = "The audio connection dropped. Retry to reconnect."
        }
        if (next == VoicePhase.Idle || next == VoicePhase.Connecting) {
            elapsedSeconds = 0
        }
    }

    val cycleOrb: () -> Unit = {
        when (phase) {
            VoicePhase.Idle, VoicePhase.Ended, VoicePhase.Error -> {
                elapsedSeconds = 0
                moveTo(VoicePhase.Listening)
            }
            VoicePhase.Listening -> moveTo(VoicePhase.Thinking)
            VoicePhase.Thinking -> moveTo(VoicePhase.Speaking)
            VoicePhase.Speaking, VoicePhase.Muted, VoicePhase.Connecting -> moveTo(VoicePhase.Listening)
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(ScreenPadding),
        verticalArrangement = Arrangement.spacedBy(SectionSpacing),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = "Voice", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Session controls, a live orb, and waveform surfaces that stay clear on small screens.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item {
            VoiceHero(
                status = status,
                onOrbClick = cycleOrb,
            )
        }
        item {
            VoiceSessionBar(
                status = status,
                title = "Rumi voice",
                onStart = {
                    elapsedSeconds = 0
                    moveTo(VoicePhase.Listening)
                },
                onToggleMute = {
                    if (phase == VoicePhase.Muted) {
                        moveTo(VoicePhase.Listening)
                    } else if (status.isActive) {
                        moveTo(VoicePhase.Muted)
                    }
                },
                onEnd = { moveTo(VoicePhase.Ended) },
                onRetry = {
                    elapsedSeconds = 0
                    moveTo(VoicePhase.Listening)
                },
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(CompactSpacing)) {
                Text(text = "Jump to a state", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Tap the orb to move through listening, thinking, and speaking.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(CompactSpacing),
                ) {
                    VoicePhase.entries.forEach { target ->
                        if (target != VoicePhase.Connecting) {
                            OutlinedButton(
                                onClick = {
                                    if (target == VoicePhase.Listening) elapsedSeconds = 0
                                    moveTo(target)
                                },
                                enabled = phase != target,
                            ) {
                                Text(target.name)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceHero(
    status: VoiceSessionStatus,
    onOrbClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            VoiceOrb(
                phase = status.phase,
                size = OrbSize,
                inputLevel = status.inputLevel,
                outputLevel = status.outputLevel,
                onClick = onOrbClick,
            )
            Text(text = status.phaseLabel, style = MaterialTheme.typography.titleLarge)
            if (status.isActive || status.phase == VoicePhase.Ended) {
                Text(
                    text = status.elapsedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            status.errorMessage?.let { message ->
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center,
                )
            }
            status.transcript?.let { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
            AudioWaveform(
                levels = waveformForPhase(status.phase),
                modifier = Modifier.fillMaxWidth(),
                active = status.phase == VoicePhase.Listening || status.phase == VoicePhase.Speaking,
                barCount = 30,
            )
        }
    }
}

private fun inputLevelFor(phase: VoicePhase): Float =
    clampAudioLevel(
        when (phase) {
            VoicePhase.Listening -> 0.82f
            VoicePhase.Thinking -> 0.28f
            VoicePhase.Speaking -> 0.12f
            VoicePhase.Muted -> 0.02f
            else -> 0f
        },
    )

private fun outputLevelFor(phase: VoicePhase): Float =
    clampAudioLevel(
        when (phase) {
            VoicePhase.Speaking -> 0.9f
            VoicePhase.Thinking -> 0.32f
            VoicePhase.Listening -> 0.18f
            else -> 0f
        },
    )

private fun waveformForPhase(phase: VoicePhase): List<Float> {
    val energy =
        when (phase) {
            VoicePhase.Listening -> 0.9f
            VoicePhase.Thinking -> 0.42f
            VoicePhase.Speaking -> 0.95f
            VoicePhase.Muted -> 0.12f
            else -> 0.08f
        }
    val center =
        when (phase) {
            VoicePhase.Listening -> 0.42f
            VoicePhase.Speaking -> 0.96f
            else -> 1.35f
        }
    return List(30) { index ->
        val wave = abs(sin(index * center * PI / 7.0)).toFloat()
        val envelope = 0.35f + 0.65f * wave
        clampAudioLevel(energy * envelope)
    }
}
