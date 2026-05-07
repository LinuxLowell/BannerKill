package com.bannerkill.ui.allowlist

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bannerkill.data.AppDatabase
import com.bannerkill.data.entity.AllowlistEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AllowlistViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).allowlistEntryDao()

    val entries: StateFlow<List<AllowlistEntry>> = dao.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addDomain(domain: String) {
        val trimmed = domain.trim().lowercase()
        if (trimmed.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.insert(AllowlistEntry(domain = trimmed))
        }
    }

    fun removeDomain(entry: AllowlistEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(entry)
        }
    }
}
