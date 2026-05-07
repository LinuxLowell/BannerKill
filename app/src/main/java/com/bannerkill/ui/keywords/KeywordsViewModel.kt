package com.bannerkill.ui.keywords

import android.app.Application
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bannerkill.data.AppDatabase
import com.bannerkill.data.SettingsRepository
import com.bannerkill.data.entity.KeywordEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL

class KeywordsViewModel(application: Application) : AndroidViewModel(application) {

    private val dao = AppDatabase.getDatabase(application).keywordEntryDao()

    val keywords: StateFlow<List<KeywordEntry>> = dao.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val existing = dao.getAll().first()
            if (existing.isEmpty()) {
                DEFAULT_KEYWORDS.forEach { keyword ->
                    dao.insert(KeywordEntry(keyword = keyword, source = "local"))
                }
            }
        }
    }

    fun addKeyword(keyword: String, source: String = "local") {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insert(KeywordEntry(keyword = keyword, isActive = true, source = source))
        }
    }

    fun updateKeyword(entry: KeywordEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(entry)
        }
    }

    fun deleteKeyword(entry: KeywordEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.delete(entry)
        }
    }

    fun toggleActive(entry: KeywordEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(entry.copy(isActive = !entry.isActive))
        }
    }

    fun importFromJson(uri: Uri, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val json = stream.bufferedReader().readText()
                    val array = JSONArray(json)
                    repeat(array.length()) { i ->
                        dao.insert(
                            KeywordEntry(
                                keyword = array.getString(i),
                                isActive = true,
                                source = "local"
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Import failed", e)
            }
        }
    }

    fun exportToJson(uri: Uri, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val all = dao.getAll().first()
                val array = JSONArray(all.map { it.keyword })
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.bufferedWriter().use { it.write(array.toString()) }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Export failed", e)
            }
        }
    }

    fun syncRemote(url: String, context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val connection = URL(url).openConnection() as HttpURLConnection
                connection.connectTimeout = 10_000
                connection.readTimeout = 10_000
                val json = try {
                    connection.inputStream.bufferedReader().readText()
                } finally {
                    connection.disconnect()
                }

                val array = JSONArray(json)
                val existing = dao.getAll().first()
                val existingByKeyword = existing.associateBy { it.keyword }

                repeat(array.length()) { i ->
                    val keyword = array.getString(i)
                    val match = existingByKeyword[keyword]
                    if (match != null) {
                        dao.update(match.copy(source = "remote"))
                    } else {
                        dao.insert(KeywordEntry(keyword = keyword, isActive = true, source = "remote"))
                    }
                }

                SettingsRepository(context.applicationContext).lastSyncedTimestamp =
                    System.currentTimeMillis()
            } catch (e: Exception) {
                Log.e(TAG, "Remote sync failed", e)
            }
        }
    }

    companion object {
        private const val TAG = "KeywordsViewModel"

        private val DEFAULT_KEYWORDS = listOf(
            "Open in App",
            "Open in [.*]",
            "Use the App",
            "Continue in App",
            "Switch to App",
            "Get the App",
            "View in App"
        )
    }
}
