package com.kynora.desktop.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import com.kynora.desktop.*
import com.kynora.desktop.apps.Apps
import com.kynora.desktop.core.*
import kotlin.math.roundToInt

private val CELL_W = 84.dp
private val CELL_H = 94.dp

@Composable
fun DesktopScreen(vm: DesktopViewModel) {
    Box(Modifier.fillMaxSize().background(Ink)) {
        Wallpaper(vm.wallpaper)
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.displayCutout).imePadding()) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                val width = maxWidth
                val height = maxHeight
                val area = Area(width.value, height.value)
                SideEffect { vm.area = area }

                Background(vm)
                DateWidget(vm, Modifier.align(Alignment.TopEnd))
                DesktopIcons(vm, width, height)
                Box(Modifier.fillMaxSize().zIndex(1f)) {
                    vm.wm.windows.forEach { win -> key(win.id) { WindowFrame(vm, win, area) } }
                }
                Box(Modifier.fillMaxSize().zIndex(2f)) { Overlays(vm, width, height) }
            }
            Taskbar(vm)
        }
    }
}

@Composable
private fun Wallpaper(choice: String) {
    val brush = when (choice) {
        "metal" -> Brush.radialGradient(listOf(Color(0xFF39414D), Color(0xFF12161E), Color(0xFF05070A)), radius = 1600f)
        "onyx" -> Brush.verticalGradient(listOf(Color(0xFF15171B), Color(0xFF000000)))
        "steel" -> Brush.linearGradient(listOf(Color(0xFF0B1220), Color(0xFF3A4352), Color(0xFF0A0C10)))
        else -> null
    }
    if (brush != null) {
        Box(Modifier.fillMaxSize().background(brush))
    } else {
        rememberImage(if (choice == "logo") LOGO else choice)?.let {
            Image(it, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}

/** Fundo: toque fecha menus; toque longo ou botão direito abre o menu; dois dedos para cima abre o Iniciar. */
@Composable
private fun Background(vm: DesktopViewModel) {
    val density = LocalDensity.current.density
    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    var dy = 0f
                    while (true) {
                        val pressed = awaitPointerEvent().changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        if (pressed.size >= 2) dy += pressed.map { it.positionChange().y }.average().toFloat()
                        if (dy < -80.dp.toPx()) {
                            vm.overlay = Overlay.Start()
                            break
                        }
                    }
                }
            }
            .desktopGestures(
                onTap = { vm.overlay = null },
                onContext = { at ->
                    vm.overlay = Overlay.Context(
                        at.x / density, at.y / density,
                        listOf(
                            MenuAction("Organizar ícones") { vm.arrangeIcons() },
                            MenuAction(if (vm.autoArrange) "Desativar organização automática" else "Organizar automaticamente") {
                                vm.changeAutoArrange(!vm.autoArrange)
                            },
                            MenuAction("Personalizar papel de parede") { vm.open("settings") },
                            MenuAction("Novo documento de texto") { vm.open("notepad") },
                            MenuAction("Gerenciar aplicativos") { vm.open("launcher") },
                            MenuAction("Minimizar tudo") { vm.showDesktop() },
                        ),
                    )
                },
            ),
    )
}

@Composable
private fun DateWidget(vm: DesktopViewModel, modifier: Modifier) {
    val now = rememberNow()
    Column(modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
        Text(timeText(now, vm.clock24), fontSize = 34.sp, fontWeight = FontWeight.Thin, color = Color.White)
        Text(longDateText(now), fontSize = 12.sp, color = Silver)
    }
}

@Composable
private fun DesktopIcons(vm: DesktopViewModel, width: Dp, height: Dp) {
    val landscape = width > height
    val cols = (width / CELL_W).toInt().coerceAtLeast(1)
    val rows = (height / CELL_H).toInt().coerceAtLeast(1)
    val ids = vm.desktopIds.filter { vm.exists(it) }
    val saved = when {
        vm.autoArrange -> emptyMap()
        landscape -> vm.positionsLandscape
        else -> vm.positionsPortrait
    }
    val positions = IconGrid.place(ids, saved, cols, rows)
    var selected by remember { mutableStateOf<String?>(null) }

    ids.forEach { id ->
        key(id) {
            val cell = positions.getValue(id)
            DesktopIcon(
                vm, id, cell, selected == id,
                onSelect = { selected = id },
                onDrop = { target ->
                    if (!vm.autoArrange) vm.savePositions(landscape, IconGrid.drop(positions, id, target, cols, rows))
                },
            )
        }
    }
}

@Composable
private fun DesktopIcon(vm: DesktopViewModel, id: String, cell: Cell, selected: Boolean, onSelect: () -> Unit, onDrop: (Cell) -> Unit) {
    val density = LocalDensity.current.density
    var drag by remember { mutableStateOf(Offset.Zero) }
    var lastTap by remember { mutableLongStateOf(0L) }
    val x = CELL_W * cell.col
    val y = CELL_H * cell.row
    val drop by rememberUpdatedState(onDrop)
    val current by rememberUpdatedState(cell)

    Column(
        Modifier
            .zIndex(if (drag != Offset.Zero) 0.5f else 0f)
            .offset { IntOffset((x.toPx() + drag.x).roundToInt(), (y.toPx() + drag.y).roundToInt()) }
            .size(CELL_W, CELL_H)
            .padding(4.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) Color(0x2EFFFFFF) else Color.Transparent)
            .desktopGestures(
                onTap = {
                    vm.overlay = null
                    onSelect()
                    val now = System.currentTimeMillis()
                    if (vm.singleTap || now - lastTap < 400) vm.open(id)
                    lastTap = now
                },
                onContext = { at ->
                    onSelect()
                    vm.overlay = Overlay.Context(
                        (CELL_W * current.col).value + at.x / density,
                        (CELL_H * current.row).value + at.y / density,
                        listOf(
                            MenuAction("Abrir") { vm.open(id) },
                            MenuAction(if (id in vm.pinned) "Desafixar da barra" else "Fixar na barra") { vm.togglePin(id) },
                            MenuAction("Remover da área de trabalho") { vm.toggleDesktop(id) },
                        ),
                    )
                },
                onDrag = {
                    vm.overlay = null
                    drag += it
                },
                onDragEnd = {
                    val col = current.col + (drag.x / (CELL_W.value * density)).roundToInt()
                    val row = current.row + (drag.y / (CELL_H.value * density)).roundToInt()
                    drag = Offset.Zero
                    drop(Cell(col, row))
                },
            )
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppIcon(vm, id, 46.dp)
        Spacer(Modifier.height(4.dp))
        Text(
            vm.title(id), fontSize = 11.sp, lineHeight = 13.sp, color = Color.White,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
            style = LocalTextStyle.current.copy(shadow = Shadow(Color.Black, Offset(0f, 2f), 4f)),
        )
    }
}

/** Ícone de um app nativo ou de um app Android instalado. */
@Composable
fun AppIcon(vm: DesktopViewModel, id: String, size: Dp) {
    val native = Apps.find(id)
    if (native != null) {
        AppTile(native.icon, native.tint, size)
    } else {
        val app = vm.androidApp(id)
        if (app != null) Image(app.icon, contentDescription = null, modifier = Modifier.size(size))
        else Spacer(Modifier.size(size))
    }
}
