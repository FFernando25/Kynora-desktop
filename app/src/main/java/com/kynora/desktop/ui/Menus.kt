package com.kynora.desktop.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.kynora.desktop.*
import com.kynora.desktop.apps.Apps
import com.kynora.desktop.core.*
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.roundToInt

/** Impede que toques em áreas vazias do painel fechem o menu. */
private fun Modifier.blockTouches() = clickable(interactionSource = null, indication = null) {}

@Composable
fun BoxScope.Overlays(vm: DesktopViewModel, width: Dp, height: Dp) {
    val overlay = vm.overlay ?: return
    Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null) { vm.overlay = null })
    when (overlay) {
        is Overlay.Start -> StartMenu(
            vm, overlay.search,
            Modifier.align(Alignment.BottomStart).padding(8.dp)
                .size(minOf(560.dp, width - 16.dp), minOf(600.dp, height - 16.dp)).glass(16.dp).blockTouches(),
        )
        Overlay.Calendar -> CalendarPanel(
            Modifier.align(Alignment.BottomEnd).padding(8.dp).width(280.dp).heightIn(max = height - 16.dp)
                .glass(16.dp).blockTouches().verticalScroll(rememberScrollState()).padding(12.dp),
        )
        Overlay.Quick -> QuickPanel(
            vm,
            Modifier.align(Alignment.BottomEnd).padding(8.dp).width(300.dp).heightIn(max = height - 16.dp)
                .glass(16.dp).blockTouches().verticalScroll(rememberScrollState()).padding(16.dp),
        )
        is Overlay.Context -> Column(
            Modifier
                // mede o menu e o mantém dentro da tela
                .layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
                    val x = overlay.x.dp.toPx().roundToInt().coerceIn(0, maxOf(0, constraints.maxWidth - p.width))
                    val y = overlay.y.dp.toPx().roundToInt().coerceIn(0, maxOf(0, constraints.maxHeight - p.height))
                    layout(constraints.maxWidth, constraints.maxHeight) { p.place(x, y) }
                }
                .width(230.dp).glass(10.dp).verticalScroll(rememberScrollState()).padding(vertical = 4.dp),
        ) {
            overlay.actions.forEach { action ->
                Text(
                    action.label, fontSize = 13.sp,
                    modifier = Modifier.fillMaxWidth().clickable { vm.overlay = null; action.run() }.padding(14.dp, 11.dp),
                )
            }
        }
    }
}

@Composable
private fun StartMenu(vm: DesktopViewModel, search: Boolean, modifier: Modifier) {
    var query by remember { mutableStateOf("") }
    var power by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(search) { if (search) focus.requestFocus() }

    val natives = Apps.all.filter { matches(it.title, query) }
    val androids = vm.androidApps.filter { matches(it.label, query) }
    val docs = remember(query, vm.filesVersion) {
        if (query.isBlank()) emptyList()
        else vm.files.documents.walkTopDown().filter { it.isFile && matches(it.name, query) }.take(8).toList()
    }

    Column(modifier) {
        Row(Modifier.padding(16.dp, 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Emblem(36.dp)
            Text("  KYNORA", letterSpacing = 4.sp, fontWeight = FontWeight.Light, fontSize = 18.sp)
        }
        OutlinedTextField(
            query, { query = it }, singleLine = true,
            placeholder = { Text("Pesquisar aplicativos e arquivos") },
            leadingIcon = { Icon(Icons.Filled.Search, null) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
        )
        LazyVerticalGrid(GridCells.Adaptive(80.dp), Modifier.weight(1f).padding(horizontal = 12.dp)) {
            if (natives.isNotEmpty()) {
                header("KYNORA")
                items(natives, key = { it.id }) { StartItem(vm, it.id) }
            }
            if (query.isBlank()) {
                val recommended = (vm.recent + listOf("files", "notepad", "gallery")).distinct().filter { vm.exists(it) }.take(4)
                header("Recomendados")
                items(recommended, key = { "r:$it" }) { StartItem(vm, it) }
            }
            if (docs.isNotEmpty()) {
                header("Arquivos")
                items(docs, key = { it.path }, span = { GridItemSpan(maxLineSpan) }) { f ->
                    Text(f.name, Modifier.fillMaxWidth().clickable { vm.openFile(f) }.padding(8.dp), fontSize = 13.sp)
                }
            }
            if (androids.isNotEmpty()) {
                header("Instalados no Android")
                items(androids, key = { "a:${it.pkg}" }) { StartItem(vm, "pkg:${it.pkg}") }
            }
            if (natives.isEmpty() && androids.isEmpty() && docs.isEmpty()) header("Nada encontrado")
        }
        if (power) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
                TextButton({ vm.overlay = null; vm.sleeping = true }) { Text("Descanso") }
                TextButton({ vm.restart() }) { Text("Reiniciar") }
                val activity = LocalContext.current as? android.app.Activity
                TextButton({ activity?.finishAndRemoveTask() }) { Text("Desligar") }
            }
        }
        Row(Modifier.fillMaxWidth().background(Metal).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable { vm.open("settings") }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Silver), contentAlignment = Alignment.Center) {
                    Text(vm.userName.take(1).uppercase(), color = Ink, fontWeight = FontWeight.Bold)
                }
                Text("  ${vm.userName}", fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton({ vm.open("files") }) { Icon(Icons.Filled.Folder, "Arquivos") }
            IconButton({ vm.open("settings") }) { Icon(Icons.Filled.Settings, "Configurações") }
            IconButton({ power = !power }) { Icon(Icons.Filled.PowerSettingsNew, "Energia") }
        }
    }
}

