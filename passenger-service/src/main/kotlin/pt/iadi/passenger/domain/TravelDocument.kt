package pt.iadi.passenger.domain
 
import jakarta.persistence.*

@Entity
@Table(name = "travel_document")
class TravelDocument(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
 
    @Column(name = "type", nullable = false)
    var type: String,
 
    @Column(name = "issue_country", nullable = false)
    val issueCountry: String,
 
    @Column(name = "document_number", nullable = false)
    var documentNumber: String,
 
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "passenger_id", nullable = false)
    val passenger: Passenger
)