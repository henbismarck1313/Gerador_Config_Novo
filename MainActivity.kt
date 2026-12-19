package com.configbatch.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.configbatch.android.ui.ConfigBatchApp
import com.configbatch.android.ui.ConfigBatchTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            ConfigBatchTheme {
                val viewModel: MainViewModel = viewModel()
                val uiState by viewModel.uiState.collectAsState()

                val importTemplateLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocument()
                ) { uri ->
                    if (uri != null) {
                        viewModel.importTemplateFromUri(uri)
                    }
                }

                val pickOutputFolderLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.OpenDocumentTree()
                ) { uri ->
                    if (uri != null) {
                        viewModel.setOutputFolderUri(uri)
                    }
                }

                ConfigBatchApp(
                    state = uiState,
                    onTabSelected = viewModel::setActiveTab,
                    onImportTemplateClick = {
                        importTemplateLauncher.launch(arrayOf("*/*"))
                    },
                    onResetSampleClick = viewModel::loadDefaultSample,
                    onPickOutputFolderClick = {
                        pickOutputFolderLauncher.launch(uiState.selectedFolderUri)
                    },
                    onEntryChanged = viewModel::updateEntryValue,
                    onOptionsChanged = viewModel::updateBatchOptions,
                    onGeneratePreviewClick = viewModel::regeneratePreview,
                    onExportSafClick = viewModel::exportBatchToSaf,
                    onInspectChanged = viewModel::updateInspection
                )
            }
        }
    }
}
