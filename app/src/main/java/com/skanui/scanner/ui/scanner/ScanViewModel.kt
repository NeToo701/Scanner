package com.skanui.scanner.ui.scanner

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import com.skanui.scanner.SkanuiApp
import com.skanui.scanner.data.ScanRecord
import com.skanui.scanner.util.copyToClipboard
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ScanViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SkanuiApp

    private val _result = MutableStateFlow<ScanRecord?>(null)
    val result: StateFlow<ScanRecord?> = _result.asStateFlow()

    // Щоб після закриття картки той самий код, що досі в кадрі, не відкривався знову.
    private var suppressedRaw: String? = null
    private var suppressedSeenAt = 0L

    /** @return true, якщо це новий результат (треба вібрація/звук). */
    fun onDetected(raw: String, format: Int, fromGallery: Boolean = false): Boolean {
        if (_result.value != null) return false

        val now = SystemClock.elapsedRealtime()
        if (!fromGallery && raw == suppressedRaw && now - suppressedSeenAt < SUPPRESS_WINDOW_MS) {
            suppressedSeenAt = now
            return false
        }
        suppressedRaw = null

        val settings = app.settings.settings.value
        val record = if (settings.saveHistory) {
            app.history.add(raw, format)
        } else {
            val ts = System.currentTimeMillis()
            ScanRecord(id = -ts, raw = raw, format = format, timestamp = ts)
        }
        if (settings.autoCopy) app.copyToClipboard(raw)
        _result.value = record
        return true
    }

    fun dismiss() {
        _result.value?.let {
            suppressedRaw = it.raw
            suppressedSeenAt = SystemClock.elapsedRealtime()
        }
        _result.value = null
    }

    private companion object {
        const val SUPPRESS_WINDOW_MS = 1500L
    }
}
