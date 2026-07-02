package pt.iadi.baggage.domain

import jakarta.persistence.*

@Entity
@Table(name = "handling_zone")
class HandlingZone(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "name", nullable = false)
    var name: String,

    @Column(name = "type", nullable = false)
    var type: String,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "terminal_id", nullable = false)
    val terminal: Terminal,

    @OneToMany(mappedBy = "handlingZone", cascade = [CascadeType.ALL], orphanRemoval = true)
    val transits: MutableList<Transit> = mutableListOf()
)