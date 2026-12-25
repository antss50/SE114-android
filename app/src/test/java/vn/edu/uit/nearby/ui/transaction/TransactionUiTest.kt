package vn.edu.uit.nearby.ui.transaction

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import vn.edu.uit.nearby.core.common.DomainError

class TransactionUiTest {

    @Test
    fun `a missing fix cannot be sent`() {
        assertNotNull(checkInFixProblem(null))
    }

    @Test
    fun `a weak fix over 100 m is refused before calling the server`() {
        val message = checkInFixProblem(150.0)
        assertNotNull(message)
        assertTrue(message!!.contains("150 m"))
    }

    @Test
    fun `fixes up to 100 m are sent`() {
        assertNull(checkInFixProblem(8.0))
        assertNull(checkInFixProblem(100.0))
    }

    @Test
    fun `tags follow the star rule of the backend`() {
        assertTrue(tagFitsStars(positive = true, stars = 5))
        assertTrue(tagFitsStars(positive = true, stars = 3))
        assertFalse(tagFitsStars(positive = true, stars = 2))
        assertTrue(tagFitsStars(positive = false, stars = 1))
        assertTrue(tagFitsStars(positive = false, stars = 3))
        assertFalse(tagFitsStars(positive = false, stars = 4))
    }

    @Test
    fun `trade errors read as plain Vietnamese`() {
        assertEquals(
            "Bạn đã có một đề nghị đang mở cho tin này.",
            formatTransactionError(DomainError.OfferAlreadyOpen("tx-1"))
        )
        assertEquals(
            "Tin không còn bán (đã ẩn, đã giữ hoặc đã bán).",
            formatTransactionError(DomainError.Conflict("LISTING_NOT_AVAILABLE", null))
        )
        assertEquals(
            "Bạn không thể mua tin của chính mình.",
            formatTransactionError(DomainError.Unknown("SELF_ACTION_NOT_ALLOWED", null))
        )
    }
}
