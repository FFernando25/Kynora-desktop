package com.kynora.desktop.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.time.YearMonth

class CoreTest {
    private val area = Area(1000f, 600f)
    private fun open(s: WmState, app: String, single: Boolean = false) = WindowManager.open(s, app, area, single)

    @Test fun variasJanelasESobreposicao() {
        var s = open(open(WmState(), "a"), "b")
        assertEquals(2, s.windows.size)
        assertEquals("b", s.top!!.app)
        s = WindowManager.focus(s, 1)
        assertEquals("a", s.top!!.app)
    }

    @Test fun appUnicoNaoDuplica() {
        val s = open(open(WmState(), "a", true), "a", true)
        assertEquals(1, s.windows.size)
    }

    @Test fun minimizarRestaurarPelaBarra() {
        var s = open(WmState(), "a")
        s = WindowManager.taskbarClick(s, 1)
        assertTrue(s.find(1)!!.minimized)
        assertNull(s.top)
        s = WindowManager.taskbarClick(s, 1)
        assertFalse(s.find(1)!!.minimized)
    }

    @Test fun maximizarERestaurar() {
        var s = open(WmState(), "a")
        val before = s.find(1)!!.bounds
        s = WindowManager.toggleMaximize(s, 1)
        assertEquals(Bounds(0f, 0f, 1000f, 600f), WindowManager.frame(s.find(1)!!, area))
        s = WindowManager.toggleMaximize(s, 1)
        assertEquals(before, WindowManager.frame(s.find(1)!!, area))
    }

    @Test fun naoPerdeJanelaForaDaTela() {
        val s = WindowManager.move(open(WmState(), "a"), 1, 5000f, -5000f, area)
        val f = WindowManager.frame(s.find(1)!!, area)
        assertTrue(f.x <= 920f)
        assertEquals(0f, f.y, 0f)
    }

    @Test fun rotacaoNaoAlteraTamanhoSalvo() {
        val s = open(WmState(), "a")
        val small = WindowManager.frame(s.find(1)!!, Area(360f, 700f))
        assertTrue(small.w <= 360f)
        assertEquals(s.find(1)!!.bounds, WindowManager.frame(s.find(1)!!, area))
    }

    @Test fun redimensionarRespeitaLimites() {
        var s = WindowManager.resize(open(WmState(), "a"), 1, -9999f, -9999f, area)
        assertEquals(WindowManager.MIN_W, s.find(1)!!.bounds.w, 0f)
        s = WindowManager.resize(s, 1, 9999f, 9999f, area)
        val b = s.find(1)!!.bounds
        assertTrue(b.x + b.w <= 1000f && b.y + b.h <= 600f)
    }

    @Test fun encaixeCicloEFechamento() {
        var s = open(open(WmState(), "a"), "b")
        s = WindowManager.dropSnap(s, 2, 2f, 300f, area)
        assertEquals(Snap.LEFT, s.find(2)!!.snap)
        s = WindowManager.cycle(s)
        assertEquals("a", s.top!!.app)
        s = WindowManager.requestClose(s, 1)
        assertEquals("b", s.top!!.app)
        assertEquals(1, WindowManager.remove(s, 1).windows.size)
    }

    @Test fun gradeDeIcones() {
        val p = IconGrid.place(listOf("a", "b", "c"), mapOf("c" to Cell(0, 0), "a" to Cell(9, 9)), 4, 2)
        assertEquals(Cell(0, 0), p["c"])
        assertEquals(3, p.values.toSet().size)
        val d = IconGrid.drop(p, "c", p.getValue("a"), 4, 2)
        assertEquals(p["a"], d["c"])
        assertEquals(p["c"], d["a"])
        assertEquals(d, IconGrid.decode(IconGrid.encode(d)))
        assertTrue(IconGrid.decode("lixo;=1,2;x=a,b").isEmpty())
    }

    @Test fun calculadora() {
        assertEquals("0,3", Calculator.evaluate("0,1+0,2"))
        assertEquals("14", Calculator.evaluate("2+3×4"))
        assertEquals("20", Calculator.evaluate("(2+3)×4"))
        assertEquals("-2", Calculator.evaluate("−4÷2"))
        assertEquals("50", Calculator.evaluate("200×25%"))
        assertNull(Calculator.evaluate("1÷0"))
        assertNull(Calculator.evaluate("2+"))
        assertNull(Calculator.evaluate("(".repeat(5000)))
    }

    @Test fun arquivos() {
        val tmp = Files.createTempDirectory("kyn").toFile()
        try {
            val store = FileStore(File(tmp, "raiz"))
            val a = store.createFile(store.documents, "nota.txt", "oi")!!
            assertEquals("nota (2).txt", store.createFile(store.documents, "nota.txt")!!.name)
            assertNull(store.createFile(store.documents, "../fora.txt"))
            assertNull(store.paste(a, tmp, false))
            val dir = store.createFolder(store.documents, "pasta")!!
            assertNull(store.paste(dir, dir, false))
            assertEquals("oi", store.paste(a, dir, false)!!.readText())
            val r = store.rename(a, "novo.txt")!!
            assertTrue(store.delete(r))
            assertTrue(File(store.trash, "novo.txt").exists())
            assertTrue(store.delete(File(store.trash, "novo.txt")))
            assertFalse(store.delete(store.root))
        } finally {
            tmp.deleteRecursively()
        }
    }

    @Test fun buscaECalendario() {
        assertTrue(matches("Configurações", "configuracoes"))
        val cells = monthCells(YearMonth.of(2026, 12))
        assertEquals(0, cells.size % 7)
        assertEquals(2, cells.indexOf(1)) // 1º/12/2026 é terça
    }
}
