package app.tgcloud.feature.sync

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
public class SyncViewModel @Inject constructor(private val repository: SyncRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<SyncUiState>(SyncUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<SyncUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    public fun retry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = SyncUiState.Loading
            mutableState.value = try {
                repository.getSnapshot().let { snapshot ->
                    if (snapshot.hasHistory()) SyncUiState.Content(snapshot) else SyncUiState.Empty(snapshot)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                SyncUiState.Error
            }
        }
    }
}

private fun SyncSnapshot.hasHistory(): Boolean =
    lastRunDescription != null || pendingChangeCount != null || conflictCount != null
