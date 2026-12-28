package com.ems.education.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ems.education.model.EducationSystem
import com.ems.education.model.InstituteBranding
import com.ems.education.model.NotificationPreferences
import com.ems.education.model.ThemeSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "ems_settings")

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
    }

    val themeFlow: Flow<ThemeSkin> = context.dataStore.data.map {
        ThemeSkin.fromKey(it[Keys.THEME])
    }

    val defaultSystemFlow: Flow<EducationSystem> = context.dataStore.data.map {
        if (it[Keys.DEFAULT_SYSTEM] == EducationSystem.CAMBRIDGE.name) {
            EducationSystem.CAMBRIDGE
        } else {
            EducationSystem.PACTA
        }
    }

    val brandingFlow: Flow<InstituteBranding> = context.dataStore.data.map {
        InstituteBranding(
            name = it[Keys.INST_NAME] ?: "EMS",
            tagline = it[Keys.INST_TAGLINE] ?: "Education Management System",
            phone = it[Keys.INST_PHONE] ?: "",
            address = it[Keys.INST_ADDRESS] ?: "",
            logoPath = it[Keys.INST_LOGO] ?: ""
        )
    }

    val notificationPrefsFlow: Flow<NotificationPreferences> = context.dataStore.data.map {
        NotificationPreferences(
            feeDueEnabled = it[Keys.NOTIF_FEE] ?: true,
            paperAlertEnabled = it[Keys.NOTIF_PAPER] ?: true,
            dailyAttendanceEnabled = it[Keys.NOTIF_ATT] ?: true,
            staffPayrollEnabled = it[Keys.NOTIF_PAYROLL] ?: true
        )
    }

    suspend fun setTheme(skin: ThemeSkin) {
        context.dataStore.edit { it[Keys.THEME] = skin.key }
    }

    suspend fun setDefaultSystem(system: EducationSystem) {
        context.dataStore.edit { it[Keys.DEFAULT_SYSTEM] = system.name }
    }

    suspend fun setBranding(branding: InstituteBranding) {
        context.dataStore.edit {
            it[Keys.INST_NAME] = branding.name
            it[Keys.INST_TAGLINE] = branding.tagline
            it[Keys.INST_PHONE] = branding.phone
            it[Keys.INST_ADDRESS] = branding.address
            it[Keys.INST_LOGO] = branding.logoPath
        }
    }

    suspend fun setNotificationPrefs(prefs: NotificationPreferences) {
        context.dataStore.edit {
            it[Keys.NOTIF_FEE] = prefs.feeDueEnabled
            it[Keys.NOTIF_PAPER] = prefs.paperAlertEnabled
            it[Keys.NOTIF_ATT] = prefs.dailyAttendanceEnabled
            it[Keys.NOTIF_PAYROLL] = prefs.staffPayrollEnabled
        }
    }
}
