package ru.nto.guestmanagement.mobile.ui.form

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

class FormViewModel(private val container: AppContainer) : ViewModel() {
    private val api = RequestsApi(container.httpClient)

    private val _state = mutableStateOf(FormState())
    val state: State<FormState> get() = _state

    fun onFullNameChanged(value: String) = updateField(FormFields.FULL_NAME) { copy(fullName = value) }
    fun onPhoneChanged(value: String) = updateField(FormFields.PHONE) { copy(phone = value) }
    fun onOrganizationChanged(value: String) = updateField(FormFields.ORGANIZATION) { copy(organization = value) }
    fun onPurposeChanged(value: String) = updateField(FormFields.PURPOSE) { copy(purpose = value) }
    fun onDateChanged(value: String) = updateField(null) { copy(date = value) }
    fun onTimeFromChanged(value: String) = updateField(FormFields.VALID_FROM) { copy(timeFrom = value) }
    fun onTimeToChanged(value: String) = updateField(FormFields.VALID_TO) { copy(timeTo = value) }

    private fun updateField(
        serverErrorKey: String?,
        transform: FormState.() -> FormState,
    ) {
        if (_state.value.isLoading || _state.value.sessionExpired) return
        val now = container.timeProvider.now()
        var updated = _state.value.transform()
        if (serverErrorKey != null && serverErrorKey in updated.serverErrors) {
            updated = updated.copy(serverErrors = updated.serverErrors - serverErrorKey)
        }
        if (updated.submitAttempted) {
            updated = updated.copy(clientErrors = FormValidator.validate(updated, now))
        }
        _state.value = updated
    }

    fun submit(onCreated: () -> Unit) {
        if (_state.value.isLoading || _state.value.sessionExpired) return

        val now = container.timeProvider.now()
        val errors = FormValidator.validate(_state.value, now)
        if (errors.isNotEmpty()) {
            _state.value = _state.value.copy(
                submitAttempted = true,
                clientErrors = errors,
            )
            return
        }

        val body = FormValidator.buildBody(_state.value)
        _state.value = _state.value.copy(
            isLoading = true,
            submitAttempted = true,
            clientErrors = emptyMap(),
            commonErrorRes = null,
            serverErrors = emptyMap(),
        )

        viewModelScope.launch {
            var created = false
            try {
                val code = container.session.current()
                currentCoroutineContext().ensureActive()
                if (code == null) {
                    handleUnauthorized()
                    return@launch
                }

                val result = api.create(code, body)
                currentCoroutineContext().ensureActive()
                when (result) {
                    is ApiResult.Success -> created = true
                    is ApiResult.FieldErrors -> {
                        _state.value = _state.value.copy(
                            serverErrors = result.errors,
                        )
                    }
                    is ApiResult.Conflict -> {
                        _state.value = _state.value.copy(
                            commonErrorRes = R.string.form_error_duplicate,
                        )
                    }
                    is ApiResult.Unauthorized -> handleUnauthorized()
                    is ApiResult.Network -> {
                        _state.value = _state.value.copy(
                            commonErrorRes = R.string.form_error_network,
                        )
                    }
                    is ApiResult.NotFound,
                    is ApiResult.Failure -> {
                        _state.value = _state.value.copy(
                            commonErrorRes = R.string.form_error_other,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                currentCoroutineContext().ensureActive()
                _state.value = _state.value.copy(commonErrorRes = R.string.form_error_other)
            } finally {
                _state.value = _state.value.copy(isLoading = false)
            }
            if (created) onCreated()
        }
    }

    private suspend fun handleUnauthorized() {
        container.session.clear()
        currentCoroutineContext().ensureActive()
        _state.value = _state.value.copy(sessionExpired = true)
    }
}
