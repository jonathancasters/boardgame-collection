package be.jonathancasters.boardgames.access

private const val MAX_LENGTH = 500

/** Only allows an address inside this app, so nobody can use the login to send people to another website. */
fun safeReturnAddress(to: String?): String =
    to?.takeIf { address ->
        address.length <= MAX_LENGTH &&
            address.startsWith("/") &&
            !address.startsWith("//") &&
            address.none { it == '\\' || it.isISOControl() || it.isWhitespace() }
    } ?: "/"
