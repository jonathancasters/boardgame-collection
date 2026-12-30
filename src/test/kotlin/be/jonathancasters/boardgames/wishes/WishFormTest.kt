package be.jonathancasters.boardgames.wishes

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
        ).forEach { assertEquals("awaken-realms/dragon-eclipse", CampaignAddress.from(it)?.path, it) }

        listOf(
            "https://gamefound.com/projects/awaken-realms", "https://gamefound.com/", "dragon-eclipse",
            "https://gamefound.com.evil.example/projects/a/b", "https://evil.example/gamefound.com/projects/a/b", "https://gamefound.com/projects/a/../b",
        ).forEach { assertEquals(null, CampaignAddress.from(it), it) }
    }

    @Test
    fun `reports everything that needs a correction at once`() {
        val everythingWrong = WishForm(
            name = "a".repeat(151), gamefound = "kickstarter.com/x", bgg = "azul", expected = "a".repeat(51), shops = "nowhere", note = "a".repeat(1001),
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
    fun `accepts only addresses of websites as a shop`() {
        fun shops(typed: String) = WishForm(name = "Azul", shops = typed).toDetails(null).getOrNull()?.shops
        assertEquals(listOf("https://shop.example/azul?x=1", "http://old.example"), shops("shop.example/azul?x=1\r\n http://old.example "))
        listOf("javascript:alert(1)", "javascript://a.b/%0aalert(1)", "mailto:a@b.example", "https://shop.example@evil.example", "ftp://shop.example", "https://", "two words", "https://a.example/" + "x".repeat(1000)).forEach { assertEquals(null, shops(it), it) }
        assertEquals(listOf("Https://Shop.example/a%20b%7Cc"), shops("Https://Shop.example/a b|c"))
        assertEquals("shop.example", shopName("https://Shop.example"))
        assertEquals("shop.example", shopName("https://www.shop.example/azul"))
    }
}
