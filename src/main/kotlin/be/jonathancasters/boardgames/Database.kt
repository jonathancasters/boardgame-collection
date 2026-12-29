package be.jonathancasters.boardgames

import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneOffset

/** The Postgres driver does not accept an Instant. */
fun Instant.toDb(): OffsetDateTime = atOffset(ZoneOffset.UTC)
