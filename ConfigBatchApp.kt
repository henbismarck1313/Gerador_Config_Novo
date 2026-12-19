package com.configbatch.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.configbatch.android.BatchOptions
import com.configbatch.android.ConfigEntry
import com.configbatch.android.GenerationMode
import com.configbatch.android.MainUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigBatchApp(
    state: MainUiState,
    onTabSelected: (Int) -> Unit,
    onImportTemplateClick: () -> Unit,
    onResetSampleClick: () -> Unit,
    onPickOutputFolderClick: () -> Unit,
    onEntryChanged: (String, String) -> Unit,
    onOptionsChanged: ((BatchOptions) -> BatchOptions) -> Unit,
    onGeneratePreviewClick: () -> Unit,
    onExportSafClick: () -> Unit,
    onInspectChanged: (String, String) -> Unit
) {
    val tabs = listOf("Gerador", "Pré-visualizar", "Inspetor Hex")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "ConfigBatch",
                        fontWeight = FontWeight.SemiBold
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White,
                    titleContentColor = Color(0xFF0F172A)
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(Color(0xFFF8FAFC))
        ) {
            TabRow(selectedTabIndex = state.activeTab, containerColor = Color.White) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = state.activeTab == index,
                        onClick = { onTabSelected(index) },
                        text = { Text(title, maxLines = 1) }
                    )
                }
            }

            if (state.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (state.statusMessage.isNotBlank()) {
                Text(
                    text = state.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF0F766E),
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF0FDFA))
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
                HorizontalDivider(color = Color(0xFFCCFBF1))
            }

            when (state.activeTab) {
                0 -> GeneratorTab(
                    state = state,
                    onImportTemplateClick = onImportTemplateClick,
                    onResetSampleClick = onResetSampleClick,
                    onPickOutputFolderClick = onPickOutputFolderClick,
                    onEntryChanged = onEntryChanged,
                    onOptionsChanged = onOptionsChanged,
                    onGeneratePreviewClick = onGeneratePreviewClick,
                    onExportSafClick = onExportSafClick
                )
                1 -> PreviewTab(state = state)
                else -> InspectorTab(
                    state = state,
                    onInspectChanged = onInspectChanged
                )
            }
        }
    }
}

@Composable
private fun GeneratorTab(
    state: MainUiState,
    onImportTemplateClick: () -> Unit,
    onResetSampleClick: () -> Unit,
    onPickOutputFolderClick: () -> Unit,
    onEntryChanged: (String, String) -> Unit,
    onOptionsChanged: ((BatchOptions) -> BatchOptions) -> Unit,
    onGeneratePreviewClick: () -> Unit,
    onExportSafClick: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 840.dp
        val scrollState = rememberScrollState()

        if (isWideScreen) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(20.dp),
                horizontalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    TemplateCard(state, onImportTemplateClick, onResetSampleClick, onEntryChanged)
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    BatchSettingsCard(
                        state = state,
                        onPickOutputFolderClick = onPickOutputFolderClick,
                        onOptionsChanged = onOptionsChanged,
                        onGeneratePreviewClick = onGeneratePreviewClick,
                        onExportSafClick = onExportSafClick
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(scrollState)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TemplateCard(state, onImportTemplateClick, onResetSampleClick, onEntryChanged)
                BatchSettingsCard(
                    state = state,
                    onPickOutputFolderClick = onPickOutputFolderClick,
                    onOptionsChanged = onOptionsChanged,
                    onGeneratePreviewClick = onGeneratePreviewClick,
                    onExportSafClick = onExportSafClick
                )
            }
        }
    }
}

@Composable
private fun TemplateCard(
    state: MainUiState,
    onImportTemplateClick: () -> Unit,
    onResetSampleClick: () -> Unit,
    onEntryChanged: (String, String) -> Unit
) {
    SectionCard(title = "Modelo base (.config)") {
        Text(
            text = "Origem: ${state.templateName}",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF475569)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onImportTemplateClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("Importar .config")
            }
            TextButton(onClick = onResetSampleClick) {
                Text("Restaurar base")
            }
        }

        state.warnings.forEach { warning ->
            Text(
                text = warning,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB45309)
            )
        }

        HorizontalDivider(color = Color(0xFFE2E8F0))

        state.entries.forEach { entry ->
            EntryEditorRow(entry = entry, onValueChange = { onEntryChanged(entry.key, it) })
        }
    }
}

@Composable
private fun EntryEditorRow(
    entry: ConfigEntry,
    onValueChange: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = entry.key,
                style = MaterialTheme.typography.labelLarge,
                fontFamily = FontFamily.Monospace
            )
            Text(
                text = "${entry.value.length}/${entry.expectedLength} hex",
                style = MaterialTheme.typography.labelSmall,
                color = if (entry.validationError == null) Color(0xFF0F766E) else Color(0xFFDC2626)
            )
        }
        OutlinedTextField(
            value = entry.value,
            onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            isError = entry.validationError != null,
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
        )
        if (entry.validationError != null) {
            Text(
                text = entry.validationError,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFDC2626)
            )
        }
    }
}

