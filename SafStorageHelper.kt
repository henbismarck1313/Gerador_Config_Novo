package com.configbatch.android

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.nio.charset.StandardCharsets

object SafStorageHelper {

    private const val PREFS_NAME = "saf_uri_prefs"
    private const val KEY_OUTPUT_TREE_URI = "output_tree_uri"

    fun persistTreePermission(context: Context, treeUri: Uri) {
        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(treeUri, flags)
        } catch (_: SecurityException) {
            // Alguns provedores em emuladores concedem permissão temporária; continua funcionando na sessão.
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_OUTPUT_TREE_URI, treeUri.toString())
            .apply()
    }

    fun getSavedTreeUri(context: Context): Uri? {
        val stored = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_OUTPUT_TREE_URI, null) ?: return null
        val uri = Uri.parse(stored)
        val hasPerm = context.contentResolver.persistedUriPermissions.any {
            it.uri == uri && it.isWritePermission
        }
        return if (hasPerm) uri else null
    }

    fun readAllBytes(context: Context, uri: Uri): ByteArray {
        val inputStream = context.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException("Não foi possível abrir o ficheiro selecionado.")
        return inputStream.use { it.readBytes() }
    }

    fun writeUtf8WithoutBom(
        context: Context,
        folder: DocumentFile,
        filename: String,
        mimeType: String,
        content: String
    ): Boolean {
        val existing = folder.findFile(filename)
        existing?.delete()

        val target = folder.createFile(mimeType, filename) ?: return false
        val normalized = content.replace("\r\n", "\n").replace("\r", "\n")
        val bytes = normalized.toByteArray(StandardCharsets.UTF_8)

        return context.contentResolver.openOutputStream(target.uri, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
            true
        } ?: false
    }

    fun exportBatchToTree(
        context: Context,
        treeUri: Uri,
        items: List<GeneratedConfig>
    ): BatchExportResult {
        val folder = DocumentFile.fromTreeUri(context, treeUri)
            ?: return BatchExportResult(
                folderUriString = treeUri.toString(),
                writtenFiles = 0,
                failedFiles = items.size,
                csvFilename = null,
                logMessage = "Pasta SAF inválida ou sem permissão de escrita."
            )

        var written = 0
        var failed = 0

        for (item in items) {
            val ok = writeUtf8WithoutBom(
                context = context,
                folder = folder,
                filename = item.filename,
                mimeType = "application/octet-stream",
                content = item.content
            )
            if (ok) written++ else failed++
        }

        val csvName = ConfigGenerator.buildCsvFilename()
        val csvContent = ConfigGenerator.buildControlCsv(items)
        val csvOk = writeUtf8WithoutBom(
            context = context,
            folder = folder,
            filename = csvName,
            mimeType = "text/csv",
            content = csvContent
        )

        val message = buildString {
            append("Gravados $written ficheiro(s) .config em UTF-8 sem BOM (LF).")
            if (failed > 0) append(" Falharam: $failed.")
            append(if (csvOk) " Log CSV criado: $csvName." else " Aviso: falha ao gravar $csvName.")
        }

        return BatchExportResult(
            folderUriString = treeUri.toString(),
            writtenFiles = written,
            failedFiles = failed,
            csvFilename = if (csvOk) csvName else null,
            logMessage = message
        )
    }
}
