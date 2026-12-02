package ru.nto.guestmanagement.mobile.ui.list

import androidx.annotation.StringRes
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.RequestStatus
import ru.nto.guestmanagement.mobile.data.RequestSummary
import ru.nto.guestmanagement.mobile.ui.TestIds

sealed interface LoadState<out T> {
    data object Loading : LoadState<Nothing>
    data class Content<T>(val data: T, val offline: Boolean = false) : LoadState<T>
    data class Error(@param:StringRes val messageRes: Int) : LoadState<Nothing>
}

enum class StatusFilter(
    val apiStatus: RequestStatus?,
    @param:StringRes val labelRes: Int,
    val testTag: String,
) {
    ALL(null, R.string.filter_all, TestIds.REQUESTS_FILTER_ALL),
    PENDING(RequestStatus.PENDING, R.string.filter_pending, TestIds.REQUESTS_FILTER_PENDING),
    APPROVED(RequestStatus.APPROVED, R.string.filter_approved, TestIds.REQUESTS_FILTER_APPROVED),
    REJECTED(RequestStatus.REJECTED, R.string.filter_rejected, TestIds.REQUESTS_FILTER_REJECTED),
    CANCELLED(RequestStatus.CANCELLED, R.string.filter_cancelled, TestIds.REQUESTS_FILTER_CANCELLED),
}

data class ListState(
    val filter: StatusFilter = StatusFilter.ALL,
    val load: LoadState<List<RequestSummary>> = LoadState.Loading,
    val sessionExpired: Boolean = false,
    val isRefreshing: Boolean = false,
)
