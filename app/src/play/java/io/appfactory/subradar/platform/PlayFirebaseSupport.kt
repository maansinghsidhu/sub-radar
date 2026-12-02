package io.appfactory.subradar.platform

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestoreException
import io.appfactory.subradar.BuildConfig
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

internal object PlayFirebaseEnv {
    fun isRobolectricHost(): Boolean = Build.FINGERPRINT.equals("robolectric", ignoreCase = true)

    fun configuredTenantId(): String = BuildConfig.FIREBASE_TENANT_ID.trim()

    fun configuredFirestoreDbId(): String {
        val configured = BuildConfig.FIRESTORE_DATABASE_ID.trim()
        return configured.ifEmpty { "sub-radar" }
    }

    fun ensureFirebaseInitialized(context: Context): Boolean {
        if (isRobolectricHost()) return false
        if (FirebaseApp.getApps(context).isNotEmpty()) return true
        return try {
            FirebaseApp.initializeApp(context) != null
        } catch (_: IllegalStateException) {
            false
        }
    }

    fun isFirebaseAuthReady(context: Context): Boolean {
        val hasTenant = configuredTenantId().isNotEmpty()
        return hasTenant && ensureFirebaseInitialized(context)
    }

    fun resolveWebClientId(context: Context): String {
        if (BuildConfig.GOOGLE_WEB_CLIENT_ID.isNotBlank()) return BuildConfig.GOOGLE_WEB_CLIENT_ID.trim()
        val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
        return if (resId != 0) context.getString(resId).trim() else ""
    }

    tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }

    suspend fun <T> awaitTask(task: Task<T>): T = suspendCancellableCoroutine { cont ->
        task
            .addOnSuccessListener { res -> if (cont.isActive) cont.resume(res) }
            .addOnFailureListener { err -> if (cont.isActive) cont.resumeWithException(err) }
            .addOnCanceledListener { if (cont.isActive) cont.cancel() }
    }
}

internal object PlayAuthErrorMapper {
    fun map(error: Throwable): String = when (error) {
        is GetCredentialCancellationException -> "Google Sign-In was canceled."
        is NoCredentialException ->
            "No Google account is available on this device. Try Email Sign-In or continue offline."
        is GetCredentialException ->
            "Unable to sign in with Google right now. Try Email Sign-In or continue offline."
        is FirebaseAuthWeakPasswordException ->
            "Choose a stronger password with at least 6 characters."
        is FirebaseAuthUserCollisionException ->
            "An account with this email already exists. Try signing in instead."
        is FirebaseAuthInvalidUserException ->
            "No SubRadar account was found for that email address."
        is FirebaseAuthInvalidCredentialsException ->
            "That email or password didn't match. Please double-check and try again."
        is FirebaseAuthRecentLoginRequiredException ->
            "For your security, please verify your sign-in before deleting your account."
        is FirebaseAuthException -> mapAuthCode(error.errorCode)
        is FirebaseNetworkException ->
            "You appear to be offline. Connect to the internet or continue offline."
        is FirebaseTooManyRequestsException ->
            "Too many attempts right now. Please wait a minute and try again."
        is FirebaseFirestoreException -> mapFirestoreCode(error.code)
        is FirebaseException ->
            "Could not reach SubRadar Cloud right now. Your local ledger remains safe offline."
        is IllegalArgumentException ->
            error.message ?: "Please check your details and try again."
        else ->
            "Something went wrong while connecting. Your local subscriptions remain safe."
    }

    private fun mapAuthCode(code: String): String = when (code) {
        "ERROR_INVALID_EMAIL" -> "Please enter a valid email address."
        "ERROR_EMAIL_ALREADY_IN_USE" -> "An account with this email already exists. Try signing in instead."
        "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL" ->
            "That email or password didn't match. Please double-check and try again."
        "ERROR_USER_NOT_FOUND" -> "No SubRadar account was found for that email address."
        "ERROR_USER_DISABLED" -> "This account has been disabled."
        "ERROR_TOO_MANY_REQUESTS" -> "Too many attempts. Please wait a moment and try again."
        "ERROR_REQUIRES_RECENT_LOGIN" ->
            "For your security, please verify your sign-in before deleting your account."
        "ERROR_OPERATION_NOT_ALLOWED" -> "This sign-in method isn't enabled right now."
        else -> "Unable to complete sign-in right now. Please try again."
    }

    private fun mapFirestoreCode(code: FirebaseFirestoreException.Code): String = when (code) {
        FirebaseFirestoreException.Code.PERMISSION_DENIED ->
            "Cloud sync permission check failed. Please sign out and sign back in."
        FirebaseFirestoreException.Code.UNAVAILABLE ->
            "Cloud backup is temporarily unreachable. Your local ledger is safe."
        FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
            "Cloud backup timed out. Please try again on a stronger connection."
        else -> "Cloud sync couldn't finish right now. Your local ledger is safe."
    }
}
