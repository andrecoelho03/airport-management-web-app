package pt.iadi.flight.domain

import jakarta.persistence.*

@Entity
@Table(name = "flight_amenity")
class FlightAmenity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flight_id", nullable = false)
    val flight: Flight,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "amenity_id", nullable = false)
    val amenity: Amenity
)