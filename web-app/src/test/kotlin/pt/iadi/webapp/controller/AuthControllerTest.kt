package pt.iadi.webapp.controller

import org.junit.jupiter.api.Test
import org.mockito.BDDMockito.given
import org.mockito.BDDMockito.willThrow
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.TestTokenHelper
import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.LoginResponse
import pt.iadi.webapp.dto.StaffLoginRequest
import feign.FeignException
import feign.Request

/**
 * Testa o AuthController:
 *  - GET /login mostra o formulário
 *  - POST /login com credenciais válidas → redireciona e define cookie JWT
 *  - POST /login com credenciais inválidas → fica na página de login com erro
 *  - POST /login com campos vazios → fica na página de login (validação)
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    // ── GET /login ─────────────────────────────────────────────────────────────

    @Test
    fun `GET login devolve pagina de login com status 200`() {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
            .andExpect(model().attributeExists("loginForm"))
    }

    @Test
    fun `GET login com parametro logout devolve pagina de login`() {
        mockMvc.perform(get("/login").param("logout", ""))
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
    }

    // ── POST /login ────────────────────────────────────────────────────────────

    @Test
    fun `POST login com credenciais validas redireciona para home e define cookie`() {
        val fakeToken = TestTokenHelper.airportAdminToken()
        val loginResponse = LoginResponse(
            id = 1L,
            username = "admin1",
            role = "AIRPORT_ADMIN",
            passengerId = null,
            airlineId = null,
            token = fakeToken
        )
        given(authClient.loginStaff(StaffLoginRequest("admin1", "password123")))
            .willReturn(loginResponse)

        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin1")
                .param("password", "password123")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/"))
            .andExpect(cookie().exists("AUTH_TOKEN"))
    }

    @Test
    fun `POST login com credenciais invalidas fica na pagina de login`() {
        val req = Request.create(Request.HttpMethod.POST, "http://localhost", mapOf(), null, Charsets.UTF_8, null)
        given(authClient.loginStaff(StaffLoginRequest("wrong", "wrong")))
            .willThrow(FeignException.Unauthorized("Unauthorized", req, null, mapOf()))

        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "wrong")
                .param("password", "wrong")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
    }

    @Test
    fun `POST login com username vazio falha validacao e fica na pagina de login`() {
        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "")
                .param("password", "somepassword")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
    }

    @Test
    fun `POST login com password vazia falha validacao e fica na pagina de login`() {
        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin1")
                .param("password", "")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
    }

    @Test
    fun `POST login quando servico indisponivel fica na pagina de login`() {
        val req = Request.create(Request.HttpMethod.POST, "http://localhost", mapOf(), null, Charsets.UTF_8, null)
        given(authClient.loginStaff(StaffLoginRequest("admin1", "pass")))
            .willThrow(FeignException.InternalServerError("Service unavailable", req, null, mapOf()))

        mockMvc.perform(
            post("/login")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("username", "admin1")
                .param("password", "pass")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("auth/login"))
    }
}
