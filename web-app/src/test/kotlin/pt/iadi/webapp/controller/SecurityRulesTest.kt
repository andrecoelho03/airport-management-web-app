package pt.iadi.webapp.controller

import jakarta.servlet.http.Cookie
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import pt.iadi.webapp.TestTokenHelper
import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.client.PassengerClient


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityRulesTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    // ── Rotas públicas ─────────────────────────────────────────────────────────

    @Test
    fun `GET login e acessivel sem autenticacao`() {
        mockMvc.perform(get("/login"))
            .andExpect(status().isOk)
    }

    @Test
    fun `GET homepage e acessivel sem autenticacao`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk)
    }

    // ── Sem token → redireciona para login ────────────────────────────────────
    // (Testa o comportamento do SecurityFilterChain sem qualquer autenticação)

    @Test
    fun `GET bookings sem token redireciona para login`() {
        mockMvc.perform(get("/web/bookings"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/login"))
    }

    @Test
    fun `GET flights sem token redireciona para login`() {
        mockMvc.perform(get("/web/flights"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/login"))
    }

    @Test
    fun `GET passengers sem token redireciona para login`() {
        mockMvc.perform(get("/web/passengers"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/login"))
    }

    @Test
    fun `GET journeys sem token redireciona para login`() {
        mockMvc.perform(get("/web/journeys"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/login"))
    }

    // ── Token JWT expirado → JwtCookieFilter não autentica ────────────────────
    // (Estes testes usam cookies reais para validar o JwtCookieFilter directamente)

    @Test
    fun `GET bookings com token expirado redireciona para login`() {
        mockMvc.perform(
            get("/web/bookings")
                .cookie(Cookie("AUTH_TOKEN", TestTokenHelper.expiredToken()))
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/login"))
    }

    // ── RBAC via @WithMockUser (contorna o filtro, testa apenas as regras de acesso) ──

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `PASSENGER nao acede a criar voo (GET flights-new)`() {
        mockMvc.perform(get("/web/flights/new"))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `PASSENGER nao acede a lista de passageiros`() {
        mockMvc.perform(get("/web/passengers"))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `PASSENGER nao acede a detalhe de passageiro`() {
        mockMvc.perform(get("/web/passengers/1"))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `PASSENGER nao acede a editar estado do voo`() {
        mockMvc.perform(get("/web/flights/1/edit"))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `CHECKIN_AGENT nao acede a editar estado do voo`() {
        mockMvc.perform(get("/web/flights/1/edit"))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(username = "rep1", roles = ["AIRLINE_REP"])
    fun `AIRLINE_REP acede a pagina de criar voo`() {
        mockMvc.perform(get("/web/flights/new"))
            .andExpect(status().isOk)
    }
}
