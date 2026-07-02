package pt.iadi.flight.domain

import jakarta.persistence.*

@Entity
@Table(name = "stop")
class Stop(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "sequence_order", nullable = false)
    val sequenceOrder: Int,

    @Column(name = "location", nullable = false)
    var location: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "flight_id", nullable = false)
    val flight: Flight
)