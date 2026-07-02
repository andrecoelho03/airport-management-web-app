package pt.iadi.booking.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.booking.domain.Ticket

@Repository
interface TicketRepository : JpaRepository<Ticket, Long> {

    fun findByBookingId(bookingId: Long): List<Ticket>

    fun findByPassengerId(passengerId: Long): List<Ticket>

    fun findByTravelClass(travelClass: String): List<Ticket>

    fun findBySeat(seat: String): List<Ticket>

    @Query("SELECT t FROM Ticket t WHERE t.price >= :minPrice AND t.price <= :maxPrice")
    fun findByPriceRange(
        @Param("minPrice") minPrice: Double,
        @Param("maxPrice") maxPrice: Double
    ): List<Ticket>

    @Query("SELECT t FROM Ticket t WHERE t.booking.id = :bookingId AND t.travelClass = :travelClass")
    fun findByBookingIdAndTravelClass(
        @Param("bookingId") bookingId: Long,
        @Param("travelClass") travelClass: String
    ): List<Ticket>
}