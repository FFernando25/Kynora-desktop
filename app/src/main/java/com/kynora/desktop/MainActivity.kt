package com.kynora.desktop

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.kynora.desktop.ui.KynoraRoot
import com.kynora.desktop.ui.KynoraTheme

class MainActivity : ComponentActivity() {
    private val vm: DesktopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = vm.back()
        })
        setContent { KynoraTheme { KynoraRoot(vm) } }
        fullScreen()
    }

    override fun onResume() {
        super.onResume()
        vm.refreshApps()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) fullScreen()
    }

    private fun fullScreen() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    /** Atalhos de teclado físico. O Android pode reservar Alt+Tab e a tecla Meta; por isso há versões com Ctrl. */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 &&
            vm.shortcut(event.keyCode, event.isCtrlPressed, event.isAltPressed, event.isMetaPressed)
        ) return true
        return super.dispatchKeyEvent(event)
    }
}
