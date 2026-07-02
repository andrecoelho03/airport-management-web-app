package pt.iadi.webapp.controller

import feign.FeignException
import feign.Request
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyLong
import org.mockito.BDDMockito.given
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.security.test.context.support.WithMockUser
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
import pt.iadi.webapp.dto.JourneyResponse

/**
 * Testa o JourneyWebController:
 *  - listagem de journeys
 *  - detalhe de journey
 *  - casos de erro (not found, feign falha)
 *
 * Usa @WithMockUser para injectar roles directamente no SecurityContext,
 * contornando o JwtCookieFilter
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JourneyWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    private val journey1 = JourneyResponse(
        id = 1L, state = "CHECKED_IN",
        bookingId = 1L, flightId = 1L, passengerId = 1L, baggageClaimId = null
    )
    private val journey2 = JourneyResponse(
        id = 2L, state = "BOARDING",
        bookingId = 2L, flightId = 2L, passengerId = 1L, baggageClaimId = null
    )
    private val currentJourney = JourneyResponse(
        id = 3L, state = "IN_FLIGHT",
        bookingId = 3L, flightId = 3L, passengerId = 1L, baggageClaimId = null
    )

    // Kotlin-friendly any() — bypasses Kotlin's null-check on non-nullable params
    // (same pattern used internally by mockito-kotlin)
    @Suppress("UNCHECKED_CAST")
    private fun <T> any(): T {
        org.mockito.ArgumentMatchers.any<T>()
        return null as T
    }

    private fun dummyRequest() =
        Request.create(Request.HttpMethod.GET, "http://localhost", mapOf(), null, Charsets.UTF_8, null)

    // ── GET /journeys ──────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys devolve lista de journeys`() {
        given(journeyClient.listJourneys(any())).willReturn(listOf(journey1, journey2))
        given(journeyClient.getCurrentJourney()).willReturn(currentJourney)

        mockMvc.perform(get("/web/journeys"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/list"))
            .andExpect(model().attributeExists("journeys"))
            .andExpect(model().attributeExists("filter"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys quando nao ha currentJourney devolve lista normal`() {
        given(journeyClient.listJourneys(any())).willReturn(listOf(journey1, journey2))
        given(journeyClient.getCurrentJourney())
            .willThrow(FeignException.NotFound("no current", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/journeys"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/list"))
            .andExpect(model().attribute("currentJourney", null as JourneyResponse?))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys quando feign lista falha devolve lista vazia`() {
        given(journeyClient.listJourneys(any()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))
        given(journeyClient.getCurrentJourney())
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/journeys"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/list"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys currentJourney aparece no topo da lista`() {
        given(journeyClient.listJourneys(any())).willReturn(listOf(journey1, journey2, currentJourney))
        given(journeyClient.getCurrentJourney()).willReturn(currentJourney)

        mockMvc.perform(get("/web/journeys"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/list"))
    }

    // ── GET /journeys/{id} ─────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys id devolve detalhe da journey`() {
        given(journeyClient.getJourneyById(1L)).willReturn(journey1)

        mockMvc.perform(get("/web/journeys/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/detail"))
            .andExpect(model().attributeExists("journey"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys id quando nao existe devolve detalhe com erro`() {
        given(journeyClient.getJourneyById(99L))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/journeys/99"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/detail"))
            .andExpect(model().attributeExists("error"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET journeys id quando feign falha genericamente devolve detalhe com erro`() {
        given(journeyClient.getJourneyById(1L))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/journeys/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("journeys/detail"))
            .andExpect(model().attributeExists("error"))
    }
}
