package app.tgcloud.feature.filedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
public class FileDetailViewModel @Inject constructor(private val repository: FileDetailRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<FileDetailUiState>(FileDetailUiState.Loading)
    private var loadJob: Job? = null
    private var requestedFileId: String? = null

    public val state: StateFlow<FileDetailUiState> = mutableState.asStateFlow()

    public fun load(fileId: String) {
        requestedFileId = fileId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = FileDetailUiState.Loading
            mutableState.value = try {
                repository.getFile(fileId)?.let { FileDetailUiState.Content(it) } ?: FileDetailUiState.Missing
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                FileDetailUiState.Error
            }
        }
    }

    public fun retry() {
        requestedFileId?.let(::load)
    }
}
