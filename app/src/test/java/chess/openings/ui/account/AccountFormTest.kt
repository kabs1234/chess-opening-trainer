package chess.openings.ui.account

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountFormTest {
    @Test
    fun emailWithoutDomainIsRejected() {
        assertEquals(FieldError.EMAIL_MALFORMED, emailError("player@club"))
    }

    @Test
    fun blankEmailIsReportedAsMissing() {
        assertEquals(FieldError.EMAIL_MISSING, emailError("  "))
    }

    @Test
    fun ordinaryEmailIsAccepted() {
        assertNull(emailError("first.last+chess@mail.example.com"))
    }

    @Test
    fun newPasswordNeedsEightCharacters() {
        assertEquals(FieldError.PASSWORD_TOO_SHORT, newPasswordError("1234567"))
        assertNull(newPasswordError("12345678"))
    }

    @Test
    fun confirmationMustRepeatThePassword() {
        assertEquals(FieldError.PASSWORDS_DIFFER, confirmationError(password = "12345678", confirmation = "12345679"))
        assertNull(confirmationError(password = "12345678", confirmation = "12345678"))
    }

    @Test
    fun displayNameIsRequiredAndLimitedToFortyCharacters() {
        assertEquals(FieldError.NAME_MISSING, displayNameError("   "))
        assertNull(displayNameError("a".repeat(40)))
        assertEquals(FieldError.NAME_TOO_LONG, displayNameError("a".repeat(41)))
    }
}
