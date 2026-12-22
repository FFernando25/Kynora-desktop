package com.kynora.desktop.apps

import android.app.ActivityManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.Profile
import com.kynora.desktop.core.humanSize
import com.kynora.desktop.ui.SilverDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal fun memoryInfo(context: Context) = ActivityManager.MemoryInfo().also {
    (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it)
}

@Composable
fun BoostApp(vm: DesktopViewModel) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var cacheVersion by remember { mutableIntStateOf(0) }
    val memory by produceState(memoryInfo(context)) {
        while (true) {
            delay(2000)
            value = memoryInfo(context)
        }
    }
    val cache by produceState(0L, cacheVersion) {
        value = withContext(Dispatchers.IO) { context.cacheDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } }
    }
    val used = memory.totalMem - memory.availMem

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        Section("Memória do aparelho")
        LinearProgressIndicator(progress = { used.toFloat() / memory.totalMem }, modifier = Modifier.fillMaxWidth())
        Text("${humanSize(used)} em uso de ${humanSize(memory.totalMem)}", fontSize = 13.sp)

        Section("Ambiente KYNORA")
        Info("Janelas abertas", vm.wm.windows.size.toString())
        Info("Cache do KYNORA", humanSize(cache))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({
                scope.launch {
                    withContext(Dispatchers.IO) { context.cacheDir.listFiles()?.forEach { it.deleteRecursively() } }
                    cacheVersion++
                    vm.toast("Cache limpo")
                }
            }) { Text("Limpar cache") }
            OutlinedButton({ vm.closeAll() }) { Text("Fechar janelas") }
        }

        Section("Perfis")
        Profile.entries.forEach {
            Row {
                RadioButton(vm.profile == it, { vm.changeProfile(it) })
                Column(Modifier.padding(top = 4.dp)) {
                    Text(it.label)
                    Text(it.description, fontSize = 12.sp, color = SilverDim)
                }
            }
        }
        Text(
            "O Android não permite que um app libere a memória de outros apps. O BOOST atua somente no ambiente KYNORA.",
            Modifier.padding(top = 12.dp), fontSize = 11.sp, color = SilverDim,
        )
    }
}
