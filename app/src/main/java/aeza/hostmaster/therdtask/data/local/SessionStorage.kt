package aeza.hostmaster.therdtask.data.local

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "session_prefs")

class SessionStorage(private val context: Context) {
    private val tokenKey: Preferences.Key<String> = stringPreferencesKey("jwt_token")
    private val emailKey: Preferences.Key<String> = stringPreferencesKey("user_email")

    val tokenFlow: Flow<String?> = context.dataStore.data.map { prefs -> prefs[tokenKey] }
    val emailFlow: Flow<String?> = context.dataStore.data.map { prefs -> prefs[emailKey] }

    suspend fun saveSession(token: String, email: String) {
        context.dataStore.edit { prefs ->
            prefs[tokenKey] = token
            prefs[emailKey] = email
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(tokenKey)
            prefs.remove(emailKey)
        }
    }

    suspend fun readToken(): String? = tokenFlow.firstOrNull()
}
