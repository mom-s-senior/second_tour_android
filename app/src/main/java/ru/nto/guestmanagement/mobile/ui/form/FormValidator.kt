package ru.nto.guestmanagement.mobile.ui.form

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.toApi

object FormValidator {
    private val dateFormatter = DateTimeFormatter
        .ofPattern("dd.MM.uuuu", Locale.ROOT)
        .withResolverStyle(ResolverStyle.STRICT)

    private val dateRegex = Regex("""^\d{2}\.\d{2}\.\d{4}$""")
    private val timeRegex = Regex("""^\d{2}:\d{2}$""")
    private val phoneRegex = Regex("""^\+7\d{10}$""")

    fun validate(state: FormState, now: LocalDateTime): Map<String, Int> {
        val errors = mutableMapOf<String, Int>()

        val fullName = state.fullName.trim()
        if (fullName.length !in 5..150) {
            errors[FormFields.FULL_NAME] = R.string.form_error_full_name
        }

        val phone = state.phone.trim()
        if (!phoneRegex.matches(phone)) {
            errors[FormFields.PHONE] = R.string.form_error_phone
        }

        val organization = state.organization.trim()
        if (organization.length > 150) {
            errors[FormFields.ORGANIZATION] = R.string.form_error_organization
        }

        val purpose = state.purpose.trim()
        if (purpose.length !in 5..200) {
            errors[FormFields.PURPOSE] = R.string.form_error_purpose
        }

        val date = parseDate(state.date)
        if (date == null) {
            errors[FormFields.DATE] = R.string.form_error_date
        }

        val timeFrom = parseTime(state.timeFrom)
        when {
            timeFrom == null -> {
                errors[FormFields.VALID_FROM] = R.string.form_error_time_from_format
            }
            date != null && LocalDateTime.of(date, timeFrom).isBefore(now) -> {
                errors[FormFields.VALID_FROM] = R.string.form_error_time_from_past
            }
        }

        val timeTo = parseTime(state.timeTo)
        when {
            timeTo == null -> {
                errors[FormFields.VALID_TO] = R.string.form_error_time_to_format
            }
            timeFrom != null && !timeTo.isAfter(timeFrom) -> {
                errors[FormFields.VALID_TO] = R.string.form_error_time_to_order
            }
        }

        return errors
    }

    fun parseDate(input: String): LocalDate? {
        val trimmed = input.trim()
        if (!dateRegex.matches(trimmed)) return null
        return runCatching { LocalDate.parse(trimmed, dateFormatter) }.getOrNull()
    }

    fun parseTime(input: String): LocalTime? {
        val trimmed = input.trim()
        if (!timeRegex.matches(trimmed)) return null
        return runCatching { LocalTime.parse(trimmed) }.getOrNull()
    }

    fun buildBody(state: FormState): CreateRequestBody {
        val date = requireNotNull(parseDate(state.date))
        val from = requireNotNull(parseTime(state.timeFrom))
        val to = requireNotNull(parseTime(state.timeTo))
        val organization = state.organization.trim()
        return CreateRequestBody(
            fullName = state.fullName.trim(),
            phone = state.phone.trim(),
            organization = organization.ifEmpty { null },
            purpose = state.purpose.trim(),
            validFrom = LocalDateTime.of(date, from).toApi(),
            validTo = LocalDateTime.of(date, to).toApi(),
        )
    }
}
