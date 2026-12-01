package com.noetrax.app

import java.util.Locale

/**
 * Local CSV summary only. The source content is not persisted or sent to a server.
 */
internal object CsvDataAnalyzer {
    const val MAX_CHARS = 10_000_000
    private const val MAX_ROWS = 50_000
    private const val MAX_COLUMNS = 200

    fun analyze(csv: String): String {
        require(csv.isNotBlank()) { "ملف CSV فارغ." }
        require(csv.length <= MAX_CHARS) { "الملف يتجاوز حد التحليل المحلي 10 ميغابايت تقريباً." }
        val rows = parse(csv)
        require(rows.isNotEmpty()) { "لم يتم العثور على صفوف CSV." }
        val headers = rows.first().mapIndexed { index, value ->
            value.trim().ifBlank { "عمود " + (index + 1) }
        }
        require(headers.size <= MAX_COLUMNS) { "عدد الأعمدة يتجاوز الحد 200." }
        val dataRows = rows.drop(1)
        require(dataRows.size <= MAX_ROWS) { "عدد الصفوف يتجاوز الحد 50,000." }

        return buildString {
            appendLine("تقرير تحليل CSV محلي")
            appendLine("عدد الصفوف: " + dataRows.size)
            appendLine("عدد الأعمدة: " + headers.size)
            appendLine()
            headers.forEachIndexed { index, header ->
                val values = dataRows.map { row -> row.getOrElse(index) { "" }.trim() }
                val present = values.filter { it.isNotEmpty() }
                val numeric = present.mapNotNull { it.toDoubleOrNull() }
                val missing = values.size - present.size
                appendLine("[" + (index + 1) + "] " + header)
                appendLine("  قيم فارغة: " + missing)
                appendLine("  قيم فريدة: " + present.toSet().size)
                if (present.isNotEmpty() && numeric.size == present.size) {
                    appendLine("  النوع التقريبي: رقمي")
                    appendLine("  الحد الأدنى: " + format(numeric.minOrNull() ?: 0.0))
                    appendLine("  الحد الأعلى: " + format(numeric.maxOrNull() ?: 0.0))
                    appendLine("  المتوسط: " + format(numeric.average()))
                } else {
                    appendLine("  النوع التقريبي: نصي أو مختلط")
                }
                appendLine()
            }
            append("ملاحظة: هذه إحصاءات وصفية محلية وليست استنتاجاً سببياً أو تقييماً لجودة البيانات.")
        }
    }

    private fun parse(text: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var index = 0

        while (index < text.length) {
            val ch = text[index]
            if (quoted) {
                when {
                    ch == '"' && index + 1 < text.length && text[index + 1] == '"' -> {
                        cell.append('"')
                        index++
                    }
                    ch == '"' -> quoted = false
                    else -> cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> if (cell.isEmpty()) quoted = true else cell.append(ch)
                    ',' -> {
                        require(row.size < MAX_COLUMNS) { "عدد الأعمدة يتجاوز الحد 200." }
                        row.add(cell.toString())
                        cell.setLength(0)
                    }
                    '\n' -> {
                        row.add(cell.toString())
                        require(row.size <= MAX_COLUMNS) { "عدد الأعمدة يتجاوز الحد 200." }
                        rows.add(row)
                        row = mutableListOf()
                        cell.setLength(0)
                    }
                    '\r' -> {
                        if (index + 1 < text.length && text[index + 1] == '\n') index++
                        row.add(cell.toString())
                        require(row.size <= MAX_COLUMNS) { "عدد الأعمدة يتجاوز الحد 200." }
                        rows.add(row)
                        row = mutableListOf()
                        cell.setLength(0)
                    }
                    else -> cell.append(ch)
                }
            }
            index++
            require(rows.size <= MAX_ROWS + 1) { "عدد الصفوف يتجاوز الحد 50,000." }
        }

        require(!quoted) { "ملف CSV يحتوي على اقتباس غير مغلق." }
        if (cell.isNotEmpty() || row.isNotEmpty() ||
            (text.isNotEmpty() && text.last() != '\n' && text.last() != '\r')
        ) {
            row.add(cell.toString())
            require(row.size <= MAX_COLUMNS) { "عدد الأعمدة يتجاوز الحد 200." }
            rows.add(row)
        }
        return rows
    }

    private fun format(value: Double): String = String.format(Locale.US, "%.3f", value)
}
