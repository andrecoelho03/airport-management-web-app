package pt.iadi.flight.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "schedule")
class Schedule(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "departure", nullable = false)
    var departure: LocalDateTime,

    @Column(name = "arrival", nullable = false)
    var arrival: LocalDateTime,

    @Column(name = "operation_days", nullable = false)
    var operationDays: Int,

    @OneToMany(mappedBy = "schedule", cascade = [CascadeType.ALL], orphanRemoval = true)
    val flights: MutableList<Flight> = mutableListOf()
)