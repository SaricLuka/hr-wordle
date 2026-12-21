package hr.lukasaric.hrwordle.controller

import android.content.Context
import hr.lukasaric.hrwordle.R
import android.content.Intent
import android.util.Base64
import androidx.core.net.toUri
import hr.lukasaric.hrwordle.utility.SecurePrefs
import net.openid.appauth.AuthorizationException
import net.openid.appauth.AuthorizationRequest
import net.openid.appauth.AuthorizationResponse
import net.openid.appauth.AuthorizationService
import net.openid.appauth.AuthorizationServiceConfiguration
import net.openid.appauth.ResponseTypeValues
import org.json.JSONObject

class AuthController( private val context: Context ){

    private val authService = AuthorizationService(context)
    private val securePrefs = SecurePrefs(context)
    private val clientId = "573865156199-jf5oi8igqqbq996lpohsvnuoe8a7njip.apps.googleusercontent.com"

    fun getServiceConfig(): AuthorizationServiceConfiguration {
        return AuthorizationServiceConfiguration(
            "https://accounts.google.com/o/oauth2/auth".toUri(),
            "https://oauth2.googleapis.com/token".toUri()
        )
    }

    fun createAuthRequest(): AuthorizationRequest {
        return AuthorizationRequest.Builder(
            getServiceConfig(),
            clientId,
            ResponseTypeValues.CODE,
            "com.googleusercontent.apps.573865156199-jf5oi8igqqbq996lpohsvnuoe8a7njip:/oauth2redirect".toUri()
        ).setScopes("openid", "profile", "email").build()
    }

    fun getAuthIntent(): Intent {
        val request = createAuthRequest()
        return authService.getAuthorizationRequestIntent(request)
    }

    fun handleAuthResult(
        data: Intent?,
        callback: (success: Boolean, error: String?) -> Unit
    ) {
        val response = AuthorizationResponse.fromIntent(data ?: return callback(false, context.getString(R.string.auth_no_data)))
        val ex = AuthorizationException.fromIntent(data)

        if (response != null) {
            performTokenExchange(response) { error ->
                if (error == null) {
                    callback(true, null)
                } else {
                    callback(false, error)
                }
            }
        } else {
            callback(false, ex?.localizedMessage ?: context.getString(R.string.auth_failed))
        }
    }

    fun performTokenExchange(
        response: AuthorizationResponse,
        callback: (error: String?) -> Unit
    ) {
        authService.performTokenRequest(
            response.createTokenExchangeRequest()
        ) { tokenResponse, exception ->
            if (tokenResponse?.idToken != null) {
                securePrefs.saveTokens(tokenResponse.accessToken, tokenResponse.idToken, tokenResponse.refreshToken)
                callback(null)
            } else {
                callback(exception?.localizedMessage ?: context.getString(R.string.auth_failed))
            }
        }
    }

    fun refreshTokens(callback: (success: Boolean) -> Unit) {
        val refreshToken = securePrefs.getRefreshToken() ?: return callback(false)

        val tokenRequest = net.openid.appauth.TokenRequest.Builder(
            getServiceConfig(),
            clientId
        )
            .setGrantType("refresh_token")
            .setRefreshToken(refreshToken)
            .build()

        authService.performTokenRequest(tokenRequest) { response, ex ->
            if (response?.idToken != null) {
                securePrefs.saveTokens(response.accessToken, response.idToken, response.refreshToken ?: refreshToken)
                callback(true)
            } else {
                callback(false)
            }
        }
    }


    fun isIdTokenInvalid(callback: (Boolean) -> Unit) {
        val idToken = securePrefs.getIdToken()
        if (idToken == null) {
            callback(true)
            return
        }

        try {
            val parts = idToken.split(".")
            if (parts.size != 3) {
                callback(true)
                return
            }

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val json = JSONObject(String(decodedBytes))
            val exp = json.getLong("exp")

            val now = System.currentTimeMillis() / 1000
            if (now >= exp) {
                refreshTokens { success ->
                    callback(!success)
                }
            } else {
                callback(false)
            }
        } catch (e: Exception) {
            callback(true)
        }
    }

    fun getUserName(): String? {
        return getValueFromToken(securePrefs.getIdToken() ?: "", "name")
    }

    private fun getValueFromToken(token: String, key: String): String? {
        return try {
            val parts = token.split(".")
            if (parts.size != 3) return null

            val payload = parts[1]
            val decodedBytes = Base64.decode(payload, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP)
            val json = JSONObject(String(decodedBytes))

            json.optString(key, context.getString(R.string.anonymous_user))
        } catch (e: Exception) {
            null
        }
    }

    fun logout() {
        securePrefs.clearTokens()
    }

    fun dispose() {
        authService.dispose()
    }
}
