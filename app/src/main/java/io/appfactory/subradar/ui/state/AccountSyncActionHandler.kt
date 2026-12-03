package io.appfactory.subradar.ui.state

import io.appfactory.subradar.AppContainer
import io.appfactory.subradar.R
import io.appfactory.subradar.platform.AccountState
import io.appfactory.subradar.platform.AppLocaleManager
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
            val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository.signInWithGoogle(action.activityContext).map { signedIn ->
                    ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                    ctx.onWidgetRefresh()
                    loc.getString(R.string.msg_signed_in_as, signedIn.displayName)
                }
            }
            true
        }
        is SubRadarAction.SignInWithEmail -> {
            val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository.signInWithEmail(action.email, action.password).map { signedIn ->
                    ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                    ctx.onWidgetRefresh()
                    loc.getString(R.string.msg_welcome_back, signedIn.displayName)
                }
            }
            true
        }
        is SubRadarAction.CreateAccountWithEmail -> {
            val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
            runAuthAction(ctx) {
                ctx.container.accountAuthRepository
                    .createAccountWithEmail(action.displayName, action.email, action.password)
                    .map { signedIn ->
                        ctx.container.cloudSyncRepository.syncNow(signedIn.uid)
                        ctx.onWidgetRefresh()
                        loc.getString(R.string.msg_account_created, signedIn.email)
                    }
            }
            true
        }
        is SubRadarAction.SendPasswordReset -> {
            val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
            ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val result = ctx.container.accountAuthRepository.sendPasswordReset(action.email)
            ctx.flags.update { it.copy(isAuthBusy = false) }
            result
                .onSuccess { ctx.onShowStatus(loc.getString(R.string.msg_password_reset_sent)) }
                .onFailure { err ->
                    ctx.flags.update {
                        it.copy(authErrorMessage = err.message ?: loc.getString(R.string.msg_err_password_reset))
                    }
                }
            true
        }
        else -> false
    }

    private suspend fun handleSyncAndDelete(action: SubRadarAction, ctx: AccountActionContext): Boolean =
        when (action) {
            SubRadarAction.SyncCloudNow -> {
                val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
                val signedIn = ctx.container.accountAuthRepository.accountState.value as? AccountState.SignedIn
                if (signedIn == null) {
                    ctx.onShowError(loc.getString(R.string.msg_err_sign_in_to_sync))
                } else {
                    ctx.container.cloudSyncRepository
                        .syncNow(signedIn.uid)
                        .onSuccess { syncState ->
                            ctx.onWidgetRefresh()
                            ctx.onShowStatus(syncState.message ?: loc.getString(R.string.msg_cloud_backup_synced))
                        }.onFailure { err ->
                            ctx.onShowError(err.message ?: loc.getString(R.string.msg_err_cloud_sync))
                        }
                }
                true
            }
            SubRadarAction.SignOutAccount -> {
                val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
                ctx.container.accountAuthRepository.signOut()
                ctx.container.cloudSyncRepository.resetLocalSyncMetadata()
                ctx.flags.update { AccountUiFlags() }
                ctx.onShowStatus(loc.getString(R.string.msg_signed_out))
                true
            }
            SubRadarAction.ConfirmDeleteAccount -> {
                executeAccountDeletion(ctx)
                true
            }
            is SubRadarAction.ReauthenticateWithGoogleAndDelete -> {
                val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
                ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
                val reauth = ctx.container.accountAuthRepository.reauthenticateWithGoogle(action.activityContext)
                if (reauth.isFailure) {
                    ctx.flags.update { it.copy(isAuthBusy = false) }
                    ctx.onShowError(reauth.exceptionOrNull()?.message ?: loc.getString(R.string.msg_err_google_reauth))
                } else {
                    executeAccountDeletion(ctx)
                }
                true
            }
            is SubRadarAction.ReauthenticateWithEmailAndDelete -> {
                val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
                ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
                val reauth = ctx.container.accountAuthRepository.reauthenticateWithEmail(action.password)
                if (reauth.isFailure) {
                    ctx.flags.update { it.copy(isAuthBusy = false) }
                    ctx.onShowError(
                        reauth.exceptionOrNull()?.message ?: loc.getString(R.string.msg_err_password_reauth),
                    )
                } else {
                    executeAccountDeletion(ctx)
                }
                true
            }
            else -> false
        }

    private suspend fun runAuthAction(ctx: AccountActionContext, block: suspend () -> Result<String>) {
        val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
        ctx.flags.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
        val result = block()
        ctx.flags.update { it.copy(isAuthBusy = false) }
        result
            .onSuccess { msg ->
                ctx.onCloseAuthModal()
                ctx.onShowStatus(msg)
            }.onFailure { err ->
                ctx.flags.update {
                    it.copy(authErrorMessage = err.message ?: loc.getString(R.string.msg_err_auth_failed))
                }
            }
    }

    private suspend fun executeAccountDeletion(ctx: AccountActionContext) {
        val loc = AppLocaleManager.localizedContext(ctx.container.appContext)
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
                ctx.onShowStatus(loc.getString(R.string.msg_cloud_account_deleted))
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
