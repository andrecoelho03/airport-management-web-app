package pt.iadi.baggage.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import pt.iadi.baggage.domain.Item
import java.util.*

@Repository
interface ItemRepository : JpaRepository<Item, Long> {

    fun findByBaggageClaimId(baggageClaimId: Long): List<Item>

    fun findByTagNumber(tagNumber: Int): Optional<Item>

    @Query("SELECT i FROM Item i WHERE i.baggageClaim.id = :claimId")
    fun findAllByClaimId(@Param("claimId") claimId: Long): List<Item>

    @Query("SELECT i FROM Item i WHERE i.tagNumber >= :minTag AND i.tagNumber <= :maxTag")
    fun findByTagNumberRange(
        @Param("minTag") minTag: Int,
        @Param("maxTag") maxTag: Int
    ): List<Item>
}