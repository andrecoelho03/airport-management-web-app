package pt.iadi.flight.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.flight.domain.Stop

@Repository
interface StopRepository : JpaRepository<Stop, Long> {

    fun findByFlightId(flightId: Long): List<Stop>

    fun findByLocation(location: String): List<Stop>

    @Query("SELECT s FROM Stop s WHERE s.sequenceOrder = :sequenceOrder")
    fun findBySequenceOrder(@Param("sequenceOrder") sequenceOrder: Int): List<Stop>

    @Query("SELECT s FROM Stop s WHERE s.flight.id = :flightId ORDER BY s.sequenceOrder ASC")
    fun findByFlightIdOrderBySequenceOrder(@Param("flightId") flightId: Long): List<Stop>

    @Query("SELECT s FROM Stop s WHERE s.flight.id = :flightId AND s.location = :location")
    fun findByFlightIdAndLocation(
        @Param("flightId") flightId: Long,
        @Param("location") location: String
    ): List<Stop>
}