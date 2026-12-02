package ru.nto.guestmanagement.mobile.ui.login

import androidx.annotation.StringRes

data class LoginState(
    val code: String = "",
    val isLoading: Boolean = false,
    @param:StringRes val errorRes: Int? = null,
    val sessionExpired: Boolean = false,
    val checkingSession: Boolean = true,
) {
    val isSubmitEnabled: Boolean
        get() = !isLoading && isCodeValid(code)
}

fun isCodeValid(code: String): Boolean =
    code.length == 4 && code.all { it in 'A'..'Z' || it in 'a'..'z' || it in '0'..'9' }
