package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.BaggageClaim

@Repository
interface BaggageClaimRepository : JpaRepository<BaggageClaim, Long> {

    fun findByPassengerId(passengerId: Long): List<BaggageClaim>

    fun findByBookingId(bookingId: Long): List<BaggageClaim>

    fun findByFlightId(flightId: Long): List<BaggageClaim>

    fun findByReceiptIssued(receiptIssued: Boolean): List<BaggageClaim>

    @Query("SELECT bc FROM BaggageClaim bc WHERE bc.passengerId = :passengerId AND bc.bookingId = :bookingId")
    fun findByPassengerIdAndBookingId(
        @Param("passengerId") passengerId: Long,
        @Param("bookingId") bookingId: Long
    ): List<BaggageClaim>

    @Query("SELECT bc FROM BaggageClaim bc WHERE bc.passengerId = :passengerId AND bc.flightId = :flightId")
    fun findByPassengerIdAndFlightId(
        @Param("passengerId") passengerId: Long,
        @Param("flightId") flightId: Long
    ): List<BaggageClaim>

    fun existsByPassengerIdAndBookingId(passengerId: Long, bookingId: Long): Boolean
}