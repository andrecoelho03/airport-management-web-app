package pt.iadi.airline.domain

import jakarta.persistence.*

@Entity
@Table(name = "airline")
class Airline(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "name", nullable = false)
    var name: String,

    @Column(name = "iata_code", unique = true, nullable = false)
    val iataCode: String,

    @OneToMany(mappedBy = "airline", cascade = [CascadeType.ALL], orphanRemoval = true)
    val aircraftTypes: MutableList<AircraftType> = mutableListOf()
)
