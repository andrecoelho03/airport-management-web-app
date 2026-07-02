package pt.iadi.auth.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import pt.iadi.auth.domain.AppUser
import pt.iadi.auth.dto.OauthLoginRequest
import pt.iadi.auth.dto.StaffLoginRequest
import pt.iadi.auth.dto.UpdateAppUserRequest
import pt.iadi.auth.exception.WrongPasswordException
import pt.iadi.auth.repository.AuthRepository

@SpringBootTest
@ActiveProfiles("test")
@Transactional // so every test is rollback
class AuthServiceIntegrationTest {

    @Autowired
    lateinit var authService: AuthService

    @Autowired
    lateinit var authRepository: AuthRepository

    @Autowired
    lateinit var passwordEncoder: PasswordEncoder

    private lateinit var staffUser: AppUser
    private lateinit var passengerUser: AppUser

    private val rawPassword = "secret123"

    @BeforeEach
    fun setup() {
        staffUser = authRepository.save(
            AppUser(
                username = "staff_user",
                password = passwordEncoder.encode(rawPassword),
                oauthId = null,
                role = "AIRPORT_ADMIN",
                passengerId = null,
                airlineId = 1L
            )
        )

        passengerUser = authRepository.save(
            AppUser(
                username = "passenger_oauth",
                password = null,
                oauthId = "oauth-id-123",
                role = "PASSENGER",
                passengerId = null,
                airlineId = null
            )
        )
    }

    @Test
    fun `staffLogin returns auth response when credentials are valid`() {
        val request = StaffLoginRequest(username = "staff_user", password = rawPassword)

        val result = authService.staffLogin(request)

        assertNotNull(result)
        assertEquals(staffUser.id, result.id)
        assertEquals("staff_user", result.username)
        assertEquals("AIRPORT_ADMIN", result.role)
        assertNotNull(result.token)
    }

    @Test
    fun `staffLogin throws exception when username not found`() {
        val request = StaffLoginRequest(username = "unknown_user", password = rawPassword)

        assertThrows<NoSuchElementException> {
            authService.staffLogin(request)
        }
    }

    @Test
    fun `staffLogin throws exception when password is wrong`() {
        val request = StaffLoginRequest(username = "staff_user", password = "wrong_password")

        assertThrows<WrongPasswordException> {
            authService.staffLogin(request)
        }
    }
    @Test
    fun `passengerAuth returns existing user when oauth id already exists`() {
        val request = OauthLoginRequest(oauthId = "oauth-id-123", username = "passenger_oauth")

        val result = authService.passengerAuth(request)

        assertNotNull(result)
        assertEquals(passengerUser.id, result.id)
        assertEquals("passenger_oauth", result.username)
        assertEquals("PASSENGER", result.role)
        assertNotNull(result.token)
    }

    @Test
    fun `passengerAuth creates new user when oauth id does not exist`() {
        val request = OauthLoginRequest(oauthId = "new-oauth-id-999", username = "new_passenger")

        val result = authService.passengerAuth(request)

        assertNotNull(result)
        assertEquals("new_passenger", result.username)
        assertEquals("PASSENGER", result.role)
        assertNotNull(result.token)
        assertNotNull(result.id)
    }

    @Test
    fun `passengerAuth persists new user to repository`() {
        val request = OauthLoginRequest(oauthId = "new-oauth-id-999", username = "new_passenger")

        authService.passengerAuth(request)

        val saved = authRepository.findByOauthId("new-oauth-id-999")
        assertTrue(saved.isPresent)
        assertEquals("new_passenger", saved.get().username)
    }

    @Test
    fun `updateAppUser updates passenger id when provided`() {
        val request = UpdateAppUserRequest(passengerId = 42L)

        authService.updateAppUser(staffUser.id, request)

        val updated = authRepository.findById(staffUser.id).get()
        assertEquals(42L, updated.passengerId)
        assertEquals(1L, updated.airlineId) // unchanged
    }

    @Test
    fun `updateAppUser updates airline id when provided`() {
        val request = UpdateAppUserRequest(airlineId = 10L)

        authService.updateAppUser(staffUser.id, request)

        val updated = authRepository.findById(staffUser.id).get()
        assertEquals(10L, updated.airlineId)
        assertNull(updated.passengerId) // unchanged
    }

    @Test
    fun `updateAppUser updates both ids when both are provided`() {
        val request = UpdateAppUserRequest(passengerId = 42L, airlineId = 10L)

        authService.updateAppUser(staffUser.id, request)

        val updated = authRepository.findById(staffUser.id).get()
        assertEquals(42L, updated.passengerId)
        assertEquals(10L, updated.airlineId)
    }

    @Test
    fun `updateAppUser does not change fields when request has nulls`() {
        val request = UpdateAppUserRequest(passengerId = null, airlineId = null)

        authService.updateAppUser(staffUser.id, request)

        val updated = authRepository.findById(staffUser.id).get()
        assertNull(updated.passengerId)
        assertEquals(1L, updated.airlineId) // unchanged from setup
    }

    @Test
    fun `updateAppUser throws exception when user not found`() {
        val request = UpdateAppUserRequest(passengerId = 42L)

        assertThrows<NoSuchElementException> {
            authService.updateAppUser(999L, request)
        }
    }
}