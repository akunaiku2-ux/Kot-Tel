package app.tgcloud.drive.features.drive

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.tgcloud.drive.data.drive.DriveFileUi
import app.tgcloud.drive.data.drive.DriveRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
internal data class DriveUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val query: String = "",
    val files: List<DriveFileUi> = emptyList(),
)

@HiltViewModel
internal class DriveViewModel @Inject constructor(
    repository: DriveRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(DriveUiState())
    private var allFiles: List<DriveFileUi> = emptyList()

    val state: StateFlow<DriveUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeFiles()
                .catch { mutableState.update { current -> current.copy(isLoading = false, hasError = true) } }
                .collect { files ->
                    allFiles = files
                    mutableState.update { current ->
                        current.copy(
                            isLoading = false,
                            hasError = false,
                            files = files.matching(current.query),
                        )
                    }
                }
        }
    }

    fun updateQuery(query: String) {
        mutableState.update { current ->
            current.copy(query = query, files = allFiles.matching(query))
        }
    }
}

private fun List<DriveFileUi>.matching(query: String): List<DriveFileUi> =
    if (query.isBlank()) this else filter { it.name.contains(query.trim(), ignoreCase = true) }
