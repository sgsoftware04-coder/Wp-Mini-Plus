package com.wa.beastclient.ui.screens.legal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wa.beastclient.data.db.LinkMetadataEntity
import com.wa.beastclient.data.links.LinkMetadataRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LinkMetadataViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LinkMetadataRepository(application.applicationContext)

    val recentLinks: StateFlow<List<LinkMetadataEntity>> = repository
        .observeRecentLinks(limit = 30)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList()
        )

    fun deleteLink(normalizedUrl: String) {
        viewModelScope.launch {
            repository.deleteLink(normalizedUrl)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearAllLinks()
        }
    }
}
