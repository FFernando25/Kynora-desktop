package com.kynora.desktop.apps

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.matches
import com.kynora.desktop.ui.AppIcon

@Composable
fun LauncherApp(vm: DesktopViewModel) {
    var query by remember { mutableStateOf("") }
    val ids = (Apps.all.map { it.id } + vm.androidApps.map { "pkg:${it.pkg}" }).filter { matches(vm.title(it), query) }
    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(8.dp), singleLine = true, placeholder = { Text("Filtrar aplicativos") })
        LazyColumn(Modifier.weight(1f)) {
            items(ids, key = { it }) { id -> AppRow(vm, id) }
        }
    }
}

@Composable
internal fun AppRow(vm: DesktopViewModel, id: String) {
    var menu by remember { mutableStateOf(false) }
    val pkg = if (id.startsWith("pkg:")) id.removePrefix("pkg:") else null
    ListRow(
        leading = { AppIcon(vm, id, 34.dp) },
        title = vm.title(id),
        subtitle = Apps.find(id)?.description ?: pkg ?: "",
        onClick = { vm.open(id) },
        trailing = {
            Box {
                ToolButton(Icons.Filled.MoreVert, "Ações") { menu = true }
                DropdownMenu(menu, { menu = false }) {
                    @Composable
                    fun Item(label: String, action: () -> Unit) =
                        DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; action() })
                    Item(if (id in vm.pinned) "Desafixar da barra" else "Fixar na barra") { vm.togglePin(id) }
                    Item(if (id in vm.desktopIds) "Remover da área de trabalho" else "Adicionar à área de trabalho") { vm.toggleDesktop(id) }
                    if (pkg != null) {
                        Item("Informações no Android") {
                            vm.start(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg")))
                        }
                        Item("Desinstalar") { vm.start(Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))) }
                    }
                }
            }
        },
    )
}
