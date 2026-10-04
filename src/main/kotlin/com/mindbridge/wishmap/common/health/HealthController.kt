package com.mindbridge.wishmap.common.health

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController
import org.springframework.jdbc.core.JdbcTemplate
import com.mindbridge.wishmap.context.identity.infrastructure.SmsSender
import com.mindbridge.wishmap.context.place.application.PlaceSearchService
import com.mindbridge.wishmap.common.error.ServiceUnavailableException

@RestController
class HealthController(private val jdbc: JdbcTemplate, private val sms: SmsSender, private val search: PlaceSearchService) {

    @GetMapping("/health")
    fun health(): Map<String, String> {
        if (!databaseConnected()) throw ServiceUnavailableException("서버 연결을 복구 중입니다. 잠시 후 다시 시도해주세요.")
        return mapOf("status" to "ok")
    }

    @GetMapping("/health/readiness")
    fun readiness() = mapOf("databaseConnected" to databaseConnected(),
        "phoneLoginConfigured" to sms.isConfigured(), "placeSearchConfigured" to search.isConfigured())

    private fun databaseConnected() = try { jdbc.queryForObject("SELECT 1", Int::class.java) == 1 } catch (_: Exception) { false }
}
