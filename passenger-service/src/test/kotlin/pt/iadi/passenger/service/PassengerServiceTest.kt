package pt.iadi.passenger.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import pt.iadi.passenger.domain.Passenger
import pt.iadi.passenger.domain.TravelDocument
import pt.iadi.passenger.dto.CreatePassengerRequest
import pt.iadi.passenger.dto.CreateTravelDocumentRequest
import pt.iadi.passenger.dto.SearchPassengerRequest
import pt.iadi.passenger.repository.PassengerRepository

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PassengerServiceTest {

    @Autowired
    lateinit var passengerService: PassengerService

    @Autowired
    lateinit var passengerRepository: PassengerRepository

    private lateinit var passenger: Passenger

    @BeforeEach
    fun setup() {
        val newPassenger = Passenger(email = "johndoe@gmail.com")
        val travelDoc = TravelDocument(
            type = "PASSPORT",
            issueCountry = "PT",
            documentNumber = "123456",
            passenger = newPassenger
        )

        newPassenger.travelDocuments.add(travelDoc)

        passenger = passengerRepository.save(newPassenger)
    }

    @Test
    fun `get passenger by id returns passenger`() {
        val result = passengerService.getPassengerById(passenger.id)

        assertNotNull(result)
        assertEquals(passenger.id, result.id)
        assertEquals("johndoe@gmail.com", result.email)
        assertEquals(1, result.travelDocuments.size)
        assertEquals("123456", result.travelDocuments[0].documentNumber)
    }

    @Test
    fun `get passenger by unknown id throws exception`() {
        assertThrows<NoSuchElementException> {
            passengerService.getPassengerById(999L)
        }
    }

    @Test
    fun `search passengers without filters returns all passengers`() {
        val result = passengerService.searchPassengers(SearchPassengerRequest())

        assertTrue(result.isNotEmpty())
        assertEquals("johndoe@gmail.com", result.find { it.id == passenger.id }?.email)
    }

    @Test
    fun `search passengers by email returns matching passenger`() {
        val result = passengerService.searchPassengers(
            SearchPassengerRequest(email = "johndoe@gmail.com")
        )

        assertEquals(1, result.size)
        assertEquals(passenger.id, result[0].id)
    }

    @Test
    fun `search passengers by document number returns matching passenger`() {
        val result = passengerService.searchPassengers(
            SearchPassengerRequest(documentNumber = "123456")
        )

        assertEquals(1, result.size)
        assertEquals(passenger.id, result[0].id)
        assertEquals("123456", result[0].travelDocuments[0].documentNumber)
    }

    @Test
    fun `createPassenger creates new passenger when email not in use`() {
        val result = passengerService.createPassenger(
            CreatePassengerRequest(email = "newuser@example.com", name = "New User")
        )

        assertNotNull(result.id)
        assertEquals("newuser@example.com", result.email)
    }

    @Test
    fun `createPassenger returns existing passenger when email already exists`() {
        val first = passengerService.createPassenger(
            CreatePassengerRequest(email = "duplicate@example.com", name = null)
        )
        val second = passengerService.createPassenger(
            CreatePassengerRequest(email = "duplicate@example.com", name = null)
        )

        assertEquals(first.id, second.id)
    }

    @Test
    fun `createPassenger updates name when existing passenger has no name`() {
        passengerService.createPassenger(
            CreatePassengerRequest(email = "named@example.com", name = null)
        )
        val updated = passengerService.createPassenger(
            CreatePassengerRequest(email = "named@example.com", name = "Newly Named")
        )

        assertEquals("Newly Named", updated.name)
    }

    @Test
    fun `addTravelDocument adds document to existing passenger`() {
        val result = passengerService.addTravelDocument(
            passenger.id,
            CreateTravelDocumentRequest(type = "ID_CARD", issueCountry = "PT", documentNumber = "ID999999")
        )

        assertEquals("ID_CARD", result.type)
        assertEquals("PT", result.issueCountry)
        assertEquals("ID999999", result.documentNumber)
    }

    @Test
    fun `addTravelDocument throws exception when passenger not found`() {
        assertThrows<NoSuchElementException> {
            passengerService.addTravelDocument(
                999L,
                CreateTravelDocumentRequest(type = "PASSPORT", issueCountry = "PT", documentNumber = "PT000001")
            )
        }
    }
}
