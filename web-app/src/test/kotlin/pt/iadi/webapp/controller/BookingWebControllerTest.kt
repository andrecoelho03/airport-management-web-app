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
import pt.iadi.webapp.dto.BookingResponse
import pt.iadi.webapp.dto.TicketResponse
import pt.iadi.webapp.security.WithMockUserPrincipal

/**
 * Testa o BookingWebController:
 *   lista (com MBAC: passenger só vê as suas)
 *   detalhe (com MBAC: passenger só acede se for dono ou tiver ticket)
 *   formulário de nova booking
 *   criação de booking (MBAC: passengerId forçado pelo principal)
 *   formulário de novo ticket
 *   adição de ticket
 *   cancelamento (MBAC: passenger só cancela as suas)
 *   formulário de check-in
 *   actualização de ticket (check-in)
 *
 * Usa @WithMockUserPrincipal para passenger (o controlador faz cast para UserPrincipal
 * e usa passengerId para MBAC) e @WithMockUser para staff (sem necessidade de UserPrincipal).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingWebControllerTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean lateinit var authClient: AuthClient
    @MockitoBean lateinit var flightClient: FlightClient
    @MockitoBean lateinit var bookingClient: BookingClient
    @MockitoBean lateinit var passengerClient: PassengerClient
    @MockitoBean lateinit var journeyClient: JourneyClient
    @MockitoBean lateinit var airlineClient: AirlineClient

    private val sampleTicket = TicketResponse(
        id = 10L, seat = "12A", travelClass = "ECONOMY",
        price = 150.0, passengerId = 1L, bookingId = 1L
    )

    private val sampleBooking = BookingResponse(
        id = 1L, status = "CONFIRMED", bookingReference = "REF001",
        passengerId = 1L, flightId = 1L,
        tickets = listOf(sampleTicket)
    )

    @Suppress("UNCHECKED_CAST")
    private fun <T> any(): T {
        org.mockito.ArgumentMatchers.any<T>()
        return null as T
    }

    private fun dummyRequest() =
        Request.create(Request.HttpMethod.GET, "http://localhost", mapOf(), null, Charsets.UTF_8, null)

    // ── GET /bookings ──────────────────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings como PASSENGER lista as suas bookings (MBAC)`() {
        given(bookingClient.listBookings(any())).willReturn(listOf(sampleBooking))

        mockMvc.perform(get("/web/bookings"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/list"))
            .andExpect(model().attributeExists("bookings"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET bookings como CHECKIN_AGENT lista todas as bookings`() {
        given(bookingClient.listBookings(any())).willReturn(listOf(sampleBooking))

        mockMvc.perform(get("/web/bookings"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/list"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings quando feign falha devolve lista vazia com erro`() {
        given(bookingClient.listBookings(any()))
            .willThrow(FeignException.InternalServerError("error", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/bookings"))
            .andExpect(status().isOk)
            .andExpect(model().attributeExists("error"))
    }

    // ── GET /bookings/{id} ─────────────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings id como PASSENGER dono devolve detalhe`() {
        given(bookingClient.getBooking(1L)).willReturn(sampleBooking) 

        mockMvc.perform(get("/web/bookings/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/detail"))
            .andExpect(model().attributeExists("booking"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings id como PASSENGER com ticket devolve detalhe`() {
        // Booking cujo dono é o passageiro 2, mas passageiro 1 tem ticket
        val otherBooking = sampleBooking.copy(passengerId = 2L)
        given(bookingClient.getBooking(1L)).willReturn(otherBooking)

        mockMvc.perform(get("/web/bookings/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/detail"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings id como PASSENGER sem acesso devolve 403`() {
        val otherBooking = sampleBooking.copy(
            passengerId = 2L,
            tickets = emptyList() 
        )
        given(bookingClient.getBooking(1L)).willReturn(otherBooking)

        mockMvc.perform(get("/web/bookings/1"))
            .andExpect(status().isOk) // GlobalExceptionHandler devolve view error/403 com HTTP 200
            .andExpect(view().name("error/403"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET bookings id como CHECKIN_AGENT acede a qualquer booking`() {
        val otherBooking = sampleBooking.copy(passengerId = 99L, tickets = emptyList())
        given(bookingClient.getBooking(1L)).willReturn(otherBooking)

        mockMvc.perform(get("/web/bookings/1"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/detail"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings id quando nao existe devolve detalhe com erro`() {
        given(bookingClient.getBooking(99L))
            .willThrow(FeignException.NotFound("not found", dummyRequest(), null, mapOf()))

        mockMvc.perform(get("/web/bookings/99"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/detail"))
            .andExpect(model().attributeExists("error"))
    }

    // ── GET /bookings/new ──────────────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET bookings new como PASSENGER devolve formulario pre-preenchido`() {
        mockMvc.perform(get("/web/bookings/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/form"))
            .andExpect(model().attributeExists("bookingForm"))
    }

    // ── POST /bookings ─────────────────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST bookings como PASSENGER cria booking com passengerId do principal e redireciona`() {
        given(bookingClient.createBooking(any())).willReturn(sampleBooking)

        mockMvc.perform(
            post("/web/bookings")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("flightId", "1")
                .param("passengerId", "999") // deve ser ignorado, forçado pelo principal (passengerId=1)
                .param("travelClass", "ECONOMY")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/bookings/1"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST bookings com dados invalidos fica no formulario`() {
        mockMvc.perform(
            post("/web/bookings")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                // travelClass em falta, falha a validação @NotBlank
                .param("flightId", "1")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/form"))
    }

    // ── POST /bookings/{id}/cancel ─────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST cancel como PASSENGER dono cancela booking e redireciona`() {
        given(bookingClient.getBooking(1L)).willReturn(sampleBooking)
        given(bookingClient.cancelBooking(1L)).willReturn(sampleBooking.copy(status = "CANCELLED"))

        mockMvc.perform(post("/web/bookings/1/cancel"))
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/bookings/1"))
    }

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST cancel como PASSENGER nao dono devolve 403`() {
        val otherBooking = sampleBooking.copy(passengerId = 2L)
        given(bookingClient.getBooking(1L)).willReturn(otherBooking)

        mockMvc.perform(post("/web/bookings/1/cancel"))
            .andExpect(status().isOk)
            .andExpect(view().name("error/403"))
    }

    // ── GET /bookings/{id}/tickets/new ─────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `GET tickets new devolve formulario de ticket`() {
        given(bookingClient.getBooking(1L)).willReturn(sampleBooking)

        mockMvc.perform(get("/web/bookings/1/tickets/new"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/ticket-form"))
            .andExpect(model().attributeExists("booking"))
            .andExpect(model().attributeExists("addTicketsForm"))
    }

    // ── POST /bookings/{id}/tickets ────────────────────────────────────────────

    @Test
    @WithMockUserPrincipal(username = "passenger1", role = "PASSENGER", passengerId = 1L)
    fun `POST tickets adiciona ticket e redireciona`() {
        given(bookingClient.addTicketsToBooking(anyLong(), any())).willReturn(sampleBooking)

        mockMvc.perform(
            post("/web/bookings/1/tickets")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("tickets[0].passengerId", "1")
                .param("tickets[0].travelClass", "ECONOMY")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/bookings/1"))
    }

    // ── GET /bookings/{id}/tickets/{ticketId}/edit ─────────────────────────────

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `GET checkin edit como CHECKIN_AGENT devolve formulario de check-in`() {
        given(bookingClient.getBooking(1L)).willReturn(sampleBooking)

        mockMvc.perform(get("/web/bookings/1/tickets/10/edit"))
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/checkin-form"))
            .andExpect(model().attributeExists("booking"))
            .andExpect(model().attributeExists("ticket"))
            .andExpect(model().attributeExists("checkinForm"))
    }

    // ── PATCH /bookings/{id}/tickets/{ticketId} ────────────────────────────────

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `PATCH ticket como CHECKIN_AGENT faz check-in e redireciona`() {
        given(bookingClient.updateTicket(anyLong(), anyLong(), any())).willReturn(sampleTicket)

        mockMvc.perform(
            patch("/web/bookings/1/tickets/10")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("seat", "14B")
                .param("travelClass", "ECONOMY")
        )
            .andExpect(status().is3xxRedirection)
            .andExpect(redirectedUrl("/web/bookings/1"))
    }

    @Test
    @WithMockUser(username = "agent1", roles = ["CHECKIN_AGENT"])
    fun `PATCH ticket com seat vazio fica no formulario (validacao)`() {
        mockMvc.perform(
            patch("/web/bookings/1/tickets/10")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .param("seat", "")
                .param("travelClass", "ECONOMY")
        )
            .andExpect(status().isOk)
            .andExpect(view().name("bookings/checkin-form"))
    }
}
