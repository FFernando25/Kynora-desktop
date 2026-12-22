package com.kynora.desktop.ui

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.Profile
import kotlin.math.hypot

@Composable
fun KynoraRoot(vm: DesktopViewModel) {
    Box(Modifier.fillMaxSize().background(Ink)) {
        Crossfade(vm.booted, animationSpec = tween(vm.animationMs * 2), label = "boot") { booted ->
            if (booted) DesktopScreen(vm) else BootScreen(vm)
        }
        if (vm.sleeping) SleepScreen(vm)
    }
}

/** Boot: a logo oficial é revelada por um círculo; o progresso reflete o carregamento real. */
@Composable
private fun BootScreen(vm: DesktopViewModel) {
    val reveal = remember { Animatable(0f) }
    val logo = rememberImage(LOGO)
    LaunchedEffect(logo) {
        if (logo != null) reveal.animateTo(1f, tween(if (vm.profile == Profile.ECONOMY) 0 else 1600, easing = FastOutSlowInEasing))
    }
    Box(Modifier.fillMaxSize().background(Ink)) {
        logo?.let {
            Image(
                it, contentDescription = "KYNORA STUDIOS", contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().drawWithContent {
                    val r = hypot(size.width, size.height) / 2f * reveal.value
                    val circle = Path().apply { addOval(Rect(center, r)) }
                    clipPath(circle) { this@drawWithContent.drawContent() }
                },
            )
        }
        Column(
            Modifier.align(Alignment.BottomCenter).safeDrawingPadding().padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("KYNORA DESKTOP", color = Silver, letterSpacing = 4.sp, fontWeight = FontWeight.Light)
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(progress = { vm.bootProgress }, modifier = Modifier.width(200.dp), color = Silver)
            Spacer(Modifier.height(6.dp))
            Text(vm.bootStep, color = SilverDim, fontSize = 12.sp)
        }
        if (vm.bootProgress >= 1f) {
            TextButton(onClick = { vm.booted = true }, modifier = Modifier.align(Alignment.TopEnd).safeDrawingPadding()) {
                Text("Pular")
            }
        }
    }
}

@Composable
private fun SleepScreen(vm: DesktopViewModel) {
    val now = rememberNow()
    Box(
        Modifier.fillMaxSize().background(Color.Black).clickable { vm.sleeping = false },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Emblem(120.dp)
            Text(timeText(now, vm.clock24), fontSize = 44.sp, color = Silver, fontWeight = FontWeight.Thin)
            Text("Toque para voltar", color = SilverDim, fontSize = 12.sp)
        }
    }
}
