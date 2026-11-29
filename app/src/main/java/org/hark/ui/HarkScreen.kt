package org.hark.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.hark.appContainer
import org.hark.audio.ActivityEvent
import org.hark.audio.displayName
import org.hark.domain.QuietHours
import org.hark.domain.SenderFilter
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import android.app.TimePickerDialog
import android.text.format.DateFormat
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.ui.platform.LocalLocale

private val Colors = darkColorScheme(
    primary = Color(0xFF7FD8F0),
    background = Color(0xFF0B1016),
    surface = Color(0xFF121A23),
    surfaceVariant = Color(0xFF16212C),
)

@Composable
fun HarkScreen(accessGranted: StateFlow<Boolean>, onOpenAccess: () -> Unit, onOpenAppInfo: () -> Unit) {
    val container = LocalContext.current.appContainer
    val settings by container.settings.settings.collectAsStateWithLifecycle()
    val bluetooth by container.bluetooth.current.collectAsStateWithLifecycle()
    val events by container.speaker.events.collectAsStateWithLifecycle()
    val granted by accessGranted.collectAsStateWithLifecycle()
    val scope = container.scope

    MaterialTheme(colorScheme = Colors) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("Hark", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Reads new text messages aloud, only through Bluetooth audio. With no Bluetooth device connected, nothing is spoken.",
                    style = MaterialTheme.typography.bodyMedium,
                )

                Section {
                    ToggleRow("Read messages aloud", settings.enabled) { scope.launch { container.settings.setEnabled(it) } }
                }

                Section {
                    Text("Status", style = MaterialTheme.typography.titleMedium)
                    if (granted) {
                        Text("✓ Notification access granted")
                    } else {
                        Text("Hark needs notification access to see incoming messages.")
                        Button(onClick = onOpenAccess) { Text("Grant notification access") }
                        Text(
                            "If Android says the setting is restricted (common for apps installed outside the Play Store), " +
                                "open App info, tap ⋮ and choose \"Allow restricted settings\", then try again.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(onClick = onOpenAppInfo) { Text("Open App info") }
                    }
                    Text(
                        bluetooth?.let { "✓ Bluetooth audio: ${it.displayName}" } ?: "✗ No Bluetooth audio connected: messages stay silent",
                    )
                }

                if (events.isNotEmpty()) RecentActivitySection(events, settings.ignoredSenders) { sender ->
                    scope.launch { container.settings.addIgnoredSender(sender) }
                }

                QuietHoursSection(settings.quietHours,
                    onEnabled = { scope.launch { container.settings.setQuietEnabled(it) } },
                    onStart = { scope.launch { container.settings.setQuietStart(it) } },
                    onEnd = { scope.launch { container.settings.setQuietEnd(it) } })

                IgnoredSendersSection(settings.ignoredSenders) { scope.launch { container.settings.setIgnoredSenders(it) } }

                Section {
                    Text("Read messages from", style = MaterialTheme.typography.titleMedium)
                    ToggleRow("Text messages (SMS / Google Messages)", settings.readSms) { scope.launch { container.settings.setReadSms(it) } }
                    ToggleRow("Google Voice (texts and voicemail)", settings.readVoice) { scope.launch { container.settings.setReadVoice(it) } }
                }

                Section {
                    var rate by remember(settings.speechRate) { mutableFloatStateOf(settings.speechRate) }
                    Text("Speech rate: ${String.format(LocalLocale.current.platformLocale, "%.1f", rate)}×", style = MaterialTheme.typography.titleMedium)
                    Slider(
                        value = rate,
                        onValueChange = { rate = it },
                        onValueChangeFinished = { scope.launch { container.settings.setSpeechRate(rate) } },
                        valueRange = 0.5f..2.0f,
                        steps = 14,
                    )
                    Button(onClick = {
                        container.speaker.speak("This is Hark. New messages will be read here.", "Test message")
                    }) { Text("Speak a test message") }
                }
            }
        }
    }
}

@Composable
private fun QuietHoursSection(quiet: QuietHours, onEnabled: (Boolean) -> Unit, onStart: (Int) -> Unit, onEnd: (Int) -> Unit) {
    val context = LocalContext.current
    val formatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(LocalLocale.current.platformLocale)
    fun label(minute: Int) = LocalTime.of(minute / 60, minute % 60).format(formatter)
    fun pick(minute: Int, onPicked: (Int) -> Unit) {
        TimePickerDialog(context, { _, hour, min -> onPicked(hour * 60 + min) },
            minute / 60, minute % 60, DateFormat.is24HourFormat(context)).show()
    }
    Section {
        ToggleRow("Quiet hours", quiet.enabled, onEnabled)
        Text(
            "Messages that arrive between these times are not read aloud (they stay in your notifications).",
            style = MaterialTheme.typography.bodySmall,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("From", Modifier.width(48.dp))
            OutlinedButton(onClick = { pick(quiet.startMinute, onStart) }, enabled = quiet.enabled) { Text(label(quiet.startMinute)) }
            Spacer(Modifier.width(12.dp))
            Text("to", Modifier.width(28.dp))
            OutlinedButton(onClick = { pick(quiet.endMinute, onEnd) }, enabled = quiet.enabled) { Text(label(quiet.endMinute)) }
        }
        if (quiet.enabled && quiet.startMinute == quiet.endMinute) {
            Text("Start and end are the same, so there are no quiet hours.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RecentActivitySection(events: List<ActivityEvent>, ignoredRaw: String, onIgnore: (String) -> Unit) {
    val ignored = SenderFilter.parse(ignoredRaw)
    var confirming by remember { mutableStateOf<String?>(null) }
    Section {
        Text("Recent activity", style = MaterialTheme.typography.titleMedium)
        events.forEach { event ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(event.text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                val sender = event.sender
                if (sender != null && !SenderFilter.isIgnored(sender, ignored)) {
                    TextButton(onClick = { confirming = sender }) { Text("Ignore") }
                }
            }
        }
    }
    confirming?.let { sender ->
        AlertDialog(
            onDismissRequest = { confirming = null },
            title = { Text("Ignore $sender?") },
            text = { Text("Messages from $sender won't be read aloud. You can undo this under Ignore messages from.") },
            confirmButton = { TextButton(onClick = { onIgnore(sender); confirming = null }) { Text("Ignore") } },
            dismissButton = { TextButton(onClick = { confirming = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun IgnoredSendersSection(raw: String, onSave: (String) -> Unit) {
    var editing by remember { mutableStateOf<String?>(null) }
    val entries = SenderFilter.parse(raw)
    Section {
        Text("Ignore messages from", style = MaterialTheme.typography.titleMedium)
        Text(
            "Add your own numbers (your phone and your Google Voice number) so messages you send to a group aren't read back to you. " +
                "Names work too: use the sender exactly as Recent activity shows it.",
            style = MaterialTheme.typography.bodySmall,
        )
        Text(if (entries.isEmpty()) "Nobody ignored" else entries.joinToString(", "))
        OutlinedButton(onClick = { editing = raw }) { Text("Edit") }
    }
    editing?.let { text ->
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Ignore messages from") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { editing = it },
                    label = { Text("Numbers or names, separated by commas") },
                    minLines = 3,
                )
            },
            confirmButton = { TextButton(onClick = { onSave(text); editing = null }) { Text("Save") } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun Section(content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
