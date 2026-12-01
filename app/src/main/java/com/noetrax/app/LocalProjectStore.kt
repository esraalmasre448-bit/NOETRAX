package com.noetrax.app

import java.util.Properties
import java.io.File
import java.util.UUID
import java.io.InputStream
import java.io.OutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class LocalProject(
    val id: String,
    val name: String,
    val language: String,
    val createdAt: Long
)

/**
 * Private, device-local source workspace. It never executes project code.
 * All paths are canonicalized and constrained to the selected project directory.
 */
class LocalProjectStore(private val projectsDirectory: File) {
    companion object {
        const val MAX_SOURCE_FILE_BYTES = 1024 * 1024
        private const val METADATA_FILE = ".noetrax-project.json"
        private val SUPPORTED_LANGUAGES = setOf("Kotlin", "Python", "Java", "JavaScript", "HTML/CSS")
        private const val ARCHIVE_INFO_FILE = ".noetrax-archive.properties"
        private const val MAX_ARCHIVE_COMPRESSED_BYTES = 25 * 1024 * 1024
        private const val MAX_ARCHIVE_UNCOMPRESSED_BYTES = 20 * 1024 * 1024
        private const val MAX_ARCHIVE_FILES = 1000
    }

    fun createProject(name: String, language: String): LocalProject {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 60) { "اسم المشروع يجب أن يكون بين 1 و60 محرفاً." }
        require(language in SUPPORTED_LANGUAGES) { "لغة المشروع غير مدعومة." }
        check(projectsDirectory.exists() || projectsDirectory.mkdirs()) { "تعذّر إنشاء مجلد المشاريع." }

