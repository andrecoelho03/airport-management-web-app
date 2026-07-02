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
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.FlightResponse
import java.time.LocalDateTime

/**
 * Testa o FlightWebController:
 *  - listagem e pesquisa de voos
 *  - detalhe de um voo
 *  - formulário de criação (apenas AIRLINE_REP / AIRPORT_ADMIN)
 *  - criação de voo
 *  - formulário de edição de estado (apenas AIRPORT_ADMIN)
 *  - actualização de estado
 *
 * A autenticação é injectada directamente no SecurityContext via @WithMockUser,
 * contornando o JwtCookieFilter
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FlightWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    private val now = LocalDateTime.now()

    private val sampleFlight = FlightResponse(
        id = 1L,
        flightNumber = "TP001",
        route = "LIS-MAD",
        origin = "LIS",
        destination = "MAD",
        status = "SCHEDULED",
        dateOfOperation = now,
        airlineId = 1L,
        aircraftTypeId = 1L,
        scheduleDeparture = now.plusHours(2),
        scheduleArrival = now.plusHours(3),
        operationDays = 0
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> any(): T {
        org.mockito.ArgumentMatchers.any<T>()
        return null as T
    }

    private fun dummyRequest() =
        Request.create(Request.HttpMethod.GET, "http://localhost", mapOf(), null, Charsets.UTF_8, null)

    // ── GET /flights ───────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET flights com passenger autenticado devolve lista de voos`() {
        given(flightClient.listFlights(any())).willReturn(listOf(sampleFlight))

        mockMvc.perform(get("/web/flights"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/list"))
            .andExpect(model().attributeExists("flights"))
            .andExpect(model().attributeExists("filter"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET flights com filtro origin devolve lista filtrada`() {
        given(flightClient.listFlights(any())).willReturn(listOf(sampleFlight))

        mockMvc.perform(get("/web/flights").param("origin", "LIS"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/list"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET flights quando feign falha devolve lista vazia com erro no model`() {
        given(flightClient.listFlights(any()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/flights"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/list"))
            .andExpect(model().attributeExists("error"))
    }

    // ── GET /flights/{id} ──────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET flights id devolve detalhe do voo`() {
        given(flightClient.getFlightById(1L)).willReturn(sampleFlight)

        mockMvc.perform(get("/web/flights/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/detail"))
            .andExpect(model().attributeExists("flight"))
    }

    @Test
    @WithMockUser(username = "passenger1", roles = ["PASSENGER"])
    fun `GET flights id quando nao existe devolve detalhe com erro`() {
        given(flightClient.getFlightById(99L))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/flights/99"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/detail"))
            .andExpect(model().attributeExists("error"))
    }

    // ── GET /flights/new ───────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "rep1", roles = ["AIRLINE_REP"])
    fun `GET flights new como AIRLINE_REP devolve formulario de criacao`() {
        mockMvc.perform(get("/web/flights/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/form"))
            .andExpect(model().attributeExists("flightForm"))
    }

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `GET flights new como AIRPORT_ADMIN devolve formulario de criacao`() {
        mockMvc.perform(get("/web/flights/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/form"))
    }

    // ── POST /flights ──────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "rep1", roles = ["AIRLINE_REP"])
    fun `POST flights com dados validos como AIRLINE_REP cria voo e redireciona`() {
        given(flightClient.createFlight(any())).willReturn(sampleFlight)

        mockMvc.perform(
            post("/web/flights")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("flightNumber", "TP001")
                .param("route", "LIS-MAD")
                .param("origin", "LIS")
                .param("destination", "MAD")
                .param("airlineId", "1")
                .param("aircraftTypeId", "1")
                .param("scheduleDeparture", "2026-06-01T10:00")
                .param("scheduleArrival", "2026-06-01T11:30")
                .param("operationDays", "0")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/flights/1"))
    }

    @Test
    @WithMockUser(username = "rep1", roles = ["AIRLINE_REP"])
    fun `POST flights com campos em falta fica no formulario`() {
        mockMvc.perform(
            post("/web/flights")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("flightNumber", "TP001")
                // origin e destination em falta
        )
            .andExpect(status().isOk)
            .andExpect(view().name("flights/form"))
    }

    @Test
    @WithMockUser(username = "rep1", roles = ["AIRLINE_REP"])
    fun `POST flights quando feign falha fica no formulario com erro`() {
        given(flightClient.createFlight(any()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(
            post("/web/flights")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("flightNumber", "TP001")
                .param("route", "LIS-MAD")
                .param("origin", "LIS")
                .param("destination", "MAD")
                .param("airlineId", "1")
                .param("aircraftTypeId", "1")
                .param("scheduleDeparture", "2026-06-01T10:00")
                .param("scheduleArrival", "2026-06-01T11:30")
                .param("operationDays", "0")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("flights/form"))
    }

    // ── GET /flights/{id}/edit ─────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `GET flights id edit como AIRPORT_ADMIN devolve formulario de estado`() {
        given(flightClient.getFlightById(1L)).willReturn(sampleFlight)

        mockMvc.perform(get("/web/flights/1/edit"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/status-form"))
            .andExpect(model().attributeExists("flight"))
            .andExpect(model().attributeExists("flightStatusForm"))
    }

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `GET flights id edit quando voo nao existe devolve detalhe com erro`() {
        given(flightClient.getFlightById(99L))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/flights/99/edit"))
            .andExpect(status().isOk)
            .andExpect(view().name("flights/detail"))
            .andExpect(model().attributeExists("error"))
    }

    // ── PATCH /flights/{id} ────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `PATCH flights id como AIRPORT_ADMIN actualiza estado e redireciona`() {
        val updatedFlight = sampleFlight.copy(status = "ARRIVED")
        given(flightClient.updateFlightStatus(anyLong(), any())).willReturn(updatedFlight)

        mockMvc.perform(
            patch("/web/flights/1")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("status", "ARRIVED")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/flights/1"))
    }

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `PATCH flights id com status invalido fica no formulario`() {
        mockMvc.perform(
            patch("/web/flights/1")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("status", "ESTADO_INVALIDO")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("flights/status-form"))
    }
}
