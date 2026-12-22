package com.kynora.desktop.core

data class Bounds(val x: Float, val y: Float, val w: Float, val h: Float)
data class Area(val w: Float, val h: Float)
enum class Snap { NONE, MAXIMIZED, LEFT, RIGHT }

data class Win(
    val id: Int,
    val app: String,
    val bounds: Bounds,
    val z: Int,
    val arg: String? = null,
    val minimized: Boolean = false,
    val snap: Snap = Snap.NONE,
    val closing: Boolean = false,
)

data class WmState(val windows: List<Win> = emptyList(), val nextId: Int = 1, val nextZ: Int = 1) {
    val top: Win? get() = windows.filter { !it.minimized && !it.closing }.maxByOrNull { it.z }
    fun find(id: Int) = windows.firstOrNull { it.id == id }
}

/** Regras das janelas, sem dependência do Android. Medidas em dp. */
object WindowManager {
    const val MIN_W = 260f
    const val MIN_H = 200f
    const val TITLE_H = 40f
    private const val KEEP = 80f

    fun open(s: WmState, app: String, area: Area, single: Boolean, arg: String? = null): WmState {
        val existing = s.windows.lastOrNull { it.app == app && !it.closing }
        if (existing != null && single) {
            return focus(update(s, existing.id) { it.copy(arg = arg ?: it.arg) }, existing.id)
        }
        val compact = area.w < 600f
        val w = if (compact) area.w * 0.94f else (area.w * 0.6f).coerceIn(minOf(420f, area.w), 760f)
        val h = if (compact) area.h * 0.72f else (area.h * 0.75f).coerceIn(minOf(300f, area.h), 560f)
        val step = (s.nextId - 1) % 6 * 24f
        val x = ((area.w - w) / 2f + if (compact) step / 4 else step - 48f).coerceIn(0f, maxOf(0f, area.w - w))
        val y = (if (compact) 16f + step else (area.h - h) / 3f + step).coerceIn(0f, maxOf(0f, area.h - h))
        val win = Win(s.nextId, app, Bounds(x, y, w, h), s.nextZ, arg)
        return s.copy(windows = s.windows + win, nextId = s.nextId + 1, nextZ = s.nextZ + 1)
    }

    /** Posição efetiva na tela; não altera o tamanho salvo (sobrevive à rotação e ao teclado). */
    fun frame(win: Win, area: Area): Bounds = when (win.snap) {
        Snap.MAXIMIZED -> Bounds(0f, 0f, area.w, area.h)
        Snap.LEFT -> Bounds(0f, 0f, area.w / 2f, area.h)
        Snap.RIGHT -> Bounds(area.w / 2f, 0f, area.w / 2f, area.h)
        Snap.NONE -> {
            val b = win.bounds
            val w = b.w.coerceAtMost(area.w)
            val h = b.h.coerceAtMost(area.h)
            Bounds(
                b.x.coerceIn(minOf(KEEP - w, 0f), maxOf(0f, area.w - KEEP)),
                b.y.coerceIn(0f, maxOf(0f, area.h - TITLE_H)),
                w, h,
            )
        }
    }

    fun focus(s: WmState, id: Int): WmState {
        val win = s.find(id) ?: return s
        if (!win.minimized && s.top?.id == id) return s
        return update(s, id) { it.copy(z = s.nextZ, minimized = false) }.copy(nextZ = s.nextZ + 1)
    }

    fun minimize(s: WmState, id: Int) = update(s, id) { it.copy(minimized = true) }

    fun toggleMaximize(s: WmState, id: Int) = focus(
        update(s, id) { it.copy(snap = if (it.snap == Snap.NONE) Snap.MAXIMIZED else Snap.NONE) }, id,
    )

    fun snap(s: WmState, id: Int, snap: Snap) = update(s, id) { it.copy(snap = snap) }

    fun requestClose(s: WmState, id: Int) = update(s, id) { it.copy(closing = true) }
    fun remove(s: WmState, id: Int) = s.copy(windows = s.windows.filterNot { it.id == id })

    fun move(s: WmState, id: Int, dx: Float, dy: Float, area: Area): WmState = update(s, id) { win ->
        // Arrastar uma janela encaixada a solta no tamanho original, centrada onde estava.
        val from = frame(win, area)
        val base = if (win.snap == Snap.NONE) from else {
            val w = win.bounds.w.coerceAtMost(area.w)
            Bounds(from.x + (from.w - w) / 2f, from.y, w, win.bounds.h)
        }
        val moved = win.copy(snap = Snap.NONE, bounds = base.copy(x = base.x + dx, y = base.y + dy))
        moved.copy(bounds = frame(moved, area).copy(h = win.bounds.h))
    }

    /** Chamado ao soltar a barra de título: encaixa nas bordas. */
    fun dropSnap(s: WmState, id: Int, pointerX: Float, pointerY: Float, area: Area): WmState = when {
        pointerY <= 12f -> snap(s, id, Snap.MAXIMIZED)
        pointerX <= 16f -> snap(s, id, Snap.LEFT)
        pointerX >= area.w - 16f -> snap(s, id, Snap.RIGHT)
        else -> s
    }

    fun resize(s: WmState, id: Int, dw: Float, dh: Float, area: Area): WmState = update(s, id) {
        if (it.snap != Snap.NONE) return@update it
        val f = frame(it, area)
        val maxW = maxOf(MIN_W, area.w - f.x)
        val maxH = maxOf(MIN_H, area.h - f.y)
        it.copy(bounds = f.copy(w = (f.w + dw).coerceIn(MIN_W, maxW), h = (f.h + dh).coerceIn(MIN_H, maxH)))
    }

    fun taskbarClick(s: WmState, id: Int): WmState {
        val win = s.find(id) ?: return s
        return if (!win.minimized && s.top?.id == id) minimize(s, id) else focus(s, id)
    }

    /** Alt+Tab: traz para frente a janela usada há mais tempo. */
    fun cycle(s: WmState): WmState {
        val next = s.windows.filter { !it.closing }.minByOrNull { it.z } ?: return s
        return focus(s, next.id)
    }

    fun showDesktop(s: WmState) = s.copy(windows = s.windows.map { it.copy(minimized = true) })
    fun closeAll(s: WmState) = s.copy(windows = s.windows.map { it.copy(closing = true, minimized = false) })

    private fun update(s: WmState, id: Int, f: (Win) -> Win) =
        s.copy(windows = s.windows.map { if (it.id == id) f(it) else it })
}
