package pt.iadi.airline.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.airline.domain.AircraftType

@Repository
interface AircraftTypeRepository : JpaRepository<AircraftType, Long> {

    fun findByAirlineId(airlineId: Long): List<AircraftType>

    fun findByModel(model: String): List<AircraftType>

    @Query("SELECT at FROM AircraftType at WHERE at.model LIKE %:model%")
    fun findByModelContaining(@Param("model") model: String): List<AircraftType>

    @Query("SELECT at FROM AircraftType at WHERE at.airline.id = :airlineId AND at.model = :model")
    fun findByAirlineIdAndModel(
        @Param("airlineId") airlineId: Long,
        @Param("model") model: String
    ): List<AircraftType>
}
