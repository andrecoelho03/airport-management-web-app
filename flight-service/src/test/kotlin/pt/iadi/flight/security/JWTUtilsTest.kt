package pt.iadi.flight.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import pt.iadi.flight.security.jwt.JWTUtils
import java.util.*

@SpringBootTest
@ActiveProfiles("test")
class JWTUtilsTest {

    @Autowired
    lateinit var jwtUtils: JWTUtils

    private val secret = "airport-management-jwt-secret-key-2026"
    private val key get() = Keys.hmacShaKeyFor(secret.toByteArray())

    private fun buildToken(
        subject: String,
        role: String,
        airlineId: Long? = null,
        passengerId: Long? = null,
        expirationMs: Long = 3_600_000L
    ): String {
        val builder = Jwts.builder()
            .subject(subject)
            .claim("role", role)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + expirationMs))
            .signWith(key)
        if (airlineId != null) builder.claim("airlineId", airlineId)
        if (passengerId != null) builder.claim("passengerId", passengerId)
        return builder.compact()
    }

    @Test
    fun `validateToken returns true for valid token`() {
        val token = buildToken("user1", "PASSENGER")
        assertTrue(jwtUtils.validateToken(token))
    }

    @Test
    fun `validateToken returns false for malformed token`() {
        assertFalse(jwtUtils.validateToken("bad.token"))
    }

    @Test
    fun `validateToken returns false for expired token`() {
        val token = buildToken("user1", "PASSENGER", expirationMs = -1000L)
        assertFalse(jwtUtils.validateToken(token))
    }

    @Test
    fun `getUsernameFromToken extracts subject`() {
        val token = buildToken("pilot", "AIRLINE_REP")
        assertEquals("pilot", jwtUtils.getUsernameFromToken(token))
    }

    @Test
    fun `getRoleFromToken extracts role`() {
        val token = buildToken("admin", "AIRPORT_ADMIN")
        assertEquals("AIRPORT_ADMIN", jwtUtils.getRoleFromToken(token))
    }

    @Test
    fun `getAirlineIdFromToken returns airline id when present`() {
        val token = buildToken("rep", "AIRLINE_REP", airlineId = 3L)
        assertEquals(3L, jwtUtils.getAirlineIdFromToken(token))
    }

    @Test
    fun `getAirlineIdFromToken returns null when absent`() {
        val token = buildToken("passenger", "PASSENGER")
        assertNull(jwtUtils.getAirlineIdFromToken(token))
    }

    @Test
    fun `getPassengerIdFromToken returns passenger id when present`() {
        val token = buildToken("p1", "PASSENGER", passengerId = 22L)
        assertEquals(22L, jwtUtils.getPassengerIdFromToken(token))
    }

    @Test
    fun `getPassengerIdFromToken returns null when absent`() {
        val token = buildToken("rep", "AIRLINE_REP")
        assertNull(jwtUtils.getPassengerIdFromToken(token))
    }
}