@Composable
private fun BatchSettingsCard(
    state: MainUiState,
    onPickOutputFolderClick: () -> Unit,
    onOptionsChanged: ((BatchOptions) -> BatchOptions) -> Unit,
    onGeneratePreviewClick: () -> Unit,
    onExportSafClick: () -> Unit
) {
    val opts = state.batchOptions

    SectionCard(title = "Configuração do lote e SAF") {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = opts.prefix,
                onValueChange = { value -> onOptionsChanged { it.copy(prefix = value) } },
                label = { Text("Prefixo") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = opts.count.toString(),
                onValueChange = { value ->
                    val parsed = value.filter(Char::isDigit).toIntOrNull() ?: 1
                    onOptionsChanged { it.copy(count = parsed.coerceIn(1, 500)) }
                },
                label = { Text("Quantidade") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(0.6f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = opts.startIndex.toString(),
                onValueChange = { value ->
                    val parsed = value.filter(Char::isDigit).toIntOrNull() ?: 0
                    onOptionsChanged { it.copy(startIndex = parsed) }
                },
                label = { Text("Índice inicial") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = opts.zeroPad.toString(),
                onValueChange = { value ->
                    val parsed = value.filter(Char::isDigit).toIntOrNull() ?: 3
                    onOptionsChanged { it.copy(zeroPad = parsed.coerceIn(1, 8)) }
                },
                label = { Text("Dígitos (pad)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }

        Text(
            text = "Modo de preenchimento",
            style = MaterialTheme.typography.labelLarge
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            GenerationMode.entries.forEach { mode ->
                val selected = opts.mode == mode
                if (selected) {
                    Button(
                        onClick = { onOptionsChanged { it.copy(mode = mode) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(mode.label, maxLines = 1)
                    }
                } else {
                    OutlinedButton(
                        onClick = { onOptionsChanged { it.copy(mode = mode) } },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(mode.label, maxLines = 1)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Usar data/hora manual", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = opts.useManualTimestamp,
                onCheckedChange = { checked ->
                    onOptionsChanged { it.copy(useManualTimestamp = checked) }
                }
            )
        }

        if (opts.useManualTimestamp) {
            OutlinedTextField(
                value = opts.manualTimestamp,
                onValueChange = { value -> onOptionsChanged { it.copy(manualTimestamp = value) } },
                label = { Text("Timestamp manual") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("Forçar hex minúsculo (0-9, a-f)", style = MaterialTheme.typography.bodyMedium)
            Switch(
                checked = opts.forceLowercaseHex,
                onCheckedChange = { checked ->
                    onOptionsChanged { it.copy(forceLowercaseHex = checked) }
                }
            )
        }

        HorizontalDivider(color = Color(0xFFE2E8F0))

        Text(
            text = if (state.selectedFolderUri != null) {
                "Pasta SAF: ${state.selectedFolderUri.lastPathSegment ?: state.selectedFolderUri}"
            } else {
                "Nenhuma pasta de saída selecionada (UTF-8 sem BOM · LF \\n · CSV incluído)."
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF475569)
        )

        OutlinedButton(
            onClick = onPickOutputFolderClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Escolher pasta de saída (SAF)")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onGeneratePreviewClick,
                modifier = Modifier.weight(1f)
            ) {
                Text("Gerar prévia")
            }
            Button(
                onClick = onExportSafClick,
                enabled = !state.isBusy,
                modifier = Modifier.weight(1f)
            ) {
                Text("Gravar lote + CSV")
            }
        }
    }
}

@Composable
private fun PreviewTab(state: MainUiState) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(state.previewBatch, key = { it.filename }) { item ->
            SectionCard(title = "${item.filename}  ·  ${item.byteSize} bytes  ·  UTF-8 LF") {
                Text(
                    text = item.content.trimEnd('\n'),
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF0F172A)
                )
                Text(
                    text = "SHA-256 (prefixo): ${item.sha256Prefix}  ·  Estado: ${if (item.isValid) "Válido" else "Erro"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (item.isValid) Color(0xFF0F766E) else Color(0xFFDC2626)
                )
            }
        }
    }
}

@Composable
private fun InspectorTab(
    state: MainUiState,
    onInspectChanged: (String, String) -> Unit
) {
    val scrollState = rememberScrollState()
    val modes = listOf("HEX", "ASCII", "BASE64")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        SectionCard(title = "Conversor local Hex ↔ ASCII ↔ Base64") {
            Text(
                text = "Apenas para conferência visual local. Não gera assinaturas nem tokens de servidor.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF475569)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modes.forEach { mode ->
                    if (state.inspectionMode == mode) {
                        Button(
                            onClick = { onInspectChanged(state.inspectionInput, mode) },
                            modifier = Modifier.weight(1f)
                        ) { Text(mode) }
                    } else {
                        OutlinedButton(
                            onClick = { onInspectChanged(state.inspectionInput, mode) },
                            modifier = Modifier.weight(1f)
                        ) { Text(mode) }
                    }
                }
            }

            OutlinedTextField(
                value = state.inspectionInput,
                onValueChange = { onInspectChanged(it, state.inspectionMode) },
                label = { Text("Entrada (${state.inspectionMode})") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth(),
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                state.entries.forEach { entry ->
                    TextButton(onClick = { onInspectChanged(entry.value, "HEX") }) {
                        Text(entry.key.removePrefix("key_").take(14))
                    }
                }
            }

            val res = state.inspectionResult
            if (res.error != null) {
                Text(
                    text = res.error,
                    color = Color(0xFFDC2626),
                    style = MaterialTheme.typography.bodySmall
                )
            } else {
                HorizontalDivider(color = Color(0xFFE2E8F0))
                InspectorValueRow("Hexadecimal (${res.hex.length} chars)", res.hex)
                InspectorValueRow("ASCII (${res.byteCount} bytes)", res.ascii)
                InspectorValueRow("Base64", res.base64)
            }
        }
    }
}

@Composable
private fun InspectorValueRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color(0xFF475569)
        )
        Text(
            text = value.ifEmpty { "—" },
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF0F172A)
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF0F172A)
            )
            content()
            Spacer(modifier = Modifier.height(2.dp))
        }
    }
}
