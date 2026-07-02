package pt.iadi.webapp.security

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.http.ResponseCookie
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler
import org.springframework.stereotype.Component
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.CreatePassengerRequest
import pt.iadi.webapp.dto.GithubLoginRequest
import pt.iadi.webapp.dto.UpdateAppUserRequest
import pt.iadi.webapp.security.jwt.JwtCookieFilter
import java.net.URLEncoder

/**
 * Handles successful OAuth2 logins via GitHub.
 *
 * Flow:
 * 1. Authenticate with auth-service (creates AppUser if new).
 * 2. If first-time login (passengerId is null):
 *    - Create Passenger profile in passenger-service.
 *    - Link Passenger ID to the AppUser.
 *    - Re-authenticate to get a JWT containing the passengerId.
 * 3. Save final JWT in an HttpOnly cookie and redirect home.
 */
@Component
class OAuth2SuccessHandler(
    private val authClient: AuthClient,
    private val passengerClient: PassengerClient
) : SimpleUrlAuthenticationSuccessHandler("/") {

    override fun onAuthenticationSuccess(
        request: HttpServletRequest,
        response: HttpServletResponse,
        authentication: Authentication
    ) {
        try {
            val oauthUser = authentication.principal as OAuth2User

            val providerUserId = oauthUser.getAttribute<Any>("id")?.toString()
                ?: error("GitHub did not return a user id")
            val username = oauthUser.getAttribute<String>("login")
                ?: error("GitHub did not return a username")
            val email = oauthUser.getAttribute<String>("email")
            val name = oauthUser.getAttribute<String>("name")

            // 1. Login / register through auth service
            val loginRequest = GithubLoginRequest(oauthId = providerUserId, username = username)
            var loginResponse = authClient.loginGithub(loginRequest)

            if (loginResponse.passengerId == null) {
                // temporary JWT for further request of creating passenger
                val tempAuth = UsernamePasswordAuthenticationToken(username, loginResponse.token, emptyList())
                SecurityContextHolder.getContext().authentication = tempAuth

                try {
                    val passenger = passengerClient.createPassenger(
                        CreatePassengerRequest(email = email, name = name)
                    )
                    authClient.updateAppUser(
                        loginResponse.id,
                        UpdateAppUserRequest(passengerId = passenger.id)
                    )
                } finally {
                    // Restores origin authentication
                    SecurityContextHolder.getContext().authentication = authentication
                }

                // Login once again
                loginResponse = authClient.loginGithub(loginRequest)
            }

            val cookie = ResponseCookie.from(JwtCookieFilter.COOKIE_NAME, loginResponse.token)
                .path("/")
                .httpOnly(true)
                .maxAge(3600)
                .sameSite("Strict")
                .build()
            response.addHeader("Set-Cookie", cookie.toString())

            super.onAuthenticationSuccess(request, response, authentication)
        } catch (ex: Exception) {
            val encodedError = URLEncoder.encode(ex.message ?: "Authentication failed", "UTF-8")
            response.sendRedirect("/login?oauth_error=$encodedError")
        }
    }
}