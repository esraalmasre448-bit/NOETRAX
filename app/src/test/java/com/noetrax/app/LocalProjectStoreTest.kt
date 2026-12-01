package com.noetrax.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class LocalProjectStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private fun store() = LocalProjectStore(temporaryFolder.newFolder("projects"))

    @Test
    fun createsProjectWithStarterFileAndPersistsEdits() {
        val store = store()
        val project = store.createProject("مشروعي", "Kotlin")

        assertEquals("مشروعي", store.listProjects().single().name)
        assertTrue(store.listFiles(project.id).contains("Main.kt"))
        assertTrue(store.readFile(project.id, "Main.kt").contains("Hello from RANEEMATRONIX"))

        store.saveFile(project.id, "src/Feature.kt", "fun feature() = true\n")

        assertEquals("fun feature() = true\n", store.readFile(project.id, "src/Feature.kt"))
        assertTrue(store.listFiles(project.id).contains("src/Feature.kt"))
    }

    @Test
    fun rejectsPathTraversalAndProtectedMetadata() {
        val store = store()
        val project = store.createProject("Safe", "Python")

        assertThrows(IllegalArgumentException::class.java) {
            store.saveFile(project.id, "../outside.txt", "no")
        }
        assertThrows(IllegalArgumentException::class.java) {
            store.saveFile(project.id, "/outside.txt", "no")
        }
        assertThrows(IllegalArgumentException::class.java) {
            store.saveFile(project.id, ".noetrax-project.json", "tamper")
        }
        assertFalse(temporaryFolder.root.listFiles().orEmpty().any { it.name == "outside.txt" })
    }

    @Test
    fun rejectsInvalidProjectAndOversizedSource() {
        val store = store()
        assertThrows(IllegalArgumentException::class.java) { store.createProject(" ", "Kotlin") }
        assertThrows(IllegalArgumentException::class.java) { store.createProject("Valid", "Unknown") }

        val project = store.createProject("Valid", "JavaScript")
        val tooLarge = "x".repeat(LocalProjectStore.MAX_SOURCE_FILE_BYTES + 1)
        assertThrows(IllegalArgumentException::class.java) {
            store.saveFile(project.id, "large.js", tooLarge)
        }
    }

    @Test
    fun deletesOnlyRequestedProjectFile() {
        val store = store()
        val project = store.createProject("Delete test", "HTML/CSS")
        store.saveFile(project.id, "styles.css", "body {}")
        store.deleteFile(project.id, "styles.css")

        assertFalse(store.listFiles(project.id).contains("styles.css"))
        assertTrue(store.listFiles(project.id).contains("index.html"))
    }
}
