package com.noetrax.app

import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class CsvDataAnalyzerTest {
    @Test
    fun summarizesRowsMissingValuesAndNumericColumns() {
        val report = CsvDataAnalyzer.analyze(
            "name,score\nAlice,10\nBob,20\nCara,\n"
        )

        assertTrue(report.contains("عدد الصفوف: 3"))
        assertTrue(report.contains("عدد الأعمدة: 2"))
        assertTrue(report.contains("الحد الأدنى: 10.000"))
        assertTrue(report.contains("الحد الأعلى: 20.000"))
        assertTrue(report.contains("المتوسط: 15.000"))
        assertTrue(report.contains("قيم فارغة: 1"))
    }

    @Test
    fun parsesQuotedCommasEscapedQuotesAndNewlines() {
        val report = CsvDataAnalyzer.analyze(
            "name,notes\n\"Alice, A\",\"said \"\"hello\"\"\nand left\"\n"
        )

        assertTrue(report.contains("عدد الصفوف: 1"))
        assertTrue(report.contains("name"))
        assertTrue(report.contains("notes"))
    }

    @Test
    fun rejectsUnclosedQuotesAndOversizedInput() {
        assertThrows(IllegalArgumentException::class.java) {
            CsvDataAnalyzer.analyze("name,notes\nAlice,\"not closed")
        }
        assertThrows(IllegalArgumentException::class.java) {
            CsvDataAnalyzer.analyze("x".repeat(CsvDataAnalyzer.MAX_CHARS + 1))
        }
    }

    @Test
    fun rejectsMoreThanMaximumRows() {
        val csv = buildString {
            appendLine("value")
            repeat(50_001) { appendLine(it.toString()) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            CsvDataAnalyzer.analyze(csv)
        }
    }
}
