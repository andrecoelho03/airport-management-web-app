package pt.iadi.passenger.security.jwt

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

    fun getUsernameFromToken(token: String): String {
        return Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .payload
            .subject
    }

    @Suppress("UNCHECKED_CAST")
    fun getRoleFromToken(token: String): String {
        val claims = Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .payload
        return claims["role"] as String
    }

    fun getPassengerIdFromToken(token: String): Long? {
        val claims = Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .payload
        return (claims["passengerId"] as? Number)?.toLong()
    }

    fun getAirlineIdFromToken(token: String): Long? {
        val claims = Jwts.parser()
            .verifyWith(getSigningKey())
            .build()
            .parseSignedClaims(token)
            .payload
        return (claims["airlineId"] as? Number)?.toLong()
    }

    fun validateToken(token: String): Boolean {
        return try {
            Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token)
            true
        } catch (e: Exception) {
            false
        }
    }
}