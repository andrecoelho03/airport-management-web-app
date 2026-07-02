package pt.iadi.webapp.security

import jakarta.servlet.http.Cookie
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import org.springframework.stereotype.Component
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.util.Base64

/**
 * Cookie-based repository for OAuth2 authorization requests.
 * Enables a 100% stateless architecture by avoiding server-side sessions.
 */
@Component
class HttpCookieOAuth2AuthorizationRequestRepository : AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    companion object {
        const val OAUTH2_AUTHORIZATION_REQUEST_COOKIE_NAME = "oauth2_auth_request"
        const val COOKIE_EXPIRE_SECONDS = 180
    }

    override fun loadAuthorizationRequest(request: HttpServletRequest): OAuth2AuthorizationRequest? {
        val cookie = getCookie(request, OAUTH2_AUTHORIZATION_REQUEST_COOKIE_NAME)
        return cookie?.let { deserialize(it.value) }
    }

    override fun saveAuthorizationRequest(
        authorizationRequest: OAuth2AuthorizationRequest?,
        request: HttpServletRequest,
        response: HttpServletResponse
    ) {
        if (authorizationRequest == null) {
            deleteCookie(request, response, OAUTH2_AUTHORIZATION_REQUEST_COOKIE_NAME)
            return
        }

        val cookie = Cookie(OAUTH2_AUTHORIZATION_REQUEST_COOKIE_NAME, serialize(authorizationRequest))
        cookie.path = "/"
        cookie.isHttpOnly = true
        cookie.maxAge = COOKIE_EXPIRE_SECONDS
        response.addCookie(cookie)
    }

    override fun removeAuthorizationRequest(
        request: HttpServletRequest,
        response: HttpServletResponse
    ): OAuth2AuthorizationRequest? {
        val authRequest = loadAuthorizationRequest(request)
        deleteCookie(request, response, OAUTH2_AUTHORIZATION_REQUEST_COOKIE_NAME)
        return authRequest
    }

    private fun getCookie(request: HttpServletRequest, name: String): Cookie? {
        return request.cookies?.find { it.name == name }
    }

    private fun deleteCookie(request: HttpServletRequest, response: HttpServletResponse, name: String) {
        val cookie = request.cookies?.find { it.name == name }
        if (cookie != null) {
            val deletedCookie = Cookie(name, "")
            deletedCookie.path = "/"
            deletedCookie.maxAge = 0
            response.addCookie(deletedCookie)
        }
    }

    private fun serialize(obj: Any): String {
        val bos = ByteArrayOutputStream()
        ObjectOutputStream(bos).use { it.writeObject(obj) }
        return Base64.getUrlEncoder().encodeToString(bos.toByteArray())
    }

    private fun deserialize(cookieValue: String): OAuth2AuthorizationRequest? {
        return try {
            val bytes = Base64.getUrlDecoder().decode(cookieValue)
            val bis = ByteArrayInputStream(bytes)
            ObjectInputStream(bis).use { it.readObject() as OAuth2AuthorizationRequest }
        } catch (e: Exception) {
            null
        }
    }
}
