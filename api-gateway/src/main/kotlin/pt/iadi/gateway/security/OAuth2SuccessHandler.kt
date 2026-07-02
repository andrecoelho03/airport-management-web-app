package pt.iadi.gateway.security

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.beans.factory.annotation.Value
import org.springframework.http.ResponseCookie
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.Authentication
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.core.user.OAuth2User
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler
import org.springframework.stereotype.Component
import org.springframework.web.util.UriComponentsBuilder
import pt.iadi.gateway.controller.AuthFeignClient
import pt.iadi.gateway.controller.PassengerFeignClient
import pt.iadi.gateway.dto.CreatePassengerRequest
import pt.iadi.gateway.dto.OauthLoginRequest
import pt.iadi.gateway.dto.UpdateAppUserRequest
import java.net.URLEncoder

@Component
class OAuth2SuccessHandler(
    private val authFeignClient: AuthFeignClient,
    private val passengerFeignClient: PassengerFeignClient,
    @Value("\${app.oauth2.success-redirect-uri:http://localhost:5173/oauth2/callback}")
    private val successRedirectUri: String,
) : SimpleUrlAuthenticationSuccessHandler() {

    companion object {
        const val AUTH_COOKIE_NAME = "AUTH_TOKEN"
        const val AUTH_COOKIE_MAX_AGE_SECONDS = 3600L
    }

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
            val loginRequest = OauthLoginRequest(oauthId = providerUserId, username = username)
            var loginResponse = authFeignClient.passengerAuth(loginRequest)

            if (loginResponse.passengerId == null) {
                // Temp auth for create passenger
                val tempAuth = UsernamePasswordAuthenticationToken(username, loginResponse.token, emptyList())
                SecurityContextHolder.getContext().authentication = tempAuth

                try {
                    val passenger = passengerFeignClient.createPassenger(
                        CreatePassengerRequest(email = email, name = name),
                        "Bearer ${loginResponse.token}"
                    )
                    authFeignClient.updateAppUser(
                        loginResponse.id,
                        UpdateAppUserRequest(passengerId = passenger.id, airlineId = loginResponse.airlineId)
                    )
                } finally {
                    SecurityContextHolder.getContext().authentication = authentication
                }

                // Re-login to obtain updated JWT with passengerId
                loginResponse = authFeignClient.passengerAuth(loginRequest)
            }

            // Cookie HttpOnly
            val cookie = ResponseCookie.from(AUTH_COOKIE_NAME, loginResponse.token)
                .path("/")
                .httpOnly(true)
                .maxAge(AUTH_COOKIE_MAX_AGE_SECONDS)
                .sameSite("Strict")
                .build()
            response.addHeader("Set-Cookie", cookie.toString())

            // Redirect with token and user data as query params
            val redirectUrl = UriComponentsBuilder.fromUriString(successRedirectUri)
                .queryParam("token", loginResponse.token)
                .queryParam("id", loginResponse.id)
                .queryParam("username", loginResponse.username)
                .queryParam("role", loginResponse.role)
                .apply {
                    loginResponse.passengerId?.let { queryParam("passengerId", it) }
                    loginResponse.airlineId?.let { queryParam("airlineId", it) }
                }
                .build()
                .toUriString()

            response.sendRedirect(redirectUrl)
        } catch (ex: Exception) {
            val encodedError = URLEncoder.encode(ex.message ?: "Authentication failed", "UTF-8")
            response.sendRedirect("$successRedirectUri?oauth_error=$encodedError")
        }
    }
}
