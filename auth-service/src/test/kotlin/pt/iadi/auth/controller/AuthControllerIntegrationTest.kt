package pt.iadi.auth.controller

import com.fasterxml.jackson.databind.ObjectMapper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.auth.domain.AppUser
import pt.iadi.auth.dto.OauthLoginRequest
import pt.iadi.auth.dto.StaffLoginRequest
import pt.iadi.auth.dto.UpdateAppUserRequest
import pt.iadi.auth.repository.AuthRepository

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // so every test is rollback
class AuthControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var authRepository: AuthRepository

    @Autowired
    lateinit var passwordEncoder: PasswordEncoder

    @Autowired
    lateinit var objectMapper: ObjectMapper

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
    fun `staff login with valid credentials returns token and user info`() {
        val request = StaffLoginRequest(username = "staff_user", password = rawPassword)

        mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(staffUser.id))
            .andExpect(jsonPath("$.username").value("staff_user"))
            .andExpect(jsonPath("$.role").value("AIRPORT_ADMIN"))
            .andExpect(jsonPath("$.token").isNotEmpty)
    }

    @Test
    fun `staff login with unknown username returns not found`() {
        val request = StaffLoginRequest(username = "unknown_user", password = rawPassword)

        mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Username unknown_user not found"))
    }

    @Test
    fun `staff login with wrong password returns unauthorized`() {
        val request = StaffLoginRequest(username = "staff_user", password = "wrong_password")

        mvc.perform(
            post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
            .andExpect(jsonPath("$.message").value("Invalid username or password"))
    }

    @Test
    fun `passenger auth with existing oauth id returns existing user with token`() {
        val request = OauthLoginRequest(oauthId = "oauth-id-123", username = "passenger_oauth")

        mvc.perform(
            post("/api/auth/login/oauth2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(passengerUser.id))
            .andExpect(jsonPath("$.username").value("passenger_oauth"))
            .andExpect(jsonPath("$.role").value("PASSENGER"))
            .andExpect(jsonPath("$.token").isNotEmpty)
    }

    @Test
    fun `passenger auth with new oauth id creates new user and returns token`() {
        val request = OauthLoginRequest(oauthId = "new-oauth-id-999", username = "new_passenger")

        mvc.perform(
            post("/api/auth/login/oauth2")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.username").value("new_passenger"))
            .andExpect(jsonPath("$.role").value("PASSENGER"))
            .andExpect(jsonPath("$.token").isNotEmpty)
    }

    @Test
    fun `update app user with passenger id for existing user returns no content`() {
        val request = UpdateAppUserRequest(passengerId = 42L)

        mvc.perform(
            patch("/api/auth/users/{id}", staffUser.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNoContent)
    }

    @Test
    fun `update app user with airline id for existing user returns no content`() {
        val request = UpdateAppUserRequest(airlineId = 10L)

        mvc.perform(
            patch("/api/auth/users/{id}", staffUser.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNoContent)
    }

    @Test
    @WithMockUser(roles = ["STAFF"])
    fun `update app user with both ids for existing user returns no content`() {
        val request = UpdateAppUserRequest(passengerId = 42L, airlineId = 10L)

        mvc.perform(
            patch("/api/auth/users/{id}", staffUser.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNoContent)
    }

    @Test
    @WithMockUser(roles = ["STAFF"])
    fun `update app user for unknown user returns not found`() {
        val request = UpdateAppUserRequest(passengerId = 42L)

        mvc.perform(
            patch("/api/auth/users/{id}", 999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("User 999 not found"))
    }
}