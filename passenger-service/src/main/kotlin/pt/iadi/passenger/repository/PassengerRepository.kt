package pt.iadi.passenger.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.passenger.domain.Passenger
import java.util.*

@Repository
interface PassengerRepository : JpaRepository<Passenger, Long> {

    fun findByEmail(email: String): Optional<Passenger>

    @Query("SELECT p FROM Passenger p WHERE p.email LIKE %:email%")
    fun findByEmailContaining(@Param("email") email: String): List<Passenger>

    @Query("""
        SELECT DISTINCT p FROM Passenger p
        LEFT JOIN p.travelDocuments d
        WHERE (:email IS NULL OR p.email LIKE %:email%)
        AND (:documentNumber IS NULL OR d.documentNumber = :documentNumber)
    """)
    fun searchPassengers(
        @Param("email") email: String?,
        @Param("documentNumber") documentNumber: String?
    ): List<Passenger>
}