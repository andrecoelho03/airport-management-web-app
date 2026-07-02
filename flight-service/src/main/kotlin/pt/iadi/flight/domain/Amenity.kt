package pt.iadi.flight.domain

import jakarta.persistence.*

@Entity
@Table(name = "amenity")
class Amenity(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "name", nullable = false)
    var name: String,

    @OneToMany(mappedBy = "amenity", cascade = [CascadeType.ALL], orphanRemoval = true)
    val flightAmenities: MutableList<FlightAmenity> = mutableListOf()
)