package io.appfactory.subradar.platform

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Zero-GMS, 100% offline FOSS account repository for F-Droid and GitHub Releases.
 */
@Suppress("UnusedPrivateProperty")
class PlatformAccountAuthRepository(private val context: Context? = null) : AccountAuthRepository {
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)
    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities =
        AuthCapabilities(
            isSignInSupported = false,
            isEmailAuthSupported = false,
            isCloudSyncSupported = false,
            isLiveFirebaseConfigured = false,
            providerLabel = "100% Offline (FOSS)",
        )

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun sendPasswordReset(email: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> =
        Result.failure(UnsupportedOperationException("Cloud accounts are disabled in the offline FOSS build."))

    override suspend fun signOut() {
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult = DeleteAccountResult.Success
}
