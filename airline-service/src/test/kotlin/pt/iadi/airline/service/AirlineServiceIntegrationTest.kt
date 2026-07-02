package pt.iadi.airline.service

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.test.context.ActiveProfiles
import org.springframework.transaction.annotation.Transactional
import pt.iadi.airline.domain.AircraftType
import pt.iadi.airline.domain.Airline
import pt.iadi.airline.repository.AircraftTypeRepository
import pt.iadi.airline.repository.AirlineRepository

@SpringBootTest
@ActiveProfiles("test")
@Transactional // so every test is rollback
class AirlineServiceIntegrationTest {

    @Autowired
    lateinit var airlineService: AirlineService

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
    fun `getAirlineById returns airline when found`() {
        val result = airlineService.getAirlineById(airline.id)

        assertNotNull(result)
        assertEquals("TAP Air Portugal", result.name)
        assertEquals("TP", result.iataCode)
    }

    @Test
    fun `getAirlineById throws exception when not found`() {
        assertThrows<NoSuchElementException> {
            airlineService.getAirlineById(999L)
        }
    }

    @Test
    fun `getAircraftTypeById returns type when found and belongs to airline`() {
        val result = airlineService.getAircraftTypeById(airline.id, aircraftType.id)

        assertNotNull(result)
        assertEquals("Airbus A320", result.model)
        assertEquals(airline.id, result.airlineId)
    }

    @Test
    fun `getAircraftTypeById throws exception when airline not found`() {
        assertThrows<NoSuchElementException> {
            airlineService.getAircraftTypeById(999L, aircraftType.id)
        }
    }

    @Test
    fun `getAircraftTypeById throws exception when type not found`() {
        assertThrows<NoSuchElementException> {
            airlineService.getAircraftTypeById(airline.id, 999L)
        }
    }

    @Test
    fun `getAircraftTypeById throws exception when type belongs to different airline`() {
        val newAirline = airlineRepository.save(Airline(name = "American Airlines", iataCode = "AA"))
        val newAircraftType = aircraftTypeRepository.save(AircraftType(model = "Airbus A321", airline = newAirline))

        assertThrows<NoSuchElementException> {
            airlineService.getAircraftTypeById(airline.id, newAircraftType.id)
        }
    }
}
