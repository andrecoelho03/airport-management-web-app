package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.Terminal

@Repository
interface TerminalRepository : JpaRepository<Terminal, Long> {

    fun findByName(name: String): List<Terminal>

    @Query("SELECT t FROM Terminal t WHERE t.name LIKE %:name%")
    fun findByNameContaining(@Param("name") name: String): List<Terminal>
}