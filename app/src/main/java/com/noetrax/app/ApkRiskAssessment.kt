package com.noetrax.app

/**
 * Heuristic review notes from manifest metadata only.
 * Findings are triage signals, never a malware verdict or proof of exploitability.
 */
internal object ApkRiskAssessment {
    private val sensitivePermissions = setOf(
        "android.permission.READ_SMS",
        "android.permission.RECEIVE_SMS",
        "android.permission.SEND_SMS",
        "android.permission.READ_CALL_LOG",
        "android.permission.WRITE_CALL_LOG",
        "android.permission.READ_CONTACTS",
        "android.permission.WRITE_CONTACTS",
        "android.permission.CALL_PHONE",
        "android.permission.RECORD_AUDIO",
        "android.permission.CAMERA",
        "android.permission.ACCESS_FINE_LOCATION",
        "android.permission.ACCESS_BACKGROUND_LOCATION",
        "android.permission.READ_PHONE_STATE",
        "android.permission.READ_PHONE_NUMBERS",
        "android.permission.REQUEST_INSTALL_PACKAGES",
        "android.permission.MANAGE_EXTERNAL_STORAGE",
        "android.permission.SYSTEM_ALERT_WINDOW",
        "android.permission.QUERY_ALL_PACKAGES",
        "android.permission.BIND_ACCESSIBILITY_SERVICE",
        "android.permission.WRITE_SETTINGS"
    )

    fun evaluate(
        requestedPermissions: Collection<String>,
        exportedComponents: Collection<String>,
        debuggable: Boolean,
        targetSdk: Int,
        allowsCleartextTraffic: Boolean
    ): List<String> {
        val findings = mutableListOf<String>()
        val sensitive = requestedPermissions.filter { it in sensitivePermissions }.distinct().sorted()

        if (sensitive.isNotEmpty()) {
            findings += "صلاحيات ذات تأثير حساس معلنة: " + sensitive.joinToString(", ") +
                ". إعلان الصلاحية لا يعني أنها مُنحت أو استُخدمت."
        }
        if (exportedComponents.isNotEmpty()) {
            findings += "مكونات Android مصدّرة للمكونات الأخرى (" + exportedComponents.size +
                "): " + exportedComponents.distinct().sorted().joinToString(", ") +
                ". راجع صلاحيات الحماية وقيود الوصول لكل مكوّن."
        }
        if (debuggable) {
            findings += "التطبيق معلّم كقابل للتصحيح (debuggable=true)، وهذا غير مناسب عادةً لإصدار إنتاجي."
        }
        if (allowsCleartextTraffic) {
            findings += "إعداد التطبيق يسمح بحركة HTTP غير المشفّرة؛ راجع الحاجة والاستثناءات."
        }
        if (targetSdk in 1..27) {
            findings += "مستوى targetSdk قديم جداً ($targetSdk)؛ راجع توافق الأمان وسلوك Android الحديث."
        }
        if (findings.isEmpty()) {
            findings += "لم تُكتشف مؤشرات مراجعة من الحقول التي يفحصها هذا التقرير؛ هذا لا يثبت سلامة التطبيق."
        }
        return findings
    }
}
