package com.bannerkill.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bannerkill.data.AppDatabase
import com.bannerkill.util.isAccessibilityServiceEnabled
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)

    val bannersKilled: StateFlow<Int> = db.dismissalLogDao().count()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val serviceEnabled: MutableStateFlow<Boolean> =
        MutableStateFlow(isAccessibilityServiceEnabled(application))

    fun refreshServiceState() {
        serviceEnabled.value = isAccessibilityServiceEnabled(getApplication())
    }
}
