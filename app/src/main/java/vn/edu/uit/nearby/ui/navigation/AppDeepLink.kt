package vn.edu.uit.nearby.ui.navigation

import java.net.URI

/** Turns the server's app://screen/id address into a destination, or null when the app has no such screen. */
internal fun destinationFor(deepLink: String?): Any? {
    val uri = deepLink?.let { runCatching { URI(it) }.getOrNull() } ?: return null
    if (uri.scheme != "app") return null
    val id = uri.path.orEmpty().trim('/')
    return when (uri.host) {
        "home" -> HomeDestination
        "account" -> ProfileDestination
        "areas" -> ManageAreasDestination
        "conversations" -> ChatDestination(id).takeIf { isId(id) }
        "transactions" -> TransactionDetailDestination(id).takeIf { isId(id) }
        "listings" -> ListingDetailDestination(id).takeIf { isId(id) }
        "users" -> PublicProfileDestination(id).takeIf { isId(id) }
        "disputes" -> DisputeDetailDestination(id).takeIf { isId(id) }
        else -> null
    }
}

private fun isId(value: String) = ID.matches(value)

private val ID = Regex("[A-Za-z0-9-]{1,64}")
