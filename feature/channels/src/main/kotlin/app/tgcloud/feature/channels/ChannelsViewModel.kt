package app.tgcloud.feature.channels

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
public class ChannelsViewModel @Inject constructor(private val repository: ChannelsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<ChannelsUiState>(ChannelsUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<ChannelsUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    public fun retry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = ChannelsUiState.Loading
            mutableState.value = try {
                repository.getOverview().let { overview ->
                    if (overview.channels.isEmpty()) {
                        ChannelsUiState.Empty(overview)
                    } else {
                        ChannelsUiState.Content(overview)
                    }
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                ChannelsUiState.Error
            }
        }
    }
}
