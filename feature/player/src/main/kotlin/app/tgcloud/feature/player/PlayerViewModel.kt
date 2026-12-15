package app.tgcloud.feature.player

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
public class PlayerViewModel @Inject constructor(private val repository: PlayerRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<PlayerUiState>(PlayerUiState.Loading)
    private var loadJob: Job? = null
    private var requestedSourceId: String? = null

    public val state: StateFlow<PlayerUiState> = mutableState.asStateFlow()

    public fun load(sourceId: String) {
        requestedSourceId = sourceId
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = PlayerUiState.Loading
            mutableState.value = try {
                repository.getSource(sourceId)?.let { PlayerUiState.Content(it) } ?: PlayerUiState.Missing
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                PlayerUiState.Error
            }
        }
    }

    public fun retry() {
        requestedSourceId?.let(::load)
    }
}
