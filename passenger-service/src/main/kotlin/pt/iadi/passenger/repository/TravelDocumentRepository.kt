package pt.iadi.passenger.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.passenger.domain.TravelDocument

@Repository
interface TravelDocumentRepository : JpaRepository<TravelDocument, Long> {

    fun findByPassengerId(passengerId: Long): List<TravelDocument>

    @Query("SELECT td FROM TravelDocument td WHERE td.type = :type")
    fun findByType(@Param("type") type: String): List<TravelDocument>

    @Query("SELECT td FROM TravelDocument td WHERE td.issueCountry = :issueCountry")
    fun findByIssueCountry(@Param("issueCountry") issueCountry: String): List<TravelDocument>

    @Query("SELECT td FROM TravelDocument td WHERE td.documentNumber = :documentNumber")
    fun findByDocumentNumber(@Param("documentNumber") documentNumber: String): List<TravelDocument>

    @Query("SELECT td FROM TravelDocument td WHERE td.passenger.id = :passengerId AND td.type = :type")
    fun findByPassengerIdAndType(
        @Param("passengerId") passengerId: Long,
        @Param("type") type: String
    ): List<TravelDocument>
}