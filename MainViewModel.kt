package com.configbatch.android

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.nio.charset.StandardCharsets

data class MainUiState(
    val activeTab: Int = 0,
    val templateName: String = "Modelo embutido (109_de49e7af.config)",
    val headerComment: String = ConfigSchema.DEFAULT_HEADER,
    val templateTimestamp: String = "",
    val entries: List<ConfigEntry> = emptyList(),
    val warnings: List<String> = emptyList(),
    val batchOptions: BatchOptions = BatchOptions(),
    val previewBatch: List<GeneratedConfig> = emptyList(),
    val selectedFolderUri: Uri? = null,
    val isBusy: Boolean = false,
    val statusMessage: String = "",
    val inspectionInput: String = "",
    val inspectionMode: String = "HEX",
    val inspectionResult: InspectionResult = InspectionResult("", "", "", 0, 0)
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        loadDefaultSample()
        val savedUri = SafStorageHelper.getSavedTreeUri(application)
        if (savedUri != null) {
            _uiState.update { it.copy(selectedFolderUri = savedUri) }
        }
    }

    fun setActiveTab(tab: Int) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun loadDefaultSample() {
        val parsed = ConfigGenerator.parseFromBytes(
            ConfigSchema.DEFAULT_SAMPLE_CONTENT.toByteArray(StandardCharsets.UTF_8)
        )
        applyParsedConfig(parsed, "Modelo padrão (109_de49e7af.config)")
    }

    fun importTemplateFromUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = "A ler ficheiro .config...") }
            try {
                val bytes = withContext(Dispatchers.IO) {
                    SafStorageHelper.readAllBytes(getApplication(), uri)
                }
                val parsed = ConfigGenerator.parseFromBytes(bytes)
                val name = uri.lastPathSegment ?: "modelo.config"
                applyParsedConfig(parsed, name)
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Modelo importado: $name (${parsed.entries.size} chaves detetadas)."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Erro ao importar modelo: ${e.message ?: "desconhecido"}"
                    )
                }
            }
        }
    }

    private fun applyParsedConfig(parsed: ParsedConfig, sourceName: String) {
        val updatedOptions = _uiState.value.batchOptions.copy(
            headerComment = parsed.headerComment,
            manualTimestamp = parsed.timestamp
        )
        val preview = ConfigGenerator.generateBatch(parsed.entries, updatedOptions)
        _uiState.update {
            it.copy(
                templateName = sourceName,
                headerComment = parsed.headerComment,
                templateTimestamp = parsed.timestamp,
                entries = parsed.entries,
                warnings = parsed.warnings,
                batchOptions = updatedOptions,
                previewBatch = preview,
                inspectionInput = parsed.entries.firstOrNull()?.value.orEmpty(),
                inspectionMode = "HEX",
                inspectionResult = HexInspector.inspectFromHex(
                    parsed.entries.firstOrNull()?.value.orEmpty()
                )
            )
        }
    }

    fun updateEntryValue(key: String, newValue: String) {
        _uiState.update { state ->
            val updated = state.entries.map { entry ->
                if (entry.key == key) {
                    entry.copy(
                        value = newValue,
                        validationError = ConfigGenerator.validateHex(
                            value = newValue,
                            expectedLength = entry.expectedLength,
                            requireLowercase = state.batchOptions.forceLowercaseHex
                        )
                    )
                } else {
                    entry
                }
            }
            state.copy(entries = updated)
        }
    }

    fun updateBatchOptions(transform: (BatchOptions) -> BatchOptions) {
        _uiState.update { state ->
            val nextOptions = transform(state.batchOptions)
            val revalidatedEntries = state.entries.map { entry ->
                entry.copy(
                    validationError = ConfigGenerator.validateHex(
                        value = entry.value,
                        expectedLength = entry.expectedLength,
                        requireLowercase = nextOptions.forceLowercaseHex
                    )
                )
            }
            state.copy(
                batchOptions = nextOptions,
                entries = revalidatedEntries
            )
        }
    }

    fun regeneratePreview() {
        val current = _uiState.value
        val preview = ConfigGenerator.generateBatch(current.entries, current.batchOptions)
        _uiState.update {
            it.copy(
                previewBatch = preview,
                statusMessage = "Lote gerado em memória: ${preview.size} ficheiro(s)."
            )
        }
    }

    fun setOutputFolderUri(uri: Uri) {
        SafStorageHelper.persistTreePermission(getApplication(), uri)
        _uiState.update {
            it.copy(
                selectedFolderUri = uri,
                statusMessage = "Pasta SAF selecionada com sucesso."
            )
        }
    }

    fun exportBatchToSaf() {
        val state = _uiState.value
        val folderUri = state.selectedFolderUri
        if (folderUri == null) {
            _uiState.update { it.copy(statusMessage = "Escolha primeiro a pasta de saída via SAF.") }
            return
        }

        val items = if (state.previewBatch.isEmpty()) {
            ConfigGenerator.generateBatch(state.entries, state.batchOptions)
        } else {
            state.previewBatch
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, statusMessage = "A gravar ficheiros na pasta SAF...") }
            val result = withContext(Dispatchers.IO) {
                SafStorageHelper.exportBatchToTree(getApplication(), folderUri, items)
            }
            _uiState.update {
                it.copy(
                    isBusy = false,
                    previewBatch = items,
                    statusMessage = result.logMessage
                )
            }
        }
    }

    fun updateInspection(input: String, mode: String) {
        val result = when (mode) {
            "ASCII" -> HexInspector.inspectFromAscii(input)
            "BASE64" -> HexInspector.inspectFromBase64(input)
            else -> HexInspector.inspectFromHex(input)
        }
        _uiState.update {
            it.copy(
                inspectionInput = input,
                inspectionMode = mode,
                inspectionResult = result
            )
        }
    }
}
