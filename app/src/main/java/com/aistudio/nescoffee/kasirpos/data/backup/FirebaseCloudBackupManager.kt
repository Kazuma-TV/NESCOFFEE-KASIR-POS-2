package com.aistudio.nescoffee.kasirpos.data.backup

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Base64
import android.util.Log
import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.NoCredentialException
import com.aistudio.nescoffee.kasirpos.R
import com.aistudio.nescoffee.kasirpos.data.repository.PosRepository
import com.aistudio.nescoffee.kasirpos.data.settings.SettingsRepository
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.tasks.Task
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

@Keep
@IgnoreExtraProperties
data class CloudBackupMeta(
    val schemaVersion: Long = 2L,
    val appVersion: String = "",
    val chunkCount: Long = 0L,
    val sha256: String = "",
    val rawBytes: Long = 0L,
    val storeName: String = ""
)

@Immutable
data class CloudBackupStatus(
    val configured: Boolean,
    val signedInEmail: String?,
    val lastCloudBackupAt: Long,
    val message: String
)

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Manajer Cloud Backup Firebase (Google Sign-In via Credential Manager + Firestore database bernama).
 * Menggunakan R.string.firestore_database_id secara eksplisit dan mematuhi aturan keamanan zero-trust.
 */
object FirebaseCloudBackupManager {
    private const val TAG_AUTH = "Auth"
    private const val TAG_FIRESTORE = "FirestoreError"
    private const val MAX_CHUNK_CHARS = 700_000
    private const val MAX_CHUNKS = 50
    private const val BACKUP_DOC_ID = "latest"

    private fun handleFirestoreError(
        exception: Throwable,
        operationType: OperationType,
        path: String?
    ): String {
        val causes = generateSequence(exception) { it.cause }
        val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception

        val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
        val providerInfoList = currentUser?.providerData?.map { provider ->
            JSONObject().apply {
                put("providerId", provider.providerId)
                put("email", provider.email)
            }
        } ?: emptyList()

        val authInfoJson = JSONObject().apply {
            put("userId", currentUser?.uid)
            put("email", currentUser?.email)
            put("emailVerified", currentUser?.isEmailVerified)
            put("tenantId", currentUser?.tenantId)
            put("providerInfo", JSONArray(providerInfoList))
        }

        val errorInfoJson = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("authInfo", authInfoJson)
        }

