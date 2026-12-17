package com.omnikit.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.omnikit.app.data.AppPreferencesRepository
import com.omnikit.app.data.ToolCatalog
import com.omnikit.app.data.UserPrefs
import com.omnikit.app.model.DroppedPayload
import com.omnikit.app.model.RecentFileEntry
import com.omnikit.app.model.ToolCategory
import com.omnikit.app.ui.theme.ElasticMotionMode
import com.omnikit.app.ui.theme.ThemeMode
import com.omnikit.app.util.FileExportHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OmniKitViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = AppPreferencesRepository(application)

    val prefs: StateFlow<UserPrefs> = repo.prefsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPrefs()
    )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<ToolCategory?>(null)
    val selectedCategory: StateFlow<ToolCategory?> = _selectedCategory.asStateFlow()

    private val _droppedPayload = MutableStateFlow<DroppedPayload?>(null)
    val droppedPayload: StateFlow<DroppedPayload?> = _droppedPayload.asStateFlow()

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectCategory(category: ToolCategory?) {
        _selectedCategory.value = category
    }

    fun toggleFavorite(toolId: String) {
        viewModelScope.launch { repo.toggleFavorite(toolId) }
    }

    fun onToolOpened(toolId: String) {
        viewModelScope.launch { repo.recordToolOpen(toolId) }
    }

    fun handleDroppedUri(uri: Uri) {
        val ctx = getApplication<Application>()
        val (name, mime, size) = FileExportHelper.queryFileMeta(ctx, uri)
        val textSample = if (mime.startsWith("text/") || name.endsWith(".json") || name.endsWith(".csv") || name.endsWith(".md") || name.endsWith(".srt")) {
            runCatching {
                ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText().take(8000) }
            }.getOrNull()
        } else null

        val (detected, _) = ToolCatalog.suggestForInput(mime, name, textSample)
        _droppedPayload.value = DroppedPayload(
            uriString = uri.toString(),
            fileName = name,
            mimeType = mime,
            sizeBytes = size,
            textContent = textSample,
            detectedLabel = detected
        )
        viewModelScope.launch {
            repo.recordRecentFile(
                RecentFileEntry(
                    uriString = uri.toString(),
                    name = name,
                    mimeType = mime,
                    sizeBytes = size,
                    timestampMs = System.currentTimeMillis()
                )
            )
        }
    }

    fun handleDroppedText(text: String) {
        val (detected, _) = ToolCatalog.suggestForInput("text/plain", "clipboard.txt", text)
        _droppedPayload.value = DroppedPayload(
            uriString = null,
            fileName = "Clipboard Text",
            mimeType = "text/plain",
            sizeBytes = text.toByteArray().size.toLong(),
            textContent = text,
            detectedLabel = detected
        )
    }

    fun clearDroppedPayload() {
        _droppedPayload.value = null
    }

    fun clearRecentFiles() {
        viewModelScope.launch { repo.clearRecentFiles() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repo.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { repo.setDynamicColor(enabled) }
    }

    fun setMotionMode(mode: ElasticMotionMode) {
        viewModelScope.launch { repo.setMotionMode(mode) }
    }

    fun setKeepRecentFiles(enabled: Boolean) {
        viewModelScope.launch { repo.setKeepRecentFiles(enabled) }
    }
}
