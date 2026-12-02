package io.appfactory.subradar.platform

import android.content.Context
import io.appfactory.subradar.data.preferences.UserPreferencesRepository
import io.appfactory.subradar.data.repository.HouseholdAndRatesRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-network, zero-Firebase CloudSyncRepository for the FOSS distribution.
 */
@Suppress("UnusedPrivateProperty")
class PlatformCloudSyncRepository(
    context: Context? = null,
    householdAndRatesRepository: HouseholdAndRatesRepository? = null,
    preferencesRepository: UserPreferencesRepository? = null,
) : CloudSyncRepository {
    private val _syncState =
        MutableStateFlow(
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% on-device FOSS storage",
            ),
        )
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    override suspend fun syncNow(uid: String): Result<CloudSyncState> =
        Result.failure(UnsupportedOperationException("Cloud sync is unavailable in the offline FOSS build."))

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> = Result.success(Unit)

    override suspend fun resetLocalSyncMetadata() {
        _syncState.value =
            CloudSyncState(
                status = CloudSyncStatus.OFFLINE_ONLY,
                message = "100% on-device FOSS storage",
            )
    }
}
