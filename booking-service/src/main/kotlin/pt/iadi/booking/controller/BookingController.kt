package pt.iadi.booking.controller

import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController
import pt.iadi.booking.dto.BookingResponse
import pt.iadi.booking.dto.CreateBookingRequest
import pt.iadi.booking.dto.CreateTicketRequest
import pt.iadi.booking.dto.SearchBookingRequest
import pt.iadi.booking.service.BookingService
import org.springframework.security.access.prepost.PreAuthorize
import pt.iadi.booking.dto.TicketResponse
import pt.iadi.booking.dto.UpdateTicketRequest


@RestController
class BookingController(private val bookingService: BookingService) : BookingAPI {

    // 3. As a Passenger, I want to create a booking for a flight so that I can reserve my travel
    @PreAuthorize("hasAnyRole('PASSENGER', 'AIRPORT_ADMIN')")
    override fun createBooking(booking: CreateBookingRequest): ResponseEntity<BookingResponse> {
        val result = bookingService.createBooking(booking)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(result)
    }

    // Via create Baggage claim
    // 5. As a Passenger, I want to access bookings I am associated with so that I can view my travel details (even if I am not the creator)
    @PreAuthorize("hasAnyRole('CHECKIN_AGENT', 'AIRPORT_ADMIN') or (hasRole('PASSENGER') and @bookingService.hasAccessToBooking(#id))")
    override fun getBookingById(id: Long): ResponseEntity<BookingResponse> {
        val result = bookingService.getBookingById(id)

        return ResponseEntity.ok(result)
    }

    // 5. As a Passenger, I want to access bookings I am associated with so that I can view my travel details (even if I am not the creator)
    // 8. As a Check-in Agent, I want to look up bookings so that I can manage check-in operations
    @PreAuthorize("hasAnyRole('PASSENGER', 'CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun listBookings(filter: SearchBookingRequest): ResponseEntity<List<BookingResponse>> {
        val result = bookingService.getBookings(filter)

        return ResponseEntity.ok(result)
    }

    // 4. As a Passenger, I want to include multiple passengers in a booking so that I can travel in a group
    @PreAuthorize("hasRole('AIRPORT_ADMIN') or hasRole('PASSENGER') and @bookingService.isBookingCreator(#id)")
    override fun addTicketsToBooking(id: Long, tickets: List<CreateTicketRequest>): ResponseEntity<BookingResponse> {
        val result = bookingService.addTicketsToBooking(id, tickets)

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(result)
    }

    // 6. As a Passenger, I want to cancel a booking I created
    @PreAuthorize("(hasRole('AIRPORT_ADMIN') or hasRole('PASSENGER') and @bookingService.isBookingCreator(#id))")
    override fun cancelBooking(id: Long): ResponseEntity<BookingResponse> {
        val result = bookingService.cancelBooking(id)
        return ResponseEntity.ok(result)
    }

    // 9. As a Check-in Agent, I want to check in passengers with existing bookings by assigning them seats and issuing tickets so that they are ready to board their flight
    @PreAuthorize("hasAnyRole('CHECKIN_AGENT', 'AIRPORT_ADMIN')")
    override fun updateTickets(id: Long, ticketId: Long, ticket: UpdateTicketRequest): ResponseEntity<TicketResponse> {
        val result = bookingService.updateTicket(id, ticketId, ticket)

        return ResponseEntity.ok(result)
    }
}
