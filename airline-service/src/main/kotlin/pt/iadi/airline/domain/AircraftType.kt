package pt.iadi.airline.domain

import jakarta.persistence.*

@Entity
@Table(name = "aircraft_type")
class AircraftType(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "model", nullable = false)
    var model: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "airline_id", nullable = false)
    val airline: Airline
)
