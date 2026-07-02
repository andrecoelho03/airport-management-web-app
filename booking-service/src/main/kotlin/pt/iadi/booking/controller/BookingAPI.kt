package pt.iadi.booking.controller

import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import pt.iadi.booking.dto.BookingResponse
import pt.iadi.booking.dto.CreateBookingRequest
import pt.iadi.booking.dto.SearchBookingRequest
import jakarta.validation.Valid
import org.springframework.web.bind.annotation.PatchMapping
import pt.iadi.booking.domain.Ticket
import pt.iadi.booking.dto.CreateTicketRequest
import pt.iadi.booking.dto.TicketResponse
import pt.iadi.booking.dto.UpdateTicketRequest

@RequestMapping("/api/bookings")
interface BookingAPI {
    @PostMapping
    fun createBooking(@Valid @RequestBody booking: CreateBookingRequest): ResponseEntity<BookingResponse>

    @GetMapping("/{id}")
    fun getBookingById(@PathVariable id: Long): ResponseEntity<BookingResponse>

    @GetMapping
    fun listBookings(@ModelAttribute filter: SearchBookingRequest): ResponseEntity<List<BookingResponse>>

    @PostMapping("/{id}/tickets")
    fun addTicketsToBooking(
        @PathVariable id: Long,
        @Valid @RequestBody tickets: List<@Valid CreateTicketRequest>
    ): ResponseEntity<BookingResponse>

    @DeleteMapping("/{id}")
    fun cancelBooking(@PathVariable id: Long): ResponseEntity<BookingResponse>

    @PatchMapping("/{id}/tickets/{ticketId}")
    fun updateTickets(
        @PathVariable id: Long,
        @PathVariable ticketId: Long,
        @Valid @RequestBody ticket: UpdateTicketRequest
        ): ResponseEntity<TicketResponse>
}