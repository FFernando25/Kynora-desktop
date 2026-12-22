package com.kynora.desktop.apps

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.ui.AppTile
import com.kynora.desktop.ui.SilverDim

/** Catálogo dos apps KYNORA e atalho para a loja do Android. Não há servidor de loja próprio ainda. */
@Composable
fun StoreApp(vm: DesktopViewModel) {
    var query by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Column(Modifier.padding(10.dp)) {
                Section("Apps Android")
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, placeholder = { Text("Nome do aplicativo") })
                Button(
                    {
                        val q = Uri.encode(query.trim())
                        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$q"))
                        if (!vm.start(market)) vm.start(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=$q")))
                    },
                    enabled = query.isNotBlank(),
                ) { Text("Buscar na loja do Android") }
                Section("Catálogo KYNORA")
                Text("Já incluídos no sistema. Escolha quais ficam na área de trabalho.", color = SilverDim, fontSize = 12.sp)
            }
        }
        items(Apps.all, key = { it.id }) { app ->
            val added = app.id in vm.desktopIds
            ListRow(
                leading = { AppTile(app.icon, app.tint, 36.dp) },
                title = app.title,
                subtitle = app.description,
                onClick = { vm.open(app.id) },
                trailing = { TextButton({ vm.toggleDesktop(app.id) }) { Text(if (added) "Remover" else "Adicionar") } },
            )
        }
    }
}
