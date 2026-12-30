package be.jonathancasters.boardgames.wishes

import be.jonathancasters.boardgames.AppSettings
import be.jonathancasters.boardgames.cleanLine
import org.slf4j.LoggerFactory
import org.springframework.http.client.JdkClientHttpRequestFactory
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestClientException
import java.net.http.HttpClient
import java.time.Duration
import java.time.Instant

private val believableDates = Instant.parse("2000-01-01T00:00:00Z")..Instant.parse("2100-01-01T00:00:00Z")

const val CAMPAIGN_PICTURES = "https://imgcdn.gamefound.com"

data class Campaign(val name: String, val maker: String?, val picture: String?, val endsAt: Instant?)

/** Reads campaigns from the public API: https://help.gamefound.com/article/425-gamefound-public-api */
@Component
class Gamefound(settings: AppSettings) {
    private data class Answer(
        val projectName: String?,
        val creatorName: String?,
        val projectImageUrl: String?,
        val campaignEndDate: Instant?,
    )

    private val log = LoggerFactory.getLogger(javaClass)

    private val client = RestClient.builder()
        .baseUrl(settings.gamefoundUrl)
        .requestFactory(
            JdkClientHttpRequestFactory(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build())
                .apply { setReadTimeout(Duration.ofSeconds(4)) },
        )
        .build()

    /** Null when Gamefound does not answer, or does not know the campaign. That is also so before a campaign starts. */
    fun find(address: CampaignAddress): Campaign? = if (address.site != CampaignSite.GAMEFOUND) null else try {
        client.get().uri("/api/public/projects/getCrowdfundingProject?urlName={name}", address.name)
            .retrieve().body(Answer::class.java)?.toCampaign()
    } catch (problem: RestClientException) {
        log.info("No details about {} from Gamefound: {}", address.link, problem.message)
        null
    }

    private fun Answer.toCampaign(): Campaign? = projectName?.cleanLine()?.take(150)?.trim()?.ifEmpty { null }?.let { name ->
        Campaign(
            name = name,
            maker = creatorName?.cleanLine(),
            picture = projectImageUrl?.cleanLine()?.takeIf { it.startsWith("$CAMPAIGN_PICTURES/") },
            endsAt = campaignEndDate?.takeIf { it in believableDates },
        )
    }
}
