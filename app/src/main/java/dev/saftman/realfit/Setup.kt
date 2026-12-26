package dev.saftman.realfit

import androidx.activity.compose.BackHandler
import java.time.LocalDate
import java.time.format.DateTimeFormatter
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
                        decimal: Boolean = false, invalid: Boolean = false, change: (String) -> Unit) {
    OutlinedTextField(value, { text ->
        if (text.isEmpty() || text.matches(Regex(if (decimal) "[0-9]{0,3}([.,][0-9]{0,2})?" else "[0-9]{1,6}")))
            change(text)
    },modifier, label={ Text(label) },singleLine=true,isError=invalid,
        keyboardOptions=KeyboardOptions(keyboardType=if (decimal) KeyboardType.Decimal else KeyboardType.Number))
}

@Composable
fun Setup(existing: Plan?, latest: Weight?, busy: Boolean, error: String, cancel: () -> Unit,
          save: (Plan,Weight?,Boolean) -> Unit) {
    val initial = existing ?: Plan()
    val editing = initial.profileComplete()
    var goals by rememberSaveable { mutableStateOf(false) }
    var age by rememberSaveable { mutableStateOf(initial.ageYears?.toString().orEmpty()) }
    var height by rememberSaveable { mutableStateOf(initial.heightCm?.toString()?.removeSuffix(".0")?.replace('.',',').orEmpty()) }
    var days by rememberSaveable { mutableStateOf(initial.trainingDays) }
    var confirmed by rememberSaveable { mutableStateOf(false) }
    val years = age.toIntOrNull()
    val cm = height.replace(',','.').toDoubleOrNull()
    val badHeight = cm == null || cm !in 30.0..280.0
    val badAge = years == null || years !in 1..125
    val today = LocalDate.now()
    val ageDate = initial.ageRecorded?.let { LocalDate.parse(it) }
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var a by rememberSaveable { mutableStateOf(initial.strength.toString()) }
    var b by rememberSaveable { mutableStateOf(initial.cardio.toString()) }
    var c by rememberSaveable { mutableStateOf(initial.focus.toString()) }
    var steps by rememberSaveable { mutableStateOf(initial.stepGoal?.toString().orEmpty()) }
    var speed by rememberSaveable { mutableStateOf(initial.baselineSpeed?.toString().orEmpty()) }
    var mass by rememberSaveable { mutableStateOf("") }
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
        if (badAge || badHeight || invalid.isNotEmpty()) return
        val time = System.currentTimeMillis()
        val recorded = if (confirmed || years != initial.ageYears || ageDate == null) today else ageDate
        save(Plan(name=name,strength=minutes[0],cardio=minutes[1],focus=minutes[2],
            stepGoal=steps.toIntOrNull(),baselineSpeed=kmh,heightCm=cm,
            ageYears=years,ageRecorded=recorded.toString(),trainingDays=days),
            kg?.let { Weight(time,(it*100).roundToInt(),time,"Manuell") },scale)
    }
    BackHandler(goals) { if (!busy) goals=false }
    if (!goals) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=12.dp),
            verticalArrangement=Arrangement.spacedBy(16.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                Text("Dein Profil",Modifier.weight(1f),fontSize=28.sp,fontWeight=FontWeight.Bold)
                if (editing) TextButton(onClick=cancel,enabled=!busy) { Text("Abbrechen") }
                else Detail("1  /  2",mint)
            }
            if (existing != null && !editing) Detail("Ergänze dein Profil. Dein Plan und deine bisherigen Einheiten bleiben erhalten.")
            Tile {
                Detail("KÖRPERDATEN   /   PFLICHTFELDER",mint)
                NumberField("Körpergröße in cm",height,Modifier.fillMaxWidth(),decimal=true,
                    invalid=height.isNotEmpty() && badHeight) { height=it }
                if (height.isNotEmpty() && badHeight) Detail("Bitte 30 bis 280 cm eingeben, z. B. 175,5.",pink)
                NumberField("Alter in Jahren",age,Modifier.fillMaxWidth(),
                    invalid=age.isNotEmpty() && badAge) { age=it }
                if (age.isNotEmpty() && badAge) Detail("Bitte 1 bis 125 volle Jahre eingeben.",pink)
                if (ageDate != null && years == initial.ageYears && !confirmed) {
                    Detail("Altersangabe vom " + ageDate.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")))
                    if (ageDate.plusYears(1) <= today)
                        TextButton(onClick={ confirmed=true }) { Text("Alter für heute bestätigen") }
                }
                Detail("Dein Geburtsdatum bleibt privat. Aktualisiere das Alter nach deinem Geburtstag.")
            }
            Tile {
                Detail("TRAININGSTAGE   /   OPTIONAL",lilac)
                Text("Wie oft möchtest du trainieren?",fontSize=19.sp,fontWeight=FontWeight.Bold)
                Row(verticalAlignment=Alignment.CenterVertically) {
                    OutlinedButton(onClick={ days=(days ?: 1)-1 },enabled=(days ?: 0)>1) { Text("−") }
                    Text(days?.let { "$it / 7 Tage" } ?: "Offen",Modifier.weight(1f),
                        textAlign=androidx.compose.ui.text.style.TextAlign.Center)
                    OutlinedButton(onClick={ days=(days ?: 0)+1 },enabled=(days ?: 0)<7) { Text("+") }
                }
                Detail("Mehrere Einheiten am selben Tag zählen einmal. Die Level hängen nur von deinen Minuten ab.")
                if (days != null) TextButton(onClick={ days=null }) { Text("Tagesziel entfernen") }
            }
            Button(onClick={ goals=true },enabled=!busy && !badAge && !badHeight,
                modifier=Modifier.fillMaxWidth().heightIn(min=52.dp)) { Text("Weiter zu Zielen & Gewicht") }
            if (editing) OutlinedButton(onClick={ submit(false) },
                enabled=!busy && !badAge && !badHeight && invalid.isEmpty() && mass.isEmpty(),
                modifier=Modifier.fillMaxWidth()) { Text("Änderungen speichern") }
            if (error.isNotEmpty()) Text(error,color=pink)
            Detail("Nur auf diesem Gerät gespeichert. Deine Angaben ändern keine Messwerte.")
        }
        return
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical=12.dp),
        verticalArrangement=Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment=Alignment.CenterVertically) {
            Text(if (editing) "Einstellungen" else "Dein Plan",Modifier.weight(1f),
                fontSize=26.sp,fontWeight=FontWeight.Bold)
            TextButton(onClick={ goals=false },enabled=!busy) { Text("Zurück zum Profil") }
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
            Text("Profil & Ziel speichern")
        }
        OutlinedButton({ submit(true) },Modifier.fillMaxWidth(),enabled=!busy && invalid.isEmpty() && mass.isEmpty()) {
            Text("Speichern & mit S200 wiegen")
        }
        Detail("Alle Angaben bleiben lokal. Du kannst dein Ziel jederzeit unter Einstellungen ändern.")
    }
}
