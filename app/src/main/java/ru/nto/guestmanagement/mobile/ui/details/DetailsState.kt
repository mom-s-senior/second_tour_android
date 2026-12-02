package ru.nto.guestmanagement.mobile.ui.details

import androidx.annotation.StringRes
import ru.nto.guestmanagement.mobile.data.RequestDetails

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Content<T>(val data: T, val offline: Boolean = false) : LoadState<T>
    data class Error(@param:StringRes val messageRes: Int) : LoadState<Nothing>
}

data class DetailsState(
    val load: LoadState<RequestDetails> = LoadState.Loading,
    val showCancelDialog: Boolean = false,
    val isCancelling: Boolean = false,
    @param:StringRes val cancelErrorRes: Int? = null,
    val sessionExpired: Boolean = false,
    val isRefreshing: Boolean = false,
)
