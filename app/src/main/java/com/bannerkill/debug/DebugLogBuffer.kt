package com.bannerkill.debug

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DebugLogBuffer {

    private const val MAX_SIZE = 500
    private val buffer = ArrayDeque<String>()
    private val timeFmt = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())

    @Synchronized
    fun log(msg: String) {
        val timestamp = timeFmt.format(Date())
        buffer.addFirst("$timestamp  $msg")
        if (buffer.size > MAX_SIZE) buffer.removeLast()
    }

    @Synchronized
    fun getAll(): List<String> = buffer.toList()

    @Synchronized
    fun clear() = buffer.clear()
}
