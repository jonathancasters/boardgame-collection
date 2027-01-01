package be.jonathancasters.boardgames.translation

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.AppTest
import be.jonathancasters.boardgames.Browser
import be.jonathancasters.boardgames.Covers
import be.jonathancasters.boardgames.FakeDeepL
import be.jonathancasters.boardgames.games.GameDetails
import be.jonathancasters.boardgames.games.Status
import be.jonathancasters.boardgames.language.Language
import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TranslationTest : AppTest() {
    @Autowired
    lateinit var translations: Translations

    @Autowired
    lateinit var settings: AppSettings

    private val me by lazy { ownerBrowser() }
    private val anna by lazy { browserOf(friend("Anna")) }

    private companion object { var day = 1L }

    @BeforeEach
    fun reset() {
        FakeDeepL.reset()
        // Forgets a pause after a problem in the previous test
        clock.forward(Duration.ofDays(day))
        day += 60
    }

    private fun Browser.rate(game: Long, comment: String) = post("/games/$game/rating", "score" to "8", "comment" to comment)

    private fun Browser.read(game: Long, language: Language): String {
        post("/language", "language" to language.name)
        return get("/games/$game").contentAsString.substringAfter("<main").substringBefore("</main>")
    }

    @Test
    @Covers("translation / English friend", "translation / Dutch friend", "translation / Comment of a friend")
    fun `friends who read English see the description and the comments in English`() {
        val azul = game(GameDetails("Azul", description = "Leg tegels"))
        val expansion = expansion(azul, "Crystal Mosaic")
        me.rate(azul, "Vlot uit te leggen")
        anna.rate(azul, "Te droog")
        anna.rate(expansion, "Hoeft niet")
        translations.translateNew()

        val english = anna.read(azul, Language.ENGLISH)
        listOf("Leg tegels", "Vlot uit te leggen", "Te droog", "Hoeft niet").forEach { text ->
            assertContains(english, ">English: $text</")
            assertContains(english, "<p lang=\"nl\">$text</p>")
        }
        assertEquals(4, Regex("Translated from Dutch").findAll(english).count())
        assertFalse("/translations/" in english)

        val dutch = anna.read(azul, Language.DUTCH)
        assertContains(dutch, ">Te droog</q>")
        assertFalse("English: " in dutch || "class=\"original\"" in dutch)
    }

    @Test
    @Covers("translation / Written in English")
    fun `a text that is in English already stays as it is`() {
        val azul = game()
        FakeDeepL.known["Lovely"] = "EN" to "Delightful"
        FakeDeepL.known["Top"] = "NL" to "Top"
        me.rate(azul, "Lovely")
        anna.rate(azul, "Top")
        translations.translateNew()
        val page = anna.read(azul, Language.ENGLISH)
        assertContains(page, ">Lovely</p>")
        assertFalse("Delightful" in page || "class=\"original\"" in page)
        translations.translateNew()
        assertEquals(2, FakeDeepL.asked.size)
    }

    @Test
    @Covers("translation / Another comment", "translation / Comment is gone")
    fun `another text gets another translation, and DeepL gets every text once`() {
        val azul = game()
        anna.rate(azul, "Te droog")
        repeat(2) { translations.translateNew() }
        anna.rate(azul, "Toch leuk")
        assertContains(anna.read(azul, Language.ENGLISH), ">Toch leuk</q>")
        translations.translateNew()
        assertContains(anna.read(azul, Language.ENGLISH), ">English: Toch leuk</q>")
        assertEquals(listOf("Te droog", "Toch leuk"), FakeDeepL.texts)

        anna.post("/games/$azul/rating/remove")
        translations.translateNew()
        assertEquals(0, db.sql("select count(*) from translations").query(Int::class.java).single())
    }

    @Test
    @Covers("translation / Better words", "translation / Nothing left")
    fun `the owner improves a translation`() {
        val azul = game()
        anna.rate(azul, "Te droog")
        translations.translateNew()
        val link = Regex("href=\"(/translations/\\d+\\?[^\"]+)\"").find(me.read(azul, Language.ENGLISH))!!.groupValues[1]
        val page = me.get(link.replace("&amp;", "&")).contentAsString
        assertContains(page, ">Te droog</p>")
        assertContains(page, ">English: Te droog</textarea>")
        val address = link.substringBefore("?")

        assertEquals(303, me.post(address, "english" to "a".repeat(3000)).status)
        listOf(" ", "a".repeat(3001)).forEach { assertEquals(422, me.post(address, "english" to it, "to" to "/games/$azul").status) }
        assertEquals("/games/$azul", me.post(address, "english" to "A bit dry", "to" to "/games/$azul").redirectedUrl)
        translations.translateNew()
        assertContains(anna.read(azul, Language.ENGLISH), ">A bit dry</q>")
        assertEquals(1, FakeDeepL.asked.size)
        assertEquals(404, me.get("/translations/0").status)
    }

    @Test
    @Covers("translation / DeepL is away", "translation / Allowance is used up")
    fun `without DeepL everybody reads the original, and it is asked again later`() {
        val azul = game()
        me.rate(azul, "Te nat")
        anna.rate(azul, "Te droog")
        mapOf(503 to Duration.ofHours(1), 429 to Duration.ofMinutes(5), 456 to Duration.ofDays(1)).forEach { (trouble, pause) ->
            FakeDeepL.reset()
            FakeDeepL.troubles += trouble
            translations.translateNew()
            assertContains(anna.read(azul, Language.ENGLISH), ">Te droog</q>")
            clock.forward(pause - Duration.ofSeconds(1))
            translations.translateNew()
            assertEquals(1, FakeDeepL.asked.size, "$trouble")
            clock.forward(Duration.ofSeconds(1))
        }
        translations.translateNew()
        assertContains(anna.read(azul, Language.ENGLISH), ">English: Te droog</q>")
    }

    @Test
    fun `a text that never gets an answer does not hold up the others`() {
        val azul = game()
        me.rate(azul, "Aaa")
        anna.rate(azul, "Bbb")
        FakeDeepL.troubles += 504
        translations.translateNew()
        clock.forward(Duration.ofHours(1))
        translations.translateNew()
        assertEquals(listOf("Aaa", "Bbb", "Aaa"), FakeDeepL.texts)
    }

    @Test
    @Covers("translation / No key")
    fun `without a key, nothing is sent`() {
        val azul = game()
        anna.rate(azul, "Te droog")
        val off = DeepL(settings.copy(deepl = settings.deepl.copy(key = " ")))
        Translations(db, off, clock).translateNew()
        assertFalse(off.isOn)
        assertEquals(0, FakeDeepL.asked.size)
        assertContains(anna.read(azul, Language.ENGLISH), ">Te droog</q>")
    }

    @Test
    fun `what was sold stays here`() {
        val azul = game(GameDetails("Azul", description = "Leg tegels"))
        anna.rate(azul, "Te droog")
        games.setStatus(azul, Status.SOLD, withExpansions = true)
        translations.translateNew()
        assertEquals(0, FakeDeepL.asked.size)
    }

    @Test
    fun `a text that DeepL refuses does not stop the others, and gets another chance the next day`() {
        val azul = game()
        me.rate(azul, "Aaa")
        anna.rate(azul, "Bbb")
        // Once with and once without instructions
        FakeDeepL.troubles += listOf(400, 400)
        repeat(2) { translations.translateNew() }
        assertEquals(listOf("Aaa", "Aaa", "Bbb"), FakeDeepL.texts)
        clock.forward(Duration.ofHours(25))
        translations.translateNew()
        assertContains(anna.read(azul, Language.ENGLISH), ">English: Aaa</p>")
        assertEquals(4, FakeDeepL.asked.size)
    }

    @Test
    fun `an answer that cannot be used leaves the original`() {
        val azul = game()
        FakeDeepL.known["Te droog"] = "NL" to " "
        FakeDeepL.known["Te nat"] = "NL" to "a".repeat(3001)
        me.rate(azul, "Te nat")
        anna.rate(azul, "Te droog")
        translations.translateNew()
        clock.forward(Duration.ofDays(29))
        translations.translateNew()
        assertEquals(2, FakeDeepL.asked.size)
        val page = anna.read(azul, Language.ENGLISH)
        assertContains(page, ">Te droog</q>")
        assertContains(page, ">Te nat</p>")
    }

    @Test
    @Covers("translation / Name stays here", "translation / Sounds natural")
    fun `DeepL hears what the text is about and how it should sound, but not who wrote it`() {
        anna.rate(game("Everdell"), "Mooi")
        translations.translateNew()
        val question = FakeDeepL.asked.single()
        assertEquals("EN-GB", question["target_lang"].asString())
        assertContains(question["context"].asString(), "Everdell")
        val instructions = question["custom_instructions"].toList().map { it.asString() }
        assertTrue(instructions.size in 1..10 && instructions.all { it.length <= 300 } && "British" in instructions.first())
        assertFalse("Anna" in question.toString())
        assertEquals("DeepL-Auth-Key test-key:fx", FakeDeepL.keys.single())
        assertContains(anna.get("/privacy").contentAsString, "DeepL")
    }

    @Test
    fun `finds the address of a paid account, and does without instructions when it has to`() {
        val azul = game()
        anna.rate(azul, "Te droog")
        FakeDeepL.isFreeAccount = false
        FakeDeepL.takesInstructions = false
        translations.translateNew()
        assertContains(anna.read(azul, Language.ENGLISH), ">English: Te droog</q>")
    }
}
