package vn.edu.uit.nearby.core.network

/** Request tag: send this token instead of the session token, and never refresh the session for it. */
class AppealToken(val value: String)
