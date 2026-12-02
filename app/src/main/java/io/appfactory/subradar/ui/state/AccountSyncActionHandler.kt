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

internal data class AccountActionContext(
    val container: AppContainer,
    val flags: MutableStateFlow<AccountUiFlags>,
    val onCloseAuthModal: () -> Unit,
    val onShowStatus: (String) -> Unit,
    val onShowError: (String) -> Unit,
    val onWidgetRefresh: () -> Unit,
)

internal object AccountSyncActionHandler {
    suspend fun handle(action: SubRadarAction, ctx: AccountActionContext): Boolean =
        handleAuth(action, ctx) || handleSyncAndDelete(action, ctx)

    private suspend fun handleAuth(action: SubRadarAction, ctx: AccountActionContext): Boolean = when (action) {
        is SubRadarAction.SignInWithGoogle -> {
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository.signInWithGoogle(action.activityContext).map { signedIn ->
                    ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                    ctx.onWidgetRefresh()
                    "Signed in as ${signedIn.displayName}"
                }
            }
            true
        }
        is SubRadarAction.SignInWithEmail -> {
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository.signInWithEmail(action.email, action.password).map { signedIn ->
                    ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                    ctx.onWidgetRefresh()
                    "Welcome back, ${signedIn.displayName}"
                }
            }
            true
        }
        is SubRadarAction.CreateAccountWithEmail -> {
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository
                    .createAccountWithEmail(action.displayName, action.email, action.password)
                    .map { signedIn ->
                        ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                        ctx.onWidgetRefresh()
                        "Account created for ${signedIn.email}"
                    }
            }
            true
        }
        is SubRadarAction.SendPasswordReset -> {
            ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val result = ctx.container.accountAuthRepository.sendPasswordReset(action.email)
            ctx.flags.update { it.copy(isAuthBusy = false) }
            result
                .onSuccess { ctx.onShowStatus("Password reset email sent if an account exists.") }
                .onFailure { err ->
                    ctx.flags.update { it.copy(authErrorMessage = err.message ?: "Unable to send reset email.") }
                }
            true
        }
        else -> false
    }

    private suspend fun handleSyncAndDelete(action: SubRadarAction, ctx: AccountActionContext): Boolean =
        when (action) {
            SubRadarAction.SyncCloudNow -> {
                val signedIn = ctx.container.accountAuthRepository.accountState.value as? AccountState.SignedIn
                if (signedIn == null) {
                    ctx.onShowError("Sign in first to sync your ledger to the cloud.")
                } else {
                    ctx.container.cloudSyncRepository
                        .syncNow(signedIn.uid)
                        .onSuccess { syncState ->
                            ctx.onWidgetRefresh()
                            ctx.onShowStatus(syncState.message ?: "Cloud backup synced")
                        }.onFailure { err ->
                            ctx.onShowError(err.message ?: "Cloud sync couldn't finish right now.")
                        }
                }
                true
            }
            SubRadarAction.SignOutAccount -> {
                ctx.container.accountAuthRepository.signOut()
                ctx.container.cloudSyncRepository.resetLocalSyncMetadata()
                ctx.flags.update { AccountUiFlags() }
                ctx.onShowStatus("Signed out. Your local subscriptions remain safely on this device.")
                true
            }
            SubRadarAction.ConfirmDeleteAccount -> {
                executeAccountDeletion(ctx)
                true
            }
            is SubRadarAction.ReauthenticateWithGoogleAndDelete -> {
                ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
                val reauth = ctx.container.accountAuthRepository.reauthenticateWithGoogle(action.activityContext)
                if (reauth.isFailure) {
                    ctx.flags.update { it.copy(isAuthBusy = false) }
                    ctx.onShowError(reauth.exceptionOrNull()?.message ?: "Google verification failed.")
                } else {
                    executeAccountDeletion(ctx)
                }
                true
            }
            is SubRadarAction.ReauthenticateWithEmailAndDelete -> {
                ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
                val reauth = ctx.container.accountAuthRepository.reauthenticateWithEmail(action.password)
                if (reauth.isFailure) {
                    ctx.flags.update { it.copy(isAuthBusy = false) }
                    ctx.onShowError(reauth.exceptionOrNull()?.message ?: "Password verification failed.")
                } else {
                    executeAccountDeletion(ctx)
                }
                true
            }
            else -> false
        }

    private suspend fun runAuthAction(
        ctx: AccountActionContext,
        block: suspend () -> Result<String>,
    ) {
        ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        val result = block()
        ctx.flags.update { it.copy(isAuthBusy = false) }
        result
            .onSuccess { msg ->
                ctx.onCloseAuthModal()
                ctx.onShowStatus(msg)
            }.onFailure { err ->
                ctx.flags.update { it.copy(authErrorMessage = err.message ?: "Authentication could not be completed.") }
            }
    }

    private suspend fun executeAccountDeletion(ctx: AccountActionContext) {
        ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        val result =
            ctx.container.accountAuthRepository.deleteAccount { uid ->
                ctx.container.cloudSyncRepository.deleteUserCloudData(uid)
            }
        ctx.flags.update { it.copy(isAuthBusy = false) }
        when (result) {
            DeleteAccountResult.Success -> {
                ctx.container.cloudSyncRepository.resetLocalSyncMetadata()
                ctx.flags.update { AccountUiFlags() }
                ctx.onShowStatus("Cloud account deleted. Your local ledger remains offline.")
            }
            is DeleteAccountResult.RequiresRecentLogin -> {
                ctx.flags.update {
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
                ctx.flags.update { it.copy(pendingReauthChallenge = null) }
                ctx.onShowError(result.message)
            }
        }
    }
}
