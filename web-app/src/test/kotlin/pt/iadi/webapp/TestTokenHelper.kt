package pt.iadi.webapp

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

/**
 * Gera JWTs válidos para uso nos testes de integração.
 *
 * O secret é o mesmo que está em application-test.properties,
 * por isso o JwtCookieFilter valida estes tokens correctamente.
 */
object TestTokenHelper {

    const val JWT_SECRET = "airport-management-jwt-secret-key-2026"

    private val key = Keys.hmacShaKeyFor(JWT_SECRET.toByteArray())

    fun passengerToken(passengerId: Long = 1L, username: String = "passenger1"): String =
        buildToken(username, "PASSENGER", passengerId = passengerId)

    fun airlineRepToken(airlineId: Long = 1L, username: String = "rep1"): String =
        buildToken(username, "AIRLINE_REP", airlineId = airlineId)

    fun checkinAgentToken(username: String = "agent1"): String =
        buildToken(username, "CHECKIN_AGENT")

    fun airportAdminToken(username: String = "admin1"): String =
        buildToken(username, "AIRPORT_ADMIN")

    fun expiredToken(): String =
        Jwts.builder()
            .subject("expired-user")
            .claim("role", "PASSENGER")
            .claim("passengerId", 99L)
            .issuedAt(Date.from(Instant.now().minus(2, ChronoUnit.HOURS)))
            .expiration(Date.from(Instant.now().minus(1, ChronoUnit.HOURS)))
            .signWith(key)
            .compact()

    private fun buildToken(
        username: String,
        role: String,
        passengerId: Long? = null,
        airlineId: Long? = null
    ): String {
        val builder = Jwts.builder()
            .subject(username)
            .claim("role", role)
            .issuedAt(Date.from(Instant.now()))
            .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))

        if (passengerId != null) builder.claim("passengerId", passengerId)
        if (airlineId != null) builder.claim("airlineId", airlineId)

        return builder.signWith(key).compact()
    }
}
