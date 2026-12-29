package be.jonathancasters.boardgames.qrcodes

import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.google.zxing.qrcode.encoder.Encoder

private const val QUIET_ZONE = 4

/** A QR code as the inside of an SVG: one square of 1 by 1 for each dark module. */
data class QrCode(val size: Int, val path: String) {
    val viewBox get() = "0 0 $size $size"

    companion object {
        fun of(address: String): QrCode {
            val modules = Encoder.encode(address, ErrorCorrectionLevel.M).matrix
            val path = buildString {
                for (y in 0 until modules.height) for (x in 0 until modules.width) {
                    if (modules[x, y].toInt() == 1) append("M${x + QUIET_ZONE} ${y + QUIET_ZONE}h1v1h-1z")
                }
            }
            return QrCode(modules.width + 2 * QUIET_ZONE, path)
        }
    }
}
