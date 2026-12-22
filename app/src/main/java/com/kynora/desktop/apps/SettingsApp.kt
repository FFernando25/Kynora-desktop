package com.kynora.desktop.apps

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.Profile
import com.kynora.desktop.ui.LOGO
import com.kynora.desktop.ui.rememberImage

@Composable
fun SettingsApp(vm: DesktopViewModel) {
    val context = LocalContext.current.applicationContext
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            vm.changeWallpaper(uri.toString())
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) {
        AboutKynora()
        Section("Perfil")
        OutlinedTextField(vm.userName, vm::changeUser, label = { Text("Nome do usuário") }, singleLine = true)

        Section("Papel de parede")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("metal" to "Metal", "onyx" to "Ônix", "steel" to "Aço", "logo" to "Logo oficial").forEach { (id, label) ->
                FilterChip(vm.wallpaper == id, { vm.changeWallpaper(id) }, { Text(label) })
            }
        }
        OutlinedButton({ picker.launch(arrayOf("image/*")) }) { Text("Escolher imagem do aparelho") }

        Section("Área de trabalho")
        Toggle("Abrir ícones com um toque", vm.singleTap, vm::changeSingleTap)
        Toggle("Organizar ícones automaticamente", vm.autoArrange, vm::changeAutoArrange)
        Toggle("Relógio de 24 horas", vm.clock24, vm::changeClock24)

        Section("Animações")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Profile.entries.forEach { FilterChip(vm.profile == it, { vm.changeProfile(it) }, { Text(it.label) }) }
        }

        Section("Atalhos de teclado")
        Text(
            "Ctrl+Esc: Iniciar\nCtrl+Tab: alternar janelas\nCtrl+W ou Alt+F4: fechar\nCtrl+M: minimizar\nCtrl+Alt+↑: maximizar\nEsc: fechar menu",
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun Toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 13.sp)
        Switch(value, onChange)
    }
}

/** Logo oficial completa, na proporção original. */
@Composable
internal fun AboutKynora() {
    rememberImage(LOGO)?.let {
        Image(
            it, contentDescription = "KYNORA STUDIOS", contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().aspectRatio(it.width.toFloat() / it.height),
        )
    }
    Text("KYNORA DESKTOP 2.0.0 • KYNORA STUDIOS", fontSize = 12.sp)
}
