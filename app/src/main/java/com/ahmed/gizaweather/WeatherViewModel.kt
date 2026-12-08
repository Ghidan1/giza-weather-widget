package com.ahmed.gizaweather

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ahmed.gizaweather.data.WeatherRepository
import com.ahmed.gizaweather.data.WeatherSnapshot
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class WeatherUiState {
    data object Loading : WeatherUiState()
    data class Ready(val snapshot: WeatherSnapshot, val isStale: Boolean) : WeatherUiState()
    data class Error(val message: String) : WeatherUiState()
}

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = WeatherRepository(application)

    private val _state = MutableStateFlow<WeatherUiState>(WeatherUiState.Loading)
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    init {
        // Show the cached reading immediately, then refresh in the background.
        val cached = repository.cached()
        if (cached != null) {
            _state.value = WeatherUiState.Ready(cached, isStale = true)
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            if (_state.value !is WeatherUiState.Ready) {
                _state.value = WeatherUiState.Loading
            }
            val fresh = repository.fetch()
            if (fresh != null) {
                _state.value = WeatherUiState.Ready(fresh, isStale = false)
                // Keep the home-screen widgets in sync with the fresh data.
                WeatherWidgetProvider.updateAllWidgets(getApplication())
            } else {
                val cached = repository.cached()
                _state.value = if (cached != null) {
                    WeatherUiState.Ready(cached, isStale = true)
                } else {
                    WeatherUiState.Error("مش قادر أوصل للإنترنت دلوقتي — جرّب تاني بعد شوية")
                }
            }
        }
    }
}
