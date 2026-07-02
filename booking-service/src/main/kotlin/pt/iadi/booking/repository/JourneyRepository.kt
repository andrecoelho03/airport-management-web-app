package pt.iadi.booking.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.booking.domain.Journey

@Repository
interface JourneyRepository : JpaRepository<Journey, Long> {

    fun findByState(state: String): List<Journey>

    fun findByPassengerId(passengerId: Long): List<Journey>

    fun findByBookingId(bookingId: Long): List<Journey>

    fun findByFlightId(flightId: Long): List<Journey>

    fun findByBaggageClaimId(baggageClaimId: Long): List<Journey>

    @Query("SELECT j FROM Journey j WHERE j.booking.id = :bookingId AND j.state = :state")
    fun findByBookingIdAndState(
        @Param("bookingId") bookingId: Long,
        @Param("state") state: String
    ): List<Journey>

    @Query("SELECT j FROM Journey j WHERE j.passengerId = :passengerId AND j.state = :state")
    fun findByPassengerIdAndState(
        @Param("passengerId") passengerId: Long,
        @Param("state") state: String
    ): List<Journey>

    @Query("""
        SELECT j FROM Journey j
        WHERE (:passengerId IS NULL OR j.passengerId = :passengerId)
        AND (:flightId IS NULL OR j.flightId = :flightId)
        AND (:state IS NULL OR j.state = :state)
        AND (:bookingId IS NULL OR j.booking.id = :bookingId)
    """)
    fun searchJourneys(
        @Param("state") state: String?,
        @Param("bookingId") bookingId: Long?,
        @Param("flightId") flightId: Long?,
        @Param("passengerId") passengerId: Long?
    ): List<Journey>

    @Query("""
        SELECT j FROM Journey j
        WHERE j.passengerId = :passengerId
        AND j.state NOT IN ('COMPLETED', 'CANCELLED')
    """)
    fun findActiveByPassengerId(@Param("passengerId") passengerId: Long): List<Journey>
}