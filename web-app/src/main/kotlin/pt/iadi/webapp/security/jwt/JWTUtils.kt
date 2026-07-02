package pt.iadi.webapp.security.jwt

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import javax.crypto.SecretKey

/**
 * Apenas VALIDA tokens JWT recebidos do api-gateway.
 *
 * O secret e partilhado com o gateway via env var JWT_SECRET,
 * lida pelo Spring através de app.jwt.secret no application.properties.
 * Esta classe nao assina tokens — quem emite e o gateway no endpoint /api/auth/login.
 */
@Component
class JWTUtils(
    @Value("\${app.jwt.secret}") private val jwtSecret: String
) {

    private val key: SecretKey by lazy {
        Keys.hmacShaKeyFor(jwtSecret.toByteArray())
    }

    fun validateToken(token: String): Boolean {
        return try {
            Jwts.parser().verifyWith(key).build().parseSignedClaims(token)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getUsernameFromToken(token: String): String =
        parse(token).subject

    fun getRolesFromToken(token: String): List<String> {
        val role = parse(token)["role"] as? String
        return if (role != null) listOf(role) else emptyList()
    }

    fun getPassengerIdFromToken(token: String): Long? =
        (parse(token)["passengerId"] as? Number)?.toLong()

    fun getAirlineIdFromToken(token: String): Long? =
        (parse(token)["airlineId"] as? Number)?.toLong()

    private fun parse(token: String) =
        Jwts.parser()
            .verifyWith(key)
            .build()
            .parseSignedClaims(token)
            .payload
}