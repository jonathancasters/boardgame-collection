package be.jonathancasters.boardgames.wishes

import arrow.core.EitherNel
import arrow.core.raise.Raise
import arrow.core.raise.either
import arrow.core.raise.ensure
import arrow.core.raise.zipOrAccumulate
import be.jonathancasters.boardgames.cleanLine
import be.jonathancasters.boardgames.cleanText
import be.jonathancasters.boardgames.games.BggPage
import be.jonathancasters.boardgames.games.bggIdFrom
import be.jonathancasters.boardgames.games.readable
import be.jonathancasters.boardgames.optional
import java.math.BigDecimal
import java.math.RoundingMode
import java.net.URI
import java.time.LocalDate

/** From doubt to delivery. */
enum class Stage { TO_LOOK_INTO, TO_BUY, ON_ITS_WAY }

/** A game or expansion that is not here yet. It becomes a [be.jonathancasters.boardgames.games.Game] when it arrives. */
data class Wish(val id: Long, val details: WishDetails, /** When a friend came up with it. */ val tipId: Long? = null, /** Wanted most of all. */ val isFavourite: Boolean = false, val facts: Facts = Facts()) {
    /** What BoardGameGeek says about it. */
    data class Facts(val players: IntRange? = null, val complexity: BigDecimal? = null, val mechanics: List<String> = emptyList())
}

data class WishDetails(
    val name: String,
    val bggId: Int? = null,
    val baseGameId: Long? = null,
    val stage: Stage = Stage.TO_BUY,
    val expected: String? = null,
    val note: String? = null,
    val shops: List<String> = emptyList(),
    val campaign: CampaignAddress? = null,
    /** Only needed when the site of the campaign does not tell. */
    val campaignEnds: LocalDate? = null,
    /** About, in whole euros. */
    val price: Int? = null,
)

enum class CampaignSite(val title: String, val address: String) {
    GAMEFOUND("Gamefound", "gamefound.com"),
    KICKSTARTER("Kickstarter", "www.kickstarter.com"),
}

/** Always in the same form, like "https://gamefound.com/projects/awaken-realms/dragon-eclipse". */
@JvmInline
value class CampaignAddress(val link: String) {
    val site get() = CampaignSite.entries.first { link.startsWith("https://${it.address}/") }
    val name get() = link.substringAfterLast('/')
    /** "dragon-eclipse" is shown as "Dragon eclipse" until the site tells more. */
    val readableName get() = readable(name)

    companion object {
        private val address = Regex("^(?:https?://)?(?:www\\.)?(gamefound|kickstarter)\\.com/(?:[a-z]{2}/)?projects/([\\w-]{1,100}/[\\w-]{1,150})(?:[/?#].*)?$", RegexOption.IGNORE_CASE)

        fun from(typed: String): CampaignAddress? = address.find(typed.trim())?.destructured?.let { (site, path) ->
            CampaignAddress("https://${CampaignSite.valueOf(site.uppercase()).address}/projects/$path")
        }
    }
}

/** The form as it was typed, so nothing is lost when something needs a correction. */
data class WishForm(
    val name: String = "",
    val campaign: String = "",
    val campaignEnds: String = "",
    val bgg: String = "",
    val base: Long? = null,
    val stage: Stage = Stage.TO_BUY,
    val expected: String = "",
    val shops: String = "",
    val note: String = "",
    val price: String = "",
    /** Only from the popup, that asks for what one kind of wish needs. */
    val kind: String = "",
) {
    fun onlyWhatWasAsked() = when (kind) {
        "shop" -> copy(campaign = "")
        "campaign" -> copy(name = "")
        "note" -> copy(campaign = "", stage = Stage.TO_LOOK_INTO)
        else -> this
    }
}

enum class WishProblem(val field: String) {
    NAME_MISSING("name"),
    NAME_TOO_LONG("name"),
    CAMPAIGN_INVALID("campaign"),
    CAMPAIGN_ENDS_INVALID("campaignEnds"),
    BGG_INVALID("bgg"),
    EXPECTED_TOO_LONG("expected"),
    SHOP_INVALID("shops"),
    NOTE_TOO_LONG("note"),
    PRICE_INVALID("price"),
}

/** Instead of a name, people can paste the address on BoardGameGeek. Without a name, a wish takes that of its campaign. */
fun WishForm.toDetails(campaignName: String?): EitherNel<WishProblem, WishDetails> = either {
    val page = BggPage.from(name)
    zipOrAccumulate(
        { nameFrom((page?.name ?: name.cleanLine()).ifEmpty { campaignName.orEmpty() }) },
        { optional(campaign, WishProblem.CAMPAIGN_INVALID, CampaignAddress::from) },
        { optional(campaignEnds, WishProblem.CAMPAIGN_ENDS_INVALID) { runCatching { LocalDate.parse(it) }.getOrNull()?.takeIf { day -> day.year in 2000..2100 } } },
        { optional(bgg.ifBlank { page?.bggId?.toString().orEmpty() }, WishProblem.BGG_INVALID, ::bggIdFrom) },
        { optional(expected.cleanLine(), WishProblem.EXPECTED_TOO_LONG) { text -> text.takeIf { it.length <= 50 } } },
        { shops.lines().filter { it.isNotBlank() }.mapNotNull { optional(it, WishProblem.SHOP_INVALID, ::webAddressFrom) } },
        { optional(note.cleanText(), WishProblem.NOTE_TOO_LONG) { text -> text.takeIf { it.length <= 1000 } } },
        { optional(price, WishProblem.PRICE_INVALID, ::eurosFrom) },
    ) { name, campaign, campaignEnds, bggId, expected, shops, note, price ->
        WishDetails(name, bggId, base, stage, expected, note, shops, campaign, campaignEnds.takeIf { campaign != null }, price)
    }
}

private fun Raise<WishProblem>.nameFrom(name: String): String {
    ensure(name.isNotEmpty()) { WishProblem.NAME_MISSING }
    ensure(name.length <= 150) { WishProblem.NAME_TOO_LONG }
    return name
}

private val thousands = Regex("[.,](?=\\d{3}(?!\\d))")
private val amount = Regex("\\d{1,6}(\\.\\d{1,2})?")

/** "€ 44,95" is 45, and "1.234,50" is 1235. */
private fun eurosFrom(typed: String): Int? =
    typed.replace("€", "").trim().replace(thousands, "").replace(',', '.').takeIf(amount::matches)
        ?.toBigDecimal()?.setScale(0, RoundingMode.HALF_UP)?.toInt()?.takeIf { it in 1..5000 }

private fun webAddressFrom(typed: String): String? {
    val text = typed.trim().replace(" ", "%20").replace("|", "%7C")
    val address = if ("://" in text) text else "https://$text"
    val uri = runCatching { URI(address) }.getOrNull() ?: return null
    return address.takeIf { uri.scheme.lowercase() in setOf("http", "https") && '.' in uri.host.orEmpty() && uri.userInfo == null && address.length <= 1000 }
}

/** "https://www.example.com/azul" is shown as "example.com". */
fun shopName(address: String): String = URI(address).host.lowercase().removePrefix("www.")