        val jsonString = errorInfoJson.toString()
        Log.e(TAG_FIRESTORE, "Firestore Error: $jsonString")
        return jsonString
    }

    private fun firestoreInstance(context: Context): FirebaseFirestore {
        val appContext = context.applicationContext
        if (FirebaseApp.getApps(appContext).isEmpty()) {
            FirebaseApp.initializeApp(appContext)
        }
        val dbId = appContext.getString(R.string.firestore_database_id)
        return FirebaseFirestore.getInstance(dbId)
    }

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Silakan masuk dengan akun Google terlebih dahulu.")

    private fun getGoogleServiceString(context: Context, name: String): String? {
        val resId = context.resources.getIdentifier(name, "string", context.packageName)
        if (resId == 0) return null
        return runCatching { context.getString(resId) }.getOrNull()
    }

    fun isConfigured(context: Context): Boolean {
        return try {
            val appId = getGoogleServiceString(context, "google_app_id").orEmpty()
            val webClientId = getGoogleServiceString(context, "default_web_client_id").orEmpty()
            val dbId = context.getString(R.string.firestore_database_id)
            appId.isNotBlank() &&
                !appId.contains("placeholder", ignoreCase = true) &&
                webClientId.isNotBlank() &&
                dbId.isNotBlank()
        } catch (e: Exception) {
            Log.w(TAG_AUTH, "Konfigurasi Firebase belum lengkap: ${e.message}")
            false
        }
    }

    fun statusMessage(context: Context): String = if (isConfigured(context)) {
        val email = currentUserEmail(context)
        if (email != null) "Terhubung ke Cloud Backup ($email)."
        else "Firebase siap. Masuk dengan akun Google untuk mencadangkan ke cloud."
    } else {
        "Cloud Backup belum dikonfigurasi. Aplikasi tetap 100% aman memakai Backup Lokal ZIP."
    }

    fun currentUserEmail(context: Context): String? {
        if (!isConfigured(context)) return null
        return try {
            if (FirebaseApp.getApps(context.applicationContext).isEmpty()) return null
            Firebase.auth.currentUser?.email
        } catch (e: Exception) {
            Log.w(TAG_AUTH, "Gagal membaca sesi Google: ${e.message}")
            null
        }
    }

    suspend fun inspectStatus(context: Context): CloudBackupStatus = withContext(Dispatchers.IO) {
        if (!isConfigured(context)) {
            return@withContext CloudBackupStatus(
                configured = false,
                signedInEmail = null,
                lastCloudBackupAt = 0L,
                message = statusMessage(context)
            )
        }
        val appContext = context.applicationContext
        val user = try {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            Firebase.auth.currentUser
        } catch (e: Exception) {
            Log.w(TAG_AUTH, "Gagal menginisialisasi Firebase Auth: ${e.message}")
            null
        }

        val lastAt = if (user != null && user.uid.isNotBlank()) {
            val path = "users/${user.uid}/backups/$BACKUP_DOC_ID"
            try {
                val doc = firestoreInstance(appContext)
                    .collection("users").document(user.uid)
                    .collection("backups").document(BACKUP_DOC_ID)
                    .get().awaitResult()
                val ts = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ts?.toDate()?.time ?: 0L
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, path)
                0L
            }
        } else {
            0L
        }

        CloudBackupStatus(
            configured = true,
            signedInEmail = user?.email,
            lastCloudBackupAt = lastAt,
            message = if (user != null) {
                "Masuk sebagai ${user.email ?: "Pengguna Google"}."
            } else {
                "Firebase siap. Masuk dengan akun Google untuk mencadangkan ke cloud."
            }
        )
    }

    suspend fun signInWithGoogle(context: Context): Result<String> {
        if (!isConfigured(context)) {
            return Result.failure(IllegalStateException("Konfigurasi Firebase belum tersedia di APK ini."))
        }
        val activity = context.findActivity()
            ?: return Result.failure(IllegalStateException("Aktivitas tidak tersedia untuk login Google."))
        val webClientId = getGoogleServiceString(activity, "default_web_client_id")
            ?: run {
                Log.e(TAG_AUTH, "default_web_client_id tidak ditemukan")
                return Result.failure(IllegalStateException("Konfigurasi Google Sign-In tidak ditemukan."))
            }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = webClientId).build()
        val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
        val credentialManager = CredentialManager.create(activity)

        return try {
            val result = credentialManager.getCredential(activity, request)
            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
                val authCred = GoogleAuthProvider.getCredential(googleToken.idToken, null)
                val authResult = Firebase.auth.signInWithCredential(authCred).awaitResult()
                Result.success(authResult.user?.email ?: googleToken.id)
            } else {
                Result.failure(IllegalStateException("Kredensial Google tidak dikenali."))
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG_AUTH, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            Result.failure(IllegalStateException("Login Google dibatalkan. Silakan coba lagi."))
        } catch (e: NoCredentialException) {
            Log.w(TAG_AUTH, "Tidak ada kredensial Google tersedia: ${e.message}", e)
            Result.failure(IllegalStateException("Tidak ada akun Google tersedia di perangkat ini. Masuk ke akun Google di Pengaturan terlebih dahulu."))
        } catch (e: FirebaseAuthException) {
            Log.e(TAG_AUTH, "FirebaseAuth error (${e.errorCode}): ${e.message}", e)
            Result.failure(IllegalStateException("Autentikasi Firebase gagal (${e.errorCode}). Pastikan Google Sign-In aktif."))
        } catch (e: ApiException) {
            Log.e(TAG_AUTH, "Google Sign-In ApiException (${e.statusCode}): ${e.message}", e)
            val msg = if (e.statusCode == 10) {
                "Konfigurasi SHA-1 keystore tidak cocok dengan Firebase (error 10)."
            } else {
                "Layanan Google Sign-In mengembalikan kode ${e.statusCode}."
            }
            Result.failure(IllegalStateException(msg))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG_AUTH, "Google Sign-In failed", e)
            val raw = e.localizedMessage.orEmpty()
            val friendly = when {
                raw.contains("10") || raw.contains("DEVELOPER_ERROR", ignoreCase = true) ->
                    "Konfigurasi SHA-1 keystore tidak cocok dengan Firebase (error 10)."
                else -> raw.ifBlank { "Login Google gagal." }
            }
            Result.failure(IllegalStateException(friendly))
        }
    }

    suspend fun signOut(context: Context) {
        if (!isConfigured(context)) return
        withContext(NonCancellable) {
            try {
                CredentialManager.create(context.applicationContext)
                    .clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w(TAG_AUTH, "Gagal membersihkan state kredensial: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Exception) {
                    Log.w(TAG_AUTH, "Gagal keluar dari Firebase Auth: ${e.message}")
                }
            }
        }
    }

    suspend fun uploadBackup(
        context: Context,
        repository: PosRepository,
        settingsRepo: SettingsRepository
    ): Result<Long> = withContext(Dispatchers.IO) {
        var currentPath = "users/unauthenticated/backups/$BACKUP_DOC_ID"
        var currentOp = OperationType.WRITE
        try {
            if (!isConfigured(context)) {
                return@withContext Result.failure(IllegalStateException("Cloud Backup belum dikonfigurasi."))
            }
            val uid = requireUserId()
            val settings = settingsRepo.getCurrent()
            val payload = LocalBackupManager.buildPayload(repository, settings)
            val rawJson = BackupSerializer.toJson(payload).toByteArray(Charsets.UTF_8)
            val sha256 = BackupSerializer.sha256Hex(rawJson)
            val gzipped = gzip(rawJson)
            val encoded = Base64.encodeToString(gzipped, Base64.NO_WRAP)
            val chunks = encoded.chunked(MAX_CHUNK_CHARS)
            if (chunks.isEmpty() || chunks.size > MAX_CHUNKS) {
                return@withContext Result.failure(
                    IllegalStateException("Ukuran cadangan melebihi batas Cloud Backup (maks $MAX_CHUNKS potongan).")
                )
            }
            val cleanStoreName = payload.storeName.trim().ifBlank { "Nescaffee Kasir" }.take(120)
            val cleanAppVersion = payload.appVersion.trim().ifBlank { "2.0.2" }.take(32)
            val fs = firestoreInstance(context)
            val baseRef = fs.collection("users").document(uid)
                .collection("backups").document(BACKUP_DOC_ID)
            val chunkCol = baseRef.collection("chunks")

            // Hapus potongan lama bila jumlah potongan sebelumnya lebih banyak
            currentOp = OperationType.LIST
            currentPath = chunkCol.path
            val oldDocs = chunkCol.get().awaitResult().documents
            oldDocs.filter { (it.id.toIntOrNull() ?: Int.MAX_VALUE) >= chunks.size }.forEach { oldDoc ->
                currentOp = OperationType.DELETE
                currentPath = oldDoc.reference.path
                oldDoc.reference.delete().awaitResult()
            }

            // Tulis setiap potongan data terkompresi
            chunks.forEachIndexed { idx, data ->
                val chunkRef = chunkCol.document(idx.toString())
                currentPath = chunkRef.path
                val existingChunk = chunkRef.get().awaitResult()
                if (existingChunk.exists()) {
                    currentOp = OperationType.UPDATE
                    chunkRef.update(
                        mapOf(
                            "index" to idx.toLong(),
                            "data" to data,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).awaitResult()
                } else {
                    currentOp = OperationType.CREATE
                    chunkRef.set(
                        mapOf(
                            "index" to idx.toLong(),
                            "data" to data,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).awaitResult()
                }
            }

            // Tulis metadata (pertahankan createdAt bila dokumen sudah ada)
            currentOp = OperationType.GET
            currentPath = baseRef.path
            val existingMeta = baseRef.get().awaitResult()
            if (existingMeta.exists()) {
                currentOp = OperationType.UPDATE
                baseRef.update(
                    mapOf(
                        "schemaVersion" to payload.schemaVersion.toLong(),
                        "appVersion" to cleanAppVersion,
                        "chunkCount" to chunks.size.toLong(),
                        "sha256" to sha256,
                        "rawBytes" to rawJson.size.toLong(),
                        "storeName" to cleanStoreName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            } else {
                currentOp = OperationType.CREATE
                baseRef.set(
                    mapOf(
                        "schemaVersion" to payload.schemaVersion.toLong(),
                        "appVersion" to cleanAppVersion,
                        "chunkCount" to chunks.size.toLong(),
                        "sha256" to sha256,
                        "rawBytes" to rawJson.size.toLong(),
                        "storeName" to cleanStoreName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            }

            val now = System.currentTimeMillis()
            settingsRepo.update { it.copy(lastBackupAt = now) }
            Result.success(now)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    suspend fun restoreBackup(
        context: Context,
        repository: PosRepository,
        settingsRepo: SettingsRepository
    ): Result<Int> = withContext(Dispatchers.IO) {
        var currentPath = "users/unauthenticated/backups/$BACKUP_DOC_ID"
        var currentOp = OperationType.GET
        try {
            if (!isConfigured(context)) {
                return@withContext Result.failure(IllegalStateException("Cloud Backup belum dikonfigurasi."))
            }
            val uid = requireUserId()
            val fs = firestoreInstance(context)
            val baseRef = fs.collection("users").document(uid)
                .collection("backups").document(BACKUP_DOC_ID)
            currentPath = baseRef.path
            val meta = baseRef.get().awaitResult()
            if (!meta.exists()) {
                return@withContext Result.failure(IllegalStateException("Belum ada cadangan di cloud untuk akun ini."))
            }
            val chunkCount = (meta.getLong("chunkCount") ?: 0L).toInt()
            val expectedSha = meta.getString("sha256").orEmpty()
            if (chunkCount <= 0) {
                return@withContext Result.failure(IllegalStateException("Data cadangan cloud kosong."))
            }

            currentOp = OperationType.LIST
            currentPath = baseRef.collection("chunks").path
            val docs = baseRef.collection("chunks").get().awaitResult().documents
                .sortedBy { (it.data?.get("index") as? Number)?.toLong() ?: it.id.toLongOrNull() ?: Long.MAX_VALUE }
            if (docs.size < chunkCount) {
                return@withContext Result.failure(IllegalStateException("Potongan cadangan cloud tidak lengkap."))
            }
            val joined = buildString {
                for (i in 0 until chunkCount) {
                    val piece = docs[i].getString("data")
                        ?: return@withContext Result.failure(IllegalStateException("Potongan #$i rusak."))
                    append(piece)
                }
            }
            val gzipped = Base64.decode(joined, Base64.NO_WRAP)
            val rawJson = gunzip(gzipped)
            if (expectedSha.isNotBlank() && BackupSerializer.sha256Hex(rawJson) != expectedSha) {
                return@withContext Result.failure(
                    IllegalStateException("Verifikasi checksum SHA-256 gagal. Pemulihan dibatalkan agar data lokal tetap aman.")
                )
            }
            val restored = LocalBackupManager.restoreFromBytes(rawJson, repository, settingsRepo)
            Result.success(restored)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, currentOp, currentPath)
            Result.failure(e)
        }
    }

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        return out.toByteArray()
    }

    private fun gunzip(bytes: ByteArray): ByteArray =
        GZIPInputStream(bytes.inputStream()).use { it.readBytes() }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { err ->
            if (cont.isActive) cont.resumeWithException(err)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
