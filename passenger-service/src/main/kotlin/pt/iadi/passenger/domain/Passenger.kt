package pt.iadi.passenger.domain
 
import jakarta.persistence.*
import pt.iadi.passenger.dto.PassengerResponse
import pt.iadi.passenger.dto.TravelDocumentResponse

@Entity
@Table(name = "passenger")
class Passenger(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
 
    @Column(name = "email", unique = true, nullable = true)
    var email: String? = null,

    @Column(name = "name", nullable = true)
    var name: String? = null,

    @OneToMany(mappedBy = "passenger", cascade = [CascadeType.ALL], orphanRemoval = true)
    val travelDocuments: MutableList<TravelDocument> = mutableListOf()
) {
    fun toResponse(): PassengerResponse {
        return PassengerResponse(
            id = id,
            email = email,
            name = name,
            travelDocuments = travelDocuments.map { doc ->
                TravelDocumentResponse(
                    id = doc.id,
                    type = doc.type,
                    issueCountry = doc.issueCountry,
                    documentNumber = doc.documentNumber
                )
            }
        )
    }
}