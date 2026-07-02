package pt.iadi.baggage.domain

import jakarta.persistence.*
import pt.iadi.baggage.dto.ItemResponse

@Entity
@Table(name = "item")
class Item(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "tag_number", unique = true, nullable = false)
    val tagNumber: Int,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "claim_id", nullable = false)
    val baggageClaim: BaggageClaim,

    @OneToMany(mappedBy = "item", cascade = [CascadeType.ALL], orphanRemoval = true)
    val transits: MutableList<Transit> = mutableListOf()
) {
    fun toResponse(): ItemResponse = ItemResponse(
        id = id,
        tagNumber = tagNumber,
        baggageClaimId = baggageClaim.id,
    )
}