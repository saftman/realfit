package dev.saftman.realfit

import android.Manifest.permission.*
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import kotlin.math.roundToInt

@Composable
fun Heart(live: Live) {
    Tile {
        Detail("HERZFREQUENZ   /   BLE",pink)
        Text("${live.pulse?.bpm ?: "—"} bpm",fontSize=28.sp)
        Detail(live.belt)
        live.pulse?.let {
            Detail("Empfangen " + stamp(live.time))
            Detail("RR  " + (it.rr.lastOrNull()?.let { rr -> "${rr.roundToInt()} ms" } ?: "nicht übertragen"))
            Detail("HRV · RMSSD  " + (live.hrv?.let { ms -> "$ms ms" } ?: "mind. 30 stabile RR nötig"))
        }
        Detail("Puls wird nur während eines Trainings gespeichert.")
    }
}

@Composable
fun Devices(live: Live) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val found = remember { mutableStateListOf<Found>() }
    var message by remember { mutableStateOf("Brustgurt anlegen oder Waage kurz wecken.") }
    var scanning by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Found?>(null) }
    var token by remember { mutableStateOf("") }
    var weighing by remember { mutableStateOf<Job?>(null) }
    var scaleText by remember { mutableStateOf("Getrennt") }
    val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
        if (context.checkSelfPermission(BLUETOOTH_SCAN) != android.content.pm.PackageManager.PERMISSION_GRANTED ||
            context.checkSelfPermission(BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            message="Zugriff auf Geräte in der Nähe fehlt."
        } else scope.launch {
            scanning=true
            found.clear()
            message="Suche für 15 Sekunden …"
            try {
                withTimeoutOrNull(15000) {
                    scan(context).collect { f -> if (found.none { it.device == f.device }) found.add(f) }
                }
                message=if (found.isEmpty()) "Kein passendes Gerät gefunden." else "Suche beendet"
            } catch (_: Exception) { message="Bluetooth aktivieren und Zugriff prüfen." }
            finally { scanning=false }
        }
    }
    Column(verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Tile {
            Detail("GERÄTE IN DER NÄHE",mint)
            Detail(message)
            Button(onClick={ permissions.launch(arrayOf(BLUETOOTH_SCAN,BLUETOOTH_CONNECT,POST_NOTIFICATIONS)) },
                enabled=!scanning && weighing == null) { Text("BLE-Geräte suchen") }
            found.forEachIndexed { index, item ->
                TextButton(enabled=weighing == null,onClick={
                    if (item.scale) selected=item
                    else context.startForegroundService(Intent(context,Recorder::class.java).setAction("connect")
                        .putExtra("device",item.device).putExtra("label",item.label))
                }) { Text("${index+1}   ${item.label} · " + if (item.scale) "Auswählen" else "Verbinden") }
            }
            if (live.belt != "Getrennt") OutlinedButton(onClick={
                context.startService(Intent(context,Recorder::class.java).setAction("disconnect"))
            }) { Text("Brustgurt trennen") }
            TextButton(onClick={ context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }) {
                Text("Bluetooth-Einstellungen")
            }
        }
        Tile {
            Detail("XIAOMI S200   /   EXPERIMENTELL",lilac)
            Detail(scaleText)
            Detail("Waage oben auswählen. Xiaomi Home während der Messung schließen. Hier bleiben, bis der endgültige Wert automatisch gespeichert ist.")
            selected?.let { device ->
                Text(device.label)
                OutlinedTextField(token,{ if (it.length <= 24 && it.all { c -> c in "0123456789abcdefABCDEF" }) token=it },
                    label={ Text("Eigenes BLE-Token · 24 Hexzeichen") },
                    singleLine=true,enabled=weighing == null,visualTransformation=PasswordVisualTransformation(),
                    keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Password))
                Detail("Nur für diese Verbindung. Niemals öffentlich teilen.")
                if (weighing == null) Button(enabled=token.length == 24,onClick={
                    val input = token
                    token=""
                    weighing=scope.launch {
                        try { readScale(context,device.device,input) { scaleText=it } }
                        finally { weighing=null }
                    }
                }) { Text("Messung starten") }
                else TextButton(onClick={ weighing?.cancel(); scaleText="Abgebrochen" }) { Text("Abbrechen") }
            }
        }
    }
}

fun LazyListScope.history(days: List<Day>, weights: List<Weight>, sessions: List<Summary>, goal: Plan) {
    val recorded = sessions.map { it.workout }.filter { it.finished && averageSpeed(it.meters,it.seconds) != null }
    if (recorded.isNotEmpty() || goal.baselineSpeed != null) item { Tile {
        Detail("GESCHWINDIGKEIT   /   GPS",mint)
        val average = averageSpeed(recorded.sumOf { it.meters ?: 0.0 },recorded.sumOf { it.seconds })
        if (average != null) Text("Ø ≈ ${speedText(average)}",fontSize=24.sp)
        goal.baselineSpeed?.let { Detail("Startwert · manuell · ${speedText(it)}") }
        Detail("Gesamtstrecke geteilt durch Trainingszeit inklusive Pausen. GPS-Lücken können den Schnitt senken.")
    } }
    item { Detail("SCHRITTE   /   HEALTH CONNECT",mint) }
    item { Tile {
        if (days.isEmpty()) Detail("Noch keine Tageswerte.")
        days.take(7).forEach { day ->
            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                Text(day.date)
                Text(day.steps?.let { "%,d".format(it) } ?: "—",color=mint)
            }
            LinearProgressIndicator(progress={ (day.steps ?: 0).toFloat() /
                (days.take(7).maxOfOrNull { it.steps ?: 0L } ?: 1L).coerceAtLeast(1L) },
                modifier=Modifier.fillMaxWidth(),trackColor=night)
            Detail("Abruf ${stamp(day.checked)}" + if (day.sources.isNotEmpty()) " · ${day.sources}" else "")
        }
    } }
    item { Detail("GEWICHT   /   VERLAUF",lilac) }
    if (weights.isEmpty()) item { Detail("Noch keine bestätigte Messung.") }
    items(weights) { w -> Tile {
        Text("%.2f kg".format(w.hundredths/100.0),fontSize=22.sp)
        Detail("${w.source} · ${stamp(w.time)}" + if (w.source=="S200") " · Empfang ${stamp(w.received)}" else "")
    } }
    item { Detail("TRAINING   /   PULS",pink) }
    if (sessions.isEmpty()) item { Detail("Starte deine erste Einheit unter Heute.") }
    items(sessions, key={ it.workout.start }) { s -> Tile {
        val w = s.workout
        Text("${w.kind}   ·   ${clock(w.seconds)}",fontSize=20.sp)
        Detail(stamp(w.start) + if (!w.finished) " · Zwischenstand" else "")
        if (w.meters != null) Detail("GPS · ${distance(w.meters)} · ${s.fixes} Punkte")
        averageSpeed(w.meters,w.seconds)?.let { Detail("Ø ≈ ${speedText(it)}") }
        Detail(s.mean?.let { "BLE · Ø ${it.roundToInt()} / max. ${s.peak} bpm" } ?: "Keine Pulsmessung")
        if (w.finished && (s.mean != null || s.fixes > 0)) Charts(w.start)
    } }
}
