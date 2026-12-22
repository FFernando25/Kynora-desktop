package com.kynora.desktop.apps

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.Win
import com.kynora.desktop.ui.SilverDim
import kotlinx.coroutines.delay
import java.io.File

private const val MAX_BYTES = 512 * 1024

@Composable
fun NotepadApp(vm: DesktopViewModel, win: Win) {
    val store = vm.files
    val initial = remember { win.arg?.let(::File)?.takeIf { it.isFile && store.contains(it) } }
    val tooBig = initial != null && initial.length() > MAX_BYTES
    var file by remember { mutableStateOf(if (tooBig) null else initial) }
    var text by remember { mutableStateOf(if (tooBig) "" else initial?.readText() ?: "") }
    var dirty by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf(if (tooBig) "Arquivo grande demais para este editor" else "") }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }

    fun save() {
        if (!dirty) return
        val existing = file?.takeIf { it.isFile }
        val target = existing ?: store.createFile(store.documents, file?.name ?: "Nota.txt")
        val ok = target != null && runCatching { target.writeText(text) }.isSuccess
        if (ok) {
            file = target
            dirty = false
            status = "Salvo"
            vm.filesChanged()
        } else status = "Falha ao salvar"
    }

    LaunchedEffect(text, dirty) {
        if (dirty) {
            delay(700)
            save()
        }
    }
    DisposableEffect(Unit) { onDispose { save() } }

    Column(Modifier.fillMaxSize()) {
        Toolbar {
            ToolButton(Icons.Filled.Add, "Nova nota") { save(); file = null; text = ""; status = "" }
            Box {
                ToolButton(Icons.Filled.FolderOpen, "Abrir") { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    val notes = store.documents.listFiles()?.filter { it.isFile && it.extension.lowercase() in DesktopViewModel.TEXT_TYPES && it.length() <= MAX_BYTES }
                    if (notes.isNullOrEmpty()) DropdownMenuItem(text = { Text("Nenhuma nota") }, onClick = { menu = false })
                    notes?.sortedBy { it.name }?.forEach { n ->
                        DropdownMenuItem(text = { Text(n.name) }, onClick = {
                            save()
                            file = n
                            text = n.readText()
                            status = ""
                            menu = false
                        })
                    }
                }
            }
            ToolButton(Icons.Filled.Save, "Salvar", dirty) { save() }
            ToolButton(Icons.Filled.DriveFileRenameOutline, "Renomear", file != null) { renaming = true }
            Text("${file?.name ?: "Sem título"}  $status", color = SilverDim, fontSize = 12.sp)
        }
        TextField(
            text,
            { if (it.length <= MAX_BYTES) { text = it; dirty = true; status = "" } },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            placeholder = { Text("Escreva aqui...") },
        )
        Text("${text.length} caracteres", Modifier.padding(8.dp, 2.dp), color = SilverDim, fontSize = 11.sp)
    }

    if (renaming) {
        NameDialog("Renomear", file?.name ?: "", { renaming = false }) { name ->
            save()
            val renamed = file?.let { store.rename(it, name) }
            if (renamed == null) vm.toast("Nome inválido ou já em uso") else file = renamed
            vm.filesChanged()
            renaming = false
        }
    }
}
