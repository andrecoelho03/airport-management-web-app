package pt.iadi.webapp.security

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletResponse
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.http.ResponseCookie
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.config.http.SessionCreationPolicy
import org.springframework.security.web.SecurityFilterChain
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter
import pt.iadi.webapp.security.jwt.JwtCookieFilter

/**
 * Web application security configuration.
 *
 * - 100% Stateless: No server-side sessions. Uses HttpOnly JWT cookies.
 * - Stateless OAuth2 & CSRF: State and tokens are stored in cookies.
 * - JWT Filter: Intercepts requests to populate the SecurityContext.
 * - Routing: /login and /logout are public. Everything else requires authentication.
 * - RBAC: Method-level security enabled (@PreAuthorize).
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
class SecurityConfig(
    private val jwtCookieFilter: JwtCookieFilter,
    private val oauth2SuccessHandler: OAuth2SuccessHandler,
    private val httpCookieOAuth2AuthorizationRequestRepository: HttpCookieOAuth2AuthorizationRequestRepository
) {

    @Bean
    fun securityFilterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .sessionManagement { it.sessionCreationPolicy(SessionCreationPolicy.STATELESS) }

            .csrf { it.disable() }

            .addFilterBefore(jwtCookieFilter, UsernamePasswordAuthenticationFilter::class.java)

            .authorizeHttpRequests { auth ->
                auth.requestMatchers(
                    "/", "/web", "/web/", "/login", "/logout",
                    "/oauth2/**", "/login/oauth2/**",
                    "/css/**", "/js/**", "/images/**", "/favicon.ico",
                    "/app/**",
                    "/error", "/error/**"
                ).permitAll()

                // Flights: only AIRLINE_REP and AIRPORT_ADMIN can create or edit
                auth.requestMatchers("/web/flights/new", "/web/flights/*/edit")
                    .hasAnyRole("AIRLINE_REP", "AIRPORT_ADMIN")
                auth.requestMatchers(HttpMethod.POST, "/web/flights")
                    .hasAnyRole("AIRLINE_REP", "AIRPORT_ADMIN")
                auth.requestMatchers(HttpMethod.PATCH, "/web/flights/*")
                    .hasRole("AIRPORT_ADMIN")

                // Passengers: only staff
                auth.requestMatchers("/web/passengers/**").hasAnyRole("CHECKIN_AGENT", "AIRPORT_ADMIN")

                // Check-in: only CHECKIN_AGENT
                auth.requestMatchers("/web/bookings/*/tickets/*/edit")
                    .hasRole("CHECKIN_AGENT")
                auth.requestMatchers(HttpMethod.PATCH, "/web/bookings/*/tickets/*")
                    .hasRole("CHECKIN_AGENT")

                auth.anyRequest().authenticated()
            }

            .oauth2Login { oauth ->
                oauth.loginPage("/login")
                    .authorizationEndpoint { it.authorizationRequestRepository(httpCookieOAuth2AuthorizationRequestRepository) }
                    .successHandler(oauth2SuccessHandler)
                    .failureUrl("/login?oauth_error")
            }

            // No authentication -> login page
            .exceptionHandling {
                it.authenticationEntryPoint { _, response, _ ->
                    response.sendRedirect("/login")
                }
                it.accessDeniedHandler { _, response, _ ->
                    response.sendError(HttpServletResponse.SC_FORBIDDEN)
                }
            }

            // Logout invalidates cookie and redirects
            .logout { logout ->
                logout.logoutUrl("/logout")
                    .logoutSuccessHandler { _, response, _ ->
                        val cookie = ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, "")
                            .path("/")
                            .maxAge(0)
                            .httpOnly(true)
                            .sameSite("Strict")
                            .build()
                        response.addHeader("Set-Cookie", cookie.toString())
                        response.sendRedirect("/login?logout")
                    }
            }

        return http.build()
    }
}
