package pt.iadi.flight.domain

import jakarta.persistence.*
import pt.iadi.flight.dto.FlightResponse
import java.time.LocalDateTime

@Entity
@Table(name = "flight", uniqueConstraints = [
    UniqueConstraint(columnNames = ["flight_number", "airline_id"])
])
class Flight(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "flight_number", nullable = false)
    var flightNumber: String,

    @Column(name = "route", nullable = false)
    var route: String,

    @Column(name = "origin", nullable = false)
    var origin: String,

    @Column(name = "destination", nullable = false)
    var destination: String,

    @Column(name = "status", nullable = false)
    var status: String,

    @Column(name = "date_of_operation", nullable = false)
    var dateOfOperation: LocalDateTime,

    @Column(name = "airline_id", nullable = false)
    var airlineId: Long,  // Virtual Foreign Key (Airline Micro-Service)

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false)
    var schedule: Schedule,

    @Column(name = "aircraft_type_id", nullable = false)
    var aircraftTypeId: Long,  // Virtual Foreign Key (Airline Micro-Service)

    @OneToMany(mappedBy = "flight", cascade = [CascadeType.ALL], orphanRemoval = true)
    val stops: MutableList<Stop> = mutableListOf(),

    @OneToMany(mappedBy = "flight", cascade = [CascadeType.ALL], orphanRemoval = true)
    val flightAmenities: MutableList<FlightAmenity> = mutableListOf()
) {
    fun toResponse() = FlightResponse(
        id = id,
        flightNumber = flightNumber,
        route = route,
        origin = origin,
        destination = destination,
        status = status,
        dateOfOperation = dateOfOperation,
        airlineId = airlineId,
        aircraftTypeId = aircraftTypeId,
        scheduleDeparture = schedule.departure,
        scheduleArrival = schedule.arrival,
        operationDays = schedule.operationDays
    )
}