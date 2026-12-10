package com.skanui.scanner.data

import com.skanui.scanner.domain.CodeParser
import com.skanui.scanner.domain.ParsedCode

/** Один відсканований код. */
data class ScanRecord(
    val id: Long,
    val raw: String,
    val format: Int,
    val timestamp: Long,
    val favorite: Boolean = false,
) {
    /** Розібраний вміст (посилання, Wi‑Fi, контакт…). Обчислюється один раз. */
    val parsed: ParsedCode by lazy { CodeParser.parse(raw, format) }
}
