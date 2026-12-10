package com.skanui.scanner

import android.app.Application
import android.content.Context
import com.skanui.scanner.data.HistoryRepository
import com.skanui.scanner.data.SettingsRepository

class SkanuiApp : Application() {

    lateinit var history: HistoryRepository
        private set

    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        history = HistoryRepository(this)
        settings = SettingsRepository(this)
    }
}

/** Швидкий доступ до сховищ застосунку з будь-якого Context. */
val Context.skanui: SkanuiApp
    get() = applicationContext as SkanuiApp
