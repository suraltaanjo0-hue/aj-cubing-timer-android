package com.ajcubingtimer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.compose.AsyncImage
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    val imageLoader = remember(context) {
        ImageLoader.Builder(context).components {
            if (android.os.Build.VERSION.SDK_INT >= 28) add(ImageDecoderDecoder.Factory())
            else add(GifDecoder.Factory())
        }.build()
    }
    var solves by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("solves", "[]"))
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    Solve(o.getLong("ms"), o.getString("scramble"), o.getLong("date"), o.optBoolean("plusTwo", false))
                }
            }.getOrDefault(emptyList())
        )
    }
    var archivedSolves by remember {
        mutableStateOf(
            runCatching {
                val arr = JSONArray(prefs.getString("archivedSolves", "[]"))
                List(arr.length()) { i ->
                    val o = arr.getJSONObject(i)
                    Solve(o.getLong("ms"), o.getString("scramble"), o.getLong("date"), o.optBoolean("plusTwo", false))
                }
            }.getOrDefault(emptyList())
        )
    }
    var showArchived by remember { mutableStateOf(false) }
    var showHistoryScreen by remember { mutableStateOf(false) }
    var scramble by remember { mutableStateOf(newScramble()) }
    var scrambleHistory by remember { mutableStateOf(prefs.getString("scrambleHistory", "").orEmpty().split("\n").filter { it.isNotBlank() }.take(10)) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var running by remember { mutableStateOf(false) }
    var startedAtNanos by remember { mutableLongStateOf(0L) }
    var inspection by remember { mutableStateOf(false) }
    var inspectSeconds by remember { mutableIntStateOf(15) }
    var showSettings by remember { mutableStateOf(false) }
    var dark by remember { mutableStateOf(false) }
    var backgroundUri by remember { mutableStateOf(prefs.getString("backgroundUri", null)) }
    var fontChoice by remember { mutableIntStateOf(prefs.getInt("fontChoice", 0)) }
    val fontFamilies = listOf(FontFamily.Monospace, FontFamily.SansSerif, FontFamily.Serif, FontFamily.Cursive, FontFamily.Default)
    val timerFont = fontFamilies[fontChoice.coerceIn(fontFamilies.indices)]
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            backgroundUri = uri.toString()
            prefs.edit().putString("backgroundUri", backgroundUri).apply()
        }
    }
    val bg = if (dark) Black else White
    val fg = if (dark) White else Black

    LaunchedEffect(running, inspection) {
        while (running || inspection) {
            withFrameNanos { frameTimeNanos ->
                // Use the frame clock timestamp so the display updates in sync with rendered frames.
                val elapsedNanos = (frameTimeNanos - startedAtNanos).coerceAtLeast(0L)
                if (running) elapsed = elapsedNanos / 1_000_000L
                if (inspection) {
                    val left = 15 - (elapsedNanos / 1_000_000_000L).toInt()
                    inspectSeconds = left.coerceAtLeast(0)
                    if (left <= 0) {
                        inspection = false
                        val saved = Solve(-1L, scramble, System.currentTimeMillis())
                        solves = listOf(saved) + solves
                        persistSolves(prefs, solves)
                        scramble = newScramble()
                    }
                }
            }
        }
    }

    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Box(Modifier.fillMaxSize().background(bg)) {
            if (backgroundUri != null) {
                AsyncImage(
                    model = backgroundUri,
                    imageLoader = imageLoader,
                    contentDescription = "Custom photo or GIF background",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(Modifier.fillMaxSize().background((if (dark) Black else White).copy(alpha = 0.05f)))
            }
            Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("◇  AJ CUBING TIMER", color = fg, fontWeight = FontWeight.Bold, fontSize = 29.sp, lineHeight = 34.sp)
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
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Background", color = fg)
                    Spacer(Modifier.weight(1f))
                    Text("CHOOSE PHOTO / GIF", color = fg, fontSize = 10.sp,
                        modifier = Modifier.clickable { imagePicker.launch(arrayOf("image/*")) }.padding(8.dp))
                    if (backgroundUri != null) {
                        Text("CLEAR", color = fg, fontSize = 10.sp,
                            modifier = Modifier.clickable {
                                backgroundUri = null
                                prefs.edit().remove("backgroundUri").apply()
                            }.padding(8.dp))
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("Timer font", color = fg)
                    Spacer(Modifier.weight(1f))
                    Text(listOf("Mono", "Sans", "Serif", "Cursive", "Default")[fontChoice], color = fg,
                        modifier = Modifier.clickable {
                            fontChoice = (fontChoice + 1) % fontFamilies.size
                            prefs.edit().putInt("fontChoice", fontChoice).apply()
                        }.padding(8.dp))
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { showHistoryScreen = false }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (!showHistoryScreen) fg else fg.copy(alpha = 0.12f), contentColor = if (!showHistoryScreen) bg else fg)) { Text("TIMER") }
                Button(onClick = { showHistoryScreen = true }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = if (showHistoryScreen) fg else fg.copy(alpha = 0.12f), contentColor = if (showHistoryScreen) bg else fg)) { Text("HISTORY") }
            }
            if (!showHistoryScreen) {
            Spacer(Modifier.height(28.dp))
            Text("3×3 SCRAMBLE", color = Gray, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text(scramble, color = fg, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier.fillMaxWidth().weight(1f)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        if (running) {
                            elapsed = (android.os.SystemClock.elapsedRealtimeNanos() - startedAtNanos).coerceAtLeast(0L) / 1_000_000L
                            running = false
                            solves = listOf(Solve(elapsed, scramble, System.currentTimeMillis())) + solves
                            persistSolves(prefs, solves)
                            scramble = newScramble()
                        } else if (inspection) {
                            inspection = false
                            startedAtNanos = android.os.SystemClock.elapsedRealtimeNanos()
                            running = true
                        } else {
                            inspectSeconds = 15
                            startedAtNanos = android.os.SystemClock.elapsedRealtimeNanos()
                            inspection = true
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
                    fontFamily = timerFont, textAlign = TextAlign.Center)
            }
            Text(
                when { running -> "TAP TO STOP"; inspection -> "TAP TO START"; else -> "TAP TO INSPECT" },
                color = Gray, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp)
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                OutlinedButton(onClick = {
                    if (!running && !inspection) {
                        scrambleHistory = (listOf(scramble) + scrambleHistory).distinct().take(10)
                        prefs.edit().putString("scrambleHistory", scrambleHistory.joinToString("\n")).apply()
                        scramble = newScramble()
                        elapsed = 0L
                    }
                }) {
                    Text("NEW SCRAMBLE", maxLines = 1, softWrap = false, fontSize = 12.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            val validTimes = solves.filter { it.ms >= 0L }.map { effectiveMs(it) }
            val bestSingle = validTimes.minOrNull()
            val bestAo5 = bestRollingAverage(solves, 5)
            val bestAo12 = bestRollingAverage(solves, 12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCell("BEST", bestSingle?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
                StatCell("BEST AO5", bestAo5?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
                StatCell("BEST AO12", bestAo12?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            val currentAo5 = rollingAverage(solves.take(5), 5)
            val currentAo12 = rollingAverage(solves.take(12), 12)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCell("AO5", currentAo5?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
                StatCell("AO12", currentAo12?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
            }
            val sessionMean = solves.filter { it.ms >= 0L }.map { effectiveMs(it) }
                .takeIf { it.isNotEmpty() }?.average()?.toLong()
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCell("SESSION MEAN", sessionMean?.let { formatTime(it) } ?: "--", fg, Gray, Modifier.weight(1f))
                StatCell("TOTAL SOLVES", solves.size.toString(), fg, Gray, Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            } else {
            Spacer(Modifier.height(20.dp))
            val visibleSolves = if (showArchived) archivedSolves else solves
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (showArchived) "ARCHIVED SOLVES" else "SOLVE HISTORY", color = fg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Spacer(Modifier.weight(1f))
                Text(if (showArchived) "ACTIVE" else "ARCHIVE", color = fg, fontSize = 11.sp,
                    modifier = Modifier.clickable { showArchived = !showArchived }.padding(8.dp))
                Text("${visibleSolves.size}", color = Gray, fontSize = 11.sp)
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 190.dp)) {
                items(visibleSolves.take(30)) { solve ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(if (solve.ms < 0) "DNF" else formatTime(effectiveMs(solve)) + if (solve.plusTwo) " (+2)" else "",
                                color = fg, fontFamily = FontFamily.Monospace, fontSize = 16.sp)
                            Spacer(Modifier.weight(1f))
                            if (!showArchived && solve.ms >= 0L) {
                                Text(if (solve.plusTwo) "UNDO +2" else "+2", color = fg, fontSize = 11.sp,
                                    modifier = Modifier.clickable {
                                        solves = solves.map { if (it.date == solve.date) it.copy(plusTwo = !it.plusTwo) else it }
                                        persistSolves(prefs, solves)
                                    }.padding(horizontal = 6.dp, vertical = 6.dp))
                            }
                            Text(if (showArchived) "RESTORE" else "ARCHIVE", color = fg, fontSize = 10.sp,
                                modifier = Modifier.clickable {
                                    if (showArchived) {
                                        archivedSolves = archivedSolves.filterNot { it.date == solve.date }
                                        solves = listOf(solve) + solves
                                    } else {
                                        solves = solves.filterNot { it.date == solve.date }
                                        archivedSolves = listOf(solve) + archivedSolves
                                    }
                                    persistSolves(prefs, solves)
                                    persistArchivedSolves(prefs, archivedSolves)
                                }.padding(horizontal = 6.dp, vertical = 6.dp))
                            Text("×", color = Gray, fontSize = 20.sp,
                                modifier = Modifier.clickable {
                                    if (showArchived) {
                                        archivedSolves = archivedSolves.filterNot { it.date == solve.date }
                                        persistArchivedSolves(prefs, archivedSolves)
                                    } else {
                                        solves = solves.filterNot { it.date == solve.date }
                                        persistSolves(prefs, solves)
                                    }
                                }.padding(horizontal = 6.dp))
                        }
                        Text("SCRAMBLE: " + solve.scramble, color = Gray, fontSize = 10.sp,
                            lineHeight = 14.sp, modifier = Modifier.fillMaxWidth().padding(top = 3.dp))
                    }
                    HorizontalDivider(color = if (dark) Color.DarkGray else Color.LightGray)
                }
            }
            }
            }
        }
    }
}

private data class Solve(val ms: Long, val scramble: String, val date: Long, val plusTwo: Boolean = false)

private fun persistSolves(prefs: android.content.SharedPreferences, solves: List<Solve>) {
    val arr = JSONArray()
    solves.forEach {
        arr.put(JSONObject().put("ms", it.ms).put("scramble", it.scramble).put("date", it.date).put("plusTwo", it.plusTwo))
    }
    prefs.edit().putString("solves", arr.toString()).apply()
}

private fun persistArchivedSolves(prefs: android.content.SharedPreferences, solves: List<Solve>) {
    val arr = JSONArray()
    solves.forEach {
        arr.put(JSONObject().put("ms", it.ms).put("scramble", it.scramble).put("date", it.date).put("plusTwo", it.plusTwo))
    }
    prefs.edit().putString("archivedSolves", arr.toString()).apply()
}

@Composable
private fun StatCell(label: String, value: String, fg: Color, muted: Color, modifier: Modifier = Modifier) {
    Column(modifier.background(if (fg == White) Color(0xFF171717) else Color(0xFFF2F2F2), RoundedCornerShape(10.dp)).padding(10.dp)) {
        Text(label, color = muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        Text(value, color = fg, fontSize = 15.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

private fun effectiveMs(solve: Solve): Long = solve.ms + if (solve.plusTwo && solve.ms >= 0L) 2000L else 0L

private fun rollingAverage(items: List<Solve>, expected: Int): Long? {
    if (items.size != expected) return null
    val values = items.map { if (it.ms < 0L) Long.MAX_VALUE else effectiveMs(it) }.sorted()
    val trimmed = values.drop(1).dropLast(1)
    if (trimmed.any { it == Long.MAX_VALUE }) return null
    return trimmed.sum() / trimmed.size
}

private fun bestRollingAverage(solves: List<Solve>, window: Int): Long? {
    if (solves.size < window) return null
    return (0..solves.size - window).mapNotNull { start ->
        rollingAverage(solves.subList(start, start + window), window)
    }.minOrNull()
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
    // Standard 3x3 face-turn notation with no consecutive turns of the same face.
    // This is a move-sequence generator, not a WCA random-state generator.
    val faces = listOf("R", "L", "U", "D", "F", "B")
    val suffixes = listOf("", "'", "2")
    val result = mutableListOf<String>()
    var previousFace = ""
    repeat(25) {
        val face = faces.filter { it != previousFace }.random()
        previousFace = face
        result += face + suffixes.random()
    }
    return result.joinToString(" ")
}
