package com.felixbrucker.simklcalendar.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.felixbrucker.simklcalendar.data.logging.LogEntry
import com.felixbrucker.simklcalendar.data.logging.LogRepository
import com.felixbrucker.simklcalendar.data.preferences.LogViewerUiPreferences
import com.felixbrucker.simklcalendar.data.preferences.UiRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LogViewerViewModel @Inject constructor(
    private val logRepository: LogRepository,
    private val uiRepo: UiRepository
) : ViewModel() {

    companion object {
        var defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
    }

    val uiPreferences: StateFlow<LogViewerUiPreferences> = uiRepo.logViewerPreferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = LogViewerUiPreferences()
        )

    val isLogsEmpty: StateFlow<Boolean> = logRepository.logsFlow
        .map { it.isEmpty() }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    val totalLogsCount: StateFlow<Int> = logRepository.logsFlow
        .map { it.size }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = 0
        )

    val availableTags: StateFlow<List<String>> = logRepository.logsFlow
        .map { logs ->
            logs.mapNotNull { it.tag }
                .filter { it.isNotBlank() }
                .toSortedSet()
                .toList()
        }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val selectedPriorities: StateFlow<Set<Int>> = uiPreferences
        .map { it.logViewerSelectedPriorities }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = setOf(Log.INFO, Log.WARN, Log.ERROR)
        )

    val includedTags: StateFlow<Set<String>> = uiPreferences
        .map { it.logViewerIncludedTags }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val excludedTags: StateFlow<Set<String>> = uiPreferences
        .map { it.logViewerExcludedTags }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    val filteredLogs: StateFlow<List<LogEntry>> = combine(
        logRepository.logsFlow,
        _searchQuery,
        uiPreferences
    ) { logs, query, prefs ->
        val priorities = prefs.logViewerSelectedPriorities
        val includedTags = prefs.logViewerIncludedTags
        val excludedTags = prefs.logViewerExcludedTags
        logs.filter { entry ->
            val matchesPriority = entry.priority in priorities
            val matchesSearch = query.isBlank() ||
                    (entry.tag?.contains(query, ignoreCase = true) == true) ||
                    entry.message.contains(query, ignoreCase = true) ||
                    (entry.throwableStackTrace?.contains(query, ignoreCase = true) == true)
            val entryTag = entry.tag
            val matchesIncludedTags = includedTags.isEmpty() || (entryTag != null && entryTag in includedTags)
            val matchesExcludedTags = excludedTags.isEmpty() || entryTag == null || entryTag !in excludedTags
            matchesPriority && matchesSearch && matchesIncludedTags && matchesExcludedTags
        }
    }
        .flowOn(defaultDispatcher)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = emptyList()
        )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun togglePriority(priority: Int) {
        viewModelScope.launch {
            uiRepo.updateLogViewerFilters { current ->
                val set = current.logViewerSelectedPriorities
                val newSet = if (priority in set) {
                    set - priority
                } else {
                    set + priority
                }
                current.copy(logViewerSelectedPriorities = newSet)
            }
        }
    }

    fun cycleTag(tag: String) {
        viewModelScope.launch {
            uiRepo.updateLogViewerFilters { current ->
                val inc = current.logViewerIncludedTags
                val exc = current.logViewerExcludedTags
                val isIncluded = tag in inc
                val isExcluded = tag in exc
                val (newInc, newExc) = when {
                    !isIncluded && !isExcluded -> Pair(inc + tag, exc)
                    isIncluded -> Pair(inc - tag, exc + tag)
                    else -> Pair(inc, exc - tag)
                }
                current.copy(
                    logViewerIncludedTags = newInc,
                    logViewerExcludedTags = newExc
                )
            }
        }
    }

    fun toggleLogViewerFilterSidebarVisible() {
        viewModelScope.launch {
            uiRepo.updateLogViewerFilters { current ->
                current.copy(logViewerFilterSidebarVisible = !current.logViewerFilterSidebarVisible)
            }
        }
    }

    fun clearLogs() {
        logRepository.clearLogs()
    }
}
