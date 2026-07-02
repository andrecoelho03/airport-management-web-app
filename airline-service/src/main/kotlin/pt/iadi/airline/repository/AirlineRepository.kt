package pt.iadi.airline.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.airline.domain.Airline
import java.util.*

@Repository
interface AirlineRepository : JpaRepository<Airline, Long> {

    fun findByIataCode(iataCode: String): Optional<Airline>

    fun findByName(name: String): List<Airline>

    @Query("SELECT a FROM Airline a WHERE a.name LIKE %:name%")
    fun findByNameContaining(@Param("name") name: String): List<Airline>

    @Query("SELECT a FROM Airline a WHERE a.iataCode LIKE %:iataCode%")
    fun findByIataCodeContaining(@Param("iataCode") iataCode: String): List<Airline>
}
