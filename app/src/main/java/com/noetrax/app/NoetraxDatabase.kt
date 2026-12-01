package com.noetrax.app

import com.google.android.gms.tasks.Task
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions

/**
 * Owner-scoped Firestore data layer.
 *
 * All paths are derived from the authenticated Firebase UID. Callers never supply a UID.
 * Provider secrets, passwords, recovery phrases and raw vault keys must never be written here.
 */
class NoetraxDatabase(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    private val uid: String
        get() = requireNotNull(auth.currentUser?.uid) { "يجب تسجيل دخول المالك أولاً" }

    private fun root() = db.collection("users").document(uid)
    private fun collection(name: String) = root().collection(name)

    fun saveProfile(displayName: String, locale: String, preferences: Map<String, Any?> = emptyMap()): Task<Void> {
        val data = mapOf(
            "displayName" to displayName,
            "locale" to locale,
            "preferences" to preferences,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return root().set(data, SetOptions.merge())
    }

    fun createTask(
        title: String,
        objective: String,
        agentId: String,
        agentVersion: String,
        scope: Map<String, Any?>,
        inputRefs: List<String> = emptyList(),
        requiresApproval: Boolean = true
    ): Task<DocumentReference> {
        val ref = collection("tasks").document()
        val status = if (requiresApproval) "AWAITING_APPROVAL" else "QUEUED"
        val data = mapOf(
            "title" to title,
            "objective" to objective,
            "agentId" to agentId,
            "agentVersion" to agentVersion,
            "status" to status,
            "scope" to scope,
            "inputRefs" to inputRefs,
            "idempotencyKey" to ref.id,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val eventRef = ref.collection("events").document()
        val batch = db.batch()
        batch.set(ref, data)
        batch.set(eventRef, mapOf(
            "type" to "CREATED",
            "message" to "تم إنشاء المهمة",
            "toStatus" to status,
            "createdAt" to FieldValue.serverTimestamp(),
            "traceId" to ref.id
        ))
        if (requiresApproval) {
            val approvalRef = collection("approvals").document(ref.id)
            batch.set(approvalRef, mapOf(
                "taskId" to ref.id,
                "actionSummary" to title.take(500),
                "targetSummary" to objective.take(500),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            ))
        }
        return batch.commit().continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ المهمة وسجلها وطلب الموافقة")
            ref
        }
    }

    fun updateTaskStatus(taskId: String, status: String, summary: String? = null, errorCode: String? = null): Task<Void> {
        val allowed = setOf("DRAFT", "VALIDATING", "AWAITING_APPROVAL", "QUEUED", "RUNNING", "VERIFYING", "SUCCEEDED", "FAILED", "CANCELLED")
        require(status in allowed) { "حالة المهمة غير صالحة" }
        val taskRef = collection("tasks").document(taskId)
        val eventRef = taskRef.collection("events").document()
        return db.runTransaction { transaction ->
            val snapshot = transaction.get(taskRef)
            check(snapshot.exists()) { "المهمة غير موجودة" }
            val previousStatus = requireNotNull(snapshot.getString("status")) { "المهمة بلا حالة محفوظة" }
            TaskStateMachine.requireTransition(previousStatus, status)
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (summary != null) update["summary"] = summary
            if (errorCode != null) update["errorCode"] = errorCode
            if (status in setOf("SUCCEEDED", "FAILED", "CANCELLED")) {
                update["finishedAt"] = FieldValue.serverTimestamp()
            }
            transaction.update(taskRef, update)
            val event = mutableMapOf<String, Any>(
                "type" to "STATUS_CHANGED",
                "message" to (summary ?: "تم تحديث حالة المهمة"),
                "toStatus" to status,
                "createdAt" to FieldValue.serverTimestamp(),
                "traceId" to taskId
            )
            if (previousStatus != null) event["fromStatus"] = previousStatus
            if (errorCode != null) event["errorCode"] = errorCode
            transaction.set(eventRef, event)
            null
        }
    }
    fun appendTaskEvent(taskId: String, type: String, fromStatus: String?, toStatus: String?, message: String): Task<DocumentReference> {
        val data = mutableMapOf<String, Any>(
            "type" to type,
            "message" to message,
            "createdAt" to FieldValue.serverTimestamp(),
            "traceId" to taskId
        )
        if (fromStatus != null) data["fromStatus"] = fromStatus
        if (toStatus != null) data["toStatus"] = toStatus
        return collection("tasks").document(taskId).collection("events").add(data)
    }

    fun saveProject(projectId: String?, name: String, platform: String, status: String, artifactRefs: List<String> = emptyList()): Task<DocumentReference> {
        val ref = projectId?.let { collection("projects").document(it) } ?: collection("projects").document()
        return ref.set(
            mapOf(
                "name" to name,
                "platform" to platform,
                "status" to status,
                "artifactRefs" to artifactRefs,
                "updatedAt" to FieldValue.serverTimestamp()
            ) + if (projectId == null) mapOf("createdAt" to FieldValue.serverTimestamp()) else emptyMap(),
            SetOptions.merge()
        ).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ المشروع")
            ref
        }
    }

    fun saveAgent(agentId: String, name: String, version: String, capabilities: List<String>, policyClass: String, enabled: Boolean): Task<Void> {
        require(policyClass in setOf("read_only", "workspace_write", "external_side_effect"))
        return collection("agents").document(agentId).set(
            mapOf(
                "name" to name,
                "version" to version,
                "capabilities" to capabilities,
                "policyClass" to policyClass,
                "enabled" to enabled,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )
    }

    fun createApproval(taskId: String, actionSummary: String, targetSummary: String, expiresAt: Any? = null): Task<DocumentReference> {
        val taskRef = collection("tasks").document(taskId)
        val approvalRef = collection("approvals").document(taskId)
        return db.runTransaction { transaction ->
            val task = transaction.get(taskRef)
            check(task.exists()) { "المهمة المرتبطة بطلب الموافقة غير موجودة" }
            check(task.getString("status") == "AWAITING_APPROVAL") {
                "لا يمكن إنشاء طلب موافقة لمهمة ليست بانتظار الموافقة"
            }
            val existing = transaction.get(approvalRef)
            if (!existing.exists()) {
                val data = mutableMapOf<String, Any>(
                    "taskId" to taskId,
                    "actionSummary" to actionSummary.take(500),
                    "targetSummary" to targetSummary.take(500),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp()
                )
                if (expiresAt != null) data["expiresAt"] = expiresAt
                transaction.set(approvalRef, data)
            }
            approvalRef
        }
    }

    fun decideApproval(approvalId: String, approved: Boolean): Task<Void> {
        val approvalRef = collection("approvals").document(approvalId)
        return db.runTransaction { transaction ->
            val approval = transaction.get(approvalRef)
            check(approval.exists()) { "طلب الموافقة غير موجود" }
            check(approval.getString("status") == "PENDING") { "تمت معالجة طلب الموافقة مسبقاً" }

            val taskId = approval.getString("taskId")
            val workspaceId = approval.getString("workspaceId")
            val runId = approval.getString("runId")
            val targetRef = when {
                !taskId.isNullOrBlank() -> collection("tasks").document(taskId)
                !workspaceId.isNullOrBlank() && !runId.isNullOrBlank() ->
                    collection("workspaces").document(workspaceId).collection("runs").document(runId)
                else -> error("طلب الموافقة غير مرتبط بمهمة أو تنفيذ")
            }
            val target = transaction.get(targetRef)
            check(target.exists()) { "العنصر المرتبط بطلب الموافقة غير موجود" }
            val previousStatus = requireNotNull(target.getString("status")) { "العنصر بلا حالة محفوظة" }
            check(previousStatus == "AWAITING_APPROVAL") { "العنصر لم يعد بانتظار الموافقة" }

            val expiresAt = approval.getTimestamp("expiresAt")
            val expired = expiresAt != null && expiresAt <= com.google.firebase.Timestamp.now()
            val outcome = TaskStateMachine.resolveApproval(approved, expired)
            TaskStateMachine.requireTransition(previousStatus, outcome.taskStatus)

            transaction.update(
                approvalRef,
                mapOf(
                    "status" to outcome.approvalStatus,
                    "decidedAt" to FieldValue.serverTimestamp(),
                    "decisionByUid" to uid
                )
            )
            val targetUpdates = mutableMapOf<String, Any>(
                "status" to outcome.taskStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (outcome.taskStatus == "CANCELLED") targetUpdates["finishedAt"] = FieldValue.serverTimestamp()
            transaction.update(targetRef, targetUpdates)

            val message = when (outcome.approvalStatus) {
                "EXPIRED" -> "انتهت مهلة الموافقة؛ أُلغي التنفيذ"
                "APPROVED" -> "تمت الموافقة وأُضيف التنفيذ إلى قائمة الانتظار"
                else -> "رُفض الطلب وأُلغي التنفيذ"
            }
            if (!taskId.isNullOrBlank()) {
                val eventRef = targetRef.collection("events").document()
                transaction.set(eventRef, mapOf(
                    "type" to "APPROVAL_DECIDED",
                    "message" to message,
                    "fromStatus" to previousStatus,
                    "toStatus" to outcome.taskStatus,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "traceId" to taskId
                ))
            } else {
                val auditRef = collection("auditEvents").document()
                transaction.set(auditRef, mapOf(
                    "eventType" to "WORKSPACE_RUN_APPROVAL_DECIDED",
                    "actorUid" to uid,
                    "targetType" to "workspace_run",
                    "targetId" to "$workspaceId/$runId",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "result" to if (outcome.approvalStatus == "APPROVED") "SUCCESS" else "DENIED",
                    "details" to mapOf("approvalId" to approvalId, "status" to outcome.approvalStatus)
                ))
            }
            null
        }
    }

    fun createConversation(title: String = "محادثة جديدة"): Task<DocumentReference> {
        val ref = collection("conversations").document()
        return ref.set(mapOf("title" to title, "createdAt" to FieldValue.serverTimestamp(), "updatedAt" to FieldValue.serverTimestamp()))
            .continueWith { task ->
                if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر إنشاء المحادثة")
                ref
            }
    }

    fun addMessage(conversationId: String, role: String, text: String, attachmentRefs: List<String> = emptyList()): Task<DocumentReference> {
        require(role in setOf("user", "assistant", "system", "agent"))
        val conversation = collection("conversations").document(conversationId)
        val message = conversation.collection("messages").document()
        val batch = db.batch()
        batch.set(message, mapOf(
            "role" to role,
            "text" to text,
            "attachmentRefs" to attachmentRefs,
            "createdAt" to FieldValue.serverTimestamp()
        ))
        batch.set(conversation, mapOf("updatedAt" to FieldValue.serverTimestamp(), "lastMessagePreview" to text.take(160)), SetOptions.merge())
        return batch.commit().continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ الرسالة")
            message
        }
    }

    fun saveArtifactMetadata(
        name: String,
        mimeType: String,
        sizeBytes: Long,
        sha256: String,
        storagePath: String?
    ): Task<DocumentReference> {
        require(name.isNotBlank()) { "اسم الملف مطلوب" }
        require(mimeType.isNotBlank()) { "نوع الملف مطلوب" }
        require(sizeBytes in 1..(20L * 1024L * 1024L)) { "حجم الملف غير صالح" }
        require(sha256.matches(Regex("^[a-fA-F0-9]{64}$"))) { "بصمة SHA-256 غير صالحة" }
        val data = mutableMapOf<String, Any>(
            "name" to name,
            "mimeType" to mimeType,
            "sizeBytes" to sizeBytes,
            "sha256" to sha256,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (storagePath != null) data["storagePath"] = storagePath
        return collection("artifacts").add(data)
    }

    fun recordIntegration(provider: String, displayName: String, enabled: Boolean, scopes: List<String>): Task<Void> =
        collection("integrations").document(provider).set(
            mapOf(
                "provider" to provider,
                "displayName" to displayName,
                "enabled" to enabled,
                "scopes" to scopes,
                "updatedAt" to FieldValue.serverTimestamp()
            ),
            SetOptions.merge()
        )

    fun recordAudit(eventType: String, targetType: String, targetId: String, result: String, details: Map<String, Any?> = emptyMap()): Task<DocumentReference> {
        require(result in setOf("SUCCESS", "DENIED", "FAILED"))
        return collection("auditEvents").add(
            mapOf(
                "eventType" to eventType,
                "actorUid" to uid,
                "targetType" to targetType,
                "targetId" to targetId,
                "createdAt" to FieldValue.serverTimestamp(),
                "result" to result,
                "details" to details
            )
        )
    }

    /** Cloud sync is deliberately opt-in; local notification storage remains the default. */
    fun saveNotificationEvent(sourcePackage: String, title: String, body: String?, consentVersion: String): Task<DocumentReference> {
        val data = mutableMapOf<String, Any>(
            "sourcePackage" to sourcePackage,
            "title" to title,
            "receivedAt" to FieldValue.serverTimestamp(),
            "syncConsentVersion" to consentVersion
        )
        if (!body.isNullOrBlank()) data["body"] = body
        return collection("notificationEvents").add(data)
    }

    /**
     * Central workspace records shared by DEV, CYBER, APP, GAME, ROBOTICS,
     * DATA and RESEARCH labs. This stores metadata and execution history only;
     * it does not execute code or grant device/network access.
     */
    fun saveWorkspace(
        workspaceId: String?,
        name: String,
        kind: String,
        description: String,
        status: String = "ACTIVE",
        settings: Map<String, Any?> = emptyMap()
    ): Task<DocumentReference> {
        require(name.isNotBlank()) { "اسم مساحة العمل مطلوب" }
        require(kind in setOf("DEV", "CYBER", "APP", "GAME", "ROBOTICS", "DATA", "RESEARCH", "AUTOMATION", "CLOUD"))
        require(status in setOf("ACTIVE", "PAUSED", "ARCHIVED"))
        val ref = workspaceId?.let { collection("workspaces").document(it) } ?: collection("workspaces").document()
        val data = mutableMapOf<String, Any>(
            "name" to name.trim(),
            "kind" to kind,
            "description" to description.take(4000),
            "status" to status,
            "settings" to settings,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (workspaceId == null) data["createdAt"] = FieldValue.serverTimestamp()
        return ref.set(data, SetOptions.merge()).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ مساحة العمل")
            ref
        }
    }

    fun createWorkspaceRun(
        workspaceId: String,
        module: String,
        operation: String,
        inputRefs: List<String> = emptyList(),
        requiresApproval: Boolean = true
    ): Task<DocumentReference> {
        require(module in setOf("DEV", "CYBER", "APP", "GAME", "ROBOTICS", "DATA", "RESEARCH", "AUTOMATION", "CLOUD", "WORM"))
        require(operation.isNotBlank())
        val ref = collection("workspaces").document(workspaceId).collection("runs").document()
        val status = if (requiresApproval) "AWAITING_APPROVAL" else "QUEUED"
        val batch = db.batch()
        val runData = mutableMapOf<String, Any>(
            "workspaceId" to workspaceId,
            "module" to module,
            "operation" to operation.take(500),
            "status" to status,
            "requestedByUid" to uid,
            "inputRefs" to inputRefs,
            "outputRefs" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (requiresApproval) {
            val approvalRef = collection("approvals").document()
            runData["approvalId"] = approvalRef.id
            batch.set(approvalRef, mapOf(
                "workspaceId" to workspaceId,
                "runId" to ref.id,
                "actionSummary" to operation.take(500),
                "targetSummary" to "مساحة العمل: $workspaceId",
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp()
            ))
        }
        batch.set(ref, runData)
        return batch.commit().continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر إنشاء سجل التنفيذ وطلب الموافقة")
            ref
        }
    }

    fun updateWorkspaceRun(
        workspaceId: String,
        runId: String,
        status: String,
        summary: String? = null,
        errorCode: String? = null,
        outputRefs: List<String>? = null
    ): Task<Void> {
        require(TaskStateMachine.isKnown(status)) { "حالة تنفيذ مساحة العمل غير صالحة" }
        val ref = collection("workspaces").document(workspaceId).collection("runs").document(runId)
        return db.runTransaction { transaction ->
            val snapshot = transaction.get(ref)
            check(snapshot.exists()) { "سجل التنفيذ غير موجود" }
            val previousStatus = requireNotNull(snapshot.getString("status")) { "سجل التنفيذ بلا حالة محفوظة" }
            TaskStateMachine.requireTransition(previousStatus, status)
            val updates = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (summary != null) updates["summary"] = summary.take(8000)
            if (errorCode != null) updates["errorCode"] = errorCode.take(120)
            if (outputRefs != null) updates["outputRefs"] = outputRefs
            if (status == "RUNNING") updates["startedAt"] = FieldValue.serverTimestamp()
            if (status in setOf("SUCCEEDED", "FAILED", "CANCELLED")) updates["finishedAt"] = FieldValue.serverTimestamp()
            transaction.update(ref, updates)
            null
        }
    }

    fun saveWorkspaceAsset(
        workspaceId: String,
        name: String,
        mimeType: String,
        sizeBytes: Long,
        sha256: String,
        storagePath: String
    ): Task<DocumentReference> {
        require(name.isNotBlank() && mimeType.isNotBlank() && storagePath.isNotBlank())
        require(sizeBytes in 1..(20L * 1024L * 1024L))
        require(sha256.matches(Regex("^[a-fA-F0-9]{64}$")))
        return collection("workspaces").document(workspaceId).collection("assets").add(mapOf(
            "workspaceId" to workspaceId,
            "name" to name,
            "mimeType" to mimeType,
            "sizeBytes" to sizeBytes,
            "sha256" to sha256,
            "storagePath" to storagePath,
            "createdAt" to FieldValue.serverTimestamp()
        ))
    }

    /** Device registry contains non-secret metadata only; no remote-control capability is implied. */
    fun registerDevice(deviceId: String, deviceName: String, platform: String, appVersion: String): Task<Void> {
        require(deviceId.isNotBlank() && deviceName.isNotBlank())
        require(platform in setOf("ANDROID", "OTHER"))
        return collection("devices").document(deviceId).set(mapOf(
            "deviceName" to deviceName.take(120),
            "platform" to platform,
            "appVersion" to appVersion.take(80),
            "enabled" to true,
            "lastSeenAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ), SetOptions.merge())
    }

    /** Backup manifests describe encrypted backup blobs; encryption/key custody is external to Firestore. */
    fun saveBackupManifest(
        backupId: String?,
        storagePath: String,
        sizeBytes: Long,
        sha256: String,
        format: String,
        status: String = "READY"
    ): Task<DocumentReference> {
        require(storagePath.isNotBlank() && sizeBytes > 0)
        require(sha256.matches(Regex("^[a-fA-F0-9]{64}$")))
        require(format in setOf("NOETRAX_JSON_V1", "ZIP_V1"))
        require(status in setOf("PENDING", "READY", "FAILED"))
        val ref = backupId?.let { collection("backups").document(it) } ?: collection("backups").document()
        val data = mutableMapOf<String, Any>(
            "storagePath" to storagePath,
            "sizeBytes" to sizeBytes,
            "sha256" to sha256,
            "format" to format,
            "status" to status,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (backupId == null) data["createdAt"] = FieldValue.serverTimestamp()
        return ref.set(data, SetOptions.merge()).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ سجل النسخة الاحتياطية")
            ref
        }
    }

    /** Vault catalog only. Never pass passwords, tokens, recovery phrases or raw encryption keys here. */
    fun saveVaultItemMetadata(
        itemId: String?,
        label: String,
        category: String,
        secretReference: String
    ): Task<DocumentReference> {
        require(label.isNotBlank() && secretReference.isNotBlank())
        require(category in setOf("PASSWORD", "API_TOKEN", "CERTIFICATE", "NOTE", "KEY_REFERENCE"))
        val ref = itemId?.let { collection("vaultItems").document(it) } ?: collection("vaultItems").document()
        val data = mutableMapOf<String, Any>(
            "label" to label.take(160),
            "category" to category,
            "secretReference" to secretReference,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (itemId == null) data["createdAt"] = FieldValue.serverTimestamp()
        return ref.set(data, SetOptions.merge()).continueWith { task ->
            if (!task.isSuccessful) throw task.exception ?: IllegalStateException("تعذر حفظ بيانات الخزنة")
            ref
        }
    }

    fun listenWorkspaces(onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("workspaces").orderBy("updatedAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
        }

    fun listenApprovals(onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("approvals").whereEqualTo("status", "PENDING").addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
        }

    fun listenTasks(onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("tasks").orderBy("createdAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
        }

    fun listenProjects(onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("projects").orderBy("updatedAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
        }

    fun listenArtifacts(onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("artifacts").orderBy("createdAt", Query.Direction.DESCENDING).addSnapshotListener { snapshot, error ->
            if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
        }

    fun listenMessages(conversationId: String, onChange: (List<DocumentSnapshot>) -> Unit, onError: (Exception) -> Unit): ListenerRegistration =
        collection("conversations").document(conversationId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) onError(error) else onChange(snapshot?.documents.orEmpty())
            }
}
