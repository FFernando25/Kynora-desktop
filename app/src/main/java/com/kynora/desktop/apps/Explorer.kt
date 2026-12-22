package com.kynora.desktop.apps

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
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

private data class Entry(val id: String, val name: String, val mime: String, val size: Long) {
    val isDir get() = mime == Document.MIME_TYPE_DIR
}

private fun children(context: Context, tree: Uri, parent: String): List<Entry>? = runCatching {
    val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parent)
    val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE)
    context.contentResolver.query(uri, columns, null, null, null)!!.use { c ->
        buildList { while (c.moveToNext()) add(Entry(c.getString(0), c.getString(1) ?: "?", c.getString(2) ?: "", c.getLong(3))) }
    }.sortedWith(compareBy({ !it.isDir }, { it.name.lowercase() }))
}.getOrNull()

/** Navega por uma pasta do aparelho escolhida pelo usuário (Storage Access Framework, sem permissão ampla). */
@Composable
fun ExplorerApp(vm: DesktopViewModel) {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    var tree by remember { mutableStateOf<Uri?>(context.contentResolver.persistedUriPermissions.firstOrNull { DocumentsContract.isTreeUri(it.uri) }?.uri) }
    var path by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            tree = uri
            path = emptyList()
        }
    }

    val root = tree
    Column(Modifier.fillMaxSize()) {
        Toolbar {
            ToolButton(Icons.Filled.ArrowUpward, "Pasta acima", path.isNotEmpty()) { path = path.dropLast(1) }
            TextButton({ picker.launch(null) }) { Text(if (root == null) "Escolher pasta" else "Trocar pasta") }
        }
        if (root == null) {
            Text("Escolha uma pasta do aparelho para navegar. O KYNORA só lê a pasta que você autorizar.", Modifier.padding(16.dp), color = SilverDim)
            return@Column
        }
        val current = path.lastOrNull()?.first ?: DocumentsContract.getTreeDocumentId(root)
        val entries by produceState<List<Entry>?>(emptyList(), root, current) {
            value = withContext(Dispatchers.IO) { children(context, root, current) }
        }
        Text("Dispositivo" + path.joinToString("") { " › ${it.second}" }, Modifier.padding(horizontal = 12.dp), color = SilverDim, fontSize = 11.sp)
        HorizontalDivider()
        val list = entries
        if (list == null) Text("Não foi possível ler esta pasta. Escolha-a novamente.", Modifier.padding(16.dp))
        LazyColumn(Modifier.weight(1f)) {
            items(list ?: emptyList(), key = { it.id }) { e ->
                val uri = DocumentsContract.buildDocumentUriUsingTree(root, e.id)
                ListRow(
                    leading = { Icon(if (e.isDir) Icons.Filled.Folder else Icons.Filled.InsertDriveFile, null, tint = Silver) },
                    title = e.name,
                    subtitle = if (e.isDir) "Pasta" else humanSize(e.size),
                    onClick = {
                        if (e.isDir) path = path + (e.id to e.name)
                        else vm.start(Intent(Intent.ACTION_VIEW).setDataAndType(uri, e.mime).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
                    },
                    trailing = {
                        if (!e.isDir) ToolButton(Icons.Filled.ContentCopy, "Copiar para KYNORA") {
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching {
                                        val dest = vm.files.uniqueName(vm.files.documents, e.name.replace('/', '_'))
                                        check(vm.files.validName(dest.name))
                                        context.contentResolver.openInputStream(uri)!!.use { i -> dest.outputStream().use { i.copyTo(it) } }
                                    }.isSuccess
                                }
                                vm.toast(if (ok) "Copiado para Documentos" else "Falha ao copiar")
                                vm.filesChanged()
                            }
                        }
                    },
                )
            }
        }
    }
}
