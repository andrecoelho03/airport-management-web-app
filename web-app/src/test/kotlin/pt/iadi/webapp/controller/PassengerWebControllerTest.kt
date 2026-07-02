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
import pt.iadi.webapp.dto.PassengerResponse
import pt.iadi.webapp.dto.SearchPassengerFilter
import pt.iadi.webapp.dto.TravelDocumentResponse

/**
 * Testa o PassengerWebController:
 *  - listagem de passageiros (apenas CHECKIN_AGENT / AIRPORT_ADMIN)
 *  - detalhe de passageiro
 *  - erros (passageiro não encontrado, feign falha)
 *
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PassengerWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    private val sampleDoc = TravelDocumentResponse(
        id = 1L, type = "PASSPORT", issueCountry = "PT", documentNumber = "A123456"
    )
    private val samplePassenger = PassengerResponse(
        id = 1L, email = "ana@email.com", name = "Ana Silva",
        travelDocuments = listOf(sampleDoc)
    )

    private fun dummyRequest() =
        Request.create(Request.HttpMethod.GET, "http://localhost", mapOf(), null, Charsets.UTF_8, null)

    // ── GET /passengers ────────────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET passengers como CHECKIN_AGENT devolve lista de passageiros`() {
        given(passengerClient.searchPassengers(SearchPassengerFilter())).willReturn(listOf(samplePassenger))

        mockMvc.perform(get("/web/passengers"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/list"))
            .andExpect(model().attributeExists("passengers"))
    }

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `GET passengers como AIRPORT_ADMIN devolve lista de passageiros`() {
        given(passengerClient.searchPassengers(SearchPassengerFilter())).willReturn(listOf(samplePassenger))

        mockMvc.perform(get("/web/passengers"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/list"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET passengers quando feign falha devolve lista vazia com erro`() {
        given(passengerClient.searchPassengers(SearchPassengerFilter()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/passengers"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/list"))
            .andExpect(model().attributeExists("error"))
    }

    // ── GET /passengers/{id} ───────────────────────────────────────────────────

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET passengers id como CHECKIN_AGENT devolve detalhe`() {
        given(passengerClient.getPassengerById(1L)).willReturn(samplePassenger)

        mockMvc.perform(get("/web/passengers/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/detail"))
            .andExpect(model().attributeExists("passenger"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET passengers id quando nao existe devolve detalhe com erro`() {
        given(passengerClient.getPassengerById(anyLong()))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/passengers/99"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/detail"))
            .andExpect(model().attributeExists("error"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET passengers id quando feign falha genericamente devolve detalhe com erro`() {
        given(passengerClient.getPassengerById(anyLong()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/passengers/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("passengers/detail"))
            .andExpect(model().attributeExists("error"))
    }
}
