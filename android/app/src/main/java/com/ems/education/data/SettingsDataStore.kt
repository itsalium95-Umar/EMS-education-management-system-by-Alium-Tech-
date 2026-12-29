package com.ems.education.data

import android.content.Context
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ems.education.model.EducationSystem
import com.ems.education.model.InstituteBranding
import com.ems.education.model.NotificationPreferences
import com.ems.education.model.ThemeSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(
    name = "ems_settings",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_skin")
        val DEFAULT_SYSTEM = stringPreferencesKey("default_system")
        val INST_NAME = stringPreferencesKey("inst_name")
        val INST_TAGLINE = stringPreferencesKey("inst_tagline")
        val INST_PHONE = stringPreferencesKey("inst_phone")
        val INST_ADDRESS = stringPreferencesKey("inst_address")
        val INST_LOGO = stringPreferencesKey("inst_logo_path")
        val NOTIF_FEE = booleanPreferencesKey("notif_fee")
        val NOTIF_PAPER = booleanPreferencesKey("notif_paper")
        val NOTIF_ATT = booleanPreferencesKey("notif_att")
        val NOTIF_PAYROLL = booleanPreferencesKey("notif_payroll")
        val DEMO_SEEDED = booleanPreferencesKey("demo_students_seeded_v1")
    }

    private val safeData: Flow<Preferences> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                emit(emptyPreferences())
            }
        }

    val themeFlow: Flow<ThemeSkin> = safeData.map {
        ThemeSkin.fromKey(it[Keys.THEME])
    }

    val defaultSystemFlow: Flow<EducationSystem> = safeData.map {
        EducationSystem.fromString(it[Keys.DEFAULT_SYSTEM])
    }

    val brandingFlow: Flow<InstituteBranding> = safeData.map {
        InstituteBranding(
            name = it[Keys.INST_NAME] ?: "EMS",
            tagline = it[Keys.INST_TAGLINE] ?: "Education Management System",
            phone = it[Keys.INST_PHONE] ?: "",
            address = it[Keys.INST_ADDRESS] ?: "",
            logoPath = it[Keys.INST_LOGO] ?: ""
        )
    }

    val notificationPrefsFlow: Flow<NotificationPreferences> = safeData.map {
        NotificationPreferences(
            feeDueEnabled = it[Keys.NOTIF_FEE] ?: true,
            paperAlertEnabled = it[Keys.NOTIF_PAPER] ?: true,
            dailyAttendanceEnabled = it[Keys.NOTIF_ATT] ?: true,
            staffPayrollEnabled = it[Keys.NOTIF_PAYROLL] ?: true
        )
    }

    val demoSeededFlow: Flow<Boolean> = safeData.map {
        it[Keys.DEMO_SEEDED] ?: false
    }

    suspend fun setTheme(skin: ThemeSkin) {
        try {
            context.dataStore.edit { it[Keys.THEME] = skin.key }
        } catch (_: Exception) {
        }
    }

    suspend fun setDefaultSystem(system: EducationSystem) {
        try {
            context.dataStore.edit { it[Keys.DEFAULT_SYSTEM] = system.name }
        } catch (_: Exception) {
        }
    }

    suspend fun setBranding(branding: InstituteBranding) {
        try {
            context.dataStore.edit {
                it[Keys.INST_NAME] = branding.name
                it[Keys.INST_TAGLINE] = branding.tagline
                it[Keys.INST_PHONE] = branding.phone
                it[Keys.INST_ADDRESS] = branding.address
                it[Keys.INST_LOGO] = branding.logoPath
            }
        } catch (_: Exception) {
        }
    }

    suspend fun setNotificationPrefs(prefs: NotificationPreferences) {
        try {
            context.dataStore.edit {
                it[Keys.NOTIF_FEE] = prefs.feeDueEnabled
                it[Keys.NOTIF_PAPER] = prefs.paperAlertEnabled
                it[Keys.NOTIF_ATT] = prefs.dailyAttendanceEnabled
                it[Keys.NOTIF_PAYROLL] = prefs.staffPayrollEnabled
            }
        } catch (_: Exception) {
        }
    }

    suspend fun setDemoSeeded(seeded: Boolean) {
        try {
            context.dataStore.edit { it[Keys.DEMO_SEEDED] = seeded }
        } catch (_: Exception) {
        }
    }
}
