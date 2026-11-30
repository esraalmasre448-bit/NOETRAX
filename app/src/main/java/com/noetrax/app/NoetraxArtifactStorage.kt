package com.noetrax.app

import android.net.Uri
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import java.util.UUID

/**
 * Private binary artifact storage for the single authenticated owner.
 *
 * Firestore stores searchable metadata only. File bytes remain in Firebase Storage.
 * Download URLs are resolved on demand and are never persisted as public links.
 */
class NoetraxArtifactStorage(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val uid: String
        get() = requireNotNull(auth.currentUser?.uid) { "يجب تسجيل دخول المالك أولاً" }

    fun upload(
        uri: Uri,
        displayName: String,
        mimeType: String,
        sizeBytes: Long,
        sha256: String
    ): Task<DocumentReference> {
        require(displayName.isNotBlank()) { "اسم الملف مطلوب" }
        require(mimeType.isNotBlank()) { "نوع الملف مطلوب" }
        require(sizeBytes in 1..(20L * 1024L * 1024L)) { "حجم الملف يجب ألا يتجاوز 20 MB" }
        require(sha256.matches(Regex("^[a-fA-F0-9]{64}$"))) { "بصمة SHA-256 غير صالحة" }

        val artifactId = UUID.randomUUID().toString()
        val safeName = displayName
            .substringAfterLast('/')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(100)
            .ifBlank { "artifact.bin" }
        val storagePath = "users/$uid/artifacts/$artifactId/$safeName"
        val objectRef = storage.reference.child(storagePath)
        val metadataRef = firestore.collection("users").document(uid)
            .collection("artifacts").document(artifactId)
        val metadata = StorageMetadata.Builder()
            .setContentType(mimeType)
            .setCustomMetadata("sha256", sha256.lowercase())
            .build()

        return objectRef.putFile(uri, metadata).continueWithTask { uploadTask ->
            if (!uploadTask.isSuccessful) {
                throw uploadTask.exception ?: IllegalStateException("فشل رفع الملف")
            }
            val record = mapOf(
                "name" to safeName,
                "mimeType" to mimeType,
                "sizeBytes" to sizeBytes,
                "sha256" to sha256.lowercase(),
                "storagePath" to storagePath,
                "createdAt" to FieldValue.serverTimestamp()
            )
            metadataRef.set(record).continueWithTask { saveTask ->
                if (!saveTask.isSuccessful) {
                    val saveError = saveTask.exception
                        ?: IllegalStateException("رُفع الملف لكن تعذر حفظ بياناته")
                    // Wait for cleanup so a failed metadata write does not silently orphan a file.
                    return@continueWithTask objectRef.delete().continueWithTask { cleanupTask ->
                        if (!cleanupTask.isSuccessful) {
                            saveError.addSuppressed(
                                cleanupTask.exception ?: IllegalStateException("تعذّر تنظيف الملف المرفوع")
                            )
                        }
                        throw saveError
                    }
                }
                Tasks.forResult(metadataRef)
            }
        }
    }

    fun downloadUrl(storagePath: String): Task<Uri> {
        require(storagePath.startsWith("users/$uid/artifacts/")) {
            "مسار الملف لا يخص حساب المالك"
        }
        return storage.reference.child(storagePath).downloadUrl
    }

    fun delete(artifactId: String, storagePath: String): Task<Void> {
        require(storagePath.startsWith("users/$uid/artifacts/")) {
            "مسار الملف لا يخص حساب المالك"
        }
        val metadataRef = firestore.collection("users").document(uid)
            .collection("artifacts").document(artifactId)
        return storage.reference.child(storagePath).delete().continueWithTask { deleteTask ->
            if (!deleteTask.isSuccessful) {
                throw deleteTask.exception ?: IllegalStateException("تعذر حذف الملف")
            }
            metadataRef.delete()
        }
    }
}
