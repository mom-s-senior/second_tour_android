package ru.nto.guestmanagement.mobile.ui.form

internal enum class InputMask {
    DATE, TIME, PHONE;

    // Only help with a single digit appended at the end. Do not repair pasted
    // invalid values or silently drop extra characters: the validator decides.
    fun apply(previous: String, input: String): String {
        if (input.length != previous.length + 1 || !input.startsWith(previous) ||
            input.last() !in '0'..'9') return input
        val digit = input.last()
        return when (this) {
            DATE -> when {
                previous.matches(Regex("[0-9]{2}")) -> "$previous.$digit"
                previous.matches(Regex("[0-9]{2}\\.[0-9]{2}")) -> "$previous.$digit"
                else -> input
            }
            TIME -> if (previous.matches(Regex("[0-9]{2}"))) "$previous:$digit" else input
            PHONE -> when {
                previous.isEmpty() && digit == '7' -> "+7"
                previous.isEmpty() && digit == '9' -> "+79"
                else -> input
            }
        }
    }
}


// Separators are visual only. Invalid input must remain visible and reach validation.
internal fun phonePresentation(value: String): PhonePresentation {
    if (!value.matches(Regex("[+]7[0-9]{0,10}"))) {
        val identity = (0..value.length).toList()
        return PhonePresentation(value, identity, identity)
    }
    val text = StringBuilder()
    val originalOffsets = IntArray(value.length + 1)
    val displayedOffsets = mutableListOf(0)
    for (index in value.indices) {
        val separator = when (index) {
            2 -> " ("
            5 -> ") "
            8, 10 -> "-"
            else -> ""
        }
        for (char in separator) {
            text.append(char)
            displayedOffsets.add(index)
        }
        originalOffsets[index] = text.length
        text.append(value[index])
        displayedOffsets.add(index + 1)
    }
    originalOffsets[value.length] = text.length
    return PhonePresentation(text.toString(), originalOffsets.toList(), displayedOffsets)
}

internal data class PhonePresentation(
    val text: String,
    val originalOffsets: List<Int>,
    val displayedOffsets: List<Int>,
)
