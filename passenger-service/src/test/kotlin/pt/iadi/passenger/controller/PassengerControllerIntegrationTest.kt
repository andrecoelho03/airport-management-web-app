package pt.iadi.passenger.controller

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import org.springframework.transaction.annotation.Transactional
import pt.iadi.passenger.domain.Passenger
import pt.iadi.passenger.domain.TravelDocument
import pt.iadi.passenger.repository.PassengerRepository
import pt.iadi.passenger.repository.TravelDocumentRepository

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PassengerControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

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
    @WithMockUser(roles = ["PASSENGER"])
    fun `get passenger by id returns passenger`() {
        mvc.perform(get("/api/passengers/{id}", passenger.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(passenger.id))
            .andExpect(jsonPath("$.email").value("johndoe@gmail.com"))
            .andExpect(jsonPath("$.travelDocuments[0].type").value("PASSPORT"))
            .andExpect(jsonPath("$.travelDocuments[0].issueCountry").value("PT"))
            .andExpect(jsonPath("$.travelDocuments[0].documentNumber").value("123456"))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `get passenger by unknown id returns not found`() {
        mvc.perform(get("/api/passengers/{id}", 999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.error").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Passenger ID 999 not found"))
    }

    @Test
    fun `get passenger without role returns unauthorized`() {
        mvc.perform(get("/api/passengers/{id}", passenger.id))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `search passengers by email returns matching passenger`() {
        mvc.perform(get("/api/passengers").param("email", "johndoe@gmail.com"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(passenger.id))
            .andExpect(jsonPath("$[0].email").value("johndoe@gmail.com"))
    }

    @Test
    @WithMockUser(roles = ["CHECKIN_AGENT"])
    fun `search passengers by document number returns matching passenger`() {
        mvc.perform(get("/api/passengers").param("documentNumber", "123456"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].id").value(passenger.id))
            .andExpect(jsonPath("$[0].travelDocuments[0].documentNumber").value("123456"))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `search passengers as passenger returns forbidden`() {
        mvc.perform(get("/api/passengers").param("email", "johndoe@gmail.com"))
            .andExpect(status().isForbidden)
    }


}
