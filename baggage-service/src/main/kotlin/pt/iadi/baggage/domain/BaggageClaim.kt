package pt.iadi.baggage.domain

import jakarta.persistence.*

@Entity
@Table(name = "baggage_claim")
class BaggageClaim(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "receipt_issued", nullable = false)
    var receiptIssued: Boolean = false,

    @Column(name = "passenger_id", nullable = false)
    val passengerId: Long,  // Virtual Foreign Key (Passenger Micro-Service)

    @Column(name = "booking_id", nullable = false)
    val bookingId: Long,  // Virtual Foreign Key (Booking Micro-Service)

    @Column(name = "flight_id", nullable = false)
    val flightId: Long,  // Virtual Foreign Key (Flight Micro-Service)

    @OneToMany(mappedBy = "baggageClaim", cascade = [CascadeType.ALL], orphanRemoval = true)
    val items: MutableList<Item> = mutableListOf()
)