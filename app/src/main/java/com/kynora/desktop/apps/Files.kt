package com.kynora.desktop.apps

import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.humanSize
import com.kynora.desktop.ui.Silver
import com.kynora.desktop.ui.SilverDim
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

private class NameRequest(val title: String, val initial: String, val apply: (String) -> Any?)

@Composable
fun FilesApp(vm: DesktopViewModel) {
    val store = vm.files
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var dir by remember { mutableStateOf(store.root) }
    var request by remember { mutableStateOf<NameRequest?>(null) }
    var confirmDelete by remember { mutableStateOf<File?>(null) }
    var confirmEmpty by remember { mutableStateOf(false) }
    if (!dir.isDirectory) dir = store.root
    val entries = remember(dir, vm.filesVersion) { store.list(dir) }
    val inTrash = dir.path.startsWith(store.trash.path)

    fun done(result: Any?, error: String = "Não foi possível concluir") {
        if (result == null || result == false) vm.toast(error)
        vm.filesChanged()
    }

    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val target = dir
        scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    } ?: "importado"
                    val dest = store.uniqueName(target, name.replace('/', '_').replace('\\', '_'))
                    check(store.validName(dest.name))
                    resolver.openInputStream(uri)!!.use { input -> dest.outputStream().use { input.copyTo(it) } }
                    true
                }.getOrDefault(false)
            }
            done(ok, "Falha ao importar")
        }
    }

    Column(Modifier.fillMaxSize()) {
        Toolbar {
            ToolButton(Icons.Filled.ArrowUpward, "Pasta acima", dir != store.root) { dir = dir.parentFile ?: store.root }
            ToolButton(Icons.Filled.CreateNewFolder, "Nova pasta", !inTrash) {
                request = NameRequest("Nova pasta", "Nova pasta") { store.createFolder(dir, it) }
            }
            ToolButton(Icons.Filled.NoteAdd, "Novo arquivo", !inTrash) {
                request = NameRequest("Novo arquivo", "Documento.txt") { store.createFile(dir, it) }
            }
            ToolButton(Icons.Filled.FileUpload, "Importar do dispositivo", !inTrash) { importer.launch(arrayOf("*/*")) }
            ToolButton(Icons.Filled.ContentPaste, "Colar", vm.clipboard != null && !inTrash) {
                vm.clipboard?.let { (file, move) ->
                    done(store.paste(file, dir, move))
                    if (move) vm.clipboard = null
                }
            }
            if (inTrash) TextButton({ confirmEmpty = true }) { Text("Esvaziar lixeira") }
        }
        Toolbar {
            listOf("Início" to store.root, "Documentos" to store.documents, "Imagens" to store.images, "Lixeira" to store.trash)
                .forEach { (label, target) -> TextButton({ dir = target }) { Text(label, fontSize = 12.sp) } }
        }
        Text("KYNORA" + dir.path.removePrefix(store.root.path), Modifier.padding(horizontal = 12.dp), color = SilverDim, fontSize = 11.sp)
        HorizontalDivider()
        if (entries.isEmpty()) Text("Pasta vazia", Modifier.padding(16.dp), color = SilverDim)
        LazyColumn(Modifier.weight(1f)) {
            items(entries, key = { it.path }) { f ->
                var menu by remember { mutableStateOf(false) }
                ListRow(
                    leading = { Icon(if (f.isDirectory) Icons.Filled.Folder else Icons.Filled.InsertDriveFile, null, tint = Silver) },
                    title = f.name,
                    subtitle = if (f.isDirectory) "Pasta" else humanSize(f.length()),
                    onClick = { if (f.isDirectory) dir = f else vm.openFile(f) },
                    trailing = {
                        Box {
                            ToolButton(Icons.Filled.MoreVert, "Ações") { menu = true }
                            DropdownMenu(menu, { menu = false }) {
                                @Composable
                                fun Item(label: String, action: () -> Unit) =
                                    DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; action() })
                                if (!store.isProtected(f)) {
                                    Item("Renomear") { request = NameRequest("Renomear", f.name) { store.rename(f, it) } }
                                    Item("Recortar") { vm.clipboard = f to true }
                                    Item("Excluir") { if (inTrash) confirmDelete = f else done(store.delete(f)) }
                                }
                                Item("Copiar") { vm.clipboard = f to false }
                                if (f.isFile) Item("Compartilhar") { vm.shareFile(f) }
                            }
                        }
                    },
                )
            }
        }
    }

    request?.let { r ->
        NameDialog(r.title, r.initial, { request = null }) {
            done(r.apply(it), "Nome inválido ou já em uso")
            request = null
        }
    }
    val deleting = confirmDelete
    if (deleting != null || confirmEmpty) {
        AlertDialog(
            onDismissRequest = { confirmDelete = null; confirmEmpty = false },
            title = { Text("Excluir definitivamente?") },
            text = { Text(deleting?.name ?: "Todo o conteúdo da Lixeira será apagado.") },
            confirmButton = {
                TextButton({
                    if (deleting != null) store.delete(deleting) else store.emptyTrash()
                    confirmDelete = null
                    confirmEmpty = false
                    vm.filesChanged()
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton({ confirmDelete = null; confirmEmpty = false }) { Text("Cancelar") } },
        )
    }
}
