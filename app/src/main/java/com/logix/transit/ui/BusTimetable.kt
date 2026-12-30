package com.logix.transit.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.logix.transit.domain.AppLanguage
import com.logix.transit.ui.theme.TransitColors

private data class TerminalService(
    val number: String, val from: String, val to: String,
    val first: String, val last: String, val interval: String
)

@Composable
fun BusTimetable(onDismiss: () -> Unit, mr: Boolean = false) {
    val s = remember(mr) { Strings(if (mr) AppLanguage.MR else AppLanguage.EN) }
    val assets = LocalContext.current.assets
    val uri = LocalUriHandler.current
    val services = remember(assets) {
        assets.open("transit/ascdcl-service.txt").bufferedReader().useLines { lines ->
            lines.filter { it.isNotBlank() }.map { line ->
                val values = line.split('|')
                TerminalService(values[0], values[1], values[2], values[3], values[4], values[5])
            }.toList()
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, services) {
        val words = query.trim().split(Regex("\\s+"))
        services.filter { service ->
            words.all { word ->
                if (word.toIntOrNull() != null) service.number.equals(word, ignoreCase = true)
                else "${service.number} ${service.from} ${service.to}".contains(word, ignoreCase = true)
            }
        }
    }
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier.imePadding().padding(12.dp).widthIn(max = 540.dp).fillMaxWidth().fillMaxHeight(.9f),
            shape = RoundedCornerShape(22.dp),
            color = TransitColors.Card
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.timetableTitle, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) { Text(s.close) }
                }
                Text(
                    s.timetableHint,
                    style = MaterialTheme.typography.bodySmall, color = TransitColors.Muted
                )
                OutlinedTextField(
                    value = query, onValueChange = { query = it }, singleLine = true,
                    label = { Text(s.timetableSearch) },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                )
                key(query) {
                    LazyColumn(Modifier.weight(1f)) {
                        if (results.isEmpty()) item { Text(s.timetableEmpty) }
                        items(results) { service ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "${service.number}   ${service.from} → ${service.to}",
                                    style = MaterialTheme.typography.titleSmall, color = TransitColors.TealDark
                                )
                                Text(
                                    "${s.firstBus} ${service.first}   ·   ${s.lastBus} ${service.last}   ·   ${s.everyBus} ${service.interval} (h:mm)",
                                    style = MaterialTheme.typography.bodySmall, color = TransitColors.Ink
                                )
                                if (service.first == service.last) {
                                    Text(
                                        s.timetableConfirm,
                                        style = MaterialTheme.typography.bodySmall, color = TransitColors.WarnInk
                                    )
                                }
                            }
                            HorizontalDivider(color = TransitColors.Border)
                        }
                    }
                }
                TextButton(
                    onClick = { runCatching { uri.openUri("https://aurangabadsmartcity.in/sb112522820") } },
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(s.timetableSource)
                }
            }
        }
    }
}
