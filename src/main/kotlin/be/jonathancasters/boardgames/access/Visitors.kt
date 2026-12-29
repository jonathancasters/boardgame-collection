package be.jonathancasters.boardgames.access

import java.net.Inet6Address
import java.net.InetAddress

private val ipLiteral = Regex("[0-9a-fA-F:.]{2,45}")

/**
 * Names the visitor behind a request, to count login attempts.
 * Someone with IPv6 usually owns a whole /64 network, so its addresses count as one visitor.
 */
fun visitorKey(connectionAddress: String, cloudflareAddress: String?, behindTunnel: Boolean): String {
    val address = cloudflareAddress?.takeIf { behindTunnel && ipLiteral.matches(it) } ?: connectionAddress
    if (':' !in address) return address
    val parsed = runCatching { InetAddress.getByName(address) }.getOrNull()
    return if (parsed is Inet6Address) {
        parsed.address.take(8).joinToString("") { "%02x".format(it) } + "/64"
    } else {
        address
    }
}
