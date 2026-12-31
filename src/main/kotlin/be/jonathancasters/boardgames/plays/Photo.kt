package be.jonathancasters.boardgames.plays

import arrow.core.Either
import net.coobird.thumbnailator.Thumbnails
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.IOException
import javax.imageio.ImageIO

private const val LONGEST_SIDE = 1600.0
/** Of four bytes each, while the photo is made smaller. */
private const val MOST_PIXELS = 64_000_000L

/** A JPEG that is small enough for a phone. It is drawn again, which leaves out where and when it was taken. */
class Photo private constructor(val jpeg: ByteArray) {
    companion object {
        fun stored(jpeg: ByteArray) = Photo(jpeg)

        fun of(file: ByteArray): Either<PlayProblem, Photo> =
            Either.catchOrThrow<IOException, Photo> { Photo(drawAgain(file)) }.mapLeft { PlayProblem.PHOTO_UNREADABLE }

        /** One at a time, because a large photo takes a lot of memory. */
        @Synchronized
        private fun drawAgain(file: ByteArray): ByteArray {
            val (width, height) = sizeOf(file)
            if (width.toLong() * height > MOST_PIXELS) throw IOException("The photo has too many pixels")
            return ByteArrayOutputStream().also {
                Thumbnails.of(file.inputStream())
                    .scale(minOf(1.0, LONGEST_SIDE / maxOf(width, height)))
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
                val reader = ImageIO.getImageReaders(input).asSequence().firstOrNull() ?: throw IOException("Not a photo")
                reader.input = input
                (reader.getWidth(0) to reader.getHeight(0)).also { reader.dispose() }
            }
    }
}
