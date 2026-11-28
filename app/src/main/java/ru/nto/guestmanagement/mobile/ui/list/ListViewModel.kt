package ru.nto.guestmanagement.mobile.ui.list

import kotlinx.coroutines.isActive
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class ListViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()
    private var loggingOut = false
    // ViewModel actions and state updates run on the main dispatcher.
    private var refreshGeneration = 0L

    private val _state = mutableStateOf(ListState())
    val state: State<ListState> get() = _state

    fun refresh() {
        if (loggingOut || _state.value.sessionExpired) return
        val targetFilter = _state.value.filter
        val generation = refreshGeneration
        fun isCurrent(): Boolean = generation == refreshGeneration &&
            targetFilter == _state.value.filter && !loggingOut

        gate.launch(viewModelScope) {
            currentCoroutineContext().ensureActive()
            if (!isCurrent()) return@launch
            _state.value = _state.value.copy(isRefreshing = true)
            try {
                val code = container.session.current()
                currentCoroutineContext().ensureActive()
                if (!isCurrent()) return@launch
                if (code == null) {
                    handleUnauthorized(::isCurrent)
                    return@launch
                }

                val result = api.list(code, targetFilter.apiStatus)
                currentCoroutineContext().ensureActive()
                if (!isCurrent()) return@launch
                when (result) {
                    is ApiResult.Success -> {
                        _state.value = _state.value.copy(
                            load = LoadState.Content(result.value, offline = false),
                        )
                    }
                    is ApiResult.Unauthorized -> handleUnauthorized(::isCurrent)
                    is ApiResult.NotFound,
                    is ApiResult.Conflict,
                    is ApiResult.FieldErrors,
                    is ApiResult.Failure,
                    is ApiResult.Network -> {
                        showLoadError()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                if (isCurrent()) showLoadError()
            } finally {
                if (currentCoroutineContext().isActive && isCurrent()) {
                    _state.value = _state.value.copy(isRefreshing = false)
                }
            }
        }
    }

    fun setFilter(filter: StatusFilter) {
        if (loggingOut || _state.value.sessionExpired || filter == _state.value.filter) return
        refreshGeneration++
        gate.cancel()
        _state.value = _state.value.copy(
            isRefreshing = false,
            filter = filter,
            load = LoadState.Loading,
        )
        refresh()
    }

    fun logout(onLogout: () -> Unit) {
        if (loggingOut || _state.value.sessionExpired) return
        loggingOut = true
        refreshGeneration++
        gate.cancel()
        _state.value = _state.value.copy(isRefreshing = false)
        viewModelScope.launch {
            try {
                container.session.clear()
                currentCoroutineContext().ensureActive()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                loggingOut = false
                showLoadError()
                return@launch
            }
            onLogout()
        }
    }

    private fun showLoadError() {
        val current = _state.value.load
        _state.value = _state.value.copy(
            load = if (current is LoadState.Content) current.copy(offline = true)
            else LoadState.Error(R.string.list_error),
        )
    }

    private suspend fun handleUnauthorized(isCurrent: () -> Boolean) {
        if (!isCurrent()) return
        container.session.clear()
        currentCoroutineContext().ensureActive()
        if (isCurrent()) _state.value = _state.value.copy(sessionExpired = true)
    }

    override fun onCleared() {
        refreshGeneration++
        gate.cancel()
        super.onCleared()
    }
}