        val id = UUID.randomUUID().toString()
        val root = projectDirectory(id)
        check(root.mkdirs()) { "تعذّر إنشاء المشروع." }
        val project = LocalProject(id, cleanName, language, System.currentTimeMillis())
        try {
            val metadata = Properties().apply {
                setProperty("id", project.id)
                setProperty("name", project.name)
                setProperty("language", project.language)
                setProperty("createdAt", project.createdAt.toString())
            }
            File(root, METADATA_FILE).outputStream().use { metadata.store(it, "RANEEMATRONIX local project") }
            val starter = starterFile(language)
            saveFile(id, starter.first, starter.second)
            return project
        } catch (error: Exception) {
            root.deleteRecursively()
            throw error
        }
    }

    fun listProjects(): List<LocalProject> {
        if (!projectsDirectory.exists()) return emptyList()
        return projectsDirectory.listFiles()
            .orEmpty()
            .filter { it.isDirectory }
            .mapNotNull { directory ->
                try {
                    val metadata = File(directory, METADATA_FILE)
                    if (!metadata.isFile || metadata.length() > 16 * 1024) return@mapNotNull null
                    val properties = Properties().apply {
                        metadata.inputStream().use { load(it) }
                    }
                    val id = properties.getProperty("id") ?: return@mapNotNull null
                    if (directory.name != id || !isProjectId(id)) return@mapNotNull null
                    LocalProject(
                        id = id,
                        name = properties.getProperty("name") ?: return@mapNotNull null,
                        language = properties.getProperty("language") ?: return@mapNotNull null,
                        createdAt = properties.getProperty("createdAt")?.toLongOrNull() ?: return@mapNotNull null
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .sortedByDescending { it.createdAt }
    }

    fun listFiles(projectId: String): List<String> {
        val root = projectDirectory(projectId).canonicalFile
        if (!root.isDirectory) return emptyList()
        return root.walkTopDown()
            .maxDepth(8)
            .filter { it.isFile && it.name != METADATA_FILE }
            .map { file ->
                val canonical = file.canonicalFile
                require(canonical.path.startsWith(root.path + File.separator)) { "مسار ملف خارج المشروع." }
                canonical.relativeTo(root).invariantSeparatorsPath
            }
            .sorted()
            .toList()
    }

    fun readFile(projectId: String, relativePath: String): String {
        val file = resolveFile(projectId, relativePath)
        require(file.isFile) { "الملف غير موجود." }
        require(file.length() <= MAX_SOURCE_FILE_BYTES) { "الملف أكبر من حد القراءة البالغ 1 ميغابايت." }
        return file.readText(Charsets.UTF_8)
    }

    fun saveFile(projectId: String, relativePath: String, content: String) {
        val bytes = content.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_SOURCE_FILE_BYTES) { "حجم الملف يتجاوز 1 ميغابايت." }
        val file = resolveFile(projectId, relativePath)
        check(file.parentFile?.exists() == true || file.parentFile?.mkdirs() == true) {
            "تعذّر إنشاء مجلد الملف."
        }
        file.writeBytes(bytes)
    }

    fun deleteFile(projectId: String, relativePath: String) {
        val file = resolveFile(projectId, relativePath)
        require(file.isFile) { "الملف غير موجود." }
        check(file.delete()) { "تعذّر حذف الملف." }
    }


    fun exportProjectZip(projectId: String, output: OutputStream) {
        val project = listProjects().firstOrNull { it.id == projectId } ?: error("المشروع غير موجود.")
        val root = projectDirectory(projectId).canonicalFile
        ZipOutputStream(output.buffered()).use { zip ->
            val infoBytes = ByteArrayOutputStream().use { buffer ->
                Properties().apply {
                    setProperty("name", project.name)
                    setProperty("language", project.language)
                }.store(buffer, "RANEEMATRONIX project archive")
                buffer.toByteArray()
            }
            zip.putNextEntry(ZipEntry(ARCHIVE_INFO_FILE))
            zip.write(infoBytes)
            zip.closeEntry()

            val files = listFiles(projectId)
            require(files.size <= MAX_ARCHIVE_FILES) { "المشروع يحتوي على ملفات أكثر من حد التصدير." }
            var total = 0
            files.forEach { relative ->
                val file = File(root, relative).canonicalFile
                require(file.path.startsWith(root.path + File.separator)) { "مسار ملف خارج المشروع." }
                val bytes = file.readBytes()
                require(bytes.size <= MAX_SOURCE_FILE_BYTES) { "أحد ملفات المشروع يتجاوز 1 ميغابايت." }
                total += bytes.size
                require(total <= MAX_ARCHIVE_UNCOMPRESSED_BYTES) { "حجم المشروع يتجاوز حد التصدير 20 ميغابايت." }
                zip.putNextEntry(ZipEntry(relative))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
    }

    fun importProjectZip(input: InputStream, projectName: String): LocalProject {
        val cleanName = projectName.trim()
        require(cleanName.isNotEmpty() && cleanName.length <= 60) { "اسم المشروع يجب أن يكون بين 1 و60 محرفاً." }
        val archiveBytes = ByteArrayOutputStream().use { output ->
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                total += count
                require(total <= MAX_ARCHIVE_COMPRESSED_BYTES) { "ملف الأرشيف يتجاوز 25 ميغابايت." }
                output.write(buffer, 0, count)
            }
            output.toByteArray()
        }
        require(archiveBytes.isNotEmpty()) { "ملف الأرشيف فارغ." }

        check(projectsDirectory.exists() || projectsDirectory.mkdirs()) { "تعذّر إنشاء مجلد المشاريع." }
        val staging = File(projectsDirectory, ".archive-staging-" + UUID.randomUUID())
        check(staging.mkdirs()) { "تعذّر إنشاء مساحة الاستيراد المؤقتة." }
        var importedProject: LocalProject? = null
        try {
            val archiveInfo = Properties()
            val importedFiles = mutableSetOf<String>()
            var archiveInfoSeen = false
            var totalUncompressed = 0
            var fileCount = 0
            ZipInputStream(ByteArrayInputStream(archiveBytes)).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val cleanPath = validateArchivePath(entry.name, entry.isDirectory)
                    if (entry.isDirectory) {
                        zip.closeEntry()
                        continue
                    }
                    if (cleanPath == ARCHIVE_INFO_FILE) {
                        require(!archiveInfoSeen) { "الأرشيف يحتوي على بيانات تعريف مكررة." }
                        archiveInfoSeen = true
                        val bytes = readZipEntry(zip, MAX_SOURCE_FILE_BYTES)
                        archiveInfo.load(ByteArrayInputStream(bytes))
                    } else {
                        require(cleanPath != METADATA_FILE) { "الأرشيف يحاول استبدال بيانات المشروع الداخلية." }
                        require(importedFiles.add(cleanPath)) { "الأرشيف يحتوي على اسم ملف مكرر." }
                        fileCount++
                        require(fileCount <= MAX_ARCHIVE_FILES) { "الأرشيف يحتوي على ملفات أكثر من الحد 1000." }
                        val bytes = readZipEntry(zip, MAX_SOURCE_FILE_BYTES)
                        totalUncompressed += bytes.size
                        require(totalUncompressed <= MAX_ARCHIVE_UNCOMPRESSED_BYTES) { "المحتوى المفكوك يتجاوز حد 20 ميغابايت." }
                        val target = File(staging, cleanPath).canonicalFile
                        val stagingRoot = staging.canonicalFile
                        require(target.path.startsWith(stagingRoot.path + File.separator)) { "مسار ملف خارج مساحة الاستيراد." }
                        check(target.parentFile?.exists() == true || target.parentFile?.mkdirs() == true) {
                            "تعذّر إنشاء مجلد ملف مستورد."
                        }
                        target.writeBytes(bytes)
                    }
                    zip.closeEntry()
                }
            }
            require(fileCount > 0) { "الأرشيف لا يحتوي على ملفات مصدر." }
            val language = archiveInfo.getProperty("language")?.takeIf { it in SUPPORTED_LANGUAGES } ?: "Kotlin"
            val createdProject = createProject(cleanName, language)
            importedProject = createdProject
            importedFiles.forEach { relative ->
                val bytes = File(staging, relative).readBytes()
                saveFile(createdProject.id, relative, String(bytes, Charsets.UTF_8))
            }
            return createdProject
        } catch (error: Exception) {
            importedProject?.let { projectDirectory(it.id).deleteRecursively() }
            throw error
        } finally {
            staging.deleteRecursively()
        }
    }

    private fun readZipEntry(zip: ZipInputStream, limit: Int): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val count = zip.read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "أحد ملفات الأرشيف يتجاوز حد 1 ميغابايت." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun validateArchivePath(rawName: String, directory: Boolean): String {
        val normalized = rawName.replace(92.toChar(), '/').removeSuffix(if (directory) "/" else "")
        require(normalized.isNotBlank() && !normalized.startsWith("/") &&
            !Regex("^[A-Za-z]:").containsMatchIn(normalized)
        ) { "الأرشيف يحتوي على مسار مطلق غير مسموح." }
        val segments = normalized.split('/')
        require(segments.none { it.isBlank() || it == "." || it == ".." }) {
            "الأرشيف يحتوي على مسار انتقال غير مسموح."
        }
        return normalized
    }

    private fun resolveFile(projectId: String, relativePath: String): File {
        require(isProjectId(projectId)) { "معرّف المشروع غير صالح." }
        val cleanPath = relativePath.trim().replace('\\', '/')
        require(cleanPath.isNotEmpty() && !cleanPath.startsWith("/") && !Regex("^[A-Za-z]:").containsMatchIn(cleanPath)) {
            "مسار الملف غير صالح."
        }
        val segments = cleanPath.split('/')
        require(segments.none { it.isBlank() || it == "." || it == ".." }) { "مسار الملف يحتوي على انتقال غير مسموح." }
        require(cleanPath != METADATA_FILE) { "ملف بيانات المشروع محمي." }

        val root = projectDirectory(projectId).canonicalFile
        require(root.isDirectory) { "المشروع غير موجود." }
        val target = File(root, cleanPath).canonicalFile
        require(target.path.startsWith(root.path + File.separator)) { "محاولة الوصول خارج مجلد المشروع." }
        return target
    }

    private fun projectDirectory(id: String): File {
        require(isProjectId(id)) { "معرّف المشروع غير صالح." }
        return File(projectsDirectory, id)
    }

    private fun isProjectId(value: String): Boolean =
        runCatching { UUID.fromString(value).toString() == value }.getOrDefault(false)

    private fun starterFile(language: String): Pair<String, String> = when (language) {
        "Kotlin" -> "Main.kt" to "fun main() {\n    println(\"Hello from RANEEMATRONIX\")\n}\n"
        "Python" -> "main.py" to "def main():\n    print(\"Hello from RANEEMATRONIX\")\n\nif __name__ == \"__main__\":\n    main()\n"
        "Java" -> "Main.java" to "public class Main {\n    public static void main(String[] args) {\n        System.out.println(\"Hello from RANEEMATRONIX\");\n    }\n}\n"
        "JavaScript" -> "index.js" to "function main() {\n  console.log(\"Hello from RANEEMATRONIX\");\n}\n\nmain();\n"
        else -> "index.html" to "<!doctype html>\n<html lang=\"ar\">\n<head><meta charset=\"utf-8\"><title>RANEEMATRONIX</title></head>\n<body><h1>مشروعي الأول</h1></body>\n</html>\n"
    }
}
