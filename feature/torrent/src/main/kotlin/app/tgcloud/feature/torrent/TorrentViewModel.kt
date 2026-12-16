package app.tgcloud.feature.torrent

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
public class TorrentViewModel @Inject constructor(private val repository: TorrentRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<TorrentUiState>(TorrentUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<TorrentUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    public fun retry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = TorrentUiState.Loading
            mutableState.value = try {
                repository.getSnapshot().let { snapshot ->
                    if (snapshot.tasks.isEmpty()) TorrentUiState.Empty(snapshot) else TorrentUiState.Content(snapshot)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TorrentUiState.Error
            }
        }
    }
}
