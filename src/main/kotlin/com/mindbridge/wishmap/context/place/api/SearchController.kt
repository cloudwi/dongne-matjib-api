package com.mindbridge.wishmap.context.place.api

import com.mindbridge.wishmap.context.place.application.PlaceSearchService
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/search")
class SearchController(private val service: PlaceSearchService) {
    @GetMapping("/places")
    fun searchPlaces(@RequestParam query: String, @RequestParam(defaultValue = "5") display: Int): Map<*, *> =
        service.search(query, display)
}
