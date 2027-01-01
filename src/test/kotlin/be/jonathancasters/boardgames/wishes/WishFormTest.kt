package be.jonathancasters.boardgames.wishes

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class WishFormTest {
    private fun problems(form: WishForm, campaignName: String? = null) = form.toDetails(campaignName).leftOrNull()?.toList().orEmpty()

    @Test
    fun `recognises the address of a campaign in every form people copy it`() {
        listOf(
            "https://gamefound.com/projects/awaken-realms/dragon-eclipse",
            "gamefound.com/projects/awaken-realms/dragon-eclipse/",
            "https://Gamefound.com/projects/awaken-realms/dragon-eclipse",
            "https://www.gamefound.com/projects/awaken-realms/dragon-eclipse?ref=x#/section",
            " https://gamefound.com/en/projects/awaken-realms/dragon-eclipse/updates/12 ",
        ).forEach { assertEquals("https://gamefound.com/projects/awaken-realms/dragon-eclipse", CampaignAddress.from(it)?.link, it) }

        assertEquals("https://www.kickstarter.com/projects/a/b", CampaignAddress.from("Kickstarter.com/projects/a/b/description")?.link)

        listOf(
            "https://gamefound.com/projects/awaken-realms", "https://gamefound.com/", "dragon-eclipse",
            "https://gamefound.com.evil.example/projects/a/b", "https://evil.example/gamefound.com/projects/a/b", "https://gamefound.com/projects/a/../b",
        ).forEach { assertEquals(null, CampaignAddress.from(it), it) }
    }

    @Test
    fun `reports everything that needs a correction at once`() {
        val everythingWrong = WishForm(
            name = "a".repeat(151), campaign = "kickstarter.com/x", campaignEnds = "soon", bgg = "azul", expected = "a".repeat(51), shops = "nowhere", note = "a".repeat(1001), price = "free",
        )
        assertEquals(WishProblem.entries - WishProblem.NAME_MISSING, problems(everythingWrong))
        assertEquals(listOf(WishProblem.NAME_MISSING), problems(WishForm()))
        assertEquals(emptyList(), problems(WishForm(name = "a".repeat(150), expected = "a".repeat(50), note = "a".repeat(1000))))
    }

    @Test
    fun `a typed name wins from the name of the campaign`() {
        assertEquals("Mine", WishForm(name = " Mine ").toDetails("Theirs").getOrNull()?.name)
        assertEquals("Theirs", WishForm().toDetails("Theirs").getOrNull()?.name)
    }

    @Test
    fun `takes the number and name from an address on BoardGameGeek`() {
        fun details(form: WishForm) = form.toDetails(null).getOrNull()?.let { it.name to it.bggId }
        assertEquals("Heat pedal" to 366013, details(WishForm(name = " boardgamegeek.com/boardgame/366013/heat-pedal?x=1 ")))
        assertEquals("Heat pedal" to 7, details(WishForm(name = "https://boardgamegeek.com/boardgame/366013/heat-pedal", bgg = "7")))
        assertEquals("About boardgamegeek.com" to null, details(WishForm(name = "About boardgamegeek.com")))
        assertEquals(listOf(WishProblem.NAME_MISSING), problems(WishForm(name = "https://boardgamegeek.com/boardgame/366013")))
    }

    @Test
    fun `the popup forgets what was typed for the other kind`() {
        val typed = WishForm(name = "Azul", campaign = "nonsense")
        assertEquals("Azul" to "", typed.copy(kind = "shop").onlyWhatWasAsked().let { it.name to it.campaign })
        assertEquals("" to "nonsense", typed.copy(kind = "campaign").onlyWhatWasAsked().let { it.name to it.campaign })
        assertEquals(typed, typed.onlyWhatWasAsked())
    }

    @Test
    fun `an end date needs a campaign`() {
        fun endOf(form: WishForm) = form.toDetails("Azul").getOrNull()?.campaignEnds
        assertEquals(null, endOf(WishForm(campaignEnds = "2027-01-12")))
        assertEquals(LocalDate.of(2027, 1, 12), endOf(WishForm(campaign = "kickstarter.com/projects/a/b", campaignEnds = "2027-01-12")))
        assertEquals(listOf(WishProblem.CAMPAIGN_ENDS_INVALID), problems(WishForm(name = "Azul", campaignEnds = "12027-01-12")))
    }

    @Test
    fun `accepts only addresses of websites as a shop`() {
        fun shops(typed: String) = WishForm(name = "Azul", shops = typed).toDetails(null).getOrNull()?.shops
        assertEquals(listOf("https://shop.example/azul?x=1", "http://old.example"), shops("shop.example/azul?x=1\r\n http://old.example "))
        listOf("javascript:alert(1)", "javascript://a.b/%0aalert(1)", "mailto:a@b.example", "https://shop.example@evil.example", "ftp://shop.example", "https://", "two words", "https://a.example/" + "x".repeat(1000)).forEach { assertEquals(null, shops(it), it) }
        assertEquals(listOf("Https://Shop.example/a%20b%7Cc"), shops("Https://Shop.example/a b|c"))
        assertEquals("shop.example", shopName("https://Shop.example"))
        assertEquals("shop.example", shopName("https://www.shop.example/azul"))
    }
}
