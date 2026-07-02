package pt.iadi.booking.domain

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import pt.iadi.booking.dto.JourneyResponse

@Entity
@Table(name = "journey")
class Journey(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "state", nullable = false)
    var state: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    val booking: Booking,

    @Column(name = "baggage_claim_id")
    var baggageClaimId: Long? = null,  // Virtual Foreign Key (Baggage Micro-Service)

    @Column(name = "flight_id", nullable = false)
    val flightId: Long,  // Virtual Foreign Key (Flight Micro-Service)

    @Column(name = "passenger_id", nullable = false)
    val passengerId: Long  // Virtual Foreign Key (Passenger Micro-Service)
) {
    fun toResponse() = JourneyResponse(
        id = id,
        state = state,
        bookingId = booking.id,
        flightId = flightId,
        passengerId = passengerId,
        baggageClaimId = baggageClaimId
    )
}