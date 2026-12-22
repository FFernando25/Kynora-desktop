package com.kynora.desktop.core

data class Cell(val col: Int, val row: Int)

/** Grade dos ícones da área de trabalho: preenchimento por coluna, como num computador. */
object IconGrid {
    fun place(ids: List<String>, saved: Map<String, Cell>, cols: Int, rows: Int): Map<String, Cell> {
        val c = maxOf(1, cols)
        val r = maxOf(1, rows)
        val result = LinkedHashMap<String, Cell>()
        val used = HashSet<Cell>()
        ids.forEach { id ->
            val cell = saved[id]
            if (cell != null && cell.col in 0 until c && cell.row in 0 until r && used.add(cell)) result[id] = cell
        }
        var i = 0
        ids.filter { it !in result }.forEach { id ->
            var cell = Cell(i / r, i % r)
            while (cell in used) { i++; cell = Cell(i / r, i % r) }
            used.add(cell)
            result[id] = cell
        }
        return result
    }

    /** Solta um ícone numa célula; se estiver ocupada, os dois trocam de lugar. */
    fun drop(current: Map<String, Cell>, id: String, target: Cell, cols: Int, rows: Int): Map<String, Cell> {
        val from = current[id] ?: return current
        val to = Cell(target.col.coerceIn(0, maxOf(0, cols - 1)), target.row.coerceIn(0, maxOf(0, rows - 1)))
        val out = LinkedHashMap(current)
        current.entries.firstOrNull { it.value == to && it.key != id }?.let { out[it.key] = from }
        out[id] = to
        return out
    }

    fun encode(map: Map<String, Cell>) = map.entries.joinToString(";") { "${it.key}=${it.value.col},${it.value.row}" }

    fun decode(text: String): Map<String, Cell> = text.split(";").mapNotNull { part ->
        val id = part.substringBeforeLast('=', "")
        val xy = part.substringAfterLast('=').split(",")
        val col = xy.getOrNull(0)?.toIntOrNull()
        val row = xy.getOrNull(1)?.toIntOrNull()
        if (id.isEmpty() || col == null || row == null) null else id to Cell(col, row)
    }.toMap()
}
