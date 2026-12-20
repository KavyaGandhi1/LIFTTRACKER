package com.kavya.lifttracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private val Bg = Color(0xFF0F0F10)
private val CardBg = Color(0xFF1C1C1E)
private val Accent = Color(0xFFFF4D2E)
private val Dim = Color(0xFF8E8E93)
private val Mono = FontFamily.Monospace

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Accent, background = Bg, surface = CardBg, onSurface = Color.White
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Bg) { LiftApp() }
            }
        }
    }
}

@Composable
fun LiftApp() {
    val context = LocalContext.current
    val store = remember { LiftStore(context) }
    val scope = rememberCoroutineScope()
    var tick by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf(store.lastLoggedLift()) }
    var showLog by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<Lift?>(null) }

    val refresh: () -> Unit = {
        tick++
        scope.launch { LiftWidget().updateAll(context) }
    }

    val goals = remember(tick) { Lift.values().map { store.snap(it) } }
    val logs = remember(tick, selected) { store.logs(selected) }
    val snap = goals.first { it.lift == selected }
    val chartPoints = remember(logs) {
        logs.groupBy { it.time / 86_400_000L }.toSortedMap().values.map { day -> day.maxOf { it.weight } }
    }
    val rows = remember(logs) {
        var runMax = -1f
        logs.map {
            val pr = it.weight > runMax
            runMax = maxOf(runMax, it.weight)
            it to pr
        }.reversed()
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().systemBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("LIFT TELEMETRY // SESSION", color = Dim, fontFamily = Mono, fontSize = 13.sp)
        }
        item { GoalsCard(goals, onEdit = { editing = it }) }
        item { LiftTabs(selected) { selected = it } }
        item { GaugeCard(snap) }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    Text("PROGRESS · best weight per session", color = Dim, fontFamily = Mono, fontSize = 12.sp)
                    Spacer12()
                    if (chartPoints.isEmpty()) {
                        Text("Log your first set to see the chart.", color = Dim, fontSize = 13.sp)
                    }
                    ProgressChart(chartPoints, snap.target)
                }
            }
        }
        item {
            Button(
                onClick = { showLog = true },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Accent, contentColor = Color.White)
            ) { Text("+ Log Set · ${selected.short}") }
        }
        item { Text("HISTORY", color = Dim, fontFamily = Mono, fontSize = 12.sp) }
        if (rows.isEmpty()) {
            item { Text("No sets logged yet.", color = Dim, fontSize = 13.sp) }
        }
        items(rows, key = { it.first.id }) { (log, pr) ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    dateFmt.format(Date(log.time)).uppercase(),
                    color = Dim, fontFamily = Mono, fontSize = 13.sp, modifier = Modifier.width(72.dp)
                )
                Text(
                    log.label(), color = Color.White, fontFamily = Mono, fontSize = 14.sp,
                    modifier = Modifier.weight(1f)
                )
                if (pr) Text("PR", color = Accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                TextButton(onClick = { store.deleteSet(log.id); refresh() }) { Text("✕", color = Dim) }
            }
        }
    }

    if (showLog) {
        val last = logs.lastOrNull()
        LogSetDialog(
            lift = selected,
            initialWeight = last?.let { fmt(it.weight) } ?: "",
            initialReps = last?.reps?.toString() ?: "5",
            onDismiss = { showLog = false },
            onSave = { w, r ->
                store.addSet(selected, w, r)
                showLog = false
                refresh()
            }
        )
    }
    editing?.let { l ->
        TargetDialog(
            lift = l,
            initial = fmt(store.target(l)),
            onDismiss = { editing = null },
            onSave = { v ->
                store.setTarget(l, v)
                editing = null
                refresh()
            }
        )
    }
}

@Composable
private fun Spacer12() {
    androidx.compose.foundation.layout.Spacer(Modifier.height(12.dp))
}

