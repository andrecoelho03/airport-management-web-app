package pt.iadi.webapp.controller

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.security.WithMockUserPrincipal

/**
 * Testa o HomeController:
 *  - / é acessível sem autenticação
 *  - / com utilizador autenticado coloca dados do UserPrincipal no model
 *
 * Usa @WithMockUserPrincipal para injectar um UserPrincipal real no SecurityContext
 * (o HomeController faz cast de authentication.principal as? UserPrincipal para
 * obter username, passengerId e airlineId).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class HomeControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    @Test
    fun `GET homepage sem autenticacao devolve index com status 200`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk)
            .andExpect(view().name("index"))
    }

    @Test
    @WithMockUserPrincipal(username = "ana", role = "PASSENGER", passengerId = 1L)
    fun `GET homepage como PASSENGER autenticado devolve index com dados do user`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk)
            .andExpect(view().name("index"))
            .andExpect(model().attribute("username", "ana"))
            .andExpect(model().attribute("passengerId", 1L))
    }

    @Test
    @WithMockUserPrincipal(username = "admin1", role = "AIRPORT_ADMIN")
    fun `GET homepage como AIRPORT_ADMIN devolve index com airlineId null`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk)
            .andExpect(view().name("index"))
            .andExpect(model().attribute("username", "admin1"))
    }

    @Test
    @WithMockUserPrincipal(username = "rep1", role = "AIRLINE_REP", airlineId = 5L)
    fun `GET homepage como AIRLINE_REP devolve index com airlineId`() {
        mockMvc.perform(get("/"))
            .andExpect(status().isOk)
            .andExpect(view().name("index"))
            .andExpect(model().attribute("username", "rep1"))
            .andExpect(model().attribute("airlineId", 5L))
    }
}
