package chess.openings.ui.account

import chess.openings.data.account.AccountError

const val MAX_DISPLAY_NAME_LENGTH = 40
private const val MIN_PASSWORD_LENGTH = 8
private val EMAIL_PATTERN = Regex("""[^@\s]+@[^@\s.]+(\.[^@\s.]+)+""")

enum class FieldError(val message: String) {
    NAME_MISSING("Enter a name"),
    NAME_TOO_LONG("Use at most $MAX_DISPLAY_NAME_LENGTH characters"),
    EMAIL_MISSING("Enter your email"),
    EMAIL_MALFORMED("This doesn't look like an email address"),
    PASSWORD_MISSING("Enter your password"),
    PASSWORD_TOO_SHORT("Use at least $MIN_PASSWORD_LENGTH characters"),
    PASSWORDS_DIFFER("The passwords don't match"),
}

fun displayNameError(displayName: String): FieldError? = when {
    displayName.isBlank() -> FieldError.NAME_MISSING
    displayName.trim().length > MAX_DISPLAY_NAME_LENGTH -> FieldError.NAME_TOO_LONG
    else -> null
}

fun emailError(email: String): FieldError? = when {
    email.isBlank() -> FieldError.EMAIL_MISSING
    !EMAIL_PATTERN.matches(email.trim()) -> FieldError.EMAIL_MALFORMED
    else -> null
}

fun newPasswordError(password: String): FieldError? =
    if (password.length < MIN_PASSWORD_LENGTH) FieldError.PASSWORD_TOO_SHORT else null

fun confirmationError(password: String, confirmation: String): FieldError? =
    if (password == confirmation) null else FieldError.PASSWORDS_DIFFER

val AccountError.message: String
    get() = when (this) {
        AccountError.EMAIL_TAKEN -> "An account with this email already exists. Sign in instead."
        AccountError.EMAIL_REJECTED -> "This email address isn't valid."
        AccountError.PASSWORD_TOO_WEAK -> "This password is too easy to guess. Try a longer one."
        AccountError.WRONG_CREDENTIALS -> "The email or password is wrong."
        AccountError.TOO_MANY_ATTEMPTS -> "Too many attempts. Wait a few minutes and try again."
        AccountError.NO_CONNECTION -> "No connection to the server. Check your internet and try again."
        AccountError.UNKNOWN -> "Something went wrong. Try again."
    }
