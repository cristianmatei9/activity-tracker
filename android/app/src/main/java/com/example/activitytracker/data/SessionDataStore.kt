package com.example.activitytracker.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.activitytracker.model.User
import kotlinx.coroutines.flow.first

private val Context.sessionDataStore by preferencesDataStore(
    name = "session"
)

class SessionDataStore(private val context: Context) {

    companion object {
        private val TOKEN = stringPreferencesKey("token")
        private val USERNAME = stringPreferencesKey("username")
        private val USER_ID = intPreferencesKey("user_id")
    }

    suspend fun saveSession(token: String, user: User) {
        context.sessionDataStore.edit { preferences ->
            preferences[TOKEN] = token
            preferences[USERNAME] = user.username
            preferences[USER_ID] = user.id
        }
    }

    suspend fun getToken(): String? {
        return context.sessionDataStore.data.first()[TOKEN]
    }

    suspend fun getUsername(): String? {
        return context.sessionDataStore.data.first()[USERNAME]
    }

    suspend fun getUser(): User? {
        val preferences = context.sessionDataStore.data.first()

        val id = preferences[USER_ID] ?: return null
        val username = preferences[USERNAME] ?: return null

        return User(id, username)
    }

    suspend fun clearSession() {
        context.sessionDataStore.edit { preferences ->
            preferences.clear()
        }
    }
}