package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.EditorThemePreset
import com.example.data.model.IdeSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.antiGemDataStore by preferencesDataStore(name = "antigem_ide_prefs")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val FONT_SIZE = intPreferencesKey("font_size_sp")
        val WORD_WRAP = booleanPreferencesKey("word_wrap")
        val LINE_NUMBERS = booleanPreferencesKey("show_line_numbers")
        val AUTO_SAVE = booleanPreferencesKey("auto_save")
        val TOKEN_SAVER = booleanPreferencesKey("token_saver")
        val THEME_ID = stringPreferencesKey("theme_id")
        val BANGLA_UI = booleanPreferencesKey("bangla_ui")
        val ACTIVE_WORKSPACE = stringPreferencesKey("active_workspace_id")
    }

    val settingsFlow: Flow<IdeSettings> = context.antiGemDataStore.data.map { prefs ->
        val themeId = prefs[Keys.THEME_ID] ?: EditorThemePreset.OBSIDIAN.id
        val theme = EditorThemePreset.entries.firstOrNull { it.id == themeId } ?: EditorThemePreset.OBSIDIAN
        IdeSettings(
            fontSizeSp = (prefs[Keys.FONT_SIZE] ?: 13).coerceIn(10, 22),
            wordWrap = prefs[Keys.WORD_WRAP] ?: false,
            showLineNumbers = prefs[Keys.LINE_NUMBERS] ?: true,
            autoSave = prefs[Keys.AUTO_SAVE] ?: true,
            tokenSaverEnabled = prefs[Keys.TOKEN_SAVER] ?: true,
            themePreset = theme,
            banglaUi = prefs[Keys.BANGLA_UI] ?: false,
            activeWorkspaceId = prefs[Keys.ACTIVE_WORKSPACE] ?: ""
        )
    }

    suspend fun updateFontSize(sizeSp: Int) {
        context.antiGemDataStore.edit { it[Keys.FONT_SIZE] = sizeSp.coerceIn(10, 22) }
    }

    suspend fun setWordWrap(enabled: Boolean) {
        context.antiGemDataStore.edit { it[Keys.WORD_WRAP] = enabled }
    }

    suspend fun setLineNumbers(enabled: Boolean) {
        context.antiGemDataStore.edit { it[Keys.LINE_NUMBERS] = enabled }
    }

    suspend fun setAutoSave(enabled: Boolean) {
        context.antiGemDataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }

    suspend fun setTokenSaver(enabled: Boolean) {
        context.antiGemDataStore.edit { it[Keys.TOKEN_SAVER] = enabled }
    }

    suspend fun setTheme(preset: EditorThemePreset) {
        context.antiGemDataStore.edit { it[Keys.THEME_ID] = preset.id }
    }

    suspend fun setBanglaUi(enabled: Boolean) {
        context.antiGemDataStore.edit { it[Keys.BANGLA_UI] = enabled }
    }

    suspend fun setActiveWorkspace(workspaceId: String) {
        context.antiGemDataStore.edit { it[Keys.ACTIVE_WORKSPACE] = workspaceId }
    }
}
