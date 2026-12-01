package com.example.data.remote

import android.content.Context
import androidx.activity.result.ActivityResultRegistryOwner
import com.example.R
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.FacebookSdk
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult

/**
 * Wraps the official Facebook Login SDK cleanly without crashing on cold start when
 * Meta App ID / Client Token placeholders have not yet been replaced in strings.xml.
 */
object FacebookAuthHelper {
    @Volatile
    private var sdkInitialized = false

    fun isConfigured(context: Context): Boolean {
        val appId = runCatching { context.getString(R.string.facebook_app_id).trim() }.getOrDefault("")
        val clientToken = runCatching { context.getString(R.string.facebook_client_token).trim() }.getOrDefault("")
        return appId.isNotBlank() &&
            appId != "YOUR_FACEBOOK_APP_ID" &&
            appId.all { it.isDigit() } &&
            clientToken.isNotBlank() &&
            clientToken != "YOUR_FACEBOOK_CLIENT_TOKEN"
    }

    fun launchLogin(
        context: Context,
        onTokenReceived: (String) -> Unit,
        onCancelled: () -> Unit,
        onNotConfigured: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isConfigured(context)) {
            onNotConfigured()
            return
        }
        val owner = context as? ActivityResultRegistryOwner
        if (owner == null) {
            onError("Activity context required for Facebook Login")
            return
        }

        try {
            if (!sdkInitialized) {
                val appId = context.getString(R.string.facebook_app_id).trim()
                val clientToken = context.getString(R.string.facebook_client_token).trim()
                FacebookSdk.setApplicationId(appId)
                FacebookSdk.setClientToken(clientToken)
                FacebookSdk.setAutoInitEnabled(true)
                FacebookSdk.sdkInitialize(context.applicationContext)
                FacebookSdk.fullyInitialize()
                sdkInitialized = true
            }

            val callbackManager = CallbackManager.Factory.create()
            val loginManager = LoginManager.getInstance()
            loginManager.registerCallback(
                callbackManager,
                object : FacebookCallback<LoginResult> {
                    override fun onSuccess(result: LoginResult) {
                        loginManager.unregisterCallback(callbackManager)
                        onTokenReceived(result.accessToken.token)
                    }

                    override fun onCancel() {
                        loginManager.unregisterCallback(callbackManager)
                        onCancelled()
                    }

                    override fun onError(error: FacebookException) {
                        loginManager.unregisterCallback(callbackManager)
                        onError(error.localizedMessage ?: "Facebook login failed")
                    }
                }
            )
            loginManager.logIn(owner, callbackManager, listOf("email", "public_profile"))
        } catch (e: Exception) {
            onError(e.localizedMessage ?: "Facebook SDK initialization failed")
        }
    }

    fun logOutIfInitialized() {
        if (sdkInitialized) {
            runCatching { LoginManager.getInstance().logOut() }
        }
    }
}
