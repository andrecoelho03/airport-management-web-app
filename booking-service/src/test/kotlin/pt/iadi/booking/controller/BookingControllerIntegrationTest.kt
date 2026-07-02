package pt.iadi.booking.controller

import com.fasterxml.jackson.databind.ObjectMapper
import feign.FeignException
import feign.Request
import feign.Request.HttpMethod
import org.hamcrest.Matchers
import org.junit.jupiter.api.Test
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.http.MediaType
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.booking.dto.*
import pt.iadi.booking.security.UserPrincipal
import pt.iadi.booking.service.BookingService
import java.time.LocalDateTime

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookingControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Autowired
    lateinit var bookingService: BookingService

    @MockitoBean
    lateinit var passengerFeignClient: PassengerFeignClient

    @MockitoBean
    lateinit var flightFeignClient: FlightFeignClient

    @MockitoBean
    lateinit var baggageFeignClient: BaggageFeignClient

    /** Builds a MockMvc authentication post-processor with a full UserPrincipal. */
    private fun mockAuth(passengerId: Long?, role: String) = authentication(
        UsernamePasswordAuthenticationToken(
            UserPrincipal("testuser", null, passengerId, listOf(SimpleGrantedAuthority("ROLE_$role"))),
            null,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
    )

    /** Stubs both external clients so a booking can be created without network calls. */
    private fun stubExternalClients(passengerId: Long = 1L, flightId: Long = 1L) {
        `when`(passengerFeignClient.getPassengerById(passengerId))
            .thenReturn(PassengerResponse(id = passengerId, email = "test@test.com"))
        `when`(flightFeignClient.getFlightById(flightId))
            .thenReturn(FlightResponse(
                id = flightId,
                flightNumber = "TP100",
                route = "LIS-OPO",
                origin = "LIS",
                destination = "OPO",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.now(),
                airlineId = 1L,
                aircraftTypeId = 1L
            ))
    }

    /** Creates a minimal FeignException for use in thenThrow stubs. */
    private fun feignException(status: Int = 404): FeignException {
        val request = Request.create(HttpMethod.GET, "/", emptyMap(), null, null, null)
        return FeignException.errorStatus("test", feign.Response.builder()
            .status(status)
            .reason("error")
            .request(request)
            .headers(emptyMap())
            .build())
    }

    /** Creates a booking directly via the service and returns its id. */
    private fun createBookingViaService(
        passengerId: Long = 1L,
        flightId: Long = 1L,
        travelClass: String = "ECONOMY"
    ): BookingResponse {
        stubExternalClients(passengerId, flightId)
        val request = CreateBookingRequest(passengerId = passengerId, flightId = flightId, travelClass = travelClass)
        val auth = UsernamePasswordAuthenticationToken(
            UserPrincipal("testuser", null, passengerId, listOf(SimpleGrantedAuthority("ROLE_PASSENGER"))),
            null,
            listOf(SimpleGrantedAuthority("ROLE_PASSENGER"))
        )
        val context = SecurityContextHolder.createEmptyContext()
        context.authentication = auth
        SecurityContextHolder.setContext(context)
        return try {
            bookingService.createBooking(request)
        } finally {
            SecurityContextHolder.clearContext()
        }
    }

    @Test
    fun `createBooking as PASSENGER returns 201 with booking reference`() {
        stubExternalClients()
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.bookingReference").isNotEmpty)
            .andExpect(jsonPath("$.status").value("BOOKED"))
    }

    @Test
    fun `createBooking as AIRPORT_ADMIN with explicit passengerId returns 201`() {
        stubExternalClients(passengerId = 5L)
        val request = CreateBookingRequest(passengerId = 5L, flightId = 1L, travelClass = "BUSINESS")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.status").value("BOOKED"))
    }

    @Test
    fun `createBooking as AIRPORT_ADMIN without passengerId returns 400`() {
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("AIRPORT_ADMIN must provide passengerId when creating bookings"))
    }

    @Test
    fun `createBooking returns 404 when passenger does not exist`() {
        `when`(passengerFeignClient.getPassengerById(1L)).thenThrow(feignException(404))
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Passenger ID 1 not found"))
    }

    @Test
    fun `createBooking returns 404 when flight does not exist`() {
        `when`(passengerFeignClient.getPassengerById(1L)).thenReturn(PassengerResponse(id = 1L, email = "test@test.com"))
        `when`(flightFeignClient.getFlightById(1L)).thenThrow(feignException(404))
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Flight ID 1 not found"))
    }

    @Test
    fun `createBooking with invalid travelClass returns 400`() {
        stubExternalClients()
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "PREMIUM_ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Invalid travel class"))
    }

    @Test
    fun `createBooking without authentication returns 401`() {
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `createBooking as CHECKIN_AGENT returns 403`() {
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        mvc.perform(
            post("/api/bookings")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `getBookingById as booking creator returns 200 with booking data`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(
            get("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(booking.id))
            .andExpect(jsonPath("$.bookingReference").value(booking.bookingReference))
    }

    @Test
    fun `getBookingById as PASSENGER with a ticket in booking returns 200`() {
        val booking = createBookingViaService(passengerId = 1L)

        // Add ticket for passenger 2
        stubExternalClients(passengerId = 2L)
        bookingService.addTicketsToBooking(booking.id, listOf(CreateTicketRequest(passengerId = 2L, travelClass = "ECONOMY")))

        mvc.perform(
            get("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 2L, role = "PASSENGER"))
        )
            .andExpect(status().isOk)
    }

    @Test
    fun `getBookingById as unrelated PASSENGER returns 403`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(
            get("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 99L, role = "PASSENGER"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `getBookingById as CHECKIN_AGENT returns 200`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(get("/api/bookings/{id}", booking.id))
            .andExpect(status().isOk)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `getBookingById returns 404 when booking does not exist`() {
        mvc.perform(get("/api/bookings/{id}", 9999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Booking ID 9999 not found"))
    }

    @Test
    fun `listBookings as PASSENGER returns only own bookings`() {
        createBookingViaService(passengerId = 1L)
        createBookingViaService(passengerId = 2L, flightId = 2L)

        mvc.perform(
            get("/api/bookings")
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[*].passengerId").value(Matchers.everyItem(Matchers.`is`(1))))
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `listBookings as AIRPORT_ADMIN returns all bookings`() {
        createBookingViaService(passengerId = 1L)
        createBookingViaService(passengerId = 2L, flightId = 2L)

        mvc.perform(get("/api/bookings"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.length()").value(Matchers.greaterThanOrEqualTo(2)))
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `listBookings as CHECKIN_AGENT returns 200`() {
        mvc.perform(get("/api/bookings"))
            .andExpect(status().isOk)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `listBookings filtered by status returns matching bookings`() {
        createBookingViaService(passengerId = 1L)

        mvc.perform(
            get("/api/bookings")
                .param("status", "BOOKED")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[*].status").value(Matchers.everyItem(Matchers.`is`("BOOKED"))))
    }

    @Test
    fun `listBookings without authentication returns 401`() {
        mvc.perform(get("/api/bookings"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `addTicketsToBooking as booking creator returns 201 with updated booking`() {
        val booking = createBookingViaService(passengerId = 1L)
        stubExternalClients(passengerId = 2L)

        val tickets = listOf(CreateTicketRequest(passengerId = 2L, travelClass = "BUSINESS"))

        mvc.perform(
            post("/api/bookings/{id}/tickets", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isCreated)
            .andExpect(jsonPath("$.tickets.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)))
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `addTicketsToBooking as AIRPORT_ADMIN returns 201`() {
        val booking = createBookingViaService(passengerId = 1L)
        stubExternalClients(passengerId = 3L)

        val tickets = listOf(CreateTicketRequest(passengerId = 3L, travelClass = "FIRST"))

        mvc.perform(
            post("/api/bookings/{id}/tickets", booking.id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isCreated)
    }

    @Test
    fun `addTicketsToBooking as non-creator PASSENGER returns 403`() {
        val booking = createBookingViaService(passengerId = 1L)
        val tickets = listOf(CreateTicketRequest(passengerId = 2L, travelClass = "ECONOMY"))

        mvc.perform(
            post("/api/bookings/{id}/tickets", booking.id)
                .with(mockAuth(passengerId = 2L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    fun `addTicketsToBooking with empty list returns 400`() {
        val booking = createBookingViaService(passengerId = 1L)
        val tickets = emptyList<CreateTicketRequest>()

        mvc.perform(
            post("/api/bookings/{id}/tickets", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("At least one ticket must be provided"))
    }

    @Test
    fun `addTicketsToBooking returns 404 when booking does not exist`() {
        stubExternalClients(passengerId = 1L)
        val tickets = listOf(CreateTicketRequest(passengerId = 1L, travelClass = "ECONOMY"))

        mvc.perform(
            post("/api/bookings/{id}/tickets", 9999L)
                .with(mockAuth(passengerId = 1L, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Booking ID 9999 not found"))
    }

    @Test
    fun `addTicketsToBooking returns 404 when ticket passenger does not exist`() {
        val booking = createBookingViaService(passengerId = 1L)
        `when`(passengerFeignClient.getPassengerById(99L)).thenThrow(feignException(404))

        val tickets = listOf(CreateTicketRequest(passengerId = 99L, travelClass = "ECONOMY"))

        mvc.perform(
            post("/api/bookings/{id}/tickets", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(tickets))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Passenger ID 99 not found"))
    }

    @Test
    fun `cancelBooking as booking creator returns 200 with CANCELLED status`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(
            delete("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("CANCELLED"))
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `cancelBooking as AIRPORT_ADMIN returns 200`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(delete("/api/bookings/{id}", booking.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("CANCELLED"))
    }

    @Test
    fun `cancelBooking as non-creator PASSENGER returns 403`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(
            delete("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 2L, role = "PASSENGER"))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `cancelBooking as CHECKIN_AGENT returns 403`() {
        val booking = createBookingViaService(passengerId = 1L)

        mvc.perform(delete("/api/bookings/{id}", booking.id))
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["AIRPORT_ADMIN"])
    fun `cancelBooking returns 404 when booking does not exist`() {
        mvc.perform(delete("/api/bookings/{id}", 9999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Booking ID 9999 not found"))
    }

    @Test
    fun `cancelBooking already cancelled returns 400`() {
        val booking = createBookingViaService(passengerId = 1L)
        bookingService.cancelBooking(booking.id)

        mvc.perform(
            delete("/api/bookings/{id}", booking.id)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Booking ID ${booking.id} is already cancelled"))
    }

    @Test
    fun `updateTickets as CHECKIN_AGENT assigns seat and creates baggage claim`() {
        val booking = createBookingViaService(passengerId = 1L)
        val ticketId = booking.tickets.first().id

        val baggageResponse = BaggageClaimResponse(id = 10L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L)
        `when`(baggageFeignClient.createBaggageClaim(
            CreateBaggageClaimRequest(passengerId = 1L, bookingId = booking.id, flightId = 1L)
        )).thenReturn(baggageResponse)

        val update = UpdateTicketRequest(seat = "14A", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, ticketId)
                .with(mockAuth(passengerId = null, role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.seat").value("14A"))
    }

    @Test
    fun `updateTickets as AIRPORT_ADMIN returns 200`() {
        val booking = createBookingViaService(passengerId = 1L)
        val ticketId = booking.tickets.first().id

        `when`(baggageFeignClient.createBaggageClaim(
            CreateBaggageClaimRequest(passengerId = 1L, bookingId = booking.id, flightId = 1L)
        )).thenReturn(BaggageClaimResponse(id = 20L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L))

        val update = UpdateTicketRequest(seat = "5B", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, ticketId)
                .with(mockAuth(passengerId = null, role = "AIRPORT_ADMIN"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.seat").value("5B"))
    }

    @Test
    fun `updateTickets as PASSENGER returns 403`() {
        val booking = createBookingViaService(passengerId = 1L)
        val ticketId = booking.tickets.first().id
        val update = UpdateTicketRequest(seat = "3C", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, ticketId)
                .with(mockAuth(passengerId = 1L, role = "PASSENGER"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isForbidden)
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `updateTickets returns 404 when booking does not exist`() {
        val update = UpdateTicketRequest(seat = "1A", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", 9999L, 1L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Booking ID 9999 not found"))
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `updateTickets returns 404 when ticket does not belong to booking`() {
        val booking = createBookingViaService(passengerId = 1L)
        val update = UpdateTicketRequest(seat = "1A", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, 9999L)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.message").value("Ticket ID 9999 not found in Booking ID ${booking.id}"))
    }

    @Test
    fun `updateTickets returns 409 when seat is already taken`() {
        val booking = createBookingViaService(passengerId = 1L)
        stubExternalClients(passengerId = 2L)
        val updatedBooking = bookingService.addTicketsToBooking(
            booking.id,
            listOf(CreateTicketRequest(passengerId = 2L, travelClass = "ECONOMY"))
        )

        // Check in the first passenger to seat 10A
        val ticket1Id = updatedBooking.tickets.first { it.passengerId == 1L }.id
        `when`(baggageFeignClient.createBaggageClaim(
            CreateBaggageClaimRequest(passengerId = 1L, bookingId = booking.id, flightId = 1L)
        )).thenReturn(BaggageClaimResponse(id = 30L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L))
        bookingService.updateTicket(booking.id, ticket1Id, UpdateTicketRequest(seat = "10A", travelClass = null, price = null))

        // Attempt to assign same seat to second passenger
        val ticket2Id = updatedBooking.tickets.first { it.passengerId == 2L }.id
        val update = UpdateTicketRequest(seat = "10A", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, ticket2Id)
                .with(mockAuth(passengerId = null, role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isConflict)
            .andExpect(jsonPath("$.message").value("Seat 10A is already taken"))
    }

    @Test
    fun `updateTickets returns 503 when baggage service is unavailable`() {
        val booking = createBookingViaService(passengerId = 1L)
        val ticketId = booking.tickets.first().id

        `when`(baggageFeignClient.createBaggageClaim(
            CreateBaggageClaimRequest(passengerId = 1L, bookingId = booking.id, flightId = 1L)
        )).thenThrow(feignException(503))

        val update = UpdateTicketRequest(seat = "7F", travelClass = null, price = null)

        mvc.perform(
            patch("/api/bookings/{id}/tickets/{ticketId}", booking.id, ticketId)
                .with(mockAuth(passengerId = null, role = "CHECKIN_AGENT"))
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(update))
        )
            .andExpect(status().isServiceUnavailable)
            .andExpect(jsonPath("$.error").value("SERVICE_UNAVAILABLE_ERROR"))
    }
}