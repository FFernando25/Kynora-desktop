package com.kynora.desktop.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import androidx.compose.ui.zIndex
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.apps.Apps
import com.kynora.desktop.core.*

@Composable
fun WindowFrame(vm: DesktopViewModel, win: Win, area: Area) {
    val app = Apps.find(win.app) ?: return
    val frame = WindowManager.frame(win, area)
    val shown = remember { Animatable(0f) }
    val focusManager = LocalFocusManager.current
    val hidden = win.minimized || win.closing

    LaunchedEffect(win.minimized, win.closing) {
        if (hidden) focusManager.clearFocus()
        shown.animateTo(if (hidden) 0f else 1f, tween(vm.animationMs))
        if (win.closing) vm.removeWindow(win.id)
    }

    val active = vm.wm.top?.id == win.id
    val shape = RoundedCornerShape(if (win.snap == Snap.NONE) 12.dp else 0.dp)
    // Janela minimizada continua composta (mantém o conteúdo), mas sai da tela.
    val gone = win.minimized && shown.value == 0f

    Column(
        Modifier
            .zIndex(win.z.toFloat())
            .offset(x = if (gone) 20000.dp else frame.x.dp, y = frame.y.dp)
            .size(frame.w.dp, frame.h.dp)
            .graphicsLayer {
                alpha = shown.value
                scaleX = 0.9f + 0.1f * shown.value
                scaleY = scaleX
                translationY = (1f - shown.value) * 60.dp.toPx()
            }
            .shadow(if (active) 24.dp else 8.dp, shape)
            .clip(shape)
            .background(Color(0xFA11151C))
            .border(1.dp, if (active) Color(0x80C9CED6) else Stroke, shape)
            .pointerInput(win.id) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    vm.focus(win.id)
                    val onTitle = down.position.y <= WindowManager.TITLE_H.dp.toPx()
                    var dy = 0f
                    while (true) {
                        val pressed = awaitPointerEvent(PointerEventPass.Initial).changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        // Gesto: dois dedos para baixo, começando na barra de título, fecha a janela.
                        if (onTitle && pressed.size >= 2) {
                            val moves = pressed.map { it.positionChange().y }
                            dy = if (moves.any { it < -2f }) 0f else dy + moves.average().toFloat()
                        }
                        if (dy > 100.dp.toPx()) {
                            vm.requestClose(win.id)
                            break
                        }
                    }
                }
            },
    ) {
        TitleBar(vm, win, frame)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            app.content(vm, win)
            if (win.snap == Snap.NONE) ResizeHandles(vm, win.id)
        }
    }
}

@Composable
private fun TitleBar(vm: DesktopViewModel, win: Win, frame: Bounds) {
    val density = LocalDensity.current.density
    val current by rememberUpdatedState(frame)
    Row(
        Modifier.fillMaxWidth().height(WindowManager.TITLE_H.dp).background(Metal),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.weight(1f).fillMaxHeight()
                .pointerInput(win.id) { detectTapGestures(onDoubleTap = { vm.maximize(win.id) }) }
                .pointerInput(win.id) {
                    var px = 0f
                    var py = 0f
                    detectDragGestures(
                        onDragEnd = { vm.drop(win.id, px, py) },
                    ) { change, amount ->
                        change.consume()
                        px = current.x + change.position.x / density
                        py = current.y + change.position.y / density
                        vm.move(win.id, amount.x / density, amount.y / density)
                    }
                }
                .padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIcon(vm, win.app, 22.dp)
            Spacer(Modifier.width(8.dp))
            Text(vm.title(win.app), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        TitleButton(Icons.Filled.Remove, "Minimizar") { vm.minimize(win.id) }
        TitleButton(
            if (win.snap == Snap.NONE) Icons.Filled.CropSquare else Icons.Filled.FilterNone,
            if (win.snap == Snap.NONE) "Maximizar" else "Restaurar",
        ) { vm.maximize(win.id) }
        TitleButton(Icons.Filled.Close, "Fechar") { vm.requestClose(win.id) }
    }
}

@Composable
private fun TitleButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(Modifier.width(42.dp).fillMaxHeight().clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(16.dp))
    }
}

@Composable
private fun BoxScope.ResizeHandles(vm: DesktopViewModel, id: Int) {
    val density = LocalDensity.current.density
    fun Modifier.resizes(horizontal: Boolean, vertical: Boolean) = pointerInput(id) {
        detectDragGestures { change, amount ->
            change.consume()
            vm.resize(id, if (horizontal) amount.x / density else 0f, if (vertical) amount.y / density else 0f)
        }
    }
    Box(Modifier.align(Alignment.CenterEnd).width(8.dp).fillMaxHeight().resizes(true, false))
    Box(Modifier.align(Alignment.BottomCenter).height(8.dp).fillMaxWidth().resizes(false, true))
    Box(Modifier.align(Alignment.BottomEnd).size(28.dp).resizes(true, true), contentAlignment = Alignment.BottomEnd) {
        Icon(Icons.Filled.SouthEast, contentDescription = "Redimensionar", tint = SilverDim, modifier = Modifier.size(14.dp))
    }
}
