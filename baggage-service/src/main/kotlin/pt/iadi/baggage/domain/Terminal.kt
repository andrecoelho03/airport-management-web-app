package pt.iadi.baggage.domain

import jakarta.persistence.*

@Entity
@Table(name = "terminal")
class Terminal(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @Column(name = "name", nullable = false)
    var name: String,

    @OneToMany(mappedBy = "terminal", cascade = [CascadeType.ALL], orphanRemoval = true)
    val handlingZones: MutableList<HandlingZone> = mutableListOf()
)