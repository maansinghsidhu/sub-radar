package io.appfactory.subradar

import android.content.Context
import io.appfactory.subradar.platform.AccountAuthRepository
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AuthCapabilities
import io.appfactory.subradar.platform.AuthProvider
import io.appfactory.subradar.platform.CloudSyncRepository
import io.appfactory.subradar.platform.CloudSyncState
import io.appfactory.subradar.platform.CloudSyncStatus
import io.appfactory.subradar.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAccountAuthRepository(
    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = true,
            isEmailAuthSupported = true,
            isCloudSyncSupported = true,
            isLiveFirebaseConfigured = true,
            providerLabel = "Firebase Auth",
        ),
) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    var requireRecentLoginOnDelete: Boolean = false
    var googleSignInError: Throwable? = null
    var emailSignInError: Throwable? = null
    var createAccountError: Throwable? = null
    var passwordResetError: Throwable? = null
    var reauthError: Throwable? = null
    var deleteFailureMessage: String? = null

    var signInGoogleCalls: Int = 0
        private set
    val signInEmailCalls = mutableListOf<Pair<String, String>>()
    val createAccountCalls = mutableListOf<Triple<String, String, String>>()
    val passwordResetCalls = mutableListOf<String>()
    var reauthGoogleCalls: Int = 0
        private set
    val reauthEmailCalls = mutableListOf<String>()
    var signOutCalls: Int = 0
        private set
    var deleteAccountCalls: Int = 0
        private set

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        signInGoogleCalls += 1
        googleSignInError?.let { return Result.failure(it) }
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-google-1",
                displayName = "Alex Mercer",
                email = "alex@subradar.app",
                provider = AuthProvider.GOOGLE_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        signInEmailCalls += email to password
        emailSignInError?.let { return Result.failure(it) }
        val trimmedEmail = email.trim()
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-1",
                displayName = trimmedEmail.substringBefore("@").ifBlank { "Member" },
                email = trimmedEmail,
                provider = AuthProvider.EMAIL_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        createAccountCalls += Triple(displayName, email, password)
        createAccountError?.let { return Result.failure(it) }
        val trimmedEmail = email.trim()
        val resolvedName = displayName.trim().ifBlank { trimmedEmail.substringBefore("@").ifBlank { "Member" } }
        val signedIn =
            AccountState.SignedIn(
                uid = "uid-email-new",
                displayName = resolvedName,
                email = trimmedEmail,
                provider = AuthProvider.EMAIL_FIREBASE,
            )
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        passwordResetCalls += email.trim()
        passwordResetError?.let { return Result.failure(it) }
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        reauthGoogleCalls += 1
        reauthError?.let { return Result.failure(it) }
        requireRecentLoginOnDelete = false
        return Result.success(Unit)
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        reauthEmailCalls += password
        reauthError?.let { return Result.failure(it) }
        requireRecentLoginOnDelete = false
        return Result.success(Unit)
    }

    override suspend fun signOut() {
        signOutCalls += 1
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        deleteAccountCalls += 1
        val current = _accountState.value as? AccountState.SignedIn
        val result =
            when {
                current == null -> DeleteAccountResult.Failure("No signed-in account.")
                requireRecentLoginOnDelete ->
                    DeleteAccountResult.RequiresRecentLogin(
                        provider = current.provider,
                        email = current.email,
                        message = "Please verify your sign-in before deleting your account.",
                    )
                deleteFailureMessage != null -> DeleteAccountResult.Failure(deleteFailureMessage.orEmpty())
                else -> {
                    val cleanupResult = beforeAuthDelete(current.uid)
                    if (cleanupResult.isFailure) {
                        DeleteAccountResult.Failure(
                            cleanupResult.exceptionOrNull()?.message ?: "Could not delete cloud backup.",
                        )
                    } else {
                        _accountState.value = AccountState.SignedOut
                        DeleteAccountResult.Success
                    }
                }
            }
        return result
    }
}

class FakeCloudSyncRepository : CloudSyncRepository {
    private val _syncState = MutableStateFlow(CloudSyncState())
    override val syncState: StateFlow<CloudSyncState> = _syncState.asStateFlow()

    val syncCalls = mutableListOf<String>()
    val deletedUids = mutableListOf<String>()
    var resetMetadataCalls: Int = 0
        private set

    var syncError: Throwable? = null
    var deleteError: Throwable? = null
    var syncedCountOverride: Int = 3

    override suspend fun syncNow(uid: String): Result<CloudSyncState> {
        syncCalls += uid
        syncError?.let { err ->
            _syncState.value =
                CloudSyncState(
                    status = CloudSyncStatus.ERROR,
                    message = err.message ?: "Sync failed",
                )
            return Result.failure(err)
        }
        val next =
            CloudSyncState(
                status = CloudSyncStatus.SYNCED,
                lastSyncedAtMs = 1_750_000_000_000L,
                syncedItemCount = syncedCountOverride,
                message = "Synced $syncedCountOverride subscriptions",
            )
        _syncState.value = next
        return Result.success(next)
    }

    override suspend fun deleteUserCloudData(uid: String): Result<Unit> {
        deletedUids += uid
        deleteError?.let { return Result.failure(it) }
        return Result.success(Unit)
    }

    override suspend fun resetLocalSyncMetadata() {
        resetMetadataCalls += 1
        _syncState.value = CloudSyncState()
    }
}
