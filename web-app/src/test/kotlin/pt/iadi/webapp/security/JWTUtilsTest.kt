package pt.iadi.webapp.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import pt.iadi.webapp.TestTokenHelper
import pt.iadi.webapp.security.jwt.JWTUtils
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.Date

/**
 * Testes unitários para JWTUtils.
 * Não arrancam contexto Spring ou seja + rapido
 */
class JWTUtilsTest {

    private val jwtUtils = JWTUtils(TestTokenHelper.JWT_SECRET)

    // ── Validação ──────────────────────────────────────────────────────────────

    @Test
    fun `validateToken devolve true para token valido`() {
        assertTrue(jwtUtils.validateToken(TestTokenHelper.passengerToken()))
    }

    @Test
    fun `validateToken devolve false para string invalida`() {
        assertFalse(jwtUtils.validateToken("isto.nao.e.jwt"))
    }

    @Test
    fun `validateToken devolve false para token expirado`() {
        assertFalse(jwtUtils.validateToken(TestTokenHelper.expiredToken()))
    }

    @Test
    fun `validateToken devolve false para token assinado com outro secret`() {
        val wrongKey = Keys.hmacShaKeyFor("outro-secret-completamente-diferente-1234".toByteArray())
        val badToken = Jwts.builder()
            .subject("hacker")
            .expiration(Date.from(Instant.now().plus(1, ChronoUnit.HOURS)))
            .signWith(wrongKey)
            .compact()
        assertFalse(jwtUtils.validateToken(badToken))
    }

    @Test
    fun `validateToken devolve false para string vazia`() {
        assertFalse(jwtUtils.validateToken(""))
    }

    // ── Username ───────────────────────────────────────────────────────────────

    @Test
    fun `getUsernameFromToken devolve username correcto para passenger`() {
        val token = TestTokenHelper.passengerToken(username = "ana.silva")
        assertEquals("ana.silva", jwtUtils.getUsernameFromToken(token))
    }

    @Test
    fun `getUsernameFromToken devolve username correcto para admin`() {
        val token = TestTokenHelper.airportAdminToken(username = "admin.test")
        assertEquals("admin.test", jwtUtils.getUsernameFromToken(token))
    }

    // ── Roles ──────────────────────────────────────────────────────────────────

    @Test
    fun `getRolesFromToken devolve PASSENGER`() {
        assertEquals(listOf("PASSENGER"), jwtUtils.getRolesFromToken(TestTokenHelper.passengerToken()))
    }

    @Test
    fun `getRolesFromToken devolve AIRLINE_REP`() {
        assertEquals(listOf("AIRLINE_REP"), jwtUtils.getRolesFromToken(TestTokenHelper.airlineRepToken()))
    }

    @Test
    fun `getRolesFromToken devolve CHECKIN_AGENT`() {
        assertEquals(listOf("CHECKIN_AGENT"), jwtUtils.getRolesFromToken(TestTokenHelper.checkinAgentToken()))
    }

    @Test
    fun `getRolesFromToken devolve AIRPORT_ADMIN`() {
        assertEquals(listOf("AIRPORT_ADMIN"), jwtUtils.getRolesFromToken(TestTokenHelper.airportAdminToken()))
    }

    // ── passengerId ────────────────────────────────────────────────────────────

    @Test
    fun `getPassengerIdFromToken devolve passengerId correcto`() {
        val token = TestTokenHelper.passengerToken(passengerId = 42L)
        assertEquals(42L, jwtUtils.getPassengerIdFromToken(token))
    }

    @Test
    fun `getPassengerIdFromToken devolve null quando claim nao existe`() {
        assertNull(jwtUtils.getPassengerIdFromToken(TestTokenHelper.checkinAgentToken()))
    }

    // ── airlineId ──────────────────────────────────────────────────────────────

    @Test
    fun `getAirlineIdFromToken devolve airlineId correcto`() {
        val token = TestTokenHelper.airlineRepToken(airlineId = 7L)
        assertEquals(7L, jwtUtils.getAirlineIdFromToken(token))
    }

    @Test
    fun `getAirlineIdFromToken devolve null quando claim nao existe`() {
        assertNull(jwtUtils.getAirlineIdFromToken(TestTokenHelper.passengerToken()))
    }
}
