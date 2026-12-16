package app.tgcloud.feature.drive

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
public class DriveViewModel @Inject constructor(private val repository: DriveRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(DriveUiState())
    private var loadJob: Job? = null
    private var allFiles: List<DriveFileUi> = emptyList()

    public val state: StateFlow<DriveUiState> = mutableState.asStateFlow()

    init {
        observeFiles()
    }

    public fun updateQuery(query: String) {
        mutableState.update { current -> current.copy(query = query, files = allFiles.matching(query)) }
    }

    public fun retry() {
        observeFiles()
    }

    private fun observeFiles() {
        loadJob?.cancel()
        mutableState.update { it.copy(isLoading = true, hasError = false) }
        loadJob = viewModelScope.launch {
            try {
                repository.observeFiles().collect { files ->
                    allFiles = files
                    mutableState.update { current ->
                        current.copy(
                            isLoading = false,
                            hasError = false,
                            files = files.matching(current.query),
                        )
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                allFiles = emptyList()
                mutableState.update { current ->
                    current.copy(isLoading = false, hasError = true, files = emptyList())
                }
            }
        }
    }
}

private fun List<DriveFileUi>.matching(query: String): List<DriveFileUi> =
    if (query.isBlank()) this else filter { it.name.contains(query.trim(), ignoreCase = true) }
