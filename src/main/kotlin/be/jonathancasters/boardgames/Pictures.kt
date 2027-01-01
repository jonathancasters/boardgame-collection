package be.jonathancasters.boardgames

import net.coobird.thumbnailator.Thumbnails
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO

/** Draws pictures again as a JPEG that is small enough for a phone, which leaves out where and when a photo was taken. */
object Pictures {
    /** One at a time, because every pixel takes four to eight bytes while it is made smaller. Throws an IOException when it is not a picture. */
    @Synchronized
    fun drawAgain(file: ByteArray, longestSide: Int, mostPixels: Long): ByteArray {
        val (width, height) = sizeOf(file)
        if (width.toLong() * height > mostPixels) throw IOException("The picture has too many pixels")
        return ByteArrayOutputStream().also {
            Thumbnails.of(file.inputStream())
                .scale(minOf(1.0, longestSide.toDouble() / maxOf(width, height)))
                .addFilter(::onWhite)
                .outputFormat("jpg").outputQuality(0.82)
                .toOutputStream(it)
        }.toByteArray()
    }

    /** A JPEG has no transparent parts, and those would turn black. */
    private fun onWhite(image: BufferedImage) = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_RGB).apply {
        createGraphics().run { drawImage(image, 0, 0, Color.WHITE, null); dispose() }
    }

    /** Reads only the start of the file, so a huge picture is refused before it fills the memory. */
    private fun sizeOf(file: ByteArray): Pair<Int, Int> =
        ImageIO.createImageInputStream(file.inputStream()).use { input ->
            val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: throw IOException("Not a picture")
            reader.input = input
            (reader.getWidth(0) to reader.getHeight(0)).also { reader.dispose() }
        }
}
