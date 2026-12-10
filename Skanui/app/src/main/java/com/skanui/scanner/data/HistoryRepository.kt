package com.skanui.scanner.data

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.atomic.AtomicLong

/**
 * Історія сканувань у JSON-файлі всередині приватної теки застосунку.
 * Усі зміни виконуються послідовно у фоні, UI підписується на [items].
 */
class HistoryRepository(context: Context) {

    private val file = File(context.filesDir, "history.json")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mutex = Mutex()
    private val ids = AtomicLong(System.currentTimeMillis())
    private var loaded = false

    private val _items = MutableStateFlow<List<ScanRecord>>(emptyList())
    val items: StateFlow<List<ScanRecord>> = _items.asStateFlow()

    init {
        mutate { it } // завантажити файл одразу після старту
    }

    /** Додає код на початок історії. Якщо такий код уже був — піднімає його нагору. */
    fun add(raw: String, format: Int): ScanRecord {
        val record = ScanRecord(
            id = ids.incrementAndGet(),
            raw = raw,
            format = format,
            timestamp = System.currentTimeMillis(),
        )
        mutate { list ->
            val previous = list.firstOrNull { it.raw == raw && it.format == format }
            val merged = record.copy(favorite = previous?.favorite ?: false)
            (listOf(merged) + list.filterNot { it.raw == raw && it.format == format }).take(MAX_ITEMS)
        }
        return record
    }

    fun toggleFavorite(id: Long) = mutate { list ->
        list.map { if (it.id == id) it.copy(favorite = !it.favorite) else it }
    }

    fun delete(id: Long) = mutate { list -> list.filterNot { it.id == id } }

    fun restore(record: ScanRecord) = mutate { list ->
        (list.filterNot { it.id == record.id } + record).sortedByDescending { it.timestamp }
    }

    fun clear() = mutate { emptyList() }

    private fun mutate(block: (List<ScanRecord>) -> List<ScanRecord>) {
        scope.launch {
            mutex.withLock {
                if (!loaded) {
                    val fromDisk = readFile()
                    val maxId = fromDisk.maxOfOrNull { it.id } ?: 0L
                    ids.accumulateAndGet(maxId) { a, b -> maxOf(a, b) }
                    _items.value = fromDisk
                    loaded = true
                }
                val before = _items.value
                val after = block(before)
                if (after !== before) {
                    _items.value = after
                    writeFile(after)
                }
            }
        }
    }

    private fun readFile(): List<ScanRecord> {
        if (!file.exists()) return emptyList()
        return try {
            val array = JSONArray(file.readText())
            val result = ArrayList<ScanRecord>(array.length())
            for (i in 0 until array.length()) {
                val o = array.optJSONObject(i) ?: continue
                result += ScanRecord(
                    id = o.getLong("id"),
                    raw = o.getString("raw"),
                    format = o.getInt("format"),
                    timestamp = o.getLong("ts"),
                    favorite = o.optBoolean("fav", false),
                )
            }
            result
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun writeFile(list: List<ScanRecord>) {
        try {
            val array = JSONArray()
            for (r in list) {
                array.put(
                    JSONObject()
                        .put("id", r.id)
                        .put("raw", r.raw)
                        .put("format", r.format)
                        .put("ts", r.timestamp)
                        .put("fav", r.favorite),
                )
            }
            val text = array.toString()
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(text)
            if (!tmp.renameTo(file)) {
                file.writeText(text)
                tmp.delete()
            }
        } catch (e: Exception) {
            // Немає місця на диску тощо — історія залишиться в памʼяті до перезапуску.
        }
    }

    private companion object {
        const val MAX_ITEMS = 500
    }
}
