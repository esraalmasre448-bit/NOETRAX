package com.noetrax.app

/**
 * First-stage on-device command router.
 *
 * This is deliberately deterministic: it never claims that a payment was received,
 * a subscription was renewed, or a WhatsApp message was sent unless a verified
 * integration reports that result.
 */
enum class NoetraxIntent {
    OPEN_WHATSAPP,
    OPEN_SEHATI,
    NOTIFICATION_STATUS,
    WHATSAPP_REPLY,
    SHAM_CASH_CHECK,
    SUBSCRIPTION_RENEWAL,
    HELP,
    UNKNOWN
}

data class NoetraxAssistantReply(
    val intent: NoetraxIntent,
    val message: String,
    val actionLabel: String? = null
)

object NoetraxIntentEngine {
    fun respond(command: String, notificationAccessEnabled: Boolean): NoetraxAssistantReply {
        val text = command.trim().lowercase()
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")

        if (text.isBlank()) {
            return NoetraxAssistantReply(NoetraxIntent.UNKNOWN, "اكتب أمرك أولاً، وسأخبرك بوضوح إذا كانت المهمة مدعومة.")
        }

        return when {
            hasAny(text, "افتح واتساب", "افتح الواتس", "واتساب اعمال", "واتساب الأعمال") ->
                NoetraxAssistantReply(
                    NoetraxIntent.OPEN_WHATSAPP,
                    "سأفتح WhatsApp Business المثبّت على الهاتف. فتح التطبيق لا يعني أن الربط الآلي أو إرسال الرسائل أصبح مفعّلاً.",
                    "فتح WhatsApp Business"
                )

            hasAny(text, "افتح صحتي", "افتح الطريق الى صحتي", "تطبيق صحتي") ->
                NoetraxAssistantReply(
                    NoetraxIntent.OPEN_SEHATI,
                    "سأفتح تطبيق الطريق إلى صحتي إذا كان مثبتاً على هذا الجهاز.",
                    "فتح الطريق إلى صحتي"
                )

            hasAny(text, "اشعارات", "الإشعارات", "الاشعارات", "حالة التنبيهات") ->
                NoetraxAssistantReply(
                    NoetraxIntent.NOTIFICATION_STATUS,
                    if (notificationAccessEnabled)
                        "صلاحية قراءة الإشعارات مفعّلة. أستطيع عرض الإشعارات التي يسلّمها Android فعلياً، ضمن المصادر المسموح بها."
                    else
                        "صلاحية قراءة الإشعارات غير مفعّلة. فعّلها من شاشة الأمان والصلاحيات أولاً."
                )

            hasAny(text, "رد على الطبيب", "جاوب الطبيب", "رد للطبيب", "اجب الطبيب") ->
                NoetraxAssistantReply(
                    NoetraxIntent.WHATSAPP_REPLY,
                    "لم أرسل أي رسالة. الرد التلقائي على الأطباء يحتاج ربط WhatsApp Business Cloud API الرسمي والتحقق من هوية المحادثة وقواعد الرد."
                )

            hasAny(text, "شام كاش", "حواله", "حوالة", "تحقق من الدفع", "تأكد من التحويل") ->
                NoetraxAssistantReply(
                    NoetraxIntent.SHAM_CASH_CHECK,
                    "لا توجد حالياً قناة تحقق رسمية مربوطة. لن أعتبر صورة أو إشعاراً دليلاً نهائياً، ولن أؤكد استلام المال قبل التحقق من مصدر موثوق."
                )

            hasAny(text, "جدد الاشتراك", "تجديد الاشتراك", "جدد اشتراك", "اشتراك الطبيب") ->
                NoetraxAssistantReply(
                    NoetraxIntent.SUBSCRIPTION_RENEWAL,
                    "أستطيع تجهيز طلب التجديد، لكن لن أفعّل اشتراكاً قبل التحقق الموثوق من الحوالة وربط خادم صحتي. لا يوجد تجديد مالي تلقائي مفعّل الآن."
                )

            hasAny(text, "مساعدة", "شو بتعمل", "الاوامر", "الأوامر", "ساعدني") ->
                NoetraxAssistantReply(
                    NoetraxIntent.HELP,
                    "جرّب: افتح واتساب، افتح صحتي، افحص صلاحية الإشعارات، كيف أرد على الطبيب، تحقق من حوالة شام كاش، أو جهّز تجديد اشتراك."
                )

            else ->
                NoetraxAssistantReply(
                    NoetraxIntent.UNKNOWN,
                    "فهمت أنك تريد تنفيذ أمر، لكن هذا الأمر غير مدعوم بعد. اكتب «مساعدة» لعرض الأوامر المتاحة. لن أخمّن أو أنفّذ إجراءً حساساً من تلقاء نفسي."
                )
        }
    }

    private fun hasAny(text: String, vararg phrases: String): Boolean =
        phrases.any { text.contains(it) }
}
