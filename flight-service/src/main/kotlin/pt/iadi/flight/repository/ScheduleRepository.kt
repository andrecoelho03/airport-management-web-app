package pt.iadi.flight.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.flight.domain.Schedule
import java.time.LocalDateTime

@Repository
interface ScheduleRepository : JpaRepository<Schedule, Long> {

    @Query("SELECT s FROM Schedule s WHERE s.departure >= :startDate AND s.departure <= :endDate")
    fun findByDepartureBetween(
        @Param("startDate") startDate: LocalDateTime,
        @Param("endDate") endDate: LocalDateTime
    ): List<Schedule>

    @Query("SELECT s FROM Schedule s WHERE s.arrival >= :startDate AND s.arrival <= :endDate")
    fun findByArrivalBetween(
        @Param("startDate") startDate: LocalDateTime,
        @Param("endDate") endDate: LocalDateTime
    ): List<Schedule>

    @Query("SELECT s FROM Schedule s WHERE s.operationDays = :operationDays")
    fun findByOperationDays(@Param("operationDays") operationDays: Int): List<Schedule>
}