private fun LazyGridScope.header(title: String) {
    item(key = "h:$title", span = { GridItemSpan(maxLineSpan) }) {
        Text(title, Modifier.padding(6.dp, 14.dp, 6.dp, 6.dp), fontSize = 12.sp, color = SilverDim, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StartItem(vm: DesktopViewModel, id: String) {
    Column(
        Modifier.clip(RoundedCornerShape(8.dp)).desktopGesturesInList(
            onClick = { vm.open(id) },
            onLong = {
                vm.overlay = Overlay.Context(
                    8f, 8f,
                    listOf(
                        MenuAction("Abrir ${vm.title(id)}") { vm.open(id) },
                        MenuAction(if (id in vm.pinned) "Desafixar da barra" else "Fixar na barra") { vm.togglePin(id) },
                        MenuAction(if (id in vm.desktopIds) "Remover da área de trabalho" else "Adicionar à área de trabalho") { vm.toggleDesktop(id) },
                    ),
                )
            },
        ).padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(vm, id, 38.dp)
        Text(
            vm.title(id), fontSize = 11.sp, lineHeight = 13.sp, textAlign = TextAlign.Center,
            maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.desktopGesturesInList(onClick: () -> Unit, onLong: () -> Unit) =
    combinedClickable(onClick = onClick, onLongClick = onLong)

@Composable
private fun CalendarPanel(modifier: Modifier) {
    val now = rememberNow()
    var month by remember { mutableStateOf(YearMonth.now()) }
    val today = LocalDate.now()
    Column(modifier) {
        Text(longDateText(now), color = Silver, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(monthTitle(month), Modifier.weight(1f), fontWeight = FontWeight.Medium)
            IconButton({ month = month.minusMonths(1) }) { Icon(Icons.Filled.ChevronLeft, "Mês anterior") }
            IconButton({ month = month.plusMonths(1) }) { Icon(Icons.Filled.ChevronRight, "Próximo mês") }
        }
        Row { listOf("D", "S", "T", "Q", "Q", "S", "S").forEach { Day(it, Modifier.weight(1f), false, SilverDim) } }
        monthCells(month).chunked(7).forEach { week ->
            Row {
                week.forEach { d ->
                    val isToday = d != null && month.atDay(d) == today
                    Day(d?.toString() ?: "", Modifier.weight(1f), isToday, if (isToday) Ink else MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun Day(text: String, modifier: Modifier, highlight: Boolean, color: androidx.compose.ui.graphics.Color) {
    Box(modifier.height(30.dp), contentAlignment = Alignment.Center) {
        if (highlight) Box(Modifier.size(28.dp).clip(CircleShape).background(Silver))
        Text(text, fontSize = 12.sp, color = color)
    }
}

@Composable
private fun QuickPanel(vm: DesktopViewModel, modifier: Modifier) {
    val context = LocalContext.current
    val audio = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val max = remember { audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }
    var volume by remember { mutableFloatStateOf(audio.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()) }
    val net = rememberNetwork()
    val battery = rememberBattery()

    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Rede: ${net.label}")
        OutlinedButton({
            vm.overlay = null
            val action = if (Build.VERSION.SDK_INT >= 29) Settings.Panel.ACTION_INTERNET_CONNECTIVITY else Settings.ACTION_WIFI_SETTINGS
            vm.start(Intent(action))
        }) { Text("Abrir controles de rede do Android") }
        Text("Volume de mídia: ${(volume * 100 / maxOf(1, max)).roundToInt()}%")
        Slider(
            volume,
            { v ->
                volume = v
                runCatching { audio.setStreamVolume(AudioManager.STREAM_MUSIC, v.roundToInt(), 0) }
            },
            valueRange = 0f..max.toFloat(),
        )
        Text(
            if (battery.percent < 0) "Bateria: indisponível"
            else "Bateria: ${battery.percent}%" + if (battery.charging) " (carregando)" else "",
        )
    }
}
