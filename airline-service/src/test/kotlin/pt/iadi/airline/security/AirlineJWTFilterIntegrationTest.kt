package pt.iadi.airline.security

import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.airline.domain.Airline
import pt.iadi.airline.repository.AirlineRepository
import java.util.*

/**
 * Exercises the JWTRequestFilter code path by sending real Bearer tokens
 * instead of @WithMockUser, which bypasses the filter entirely.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AirlineJWTFilterIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var airlineRepository: AirlineRepository

    private val secret = "airport-management-jwt-secret-key-2026"
    private val key get() = Keys.hmacShaKeyFor(secret.toByteArray())

    private lateinit var airline: Airline

    @BeforeEach
    fun setup() {
        airline = airlineRepository.save(Airline(name = "Test Airways", iataCode = "TA"))
    }

    private fun jwt(subject: String, role: String, airlineId: Long? = null): String {
        val builder = Jwts.builder()
            .subject(subject)
            .claim("role", role)
            .issuedAt(Date())
            .expiration(Date(System.currentTimeMillis() + 3_600_000L))
            .signWith(key)
        if (airlineId != null) builder.claim("airlineId", airlineId)
        return builder.compact()
    }

    @Test
    fun `get airline with valid JWT returns 200`() {
        val token = jwt("passenger1", "PASSENGER")

        mvc.perform(
            get("/api/airlines/{id}", airline.id)
                .header("Authorization", "Bearer $token")
        ).andExpect(status().isOk)
    }

    @Test
    fun `get airline with invalid JWT returns 401`() {
        mvc.perform(
            get("/api/airlines/{id}", airline.id)
                .header("Authorization", "Bearer invalid.token.here")
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `get airline with no JWT returns 401`() {
        mvc.perform(
            get("/api/airlines/{id}", airline.id)
        ).andExpect(status().isUnauthorized)
    }

    @Test
    fun `get airline with JWT for AIRLINE_REP including airlineId returns 200`() {
        val token = jwt("rep1", "AIRLINE_REP", airlineId = 1L)

        mvc.perform(
            get("/api/airlines/{id}", airline.id)
                .header("Authorization", "Bearer $token")
        ).andExpect(status().isOk)
    }

    @Test
    fun `get airline with JWT missing Bearer prefix is ignored and returns 401`() {
        val token = jwt("passenger1", "PASSENGER")

        mvc.perform(
            get("/api/airlines/{id}", airline.id)
                .header("Authorization", token)  // no "Bearer " prefix
        ).andExpect(status().isUnauthorized)
    }
}
