package com.noetrax.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ApkRiskAssessmentTest {
    @Test
    fun reportsSensitivePermissionsAndExportedComponents() {
        val findings = ApkRiskAssessment.evaluate(
            requestedPermissions = listOf(
                "android.permission.RECORD_AUDIO",
                "android.permission.CAMERA",
                "android.permission.INTERNET"
            ),
            exportedComponents = listOf("Activity: com.example.Entry"),
            debuggable = false,
            targetSdk = 35,
            allowsCleartextTraffic = false
        )

        assertTrue(findings.any { it.contains("RECORD_AUDIO") && it.contains("CAMERA") })
        assertTrue(findings.any { it.contains("مكونات Android مصدّرة") })
        assertFalse(findings.any { it.contains("debuggable=true") })
    }

    @Test
    fun reportsDebuggableCleartextAndOldTargetSdk() {
        val findings = ApkRiskAssessment.evaluate(
            requestedPermissions = emptyList(),
            exportedComponents = emptyList(),
            debuggable = true,
            targetSdk = 26,
            allowsCleartextTraffic = true
        )

        assertTrue(findings.any { it.contains("debuggable=true") })
        assertTrue(findings.any { it.contains("HTTP") })
        assertTrue(findings.any { it.contains("targetSdk") })
    }

    @Test
    fun cleanManifestSignalsDoNotClaimTheApkIsSafe() {
        val findings = ApkRiskAssessment.evaluate(
            requestedPermissions = listOf("android.permission.INTERNET"),
            exportedComponents = emptyList(),
            debuggable = false,
            targetSdk = 35,
            allowsCleartextTraffic = false
        )

        assertTrue(findings.single().contains("لا يثبت سلامة التطبيق"))
    }
}
