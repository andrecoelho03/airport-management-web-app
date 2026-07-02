package pt.iadi.baggage.domain

import jakarta.persistence.*
import pt.iadi.baggage.dto.LostAndFoundResponse

@Entity
@Table(name = "lost_and_found")
class LostAndFound(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "description", nullable = false)
    var description: String,

    @Column(name = "status", nullable = false)
    var status: String,

    @Column(name = "item_id")
    var itemId: Long? = null,

    @Column(name = "claim_id", nullable = false)
    val baggageClaimId: Long,  // VFK (Baggage Micro-Service)

    @Column(name = "passenger_id", nullable = false)
    val passengerId: Long  // VFK (Passenger Micro-Service)
) {
    fun toResponse() = LostAndFoundResponse(
        id = id,
        description = description,
        status = status,
        baggageClaimId = baggageClaimId,
        passengerId = passengerId,
        itemId = itemId
    )
}