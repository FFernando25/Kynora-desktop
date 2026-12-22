package com.kynora.desktop

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.KeyEvent
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.graphics.drawable.toBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kynora.desktop.apps.Apps
import com.kynora.desktop.core.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class AndroidApp(val pkg: String, val label: String, val icon: ImageBitmap)

data class MenuAction(val label: String, val run: () -> Unit)

sealed interface Overlay {
    data class Start(val search: Boolean = false) : Overlay
    data object Calendar : Overlay
    data object Quick : Overlay
    data class Context(val x: Float, val y: Float, val actions: List<MenuAction>) : Overlay
}

enum class Profile(val label: String, val animationMs: Int, val description: String) {
    ECONOMY("Economia", 0, "Sem animações e sem sequência de boot."),
    BALANCED("Equilibrado", 220, "Animações suaves. Padrão."),
    PERFORMANCE("Desempenho", 110, "Animações curtas, resposta mais rápida."),
}

class DesktopViewModel(application: Application) : AndroidViewModel(application) {
    private val context: Context get() = getApplication()
    private val prefs = application.getSharedPreferences("kynora", Context.MODE_PRIVATE)
    val files = FileStore(File(application.filesDir, "kynora"))

    var wm by mutableStateOf(WmState())
        private set
    var area = Area(800f, 400f)
    var overlay by mutableStateOf<Overlay?>(null)
    var booted by mutableStateOf(false)
    var bootStep by mutableStateOf("Inicializando ambiente...")
        private set
    var bootProgress by mutableStateOf(0f)
        private set
    var sleeping by mutableStateOf(false)
    var androidApps by mutableStateOf<List<AndroidApp>>(emptyList())
        private set
    var filesVersion by mutableIntStateOf(0)
        private set
    var clipboard by mutableStateOf<Pair<File, Boolean>?>(null)

    var userName by mutableStateOf(prefs.getString("user", "Usuário") ?: "Usuário")
        private set
    var wallpaper by mutableStateOf(prefs.getString("wallpaper", "metal") ?: "metal")
        private set
    var singleTap by mutableStateOf(prefs.getBoolean("singleTap", false))
        private set
    var autoArrange by mutableStateOf(prefs.getBoolean("autoArrange", false))
        private set
    var clock24 by mutableStateOf(prefs.getBoolean("clock24", true))
        private set
    var profile by mutableStateOf(Profile.entries.firstOrNull { it.name == prefs.getString("profile", null) } ?: Profile.BALANCED)
        private set
    var desktopIds by mutableStateOf(readList("desktop", Apps.all.map { it.id }))
        private set
    var pinned by mutableStateOf(readList("pinned", listOf("files", "launcher", "settings")))
        private set
    var recent by mutableStateOf(readList("recent", emptyList()))
        private set
    var galleryUris by mutableStateOf(readList("gallery", emptyList()))
        private set
    var positionsLandscape by mutableStateOf(IconGrid.decode(prefs.getString("posLand", "") ?: ""))
        private set
    var positionsPortrait by mutableStateOf(IconGrid.decode(prefs.getString("posPort", "") ?: ""))
        private set

    val animationMs: Int get() = profile.animationMs

    init {
        viewModelScope.launch {
            val start = System.currentTimeMillis()
            step("Preparando arquivos...", 0.3f)
            withContext(Dispatchers.IO) { seedFiles() }
            step("Listando aplicativos...", 0.65f)
            androidApps = withContext(Dispatchers.IO) { loadApps() }
            step("Montando área de trabalho...", 1f)
            if (profile != Profile.ECONOMY) delay(maxOf(0L, 2400L - (System.currentTimeMillis() - start)))
            booted = true
        }
    }

    private fun step(text: String, progress: Float) {
        bootStep = text
        bootProgress = progress
    }

    private fun seedFiles() {
        val welcome = File(files.documents, "Bem-vindo.txt")
        if (!prefs.getBoolean("seeded", false)) {
            welcome.writeText("Bem-vindo ao KYNORA DESKTOP.\nEste é seu espaço de trabalho.\n")
            prefs.edit().putBoolean("seeded", true).apply()
        }
    }

