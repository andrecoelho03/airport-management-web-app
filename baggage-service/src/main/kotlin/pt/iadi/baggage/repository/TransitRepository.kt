package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.Transit
import java.time.LocalDateTime

@Repository
interface TransitRepository : JpaRepository<Transit, Long> {

    fun findByItemId(itemId: Long): List<Transit>

    fun findByHandlingZoneId(handlingZoneId: Long): List<Transit>

    @Query("SELECT t FROM Transit t WHERE t.timestamp >= :startTime AND t.timestamp <= :endTime")
    fun findByTimestampBetween(
        @Param("startTime") startTime: LocalDateTime,
        @Param("endTime") endTime: LocalDateTime
    ): List<Transit>

    @Query("SELECT t FROM Transit t WHERE t.item.id = :itemId ORDER BY t.timestamp ASC")
    fun findByItemIdOrderByTimestamp(@Param("itemId") itemId: Long): List<Transit>

    @Query("SELECT t FROM Transit t WHERE t.handlingZone.id = :zoneId AND t.timestamp >= :startTime")
    fun findByHandlingZoneIdAndTimestampAfter(
        @Param("zoneId") handlingZoneId: Long,
        @Param("startTime") startTime: LocalDateTime
    ): List<Transit>
}