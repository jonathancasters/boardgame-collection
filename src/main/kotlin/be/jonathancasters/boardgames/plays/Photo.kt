package be.jonathancasters.boardgames.plays

import arrow.core.Either
import be.jonathancasters.boardgames.Pictures
import java.io.IOException

private const val LONGEST_SIDE = 1600
private const val MOST_PIXELS = 64_000_000L

class Photo private constructor(val jpeg: ByteArray) {
    companion object {
        fun stored(jpeg: ByteArray) = Photo(jpeg)

        fun of(file: ByteArray): Either<PlayProblem, Photo> =
            Either.catchOrThrow<IOException, Photo> { Photo(Pictures.drawAgain(file, LONGEST_SIDE, MOST_PIXELS)) }.mapLeft { PlayProblem.PHOTO_UNREADABLE }
    }
}
