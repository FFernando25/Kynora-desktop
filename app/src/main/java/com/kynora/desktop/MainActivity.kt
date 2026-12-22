package com.kynora.desktop

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val Night = Color(0xFF08090E)
private val Panel = Color(0xFF151722)
private val Purple = Color(0xFF9B72F2)
private val Orange = Color(0xFFFF914D)
private val Silver = Color(0xFFE4E7EF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(8, 9, 14)
        window.navigationBarColor = android.graphics.Color.rgb(8, 9, 14)
        setContent { MaterialTheme { KynoraApp() } }
    }
}

@Composable
private fun KynoraApp() {
    var boot by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(5200); boot = false }
    if (boot) BootScreen() else DesktopScreen()
}

@Composable
private fun BootScreen() {
    var pulse by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { while (true) { pulse = !pulse; delay(900) } }
    val scale by animateFloatAsState(if (pulse) 1.08f else 0.94f, tween(900, easing = FastOutSlowInEasing), label = "pulse")
    val alpha by animateFloatAsState(if (pulse) 1f else 0.55f, tween(900), label = "glow")
    Box(Modifier.fillMaxSize().background(Night), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(190.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().alpha(alpha)) {
                    drawCircle(Brush.sweepGradient(listOf(Purple, Silver, Orange, Purple)), style = Stroke(3.dp.toPx(), cap = StrokeCap.Round))
                    drawCircle(Purple.copy(alpha = .16f), radius = size.minDimension * .36f)
                }
                Text("K", color = Silver, fontSize = 88.sp, fontWeight = FontWeight.Light, modifier = Modifier.padding(bottom = 8.dp))
            }
            Spacer(Modifier.height(26.dp))
            Text("KYNORA DESKTOP", color = Silver, fontSize = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 4.sp)
            Spacer(Modifier.height(12.dp))
            Text("KYNORA STUDIOS", color = Purple, fontSize = 10.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(34.dp))
            Box(Modifier.width(150.dp).height(2.dp).clip(CircleShape).background(Panel)) {
                Box(Modifier.fillMaxWidth(if (pulse) .82f else .42f).fillMaxHeight().background(Brush.horizontalGradient(listOf(Purple, Orange))))
            }
            Spacer(Modifier.height(14.dp))
            Text("Inicializando ambiente...", color = Silver.copy(alpha = .65f), fontSize = 11.sp)
        }
    }
}

@Composable
private fun DesktopScreen() {
    var startOpen by remember { mutableStateOf(false) }
    var activeApp by remember { mutableStateOf("Bem-vindo ao KYNORA DESKTOP") }
    val apps = listOf("KYNORA FILES", "KYNORA SYSTEM", "KYNORA BOOST", "Configurações")
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF111426), Night)))) {
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.fillMaxWidth().weight(1f).padding(18.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.width(76.dp), verticalArrangement = Arrangement.spacedBy(22.dp)) {
                    DesktopIcon("📁", "Arquivos") { activeApp = "KYNORA FILES" }
                    DesktopIcon("⚙", "Sistema") { activeApp = "KYNORA SYSTEM" }
                    DesktopIcon("🚀", "Boost") { activeApp = "KYNORA BOOST" }
                    DesktopIcon("▦", "Apps") { startOpen = !startOpen }
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Olá. Este é seu espaço de trabalho.", color = Silver, fontSize = 22.sp, fontWeight = FontWeight.Light)
                    Text("KYNORA DESKTOP  •  ANDROID", color = Purple, fontSize = 10.sp, letterSpacing = 2.sp)
                    Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(20.dp)).background(Color(0x551A1D2D)).border(1.dp, Color.White.copy(alpha = .08f), RoundedCornerShape(20.dp)).padding(18.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(activeApp, color = Silver, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                            Text("Seu ambiente desktop está pronto.", color = Silver.copy(alpha = .65f), fontSize = 13.sp)
                            if (activeApp.contains("BOOST")) Text("Perfis: Economia • Equilibrado • Desempenho", color = Orange, fontSize = 12.sp)
                            if (activeApp.contains("FILES")) Text("O acesso aos arquivos será configurado com permissões Android.", color = Purple, fontSize = 12.sp)
                            if (activeApp.contains("SYSTEM")) Text("Monitoramento do dispositivo: recursos iniciais em desenvolvimento.", color = Purple, fontSize = 12.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clip(RoundedCornerShape(18.dp)).background(Panel).padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("K", color = Purple, fontSize = 22.sp, fontWeight = FontWeight.Bold, modifier = Modifier.clickable { startOpen = !startOpen })
                Text("Iniciar", color = Silver, fontSize = 12.sp, modifier = Modifier.clickable { startOpen = !startOpen })
                Text("•", color = Purple)
                Text(activeApp, color = Silver.copy(alpha = .75f), fontSize = 11.sp, modifier = Modifier.weight(1f))
                Text(java.time.LocalTime.now().toString().take(5), color = Silver, fontSize = 12.sp)
            }
        }
        AnimatedVisibility(visible = startOpen, modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 72.dp)) {
            Column(Modifier.widthIn(min = 220.dp, max = 300.dp).clip(RoundedCornerShape(18.dp)).background(Panel).border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("KYNORA", color = Silver, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                apps.forEach { app -> Text(app, color = Silver, modifier = Modifier.fillMaxWidth().clickable { activeApp = app; startOpen = false }.padding(vertical = 7.dp)) }
            }
        }
    }
}

@Composable
private fun DesktopIcon(symbol: String, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(72.dp).clickable(onClick = onClick)) {
        Box(Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Panel).border(1.dp, Purple.copy(alpha = .35f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Text(symbol, color = Silver, fontSize = 23.sp)
        }
        Spacer(Modifier.height(5.dp))
        Text(label, color = Silver, fontSize = 10.sp)
    }
}
