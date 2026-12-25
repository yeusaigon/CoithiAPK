package vn.personal.coithi.data

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.Date

data class AuthUserInfo(
    val uid: String,
    val displayName: String,
    val email: String
)

class FirebaseSyncRepository(private val context: Context) {

    val isConfigured: Boolean
        get() = FirebaseApp.getApps(context).isNotEmpty()

    private val auth: FirebaseAuth?
        get() = if (isConfigured) FirebaseAuth.getInstance() else null

    private val firestore: FirebaseFirestore? by lazy {
        if (!isConfigured) null
        else {
            FirebaseFirestore.getInstance().apply {
                firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
        }
    }

    fun currentUser(): AuthUserInfo? {
        val u = auth?.currentUser ?: return null
        return u.toUserInfo()
    }

    fun getDefaultWebClientId(): String? {
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        if (resId == 0) return null
        return context.getString(resId).takeIf { it.isNotBlank() && !it.startsWith("000000") }
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<AuthUserInfo> {
        val a = auth ?: return Result.failure(IllegalStateException("Chưa gắn google-services.json"))
        return runCatching {
            val credential = GoogleAuthProvider.getCredential(idToken, null)
            val result = a.signInWithCredential(credential).await()
            val user = result.user ?: error("Không lấy được tài khoản Google")
            user.toUserInfo()
        }
    }

    fun signOut() {
        auth?.signOut()
    }

    fun listenUserData(
        uid: String,
        onSchedules: (List<ScheduleItem>) -> Unit,
        onSchoolSettings: (SchoolSettings) -> Unit,
        onIncomeSettings: (IncomeSettings) -> Unit,
        onError: (String) -> Unit
    ): () -> Unit {
        val db = firestore ?: return {}
        val regs = mutableListOf<ListenerRegistration>()

        regs += db.collection("users").document(uid).collection("schedules")
            .orderBy("examDate", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, err ->
                if (err != null) {
                    onError(err.localizedMessage ?: "Lỗi đồng bộ lịch thi")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                val items = snap.documents.mapNotNull { doc ->
                    val subject = doc.getString("subject")?.trim().orEmpty()
                    if (subject.isEmpty()) return@mapNotNull null
                    val ts = doc.getTimestamp("examDate")?.toDate()?.time
                        ?: doc.getDate("examDate")?.time
                        ?: System.currentTimeMillis()
                    val startP = (doc.getLong("startPeriod") ?: 1L).toInt().coerceIn(1, 16)
                    val endP = (doc.getLong("endPeriod") ?: startP.toLong()).toInt().coerceIn(startP, 16)
                    val type = ExamType.fromWire(doc.getString("type"))
                    ScheduleItem(
                        id = doc.id,
                        subject = subject,
                        examDateMillis = ScheduleCalculator.normalizeDateToLocalMidnight(ts),
                        startPeriod = startP,
                        endPeriod = endP,
                        note = doc.getString("note").orEmpty(),
                        type = type,
                        examSession = doc.getString("examSession").orEmpty(),
                        isPriority = doc.getBoolean("isPriority") ?: (type == ExamType.SESSION)
                    )
                }
                onSchedules(items)
            }

        regs += db.collection("users").document(uid).collection("settings").document("school")
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    val school = doc.getString("school") ?: "iuh"
                    val rawCustom = doc.get("customMap") as? Map<*, *>
                    val customMap = mutableMapOf<Int, PeriodTimeSlot>()
                    rawCustom?.forEach { (k, v) ->
                        val p = k?.toString()?.toIntOrNull() ?: return@forEach
                        val slot = v as? Map<*, *> ?: return@forEach
                        val s = slot["start"]?.toString().orEmpty()
                        val e = slot["end"]?.toString().orEmpty()
                        if (s.isNotBlank() && e.isNotBlank()) {
                            customMap[p] = PeriodTimeSlot(s, e)
                        }
                    }
                    onSchoolSettings(SchoolSettings(school = school, customMap = customMap))
                }
            }

        regs += db.collection("users").document(uid).collection("settings").document("income")
            .addSnapshotListener { doc, _ ->
                if (doc != null && doc.exists()) {
                    val defaultRate = doc.getLong("defaultRate") ?: 0L
                    val taxRate = doc.getDouble("taxRate") ?: (doc.getLong("taxRate")?.toDouble() ?: 0.0)
                    val rawRates = doc.get("subjectRates") as? Map<*, *>
                    val rates = mutableMapOf<String, Long>()
                    rawRates?.forEach { (k, v) ->
                        val key = k?.toString() ?: return@forEach
                        val num = (v as? Number)?.toLong() ?: return@forEach
                        rates[key] = num
                    }
                    onIncomeSettings(IncomeSettings(defaultRate = defaultRate, taxRate = taxRate, subjectRates = rates))
                }
            }

        return { regs.forEach { it.remove() } }
    }

    suspend fun upsertSchedule(uid: String, item: ScheduleItem, isNew: Boolean): Result<String> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val col = db.collection("users").document(uid).collection("schedules")
            val payload = hashMapOf<String, Any>(
                "subject" to item.subject,
                "examDate" to Timestamp(Date(item.examDateMillis)),
                "startPeriod" to item.startPeriod,
                "endPeriod" to item.endPeriod,
                "note" to item.note,
                "type" to item.type.wireValue,
                "isPriority" to item.isPriority
            )
            if (item.examSession.isNotBlank()) {
                payload["examSession"] = item.examSession
            }
            if (isNew) {
                val ref = col.add(payload).await()
                ref.id
            } else {
                col.document(item.id).set(payload, SetOptions.merge()).await()
                item.id
            }
        }
    }

    suspend fun deleteSchedules(uid: String, ids: List<String>): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val col = db.collection("users").document(uid).collection("schedules")
            ids.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { id -> batch.delete(col.document(id)) }
                batch.commit().await()
            }
        }
    }

    suspend fun batchAddSchedules(uid: String, items: List<ScheduleItem>): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val col = db.collection("users").document(uid).collection("schedules")
            items.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { item ->
                    val ref = col.document()
                    val payload = hashMapOf<String, Any>(
                        "subject" to item.subject,
                        "examDate" to Timestamp(Date(item.examDateMillis)),
                        "startPeriod" to item.startPeriod,
                        "endPeriod" to item.endPeriod,
                        "note" to item.note,
                        "type" to item.type.wireValue,
                        "isPriority" to item.isPriority
                    )
                    if (item.examSession.isNotBlank()) {
                        payload["examSession"] = item.examSession
                    }
                    batch.set(ref, payload)
                }
                batch.commit().await()
            }
        }
    }

    suspend fun saveSchoolSettings(uid: String, settings: SchoolSettings): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val payload = hashMapOf<String, Any>("school" to settings.school)
            if (settings.school == "custom") {
                val customPayload = settings.customMap.entries.associate { (k, v) ->
                    k.toString() to mapOf("start" to v.start, "end" to v.end)
                }
                payload["customMap"] = customPayload
            }
            db.collection("users").document(uid).collection("settings").document("school")
                .set(payload, SetOptions.merge()).await()
        }
    }

    suspend fun saveIncomeSettings(uid: String, settings: IncomeSettings): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val payload = hashMapOf<String, Any>(
                "defaultRate" to settings.defaultRate,
                "taxRate" to settings.taxRate,
                "subjectRates" to settings.subjectRates
            )
            db.collection("users").document(uid).collection("settings").document("income")
                .set(payload, SetOptions.merge()).await()
        }
    }

    suspend fun replaceAllFromBackup(
        uid: String,
        schedules: List<ScheduleItem>,
        schoolSettings: SchoolSettings?,
        incomeSettings: IncomeSettings?
    ): Result<Unit> {
        val db = firestore ?: return Result.failure(IllegalStateException("Chưa gắn Firebase"))
        return runCatching {
            val col = db.collection("users").document(uid).collection("schedules")
            val existing = col.get().await()
            val deleteOps = existing.documents.map { it.reference }
            deleteOps.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }
            schoolSettings?.let { saveSchoolSettings(uid, it).getOrThrow() }
            incomeSettings?.let { saveIncomeSettings(uid, it).getOrThrow() }
            batchAddSchedules(uid, schedules).getOrThrow()
        }
    }

    private fun FirebaseUser.toUserInfo(): AuthUserInfo = AuthUserInfo(
        uid = uid,
        displayName = displayName?.takeIf { it.isNotBlank() } ?: "Giảng viên",
        email = email.orEmpty()
    )
}
