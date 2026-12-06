package com.example.data.remote

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FacebookAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.OAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "AuthRepository"

enum class AuthErrorCode {
    INVALID_EMAIL,
    WRONG_CREDENTIALS,
    USER_DISABLED,
    EMAIL_ALREADY_IN_USE,
    WEAK_PASSWORD,
    TOO_MANY_REQUESTS,
    NETWORK_ERROR,
    PROVIDER_NOT_CONFIGURED,
    FACEBOOK_NOT_CONFIGURED,
    CANCELLED,
    UNKNOWN
}

sealed interface AuthOpResult<out T> {
    data class Success<T>(val data: T) : AuthOpResult<T>
    data class Failure(val code: AuthErrorCode, val rawMessage: String? = null) : AuthOpResult<Nothing>
}

interface AuthGateway {
    val currentUser: FirebaseUser?
    fun observeAuthState(): Flow<FirebaseUser?>
    suspend fun signInWithEmail(email: String, password: String, preferredLanguage: String): AuthOpResult<FirebaseUser>
    suspend fun registerWithEmail(
        fullName: String,
        email: String,
        phone: String?,
        password: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser>
    suspend fun sendPasswordReset(email: String): AuthOpResult<Unit>
    suspend fun signInWithGoogleIdToken(idToken: String, preferredLanguage: String): AuthOpResult<FirebaseUser>
    suspend fun signInWithFacebookToken(accessToken: String, preferredLanguage: String): AuthOpResult<FirebaseUser>
    suspend fun signInWithGitHub(activity: Activity, preferredLanguage: String): AuthOpResult<FirebaseUser>
    suspend fun reloadCurrentUser(): Result<Boolean>
    suspend fun resendVerificationEmail(): Result<Unit>
    fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit = {}
    )
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val quizRepository: QuizRepository? = null
) : AuthGateway {

    constructor(context: Context) : this(
        auth = Firebase.auth,
        quizRepository = runCatching {
            QuizRepository(FirestoreProvider.get(context), Firebase.auth)
        }.getOrNull()
    )

    override val currentUser: FirebaseUser?
        get() = auth.currentUser

    override fun observeAuthState(): Flow<FirebaseUser?> = auth.authStateFlow()

    override suspend fun signInWithEmail(
        email: String,
        password: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        return try {
            val cleanEmail = email.trim()
            val cleanPassword = password.replace("\r", "").replace("\n", "")
            val result = auth.signInWithEmailAndPassword(cleanEmail, cleanPassword).await()
            val user = result.user
                ?: return AuthOpResult.Failure(AuthErrorCode.UNKNOWN, "Authentication succeeded without user")
            syncProfileSilently(
                user = user,
                preferredLanguage = preferredLanguage,
                fullNameOverride = null,
                phoneOverride = null,
                authProvider = "email"
            )
            AuthOpResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Email sign-in failed: ${e.javaClass.simpleName}", e)
            mapException(e)
        }
    }

    override suspend fun registerWithEmail(
        fullName: String,
        email: String,
        phone: String?,
        password: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim()
        val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }
        return try {
            val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user
                ?: return AuthOpResult.Failure(AuthErrorCode.UNKNOWN, "Account created without user session")

            runCatching {
                val profileUpdate = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                user.updateProfile(profileUpdate).await()
            }

            runCatching {
                user.sendEmailVerification().await()
            }.onFailure { err ->
                Log.w(TAG, "Initial verification email failed: ${err.message}")
            }

            syncProfileSilently(
                user = user,
                preferredLanguage = preferredLanguage,
                fullNameOverride = cleanName,
                phoneOverride = cleanPhone,
                authProvider = "email"
            )
            AuthOpResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Email registration failed: ${e.javaClass.simpleName}", e)
            mapException(e)
        }
    }

    override suspend fun sendPasswordReset(email: String): AuthOpResult<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            AuthOpResult.Success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Password reset failed: ${e.javaClass.simpleName}", e)
            mapException(e)
        }
    }

    override suspend fun signInWithGoogleIdToken(
        idToken: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        return try {
            val result = auth.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            val user = result.user
                ?: return AuthOpResult.Failure(AuthErrorCode.UNKNOWN, "Google sign-in returned no user")
            syncProfileSilently(
                user = user,
                preferredLanguage = preferredLanguage,
                fullNameOverride = null,
                phoneOverride = null,
                authProvider = "google"
            )
            AuthOpResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Google sign-in credential exchange failed", e)
            mapException(e)
        }
    }

    override suspend fun signInWithFacebookToken(
        accessToken: String,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        return try {
            val result = auth.signInWithCredential(FacebookAuthProvider.getCredential(accessToken)).await()
            val user = result.user
                ?: return AuthOpResult.Failure(AuthErrorCode.UNKNOWN, "Facebook sign-in returned no user")
            syncProfileSilently(
                user = user,
                preferredLanguage = preferredLanguage,
                fullNameOverride = null,
                phoneOverride = null,
                authProvider = "facebook"
            )
            AuthOpResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Facebook sign-in credential exchange failed", e)
            mapException(e)
        }
    }

    override suspend fun signInWithGitHub(
        activity: Activity,
        preferredLanguage: String
    ): AuthOpResult<FirebaseUser> {
        return try {
            val provider = OAuthProvider.newBuilder("github.com")
                .addCustomParameter("allow_signup", "true")
                .build()
            val pending = auth.pendingAuthResult
            val result = if (pending != null) {
                pending.await()
            } else {
                auth.startActivityForSignInWithProvider(activity, provider).await()
            }
            val user = result.user
                ?: return AuthOpResult.Failure(AuthErrorCode.UNKNOWN, "GitHub sign-in returned no user")
            syncProfileSilently(
                user = user,
                preferredLanguage = preferredLanguage,
                fullNameOverride = null,
                phoneOverride = null,
                authProvider = "github"
            )
            AuthOpResult.Success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "GitHub OAuth sign-in failed", e)
            val msg = e.message.orEmpty()
            if (msg.contains("cancel", ignoreCase = true) || msg.contains("closed", ignoreCase = true)) {
                AuthOpResult.Failure(AuthErrorCode.CANCELLED, e.localizedMessage)
            } else {
                mapException(e)
            }
        }
    }

    fun attemptAutoSignIn(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        preferredLanguage: String = "en",
        onAuthSuccess: () -> Unit,
        onUnauthenticated: () -> Unit
    ) {
        if (auth.currentUser != null) {
            onAuthSuccess()
            return
        }
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onUnauthenticated()
            return
        }
        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(context, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    when (signInWithGoogleIdToken(token, preferredLanguage)) {
                        is AuthOpResult.Success -> onAuthSuccess()
                        is AuthOpResult.Failure -> onUnauthenticated()
                    }
                } else {
                    onUnauthenticated()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                onUnauthenticated()
            }
        }
    }

    fun onGoogleSignInClicked(
        context: Context,
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        preferredLanguage: String = "en",
        onAuthSuccess: () -> Unit,
        onAuthError: (AuthErrorCode, String?) -> Unit,
        onAuthCancelled: () -> Unit = {}
    ) {
        val clientId = try {
            context.getString(R.string.default_web_client_id)
        } catch (_: Exception) {
            onAuthError(AuthErrorCode.PROVIDER_NOT_CONFIGURED, "default_web_client_id not found")
            return
        }
        val activity = context as? Activity
        if (activity == null) {
            onAuthError(AuthErrorCode.UNKNOWN, "Activity context is required for Google Sign-In")
            return
        }

        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()

        scope.launch {
            try {
                val cred = credentialManager.getCredential(activity, request).credential
                if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                    when (val res = signInWithGoogleIdToken(token, preferredLanguage)) {
                        is AuthOpResult.Success -> onAuthSuccess()
                        is AuthOpResult.Failure -> onAuthError(res.code, res.rawMessage)
                    }
                } else {
                    onAuthError(AuthErrorCode.UNKNOWN, "Unexpected credential type")
                }
            } catch (e: GetCredentialCancellationException) {
                Log.w(TAG, "Google Sign-In cancelled: ${e.message}")
                onAuthCancelled()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Google Sign-In failed", e)
                val mapped = mapException(e)
                onAuthError(mapped.code, mapped.rawMessage)
            }
        }
    }

    override suspend fun reloadCurrentUser(): Result<Boolean> = try {
        val user = auth.currentUser ?: return Result.success(false)
        user.reload().await()
        if (user.isEmailVerified) {
            quizRepository?.ensureUserProfile(preferredLanguage = "en")
        }
        Result.success(user.isEmailVerified)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override suspend fun resendVerificationEmail(): Result<Unit> = try {
        val user = auth.currentUser ?: error("Not signed in")
        user.sendEmailVerification().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    override fun signOut(
        credentialManager: CredentialManager,
        scope: CoroutineScope,
        onSignOutComplete: () -> Unit
    ) {
        scope.launch {
            withContext(NonCancellable) {
                val signedOutUid = auth.currentUser?.uid
                if (!signedOutUid.isNullOrBlank()) {
                    runCatching {
                        com.example.core.notifications.OnlineQuizMessagingService.unregisterCurrentInstallation(
                            context = auth.app.applicationContext,
                            userId = signedOutUid
                        )
                    }
                }
                try {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to clear credential state: ${e.message}")
                } finally {
                    runCatching { FacebookAuthHelper.logOutIfInitialized() }
                    auth.signOut()
                    onSignOutComplete()
                }
            }
        }
    }

    private suspend fun syncProfileSilently(
        user: FirebaseUser,
        preferredLanguage: String,
        fullNameOverride: String?,
        phoneOverride: String?,
        authProvider: String
    ) {
        quizRepository?.ensureUserProfile(
            preferredLanguage = preferredLanguage,
            fullNameOverride = fullNameOverride,
            phoneOverride = phoneOverride,
            authProvider = authProvider
        )
        runCatching {
            RealtimeDatabaseManager.upsertUserNode(
                uid = user.uid,
                displayName = fullNameOverride ?: user.displayName ?: "Student",
                email = user.email.orEmpty(),
                preferredLanguage = preferredLanguage
            )
        }
    }

    private fun mapException(e: Exception): AuthOpResult.Failure {
        if (e is FirebaseNetworkException) {
            return AuthOpResult.Failure(AuthErrorCode.NETWORK_ERROR, e.localizedMessage)
        }
        if (e is FirebaseTooManyRequestsException) {
            return AuthOpResult.Failure(AuthErrorCode.TOO_MANY_REQUESTS, e.localizedMessage)
        }
        if (e is FirebaseAuthWeakPasswordException) {
            return AuthOpResult.Failure(AuthErrorCode.WEAK_PASSWORD, e.localizedMessage)
        }
        if (e is FirebaseAuthUserCollisionException) {
            return AuthOpResult.Failure(AuthErrorCode.EMAIL_ALREADY_IN_USE, e.localizedMessage)
        }
        if (e is FirebaseAuthInvalidCredentialsException) {
            return when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> AuthOpResult.Failure(AuthErrorCode.INVALID_EMAIL, e.localizedMessage)
                else -> AuthOpResult.Failure(AuthErrorCode.WRONG_CREDENTIALS, e.localizedMessage)
            }
        }
        if (e is FirebaseAuthInvalidUserException) {
            return when (e.errorCode) {
                "ERROR_USER_DISABLED" -> AuthOpResult.Failure(AuthErrorCode.USER_DISABLED, e.localizedMessage)
                else -> AuthOpResult.Failure(AuthErrorCode.WRONG_CREDENTIALS, e.localizedMessage)
            }
        }
        if (e is FirebaseAuthException) {
            return when (e.errorCode) {
                "ERROR_INVALID_EMAIL" -> AuthOpResult.Failure(AuthErrorCode.INVALID_EMAIL, e.localizedMessage)
                "ERROR_WRONG_PASSWORD",
                "ERROR_USER_NOT_FOUND",
                "ERROR_INVALID_CREDENTIAL",
                "ERROR_INVALID_LOGIN_CREDENTIALS",
                "INVALID_LOGIN_CREDENTIALS",
                "ERROR_MISSING_PASSWORD" ->
                    AuthOpResult.Failure(AuthErrorCode.WRONG_CREDENTIALS, e.localizedMessage)
                "ERROR_EMAIL_ALREADY_IN_USE" -> AuthOpResult.Failure(AuthErrorCode.EMAIL_ALREADY_IN_USE, e.localizedMessage)
                "ERROR_USER_DISABLED" -> AuthOpResult.Failure(AuthErrorCode.USER_DISABLED, e.localizedMessage)
                "ERROR_OPERATION_NOT_ALLOWED", "ERROR_CONFIGURATION_NOT_FOUND" ->
                    AuthOpResult.Failure(AuthErrorCode.PROVIDER_NOT_CONFIGURED, e.localizedMessage)
                else -> AuthOpResult.Failure(AuthErrorCode.UNKNOWN, e.localizedMessage)
            }
        }
        val msg = e.message.orEmpty()
        val code = when {
            msg.contains("auth credential is incorrect", ignoreCase = true) ||
                msg.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                msg.contains("INVALID_CREDENTIAL", ignoreCase = true) -> AuthErrorCode.WRONG_CREDENTIALS
            msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) -> AuthErrorCode.PROVIDER_NOT_CONFIGURED
            msg.contains("network", ignoreCase = true) -> AuthErrorCode.NETWORK_ERROR
            else -> AuthErrorCode.UNKNOWN
        }
        return AuthOpResult.Failure(code, e.localizedMessage)
    }
}
