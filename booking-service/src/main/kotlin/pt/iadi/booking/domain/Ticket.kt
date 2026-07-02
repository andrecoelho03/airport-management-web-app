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

@Entity
@Table(name = "ticket")
class Ticket(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "seat", nullable = true)
    var seat: String? = null,

    @Column(name = "travel_class", nullable = false)
    var travelClass: String,

    @Column(name = "price", nullable = false)
    var price: Double,

    @Column(name = "passenger_id", nullable = false)
    val passengerId: Long,  // Virtual Foreign Key (Passenger Micro-Service)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "booking_id", nullable = false)
    val booking: Booking
)