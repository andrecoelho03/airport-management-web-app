package pt.iadi.airline.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import pt.iadi.airline.security.jwt.JWTUtils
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
        passengerId: Long? = null,
        airlineId: Long? = null,
        expirationMs: Long = 3_600_000L
    ): String {
        val builder = Jwts.builder()
            .subject(subject)
            .claim("role", role)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + expirationMs))
            .signWith(key)
        if (passengerId != null) builder.claim("passengerId", passengerId)
        if (airlineId != null) builder.claim("airlineId", airlineId)
        return builder.compact()
    }

    @Test
    fun `validateToken returns true for valid token`() {
        val token = buildToken("alice", "PASSENGER")
        assertTrue(jwtUtils.validateToken(token))
    }

    @Test
    fun `validateToken returns false for invalid token`() {
        assertFalse(jwtUtils.validateToken("this.is.not.a.token"))
    }

    @Test
    fun `validateToken returns false for expired token`() {
        val token = buildToken("alice", "PASSENGER", expirationMs = -1000L)
        assertFalse(jwtUtils.validateToken(token))
    }

    @Test
    fun `getUsernameFromToken extracts subject correctly`() {
        val token = buildToken("bob", "AIRLINE_REP")
        assertEquals("bob", jwtUtils.getUsernameFromToken(token))
    }

    @Test
    fun `getRoleFromToken extracts role correctly`() {
        val token = buildToken("carol", "AIRPORT_ADMIN")
        assertEquals("AIRPORT_ADMIN", jwtUtils.getRoleFromToken(token))
    }

    @Test
    fun `getPassengerIdFromToken returns passenger id when present`() {
        val token = buildToken("dave", "PASSENGER", passengerId = 42L)
        assertEquals(42L, jwtUtils.getPassengerIdFromToken(token))
    }

    @Test
    fun `getPassengerIdFromToken returns null when not in token`() {
        val token = buildToken("eve", "AIRLINE_REP")
        assertNull(jwtUtils.getPassengerIdFromToken(token))
    }

    @Test
    fun `getAirlineIdFromToken returns airline id when present`() {
        val token = buildToken("frank", "AIRLINE_REP", airlineId = 7L)
        assertEquals(7L, jwtUtils.getAirlineIdFromToken(token))
    }

    @Test
    fun `getAirlineIdFromToken returns null when not in token`() {
        val token = buildToken("grace", "PASSENGER")
        assertNull(jwtUtils.getAirlineIdFromToken(token))
    }
}
