package com.noetrax.app

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import java.io.File

/**
 * Static, offline APK metadata inspection. The APK is never installed or executed.
 * This is triage metadata, not a complete malware verdict or bytecode decompiler.
 */
internal object ApkStaticAnalyzer {
    private const val MAX_APK_BYTES = 100L * 1024L * 1024L

    fun inspect(context: Context, uri: Uri): String {
        val temp = File.createTempFile("noetrax-apk-", ".apk", context.cacheDir)
        try {
            var total = 0L
            context.contentResolver.openInputStream(uri)?.use { input ->
                temp.outputStream().use { output ->
                    val buffer = ByteArray(16 * 1024)
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_APK_BYTES) { "حجم APK يتجاوز حد التحليل المحلي 100 MB" }
                        output.write(buffer, 0, count)
                    }
                }
            } ?: error("تعذر قراءة ملف APK")
            require(total > 0) { "ملف APK فارغ" }

            @Suppress("DEPRECATION")
            val info = context.packageManager.getPackageArchiveInfo(
                temp.absolutePath,
                PackageManager.GET_PERMISSIONS or
                    PackageManager.GET_ACTIVITIES or
                    PackageManager.GET_SERVICES or
                    PackageManager.GET_RECEIVERS or
                    PackageManager.GET_PROVIDERS
            ) ?: error("تعذر قراءة AndroidManifest من APK؛ قد يكون الملف تالفاً أو ليس APK صالحاً")

            return formatReport(info, total)
        } finally {
            temp.delete()
        }
    }

    internal fun formatReport(info: PackageInfo, sizeBytes: Long): String {
        val permissions = info.requestedPermissions.orEmpty().distinct().sorted()
        val components = buildList {
            info.activities.orEmpty().forEach { add("Activity: ${it.name} • exported=${it.exported}") }
            info.services.orEmpty().forEach { add("Service: ${it.name} • exported=${it.exported}") }
            info.receivers.orEmpty().forEach { add("Receiver: ${it.name} • exported=${it.exported}") }
            info.providers.orEmpty().forEach { add("Provider: ${it.name} • exported=${it.exported}") }
        }
        val appInfo = info.applicationInfo
        val appFlags = appInfo?.flags ?: 0
        val debuggable = appFlags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE != 0
        val cleartext = appFlags and android.content.pm.ApplicationInfo.FLAG_USES_CLEARTEXT_TRAFFIC != 0
        val exportedComponents = buildList {
            info.activities.orEmpty().filter { it.exported }.forEach { add("Activity: " + it.name) }
            info.services.orEmpty().filter { it.exported }.forEach { add("Service: " + it.name) }
            info.receivers.orEmpty().filter { it.exported }.forEach { add("Receiver: " + it.name) }
            info.providers.orEmpty().filter { it.exported }.forEach { add("Provider: " + it.name) }
        }
        val targetSdk = appInfo?.targetSdkVersion ?: 0
        val findings = ApkRiskAssessment.evaluate(
            requestedPermissions = permissions,
            exportedComponents = exportedComponents,
            debuggable = debuggable,
            targetSdk = targetSdk,
            allowsCleartextTraffic = cleartext
        )
        @Suppress("DEPRECATION")
        val versionCode = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else info.versionCode.toLong()
        return buildString {
            appendLine("تقرير التحليل الساكن المحلي — لم يتم تثبيت التطبيق أو تشغيله")
            appendLine("Package: ${info.packageName}")
            appendLine("Version: ${info.versionName ?: "غير محدد"} (code $versionCode)")
            appendLine("Size: $sizeBytes bytes")
            appendLine("Debuggable: $debuggable")
            appendLine("Target SDK: $targetSdk")
            appendLine("Allows cleartext traffic: $cleartext")
            appendLine()
            appendLine("Requested permissions (${permissions.size}):")
            if (permissions.isEmpty()) appendLine("لا توجد أذونات معلنة")
            permissions.forEach { appendLine("• $it") }
            appendLine()
            appendLine("Declared components (${components.size}):")
            if (components.isEmpty()) appendLine("لا توجد مكونات مقروءة")
            components.forEach { appendLine("• $it") }
            appendLine()
            appendLine("مؤشرات تستحق المراجعة (ليست حكماً بوجود برمجية خبيثة):")
            findings.forEach { appendLine("• $it") }
            appendLine()
            append("تنبيه: هذا فحص Manifest ومكونات فقط؛ لا يفك DEX ولا يحلل السلوك أو يثبت سلامة التطبيق.")
        }
    }
}
