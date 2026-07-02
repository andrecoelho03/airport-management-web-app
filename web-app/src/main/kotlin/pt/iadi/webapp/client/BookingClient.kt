package pt.iadi.webapp.client

import org.springframework.cloud.openfeign.FeignClient
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import pt.iadi.webapp.dto.BookingResponse
import pt.iadi.webapp.dto.CreateBookingRequest
import pt.iadi.webapp.dto.CreateTicketRequest
import pt.iadi.webapp.dto.SearchBookingFilter
import pt.iadi.webapp.dto.TicketResponse
import org.springframework.cloud.openfeign.SpringQueryMap
import pt.iadi.webapp.dto.UpdateTicketRequest

@FeignClient(
    name = "booking-client",
    url = "\${api.gateway.url}",
    configuration = [FeignConfig::class]
)
interface BookingClient {

    @PostMapping("/api/bookings")
    fun createBooking(
        @RequestBody booking: CreateBookingRequest
    ): BookingResponse

    @GetMapping("/api/bookings/{id}")
    fun getBooking(
        @PathVariable id: Long
    ): BookingResponse

    @GetMapping("/api/bookings")
    fun listBookings(
        @SpringQueryMap filter: SearchBookingFilter
    ): List<BookingResponse>

    @PostMapping("/api/bookings/{id}/tickets")
    fun addTicketsToBooking(
        @PathVariable id: Long,
        @RequestBody tickets: List<CreateTicketRequest>
    ): BookingResponse

    @DeleteMapping("/api/bookings/{id}")
    fun cancelBooking(
        @PathVariable id: Long
    ): BookingResponse

    @PatchMapping("/api/bookings/{id}/tickets/{ticketId}")
    fun updateTicket(
        @PathVariable id: Long,
        @PathVariable ticketId: Long,
        @RequestBody ticket: UpdateTicketRequest
    ): TicketResponse
}