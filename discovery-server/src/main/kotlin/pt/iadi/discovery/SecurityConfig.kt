package pt.iadi.discovery

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.web.SecurityFilterChain

/**
 * Configura Spring Security no Eureka Server:
 * - Requer HTTP Basic em todos os endpoints
 * - Desativa CSRF (os clientes Eureka nao enviam tokens CSRF)
 */
@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .csrf { it.disable() }
            .authorizeHttpRequests { it.anyRequest().authenticated() }
            // to avoid any other application to register on discovery freely (without credentials)
            .httpBasic { }

        return http.build()
    }
}
