package com.mindbridge.wishmap

import com.mindbridge.wishmap.context.place.api.SearchController
import com.mindbridge.wishmap.common.error.ServiceUnavailableException
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import com.mindbridge.wishmap.context.place.application.PlaceSearchService
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.client.ClientResponse
import org.springframework.web.reactive.function.client.WebClient
import reactor.core.publisher.Mono

class SearchControllerTest {
    @Test
    fun `local search respects Naver five result limit and trims query`() {
        val client = WebClient.builder().exchangeFunction { request ->
            assertTrue(request.url().rawQuery.contains("display=5"))
            assertTrue(request.url().rawQuery.contains("sort=random"))
            assertEquals("test-id", request.headers().getFirst("X-Naver-Client-Id"))
            Mono.just(ClientResponse.create(HttpStatus.OK).header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body("""{"items":[{"title":"카페","mapx":"1269500000","mapy":"374800000"}]}""").build())
        }.build()
        val controller = SearchController(PlaceSearchService(client, "test-id", "test-secret"))
        assertEquals(1, (controller.searchPlaces("  테스트 카페  ", 15)["items"] as List<*>).size)
        assertThrows(IllegalArgumentException::class.java) { controller.searchPlaces(" ", 5) }
    }

    @Test
    fun `provider and configuration errors never masquerade as an empty search`() {
        val client = WebClient.builder().exchangeFunction {
            Mono.just(ClientResponse.create(HttpStatus.UNAUTHORIZED).body("invalid key").build())
        }.build()
        assertThrows(ServiceUnavailableException::class.java) { SearchController(PlaceSearchService(client, "id", "secret")).searchPlaces("카페", 5) }
        assertThrows(ServiceUnavailableException::class.java) { SearchController(PlaceSearchService(client, "", "")).searchPlaces("카페", 5) }
    }
}
