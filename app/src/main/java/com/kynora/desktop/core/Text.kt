package com.kynora.desktop.core

import java.text.Normalizer
import java.time.YearMonth

private val marks = Regex("\\p{Mn}+")

fun normalize(s: String) = Normalizer.normalize(s, Normalizer.Form.NFD).replace(marks, "").lowercase().trim()

/** Busca sem diferenciar acentos ou maiúsculas. */
fun matches(label: String, query: String) = normalize(label).contains(normalize(query))

/** Células do calendário (domingo primeiro); null = espaço vazio. */
fun monthCells(month: YearMonth): List<Int?> {
    val lead = month.atDay(1).dayOfWeek.value % 7
    val cells = List<Int?>(lead) { null } + (1..month.lengthOfMonth()).toList()
    return cells + List<Int?>((7 - cells.size % 7) % 7) { null }
}

fun humanSize(bytes: Long): String = when {
    bytes < 1024 -> "$bytes B"
    bytes < 1024L * 1024 -> "${bytes / 1024} KB"
    bytes < 1024L * 1024 * 1024 -> "%.1f MB".format(bytes / 1048576.0)
    else -> "%.1f GB".format(bytes / 1073741824.0)
}