@Composable
fun GoalsCard(goals: List<LiftSnap>, onEdit: (Lift) -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("GOALS · best lift vs target", color = Dim, fontFamily = Mono, fontSize = 12.sp)
            goals.forEach { g ->
                val w = g.best?.weight ?: 0f
                Column {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            g.lift.title, color = Color.White, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { onEdit(g.lift) }) { Text("Set target", color = Accent) }
                    }
                    LinearProgressIndicator(
                        progress = { g.frac },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                        color = Accent,
                        trackColor = Color(0xFF3A3A3C)
                    )
                    Text(
                        "${fmt(w)} / ${fmt(g.target)} kg  ·  ${(g.frac * 100).roundToInt()}%",
                        color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiftTabs(selected: Lift, onSelect: (Lift) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Lift.values().forEach { l ->
            FilterChip(
                selected = l == selected,
                onClick = { onSelect(l) },
                label = { Text(l.short, fontSize = 12.sp, maxLines = 1) },
                modifier = Modifier.weight(1f),
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Accent, selectedLabelColor = Color.White
                )
            )
        }
    }
}

@Composable
fun GaugeCard(snap: LiftSnap) {
    Card(colors = CardDefaults.cardColors(containerColor = CardBg), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            val w = snap.best?.weight ?: 0f
            val bmp = remember(w, snap.target) { GaugeRenderer.render(w, snap.target).asImageBitmap() }
            Image(bitmap = bmp, contentDescription = "Gauge", modifier = Modifier.fillMaxWidth(0.9f))
            Text(snap.lift.title.uppercase(), color = Dim, fontFamily = Mono, fontSize = 12.sp)
            Text(
                snap.best?.label() ?: "No sets yet",
                color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold
            )
            Text("TARGET: ${fmt(snap.target)} kg", color = Dim, fontFamily = Mono, fontSize = 12.sp)
        }
    }
}

@Composable
fun ProgressChart(points: List<Float>, target: Float) {
    val maxV = maxOf(target, points.maxOrNull() ?: 0f, 1f) * 1.15f
    Canvas(Modifier.fillMaxWidth().height(180.dp)) {
        val left = 64f
        val right = size.width - 16f
        val top = 16f
        val bottom = size.height - 16f
        fun y(v: Float) = bottom - (v / maxV) * (bottom - top)

        val paint = android.graphics.Paint().apply {
            color = 0xFF8E8E93.toInt(); textSize = 26f; isAntiAlias = true
        }
        for (i in 0..3) {
            val v = maxV * i / 3f
            drawLine(Color(0xFF2C2C2E), Offset(left, y(v)), Offset(right, y(v)), 1f)
            drawContext.canvas.nativeCanvas.drawText(v.roundToInt().toString(), 0f, y(v) + 9f, paint)
        }
        drawLine(
            Accent, Offset(left, y(target)), Offset(right, y(target)), 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
        )
        if (points.isEmpty()) return@Canvas

        val n = points.size
        fun x(i: Int) = if (n == 1) (left + right) / 2f else left + (right - left) * i / (n - 1)
        val path = Path()
        points.forEachIndexed { i, p ->
            if (i == 0) path.moveTo(x(i), y(p)) else path.lineTo(x(i), y(p))
        }
        drawPath(path, Color.White, style = Stroke(width = 5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        points.forEachIndexed { i, p ->
            drawCircle(if (i == n - 1) Accent else Color.White, 9f, Offset(x(i), y(p)))
        }
    }
}

@Composable
fun LogSetDialog(
    lift: Lift,
    initialWeight: String,
    initialReps: String,
    onDismiss: () -> Unit,
    onSave: (Float, Int) -> Unit
) {
    var w by remember { mutableStateOf(initialWeight) }
    var r by remember { mutableStateOf(initialReps) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log ${lift.title}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = w, onValueChange = { w = it },
                    label = { Text(if (lift.prefix == "+") "Added weight (kg)" else "Weight (kg)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                OutlinedTextField(
                    value = r, onValueChange = { r = it },
                    label = { Text("Reps") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val wf = w.replace(',', '.').toFloatOrNull()
                val rf = r.toIntOrNull()
                if (wf != null && rf != null && wf >= 0f && rf > 0) onSave(wf, rf)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun TargetDialog(lift: Lift, initial: String, onDismiss: () -> Unit, onSave: (Float) -> Unit) {
    var t by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Target · ${lift.title}") },
        text = {
            OutlinedTextField(
                value = t, onValueChange = { t = it },
                label = { Text("Target weight (kg)") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
            )
        },
        confirmButton = {
            TextButton(onClick = {
                val v = t.replace(',', '.').toFloatOrNull()
                if (v != null && v > 0f) onSave(v)
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
