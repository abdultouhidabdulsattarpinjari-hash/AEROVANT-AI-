package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
import com.example.model.WorkspaceItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WorkspaceViewModel(
    application: Application,
    private val firestoreRepo: FirestoreRepository = FirestoreRepository(application)
) : AndroidViewModel(application) {

    constructor(application: Application) : this(
        application = application,
        firestoreRepo = FirestoreRepository(application)
    )

    private val _items = MutableStateFlow<List<WorkspaceItem>>(emptyList())
    val items: StateFlow<List<WorkspaceItem>> = _items.asStateFlow()

    private val _selectedFilter = MutableStateFlow("ALL") // ALL, FAVORITES, SOCIAL, BUSINESS, YOUTUBE, ADVANCED, STUDIOS
    val selectedFilter: StateFlow<String> = _selectedFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun loadWorkspace(userId: String) {
        viewModelScope.launch {
            firestoreRepo.observeWorkspaceItems(userId).collect { list ->
                _items.value = list
            }
        }
    }

    fun setFilter(filter: String) {
        _selectedFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(item: WorkspaceItem) {
        viewModelScope.launch {
            firestoreRepo.toggleFavorite(item.id, !item.isFavorite)
        }
    }

    fun deleteItem(item: WorkspaceItem) {
        viewModelScope.launch {
            firestoreRepo.deleteWorkspaceItem(item.id)
        }
    }

    fun getFilteredItems(): List<WorkspaceItem> {
        val query = _searchQuery.value.trim().lowercase()
        val filter = _selectedFilter.value

        return _items.value.filter { item ->
            val matchesFilter = when (filter) {
                "FAVORITES" -> item.isFavorite
                "SOCIAL" -> item.category.contains("Social", ignoreCase = true)
                "BUSINESS" -> item.category.contains("Business", ignoreCase = true)
                "YOUTUBE" -> item.category.contains("YouTube", ignoreCase = true)
                "ADVANCED" -> item.category.contains("Advanced", ignoreCase = true)
                "STUDIOS" -> item.category.contains("Studio", ignoreCase = true)
                else -> true
            }

            val matchesSearch = if (query.isEmpty()) true else {
                item.title.lowercase().contains(query) ||
                item.content.lowercase().contains(query) ||
                item.toolName.lowercase().contains(query)
            }

            matchesFilter && matchesSearch
        }
    }
}
