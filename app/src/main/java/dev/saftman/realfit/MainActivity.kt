package dev.saftman.realfit

import android.Manifest.permission.*
import android.content.*
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.*
import androidx.lifecycle.compose.*
import kotlinx.coroutines.*
import java.time.*
import java.time.format.DateTimeFormatter
import kotlin.math.*

val mint = Color(0xff88ead0)
val pink = Color(0xffffafc9)
val lilac = Color(0xffc7b1ff)
val muted = Color(0xffb5b4c6)
val night = Color(0xff101017)
val panel = Color(0xff1d1d28)
val kinds = listOf("Kraft","Cardio","Fokus")
val colors = listOf(pink,mint,lilac)
fun stamp(ms: Long) = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("dd.MM.yy · HH:mm:ss"))
fun clock(s: Long) = "%02d:%02d:%02d".format(s/3600,s/60%60,s%60)
fun distance(m: Double?) = m?.let { "≈ %.2f km".format(it/1000) } ?: "– km"

@Composable
fun Theme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme=darkColorScheme(primary=mint,background=night,surface=panel,onPrimary=night)) {
        Surface(color=night, modifier=Modifier.fillMaxSize()) { content() }
    }
}

class Privacy : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Theme {
            Column(Modifier.safeDrawingPadding().padding(24.dp).verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(16.dp)) {
                Text("REALFIT · Datenschutz",fontSize=24.sp)
                Text("REALFIT liest mit deiner Einwilligung die täglichen Schritte aus Health Connect für die Statistik. Die App schreibt keine Daten zurück.")
                Text("Körpergröße, Alter mit Eingabedatum, Ziele, Tageswerte, Gerätequellen, Gewicht und Trainingsdaten einschließlich Puls, RR und optionaler GPS-Route bleiben in der App auf diesem Gerät. Das Waagen-Token gilt nur für die aktuelle Verbindung. Keine Werbung, Analyse oder Netzwerkübertragung.")
                Text("Entziehe Berechtigungen in Android oder Health Connect. Gespeicherte Einträge bleiben bis zum Löschen der App-Daten oder zur Deinstallation erhalten.")
                Button(onClick={ finish() }) { Text("Schließen") }
            }
        } }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent { Theme { Dashboard() } }
    }

    @Composable
    private fun Dashboard() {
        val db = remember { Store.open(this) }
        val days by remember { db.days() }.collectAsStateWithLifecycle(emptyList())
        val weights by remember { db.weights() }.collectAsStateWithLifecycle(emptyList())
        val sessions by remember { db.sessions() }.collectAsStateWithLifecycle(emptyList())
        val live by current.collectAsStateWithLifecycle()
        var page by rememberSaveable { mutableIntStateOf(0) }
        var plan by remember { mutableStateOf<Plan?>(null) }
        var loaded by remember { mutableStateOf(false) }
        var settings by rememberSaveable { mutableStateOf(false) }
        var busy by remember { mutableStateOf(false) }
        var error by remember { mutableStateOf("") }
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            plan = db.plan()
            loaded = true
        }
        if (!loaded) return
        fun configure(value: Plan, weight: Weight?, scale: Boolean) {
            if (busy) return
            busy = true
            scope.launch {
                try {
                    db.configure(value,weight)
                    plan=value
                    settings=false
                    page=if (scale) 2 else 0
                    error=""
                } catch (_: Exception) { error="Speichern fehlgeschlagen. Bitte erneut versuchen." }
                finally { busy=false }
            }
        }
        if (settings || plan?.profileComplete() != true) {
            BackHandler(settings) { if (!busy) settings=false }
            Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal=18.dp)) {
                Setup(plan,weights.firstOrNull(),busy,error,{ settings=false; error="" },::configure)
            }
            return
        }
        val goal = plan ?: return
        var selected by rememberSaveable { mutableIntStateOf(0) }
        var gps by rememberSaveable { mutableStateOf(false) }
        var status by remember { mutableStateOf("Verbindung wird geprüft …") }
        var refresh by remember { mutableIntStateOf(0) }
        var today by remember { mutableStateOf(LocalDate.now()) }
        val access = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { refresh++ }
        LaunchedEffect(refresh) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                var history = true
                while (isActive) {
                    val date = LocalDate.now()
                    history = history || date != today
                    today = date
                    try {
                        status = syncSteps(this@MainActivity, history)
                        history = false
                    } catch (e: CancellationException) { throw e }
                    catch (_: Exception) { status = "Lesefehler · Zugriff prüfen" }
                    delay(60000)
                }
            }
        }
        var warning by remember { mutableStateOf("") }
        fun start() {
            startForegroundService(Intent(this,Recorder::class.java).setAction("start")
                .putExtra("kind",kinds[selected]).putExtra("gps",gps))
        }
        val permissions = rememberLauncherForActivityResult(RequestMultiplePermissions()) {
            if (gps && checkSelfPermission(ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED)
                warning = "Präzisen Standort erlauben oder GPS ausschalten."
            else start()
        }
        val totals = remember(sessions,today) {
            kinds.map { kind -> weeklySeconds(sessions.map { it.workout },kind,today) }
        }
        val levels = totals.mapIndexed { i, t -> level(t,goal.targets()[i]) }
        val overall = levels.minOf { it.number }
        val active = remember(sessions,today) { activeDays(sessions.map { it.workout },today) }
        val tabs = listOf("Heute","Verlauf","Geräte")
        BackHandler(page != 0) { page=0 }
        Column(Modifier.safeDrawingPadding().imePadding().padding(horizontal=18.dp)) {
            Row(Modifier.fillMaxWidth().padding(vertical=16.dp),verticalAlignment=Alignment.CenterVertically) {
                Text("REAL",fontWeight=FontWeight.Black,fontSize=24.sp,letterSpacing=1.sp)
                Text("FIT",color=mint,fontWeight=FontWeight.Black,fontSize=24.sp,letterSpacing=1.sp)
                Spacer(Modifier.weight(1f))
                TextButton(onClick={ settings=true }) { Text("Einstellungen") }
            }
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(panel).padding(4.dp)) {
                tabs.forEachIndexed { index, title ->
                    val fill by animateColorAsState(if (page == index) mint else panel,label="Navigation")
                    Box(Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(fill)
                        .clickable { page=index }.heightIn(min=44.dp), contentAlignment=Alignment.Center) {
                        Text(title,fontWeight=FontWeight.Bold,color=if (page == index) night else muted)
                    }
                }
            }
            if (live.error.isNotEmpty()) Text(live.error,color=pink)
            live.workout?.let { w ->
                Tile(tint=mint) {
                    Text("${w.kind}   /   ${clock(w.seconds)}",fontWeight=FontWeight.Bold,fontSize=22.sp)
                    Detail("${live.gps}   ·   ${distance(w.meters)}   ·   ${live.pulse?.bpm ?: "–"} bpm")
                    averageSpeed(w.meters,w.seconds)?.let { Detail("GPS · Ø ≈ ${speedText(it)}") }
                    Button(onClick={ startService(Intent(this@MainActivity,Recorder::class.java).setAction("finish")) }) {
                        Text("Beenden & speichern")
                    }
                }
            }
            Crossfade(page,Modifier.weight(1f),label="Ansicht") { view ->
                LazyColumn(Modifier.fillMaxSize(),verticalArrangement=Arrangement.spacedBy(12.dp),
                    contentPadding=PaddingValues(vertical=16.dp)) {
                    when(view) {
                        0 -> {
                            item {
                                val day = days.firstOrNull { it.date == today.toString() }
                                Tile {
                                    Detail("SCHRITTE   /   " + today.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")),mint)
                                    Text(day?.steps?.let { "%,d".format(it) } ?: "—",fontSize=42.sp,fontWeight=FontWeight.Black)
                                    goal.stepGoal?.let { target ->
                                        Detail("Tagesziel · %,d Schritte".format(target))
                                        day?.steps?.let { steps ->
                                            LinearProgressIndicator(progress={ (steps.toFloat()/target).coerceIn(0f,1f) },
                                                modifier=Modifier.fillMaxWidth(),trackColor=night)
                                        }
                                    }
                                    Detail(status + (day?.let { " · Stand " + stamp(it.checked).takeLast(8) } ?: ""))
                                    if (status != "Health Connect") {
                                        TextButton(onClick={
                                            runCatching { access.launch(setOf(stepPermission)) }
                                                .onFailure { status="Health Connect nicht verfügbar" }
                                        }) { Text("Schritte freigeben") }
                                    } else if (day?.steps == null) Detail("Noch keine Schritte von Health Connect verfügbar.")
                                }
                            }
                            item {
                                Text("${goal.name}   /   Level $overall von 4",fontSize=20.sp,fontWeight=FontWeight.Bold)
                                Detail(if (overall==4) "Wochenziel erreicht" else "Letzte 7 Tage · niedrigstes Level zählt",mint)
                                goal.trainingDays?.let { Detail("Trainingstage · $active von $it in den letzten 7 Tagen") }
                                if (goal.ageRecorded?.let { LocalDate.parse(it).plusYears(1) <= today } == true)
                                    TextButton(onClick={ settings=true }) { Text("Alter im Profil prüfen") }
                            }
                            items(3) { i ->
                                val total = totals[i]
                                val l = levels[i]
                                val tint = colors[i]
                                val chosen = selected == i
                                Tile(Modifier.clickable { selected=i },if (chosen) tint else null) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text(kinds[i],color=tint,fontSize=21.sp,fontWeight=FontWeight.Bold)
                                            Detail("Level ${l.number}/4   ·   ${total/60} / ${goal.targets()[i]} min")
                                        }
                                        Ring(i,tint,l.fraction)
                                    }
                                    AnimatedVisibility(chosen) {
                                        Detail(if (l.number == 4) "Höchstes Level erreicht" else
                                            "Noch ${clock(l.remaining)} bis Level ${l.number+1}",tint)
                                    }
                                }
                            }
                            item {
                                if (live.workout == null) {
                                    Row(verticalAlignment=Alignment.CenterVertically) {
                                        Text("GPS-Route aufzeichnen",Modifier.weight(1f))
                                        Switch(gps,{ gps=it; warning="" })
                                    }
                                    if (warning.isNotEmpty()) Text(warning,color=pink)
                                    Button(onClick={
                                        warning=""
                                        permissions.launch(if (gps) arrayOf(ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION,POST_NOTIFICATIONS)
                                            else arrayOf(POST_NOTIFICATIONS))
                                    },modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) { Text("${kinds[selected]} starten") }
                                }
                                Detail("Level bei 0 %, 10 %, 40 % und 100 % deiner Zielzeit. Nach sieben Tagen fallen Einheiten aus der Wertung.")
                            }
                            item { Heart(live) }
                            item { Tile {
                                Detail("GEWICHT   /   ${weights.firstOrNull()?.source ?: "—"}",lilac)
                                Text(weights.firstOrNull()?.let { "%.2f kg".format(it.hundredths/100.0) } ?: "— kg",fontSize=24.sp)
                                Detail(weights.firstOrNull()?.let { stamp(it.time) } ?: "Noch keine Messung")
                            } }
                        }
                        1 -> history(days,weights,sessions,goal)
                        else -> {
                            item { Heart(live) }
                            item { Devices(live) }
                            item { TextButton(onClick={ startActivity(Intent(this@MainActivity,Privacy::class.java)) }) {
                                Text("Datenschutz & Daten löschen")
                            } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Tile(modifier: Modifier = Modifier, tint: Color? = null, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    val color by animateColorAsState(tint ?: panel,label="Auswahl")
    Column(Modifier.fillMaxWidth().clip(shape).background(Brush.linearGradient(listOf(
        lerp(panel,color,.115f),panel))).border(1.dp,color.copy(alpha=.65f),shape)
        .then(modifier).padding(17.dp),verticalArrangement=Arrangement.spacedBy(5.dp),content=content)
}

@Composable
fun Detail(value: String, color: Color = muted) {
    Text(value,color=color,fontSize=13.sp,lineHeight=19.sp)
}

@Composable
fun Ring(index: Int, tint: Color, progress: Float) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible=true }
    val arc by animateFloatAsState(if (visible) progress else 0f,tween(850,easing=FastOutSlowInEasing),label="Level")
    Canvas(Modifier.size(58.dp)) {
        val width = 5.dp.toPx()
        val r = size.width/2 - width/2
        drawCircle(tint.copy(alpha=.18f), r,style=Stroke(width))
        drawArc(tint,-90f,360*arc,false,Offset(width/2,width/2),Size(2*r,2*r),style=Stroke(width,cap=StrokeCap.Round))
        val s = size.width/100
        fun line(x: Int,y: Int,u: Int,v: Int) = drawLine(tint,Offset(x*s,y*s),Offset(u*s,v*s),4*s,StrokeCap.Round)
        when(index) {
            0 -> { line(30,50,70,50); for (x in listOf(34,66)) line(x,39,x,61)
                for (x in listOf(27,73)) line(x,44,x,56) }
            1 -> { line(26,51,39,51); line(39,51,46,34); line(46,34,55,66); line(55,66,62,51); line(62,51,74,51) }
            else -> { drawCircle(tint,16*s,style=Stroke(4*s)); drawCircle(tint,5*s) }
        }
    }
}
