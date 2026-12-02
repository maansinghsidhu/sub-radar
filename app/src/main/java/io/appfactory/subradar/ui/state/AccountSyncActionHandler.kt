package io.appfactory.subradar.ui.state

import io.appfactory.subradar.AppContainer
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.DeleteAccountResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal data class AccountUiFlags(
    val isAuthBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val pendingReauthChallenge: PendingReauthChallenge? = null,
)

internal object AccountSyncActionHandler {
    suspend fun handle(
        action: SubRadarAction,
        container: AppContainer,
        flags: MutableStateFlow<AccountUiFlags>,
        onCloseAuthModal: () -> Unit,
        onShowStatus: (String) -> Unit,
        onShowError: (String) -> Unit,
        onWidgetRefresh: () -> Unit,
    ): Boolean = handleAuth(action, container, flags, onCloseAuthModal, onShowStatus, onWidgetRefresh) ||
        handleSyncAndDelete(action, container, flags, onShowStatus, onShowError, onWidgetRefresh)

    private suspend fun handleAuth(
        action: SubRadarAction,
        container: AppContainer,
        flags: MutableStateFlow<AccountUiFlags>,
        onCloseAuthModal: () -> Unit,
        onShowStatus: (String) -> Unit,
        onWidgetRefresh: () -> Unit,
    ): Boolean = when (action) {
        is SubRadarAction.SignInWithGoogle -> {
            runAuthAction(flags, onCloseAuthModal, onShowStatus) {
                container.accountAuthRepository.signInWithGoogle(action.activityContext).map { signedIn ->
                    container.cloudSyncRepository.syncNow(signedIn.uid)
                    onWidgetRefresh()
                    "Signed in as ${signedIn.displayName}"
                }
            }
            true
        }
        is SubRadarAction.SignInWithEmail -> {
            runAuthAction(flags, onCloseAuthModal, onShowStatus) {
                container.accountAuthRepository.signInWithEmail(action.email, action.password).map { signedIn ->
                    container.cloudSyncRepository.syncNow(signedIn.uid)
                    onWidgetRefresh()
                    "Welcome back, ${signedIn.displayName}"
                }
            }
            true
        }
        is SubRadarAction.CreateAccountWithEmail -> {
            runAuthAction(flags, onCloseAuthModal, onShowStatus) {
                container.accountAuthRepository
                    .createAccountWithEmail(action.displayName, action.email, action.password)
                    .map { signedIn ->
                        container.cloudSyncRepository.syncNow(signedIn.uid)
                        onWidgetRefresh()
                        "Account created for ${signedIn.email}"
                    }
            }
            true
        }
        is SubRadarAction.SendPasswordReset -> {
            flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val result = container.accountAuthRepository.sendPasswordReset(action.email)
            flags.update { it.copy(isAuthBusy = false) }
            result
                .onSuccess { onShowStatus("Password reset email sent if an account exists.") }
                .onFailure { err ->
                    flags.update { it.copy(authErrorMessage = err.message ?: "Unable to send reset email.") }
                }
            true
        }
        else -> false
    }

    private suspend fun handleSyncAndDelete(
        action: SubRadarAction,
        container: AppContainer,
        flags: MutableStateFlow<AccountUiFlags>,
        onShowStatus: (String) -> Unit,
        onShowError: (String) -> Unit,
        onWidgetRefresh: () -> Unit,
    ): Boolean = when (action) {
        SubRadarAction.SyncCloudNow -> {
            val signedIn = container.accountAuthRepository.accountState.value as? AccountState.SignedIn
            if (signedIn == null) {
                onShowError("Sign in first to sync your ledger to the cloud.")
            } else {
                container.cloudSyncRepository
                    .syncNow(signedIn.uid)
                    .onSuccess { syncState ->
                        onWidgetRefresh()
                        onShowStatus(syncState.message ?: "Cloud backup synced")
                    }.onFailure { err ->
                        onShowError(err.message ?: "Cloud sync couldn't finish right now.")
                    }
            }
            true
        }
        SubRadarAction.SignOutAccount -> {
            container.accountAuthRepository.signOut()
            container.cloudSyncRepository.resetLocalSyncMetadata()
            flags.update { AccountUiFlags() }
            onShowStatus("Signed out. Your local subscriptions remain safely on this device.")
            true
        }
        SubRadarAction.ConfirmDeleteAccount -> {
            executeAccountDeletion(container, flags, onShowStatus, onShowError)
            true
        }
        is SubRadarAction.ReauthenticateWithGoogleAndDelete -> {
            flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val reauth = container.accountAuthRepository.reauthenticateWithGoogle(action.activityContext)
            if (reauth.isFailure) {
                flags.update { it.copy(isAuthBusy = false) }
                onShowError(reauth.exceptionOrNull()?.message ?: "Google verification failed.")
            } else {
                executeAccountDeletion(container, flags, onShowStatus, onShowError)
            }
            true
        }
        is SubRadarAction.ReauthenticateWithEmailAndDelete -> {
            flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val reauth = container.accountAuthRepository.reauthenticateWithEmail(action.password)
            if (reauth.isFailure) {
                flags.update { it.copy(isAuthBusy = false) }
                onShowError(reauth.exceptionOrNull()?.message ?: "Password verification failed.")
            } else {
                executeAccountDeletion(container, flags, onShowStatus, onShowError)
            }
            true
        }
        else -> false
    }

    private suspend fun runAuthAction(
        flags: MutableStateFlow<AccountUiFlags>,
        onCloseAuthModal: () -> Unit,
        onShowStatus: (String) -> Unit,
        block: suspend () -> Result<String>,
    ) {
        flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        val result = block()
        flags.update { it.copy(isAuthBusy = false) }
        result
            .onSuccess { msg ->
                onCloseAuthModal()
                onShowStatus(msg)
            }.onFailure { err ->
                flags.update { it.copy(authErrorMessage = err.message ?: "Authentication could not be completed.") }
            }
    }

    private suspend fun executeAccountDeletion(
        container: AppContainer,
        flags: MutableStateFlow<AccountUiFlags>,
        onShowStatus: (String) -> Unit,
        onShowError: (String) -> Unit,
    ) {
        flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        val result =
            container.accountAuthRepository.deleteAccount { uid ->
                container.cloudSyncRepository.deleteUserCloudData(uid)
            }
        flags.update { it.copy(isAuthBusy = false) }
        when (result) {
            DeleteAccountResult.Success -> {
                container.cloudSyncRepository.resetLocalSyncMetadata()
                flags.update { AccountUiFlags() }
                onShowStatus("Cloud account deleted. Your local ledger remains offline.")
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                flags.update {
                    it.copy(
                        pendingReauthChallenge =
                        PendingReauthChallenge(
                            provider = result.provider,
                            email = result.email,
                            message = result.message,
                        ),
                    )
                }
            }
            is DeleteAccountResult.Failure -> {
                flags.update { it.copy(pendingReauthChallenge = null) }
                onShowError(result.message)
            }
        }
    }
}
