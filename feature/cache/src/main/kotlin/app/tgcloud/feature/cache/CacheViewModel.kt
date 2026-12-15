package app.tgcloud.feature.cache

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
public class CacheViewModel @Inject constructor(private val repository: CacheRepository) : ViewModel() {
    private val mutableState = MutableStateFlow<CacheUiState>(CacheUiState.Loading)
    private var loadJob: Job? = null

    public val state: StateFlow<CacheUiState> = mutableState.asStateFlow()

    init {
        load()
    }

    public fun retry() {
        load()
    }

    private fun load() {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            mutableState.value = CacheUiState.Loading
            mutableState.value = try {
                repository.getSnapshot().let { snapshot ->
                    if (snapshot.categories.isEmpty()) CacheUiState.Empty(snapshot) else CacheUiState.Content(snapshot)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                CacheUiState.Error
            }
        }
    }
}
