package com.kynora.desktop.apps

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.kynora.desktop.DesktopViewModel
import com.kynora.desktop.core.Win

class AppDef(
    val id: String,
    val title: String,
    val description: String,
    val icon: ImageVector,
    val tint: Color,
    val single: Boolean,
    val content: @Composable (DesktopViewModel, Win) -> Unit,
)

/** Registro único dos aplicativos nativos. Para criar um app novo, basta uma linha aqui. */
object Apps {
    private val silver = Color(0xFFDDE2EA)

    val all: List<AppDef> by lazy {
        listOf(
            AppDef("files", "KYNORA FILES", "Gerenciador de arquivos", Icons.Filled.Folder, Color(0xFFE3D3A8), false) { vm, _ -> FilesApp(vm) },
            AppDef("settings", "KYNORA SETTINGS", "Configurações do sistema", Icons.Filled.Settings, silver, true) { vm, _ -> SettingsApp(vm) },
            AppDef("launcher", "KYNORA LAUNCHER", "Gerenciador de aplicativos", Icons.Filled.Apps, silver, true) { vm, _ -> LauncherApp(vm) },
            AppDef("boost", "KYNORA BOOST", "Otimização do ambiente", Icons.Filled.Bolt, Color(0xFFF0C27A), true) { vm, _ -> BoostApp(vm) },
            AppDef("store", "KYNORA STORE", "Loja de aplicativos", Icons.Filled.Storefront, Color(0xFFB9D4F0), true) { vm, _ -> StoreApp(vm) },
            AppDef("system", "KYNORA SYSTEM", "Informações e tarefas", Icons.Filled.Memory, Color(0xFFB8E0CC), true) { vm, _ -> SystemApp(vm) },
            AppDef("calculator", "Calculadora", "Calculadora com histórico", Icons.Filled.Calculate, silver, false) { _, _ -> CalculatorApp() },
            AppDef("notepad", "Bloco de notas", "Editor de texto com salvamento automático", Icons.Filled.EditNote, Color(0xFFCFE0F5), false) { vm, w -> NotepadApp(vm, w) },
            AppDef("gallery", "Galeria", "Visualizador de imagens", Icons.Filled.PhotoLibrary, Color(0xFFD9C8F0), true) { vm, w -> GalleryApp(vm, w) },
            AppDef("explorer", "Navegador de arquivos", "Pastas do dispositivo", Icons.Filled.TravelExplore, Color(0xFFA8D8E3), false) { vm, _ -> ExplorerApp(vm) },
        )
    }

    fun find(id: String) = all.firstOrNull { it.id == id }
}
