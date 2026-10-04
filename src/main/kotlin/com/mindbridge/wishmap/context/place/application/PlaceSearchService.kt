package com.mindbridge.wishmap.context.place.application

import org.slf4j.LoggerFactory
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.reactive.function.client.WebClient
import com.mindbridge.wishmap.common.error.ServiceUnavailableException
import java.time.Duration

@Service
class PlaceSearchService(
    private val webClient: WebClient,
    @Value("\${naver.search.client-id:}") private val clientId: String,
    @Value("\${naver.search.client-secret:}") private val clientSecret: String
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun isConfigured() = clientId.isNotBlank() && clientSecret.isNotBlank()

    fun search(
        query: String,
        display: Int = 5
    ): Map<*, *> {
        val normalized = query.trim()
        require(normalized.length in 2..80) { "장소 검색어는 2~80자로 입력해주세요" }
        if (!isConfigured()) {
            logger.error("Naver Search API client-id is not configured")
            throw ServiceUnavailableException("장소 검색 연결이 준비되지 않았습니다. 잠시 후 다시 시도해주세요.")
        }

        val clampedDisplay = display.coerceIn(1, 5)
        logger.debug("Search places: query={}, clientId={}", query, clientId.take(4) + "***")

        val result = try {
            webClient.get()
                .uri { uriBuilder ->
                    uriBuilder
                        .scheme("https")
                        .host("openapi.naver.com")
                        .path("/v1/search/local.json")
                        .queryParam("query", normalized)
                        .queryParam("display", clampedDisplay)
                        .queryParam("sort", "random")
                        .build()
                }
                .header("X-Naver-Client-Id", clientId)
                .header("X-Naver-Client-Secret", clientSecret)
                .retrieve()
                .bodyToMono(Map::class.java)
                .timeout(Duration.ofSeconds(5))
                .block() ?: throw ServiceUnavailableException("장소 검색 응답을 받지 못했습니다.")
        } catch (e: Exception) {
            logger.warn("Naver place search timeout/error: {}", e.message)
            throw ServiceUnavailableException("장소를 검색하지 못했어요. 잠시 후 다시 시도해주세요.")
        }

        return result
    }

}
