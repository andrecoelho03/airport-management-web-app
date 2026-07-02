package pt.iadi.auth.security.jwt

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import pt.iadi.auth.domain.AppUser
import java.util.Date
import javax.crypto.SecretKey

@Component
class JwtUtils {

    @Value("\${app.jwt.secret}")
    private lateinit var jwtSecret: String

    @Value("\${app.jwt.expiration}")
    private var jwtExpirationMs: Long = 86400000

    private fun getSigningKey(): SecretKey = Keys.hmacShaKeyFor(jwtSecret.toByteArray())

    fun generateToken(user: AppUser): String {
        return Jwts.builder()
            .subject(user.username)
            .claim("role", user.role)
            .claim("passengerId", user.passengerId)
            .claim("airlineId", user.airlineId)
            .issuedAt(Date())
            .expiration(Date(Date().time + jwtExpirationMs))
            .signWith(getSigningKey())
            .compact()
    }
}