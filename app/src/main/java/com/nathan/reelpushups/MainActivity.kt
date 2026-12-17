package com.nathan.reelpushups

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Pink = Color(0xFFFF2D87)
private val Violet = Color(0xFF8B5CF6)
private val Cyan = Color(0xFF00E5FF)
private val Lime = Color(0xFFB6FF3B)

class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        AlarmReceiver.schedule(this)
        setContent { App() }
    }
}

fun serviceOn(c: Context): Boolean {
    val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
    return s.contains(c.packageName)
}

@Composable
fun App() {
    val ctx = LocalContext.current
    var st by remember { mutableStateOf(Store.state(ctx)) }
    var on by remember { mutableStateOf(serviceOn(ctx)) }
    val listener = remember { SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> st = Store.state(ctx) } }
    DisposableEffect(Unit) {
        Store.prefs(ctx).registerOnSharedPreferenceChangeListener(listener)
        onDispose { Store.prefs(ctx).unregisterOnSharedPreferenceChangeListener(listener) }
    }
    LaunchedEffect(Unit) {
        while (true) { on = serviceOn(ctx); st = Store.state(ctx); kotlinx.coroutines.delay(1500) }
    }
    val progress = if (st.owed == 0) 1f else minOf(1f, st.done.toFloat() / st.owed)

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07070D), Color(0xFF1A0B2E), Color(0xFF0B1B2B))))) {
        Box(Modifier.size(320.dp).offset((-90).dp, (-60).dp).background(
            Brush.radialGradient(listOf(Pink.copy(.28f), Color.Transparent)), CircleShape))
        Box(Modifier.size(300.dp).align(Alignment.BottomEnd).offset(80.dp, 60.dp).background(
            Brush.radialGradient(listOf(Cyan.copy(.22f), Color.Transparent)), CircleShape))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text("REEL DEBT", style = TextStyle(brush = Brush.linearGradient(listOf(Pink, Violet, Cyan)),
                fontSize = 34.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp))
            Text("1 Reel = 1 Liegestütz", color = Color.White.copy(.6f), fontSize = 14.sp)
            Spacer(Modifier.height(20.dp))
            Ring(progress, st.left)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Stat("Reels heute", st.reels.toString(), Pink, Modifier.weight(1f))
                Stat("Übertrag", st.carry.toString(), Violet, Modifier.weight(1f))
                Stat("Gemacht", st.done.toString(), Lime, Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            Glass {
                Text("Liegestütze eintragen", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("+1", Cyan, Modifier.weight(1f)) { Store.addDone(ctx, 1) }
                    Pill("+5", Cyan, Modifier.weight(1f)) { Store.addDone(ctx, 5) }
                    Pill("+10", Pink, Modifier.weight(1f)) { Store.addDone(ctx, 10) }
                    Pill("−1", Color.Gray, Modifier.weight(1f)) { Store.addDone(ctx, -1) }
                }
                Spacer(Modifier.height(10.dp))
                Text(if (st.left > 0) "Was heute offen bleibt, wandert automatisch auf morgen."
                     else "Alles erledigt. Heute bist du schuldenfrei 🔥",
                    color = Color.White.copy(.55f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(16.dp))
            if (!on) {
                Glass {
                    Text("Zähler ist aus", color = Pink, fontWeight = FontWeight.Bold)
                    Text("Aktiviere „Reel Pushups“ unter Bedienungshilfen, damit die App Reels zählen kann.",
                        color = Color.White.copy(.7f), fontSize = 13.sp)
                    Spacer(Modifier.height(10.dp))
                    Pill("Einstellungen öffnen", Pink, Modifier.fillMaxWidth()) {
                        ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            val h = Store.history(ctx)
            if (h.isNotEmpty()) {
                Glass {
                    Text("Letzte Tage", color = Color.White, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    h.take(5).forEach { (d, owed, done) ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(d.drop(5), color = Color.White.copy(.6f), fontSize = 13.sp)
                            Text("$done / $owed", color = if (done >= owed) Lime else Pink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Text("Xiaomi-Tipp: Einstellungen → Apps → Reel Pushups → Autostart an, Akku „Keine Einschränkungen“.",
                color = Color.White.copy(.4f), fontSize = 11.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun Ring(progress: Float, left: Int) {
    val a by animateFloatAsState(progress, tween(900), label = "p")
    Box(Modifier.size(260.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize().padding(16.dp)) {
            val s = Stroke(26.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Color.White.copy(.08f), 0f, 360f, false, style = s)
            rotate(-90f) {
                drawArc(Brush.sweepGradient(listOf(Pink, Violet, Cyan, Pink), center), 0f, 360f * a, false, style = s)
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(left.toString(), color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Black)
            Text(if (left == 0) "geschafft" else "Liegestütze offen", color = Color.White.copy(.65f), fontSize = 14.sp)
        }
    }
}

@Composable
fun Glass(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color.White.copy(.06f))
        .border(1.dp, Color.White.copy(.14f), RoundedCornerShape(24.dp)).padding(18.dp), content = content)
}

@Composable
fun Stat(label: String, value: String, color: Color, m: Modifier) {
    Column(m.clip(RoundedCornerShape(20.dp)).background(Color.White.copy(.06f))
        .border(1.dp, color.copy(.35f), RoundedCornerShape(20.dp)).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 26.sp, fontWeight = FontWeight.Black)
        Text(label, color = Color.White.copy(.55f), fontSize = 11.sp)
    }
}

@Composable
fun Pill(text: String, color: Color, m: Modifier, onClick: () -> Unit) {
    Box(m.clip(RoundedCornerShape(16.dp)).background(color.copy(.18f))
        .border(1.dp, color.copy(.6f), RoundedCornerShape(16.dp)).clickable { onClick() }.padding(vertical = 14.dp),
        contentAlignment = Alignment.Center) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold)
    }
}
