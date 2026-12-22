package com.kynora.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import com.kynora.desktop.*

@Composable
fun Taskbar(vm: DesktopViewModel) {
    val wide = LocalConfiguration.current.screenWidthDp >= 600
    val now = rememberNow()
    val battery = rememberBattery()
    val net = rememberNetwork()

    Row(
        Modifier.fillMaxWidth().height(52.dp).background(Glass).border(Dp.Hairline, Stroke).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.fillMaxHeight()
                .pointerInput(Unit) { detectVerticalDragGestures { _, dy -> if (dy < -6f) vm.overlay = Overlay.Start() } }
                .clickable { vm.toggleStart() }
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Emblem(34.dp)
            if (wide) Text("Iniciar", fontSize = 13.sp, modifier = Modifier.padding(start = 6.dp))
        }
        if (wide) {
            Row(
                Modifier.padding(horizontal = 6.dp).width(170.dp).height(34.dp).clip(RoundedCornerShape(17.dp))
                    .background(Color(0x22FFFFFF)).clickable { vm.toggleStart(search = true) }.padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, null, Modifier.size(16.dp), tint = SilverDim)
                Text("  Pesquisar", fontSize = 13.sp, color = SilverDim)
            }
        } else {
            TrayButton({ vm.toggleStart(search = true) }) { Icon(Icons.Filled.Search, "Pesquisar", Modifier.size(20.dp)) }
        }

        Row(Modifier.weight(1f).fillMaxHeight().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            (vm.pinned + vm.wm.windows.filter { !it.closing }.map { it.app }).distinct().filter { vm.exists(it) }.forEach { id ->
                key(id) { TaskItem(vm, id) }
            }
        }

        TrayButton({ vm.overlay = if (vm.overlay == Overlay.Quick) null else Overlay.Quick }) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    when (net) {
                        Net.WIFI -> Icons.Filled.Wifi
                        Net.NONE -> Icons.Filled.WifiOff
                        else -> Icons.Filled.SignalCellularAlt
                    },
                    net.label, Modifier.size(16.dp),
                )
                Icon(Icons.Filled.VolumeUp, "Volume", Modifier.size(16.dp))
                Icon(if (battery.charging) Icons.Filled.BatteryChargingFull else Icons.Filled.BatteryFull, "Bateria", Modifier.size(16.dp))
                if (wide && battery.percent >= 0) Text("${battery.percent}%", fontSize = 11.sp)
            }
        }
        TrayButton({ vm.overlay = if (vm.overlay == Overlay.Calendar) null else Overlay.Calendar }) {
            Column(horizontalAlignment = Alignment.End) {
                Text(timeText(now, vm.clock24), fontSize = 12.sp, lineHeight = 14.sp, textAlign = TextAlign.End)
                if (wide) Text(shortDateText(now), fontSize = 10.sp, lineHeight = 12.sp, color = SilverDim)
            }
        }
    }
}

@Composable
private fun TrayButton(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxHeight().clip(RoundedCornerShape(8.dp)).clickable(onClick = onClick).padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun TaskItem(vm: DesktopViewModel, id: String) {
    val mine = vm.wm.windows.filter { it.app == id && !it.closing }
    val active = vm.wm.top?.app == id
    val density = LocalDensity.current.density
    var left by remember { mutableFloatStateOf(0f) }

    Box(
        Modifier.size(46.dp).padding(2.dp).clip(RoundedCornerShape(8.dp))
            .background(if (active) Color(0x33FFFFFF) else Color.Transparent)
            .onGloballyPositioned { left = it.boundsInRoot().left / density }
            .desktopGestures(
                onTap = { vm.taskbarClick(id) },
                onContext = {
                    vm.overlay = Overlay.Context(
                        left, vm.area.h,
                        buildList {
                            add(MenuAction("Abrir") { vm.open(id) })
                            add(MenuAction(if (id in vm.pinned) "Desafixar da barra" else "Fixar na barra") { vm.togglePin(id) })
                            if (mine.isNotEmpty()) add(MenuAction("Fechar") { mine.forEach { vm.requestClose(it.id) } })
                        },
                    )
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        AppIcon(vm, id, 30.dp)
        if (mine.isNotEmpty()) {
            Box(
                Modifier.align(Alignment.BottomCenter).size(if (active) 16.dp else 6.dp, 3.dp)
                    .clip(RoundedCornerShape(2.dp)).background(if (active) Color.White else SilverDim),
            )
        }
    }
}
