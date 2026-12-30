package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.StaffProfile
import com.example.domain.UserRole
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.warungDataStore by preferencesDataStore(name = "warungku_session")

enum class AppMode(val apiValue: String) {
    LOCAL_PREVIEW("local_preview"),
    SUPABASE_CLOUD("supabase_cloud");

    companion object {
        fun fromApi(value: String?): AppMode =
            entries.firstOrNull { it.apiValue.equals(value, ignoreCase = true) } ?: LOCAL_PREVIEW
    }
}

data class StoredSession(
    val appMode: AppMode = AppMode.LOCAL_PREVIEW,
    val accessToken: String = "",
    val refreshToken: String = "",
    val cloudEmail: String = "",
    val activeStaffId: String = "",
    val activeStaffName: String = "",
    val activeStaffEmail: String = "",
    val activeStaffRole: UserRole? = null,
) {
    val hasCloudSession: Boolean get() = accessToken.isNotBlank()
    val hasActiveStaff: Boolean get() = activeStaffId.isNotBlank() && activeStaffRole != null
}

class SessionStore(private val context: Context) {

    private object Keys {
        val APP_MODE = stringPreferencesKey("app_mode")
        val ACCESS_TOKEN = stringPreferencesKey("access_token")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
        val CLOUD_EMAIL = stringPreferencesKey("cloud_email")
        val STAFF_ID = stringPreferencesKey("staff_id")
        val STAFF_NAME = stringPreferencesKey("staff_name")
        val STAFF_EMAIL = stringPreferencesKey("staff_email")
        val STAFF_ROLE = stringPreferencesKey("staff_role")
    }

    val sessionFlow: Flow<StoredSession> = context.warungDataStore.data.map { prefs ->
        val roleStr = prefs[Keys.STAFF_ROLE]
        StoredSession(
            appMode = AppMode.fromApi(prefs[Keys.APP_MODE]),
            accessToken = prefs[Keys.ACCESS_TOKEN].orEmpty(),
            refreshToken = prefs[Keys.REFRESH_TOKEN].orEmpty(),
            cloudEmail = prefs[Keys.CLOUD_EMAIL].orEmpty(),
            activeStaffId = prefs[Keys.STAFF_ID].orEmpty(),
            activeStaffName = prefs[Keys.STAFF_NAME].orEmpty(),
            activeStaffEmail = prefs[Keys.STAFF_EMAIL].orEmpty(),
            activeStaffRole = if (roleStr.isNullOrBlank()) null else UserRole.fromApi(roleStr),
        )
    }

    suspend fun current(): StoredSession = sessionFlow.first()

    suspend fun setAppMode(mode: AppMode) {
        context.warungDataStore.edit { prefs ->
            prefs[Keys.APP_MODE] = mode.apiValue
        }
    }

    suspend fun switchMode(mode: AppMode, clearStaff: Boolean) {
        context.warungDataStore.edit { prefs ->
            prefs[Keys.APP_MODE] = mode.apiValue
            if (clearStaff) {
                prefs.remove(Keys.STAFF_ID)
                prefs.remove(Keys.STAFF_NAME)
                prefs.remove(Keys.STAFF_EMAIL)
                prefs.remove(Keys.STAFF_ROLE)
            }
        }
    }

    suspend fun saveCloudSession(accessToken: String, refreshToken: String, email: String) {
        context.warungDataStore.edit { prefs ->
            prefs[Keys.ACCESS_TOKEN] = accessToken
            prefs[Keys.REFRESH_TOKEN] = refreshToken
            prefs[Keys.CLOUD_EMAIL] = email
        }
    }

    suspend fun saveActiveStaff(staff: StaffProfile) {
        context.warungDataStore.edit { prefs ->
            prefs[Keys.STAFF_ID] = staff.id
            prefs[Keys.STAFF_NAME] = staff.name
            prefs[Keys.STAFF_EMAIL] = staff.email
            prefs[Keys.STAFF_ROLE] = staff.role.apiValue
        }
    }

    suspend fun clearStaffSelection() {
        context.warungDataStore.edit { prefs ->
            prefs.remove(Keys.STAFF_ID)
            prefs.remove(Keys.STAFF_NAME)
            prefs.remove(Keys.STAFF_EMAIL)
            prefs.remove(Keys.STAFF_ROLE)
        }
    }

    suspend fun clearCloudCredentials() {
        context.warungDataStore.edit { prefs ->
            prefs.remove(Keys.ACCESS_TOKEN)
            prefs.remove(Keys.REFRESH_TOKEN)
            prefs.remove(Keys.CLOUD_EMAIL)
            prefs.remove(Keys.STAFF_ID)
            prefs.remove(Keys.STAFF_NAME)
            prefs.remove(Keys.STAFF_EMAIL)
            prefs.remove(Keys.STAFF_ROLE)
        }
    }

    suspend fun clearAll() {
        context.warungDataStore.edit { it.clear() }
    }
}
