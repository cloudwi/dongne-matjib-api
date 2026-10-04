package com.mindbridge.wishmap.infrastructure.security

import com.mindbridge.wishmap.infrastructure.security.JwtAuthenticationFilter
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import org.springframework.web.cors.CorsConfiguration
import org.springframework.web.cors.CorsConfigurationSource
import org.springframework.web.cors.UrlBasedCorsConfigurationSource

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    private val jwtAuthenticationFilter: JwtAuthenticationFilter
) {

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .cors { it.configurationSource(corsConfigurationSource()) }
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { auth ->
                auth
                    // 인증 (DELETE /auth/me는 인증 필요하므로 제외)
                    .requestMatchers(HttpMethod.POST, "/api/v1/auth/phone/request", "/api/v1/auth/phone/verify", "/api/v1/auth/refresh").permitAll()
                    .requestMatchers(HttpMethod.PATCH, "/api/v1/auth/**").authenticated()

                    // 공개 조회 API
                    .requestMatchers(HttpMethod.GET, "/api/v1/parties/mine").authenticated()
                    .requestMatchers(HttpMethod.GET, "/api/v1/parties", "/api/v1/parties/{id}").permitAll()
                    .requestMatchers(HttpMethod.GET, "/api/v1/search/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/privacy.html", "/account-deletion.html").permitAll()

                    // 인프라 / 개발 도구
                    .requestMatchers("/h2-console/**").permitAll()
                    .requestMatchers("/health", "/health/readiness", "/actuator/health").permitAll()

                    .anyRequest().authenticated()
            }
            .headers { headers ->
                headers.frameOptions { it.sameOrigin() } // for H2 console
            }
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter::class.java)

        return http.build()
    }

    @Bean
    fun corsConfigurationSource(): CorsConfigurationSource {
        val configuration = CorsConfiguration()
        configuration.allowedOriginPatterns = listOf("*")
        configuration.allowedMethods = listOf("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        configuration.allowedHeaders = listOf("*")
        configuration.allowCredentials = false
        configuration.maxAge = 3600L

        val source = UrlBasedCorsConfigurationSource()
        source.registerCorsConfiguration("/**", configuration)
        return source
    }
}
