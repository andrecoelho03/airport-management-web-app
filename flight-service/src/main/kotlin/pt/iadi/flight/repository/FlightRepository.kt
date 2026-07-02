package pt.iadi.flight.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.flight.domain.Flight
import java.time.LocalDateTime
import java.util.Optional

@Repository
interface FlightRepository : JpaRepository<Flight, Long> {

    fun findByFlightNumber(flightNumber: String): List<Flight>

    fun findByFlightNumberAndAirlineId(flightNumber: String, airlineId: Long): Optional<Flight>

    fun findByRoute(route: String): List<Flight>

    fun findByOrigin(origin: String): List<Flight>

    fun findByDestination(destination: String): List<Flight>

    fun findByStatus(status: String): List<Flight>

    fun findByAirlineId(airlineId: Long): List<Flight>

    fun findByAircraftTypeId(aircraftTypeId: Long): List<Flight>

    @Query("SELECT f FROM Flight f WHERE f.dateOfOperation >= :startDate AND f.dateOfOperation <= :endDate")
    fun findByDateOfOperationBetween(
        @Param("startDate") startDate: LocalDateTime,
        @Param("endDate") endDate: LocalDateTime
    ): List<Flight>

    @Query("SELECT f FROM Flight f WHERE f.origin = :origin AND f.destination = :destination")
    fun findByOriginAndDestination(
        @Param("origin") origin: String,
        @Param("destination") destination: String
    ): List<Flight>

    @Query("SELECT f FROM Flight f WHERE f.airlineId = :airlineId AND f.status = :status")
    fun findByAirlineIdAndStatus(
        @Param("airlineId") airlineId: Long,
        @Param("status") status: String
    ): List<Flight>

    
    @Query("""SELECT f FROM Flight f
        WHERE (:origin IS NULL OR f.origin = :origin)
        AND (:destination IS NULL OR f.destination = :destination)
        AND (:startOfDay IS NULL OR f.dateOfOperation >= :startOfDay)
        AND (:endOfDay IS NULL OR f.dateOfOperation <= :endOfDay)"""
        //AND f.status NOT IN ('CANCELLED', 'ARRIVED')
        //ORDER BY f.dateOfOperation ASC
        )
    fun searchFlights(
        @Param("origin") origin: String?,
        @Param("destination") destination: String?,
        @Param("startOfDay") startOfDay: LocalDateTime?,
        @Param("endOfDay") endOfDay: LocalDateTime?
    ): List<Flight>

}