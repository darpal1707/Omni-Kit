package com.omnikit.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.omnikit.app.model.RecentFileEntry
import com.omnikit.app.ui.theme.ElasticMotionMode
import com.omnikit.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.omniDataStore: DataStore<Preferences> by preferencesDataStore(name = "omnikit_prefs")

data class UserPrefs(
    val favorites: Set<String> = emptySet(),
    val recentToolIds: List<String> = emptyList(),
    val recentFiles: List<RecentFileEntry> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val motionMode: ElasticMotionMode = ElasticMotionMode.EXPRESSIVE,
    val keepRecentFiles: Boolean = true
)

class AppPreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorites")
        val RECENT_TOOLS = stringPreferencesKey("recent_tools_json")
        val RECENT_FILES = stringPreferencesKey("recent_files_json")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val MOTION_MODE = stringPreferencesKey("motion_mode")
        val KEEP_RECENT_FILES = booleanPreferencesKey("keep_recent_files")
    }

    val prefsFlow: Flow<UserPrefs> = context.omniDataStore.data.map { p ->
        UserPrefs(
            favorites = p[Keys.FAVORITES] ?: emptySet(),
            recentToolIds = parseStringList(p[Keys.RECENT_TOOLS]),
            recentFiles = parseRecentFiles(p[Keys.RECENT_FILES]),
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME_MODE] ?: "SYSTEM") }
                .getOrDefault(ThemeMode.SYSTEM),
            dynamicColor = p[Keys.DYNAMIC_COLOR] ?: true,
            motionMode = runCatching { ElasticMotionMode.valueOf(p[Keys.MOTION_MODE] ?: "EXPRESSIVE") }
                .getOrDefault(ElasticMotionMode.EXPRESSIVE),
            keepRecentFiles = p[Keys.KEEP_RECENT_FILES] ?: true
        )
    }

    suspend fun toggleFavorite(toolId: String) {
        context.omniDataStore.edit { p ->
            val current = (p[Keys.FAVORITES] ?: emptySet()).toMutableSet()
            if (!current.add(toolId)) current.remove(toolId)
            p[Keys.FAVORITES] = current
        }
    }

    suspend fun recordToolOpen(toolId: String) {
        context.omniDataStore.edit { p ->
            val current = parseStringList(p[Keys.RECENT_TOOLS]).toMutableList()
            current.remove(toolId)
            current.add(0, toolId)
            val arr = JSONArray()
            current.take(20).forEach { arr.put(it) }
            p[Keys.RECENT_TOOLS] = arr.toString()
        }
    }

    suspend fun recordRecentFile(entry: RecentFileEntry) {
        context.omniDataStore.edit { p ->
            if (p[Keys.KEEP_RECENT_FILES] == false) return@edit
            val current = parseRecentFiles(p[Keys.RECENT_FILES]).toMutableList()
            current.removeAll { it.uriString == entry.uriString && it.name == entry.name }
            current.add(0, entry)
            val arr = JSONArray()
            current.take(15).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("uri", item.uriString)
                        put("name", item.name)
                        put("mime", item.mimeType)
                        put("size", item.sizeBytes)
                        put("ts", item.timestampMs)
                        if (item.lastToolId != null) put("tool", item.lastToolId)
                    }
                )
            }
            p[Keys.RECENT_FILES] = arr.toString()
        }
    }

    suspend fun clearRecentFiles() {
        context.omniDataStore.edit { p -> p.remove(Keys.RECENT_FILES) }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.omniDataStore.edit { p -> p[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.omniDataStore.edit { p -> p[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setMotionMode(mode: ElasticMotionMode) {
        context.omniDataStore.edit { p -> p[Keys.MOTION_MODE] = mode.name }
    }

    suspend fun setKeepRecentFiles(enabled: Boolean) {
        context.omniDataStore.edit { p ->
            p[Keys.KEEP_RECENT_FILES] = enabled
            if (!enabled) p.remove(Keys.RECENT_FILES)
        }
    }

    private fun parseStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun parseRecentFiles(raw: String?): List<RecentFileEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                RecentFileEntry(
                    uriString = obj.optString("uri"),
                    name = obj.optString("name"),
                    mimeType = obj.optString("mime"),
                    sizeBytes = obj.optLong("size"),
                    timestampMs = obj.optLong("ts"),
                    lastToolId = obj.optString("tool").takeIf { it.isNotEmpty() }
                )
            }
        }.getOrDefault(emptyList())
    }
}
