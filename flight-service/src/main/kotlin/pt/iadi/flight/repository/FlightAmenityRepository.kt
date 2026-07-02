package pt.iadi.flight.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.flight.domain.FlightAmenity

@Repository
interface FlightAmenityRepository : JpaRepository<FlightAmenity, Long> {

    fun findByFlightId(flightId: Long): List<FlightAmenity>

    fun findByAmenityId(amenityId: Long): List<FlightAmenity>

    @Query("SELECT fa FROM FlightAmenity fa WHERE fa.flight.id = :flightId AND fa.amenity.id = :amenityId")
    fun findByFlightIdAndAmenityId(
        @Param("flightId") flightId: Long,
        @Param("amenityId") amenityId: Long
    ): List<FlightAmenity>

    @Query("SELECT fa FROM FlightAmenity fa WHERE fa.flight.id = :flightId")
    fun findAllByFlightId(@Param("flightId") flightId: Long): List<FlightAmenity>
}