package ru.nto.guestmanagement.mobile.ui.form

import androidx.annotation.StringRes

data class FormState(
    val fullName: String = "",
    val phone: String = "",
    val organization: String = "",
    val purpose: String = "",
    val date: String = "",
    val timeFrom: String = "",
    val timeTo: String = "",
    val submitAttempted: Boolean = false,
    val clientErrors: Map<String, Int> = emptyMap(),
    val serverErrors: Map<String, String> = emptyMap(),
    @param:StringRes val commonErrorRes: Int? = null,
    val isLoading: Boolean = false,
    val sessionExpired: Boolean = false,
)

internal object FormFields {
    const val FULL_NAME = "fullName"
    const val PHONE = "phone"
    const val ORGANIZATION = "organization"
    const val PURPOSE = "purpose"
    const val DATE = "date"
    const val VALID_FROM = "validFrom"
    const val VALID_TO = "validTo"
}
