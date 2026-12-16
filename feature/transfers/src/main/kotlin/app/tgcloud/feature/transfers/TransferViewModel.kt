package app.tgcloud.feature.transfers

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
public class TransferViewModel @Inject constructor(private val repository: TransferRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<TransferUiState>(TransferUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<TransferUiState> = mutableState.asStateFlow()

    public fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = TransferUiState.Loading
            mutableState.value = try {
                repository.getQueue().let { queue ->
                    if (queue.items.isEmpty()) TransferUiState.Empty else TransferUiState.Content(queue)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                TransferUiState.Error
            }
        }
    }

    public fun retry() = load()
}
