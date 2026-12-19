package com.configbatch.android

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class GenerationMode(val label: String) {
    RANDOM("Aleatório local"),
    SEQUENTIAL("Sequencial"),
    TEMPLATE("Clonar modelo")
}

data class ConfigEntry(
    val key: String,
    val value: String,
    val expectedLength: Int,
    val validationError: String? = null
)

data class ParsedConfig(
    val headerComment: String,
    val timestamp: String,
    val entries: List<ConfigEntry>,
    val hadBom: Boolean,
    val originalEol: String,
    val warnings: List<String>
)

data class BatchOptions(
    val prefix: String = "device",
    val startIndex: Int = 1,
    val zeroPad: Int = 3,
    val count: Int = 10,
    val extension: String = ".config",
    val useManualTimestamp: Boolean = true,
    val manualTimestamp: String = "Sat Dec 19 14:17:56 GMT-02:00 2026",
    val gmtOffsetId: String = "GMT-02:00",
    val mode: GenerationMode = GenerationMode.TEMPLATE,
    val forceLowercaseHex: Boolean = true,
    val headerComment: String = "#personal info"
)

data class GeneratedConfig(
    val filename: String,
    val index: Int,
    val timestamp: String,
    val content: String,
    val byteSize: Int,
    val lengths: Map<String, Int>,
    val values: Map<String, String>,
    val sha256Prefix: String,
    val errors: List<String>
) {
    val isValid: Boolean get() = errors.isEmpty()
}

data class BatchExportResult(
    val folderUriString: String,
    val writtenFiles: Int,
    val failedFiles: Int,
    val csvFilename: String?,
    val logMessage: String
)

object ConfigSchema {
    val REQUIRED_KEYS = listOf(
        "key_device_id_unitvfree",
        "key_n_bt",
        "key_sn_token_unitvfree"
    )

    const val DEFAULT_HEADER = "#personal info"

    val DEFAULT_SAMPLE_CONTENT: String = listOf(
        "#personal info",
        "#Sat Dec 19 14:17:56 GMT-02:00 2026",
        "key_device_id_unitvfree=2b726b507474366f32627a313356714b66417a3573413d3d",
        "key_n_bt=456d485172574e6f6539635849326d3674636d452f4671346d4a5a665836366a",
        "key_sn_token_unitvfree=546e4753625874497347715753634b536e36703566446c3838746d794f514134"
    ).joinToString(separator = "\n", postfix = "\n")

    val AVAILABLE_TIMEZONES = listOf(
        "GMT-05:00",
        "GMT-04:00",
        "GMT-03:00",
        "GMT-02:00",
        "GMT+00:00",
        "GMT+01:00"
    )

    fun formatTimestamp(date: Date, timeZoneId: String): String {
        val formatter = SimpleDateFormat("EEE MMM dd HH:mm:ss zzz yyyy", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone(timeZoneId)
        return formatter.format(date)
    }
}
