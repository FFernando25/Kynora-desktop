package com.kynora.desktop.apps

import android.os.Build
import android.os.StatFs
import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.humanSize
import com.kynora.desktop.ui.AppIcon
import com.kynora.desktop.ui.rememberBattery
import com.kynora.desktop.ui.rememberNetwork
import com.kynora.desktop.ui.rememberNow

@Composable
fun SystemApp(vm: DesktopViewModel) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(tab) {
            listOf("Tarefas", "Dispositivo", "Sobre").forEachIndexed { i, label ->
                Tab(tab == i, { tab = i }, text = { Text(label) })
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(12.dp)) {
            when (tab) {
                0 -> vm.wm.windows.filter { !it.closing }.forEach { w ->
                    key(w.id) {
                        ListRow(
                            leading = { AppIcon(vm, w.app, 30.dp) },
                            title = vm.title(w.app),
                            subtitle = if (w.minimized) "Minimizada" else "Em execução",
                            onClick = { vm.focus(w.id) },
                            trailing = { ToolButton(Icons.Filled.Close, "Encerrar") { vm.requestClose(w.id) } },
                        )
                    }
                }
                1 -> Device()
                else -> AboutKynora()
            }
        }
    }
}

@Composable
private fun Device() {
    val context = LocalContext.current.applicationContext
    rememberNow() // atualiza os valores a cada segundo
    val memory = memoryInfo(context)
    val disk = StatFs(context.filesDir.path)
    val screen = context.resources.displayMetrics
    val battery = rememberBattery()
    val up = SystemClock.elapsedRealtime() / 60000

    Info("Modelo", "${Build.MANUFACTURER} ${Build.MODEL}")
    Info("Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
    Info("Arquitetura", Build.SUPPORTED_ABIS.firstOrNull() ?: "?")
    Info("Núcleos", Runtime.getRuntime().availableProcessors().toString())
    Info("Resolução", "${screen.widthPixels} × ${screen.heightPixels} (${screen.densityDpi} dpi)")
    Info("RAM livre", "${humanSize(memory.availMem)} de ${humanSize(memory.totalMem)}")
    Info("Armazenamento livre", "${humanSize(disk.availableBytes)} de ${humanSize(disk.totalBytes)}")
    Info("Bateria", if (battery.percent < 0) "?" else "${battery.percent}%")
    Info("Rede", rememberNetwork().label)
    Info("Ligado há", "${up / 60} h ${up % 60} min")
}
