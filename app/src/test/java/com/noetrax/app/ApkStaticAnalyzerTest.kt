package com.noetrax.app

import android.content.pm.ActivityInfo
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkStaticAnalyzerTest {
    @Test fun reportContainsIdentityPermissionsAndExportedComponents() {
        val app = ApplicationInfo().apply { flags = ApplicationInfo.FLAG_DEBUGGABLE }
        val activity = ActivityInfo().apply {
            name = "sample.MainActivity"
            exported = true
        }
        val info = PackageInfo().apply {
            packageName = "sample.test.app"
            versionName = "1.2.3"
            applicationInfo = app
            requestedPermissions = arrayOf("android.permission.CAMERA", "android.permission.INTERNET")
            activities = arrayOf(activity)
        }

        val report = ApkStaticAnalyzer.formatReport(info, 4096)

        assertTrue(report.contains("sample.test.app"))
        assertTrue(report.contains("1.2.3"))
        assertTrue(report.contains("android.permission.CAMERA"))
        assertTrue(report.contains("android.permission.INTERNET"))
        assertTrue(report.contains("sample.MainActivity"))
        assertTrue(report.contains("exported=true"))
        assertTrue(report.contains("Debuggable: true"))
        assertTrue(report.contains("لم يتم تثبيت التطبيق أو تشغيله"))
    }
}
