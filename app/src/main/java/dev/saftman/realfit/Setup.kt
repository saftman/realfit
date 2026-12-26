package dev.saftman.realfit

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.*
import kotlin.math.roundToInt

val presets = listOf(Plan(),Plan(name="Sixpack",strength=90,cardio=45,focus=15),
    Plan(name="Ausdauer",strength=30,cardio=120,focus=15),
    Plan(name="Kraft",strength=120,cardio=30,focus=15),
    Plan(name="Fokus",strength=15,cardio=15,focus=60))

fun speedText(speed: Double?) = speed?.let { "%.1f km/h".format(it) } ?: "— km/h"

@Composable
private fun NumberField(label: String, value: String, modifier: Modifier = Modifier,
                        decimal: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, { text ->
        if (text.isEmpty() || text.matches(Regex(if (decimal) "[0-9]{0,3}([.,][0-9]{0,2})?" else "[0-9]{1,6}")))
            change(text)
    },modifier, label={ Text(label) },singleLine=true,
        keyboardOptions=KeyboardOptions(keyboardType=if (decimal) KeyboardType.Decimal else KeyboardType.Number))
}

@Composable
fun Setup(existing: Plan?, latest: Weight?, busy: Boolean, error: String, cancel: () -> Unit,
          save: (Plan,Weight?,Boolean) -> Unit) {
    val initial = existing ?: Plan()
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var a by rememberSaveable { mutableStateOf(initial.strength.toString()) }
    var b by rememberSaveable { mutableStateOf(initial.cardio.toString()) }
    var c by rememberSaveable { mutableStateOf(initial.focus.toString()) }
    var steps by rememberSaveable { mutableStateOf(initial.stepGoal?.toString().orEmpty()) }
    var speed by remember { mutableStateOf(initial.baselineSpeed?.toString().orEmpty()) }
    var mass by remember { mutableStateOf("") }
    val minutes = listOf(a,b,c).map { it.toIntOrNull() ?: 0 }
    val kg = mass.replace(',','.').toDoubleOrNull()
    val kmh = speed.replace(',','.').toDoubleOrNull()
    val invalid = when {
        minutes.any { it !in 1..10080 } || minutes.sum() > 10080 -> "Prüfe deine Minuten pro Woche."
        steps.isNotEmpty() && (steps.toIntOrNull() ?: 0) !in 1..200000 -> "Schrittziel zwischen 1 und 200.000 eingeben."
        mass.isNotEmpty() && (kg == null || kg !in 1.0..999.0) -> "Gewicht in kg prüfen."
        speed.isNotEmpty() && (kmh == null || kmh !in .01..200.0) -> "Geschwindigkeit in km/h prüfen."
        else -> ""
    }
    fun submit(scale: Boolean) {
        val time = System.currentTimeMillis()
        save(Plan(1,name,minutes[0],minutes[1],minutes[2],steps.toIntOrNull(),kmh),
            kg?.let { Weight(time,(it*100).roundToInt(),time,"Manuell") },scale)
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(if (existing == null) "Dein Start" else "Einstellungen",Modifier.weight(1f),
                fontSize=26.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick=cancel,enabled=!busy) { Text(if (existing==null) "Überspringen" else "Abbrechen") }
        }
        Tile {
            Detail("01   /   DEIN ZIEL",mint)
            for (row in presets.chunked(3)) {
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                    row.forEach { preset ->
                        FilterChip(name == preset.name,{
                            name=preset.name
                            a=preset.strength.toString()
                            b=preset.cardio.toString()
                            c=preset.focus.toString()
                        }, { Text(preset.name,fontSize=13.sp) })
                    }
                }
            }
            Detail("Minuten für heute und die letzten sechs Tage. Passe die Beispiele an deinen Alltag an.")
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                NumberField("Kraft",a,Modifier.weight(1f)) { a=it }
                NumberField("Cardio",b,Modifier.weight(1f)) { b=it }
                NumberField("Fokus",c,Modifier.weight(1f)) { c=it }
            }
            Detail("Level 4 gilt, solange alle drei Ziele erfüllt sind. Ältere Einheiten bleiben im Verlauf, zählen aber nach sieben Tagen nicht mehr.")
            if (name=="Sixpack") Detail("Sixpack steht für deinen Trainingsplan. Sichtbare Bauchmuskeln kann die App nicht messen.",pink)
        }
        Tile {
            Detail("02   /   AUSGANGSWERTE · OPTIONAL",lilac)
            latest?.let { Detail("Zuletzt %.2f kg · ".format(it.hundredths/100.0)+stamp(it.time)) }
            NumberField("Jetzt gewogen · kg",mass,Modifier.fillMaxWidth(),true) { mass=it }
            Detail("Alternativ die S200 über die Geräteansicht verbinden. Die Waage ist experimentell.")
            NumberField("Bisherige Ø-Geschwindigkeit · km/h",speed,Modifier.fillMaxWidth(),true) { speed=it }
            Detail("Eigener Vergleichswert. Ohne Eingabe nutzt REALFIT nur spätere GPS-Aufzeichnungen.")
            NumberField("Schritte pro Tag",steps,Modifier.fillMaxWidth()) { steps=it }
        }
        if (invalid.isNotEmpty() || error.isNotEmpty()) Text(invalid.ifEmpty { error },color=pink)
        Button({ submit(false) },Modifier.fillMaxWidth().heightIn(min=52.dp),enabled=!busy && invalid.isEmpty()) {
            Text("Ziel speichern")
        }
        OutlinedButton({ submit(true) },Modifier.fillMaxWidth(),enabled=!busy && invalid.isEmpty() && mass.isEmpty()) {
            Text("Speichern & mit S200 wiegen")
        }
        Detail("Alle Angaben bleiben lokal. Du kannst dein Ziel jederzeit unter Einstellungen ändern.")
    }
}
