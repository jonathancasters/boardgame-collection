package be.jonathancasters.boardgames.ratings

import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.games.ComplexityLevel
import be.jonathancasters.boardgames.people.Person
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class RatingsTest : AppTest() {
    @Autowired
    lateinit var ratings: Ratings

    private val anna by lazy { friend("Anna") }
    private val phone by lazy { browserOf(anna) }

    private fun Browser.rate(game: Long, score: Any, comment: String = "") =
        post("/games/$game/rating", "score" to "$score", "comment" to comment)

    private fun opinionOf(person: Person, game: Long): Opinion? = ratings.perGame()[game]?.of(person)

    @Test
    @Covers("ratings / Quick rating")
    fun `a friend rates a game under their own name`() {
        val azul = game()
        assertContains(phone.get(phone.rate(azul, 8).redirectedUrl!!).contentAsString, "Saved, thank you!")
        assertEquals(Opinion(8, null), opinionOf(anna, azul))
    }

    @Test
    @Covers("ratings / Invalid score")
    fun `only whole numbers from 1 to 10 are accepted`() {
        val azul = game()
        listOf("0", "11", "7.5", "good").forEach { assertEquals(422, phone.rate(azul, it).status, it) }
        assertNull(opinionOf(anna, azul))
        listOf(1, 10).forEach { phone.rate(azul, it); assertEquals(it, opinionOf(anna, azul)?.score) }
    }

    @Test
    @Covers("ratings / Comment only")
    fun `a comment needs a score, and is not lost`() {
        val azul = game()
        val response = phone.rate(azul, "", "Lovely tiles")
        assertEquals(422, response.status)
        assertContains(response.contentAsString, "Choose a score first")
        assertContains(response.contentAsString, ">Lovely tiles</textarea>")
        assertNull(opinionOf(anna, azul))
    }

    @Test
    fun `a comment has at most 1000 characters`() {
        val azul = game()
        assertEquals(422, phone.rate(azul, 8, "a".repeat(1001)).status)
        phone.rate(azul, 8, "a".repeat(999) + "\r\n" + " ")
        assertEquals(999, opinionOf(anna, azul)?.comment?.length)
    }

    @Test
    @Covers("ratings / Change of mind")
    fun `the form starts with the current rating, and a new one replaces it`() {
        val azul = game()
        phone.rate(azul, 6, "Not for me")
        val page = phone.get("/games/$azul").contentAsString
        assertContains(page, Regex("value=\"6\"[^>]*checked|checked[^>]*value=\"6\""))
        assertContains(page, ">Not for me</textarea>")

        phone.rate(azul, 8, "Not for me")
        assertEquals(listOf(Opinion(8, "Not for me")), ratings.perGame()[azul]?.all?.map { it.opinion })
    }

    @Test
    @Covers("ratings / Not rated yet", "ratings / Rated before", "ratings / Mistake while changing")
    fun `the form is only open when there is something to fill in`() {
        val azul = game()
        fun formIsIn(page: String) = page.substringAfter("id=\"rating\"").substringBefore("class=\"rating\"").let { before ->
            if ("<details" in before) before.substringAfter("<details").substringBefore(">").trim() else "the page"
        }
        fun shown() = formIsIn(phone.get("/games/$azul").contentAsString)

        ownerBrowser().rate(azul, 9)
        assertEquals("the page", shown())
        phone.rate(azul, 6)
        assertEquals("", shown())
        val mistake = phone.rate(azul, "", "Changed my mind").contentAsString
        assertEquals("open=\"open\"", formIsIn(mistake))
        assertContains(mistake, ">Changed my mind</textarea>")
        assertEquals("", formIsIn(phone.rate(expansion(azul, "Crystal Mosaic"), "").contentAsString))
        phone.post("/games/$azul/rating/remove")
        assertEquals("the page", shown())
    }

    @Test
    @Covers("ratings / Someone else's rating")
    fun `people only change or remove their own rating`() {
        val azul = game()
        val bram = friend("Bram")
        phone.rate(azul, 6)
        browserOf(bram).post("/games/$azul/rating", "score" to "1", "person" to "${anna.id}", "personId" to "${anna.id}")
        browserOf(bram).post("/games/$azul/rating/remove", "person" to "${anna.id}")
        assertEquals(6, opinionOf(anna, azul)?.score)
        assertNull(opinionOf(bram, azul))
        assertEquals(404, ownerBrowser().post("/people/${anna.id}/ratings/remove").status)

        phone.post("/games/$azul/rating/remove")
        assertNull(opinionOf(anna, azul))
    }

    @Test
    @Covers("ratings / See the scale at a glance", "ratings / Read the meaning")
    fun `each pair of scores has a face, and each score a meaning`() {
        val form = phone.get("/games/${game()}").contentAsString.substringAfter("class=\"rating\"").substringBefore("</form>")
        val scale = Regex("#face-\\d\"/></svg><span>(\\w+)<|<b>(\\d+)</b>").findAll(form).map { it.groupValues[1] + it.groupValues[2] }.toList()
        assertEquals(listOf("Bad", "1", "2", "Weak", "3", "4", "Okay", "5", "6", "Good", "7", "8", "Top", "9", "10"), scale)
        assertContains(form, "<b>8</b></span><span class=\"meaning\">Very good. I’d suggest it myself.</span>")
    }

    @Test
    @Covers("ratings / Average", "ratings / No friends yet")
    fun `the owner's rating stays out of the friends' average`() {
        val azul = game()
        ownerBrowser().rate(azul, 9)
        val before = scores(phone.get("/games/$azul").contentAsString)
        assertEquals(listOf("Jonathan" to "9"), before)

        phone.rate(azul, 6)
        browserOf(friend("Bram")).rate(azul, 7)
        assertEquals(listOf("Jonathan" to "9", "2 friends" to "6.5"), scores(phone.get("/games/$azul").contentAsString))
        assertContains(phone.get("/").contentAsString, "Friends 6.5")
    }

    @Test
    @Covers("ratings / Read opinions")
    fun `everyone reads each rating with its name and comment`() {
        val azul = game()
        phone.rate(azul, 6, "Too dry")
        browserOf(friend("Bram")).rate(azul, 7, "Pretty")
        ownerBrowser().rate(azul, 9, "A classic")
        val page = browserOf(friend("Cato")).get("/games/$azul").contentAsString.replace(Regex("<[^>]+>"), " ").replace(Regex("\\s+"), " ")
        listOf("Anna Too dry 6", "Bram Pretty 7", "A classic Jonathan").forEach { assertContains(page, it) }
    }

    @Test
    @Covers("ratings / More complex than expected", "ratings / Other friends", "ratings / Skip the question")
    fun `says how complex a game felt, for the owner's eyes only`() {
        val azul = game()
        phone.rate(azul, 7)
        val bram = browserOf(friend("Bram"))
        fun opinions() = bram.get("/games/$azul").contentAsString.substringAfter("class=\"opinions\"").substringBefore("</section>")
        val before = opinions()
        phone.post("/games/$azul/rating", "score" to "7", "felt" to "CHALLENGING")
        assertEquals(Opinion(7, null, ComplexityLevel.CHALLENGING), opinionOf(anna, azul))
        val chosen = Regex("<input(?=[^>]*checked)[^>]*value=\"CHALLENGING\"")
        assertContains(phone.get("/games/$azul").contentAsString, chosen)
        assertEquals(before, opinions())
        assertFalse(chosen.containsMatchIn(bram.get("/games/$azul").contentAsString))

        phone.rate(azul, 7)
        assertEquals(Opinion(7, null, null), opinionOf(anna, azul))
    }

    @Test
    @Covers("ratings / Compare")
    fun `an expansion has its own rating next to that of the base game`() {
        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        val owner = ownerBrowser()
        owner.rate(everdell, 7)
        assertEquals("/games/$everdell?saved=$pearlbrook#expansion-$pearlbrook", owner.rate(pearlbrook, 9).redirectedUrl)
        phone.rate(everdell, 5)
        phone.rate(pearlbrook, 8)
        assertEquals(
            listOf("Jonathan" to "7", "1 friend" to "5.0", "Jonathan" to "9", "1 friend" to "8.0"),
            scores(phone.get("/games/$everdell").contentAsString),
        )
        val formOfExpansion = phone.rate(pearlbrook, "").contentAsString.substringAfter("<details open")
        assertContains(formOfExpansion, "Choose a score first")
    }

    @Test
    @Covers("ratings / Friend leaves")
    fun `ratings of a friend who left count until the owner deletes them`() {
        val azul = game()
        phone.rate(azul, 6)
        val owner = ownerBrowser()
        owner.post("/people/${anna.id}/invite/remove")
        assertEquals(listOf("1 friend" to "6.0"), scores(owner.get("/games/$azul").contentAsString))
        assertContains(owner.get("/people/${anna.id}").contentAsString, "Anna’s rating still counts")

        owner.post("/people/${anna.id}/ratings/remove")
        assertNull(opinionOf(anna, azul))
    }

    @Test
    @Covers("ratings / Unrated games")
    fun `sorts by rating with unrated games last`() {
        val (azul, root) = game("Azul") to game("Root")
        game("Codenames")
        phone.rate(azul, 6)
        phone.rate(root, 9)
        val pandemic = game("Pandemic")
        ownerBrowser().run { rate(azul, 5); rate(pandemic, 10) }
        fun shelf(sort: String) = Regex("<strong>([^<]+)<").findAll(phone.get("/?sort=$sort").contentAsString).map { it.groupValues[1] }.toList()
        assertEquals(listOf("Root", "Azul", "Codenames", "Pandemic"), shelf("FRIENDS"))
        assertEquals(listOf("Pandemic", "Azul", "Codenames", "Root"), shelf("OWNER"))
    }

    @Test
    fun `a rated game cannot be deleted, and friends cannot rate a sold one`() {
        val azul = game()
        phone.rate(azul, 6)
        val owner = ownerBrowser()
        assertEquals(409, owner.post("/games/$azul/delete").status)
        owner.post("/games/$azul/status", "status" to "SOLD")
        assertEquals(404, phone.rate(azul, 7).status)

        val everdell = game("Everdell")
        val pearlbrook = expansion(everdell, "Pearlbrook")
        owner.post("/games/$everdell/status", "status" to "SOLD")
        assertEquals(404, phone.rate(pearlbrook, 7).status)
    }

    private fun scores(page: String): List<Pair<String, String>> =
        Regex("<dt>(?:<img[^>]*>)?\\s*([^<]+)</dt><dd>([\\d.]+)</dd></div>").findAll(page.substringAfter("id=\"rating\"")).map { it.groupValues[1] to it.groupValues[2] }.toList()
}
