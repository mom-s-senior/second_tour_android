package ru.nto.guestmanagement.mobile.ui.login

import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.ApiResult
import ru.nto.guestmanagement.mobile.data.RequestsApi
import ru.nto.guestmanagement.mobile.di.AppContainer

class LoginViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)

    private val _state = mutableStateOf(LoginState())
    val state: State<LoginState> get() = _state

    private var sessionChecked = false
    private var sessionCheckJob: Job? = null

    fun checkSavedSession(sessionExpired: Boolean, onLoggedIn: () -> Unit) {
        if (sessionExpired) {
            sessionCheckJob?.cancel()
            _state.value = _state.value.copy(
                sessionExpired = true,
                code = "",
                checkingSession = false,
            )
            sessionChecked = true
            return
        }
        if (sessionChecked) return
        sessionChecked = true

        sessionCheckJob = viewModelScope.launch {
            val saved = try {
                container.session.current().also { currentCoroutineContext().ensureActive() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _state.value = _state.value.copy(errorRes = R.string.login_error_other)
                null
            }
            _state.value = _state.value.copy(checkingSession = false)
            if (saved != null) onLoggedIn()
        }
    }

    fun onCodeChanged(value: String) {
        if (_state.value.isLoading || _state.value.checkingSession) return
        _state.value = _state.value.copy(
            code = value,
            errorRes = null,
        )
    }

    fun submit(onLoggedIn: () -> Unit) {
        val current = _state.value
        if (!current.isSubmitEnabled || current.checkingSession) return

        _state.value = current.copy(
            isLoading = true,
            errorRes = null,
        )

        viewModelScope.launch {
            var loggedIn = false
            try {
                val result = api.auth(current.code)
                currentCoroutineContext().ensureActive()
                when (result) {
                    is ApiResult.Success -> {
                        container.session.save(current.code)
                        currentCoroutineContext().ensureActive()
                        loggedIn = true
                    }
                    is ApiResult.Unauthorized -> {
                        _state.value = _state.value.copy(errorRes = R.string.login_error_unknown_code)
                    }
                    is ApiResult.Network -> {
                        _state.value = _state.value.copy(errorRes = R.string.login_error_network)
                    }
                    is ApiResult.NotFound,
                    is ApiResult.Conflict,
                    is ApiResult.FieldErrors,
                    is ApiResult.Failure -> {
                        _state.value = _state.value.copy(errorRes = R.string.login_error_other)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _state.value = _state.value.copy(errorRes = R.string.login_error_other)
            } finally {
                _state.value = _state.value.copy(isLoading = false)
            }
            if (loggedIn) onLoggedIn()
        }
    }
}
