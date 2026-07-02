package pt.iadi.booking.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.booking.domain.Booking
import java.util.*

@Repository
interface BookingRepository : JpaRepository<Booking, Long> {

    fun findByBookingReference(bookingReference: String): Optional<Booking>

    fun findByPassengerId(passengerId: Long): List<Booking>

    fun findByFlightId(flightId: Long): List<Booking>

    fun findByStatus(status: String): List<Booking>

    @Query("SELECT b FROM Booking b WHERE b.passengerId = :passengerId AND b.flightId = :flightId AND b.status = :status")
    fun findByPassengerIdAndFlightIdAndStatus(
        @Param("passengerId") passengerId: Long,
        @Param("flightId") flightId: Long,
        @Param("status") status: String
    ): List<Booking>

    @Query("SELECT b FROM Booking b WHERE b.passengerId = :passengerId OR b.flightId = :flightId")
    fun findByPassengerIdOrFlightId(
        @Param("passengerId") passengerId: Long,
        @Param("flightId") flightId: Long
    ): List<Booking>

    @Query("""
    SELECT DISTINCT b FROM Booking b
    LEFT JOIN b.tickets t
    WHERE (:passengerId IS NULL OR (b.passengerId = :passengerId OR t.passengerId = :passengerId))
    AND (:flightId IS NULL OR b.flightId = :flightId)
    AND (:status IS NULL OR b.status = :status)
    AND (:bookingReference IS NULL OR b.bookingReference = :bookingReference)
""")
    fun searchBookings(
        @Param("passengerId") passengerId: Long?,
        @Param("flightId") flightId: Long?,
        @Param("status") status: String?,
        @Param("bookingReference") bookingReference: String?
    ): List<Booking>
}