package io.appfactory.subradar.platform

import android.app.Activity
import android.content.Context
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.ClearCredentialException
import androidx.credentials.exceptions.GetCredentialException
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import com.google.firebase.FirebaseException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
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
import java.io.IOException

private val Context.playPreviewAccountStore: DataStore<Preferences> by preferencesDataStore(name = "play_oauth_preview")

/**
 * Play-flavor AccountAuthRepository with strict Identity Platform tenant isolation
 * (`BuildConfig.FIREBASE_TENANT_ID` = `"sub-radar-c4yr3"`), Credential Manager Google Sign-In,
 * Email/Password auth, safe re-authentication before account deletion, and clean Local Preview
 * fallback when `google-services.json` is absent (e.g., public CI).
 */
@Suppress("TooManyFunctions")
class PlatformAccountAuthRepository(
    context: Context,
    scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : AccountAuthRepository {
    private val appContext = context.applicationContext
    private val webClientId = PlayFirebaseEnv.resolveWebClientId(appContext)
    private val _accountState = MutableStateFlow<AccountState>(AccountState.SignedOut)

    override val accountState: StateFlow<AccountState> = _accountState.asStateFlow()

    override val capabilities: AuthCapabilities
        get() {
            val liveFirebase = PlayFirebaseEnv.isFirebaseAuthReady(appContext)
            return AuthCapabilities(
                isSignInSupported = true,
                isEmailAuthSupported = true,
                isCloudSyncSupported = true,
                isLiveFirebaseConfigured = liveFirebase,
                providerLabel = if (liveFirebase) "Google & Email Cloud Sync" else "Cloud Account",
            )
        }

    init {
        scope.launch { restoreInitialState() }
    }

    private fun tenantAuth(): FirebaseAuth {
        val tenantId = PlayFirebaseEnv.configuredTenantId()
        check(tenantId.isNotEmpty()) { "FIREBASE_TENANT_ID must be configured for Play flavor." }
        return FirebaseAuth.getInstance().apply {
            if (this.tenantId != tenantId) {
                setTenantId(tenantId)
            }
        }
    }

    private fun isLiveFirebaseReady(): Boolean = PlayFirebaseEnv.isFirebaseAuthReady(appContext)

    private fun isLiveGoogleReady(): Boolean = isLiveFirebaseReady() && webClientId.isNotBlank()

    private suspend fun restoreInitialState() {
        try {
            if (isLiveFirebaseReady()) {
                tenantAuth().currentUser?.let { user ->
                    _accountState.value = mapFirebaseUser(user)
                }
            } else {
                val prefs =
                    appContext.playPreviewAccountStore.data
                        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
                        .first()
                if (prefs[PreviewKeys.SIGNED_IN] == true) {
                    _accountState.value = readPreviewAccount(prefs)
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IllegalStateException) {
            // Non-fatal Firebase initialization fallback
        } catch (_: SecurityException) {
            // Non-fatal security provider fallback
        }
    }

    override suspend fun signInWithGoogle(activityContext: Context): Result<AccountState.SignedIn> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        if (!isLiveGoogleReady() || activity == null) {
            if (io.appfactory.subradar.BuildConfig.DEBUG || PlayFirebaseEnv.isRobolectricHost()) {
                return activatePreviewSession(displayName = "Google Demo Account", email = "demo@subradar.app")
            }
            return Result.failure(
                IllegalStateException(
                    "Google Sign-In is unavailable right now. Continue offline or try email sign-in.",
                ),
            )
        }
        return executeAuth {
            val googleCred = requestGoogleTokenCredential(activity)
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().signInWithCredential(firebaseCred))
            val user = checkNotNull(authResult.user) { "Firebase Auth returned null user." }
            val signedIn =
                AccountState.SignedIn(
                    uid = user.uid,
                    displayName = user.displayName ?: googleCred.displayName ?: "Google User",
                    email = user.email ?: googleCred.id,
                    provider = AuthProvider.GOOGLE_FIREBASE,
                    isPreviewSession = false,
                )
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun signInWithEmail(email: String, password: String): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val validationError = validateCredentials(cleanEmail, password, requireLength = false)
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))
        if (!isLiveFirebaseReady()) {
            if (io.appfactory.subradar.BuildConfig.DEBUG || PlayFirebaseEnv.isRobolectricHost()) {
                val fallbackName = cleanEmail.substringBefore("@").ifBlank { "SubRadar Member" }
                return activatePreviewSession(fallbackName, cleanEmail)
            }
            return Result.failure(
                IllegalStateException(
                    "Cloud sign-in is unavailable right now. Your local ledger remains safe offline.",
                ),
            )
        }
        return executeAuth {
            val authResult = PlayFirebaseEnv.awaitTask(tenantAuth().signInWithEmailAndPassword(cleanEmail, password))
            val user = checkNotNull(authResult.user) { "Missing signed-in user." }
            val signedIn = mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE)
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun createAccountWithEmail(
        displayName: String,
        email: String,
        password: String,
    ): Result<AccountState.SignedIn> {
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().take(64)
        val validationError = validateCredentials(cleanEmail, password, requireLength = true)
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))
        if (!isLiveFirebaseReady()) {
            if (io.appfactory.subradar.BuildConfig.DEBUG || PlayFirebaseEnv.isRobolectricHost()) {
                val fallbackName = cleanName.ifBlank { cleanEmail.substringBefore("@").ifBlank { "SubRadar Member" } }
                return activatePreviewSession(fallbackName, cleanEmail)
            }
            return Result.failure(
                IllegalStateException("Cloud account creation is unavailable right now. Continue offline anytime."),
            )
        }
        return executeAuth {
            val authResult =
                PlayFirebaseEnv.awaitTask(tenantAuth().createUserWithEmailAndPassword(cleanEmail, password))
            val user = checkNotNull(authResult.user) { "Missing created user." }
            if (cleanName.isNotBlank()) {
                val update = UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                runCatching { PlayFirebaseEnv.awaitTask(user.updateProfile(update)) }
            }
            val signedIn = mapFirebaseUser(user, AuthProvider.EMAIL_FIREBASE, cleanName.ifBlank { null })
            _accountState.value = signedIn
            signedIn
        }
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> {
        val cleanEmail = email.trim()
        if (!EMAIL_PATTERN.matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Please enter a valid email address."))
        }
        if (!isLiveFirebaseReady()) {
            return Result.success(Unit)
        }
        return executeAuth {
            PlayFirebaseEnv.awaitTask(tenantAuth().sendPasswordResetEmail(cleanEmail))
            Unit
        }
    }

    override suspend fun reauthenticateWithGoogle(activityContext: Context): Result<Unit> {
        val activity = PlayFirebaseEnv.unwrapActivity(activityContext)
        if (!isLiveGoogleReady() || activity == null) {
            safePreviewStoreEdit { it[PreviewKeys.LAST_SIGN_IN_MS] = System.currentTimeMillis() }
            return Result.success(Unit)
        }
        return executeAuth {
            val googleCred = requestGoogleTokenCredential(activity)
            val user =
                tenantAuth().currentUser
                    ?: throw IllegalStateException("Please sign in first before verifying your account.")
            val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
            PlayFirebaseEnv.awaitTask(user.reauthenticate(firebaseCred))
            Unit
        }
    }

    override suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
        if (password.isBlank()) {
            return Result.failure(IllegalArgumentException("Please enter your password to confirm."))
        }
        if (!isLiveFirebaseReady()) {
            safePreviewStoreEdit { it[PreviewKeys.LAST_SIGN_IN_MS] = System.currentTimeMillis() }
            return Result.success(Unit)
        }
        return executeAuth {
            val user =
                tenantAuth().currentUser
                    ?: throw IllegalStateException("Please sign in first before verifying your account.")
            val email =
                user.email?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("No email address associated with this account.")
            val credential = EmailAuthProvider.getCredential(email, password)
            PlayFirebaseEnv.awaitTask(user.reauthenticate(credential))
            Unit
        }
    }

    override suspend fun signOut() {
        if (isLiveFirebaseReady()) {
            runCatching { tenantAuth().signOut() }
            try {
                CredentialManager.create(appContext).clearCredentialState(ClearCredentialStateRequest())
            } catch (e: CancellationException) {
                throw e
            } catch (_: ClearCredentialException) {
                // Non-fatal credential clear guard
            }
        }
        clearPreviewStore()
        _accountState.value = AccountState.SignedOut
    }

    override suspend fun deleteAccount(beforeAuthDelete: suspend (uid: String) -> Result<Unit>): DeleteAccountResult {
        if (!isLiveFirebaseReady()) {
            return deletePreviewAccount(beforeAuthDelete)
        }
        val user =
            tenantAuth().currentUser
                ?: return DeleteAccountResult.Failure("No signed-in cloud account found.")
        val provider = resolveProvider(user)
        val email = user.email.orEmpty()
        val lastSignInMs = user.metadata?.lastSignInTimestamp ?: 0L
        if (lastSignInMs <= 0L || (System.currentTimeMillis() - lastSignInMs) > RECENT_LOGIN_WINDOW_MS) {
            return DeleteAccountResult.RequiresRecentLogin(
                provider = provider,
                email = email,
                message = "For your security, please verify your sign-in before deleting your account.",
            )
        }
        val cloudCleanup = beforeAuthDelete(user.uid)
        if (cloudCleanup.isFailure) {
            val msg =
                cloudCleanup.exceptionOrNull()?.let { PlayAuthErrorMapper.map(it) }
                    ?: "Couldn't remove cloud backup right now. Please try again."
            return DeleteAccountResult.Failure(msg)
        }
        return try {
            PlayFirebaseEnv.awaitTask(user.delete())
            signOut()
            DeleteAccountResult.Success
        } catch (e: CancellationException) {
            throw e
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            DeleteAccountResult.RequiresRecentLogin(
                provider = provider,
                email = email,
                message = "Please verify your sign-in again to permanently delete your account.",
            )
        } catch (e: FirebaseException) {
            DeleteAccountResult.Failure(PlayAuthErrorMapper.map(e))
        }
    }

    private suspend fun deletePreviewAccount(
        beforeAuthDelete: suspend (uid: String) -> Result<Unit>,
    ): DeleteAccountResult {
        val current =
            _accountState.value as? AccountState.SignedIn
                ?: return DeleteAccountResult.Failure("No signed-in account found.")
        val cleanup = beforeAuthDelete(current.uid)
        if (cleanup.isFailure) {
            return DeleteAccountResult.Failure("Unable to clear cloud backup right now.")
        }
        clearPreviewStore()
        _accountState.value = AccountState.SignedOut
        return DeleteAccountResult.Success
    }

    private suspend fun requestGoogleTokenCredential(activity: Activity): GoogleIdTokenCredential {
        val googleIdOption =
            GetGoogleIdOption
                .Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(webClientId)
                .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
        val result = CredentialManager.create(activity).getCredential(activity, request)
        val credential = result.credential as? CustomCredential
        if (credential?.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            throw IllegalStateException("Unexpected credential returned by Credential Manager")
        }
        return GoogleIdTokenCredential.createFrom(credential.data)
    }

    private suspend fun <T> executeAuth(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: GetCredentialException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
    } catch (e: GoogleIdTokenParsingException) {
        Result.failure(IllegalStateException("Google credential could not be verified.", e))
    } catch (e: FirebaseException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
    } catch (e: IllegalArgumentException) {
        Result.failure(e)
    } catch (e: IllegalStateException) {
        Result.failure(IllegalStateException(PlayAuthErrorMapper.map(e), e))
    } catch (e: SecurityException) {
        Result.failure(IllegalStateException("Device authentication services are unavailable right now.", e))
    }

    private suspend fun activatePreviewSession(displayName: String, email: String): Result<AccountState.SignedIn> {
        val signedIn =
            AccountState.SignedIn(
                uid = "preview-${email.hashCode().toUInt()}",
                displayName = displayName,
                email = email,
                provider = AuthProvider.LOCAL_PREVIEW,
                isPreviewSession = true,
            )
        safePreviewStoreEdit { prefs ->
            prefs[PreviewKeys.SIGNED_IN] = true
            prefs[PreviewKeys.UID] = signedIn.uid
            prefs[PreviewKeys.NAME] = signedIn.displayName
            prefs[PreviewKeys.EMAIL] = signedIn.email
            prefs[PreviewKeys.LAST_SIGN_IN_MS] = System.currentTimeMillis()
        }
        _accountState.value = signedIn
        return Result.success(signedIn)
    }

    private suspend fun clearPreviewStore() {
        safePreviewStoreEdit { prefs ->
            prefs[PreviewKeys.SIGNED_IN] = false
            prefs.remove(PreviewKeys.UID)
            prefs.remove(PreviewKeys.NAME)
            prefs.remove(PreviewKeys.EMAIL)
            prefs.remove(PreviewKeys.LAST_SIGN_IN_MS)
        }
    }

    private suspend fun safePreviewStoreEdit(transform: (MutablePreferences) -> Unit) {
        try {
            appContext.playPreviewAccountStore.edit(transform)
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            // Non-fatal DataStore guard
        } catch (_: IllegalStateException) {
            // Non-fatal closed DataStore guard
        }
    }

    private fun readPreviewAccount(prefs: Preferences): AccountState.SignedIn = AccountState.SignedIn(
        uid = prefs[PreviewKeys.UID] ?: "preview-user",
        displayName = prefs[PreviewKeys.NAME] ?: "SubRadar Member",
        email = prefs[PreviewKeys.EMAIL] ?: "demo@subradar.app",
        provider = AuthProvider.LOCAL_PREVIEW,
        isPreviewSession = true,
    )

    private fun mapFirebaseUser(
        user: FirebaseUser,
        fallbackProvider: AuthProvider = resolveProvider(user),
        overrideName: String? = null,
    ): AccountState.SignedIn = AccountState.SignedIn(
        uid = user.uid,
        displayName =
        overrideName
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: user.email?.substringBefore("@")
            ?: "SubRadar User",
        email = user.email.orEmpty(),
        provider = fallbackProvider,
        isPreviewSession = false,
    )

    private fun resolveProvider(user: FirebaseUser): AuthProvider {
        val ids = user.providerData.map { it.providerId }
        return when {
            GoogleAuthProvider.PROVIDER_ID in ids -> AuthProvider.GOOGLE_FIREBASE
            EmailAuthProvider.PROVIDER_ID in ids -> AuthProvider.EMAIL_FIREBASE
            else -> AuthProvider.EMAIL_FIREBASE
        }
    }

    private fun validateCredentials(email: String, password: String, requireLength: Boolean): String? = when {
        !EMAIL_PATTERN.matches(email) -> "Please enter a valid email address."
        password.isBlank() -> "Please enter your password."
        requireLength && password.length < 6 -> "Password must be at least 6 characters."
        else -> null
    }

    private object PreviewKeys {
        val SIGNED_IN = booleanPreferencesKey("preview_signed_in")
        val UID = stringPreferencesKey("preview_uid")
        val NAME = stringPreferencesKey("preview_name")
        val EMAIL = stringPreferencesKey("preview_email")
        val LAST_SIGN_IN_MS = longPreferencesKey("preview_last_sign_in_ms")
    }

    private companion object {
        const val RECENT_LOGIN_WINDOW_MS = 5 * 60 * 1000L
        val EMAIL_PATTERN = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }
}
