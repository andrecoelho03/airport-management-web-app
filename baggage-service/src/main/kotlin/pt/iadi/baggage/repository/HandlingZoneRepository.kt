package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.HandlingZone

@Repository
interface HandlingZoneRepository : JpaRepository<HandlingZone, Long> {

    fun findByTerminalId(terminalId: Long): List<HandlingZone>

    fun findByName(name: String): List<HandlingZone>

    fun findByType(type: String): List<HandlingZone>

    @Query("SELECT hz FROM HandlingZone hz WHERE hz.terminal.id = :terminalId AND hz.type = :type")
    fun findByTerminalIdAndType(
        @Param("terminalId") terminalId: Long,
        @Param("type") type: String
    ): List<HandlingZone>

    @Query("SELECT hz FROM HandlingZone hz WHERE hz.name LIKE %:name%")
    fun findByNameContaining(@Param("name") name: String): List<HandlingZone>
}