package pt.iadi.passenger.security

import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.core.annotation.Order
import org.springframework.context.annotation.Configuration
import org.springframework.http.MediaType
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import pt.iadi.passenger.security.jwt.JWTRequestFilter

@Configuration
@EnableMethodSecurity
class SecurityConfig(
    private val jwtRequestFilter: JWTRequestFilter
) {

    @Bean
    @Order(1)
    fun swaggerSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .securityMatcher("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html")
            .csrf { it.disable() }
            .authorizeHttpRequests { it.anyRequest().permitAll() }
        return http.build()
    }

    @Bean
    @Order(2)
    fun internalApiSecurityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .securityMatcher("/api/**")
            .csrf { it.disable() }
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }
            .authorizeHttpRequests { it.anyRequest().authenticated() }
            .addFilterBefore(jwtRequestFilter, UsernamePasswordAuthenticationFilter::class.java)
            .exceptionHandling {
                it.authenticationEntryPoint { _, res, _
                    ->
                    res.status = HttpServletResponse.SC_UNAUTHORIZED
                    res.contentType = MediaType.APPLICATION_JSON_VALUE
                    res.writer.write("""{"error":"Unauthorized"}""")
                }
                it.accessDeniedHandler { _, res, _
                    ->
                    res.status = HttpServletResponse.SC_FORBIDDEN
                    res.contentType = MediaType.APPLICATION_JSON_VALUE
                    res.writer.write("""{"error":"Forbidden"}""")
                }
            }
        return http.build()
    }
}