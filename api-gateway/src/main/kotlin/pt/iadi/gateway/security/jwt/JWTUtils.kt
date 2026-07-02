package pt.iadi.gateway.security.jwt

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import javax.crypto.SecretKey

@Component
class JWTUtils {
    @Value("\${app.jwt.secret}")
    private lateinit var jwtSecret: String

    private fun getSigningKey(): SecretKey = Keys.hmacShaKeyFor(jwtSecret.toByteArray())

    fun validateToken(token: String): Boolean {
        return try {
            Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token)
            true
        } catch (e: Exception) {
            false
        }
    }
}