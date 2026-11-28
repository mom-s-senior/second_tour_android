package ru.nto.guestmanagement.mobile.ui.details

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
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.di.AppContainer
import ru.nto.guestmanagement.mobile.ui.refresh.RefreshGate

class DetailsViewModel(
    private val container: AppContainer,
    private val requestId: Long,
) : ViewModel() {
    private val api = RequestsApi(container.httpClient)
    private val gate = RefreshGate()

    private val _state = mutableStateOf(DetailsState())
    val state: State<DetailsState> get() = _state

    fun refresh() {
        if (_state.value.isCancelling || _state.value.sessionExpired) return
        gate.launch(viewModelScope) {
            _state.value = _state.value.copy(isRefreshing = true)
            try {
                val code = container.session.current()
                currentCoroutineContext().ensureActive()
                if (code == null) {
                    handleUnauthorized()
                    return@launch
                }

                val result = api.get(code, requestId)
                currentCoroutineContext().ensureActive()
                when (result) {
                    is ApiResult.Success -> {
                        _state.value = _state.value.copy(
                            load = LoadState.Content(result.value, offline = false),
                            showCancelDialog = _state.value.showCancelDialog &&
                                result.value.status == RequestStatus.PENDING,
                        )
                    }
                    is ApiResult.Unauthorized -> handleUnauthorized()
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
                showLoadError()
            } finally {
                if (currentCoroutineContext().isActive) {
                    _state.value = _state.value.copy(isRefreshing = false)
                }
            }
        }
    }

    fun onCancelClick() {
        if (!canCancel()) return
        _state.value = _state.value.copy(showCancelDialog = true)
    }

    fun onCancelDismiss() {
        _state.value = _state.value.copy(showCancelDialog = false)
    }

    fun confirmCancel() {
        if (!canCancel()) {
            onCancelDismiss()
            return
        }
        gate.cancel()
        _state.value = _state.value.copy(
            showCancelDialog = false,
            isRefreshing = false,
            isCancelling = true,
            cancelErrorRes = null,
        )

        viewModelScope.launch {
            try {
                val code = container.session.current()
                currentCoroutineContext().ensureActive()
                if (code == null) {
                    handleUnauthorized()
                    return@launch
                }

                val result = api.cancel(code, requestId)
                currentCoroutineContext().ensureActive()
                when (result) {
                    is ApiResult.Success -> {
                        _state.value = _state.value.copy(
                            load = LoadState.Content(result.value, offline = false),
                            cancelErrorRes = null,
                        )
                    }
                    is ApiResult.Conflict -> {
                        _state.value = _state.value.copy(
                            cancelErrorRes = R.string.details_cancel_conflict,
                        )
                        reloadSilently(code)
                    }
                    is ApiResult.Unauthorized -> handleUnauthorized()
                    is ApiResult.Network -> {
                        _state.value = _state.value.copy(
                            cancelErrorRes = R.string.details_cancel_network,
                        )
                    }
                    is ApiResult.NotFound,
                    is ApiResult.FieldErrors,
                    is ApiResult.Failure -> {
                        _state.value = _state.value.copy(
                            cancelErrorRes = R.string.details_cancel_other,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                if (_state.value.cancelErrorRes == null) {
                    _state.value = _state.value.copy(cancelErrorRes = R.string.details_cancel_other)
                }
            } finally {
                _state.value = _state.value.copy(isCancelling = false)
            }
        }
    }

    private fun canCancel(): Boolean {
        val current = _state.value
        return !current.isCancelling && !current.sessionExpired &&
            (current.load as? LoadState.Content)?.data?.status == RequestStatus.PENDING
    }

    private fun showLoadError() {
        val current = _state.value.load
        _state.value = _state.value.copy(
            load = if (current is LoadState.Content) current.copy(offline = true)
            else LoadState.Error(R.string.details_error),
        )
    }

    private suspend fun reloadSilently(code: String) {
        val result = api.get(code, requestId)
        currentCoroutineContext().ensureActive()
        when (result) {
            is ApiResult.Success -> {
                _state.value = _state.value.copy(
                    load = LoadState.Content(result.value, offline = false),
                )
            }
            is ApiResult.Unauthorized -> handleUnauthorized()
            else -> Unit
        }
    }

    private suspend fun handleUnauthorized() {
        container.session.clear()
        currentCoroutineContext().ensureActive()
        _state.value = _state.value.copy(sessionExpired = true)
    }

    override fun onCleared() {
        gate.cancel()
        super.onCleared()
    }
}
