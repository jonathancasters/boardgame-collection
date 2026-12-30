package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.games.Game
import be.jonathancasters.boardgames.games.Games
import be.jonathancasters.boardgames.games.bggAddress
import be.jonathancasters.boardgames.web.goTo
import be.jonathancasters.boardgames.web.notFound
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Controller
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.util.UriComponentsBuilder
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

private val home = ZoneId.of("Europe/Brussels")

@Controller
@RequestMapping("/wishes")
class WishesController(private val wishes: Wishes, private val campaigns: Campaigns, private val games: Games, private val clock: Clock) {
    data class Shop(val name: String, val address: String)

    /** "daysLeft" is only there while the campaign runs. */
    data class CampaignView(val link: String, val maker: String?, val picture: String?, val ends: LocalDate?, val daysLeft: Long?, val isKnown: Boolean)

    data class WishView(
        val id: Long,
        val name: String,
        val base: Game?,
        val expected: String?,
        val note: String?,
        val isOnBgg: Boolean,
        val bgg: String,
        val comparison: String,
        val shops: List<Shop>,
        val campaign: CampaignView?,
    )

    @GetMapping
    fun list(model: Model): String {
        val known = campaigns.known()
        val baseGames = games.all().associateBy { it.id }
        val lists = wishes.all().groupBy({ it.details.stage }) { view(it.id, it.details, baseGames[it.details.baseGameId], known) }
        model.addAttribute("wanted", lists[Stage.WANTED].orEmpty().sortedBy { it.campaign?.daysLeft ?: Long.MAX_VALUE })
        model.addAttribute("onTheirWay", lists[Stage.ON_ITS_WAY].orEmpty())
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

    @PostMapping("/{id}/delete")
    fun delete(@PathVariable id: Long): Any {
        wishes.remove(existing(id).id)
        return goTo("/wishes")
    }

    private fun save(typed: WishForm, wish: Wish?, model: Model, response: HttpServletResponse): Any {
        val form = typed.copy(base = typed.base?.takeIf { id -> baseGames().any { it.id == id } })
        val campaign = CampaignAddress.from(form.gamefound)?.let(campaigns::lookUp)
        return form.toDetails(campaign?.name).fold(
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
        model.addAttribute("baseGames", baseGames())
        return "wish-form"
    }

    private fun formOf(details: WishDetails) = WishForm(
        name = details.name,
        gamefound = details.campaign?.link.orEmpty(),
        bgg = details.bggId?.toString().orEmpty(),
        base = details.baseGameId,
        stage = details.stage,
        expected = details.expected.orEmpty(),
        shops = details.shops.joinToString("\n"),
        note = details.note.orEmpty(),
    )

    private fun view(id: Long, wish: WishDetails, base: Game?, known: Map<CampaignAddress, Campaign>) = WishView(
        id = id,
        name = wish.name,
        base = base,
        expected = wish.expected,
        note = wish.note,
        isOnBgg = wish.bggId != null,
        bgg = wish.bggId?.let { bggAddress(it, base != null) } ?: searchAddress("https://boardgamegeek.com/geeksearch.php?action=search&objecttype=boardgame", "q", wish.name),
        comparison = searchAddress("https://bordspelprijzen.nl/item/search", "search", wish.name),
        shops = wish.shops.map { Shop(shopName(it), it) },
        campaign = wish.campaign?.let { view(it, known[it]) },
    )

    private fun view(address: CampaignAddress, campaign: Campaign?): CampaignView {
        val ends = campaign?.endsAt?.atZone(home)?.toLocalDate()
        val isRunning = campaign?.endsAt?.isAfter(clock.instant()) == true
        return CampaignView(
            link = address.link,
            maker = campaign?.maker,
            picture = campaign?.picture,
            ends = ends,
            daysLeft = if (isRunning) ChronoUnit.DAYS.between(LocalDate.now(clock.withZone(home)), ends) else null,
            isKnown = campaign != null,
        )
    }

    private fun searchAddress(page: String, field: String, name: String): String =
        UriComponentsBuilder.fromUriString(page).queryParam(field, "{name}").encode().buildAndExpand(name).toUriString()

    private fun baseGames(): List<Game> = games.all().filter { it.isInCollection && !it.isExpansion }.sortedBy { it.name.lowercase() }

    private fun existing(id: Long): Wish = wishes.find(id) ?: notFound()
}
