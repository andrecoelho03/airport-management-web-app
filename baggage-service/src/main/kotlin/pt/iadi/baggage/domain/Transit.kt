package pt.iadi.baggage.domain

import jakarta.persistence.*
import java.time.LocalDateTime

@Entity
@Table(name = "transit")
class Transit(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "timestamp", nullable = false)
    val timestamp: LocalDateTime,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id", nullable = false)
    val item: Item,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id", nullable = false)
    val handlingZone: HandlingZone
)