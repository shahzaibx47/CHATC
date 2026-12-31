package com.chatc.app.feature.settings

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.SdStorage
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.chatc.app.core.common.DateTimeUtils
import com.chatc.app.core.designsystem.components.ChatcOutlinedButton
import com.chatc.app.core.designsystem.components.ChatcTopBar
import com.chatc.app.core.designsystem.components.InfoBanner
import com.chatc.app.core.designsystem.components.SectionHeader
import com.chatc.app.core.designsystem.components.SettingRow
import com.chatc.app.core.designsystem.components.SwitchSettingRow
import com.chatc.app.core.designsystem.theme.ChatcTheme
import com.chatc.app.domain.model.AppSettings
import com.chatc.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

data class StorageUiState(
    val settings: AppSettings = AppSettings(),
    val cacheBytes: Long = 0L,
    val appFilesBytes: Long = 0L,
    val databaseBytes: Long = 0L,
    val clearing: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class StorageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val sizes = MutableStateFlow(Sizes())
    private val status = MutableStateFlow(Status())

    private data class Sizes(
        val cache: Long = 0L,
        val files: Long = 0L,
        val db: Long = 0L,
    )

    private data class Status(
        val clearing: Boolean = false,
        val message: String? = null,
    )

    val uiState: StateFlow<StorageUiState> = combine(
        settingsRepository.settings,
        sizes,
        status,
    ) { settings, s, st ->
        StorageUiState(
            settings = settings,
            cacheBytes = s.cache,
            appFilesBytes = s.files,
            databaseBytes = s.db,
            clearing = st.clearing,
            message = st.message,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageUiState())

    init {
        refreshSizes()
    }

    private fun refreshSizes() {
        viewModelScope.launch {
            val s = withContext(Dispatchers.IO) {
                Sizes(
                    cache = dirSize(context.cacheDir),
                    files = dirSize(context.filesDir),
                    db = dirSize(File(context.applicationInfo.dataDir, "databases")),
                )
            }
            sizes.value = s
        }
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return runCatching {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        }.getOrDefault(0L)
    }

    fun clearCache() {
        if (status.value.clearing) return
        status.value = Status(clearing = true)
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                context.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            }
            refreshSizes()
            status.value = Status(message = "Cache cleared.")
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch { settingsRepository.update(transform) }
    }
}

@Composable
fun StorageScreen(
    onBack: () -> Unit,
    viewModel: StorageViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = ChatcTheme.colors

    Scaffold(
        containerColor = colors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            ChatcTopBar(
                title = "Storage & data",
                subtitle = "Cache, downloads and local data",
                onBack = onBack,
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SettingRow(
                        icon = Icons.Outlined.SdStorage,
                        title = "Cache",
                        trailingText = DateTimeUtils.formatFileSize(state.cacheBytes).ifBlank { "0 KB" },
                        onClick = null,
                    )
                    SettingRow(
                        icon = Icons.Outlined.SdStorage,
                        title = "Local media & files",
                        trailingText = DateTimeUtils.formatFileSize(state.appFilesBytes).ifBlank { "0 KB" },
                        onClick = null,
                    )
                    SettingRow(
                        icon = Icons.Outlined.SdStorage,
                        title = "Message database",
                        trailingText = DateTimeUtils.formatFileSize(state.databaseBytes).ifBlank { "0 KB" },
                        onClick = null,
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            ChatcOutlinedButton(
                text = if (state.clearing) "Clearing..." else "Clear cache",
                onClick = viewModel::clearCache,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.clearing,
            )
            if (state.message != null) {
                Spacer(Modifier.height(8.dp))
                InfoBanner(text = state.message ?: "", modifier = Modifier.fillMaxWidth())
            }

            Spacer(Modifier.height(20.dp))
            SectionHeader(title = "Automatic media download")

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface,
            ) {
                Column {
                    SwitchSettingRow(
                        icon = Icons.Outlined.Wifi,
                        title = "Auto-download on Wi-Fi",
                        subtitle = "Images and videos download automatically",
                        checked = state.settings.autoDownloadWifi,
                        onCheckedChange = { value ->
                            viewModel.updateSettings { it.copy(autoDownloadWifi = value) }
                        },
                    )
                    SwitchSettingRow(
                        icon = Icons.Outlined.SignalCellularAlt,
                        title = "Auto-download on mobile data",
                        subtitle = "May use your data plan",
                        checked = state.settings.autoDownloadCellular,
                        onCheckedChange = { value ->
                            viewModel.updateSettings { it.copy(autoDownloadCellular = value) }
                        },
                        showDivider = false,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                text = "Clearing cache removes temporary files only. Chats, media sent by you and local profile data are kept.",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}
