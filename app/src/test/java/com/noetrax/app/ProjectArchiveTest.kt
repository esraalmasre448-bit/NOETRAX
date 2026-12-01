package com.noetrax.app

import java.io.ByteArrayInputStream
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ProjectArchiveTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun store() = LocalProjectStore(temporaryFolder.newFolder("projects"))

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            entries.forEach { (name, value) ->
                zip.putNextEntry(ZipEntry(name))
                zip.write(value.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    @Test
    fun exportsAndImportsProjectFilesAndLanguage() {
        val store = store()
        val original = store.createProject("Original", "Python")
        store.saveFile(original.id, "src/feature.py", "print(\"archive works\")\n")
        val output = ByteArrayOutputStream()

        store.exportProjectZip(original.id, output)
        val imported = store.importProjectZip(ByteArrayInputStream(output.toByteArray()), "Imported")

        assertEquals("Imported", imported.name)
        assertEquals("Python", imported.language)
        assertEquals(
            "print(\"archive works\")\n",
            store.readFile(imported.id, "src/feature.py")
        )
        assertTrue(store.listFiles(imported.id).contains("main.py"))
    }

    @Test
    fun rejectsZipSlipPathsWithoutCreatingAProject() {
        val store = store()
        val malicious = zip("../escape.txt" to "not allowed")

        assertThrows(IllegalArgumentException::class.java) {
            store.importProjectZip(ByteArrayInputStream(malicious), "Malicious")
        }
        assertFalse(File(temporaryFolder.root, "escape.txt").exists())
        assertTrue(store.listProjects().isEmpty())
    }

    @Test
    fun rejectsOversizedFilesAndArchivesWithoutPartialProjects() {
        val store = store()
        val malicious = zip("large.txt" to "x".repeat(LocalProjectStore.MAX_SOURCE_FILE_BYTES + 1))

        assertThrows(IllegalArgumentException::class.java) {
            store.importProjectZip(ByteArrayInputStream(malicious), "Too large")
        }
        assertTrue(store.listProjects().isEmpty())
    }
}