    private fun loadApps(): List<AndroidApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .mapNotNull {
                runCatching {
                    AndroidApp(it.activityInfo.packageName, it.loadLabel(pm).toString(), it.loadIcon(pm).toBitmap(96, 96).asImageBitmap())
                }.getOrNull()
            }
            .sortedBy { normalize(it.label) }
    }

    fun refreshApps() {
        if (booted) viewModelScope.launch { androidApps = withContext(Dispatchers.IO) { loadApps() } }
    }

    // ---- aplicativos e janelas ----
    fun androidApp(id: String) = androidApps.firstOrNull { "pkg:${it.pkg}" == id }
    fun title(id: String) = Apps.find(id)?.title ?: androidApp(id)?.label ?: id.removePrefix("pkg:")
    fun exists(id: String) = Apps.find(id) != null || androidApp(id) != null

    fun open(id: String, arg: String? = null) {
        overlay = null
        if (id.startsWith("pkg:")) return launchAndroid(id.removePrefix("pkg:"))
        val app = Apps.find(id) ?: return
        val same = arg?.let { a -> wm.windows.lastOrNull { it.app == id && it.arg == a && !it.closing } }
        wm = if (same != null) WindowManager.focus(wm, same.id) else WindowManager.open(wm, id, area, app.single, arg)
        recent = (listOf(id) + recent).distinct().take(6)
        writeList("recent", recent)
    }

    fun openFile(f: File) {
        val ext = f.extension.lowercase()
        when {
            ext in TEXT_TYPES -> open("notepad", f.absolutePath)
            ext in IMAGE_TYPES -> open("gallery", Uri.fromFile(f).toString())
            else -> shareFile(f, Intent.ACTION_VIEW)
        }
    }

    fun shareFile(f: File, action: String = Intent.ACTION_SEND) {
        val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.files", f)
        val type = android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(f.extension.lowercase()) ?: "*/*"
        val intent = Intent(action).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (action == Intent.ACTION_SEND) intent.setType(type).putExtra(Intent.EXTRA_STREAM, uri) else intent.setDataAndType(uri, type)
        start(intent)
    }

    fun start(intent: Intent): Boolean = try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (e: ActivityNotFoundException) {
        toast("Nenhum aplicativo do Android atende essa ação")
        false
    } catch (e: SecurityException) {
        toast("O Android não permitiu essa ação")
        false
    }

    private fun launchAndroid(pkg: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent == null) toast("Aplicativo não disponível") else start(intent)
    }

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun focus(id: Int) { wm = WindowManager.focus(wm, id) }
    fun minimize(id: Int) { wm = WindowManager.minimize(wm, id) }
    fun maximize(id: Int) { wm = WindowManager.toggleMaximize(wm, id) }
    fun requestClose(id: Int) { wm = WindowManager.requestClose(wm, id) }
    fun removeWindow(id: Int) { wm = WindowManager.remove(wm, id) }
    fun move(id: Int, dx: Float, dy: Float) { wm = WindowManager.move(wm, id, dx, dy, area) }
    fun resize(id: Int, dw: Float, dh: Float) { wm = WindowManager.resize(wm, id, dw, dh, area) }
    fun drop(id: Int, x: Float, y: Float) {
        wm = if (y >= area.h - 8f) WindowManager.minimize(wm, id) else WindowManager.dropSnap(wm, id, x, y, area)
    }
    fun showDesktop() { wm = WindowManager.showDesktop(wm) }
    fun closeAll() { wm = WindowManager.closeAll(wm) }

    fun taskbarClick(app: String) {
        overlay = null
        val mine = wm.windows.filter { it.app == app && !it.closing }
        val top = wm.top
        wm = when {
            mine.isEmpty() -> return open(app)
            mine.size > 1 && top?.app == app -> WindowManager.focus(wm, mine.minBy { it.z }.id)
            else -> WindowManager.taskbarClick(wm, mine.maxBy { it.z }.id)
        }
    }

    // ---- preferências ----
    private fun readList(key: String, default: List<String>) =
        prefs.getString(key, null)?.split("\n")?.filter { it.isNotEmpty() } ?: default

    private fun writeList(key: String, list: List<String>) = prefs.edit().putString(key, list.joinToString("\n")).apply()

    fun changeUser(v: String) { userName = v.take(30); prefs.edit().putString("user", userName).apply() }
    fun changeWallpaper(v: String) { wallpaper = v; prefs.edit().putString("wallpaper", v).apply() }
    fun changeSingleTap(v: Boolean) { singleTap = v; prefs.edit().putBoolean("singleTap", v).apply() }
    fun changeAutoArrange(v: Boolean) { autoArrange = v; prefs.edit().putBoolean("autoArrange", v).apply() }
    fun changeClock24(v: Boolean) { clock24 = v; prefs.edit().putBoolean("clock24", v).apply() }
    fun changeProfile(v: Profile) { profile = v; prefs.edit().putString("profile", v.name).apply() }

    fun togglePin(id: String) {
        pinned = if (id in pinned) pinned - id else pinned + id
        writeList("pinned", pinned)
    }

    fun toggleDesktop(id: String) {
        if (id !in desktopIds && desktopIds.size >= 24) return toast("A área de trabalho está cheia")
        desktopIds = if (id in desktopIds) desktopIds - id else desktopIds + id
        writeList("desktop", desktopIds)
    }

    fun savePositions(landscape: Boolean, map: Map<String, Cell>) {
        if (landscape) positionsLandscape = map else positionsPortrait = map
        prefs.edit().putString(if (landscape) "posLand" else "posPort", IconGrid.encode(map)).apply()
    }

    /** Volta os ícones para a ordem padrão nas duas orientações. */
    fun arrangeIcons() {
        savePositions(true, emptyMap())
        savePositions(false, emptyMap())
    }

    fun addImage(uri: String) {
        galleryUris = (galleryUris + uri).distinct()
        writeList("gallery", galleryUris)
    }

    fun removeImage(uri: String) {
        galleryUris = galleryUris - uri
        writeList("gallery", galleryUris)
    }

    fun filesChanged() { filesVersion++ }

    // ---- navegação ----
    fun toggleStart(search: Boolean = false) {
        overlay = if (overlay is Overlay.Start && !search) null else Overlay.Start(search)
    }

    fun back() {
        when {
            sleeping -> sleeping = false
            overlay != null -> overlay = null
            else -> wm.top?.let { minimize(it.id) }
        }
    }

    fun restart() {
        overlay = null
        wm = WmState()
        booted = false
        viewModelScope.launch {
            step("Reiniciando interface...", 1f)
            delay(1800)
            booted = true
        }
    }

    fun shortcut(key: Int, ctrl: Boolean, alt: Boolean, meta: Boolean): Boolean {
        if (!booted) return false
        val top = wm.top
        when {
            key == KeyEvent.KEYCODE_ESCAPE && ctrl -> toggleStart()
            key == KeyEvent.KEYCODE_ESCAPE && overlay != null -> overlay = null
            key == KeyEvent.KEYCODE_TAB && (alt || ctrl) -> wm = WindowManager.cycle(wm)
            (key == KeyEvent.KEYCODE_F4 && alt) || (key == KeyEvent.KEYCODE_W && ctrl) -> top?.let { requestClose(it.id) }
            key == KeyEvent.KEYCODE_M && ctrl -> top?.let { minimize(it.id) }
            key == KeyEvent.KEYCODE_DPAD_UP && (meta || (ctrl && alt)) -> top?.let { maximize(it.id) }
            key == KeyEvent.KEYCODE_D && meta -> showDesktop()
            key == KeyEvent.KEYCODE_E && meta -> open("files")
            key == KeyEvent.KEYCODE_META_LEFT || key == KeyEvent.KEYCODE_META_RIGHT -> toggleStart()
            else -> return false
        }
        return true
    }

    companion object {
        val TEXT_TYPES = setOf("txt", "md", "json", "xml", "csv", "log", "kt", "html", "css", "js")
        val IMAGE_TYPES = setOf("png", "jpg", "jpeg", "webp", "gif", "bmp")
    }
}
