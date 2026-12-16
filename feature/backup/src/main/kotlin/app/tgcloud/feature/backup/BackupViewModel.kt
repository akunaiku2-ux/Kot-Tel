package app.tgcloud.feature.backup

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
public class BackupViewModel @Inject constructor(private val repository: BackupRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<BackupUiState>(BackupUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<BackupUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    public fun retry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = BackupUiState.Loading
            mutableState.value = try {
                repository.getSnapshot().let { snapshot ->
                    if (snapshot.lastBackupDescription == null) {
                        BackupUiState.Empty(snapshot)
                    } else {
                        BackupUiState.Content(snapshot)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                BackupUiState.Error
            }
        }
    }
}
