package com.ajcubingtimer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.random.Random

private val Black = Color(0xFF000000)
private val White = Color(0xFFFFFFFF)
private val Gray = Color(0xFF777777)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { AJTimerApp() }
    }
}

@Composable
private fun AJTimerApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("aj_timer", 0) }
    var solves by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("solves", "[]"))
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    Solve(o.getLong("ms"), o.getString("scramble"), o.getLong("date"))
                }
            }.getOrDefault(emptyList())
        )
    }
    var scramble by remember { mutableStateOf(newScramble()) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var inspection by remember { mutableStateOf(false) }
    var inspectSeconds by remember { mutableIntStateOf(15) }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    val bg = if (dark) Black else White
    val fg = if (dark) White else Black

    LaunchedEffect(running, inspection) {
        while (running || inspection) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (running) elapsed = now - startedAt
            if (inspection) {
                val left = 15 - ((now - startedAt) / 1000).toInt()
                inspectSeconds = left.coerceAtLeast(0)
                if (left <= 0) {
                    inspection = false
                    val saved = Solve(-1L, scramble, System.currentTimeMillis())
                    solves = listOf(saved) + solves
                    persistSolves(prefs, solves)
                    scramble = newScramble()
                }
            }
            delay(16)
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Column(
            Modifier.fillMaxSize().background(bg).padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("◇  AJ CUBING TIMER", color = fg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.weight(1f))
                Text("SETTINGS", color = fg, fontSize = 11.sp,
                    modifier = Modifier.clickable { showSettings = !showSettings }.padding(8.dp))
            }
            if (showSettings) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Dark background", color = fg)
                    Spacer(Modifier.width(8.dp))
                    Switch(checked = dark, onCheckedChange = { dark = it })
                }
            }
            Spacer(Modifier.height(28.dp))
            Text("3×3 SCRAMBLE", color = Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(scramble, color = fg, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            Spacer(Modifier.height(34.dp))
            Box(
                Modifier.fillMaxWidth().weight(1f).background(bg, RoundedCornerShape(20.dp))
                    .clickable {
                        if (running) {
                            elapsed = android.os.SystemClock.elapsedRealtime() - startedAt
                            running = false
                            solves = listOf(Solve(elapsed, scramble, System.currentTimeMillis())) + solves
                            persistSolves(prefs, solves)
                            scramble = newScramble()
                        } else if (inspection) {
                            inspection = false
                            startedAt = android.os.SystemClock.elapsedRealtime()
                            running = true
                        } else {
                            startedAt = android.os.SystemClock.elapsedRealtime()
                            running = true
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                val display = when {
                    running -> formatTime(elapsed)
                    inspection -> "${inspectSeconds}"
                    elapsed > 0L -> formatTime(elapsed)
                    else -> "0.00"
                }
                Text(display, color = fg, fontSize = 66.sp, fontWeight = FontWeight.Light,
                    fontFamily = FontFamily.Monospace, textAlign = TextAlign.Center)
            }
            Text(
                if (running) "TAP TO STOP" else "TAP TO START",
                color = Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = {
                    if (!running && !inspection) {
                        startedAt = android.os.SystemClock.elapsedRealtime()
                        inspection = true
                    }
                }, modifier = Modifier.weight(1f)) { Text("INSPECTION") }
                OutlinedButton(onClick = { scramble = newScramble() },
                    modifier = Modifier.weight(1f)) { Text("NEW SCRAMBLE") }
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("SOLVE HISTORY", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text("${solves.size} solves", color = Gray, fontSize = 11.sp)
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 210.dp)) {
                items(solves.take(30)) { solve ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(if (solve.ms < 0) "DNF" else formatTime(solve.ms),
                            color = fg, fontFamily = FontFamily.Monospace, fontSize = 18.sp)
                        Spacer(Modifier.weight(1f))
                        Text("×", color = Gray, fontSize = 20.sp,
                            modifier = Modifier.clickable {
                                solves = solves.filterNot { it.date == solve.date }
                                persistSolves(prefs, solves)
                            }.padding(horizontal = 12.dp))
                    }
                    HorizontalDivider(color = if (dark) Color.DarkGray else Color.LightGray)
                }
            }
        }
    }
}

private data class Solve(val ms: Long, val scramble: String, val date: Long)

private fun persistSolves(prefs: android.content.SharedPreferences, solves: List<Solve>) {
    val arr = JSONArray()
    solves.forEach {
        arr.put(JSONObject().put("ms", it.ms).put("scramble", it.scramble).put("date", it.date))
    }
    prefs.edit().putString("solves", arr.toString()).apply()
}

private fun formatTime(ms: Long): String {
    if (ms < 0) return "DNF"
    val centis = ms / 10
    val minutes = centis / 6000
    val seconds = (centis / 100) % 60
    val hundredths = centis % 100
    return if (minutes > 0) String.format(Locale.US, "%d:%02d.%02d", minutes, seconds, hundredths)
    else String.format(Locale.US, "%d.%02d", seconds, hundredths)
}

private fun newScramble(): String {
    val faces = listOf("R", "L", "U", "D", "F", "B")
    val suffixes = listOf("", "'", "2")
    val result = mutableListOf<String>()
    var previous = ""
    repeat(20) {
        var face: String
        do { face = faces[Random.nextInt(faces.size)] } while (face == previous)
        previous = face
        result += face + suffixes.random()
    }
    return result.joinToString(" ")
}
