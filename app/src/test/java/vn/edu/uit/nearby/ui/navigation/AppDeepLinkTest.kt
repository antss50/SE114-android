package vn.edu.uit.nearby.ui.navigation

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource

class AppDeepLinkTest {

    @ParameterizedTest
    @MethodSource("links")
    fun `maps each server address`(link: String?, expected: Any?) {
        assertEquals(expected, destinationFor(link))
    }

    companion object {
        @JvmStatic
        fun links(): List<Array<Any?>> = listOf(
            arrayOf("app://conversations/c-1", ChatDestination("c-1")),
            arrayOf("app://transactions/t-1", TransactionDetailDestination("t-1")),
            arrayOf("app://listings/l-1", ListingDetailDestination("l-1")),
            arrayOf("app://users/u-1", PublicProfileDestination("u-1")),
            arrayOf("app://areas/a-1", ManageAreasDestination),
            arrayOf("app://home", HomeDestination),
            arrayOf("app://account", ProfileDestination),
            arrayOf("app://disputes/d-1", DisputeDetailDestination("d-1")),
            arrayOf("app://conversations", null),
            arrayOf("app://conversations/a/b", null),
            arrayOf("https://conversations/c-1", null),
            arrayOf("not a link", null),
            arrayOf(null, null)
        )
    }
}
