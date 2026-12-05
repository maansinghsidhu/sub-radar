package io.appfactory.subradar.platform

import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.firestore.FirebaseFirestore
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import io.appfactory.subradar.domain.model.DarkModePreference
import io.appfactory.subradar.domain.model.SubRadarBackupPayload
import io.appfactory.subradar.domain.model.UserPreferences
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException
import java.nio.charset.StandardCharsets

private val Context.playCloudSyncStore: DataStore<Preferences> by preferencesDataStore(
    name = "play_cloud_sync",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
)

/**
 * Play-flavor CloudSyncRepository strictly isolated to SubRadar's named Firestore database
 * (`BuildConfig.FIRESTORE_DATABASE_ID` = `"sub-radar"`).
 */
class PlatformCloudSyncRepository(
    context: Context,
    private val householdAndRatesRepository: HouseholdAndRatesRepository,
    private val preferencesRepository: UserPreferencesRepository,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CloudSyncRepository {
    private val appContext = context.applicationContext
    private val json = Json { ignoreUnknownKeys = true }
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    init {
        scope.launch { restoreSyncMetadata() }
    }

    private fun namedFirestore(): FirebaseFirestore {
        val dbId = PlayFirebaseEnv.configuredFirestoreDbId()
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    private suspend fun restoreSyncMetadata() {
        val prefs =
            appContext.playCloudSyncStore.data
                .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                .first()
        val lastMs = prefs[SyncKeys.LAST_SYNCED_MS]
        val count = prefs[SyncKeys.SYNCED_COUNT] ?: 0
        if (lastMs != null && lastMs > 0L) {
            _syncState.value =
                CloudSyncState(
                    status = CloudSyncStatus.SYNCED,
                    lastSyncedAtMs = lastMs,
                    syncedItemCount = count,
                )
        }
    }

    override suspend fun syncNow(uid: String): Result<CloudSyncState> = withContext(Dispatchers.IO) {
        if (uid.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Sign in to sync your ledger."))
        }
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.SYNCING, message = null)
        if (!PlayFirebaseEnv.isFirebaseAuthReady(appContext)) {
            return@withContext runLocalPreviewSync()
        }
        try {
            val nextState = performFirestoreSync(uid)
            _syncState.value = nextState
            Result.success(nextState)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseException) {
            failSync(PlayAuthErrorMapper.map(e), e)
        } catch (e: SQLiteException) {
            failSync("Unable to read local subscriptions for sync.", e)
        } catch (e: SerializationException) {
            failSync("Unable to package subscriptions for cloud sync.", e)
        } catch (e: SecurityException) {
            failSync("Cloud sync is unavailable on this device right now.", e)
        }
    }

    private suspend fun performFirestoreSync(uid: String): CloudSyncState {
        val db = namedFirestore()
        val backupDocRef = db.collection("users").document(uid).collection("backups").document(BACKUP_DOC_ID)
        val prefDocRef = db.collection("users").document(uid).collection("preferences").document(PREFS_DOC_ID)

        val remoteBackup = PlayFirebaseEnv.awaitTask(backupDocRef.get())
        val remotePrefs = PlayFirebaseEnv.awaitTask(prefDocRef.get())

        val mergedCount = mergeRemoteBackupIfPresent(remoteBackup.getString("payloadJson"))
        applyRemotePrefsIfNewer(remotePrefs.data)

        val localPayload = householdAndRatesRepository.exportBackupPayload()
        val nowMs = System.currentTimeMillis()
        val boundedJson = encodeBoundedBackupJson(localPayload.copy(exportedAtEpochMillis = nowMs))
        val backupPayload =
            mapOf(
                "updatedAtMs" to nowMs,
                "payloadJson" to boundedJson,
                "itemCount" to localPayload.subscriptions.size.coerceIn(0, 100_000),
            )
        PlayFirebaseEnv.awaitTask(backupDocRef.set(backupPayload))

        val settings = preferencesRepository.current()
        PlayFirebaseEnv.awaitTask(prefDocRef.set(buildPreferencesMap(settings, nowMs)))
        saveSyncMetadata(nowMs, localPayload.subscriptions.size)
        val msg =
            if (mergedCount > 0) {
                "Synced ${localPayload.subscriptions.size} subscriptions ($mergedCount updated from cloud)"
            } else {
                "Synced ${localPayload.subscriptions.size} subscriptions to cloud"
            }
        return CloudSyncState(
            status = CloudSyncStatus.SYNCED,
            lastSyncedAtMs = nowMs,
            syncedItemCount = localPayload.subscriptions.size,
            message = msg,
        )
    }

    private fun failSync(message: String, error: Throwable): Result<CloudSyncState> {
        _syncState.value = _syncState.value.copy(status = CloudSyncStatus.ERROR, message = message)
        return Result.failure(IllegalStateException(message, error))
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (uid.isBlank() || !PlayFirebaseEnv.isFirebaseAuthReady(appContext)) {
            resetLocalSyncMetadata()
            return@withContext Result.success(Unit)
        }
        try {
            val db = namedFirestore()
            val userRef = db.collection("users").document(uid)
            for (subcollection in listOf("backups", "preferences")) {
                val snapshot = PlayFirebaseEnv.awaitTask(userRef.collection(subcollection).get())
                for (doc in snapshot.documents) {
                    PlayFirebaseEnv.awaitTask(doc.reference.delete())
                }
            }
            resetLocalSyncMetadata()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseException) {
            Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Unable to reach cloud storage on this device.", e))
        }
    }

    override suspend fun resetLocalSyncMetadata() {
        try {
            appContext.playCloudSyncStore.edit { prefs ->
                prefs.remove(SyncKeys.LAST_SYNCED_MS)
                prefs.remove(SyncKeys.SYNCED_COUNT)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
        _syncState.value = CloudSyncState(status = CloudSyncStatus.IDLE)
    }

    private suspend fun runLocalPreviewSync(): Result<CloudSyncState> {
        val count = runCatching { householdAndRatesRepository.exportBackupPayload().subscriptions.size }.getOrDefault(0)
        val nowMs = System.currentTimeMillis()
        saveSyncMetadata(nowMs, count)
        val next =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = nowMs,
                syncedItemCount = count,
                message = "Backed up $count subscription(s) in local preview",
            )
        _syncState.value = next
        return Result.success(next)
    }

    private suspend fun mergeRemoteBackupIfPresent(payloadJson: String?): Int {
        if (payloadJson.isNullOrBlank()) return 0
        val parsed = runCatching { json.decodeFromString<SubRadarBackupPayload>(payloadJson) }.getOrNull() ?: return 0
        return householdAndRatesRepository.mergeRemoteBackupPayload(parsed)
    }

    private suspend fun applyRemotePrefsIfNewer(data: Map<String, Any>?) {
        if (data == null) return
        val remoteUpdated = (data["updatedAtMs"] as? Number)?.toLong() ?: 0L
        val localLastSync = _syncState.value.lastSyncedAtMs ?: 0L
        if (remoteUpdated <= localLastSync) return
        val current = preferencesRepository.current()
        val restored =
            current.copy(
                baseCurrencyCode = (data["baseCurrencyCode"] as? String)?.takeIf { it.isNotBlank() }
                    ?: current.baseCurrencyCode,
                dynamicColorEnabled = data["dynamicColorEnabled"] as? Boolean ?: current.dynamicColorEnabled,
                darkModePreference =
                (data["darkModePreference"] as? String)?.let { raw ->
                    runCatching { DarkModePreference.valueOf(raw) }.getOrNull()
                } ?: current.darkModePreference,
                defaultReminderDays = (data["defaultReminderDays"] as? Number)?.toInt()
                    ?: current.defaultReminderDays,
                notificationsEnabled = data["notificationsEnabled"] as? Boolean ?: current.notificationsEnabled,
                reminderHour = (data["reminderHour"] as? Number)?.toInt() ?: current.reminderHour,
                reminderMinute = (data["reminderMinute"] as? Number)?.toInt() ?: current.reminderMinute,
                hapticsEnabled = data["hapticsEnabled"] as? Boolean ?: current.hapticsEnabled,
            )
        preferencesRepository.applyRestoredPreferences(restored)
    }

    private fun buildPreferencesMap(prefs: UserPreferences, updatedAtMs: Long): Map<String, Any> = mapOf(
        "baseCurrencyCode" to prefs.baseCurrencyCode,
        "dynamicColorEnabled" to prefs.dynamicColorEnabled,
        "darkModePreference" to prefs.darkModePreference.name,
        "defaultReminderDays" to prefs.defaultReminderDays.coerceIn(0, 30),
        "notificationsEnabled" to prefs.notificationsEnabled,
        "reminderHour" to prefs.reminderHour.coerceIn(0, 23),
        "reminderMinute" to prefs.reminderMinute.coerceIn(0, 59),
        "hapticsEnabled" to prefs.hapticsEnabled,
        "updatedAtMs" to updatedAtMs,
    )

    internal fun encodeBoundedBackupJson(
        payload: SubRadarBackupPayload,
        maxBytes: Int = MAX_FIRESTORE_PAYLOAD_BYTES,
    ): String {
        val full = json.encodeToString(payload)
        if (full.toByteArray(StandardCharsets.UTF_8).size <= maxBytes) {
            return full
        }
        val trimmedLogs = payload.copy(paymentLogs = payload.paymentLogs.take(200))
        val mid = json.encodeToString(trimmedLogs)
        if (mid.toByteArray(StandardCharsets.UTF_8).size <= maxBytes) {
            return mid
        }
        val keptSubs = trimmedLogs.subscriptions.take(400)
        val keptIds = keptSubs.mapTo(HashSet()) { it.id }
        val compactWithHistory =
            trimmedLogs.copy(
                subscriptions = keptSubs,
                priceHistory = trimmedLogs.priceHistory.filter { it.subscriptionId in keptIds },
                seatAllocations = trimmedLogs.seatAllocations.filter { it.subscriptionId in keptIds },
            )
        val compactWithHistoryJson = json.encodeToString(compactWithHistory)
        if (compactWithHistoryJson.toByteArray(StandardCharsets.UTF_8).size <= maxBytes) {
            return compactWithHistoryJson
        }
        val compact = compactWithHistory.copy(priceHistory = emptyList())
        return json.encodeToString(compact)
    }

    private suspend fun saveSyncMetadata(lastSyncedMs: Long, count: Int) {
        try {
            appContext.playCloudSyncStore.edit { prefs ->
                prefs[SyncKeys.LAST_SYNCED_MS] = lastSyncedMs
                prefs[SyncKeys.SYNCED_COUNT] = count
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
    }

    private object SyncKeys {
        val LAST_SYNCED_MS = longPreferencesKey("last_synced_ms")
        val SYNCED_COUNT = intPreferencesKey("synced_count")
    }

    private companion object {
        const val BACKUP_DOC_ID = "latest_ledger"
        const val PREFS_DOC_ID = "user_settings"
        const val MAX_FIRESTORE_PAYLOAD_BYTES = 490_000
    }
}
