package pt.iadi.flight.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.flight.domain.Amenity

@Repository
interface AmenityRepository : JpaRepository<Amenity, Long> {

    fun findByName(name: String): List<Amenity>

    @Query("SELECT a FROM Amenity a WHERE a.name LIKE %:name%")
    fun findByNameContaining(@Param("name") name: String): List<Amenity>
}