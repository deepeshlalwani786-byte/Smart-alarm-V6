package com.smartalarm.app.data

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String) {
    LIGHT("Light"),
    DARK("Dark"),
    SYSTEM("System");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: LIGHT
    }
}

enum class AppThemePalette(
    val displayName: String,
    val primaryHex: Long,
    val primaryDarkHex: Long,
    val containerLightHex: Long
) {
    GALARM_BLUE("Galarm Blue", 0xFF0084E8, 0xFF0068C9, 0xFFD6ECFF),
    OCEAN_INDIGO("Ocean Indigo", 0xFF3F51B5, 0xFF283593, 0xFFDCE1FF),
    EMERALD_TEAL("Emerald Teal", 0xFF0F766E, 0xFF115E59, 0xFFCCFBF1),
    ROYAL_VIOLET("Royal Violet", 0xFF7C3AED, 0xFF5B21B6, 0xFFEDE9FE),
    SUNSET_AMBER("Sunset Amber", 0xFFD97706, 0xFFB45309, 0xFFFEF3C7),
    ROSE_CORAL("Rose Coral", 0xFFE11D48, 0xFFBE123C, 0xFFFFE4E6);

    companion object {
        fun fromName(name: String?): AppThemePalette =
            entries.firstOrNull { it.name == name } ?: GALARM_BLUE
    }
}

data class UserSettings(
    val autoEnableOneTimeAlarm: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themePalette: AppThemePalette = AppThemePalette.GALARM_BLUE,
    val hapticsEnabled: Boolean = true,
    val categoryVolumes: Map<String, Int> = emptyMap(),
    val alarmVolumeOverrides: Map<Int, Int> = emptyMap(),
    val hiddenEventCategories: Set<String> = emptySet(),
    val lastBackupMillis: Long = 0L
) {
    fun volumeForCategory(categoryName: String): Int {
        val key = categoryName.trim().lowercase()
        return categoryVolumes[key] ?: when (key) {
            "personal" -> 85
            "work" -> 80
            "family" -> 85
            "anniversary" -> 75
            "medicine" -> 95
            else -> 80
        }
    }

    fun effectiveVolumeForAlarm(alarmId: Int, categoryName: String): Int {
        return alarmVolumeOverrides[alarmId]?.coerceIn(0, 100) ?: volumeForCategory(categoryName)
    }
}

object AppPreferencesStore {
    private const val PREFS_NAME = "smart_alarm_prefs_v6"
    private const val KEY_AUTO_ENABLE_ONCE = "auto_enable_once"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_THEME_PALETTE = "theme_palette"
    private const val KEY_HAPTICS = "haptics_enabled"
    private const val KEY_CATEGORY_VOLUMES = "category_volumes_json"
    private const val KEY_ALARM_VOLUMES = "alarm_volumes_json"
    private const val KEY_HIDDEN_EVENTS = "hidden_event_categories"
    private const val KEY_LAST_BACKUP = "last_backup_millis"

    private val gson = Gson()
    private val stateFlow = MutableStateFlow(UserSettings())
    @Volatile
    private var loaded = false

    fun observe(context: Context): StateFlow<UserSettings> {
        ensureLoaded(context)
        return stateFlow.asStateFlow()
    }

    fun current(context: Context): UserSettings {
        ensureLoaded(context)
        return stateFlow.value
    }

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val catVolType = object : TypeToken<Map<String, Int>>() {}.type
            val almVolType = object : TypeToken<Map<Int, Int>>() {}.type
            val catVols: Map<String, Int> = runCatching {
                gson.fromJson<Map<String, Int>>(sp.getString(KEY_CATEGORY_VOLUMES, null), catVolType)
            }.getOrNull() ?: emptyMap()
            val almVols: Map<Int, Int> = runCatching {
                gson.fromJson<Map<Int, Int>>(sp.getString(KEY_ALARM_VOLUMES, null), almVolType)
            }.getOrNull() ?: emptyMap()
            val hiddenEvents = sp.getStringSet(KEY_HIDDEN_EVENTS, emptySet())?.toSet() ?: emptySet()

            stateFlow.value = UserSettings(
                autoEnableOneTimeAlarm = sp.getBoolean(KEY_AUTO_ENABLE_ONCE, true),
                themeMode = ThemeMode.fromName(sp.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)),
                themePalette = AppThemePalette.fromName(sp.getString(KEY_THEME_PALETTE, AppThemePalette.GALARM_BLUE.name)),
                hapticsEnabled = sp.getBoolean(KEY_HAPTICS, true),
                categoryVolumes = catVols,
                alarmVolumeOverrides = almVols,
                hiddenEventCategories = hiddenEvents,
                lastBackupMillis = sp.getLong(KEY_LAST_BACKUP, 0L)
            )
            loaded = true
        }
    }

    private fun update(context: Context, transform: (UserSettings) -> UserSettings) {
        ensureLoaded(context)
        val next = transform(stateFlow.value)
        stateFlow.value = next
        val sp = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        sp.edit()
            .putBoolean(KEY_AUTO_ENABLE_ONCE, next.autoEnableOneTimeAlarm)
            .putString(KEY_THEME_MODE, next.themeMode.name)
            .putString(KEY_THEME_PALETTE, next.themePalette.name)
            .putBoolean(KEY_HAPTICS, next.hapticsEnabled)
            .putString(KEY_CATEGORY_VOLUMES, gson.toJson(next.categoryVolumes))
            .putString(KEY_ALARM_VOLUMES, gson.toJson(next.alarmVolumeOverrides))
            .putStringSet(KEY_HIDDEN_EVENTS, next.hiddenEventCategories)
            .putLong(KEY_LAST_BACKUP, next.lastBackupMillis)
            .apply()
    }

    fun setAutoEnableOneTime(context: Context, enabled: Boolean) =
        update(context) { it.copy(autoEnableOneTimeAlarm = enabled) }

    fun setThemeMode(context: Context, mode: ThemeMode) =
        update(context) { it.copy(themeMode = mode) }

    fun setThemePalette(context: Context, palette: AppThemePalette) =
        update(context) { it.copy(themePalette = palette) }

    fun setHapticsEnabled(context: Context, enabled: Boolean) =
        update(context) { it.copy(hapticsEnabled = enabled) }

    fun setCategoryVolume(context: Context, categoryName: String, volumePercent: Int) {
        val key = categoryName.trim().lowercase()
        val clamped = volumePercent.coerceIn(0, 100)
        update(context) {
            it.copy(categoryVolumes = it.categoryVolumes + (key to clamped))
        }
    }

    fun setAlarmVolumeOverride(context: Context, alarmId: Int, volumePercent: Int?) {
        if (alarmId <= 0) return
        update(context) {
            val updated = it.alarmVolumeOverrides.toMutableMap()
            if (volumePercent == null) updated.remove(alarmId)
            else updated[alarmId] = volumePercent.coerceIn(0, 100)
            it.copy(alarmVolumeOverrides = updated)
        }
    }

    fun toggleEventCategoryVisibility(context: Context, categoryName: String) {
        val key = categoryName.trim().lowercase()
        update(context) {
            val updated = it.hiddenEventCategories.toMutableSet()
            if (key in updated) updated.remove(key) else updated.add(key)
            it.copy(hiddenEventCategories = updated)
        }
    }

    fun markBackupExported(context: Context) =
        update(context) { it.copy(lastBackupMillis = System.currentTimeMillis()) }

    fun applyImportedSettings(context: Context, imported: UserSettings) =
        update(context) { imported.copy(lastBackupMillis = it.lastBackupMillis) }
}
