package be.jonathancasters.boardgames.access

private const val MAX_LENGTH = 500

/** Prevents the login from sending people to another website. */
fun safeReturnAddress(to: String?): String =
    to?.takeIf { address ->
        address.length <= MAX_LENGTH &&
            address.startsWith("/") &&
            !address.startsWith("//") &&
            address.none { it == '\\' || it.isISOControl() || it.isWhitespace() }
    } ?: "/"
