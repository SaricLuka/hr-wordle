package hr.lukasaric.hrwordle.utility

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

class SecurePrefs(context: Context) {

    private companion object {
        const val ACCESS_TOKEN = "access_token"
        const val ID_TOKEN = "id_token"
        const val REFRESH_TOKEN = "refresh_token"
    }

    private val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)

    private val sharedPreferences = EncryptedSharedPreferences.create(
        "secure_prefs",
        masterKeyAlias,
        context,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun saveTokens(accessToken: String?, idToken: String?, refreshToken: String?) {
        sharedPreferences.edit().apply {
            if (accessToken != null) putString(ACCESS_TOKEN, accessToken)
            if (idToken != null) putString(ID_TOKEN, idToken)
            if (refreshToken != null) putString(REFRESH_TOKEN, refreshToken)
            apply()
        }
    }

    fun getAccessToken(): String? = sharedPreferences.getString(ACCESS_TOKEN, null)
    fun getIdToken(): String? = sharedPreferences.getString(ID_TOKEN, null)
    fun getRefreshToken(): String? = sharedPreferences.getString(REFRESH_TOKEN, null)

    fun clearTokens() {
        sharedPreferences.edit().clear().apply()
    }
}
