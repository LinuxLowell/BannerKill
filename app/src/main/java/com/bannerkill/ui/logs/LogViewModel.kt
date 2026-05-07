package com.bannerkill.ui.logs

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bannerkill.data.AppDatabase
import com.bannerkill.data.SettingsRepository
import com.bannerkill.data.entity.DismissalLog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class LogViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val settings = SettingsRepository(application)

    private val allLogs = db.dismissalLogDao().getAll()

    val filterDomain = MutableStateFlow("")
    val filterMinConfidence = MutableStateFlow(0f)
    val filterDateStart: MutableStateFlow<Long?> = MutableStateFlow(null)
    val filterDateEnd: MutableStateFlow<Long?> = MutableStateFlow(null)

    val filteredLogs: StateFlow<List<DismissalLog>> = combine(
        allLogs, filterDomain, filterMinConfidence, filterDateStart, filterDateEnd
    ) { logs, domain, minConf, dateStart, dateEnd ->
        logs.filter { log ->
            (domain.isBlank() || log.domain.contains(domain, ignoreCase = true)) &&
                log.confidence >= minConf &&
                (dateStart == null || log.timestamp >= dateStart) &&
                (dateEnd == null || log.timestamp <= dateEnd)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        purgeOldLogs()
    }

    fun purgeOldLogs() {
        viewModelScope.launch(Dispatchers.IO) {
            val cutoff = System.currentTimeMillis() -
                settings.logRetentionDays * 24L * 60 * 60 * 1000
            db.dismissalLogDao().deleteOlderThan(cutoff)
        }
    }

    fun exportCsv(logs: List<DismissalLog>): String = buildString {
        appendLine("id,timestamp,domain,keyword,confidence,browserPackage")
        for (log in logs) {
            append(log.id); append(',')
            append(log.timestamp); append(',')
            append('"'); append(log.domain.replace("\"", "\"\"")); append('"'); append(',')
            append('"'); append(log.keyword.replace("\"", "\"\"")); append('"'); append(',')
            append(log.confidence); append(',')
            append('"'); append(log.browserPackage.replace("\"", "\"\"")); appendLine('"')
        }
    }

    fun exportJson(logs: List<DismissalLog>): String = buildString {
        appendLine("[")
        logs.forEachIndexed { index, log ->
            append("  {")
            append("\"id\":${log.id},")
            append("\"timestamp\":${log.timestamp},")
            append("\"domain\":\"${log.domain.jsonEscape()}\",")
            append("\"keyword\":\"${log.keyword.jsonEscape()}\",")
            append("\"confidence\":${log.confidence},")
            append("\"browserPackage\":\"${log.browserPackage.jsonEscape()}\"")
            append('}')
            if (index < logs.size - 1) append(',')
            appendLine()
        }
        append(']')
    }

    private fun String.jsonEscape(): String =
        replace("\\", "\\\\").replace("\"", "\\\"")
}
