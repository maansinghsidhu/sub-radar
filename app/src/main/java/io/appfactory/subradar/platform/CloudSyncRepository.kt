package io.appfactory.subradar.platform

import kotlinx.coroutines.flow.StateFlow

enum class CloudSyncStatus(val label: String) {
    IDLE("Ready"),
    SYNCING("Syncing"),
    SYNCED("Synced"),
    ERROR("Needs Attention"),
    OFFLINE_ONLY("Offline Only"),
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.IDLE,
    val lastSyncedAtMs: Long? = null,
    val syncedItemCount: Int = 0,
    val message: String? = null,
)

/**
 * Flavor-isolated cloud backup and sync contract.
 * - `foss`: strictly offline-only no-op (zero network requests or Firebase references).
 * - `play`: backs up ledger & preferences to SubRadar's isolated named Firestore database.
 */
interface CloudSyncRepository {
    val syncState: StateFlow<CloudSyncState>

    suspend fun syncNow(uid: String): Result<CloudSyncState>

    suspend fun deleteUserCloudData(uid: String): Result<Unit>

    suspend fun resetLocalSyncMetadata()
}
