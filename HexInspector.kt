package com.configbatch.android

import android.util.Base64
import java.nio.charset.StandardCharsets
import java.util.Locale

data class InspectionResult(
    val hex: String,
    val ascii: String,
    val base64: String,
    val byteCount: Int,
    val nonPrintableCount: Int,
    val error: String? = null
)

object HexInspector {

    fun inspectFromHex(rawHex: String): InspectionResult {
        val clean = rawHex.replace(Regex("\\s+"), "")
        if (clean.isEmpty()) {
            return InspectionResult("", "", "", 0, 0, null)
        }
        if (!clean.matches(Regex("^[0-9a-fA-F]+$"))) {
            return InspectionResult(clean, "", "", 0, 0, "Entrada Hex inválida: use apenas 0-9 e a-f.")
        }
        if (clean.length % 2 != 0) {
            return InspectionResult(clean, "", "", 0, 0, "Comprimento ímpar (${clean.length}).")
        }

        val bytes = ByteArray(clean.length / 2)
        for (i in bytes.indices) {
            val high = clean.substring(i * 2, i * 2 + 2)
            bytes[i] = high.toInt(16).toByte()
        }
        return buildFromBytes(bytes, clean.lowercase(Locale.US))
    }

    fun inspectFromAscii(rawAscii: String): InspectionResult {
        val bytes = rawAscii.toByteArray(StandardCharsets.UTF_8)
        return buildFromBytes(bytes, bytesToHex(bytes))
    }

    fun inspectFromBase64(rawBase64: String): InspectionResult {
        val clean = rawBase64.replace(Regex("\\s+"), "")
        if (clean.isEmpty()) {
            return InspectionResult("", "", "", 0, 0, null)
        }
        return try {
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            buildFromBytes(bytes, bytesToHex(bytes))
        } catch (_: IllegalArgumentException) {
            InspectionResult("", "", clean, 0, 0, "Base64 inválido. Verifique padding (=) e caracteres.")
        }
    }

    private fun buildFromBytes(bytes: ByteArray, hex: String): InspectionResult {
        var nonPrintable = 0
        val ascii = buildString(bytes.size) {
            for (b in bytes) {
                val code = b.toInt() and 0xFF
                if (code in 32..126) {
                    append(code.toChar())
                } else {
                    append('.')
                    nonPrintable++
                }
            }
        }
        val b64 = if (bytes.isEmpty()) "" else Base64.encodeToString(bytes, Base64.NO_WRAP)
        return InspectionResult(
            hex = hex,
            ascii = ascii,
            base64 = b64,
            byteCount = bytes.size,
            nonPrintableCount = nonPrintable,
            error = null
        )
    }

    private fun bytesToHex(bytes: ByteArray): String {
        return buildString(bytes.size * 2) {
            for (b in bytes) {
                append(String.format(Locale.US, "%02x", b))
            }
        }
    }
}
