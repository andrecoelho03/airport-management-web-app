package pt.iadi.airline.controller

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
import pt.iadi.airline.domain.AircraftType
import pt.iadi.airline.domain.Airline
import pt.iadi.airline.repository.AircraftTypeRepository
import pt.iadi.airline.repository.AirlineRepository

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // so every test is rollback
class AirlineControllerIntegrationTest {

    @Autowired
    lateinit var mvc: MockMvc

    @Autowired
    lateinit var airlineRepository: AirlineRepository

    @Autowired
    lateinit var aircraftTypeRepository: AircraftTypeRepository

    private lateinit var airline: Airline
    private lateinit var aircraftType: AircraftType

    @BeforeEach
    fun setup() {
        airline = airlineRepository.save(
            Airline(
                name = "TAP Air Portugal",
                iataCode = "TP"
            )
        )

        aircraftType = aircraftTypeRepository.save(
            AircraftType(
                model = "Airbus A320",
                airline = airline
            )
        )
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `get airline by id returns airline`() {
        mvc.perform(get("/api/airlines/{id}", airline.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(airline.id))
            .andExpect(jsonPath("$.name").value("TAP Air Portugal"))
            .andExpect(jsonPath("$.iataCode").value("TP"))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `get airline by unknown id returns not found`() {
        mvc.perform(get("/api/airlines/{id}", 999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Airline ID 999 not found"))
    }

    @Test
    fun `get airline without role returns unauthorized`() {
        mvc.perform(get("/api/airlines/{id}", airline.id))
            .andExpect(status().isUnauthorized)
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `get aircraft type by id returns aircraft type for airline`() {
        mvc.perform(get("/api/airlines/{id}/aircraft-types/{typeId}", airline.id, aircraftType.id))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.id").value(aircraftType.id))
            .andExpect(jsonPath("$.model").value("Airbus A320"))
            .andExpect(jsonPath("$.airlineId").value(airline.id))
    }

    @Test
    @WithMockUser(roles = ["PASSENGER"])
    fun `get airline type by unknown id returns not found`() {
        mvc.perform(get("/api/airlines/{id}/aircraft-types/{typeId}", airline.id, 999L))
            .andExpect(status().isNotFound)
            .andExpect(jsonPath("$.code").value("NOT_FOUND"))
            .andExpect(jsonPath("$.message").value("Aircraft Type ID 999 not found"))
    }

    @Test
    fun `get airline type without role returns unauthorized`() {
        mvc.perform(get("/api/airlines/{id}/aircraft-types/{typeId}", airline.id, aircraftType.id))
            .andExpect(status().isUnauthorized)
    }
}
