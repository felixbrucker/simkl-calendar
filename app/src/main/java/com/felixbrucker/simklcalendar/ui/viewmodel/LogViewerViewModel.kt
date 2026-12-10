package com.felixbrucker.simklcalendar.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.felixbrucker.simklcalendar.data.logging.LogEntry
import com.felixbrucker.simklcalendar.data.logging.LogRepository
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
import javax.inject.Inject

@HiltViewModel
class LogViewerViewModel @Inject constructor(
    private val logRepository: LogRepository
) : ViewModel() {

    companion object {
        var defaultDispatcher: CoroutineDispatcher = Dispatchers.Default
    }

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

    private val _selectedPriorities = MutableStateFlow(
        setOf(Log.INFO, Log.WARN, Log.ERROR)
    )
    val selectedPriorities: StateFlow<Set<Int>> = _selectedPriorities.asStateFlow()

    private val _includedTags = MutableStateFlow<Set<String>>(emptySet())
    val includedTags: StateFlow<Set<String>> = _includedTags.asStateFlow()

    private val _excludedTags = MutableStateFlow<Set<String>>(emptySet())
    val excludedTags: StateFlow<Set<String>> = _excludedTags.asStateFlow()

    val filteredLogs: StateFlow<List<LogEntry>> = combine(
        logRepository.logsFlow,
        _searchQuery,
        _selectedPriorities,
        _includedTags,
        _excludedTags
    ) { logs, query, priorities, includedTags, excludedTags ->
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
        val current = _selectedPriorities.value
        _selectedPriorities.value = if (priority in current) {
            current - priority
        } else {
            current + priority
        }
    }

    fun cycleTag(tag: String) {
        val inc = _includedTags.value
        val exc = _excludedTags.value
        val isIncluded = tag in inc
        val isExcluded = tag in exc
        when {
            !isIncluded && !isExcluded -> {
                _includedTags.value = inc + tag
            }
            isIncluded -> {
                _includedTags.value = inc - tag
                _excludedTags.value = exc + tag
            }
            else -> {
                _excludedTags.value = exc - tag
            }
        }
    }

    fun clearLogs() {
        logRepository.clearLogs()
    }
}
