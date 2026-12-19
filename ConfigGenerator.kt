package com.configbatch.android

import java.math.BigInteger
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object ConfigGenerator {

    private val hexRegex = Regex("^[0-9a-fA-F]*$")
    private val lowerHexRegex = Regex("^[0-9a-f]*$")
    private val secureRandom = SecureRandom()

    fun parseFromBytes(rawBytes: ByteArray): ParsedConfig {
        val hadBom = rawBytes.size >= 3 &&
            rawBytes[0] == 0xEF.toByte() &&
            rawBytes[1] == 0xBB.toByte() &&
            rawBytes[2] == 0xBF.toByte()

        val text = if (hadBom) {
            String(rawBytes, 3, rawBytes.size - 3, StandardCharsets.UTF_8)
        } else {
            String(rawBytes, StandardCharsets.UTF_8)
        }

        val hasCrlf = text.contains("\r\n")
        val hasLfOnly = text.replace("\r\n", "").contains("\n")
        val originalEol = when {
            hasCrlf && hasLfOnly -> "Mixed"
            hasCrlf -> "CRLF"
            hasLfOnly -> "LF"
            else -> "None"
        }

        val warnings = mutableListOf<String>()
        if (hadBom) {
            warnings.add("BOM UTF-8 detetado no modelo; será removido ao gravar.")
        }
        if (originalEol == "CRLF" || originalEol == "Mixed") {
            warnings.add("Quebra de linha $originalEol detetada; será normalizada para LF (\\n).")
        }

        val normalizedLines = text
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")

        val comments = mutableListOf<String>()
        val entriesMap = linkedMapOf<String, String>()

        for (rawLine in normalizedLines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue
            if (line.startsWith("#")) {
                comments.add(line)
                continue
            }
            val eqIndex = line.indexOf('=')
            if (eqIndex > 0) {
                val key = line.substring(0, eqIndex).trim()
                val value = line.substring(eqIndex + 1).trim()
                entriesMap[key] = value
            } else {
                warnings.add("Linha ignorada sem '=': ${line.take(36)}")
            }
        }

        val headerComment = comments.getOrNull(0) ?: ConfigSchema.DEFAULT_HEADER
        val timestamp = comments.getOrNull(1)?.removePrefix("#")?.trim().orEmpty()

        val orderedEntries = mutableListOf<ConfigEntry>()

        // Preserva exatamente a ordem das chaves do ficheiro importado
        for ((key, value) in entriesMap) {
            orderedEntries.add(
                ConfigEntry(
                    key = key,
                    value = value,
                    expectedLength = value.length,
                    validationError = validateHex(value, value.length, requireLowercase = false)
                )
            )
        }

        for (requiredKey in ConfigSchema.REQUIRED_KEYS) {
            if (!entriesMap.containsKey(requiredKey)) {
                warnings.add("Chave obrigatória ausente: $requiredKey")
                orderedEntries.add(
                    ConfigEntry(
                        key = requiredKey,
                        value = "",
                        expectedLength = 0,
                        validationError = validateHex("", 0, requireLowercase = false)
                    )
                )
            }
        }

        return ParsedConfig(
            headerComment = headerComment,
            timestamp = timestamp,
            entries = orderedEntries,
            hadBom = hadBom,
            originalEol = originalEol,
            warnings = warnings
        )
    }

    fun validateHex(
        value: String,
        expectedLength: Int,
        requireLowercase: Boolean
    ): String? {
        if (value.isEmpty()) return "Valor vazio."
        if (!hexRegex.matches(value)) return "Contém caracteres fora de 0-9 / a-f."
        if (requireLowercase && !lowerHexRegex.matches(value)) {
            return "Contém maiúsculas (use 0-9 e a-f minúsculos)."
        }
        if (value.length % 2 != 0) {
            return "Comprimento ímpar (${value.length}); bytes hex exigem número par."
        }
        if (expectedLength > 0 && value.length != expectedLength) {
            return "Tamanho divergente: ${value.length} (esperado: $expectedLength)."
        }
        return null
    }

    fun generateRandomHex(length: Int, lowercase: Boolean): String {
        if (length <= 0) return ""
        val byteLen = (length + 1) / 2
        val bytes = ByteArray(byteLen)
        secureRandom.nextBytes(bytes)
        val hex = buildString(byteLen * 2) {
            for (b in bytes) {
                append(String.format(Locale.US, "%02x", b))
            }
        }.substring(0, length)
        return if (lowercase) hex.lowercase(Locale.US) else hex.uppercase(Locale.US)
    }

    fun generateSequentialHex(
        baseHex: String,
        targetLength: Int,
        offset: Int,
        lowercase: Boolean
    ): String {
        if (targetLength <= 0) return ""
        val sanitizedBase = (if (hexRegex.matches(baseHex)) baseHex else "")
            .padEnd(targetLength, '0')
            .substring(0, targetLength)

        val tailLen = minOf(8, targetLength)
        val head = sanitizedBase.substring(0, targetLength - tailLen)
        val tail = sanitizedBase.substring(targetLength - tailLen)

        val modulus = BigInteger.valueOf(16L).pow(tailLen)
        val current = BigInteger(if (tail.isEmpty()) "0" else tail, 16)
        val next = current.add(BigInteger.valueOf(offset.toLong())).mod(modulus)
        val nextTail = next.toString(16).padStart(tailLen, '0')

        val full = head + nextTail
        return if (lowercase) full.lowercase(Locale.US) else full.uppercase(Locale.US)
    }

    fun sanitizePrefix(prefix: String): String {
        val cleaned = prefix.trim().replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return if (cleaned.isBlank()) "config" else cleaned
    }

    fun buildConfigContent(
        headerComment: String,
        timestamp: String,
        pairs: List<Pair<String, String>>
    ): String {
        val headerLine = headerComment.trim().let {
            if (it.startsWith("#")) it else "#${it.ifEmpty { "personal info" }}"
        }
        val tsLine = "#${timestamp.removePrefix("#").trim()}"
        val lines = buildList {
            add(headerLine)
            add(tsLine)
            for ((key, value) in pairs) {
                add("$key=$value")
            }
        }
        // Sempre LF (\n), nunca CRLF (\r\n)
        return lines.joinToString(separator = "\n", postfix = "\n")
    }

    fun generateBatch(
        templateEntries: List<ConfigEntry>,
        options: BatchOptions
    ): List<GeneratedConfig> {
        val safePrefix = sanitizePrefix(options.prefix)
        val safeExt = options.extension.trim().let {
            if (it.isEmpty()) ".config" else if (it.startsWith(".")) it else ".$it"
        }
        val safeCount = options.count.coerceIn(1, 500)
        val safeStart = options.startIndex.coerceAtLeast(0)
        val safePad = options.zeroPad.coerceIn(1, 8)
        val baseTimeMs = System.currentTimeMillis()

        return (0 until safeCount).map { i ->
            val fileIndex = safeStart + i
            val indexText = fileIndex.toString().padStart(safePad, '0')
            val filename = "${safePrefix}_${indexText}$safeExt"

            val timestamp = if (options.useManualTimestamp && options.manualTimestamp.isNotBlank()) {
                options.manualTimestamp.removePrefix("#").trim()
            } else {
                ConfigSchema.formatTimestamp(Date(baseTimeMs + i * 1000L), options.gmtOffsetId)
            }

            val valuesMap = linkedMapOf<String, String>()
            val lengthsMap = linkedMapOf<String, Int>()
            val pairs = mutableListOf<Pair<String, String>>()
            val errors = mutableListOf<String>()

            for (entry in templateEntries) {
                val targetLen = if (entry.expectedLength > 0) entry.expectedLength else entry.value.length
                val generatedValue = when (options.mode) {
                    GenerationMode.TEMPLATE -> {
                        if (options.forceLowercaseHex) entry.value.lowercase(Locale.US) else entry.value
                    }
                    GenerationMode.SEQUENTIAL -> {
                        generateSequentialHex(entry.value, targetLen, i, options.forceLowercaseHex)
                    }
                    GenerationMode.RANDOM -> {
                        generateRandomHex(targetLen, options.forceLowercaseHex)
                    }
                }

                val validation = validateHex(generatedValue, targetLen, options.forceLowercaseHex)
                if (validation != null) {
                    errors.add("${entry.key}: $validation")
                }

                valuesMap[entry.key] = generatedValue
                lengthsMap[entry.key] = generatedValue.length
                pairs.add(entry.key to generatedValue)
            }

            val content = buildConfigContent(options.headerComment, timestamp, pairs)
            val bytes = content.toByteArray(StandardCharsets.UTF_8)
            val shaPrefix = sha256HexPrefix(bytes, 12)

            GeneratedConfig(
                filename = filename,
                index = fileIndex,
                timestamp = timestamp,
                content = content,
                byteSize = bytes.size,
                lengths = lengthsMap,
                values = valuesMap,
                sha256Prefix = shaPrefix,
                errors = errors
            )
        }
    }

    fun buildControlCsv(items: List<GeneratedConfig>): String {
        val header = listOf(
            "filename",
            "timestamp",
            "key_device_id_unitvfree_len",
            "key_n_bt_len",
            "key_sn_token_unitvfree_len",
            "key_device_id_unitvfree",
            "key_n_bt",
            "key_sn_token_unitvfree",
            "encoding",
            "eol",
            "bytes",
            "sha256_prefix",
            "status"
        )

        val rows = items.map { item ->
            listOf(
                item.filename,
                item.timestamp,
                (item.lengths["key_device_id_unitvfree"] ?: 0).toString(),
                (item.lengths["key_n_bt"] ?: 0).toString(),
                (item.lengths["key_sn_token_unitvfree"] ?: 0).toString(),
                item.values["key_device_id_unitvfree"].orEmpty(),
                item.values["key_n_bt"].orEmpty(),
                item.values["key_sn_token_unitvfree"].orEmpty(),
                "UTF-8 (no BOM)",
                "LF",
                item.byteSize.toString(),
                item.sha256Prefix,
                if (item.isValid) "OK" else "ERRO: ${item.errors.joinToString(" | ")}"
            )
        }

        return (listOf(header) + rows)
            .joinToString(separator = "\n", postfix = "\n") { row ->
                row.joinToString(",") { escapeCsv(it) }
            }
    }

    fun buildCsvFilename(now: Date = Date()): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(now)
        return "batch_log_$stamp.csv"
    }

    private fun escapeCsv(value: String): String {
        return if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }

    private fun sha256HexPrefix(bytes: ByteArray, chars: Int): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        val hex = buildString(digest.size * 2) {
            for (b in digest) {
                append(String.format(Locale.US, "%02x", b))
            }
        }
        return hex.take(chars)
    }
}
