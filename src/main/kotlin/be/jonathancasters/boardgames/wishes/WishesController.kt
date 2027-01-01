package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.bggAddress
import be.jonathancasters.boardgames.games.isSame
import be.jonathancasters.boardgames.tips.Tip
import be.jonathancasters.boardgames.tips.Tips
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.util.UriComponentsBuilder

private val home = ZoneId.of("Europe/Brussels")

@Controller
@RequestMapping("/wishes")
class WishesController(private val wishes: Wishes, private val campaigns: Campaigns, private val games: Games, private val tips: Tips, private val clock: Clock) {
    data class Shop(val name: String, val address: String)

    /** The last two are only there while the campaign runs. */
    data class CampaignView(
        val link: String,
        val site: CampaignSite,
        val maker: String?,
        val picture: String?,
        val isKnown: Boolean,
        val ends: LocalDate?,
        val runsUntil: Instant?,
        val daysLeft: Long?,
    )

    data class WishView(
        val id: Long,
        val stage: Stage,
        val name: String,
        val base: Game?,
        val expected: String?,
        val note: String?,
        val isOnBgg: Boolean,
        val bgg: String,
        val comparison: String,
        val shops: List<Shop>,
        val campaign: CampaignView?,
        val tip: Tip?,
    )

    data class TipView(val tip: Tip, val bgg: String, /** Where the game is already. */ val known: String?)

    @GetMapping
    fun list(model: Model): String {
        val known = campaigns.known()
        val baseGames = games.all().associateBy { it.id }
        val allTips = tips.all().associateBy { it.id }
        val allWishes = wishes.all()
        val lists = allWishes.map { view(it, baseGames[it.details.baseGameId], known, allTips[it.tipId]) }
            .sortedBy { it.campaign?.runsUntil ?: Instant.MAX }.groupBy { it.stage }
        model.addAttribute("lists", listOf(Stage.ON_ITS_WAY, Stage.TO_BUY, Stage.TO_LOOK_INTO).filter { it in lists }.associateWith(lists::getValue))
        model.addAttribute("tips", allTips.values.filterNot { it.isHandled }.map { tip ->
            val known = when {
                baseGames.values.any { it.isInCollection && isSame(tip.details.name, tip.details.bggId, it.name, it.details.bggId) } -> "shelf"
                allWishes.any { isSame(tip.details.name, tip.details.bggId, it.details.name, it.details.bggId) } -> "list"
                else -> null
            }
            TipView(tip, tip.details.bggId?.let { bggAddress(it, isExpansion = false) } ?: bggSearchFor(tip.details.name), known)
        })
        return "wishes"
    }

    @GetMapping("/new")
    fun new(model: Model): String = showForm(WishForm(), null, emptyList(), model)

    @PostMapping
    fun add(form: WishForm, model: Model, response: HttpServletResponse): Any = save(form, null, model, response)

    @GetMapping("/{id}")
    fun edit(@PathVariable id: Long, model: Model): String = existing(id).let { showForm(formOf(it.details), it, emptyList(), model) }

    @PostMapping("/{id}")
    fun change(@PathVariable id: Long, form: WishForm, model: Model, response: HttpServletResponse): Any =
        save(form, existing(id), model, response)

    @PostMapping("/{id}/stage")
    fun move(@PathVariable id: Long, @RequestParam stage: Stage): Any {
        wishes.move(existing(id).id, stage)
        return goTo("/wishes#wish-$id")
    }

    @PostMapping("/{id}/delete")
    fun delete(@PathVariable id: Long): Any {
        wishes.remove(existing(id).id)
        return goTo("/wishes")
    }

    private fun save(typed: WishForm, wish: Wish?, model: Model, response: HttpServletResponse): Any {
        val form = typed.onlyWhatWasAsked().copy(base = typed.base?.takeIf { id -> baseGamesFor(wish).any { it.id == id } })
        val campaign = CampaignAddress.from(form.campaign)
        return form.toDetails(campaign?.let { campaigns.lookUp(it)?.name ?: it.readableName }).fold(
            { problems ->
                response.status = HttpStatus.UNPROCESSABLE_CONTENT.value()
                showForm(form, wish, problems, model)
            },
            { details ->
                if (wish == null) wishes.add(details) else wishes.change(wish.id, details)
                goTo("/wishes")
            },
        )
    }

    private fun showForm(form: WishForm, wish: Wish?, problems: List<WishProblem>, model: Model): String {
        model.addAttribute("form", form)
        model.addAttribute("wish", wish)
        model.addAttribute("problems", problems.associateBy { it.field })
        model.addAttribute("baseGames", baseGamesFor(wish))
        return "wish-form"
    }

    private fun formOf(details: WishDetails) = WishForm(
        name = details.name,
        campaign = details.campaign?.link.orEmpty(),
        campaignEnds = details.campaignEnds?.toString().orEmpty(),
        bgg = details.bggId?.toString().orEmpty(),
        base = details.baseGameId,
        stage = details.stage,
        expected = details.expected.orEmpty(),
        shops = details.shops.joinToString("\n"),
        note = details.note.orEmpty(),
    )

    private fun view(wish: Wish, base: Game?, known: Map<CampaignAddress, Campaign>, tip: Tip?) = with(wish.details) {
        WishView(
            id = wish.id,
            stage = stage,
            name = name,
            base = base,
            expected = expected,
            note = note,
            isOnBgg = bggId != null,
            bgg = bggId?.let { bggAddress(it, base != null) } ?: bggSearchFor(name),
            comparison = searchAddress("https://bordspelprijzen.nl/item/search", "search", name),
            shops = shops.map { Shop(shopName(it), it) },
            campaign = campaign?.let { view(it, known[it], campaignEnds) },
            tip = tip,
        )
    }

    private fun view(address: CampaignAddress, campaign: Campaign?, typedEnd: LocalDate?): CampaignView {
        val endsAt = campaign?.endsAt ?: typedEnd?.plusDays(1)?.atStartOfDay(home)?.toInstant()
        val ends = if (campaign?.endsAt == null) typedEnd else campaign.endsAt.atZone(home).toLocalDate()
        val runsUntil = endsAt?.takeIf { it.isAfter(clock.instant()) }
        return CampaignView(
            link = address.link,
            site = address.site,
            maker = campaign?.maker,
            picture = campaign?.picture,
            isKnown = campaign != null,
            ends = ends,
            runsUntil = runsUntil,
            daysLeft = runsUntil?.let { ChronoUnit.DAYS.between(LocalDate.now(clock.withZone(home)), ends) },
        )
    }

    private fun bggSearchFor(name: String) = searchAddress("https://boardgamegeek.com/geeksearch.php?action=search&objecttype=boardgame", "q", name)

    private fun searchAddress(page: String, field: String, name: String): String =
        UriComponentsBuilder.fromUriString(page).queryParam(field, "{name}").encode().buildAndExpand(name).toUriString()

    /** A game that was sold in the meantime stays the base of its wish. */
    private fun baseGamesFor(wish: Wish?): List<Game> =
        games.all().filter { (it.isInCollection && !it.isExpansion) || it.id == wish?.details?.baseGameId }.sortedBy { it.name.lowercase() }

    private fun existing(id: Long): Wish = wishes.find(id) ?: notFound()
}
