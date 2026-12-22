package com.kynora.desktop.apps

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.Win
import com.kynora.desktop.ui.LOGO
import com.kynora.desktop.ui.SilverDim
import com.kynora.desktop.ui.rememberImage

@Composable
fun GalleryApp(vm: DesktopViewModel, win: Win) {
    val context = LocalContext.current.applicationContext
    var selected by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(win.arg) { if (win.arg != null) selected = win.arg }
    val local = remember(vm.filesVersion) {
        vm.files.images.listFiles()?.filter { it.extension.lowercase() in DesktopViewModel.IMAGE_TYPES }?.map { Uri.fromFile(it).toString() } ?: emptyList()
    }
    val all = listOf(LOGO) + local + vm.galleryUris

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach {
            runCatching { context.contentResolver.takePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.addImage(it.toString())
        }
    }

    val current = selected
    Column(Modifier.fillMaxSize()) {
        if (current == null) {
            Toolbar {
                ToolButton(Icons.Filled.AddPhotoAlternate, "Adicionar imagens") { picker.launch(arrayOf("image/*")) }
                Text("${all.size} imagem(ns)", color = SilverDim)
            }
            LazyVerticalGrid(GridCells.Adaptive(100.dp), Modifier.weight(1f)) {
                items(all, key = { it }) { source ->
                    Box(Modifier.padding(3.dp).aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant).clickable { selected = source }) {
                        rememberImage(source, 320)?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                    }
                }
            }
        } else {
            var scale by remember(current) { mutableFloatStateOf(1f) }
            var pan by remember(current) { mutableStateOf(Offset.Zero) }
            val index = all.indexOf(current)
            fun go(step: Int) { if (all.isNotEmpty()) selected = all[(maxOf(0, index) + step).mod(all.size)] }
            Toolbar {
                ToolButton(Icons.Filled.GridView, "Voltar à grade") { selected = null }
                ToolButton(Icons.Filled.ChevronLeft, "Anterior") { go(-1) }
                ToolButton(Icons.Filled.ChevronRight, "Próxima") { go(1) }
                ToolButton(Icons.Filled.ZoomOut, "Diminuir") { scale = (scale / 1.5f).coerceAtLeast(1f); if (scale == 1f) pan = Offset.Zero }
                ToolButton(Icons.Filled.ZoomIn, "Ampliar") { scale = (scale * 1.5f).coerceAtMost(8f) }
                ToolButton(Icons.Filled.Wallpaper, "Usar como papel de parede") {
                    vm.changeWallpaper(if (current == LOGO) "logo" else current)
                    vm.toast("Papel de parede alterado")
                }
                if (current in vm.galleryUris) ToolButton(Icons.Filled.Close, "Remover da galeria") {
                    vm.removeImage(current)
                    selected = null
                }
            }
            Box(
                Modifier.weight(1f).fillMaxWidth().clipToBounds().pointerInput(current) {
                    detectTransformGestures { _, p, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 8f)
                        pan = if (scale == 1f) Offset.Zero else pan + p
                    }
                },
                contentAlignment = Alignment.Center,
            ) {
                val image = rememberImage(current)
                if (image == null) Text("Carregando ou indisponível", color = SilverDim)
                else Image(
                    image, null, contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = pan.x
                        translationY = pan.y
                    },
                )
            }
        }
    }
}
