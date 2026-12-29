package be.jonathancasters.boardgames.qrcodes

import be.jonathancasters.boardgames.AppSettings
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder
import java.net.InetAddress
import java.net.URI

private const val QUIET_ZONE = 4

/** A QR code as the inside of an SVG: one square of 1 by 1 for each dark module. */
data class QrCode(val size: Int, val path: String) {
    val viewBox get() = "0 0 $size $size"

    companion object {
        fun of(address: String): QrCode {
            val modules = Encoder.encode(address, ErrorCorrectionLevel.M, mapOf(EncodeHintType.CHARACTER_SET to "UTF-8")).matrix
            val path = buildString {
                for (y in 0 until modules.height) for (x in 0 until modules.width) {
                    if (modules[x, y].toInt() == 1) append("M${x + QUIET_ZONE} ${y + QUIET_ZONE}h1v1h-1z")
                }
            }
            return QrCode(modules.width + 2 * QUIET_ZONE, path)
        }
    }
}

private val ipAddress = Regex("[0-9.]+|\\[.*]")

/** Printed codes must keep working, so they need an address that everyone can reach. */
fun AppSettings.hasLastingAddress(): Boolean {
    val host = URI(publicUrl).host ?: return false
    if (!usesHttps || '.' !in host || host.endsWith(".local")) return false
    if (!ipAddress.matches(host)) return true
    val address = InetAddress.getByName(host)
    return !address.isSiteLocalAddress && !address.isLoopbackAddress && !address.isLinkLocalAddress && !address.isAnyLocalAddress
}
