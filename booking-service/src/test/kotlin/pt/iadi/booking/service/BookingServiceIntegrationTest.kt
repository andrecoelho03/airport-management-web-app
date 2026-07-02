package pt.iadi.booking.service

import feign.FeignException
import feign.Request
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.transaction.annotation.Transactional
import pt.iadi.booking.controller.BaggageFeignClient
import pt.iadi.booking.controller.FlightFeignClient
import pt.iadi.booking.controller.PassengerFeignClient
import pt.iadi.booking.domain.Booking
import pt.iadi.booking.domain.Journey
import pt.iadi.booking.domain.Ticket
import pt.iadi.booking.dto.*
import pt.iadi.booking.exception.ResourceAlreadyExistsException
import pt.iadi.booking.exception.ServiceUnavailableException
import pt.iadi.booking.exception.UnauthorizedException
import pt.iadi.booking.repository.BookingRepository
import pt.iadi.booking.repository.JourneyRepository
import pt.iadi.booking.security.UserPrincipal

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class BookingServiceIntegrationTest {

    @Autowired lateinit var bookingService: BookingService
    @Autowired lateinit var bookingRepository: BookingRepository
    @Autowired lateinit var journeyRepository: JourneyRepository

    @MockitoBean lateinit var passengerFeignClient: PassengerFeignClient
    @MockitoBean lateinit var flightFeignClient: FlightFeignClient
    @MockitoBean lateinit var baggageFeignClient: BaggageFeignClient

    private lateinit var booking: Booking
    private lateinit var ticket: Ticket
    private lateinit var journey: Journey

    private fun setSecurityContext(passengerId: Long?, role: String) {
        val principal = UserPrincipal(
            "testuser", null, passengerId,
            listOf(SimpleGrantedAuthority("ROLE_$role"))
        )
        val auth = UsernamePasswordAuthenticationToken(principal, null, principal.authorities)
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = auth
        SecurityContextHolder.setContext(ctx)
    }

    private fun clearSecurityContext() = SecurityContextHolder.clearContext()

    private fun feignNotFound(): FeignException.NotFound {
        val req = Request.create(Request.HttpMethod.GET, "/", emptyMap(), null, null, null)
        return FeignException.NotFound("not found", req, null, emptyMap())
    }

    private fun feignException(): FeignException {
        val req = Request.create(Request.HttpMethod.GET, "/", emptyMap(), null, null, null)
        return FeignException.ServiceUnavailable("unavailable", req, null, emptyMap())
    }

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
                dateOfOperation = java.time.LocalDateTime.now(),
                airlineId = 1L,
                aircraftTypeId = 1L
            ))
    }

    @BeforeEach
    fun setup() {
        stubExternalClients()

        booking = bookingRepository.save(
            Booking(
                status = "BOOKED",
                bookingReference = "ABC123",
                passengerId = 1L,
                flightId = 1L
            )
        )

        ticket = Ticket(
            seat = null,
            travelClass = "ECONOMY",
            price = 50.0,
            passengerId = 1L,
            booking = booking
        )
        booking.tickets.add(ticket)
        bookingRepository.save(booking)

        journey = journeyRepository.save(
            Journey(
                state = "BOOKED",
                booking = booking,
                baggageClaimId = null,
                flightId = 1L,
                passengerId = 1L
            )
        )
    }

    @Test
    fun `createBooking as PASSENGER uses passengerId from principal`() {
        setSecurityContext(passengerId = 2L, role = "PASSENGER")
        stubExternalClients(passengerId = 2L)
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        val result = bookingService.createBooking(request)

        assertEquals(2L, result.passengerId)
        assertEquals("BOOKED", result.status)
        assertNotNull(result.bookingReference)
        clearSecurityContext()
    }

    @Test
    fun `createBooking as AIRPORT_ADMIN uses passengerId from request`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        stubExternalClients(passengerId = 5L)
        val request = CreateBookingRequest(passengerId = 5L, flightId = 1L, travelClass = "BUSINESS")

        val result = bookingService.createBooking(request)

        assertEquals(5L, result.passengerId)
        assertEquals("BOOKED", result.status)
        clearSecurityContext()
    }

    @Test
    fun `createBooking as AIRPORT_ADMIN without passengerId throws IllegalArgumentException`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        val ex = assertThrows<IllegalArgumentException> {
            bookingService.createBooking(request)
        }
        assertEquals("AIRPORT_ADMIN must provide passengerId when creating bookings", ex.message)
        clearSecurityContext()
    }

    @Test
    fun `createBooking with non-UserPrincipal throws UnauthorizedException`() {
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = UsernamePasswordAuthenticationToken("anonymousUser", null, emptyList())
        SecurityContextHolder.setContext(ctx)
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        assertThrows<UnauthorizedException> {
            bookingService.createBooking(request)
        }
        clearSecurityContext()
    }

    @Test
    fun `createBooking as PASSENGER without passengerId in principal throws UnauthorizedException`() {
        setSecurityContext(passengerId = null, role = "PASSENGER")
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        assertThrows<UnauthorizedException> {
            bookingService.createBooking(request)
        }
        clearSecurityContext()
    }

    @Test
    fun `createBooking throws NoSuchElementException when passenger not found`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        `when`(passengerFeignClient.getPassengerById(1L)).thenThrow(feignNotFound())
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        val ex = assertThrows<NoSuchElementException> {
            bookingService.createBooking(request)
        }
        assertEquals("Passenger ID 1 not found", ex.message)
        clearSecurityContext()
    }

    @Test
    fun `createBooking throws NoSuchElementException when flight not found`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        `when`(flightFeignClient.getFlightById(1L)).thenThrow(feignNotFound())
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "ECONOMY")

        val ex = assertThrows<NoSuchElementException> {
            bookingService.createBooking(request)
        }
        assertEquals("Flight ID 1 not found", ex.message)
        clearSecurityContext()
    }

    @Test
    fun `createBooking with invalid travelClass throws IllegalArgumentException`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        val request = CreateBookingRequest(passengerId = null, flightId = 1L, travelClass = "PREMIUM")

        val ex = assertThrows<IllegalArgumentException> {
            bookingService.createBooking(request)
        }
        assertEquals("Invalid travel class", ex.message)
        clearSecurityContext()
    }

    @Test
    fun `cancelBooking sets status to CANCELLED and cancels journeys`() {
        val result = bookingService.cancelBooking(booking.id)

        assertEquals("CANCELLED", result.status)
        val updatedJourney = journeyRepository.findByBookingId(booking.id).first()
        assertEquals("CANCELLED", updatedJourney.state)
    }

    @Test
    fun `cancelBooking throws NoSuchElementException when booking not found`() {
        val ex = assertThrows<NoSuchElementException> {
            bookingService.cancelBooking(9999L)
        }
        assertEquals("Booking ID 9999 not found", ex.message)
    }

    @Test
    fun `cancelBooking throws IllegalArgumentException when already cancelled`() {
        bookingService.cancelBooking(booking.id)

        val ex = assertThrows<IllegalArgumentException> {
            bookingService.cancelBooking(booking.id)
        }
        assertEquals("Booking ID ${booking.id} is already cancelled", ex.message)
    }

    @Test
    fun `addTicketsToBooking adds ticket and journey to booking`() {
        stubExternalClients(passengerId = 2L)
        val tickets = listOf(CreateTicketRequest(passengerId = 2L, travelClass = "BUSINESS"))

        val result = bookingService.addTicketsToBooking(booking.id, tickets)

        val addedTicket = result.tickets.first { it.passengerId == 2L }
        assertEquals("BUSINESS", addedTicket.travelClass)
        assertEquals(100.0, addedTicket.price)
        val journeys = journeyRepository.findByBookingId(booking.id)
        assertTrue(journeys.any { it.passengerId == 2L })
    }

    @Test
    fun `addTicketsToBooking throws IllegalArgumentException when list is empty`() {
        val ex = assertThrows<IllegalArgumentException> {
            bookingService.addTicketsToBooking(booking.id, emptyList())
        }
        assertEquals("At least one ticket must be provided", ex.message)
    }

    @Test
    fun `addTicketsToBooking throws NoSuchElementException when booking not found`() {
        val tickets = listOf(CreateTicketRequest(passengerId = 1L, travelClass = "ECONOMY"))

        val ex = assertThrows<NoSuchElementException> {
            bookingService.addTicketsToBooking(9999L, tickets)
        }
        assertEquals("Booking ID 9999 not found", ex.message)
    }

    @Test
    fun `addTicketsToBooking throws NoSuchElementException when ticket passenger not found`() {
        `when`(passengerFeignClient.getPassengerById(99L)).thenThrow(feignNotFound())
        val tickets = listOf(CreateTicketRequest(passengerId = 99L, travelClass = "ECONOMY"))

        val ex = assertThrows<NoSuchElementException> {
            bookingService.addTicketsToBooking(booking.id, tickets)
        }
        assertEquals("Passenger ID 99 not found", ex.message)
    }

    @Test
    fun `addTicketsToBooking throws IllegalArgumentException for invalid travelClass`() {
        val tickets = listOf(CreateTicketRequest(passengerId = 1L, travelClass = "INVALID"))

        val ex = assertThrows<IllegalArgumentException> {
            bookingService.addTicketsToBooking(booking.id, tickets)
        }
        assertEquals("Invalid travel class", ex.message)
    }

    @Test
    fun `getBookings as PASSENGER scopes results to own passengerId`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")
        // Create a booking for a different passenger
        bookingRepository.save(Booking(status = "BOOKED", bookingReference = "XYZ999", passengerId = 2L, flightId = 1L))

        val result = bookingService.getBookings(SearchBookingRequest())

        assertTrue(result.all { it.passengerId == 1L })
        clearSecurityContext()
    }

    @Test
    fun `getBookings as AIRPORT_ADMIN returns all bookings`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        bookingRepository.save(Booking(status = "BOOKED", bookingReference = "XYZ999", passengerId = 2L, flightId = 1L))

        val result = bookingService.getBookings(SearchBookingRequest())

        assertTrue(result.size >= 2)
        clearSecurityContext()
    }

    @Test
    fun `getBookings as CHECKIN_AGENT returns all bookings`() {
        setSecurityContext(passengerId = null, role = "CHECKIN_AGENT")

        val result = bookingService.getBookings(SearchBookingRequest())

        assertTrue(result.isNotEmpty())
        clearSecurityContext()
    }

    @Test
    fun `getBookings filtered by status returns only matching bookings`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")
        bookingRepository.save(Booking(status = "CANCELLED", bookingReference = "CAN001", passengerId = 2L, flightId = 1L))

        val result = bookingService.getBookings(SearchBookingRequest(status = "BOOKED"))

        assertTrue(result.all { it.status == "BOOKED" })
        clearSecurityContext()
    }

    @Test
    fun `getBookings filtered by bookingReference returns matching booking`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")

        val result = bookingService.getBookings(SearchBookingRequest(bookingReference = "ABC123"))

        assertEquals(1, result.size)
        assertEquals("ABC123", result.first().bookingReference)
        clearSecurityContext()
    }

    @Test
    fun `getBookingById returns booking when found`() {
        val result = bookingService.getBookingById(booking.id)

        assertEquals(booking.id, result.id)
        assertEquals("ABC123", result.bookingReference)
        assertEquals(1L, result.passengerId)
    }

    @Test
    fun `getBookingById throws NoSuchElementException when not found`() {
        val ex = assertThrows<NoSuchElementException> {
            bookingService.getBookingById(9999L)
        }
        assertEquals("Booking ID 9999 not found", ex.message)
    }

    @Test
    fun `isBookingCreator returns true when passenger is creator`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")

        assertTrue(bookingService.isBookingCreator(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `isBookingCreator returns false when passenger is not creator`() {
        setSecurityContext(passengerId = 2L, role = "PASSENGER")

        assertFalse(bookingService.isBookingCreator(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `isBookingCreator returns false when booking not found`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")

        assertFalse(bookingService.isBookingCreator(9999L))
        clearSecurityContext()
    }

    @Test
    fun `isBookingCreator returns false when principal is not UserPrincipal`() {
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = UsernamePasswordAuthenticationToken("anonymous", null, emptyList())
        SecurityContextHolder.setContext(ctx)

        assertFalse(bookingService.isBookingCreator(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns true for booking creator`() {
        setSecurityContext(passengerId = 1L, role = "PASSENGER")

        assertTrue(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns true for passenger with ticket in booking`() {
        stubExternalClients(passengerId = 2L)
        bookingService.addTicketsToBooking(booking.id, listOf(CreateTicketRequest(passengerId = 2L, travelClass = "ECONOMY")))
        setSecurityContext(passengerId = 2L, role = "PASSENGER")

        assertTrue(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns false for unrelated passenger`() {
        setSecurityContext(passengerId = 99L, role = "PASSENGER")

        assertFalse(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns true for AIRPORT_ADMIN`() {
        setSecurityContext(passengerId = null, role = "AIRPORT_ADMIN")

        assertTrue(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns true for CHECKIN_AGENT`() {
        setSecurityContext(passengerId = null, role = "CHECKIN_AGENT")

        assertTrue(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `hasAccessToBooking returns false when principal is not UserPrincipal`() {
        val ctx = SecurityContextHolder.createEmptyContext()
        ctx.authentication = UsernamePasswordAuthenticationToken("anonymous", null, emptyList())
        SecurityContextHolder.setContext(ctx)

        assertFalse(bookingService.hasAccessToBooking(booking.id))
        clearSecurityContext()
    }

    @Test
    fun `updateTicket assigns seat and creates baggage claim`() {
        val ticketId = booking.tickets.first().id
        `when`(baggageFeignClient.createBaggageClaim(
            CreateBaggageClaimRequest(passengerId = 1L, bookingId = booking.id, flightId = 1L)
        )).thenReturn(BaggageClaimResponse(id = 50L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L))

        val result = bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "12A", travelClass = null, price = null))

        assertEquals("12A", result.seat)
        val updatedJourney = journeyRepository.findByBookingId(booking.id).first()
        assertEquals("CHECKED_IN", updatedJourney.state)
        assertEquals(50L, updatedJourney.baggageClaimId)
        val updatedBooking = bookingRepository.findById(booking.id).get()
        assertEquals("CHECKED_IN", updatedBooking.status)
    }

    @Test
    fun `updateTicket skips baggage creation when journey already has baggageClaimId`() {
        journey.baggageClaimId = 99L
        journeyRepository.save(journey)
        val ticketId = booking.tickets.first().id

        bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "3B", travelClass = null, price = null))

        Mockito.verify(baggageFeignClient, Mockito.never()).createBaggageClaim(CreateBaggageClaimRequest(1L, booking.id, 1L))
    }

    @Test
    fun `updateTicket updates travelClass and price without seat change`() {
        val ticketId = booking.tickets.first().id

        val result = bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = null, travelClass = "FIRST", price = 200.0))

        assertEquals("FIRST", result.travelClass)
        assertEquals(200.0, result.price)
        assertNull(result.seat)
    }

    @Test
    fun `updateTicket does nothing when seat is the same as current`() {
        val ticketId = booking.tickets.first().id
        // first assign a seat
        `when`(baggageFeignClient.createBaggageClaim(CreateBaggageClaimRequest(1L, booking.id, 1L)))
            .thenReturn(BaggageClaimResponse(id = 1L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L))
        bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "5A", travelClass = null, price = null))

        // now send the same seat again — baggage should not be called again
        Mockito.clearInvocations(baggageFeignClient)
        bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "5A", travelClass = null, price = null))

        Mockito.verify(baggageFeignClient, Mockito.never()).createBaggageClaim(CreateBaggageClaimRequest(1L, booking.id, 1L))
    }

    @Test
    fun `updateTicket throws NoSuchElementException when booking not found`() {
        val ex = assertThrows<NoSuchElementException> {
            bookingService.updateTicket(9999L, 1L, UpdateTicketRequest(seat = "1A", travelClass = null, price = null))
        }
        assertEquals("Booking ID 9999 not found", ex.message)
    }

    @Test
    fun `updateTicket throws NoSuchElementException when ticket not found in booking`() {
        val ex = assertThrows<NoSuchElementException> {
            bookingService.updateTicket(booking.id, 9999L, UpdateTicketRequest(seat = "1A", travelClass = null, price = null))
        }
        assertEquals("Ticket ID 9999 not found in Booking ID ${booking.id}", ex.message)
    }

    @Test
    fun `updateTicket throws ResourceAlreadyExistsException when seat is already taken`() {
        // assign seat to existing ticket
        `when`(baggageFeignClient.createBaggageClaim(CreateBaggageClaimRequest(1L, booking.id, 1L)))
            .thenReturn(BaggageClaimResponse(id = 1L, receiptIssued = false, passengerId = 1L, bookingId = booking.id, flightId = 1L))
        val ticket1Id = booking.tickets.first().id
        bookingService.updateTicket(booking.id, ticket1Id, UpdateTicketRequest(seat = "10A", travelClass = null, price = null))

        // add a second ticket and try to assign the same seat
        stubExternalClients(passengerId = 2L)
        val updated = bookingService.addTicketsToBooking(booking.id, listOf(CreateTicketRequest(passengerId = 2L, travelClass = "ECONOMY")))
        val ticket2Id = updated.tickets.first { it.passengerId == 2L }.id

        val ex = assertThrows<ResourceAlreadyExistsException> {
            bookingService.updateTicket(booking.id, ticket2Id, UpdateTicketRequest(seat = "10A", travelClass = null, price = null))
        }
        assertEquals("Seat 10A is already taken", ex.message)
    }

    @Test
    fun `updateTicket throws NoSuchElementException when no journeys exist for booking`() {
        journeyRepository.deleteAll(journeyRepository.findByBookingId(booking.id))
        val ticketId = booking.tickets.first().id

        val ex = assertThrows<NoSuchElementException> {
            bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "1A", travelClass = null, price = null))
        }
        assertEquals("Journey for Booking ID ${booking.id} not found", ex.message)
    }

    @Test
    fun `updateTicket throws NoSuchElementException when journey for passenger not found`() {
        // replace the existing journey with one belonging to a different passenger
        journeyRepository.delete(journey)
        journeyRepository.save(Journey(
            state = "BOOKED",
            booking = booking,
            baggageClaimId = null,
            flightId = 1L,
            passengerId = 99L
        ))
        val ticketId = booking.tickets.first().id

        val ex = assertThrows<NoSuchElementException> {
            bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "1A", travelClass = null, price = null))
        }
        assertEquals("Journey for Passenger ID 1 not found in Booking ID ${booking.id}", ex.message)
    }

    @Test
    fun `updateTicket throws ServiceUnavailableException when baggage service fails`() {
        `when`(baggageFeignClient.createBaggageClaim(CreateBaggageClaimRequest(1L, booking.id, 1L)))
            .thenThrow(feignException())
        val ticketId = booking.tickets.first().id

        assertThrows<ServiceUnavailableException> {
            bookingService.updateTicket(booking.id, ticketId, UpdateTicketRequest(seat = "1A", travelClass = null, price = null))
        }
    }
}
