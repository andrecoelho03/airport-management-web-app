package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.LostAndFound

@Repository
interface LostAndFoundRepository : JpaRepository<LostAndFound, Long> {

    fun findByPassengerId(passengerId: Long): List<LostAndFound>

    fun findByStatus(status: String): List<LostAndFound>

    fun findByItemId(itemId: Long): List<LostAndFound>

    fun findByBaggageClaimId(baggageClaimId: Long): List<LostAndFound>

    @Query("SELECT lf FROM LostAndFound lf WHERE lf.description LIKE %:description%")
    fun findByDescriptionContaining(@Param("description") description: String): List<LostAndFound>

    @Query("SELECT lf FROM LostAndFound lf WHERE lf.passengerId = :passengerId AND lf.status = :status")
    fun findByPassengerIdAndStatus(
        @Param("passengerId") passengerId: Long,
        @Param("status") status: String
    ): List<LostAndFound>

    @Query("SELECT lf FROM LostAndFound lf WHERE lf.itemId IS NULL AND lf.status = :status")
    fun findUnmatchedByStatus(@Param("status") status: String): List<LostAndFound>

    @Query("SELECT lf FROM LostAndFound lf WHERE lf.itemId IS NOT NULL")
    fun findMatched(): List<LostAndFound>
}