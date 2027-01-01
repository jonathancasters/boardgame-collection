package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.games.bggAddress
import org.springframework.web.util.UriComponentsBuilder

data class Shop(val name: String, val address: String)

fun shopsOf(details: WishDetails): List<Shop> = details.shops.map { Shop(shopName(it), it) }

fun bggLink(details: WishDetails): String = details.bggId?.let { bggAddress(it, details.baseGameId != null) } ?: bggSearchFor(details.name)

fun bggSearchFor(name: String): String = searchAddress("https://boardgamegeek.com/geeksearch.php?action=search&objecttype=boardgame", "q", name)

fun priceComparison(name: String): String = searchAddress("https://bordspelprijzen.nl/item/search", "search", name)

private fun searchAddress(page: String, field: String, name: String): String =
    UriComponentsBuilder.fromUriString(page).queryParam(field, "{name}").encode().buildAndExpand(name).toUriString()
