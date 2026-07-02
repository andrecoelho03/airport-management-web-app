package pt.iadi.booking.domain

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import pt.iadi.booking.dto.BookingResponse
import pt.iadi.booking.dto.TicketResponse

@Entity
@Table(name = "booking")
class Booking(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "status", nullable = false)
    var status: String,

    @Column(name = "booking_reference", unique = true, nullable = false)
    val bookingReference: String,

    @Column(name = "passenger_id", nullable = false)
    val passengerId: Long,  // Virtual Foreign Key (Passenger Micro-Service)

    @Column(name = "flight_id", nullable = false)
    val flightId: Long,  // Virtual Foreign Key (Flight Micro-Service)

    @OneToMany(mappedBy = "booking", cascade = [CascadeType.ALL], orphanRemoval = true)
    val tickets: MutableList<Ticket> = mutableListOf()
) {
    fun toBookingResponse(): BookingResponse {
        return BookingResponse(
            id = id,
            status = status,
            bookingReference = bookingReference,
            passengerId = passengerId,
            flightId = flightId,
            tickets = tickets.map { ticket ->
                TicketResponse(
                    id = ticket.id,
                    seat = ticket.seat,
                    travelClass = ticket.travelClass,
                    price = ticket.price,
                    passengerId = ticket.passengerId,
                    bookingId = id
                )
            }
        )
    }
}