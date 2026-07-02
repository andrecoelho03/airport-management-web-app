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
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.*
import pt.iadi.webapp.client.AirlineClient
import pt.iadi.webapp.client.AuthClient
import pt.iadi.webapp.client.BookingClient
import pt.iadi.webapp.client.FlightClient
import pt.iadi.webapp.client.JourneyClient
import pt.iadi.webapp.client.PassengerClient
import pt.iadi.webapp.dto.PassengerResponse
import pt.iadi.webapp.dto.TravelDocumentResponse
import pt.iadi.webapp.security.WithMockUserPrincipal

/**
 * Testa o ProfileWebController:
 *  - GET /profile (apenas PASSENGER)
 *  - GET /profile/travel-documents/new
 *  - POST /profile/travel-documents
 *  - RBAC: staff não acede ao perfil de passenger
 *
 * Usa @WithMockUserPrincipal para injectar um UserPrincipal real no SecurityContext,
 * pois o ProfileWebController faz cast de authentication.principal as UserPrincipal
 * (sem safe-cast) para obter o passengerId.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProfileWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    private val samplePassenger = PassengerResponse(
        id = 1L, email = "ana@email.com", name = "Ana Silva",
        travelDocuments = listOf(
            TravelDocumentResponse(id = 1L, type = "PASSPORT", issueCountry = "PT", documentNumber = "A123456")
        )
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> any(): T {
        org.mockito.ArgumentMatchers.any<T>()
        return null as T
    }

    private fun dummyRequest() =
        Request.create(Request.HttpMethod.GET, "http://localhost", mapOf(), null, Charsets.UTF_8, null)

    // ── GET /profile ───────────────────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET profile como PASSENGER com passengerId devolve perfil`() {
        given(passengerClient.getPassengerById(1L)).willReturn(samplePassenger)

        mockMvc.perform(get("/web/profile"))
            .andExpect(status().isOk)
            .andExpect(view().name("profile/detail"))
            .andExpect(model().attributeExists("passenger"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET profile quando passenger nao encontrado no servico devolve detalhe com erro`() {
        given(passengerClient.getPassengerById(1L))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/profile"))
            .andExpect(status().isOk)
            .andExpect(view().name("profile/detail"))
            .andExpect(model().attributeExists("error"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET profile quando feign falha genericamente devolve detalhe com erro`() {
        given(passengerClient.getPassengerById(1L))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/profile"))
            .andExpect(status().isOk)
            .andExpect(view().name("profile/detail"))
            .andExpect(model().attributeExists("error"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET profile como CHECKIN_AGENT e negado pelo PreAuthorize (GlobalExceptionHandler devolve error-403)`() {
        // @PreAuthorize lança AccessDeniedException → GlobalExceptionHandler → view error/403
        mockMvc.perform(get("/web/profile"))
            .andExpect(status().isOk)
            .andExpect(view().name("error/403"))
    }

    @Test
    @WithMockUser(username = "admin1", roles = ["AIRPORT_ADMIN"])
    fun `GET profile como AIRPORT_ADMIN e negado pelo PreAuthorize (GlobalExceptionHandler devolve error-403)`() {
        mockMvc.perform(get("/web/profile"))
            .andExpect(status().isOk)
            .andExpect(view().name("error/403"))
    }

    // ── GET /profile/travel-documents/new ─────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET travel-documents new como PASSENGER devolve formulario`() {
        mockMvc.perform(get("/web/profile/travel-documents/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("profile/travel-document-form"))
    }

    // ── POST /profile/travel-documents ────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST travel-documents adiciona documento e redireciona`() {
        given(passengerClient.addTravelDocument(anyLong(), any()))
            .willReturn(TravelDocumentResponse(id = 2L, type = "PASSPORT", issueCountry = "PT", documentNumber = "B654321"))

        mockMvc.perform(
            post("/web/profile/travel-documents")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("type", "passport")
                .param("issueCountry", "pt")
                .param("documentNumber", "B654321")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrlPattern("/web/profile*"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST travel-documents quando feign falha fica no formulario com erro`() {
        given(passengerClient.addTravelDocument(anyLong(), any()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(
            post("/web/profile/travel-documents")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("type", "passport")
                .param("issueCountry", "pt")
                .param("documentNumber", "C999999")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("profile/travel-document-form"))
            .andExpect(model().attributeExists("error"))
    }
}
