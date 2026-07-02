package pt.iadi.airline

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import pt.iadi.airline.domain.AircraftType
import pt.iadi.airline.domain.Airline
import pt.iadi.airline.repository.AircraftTypeRepository
import pt.iadi.airline.repository.AirlineRepository

import org.springframework.context.annotation.Profile

@Component
@Profile("!test")
class DataInitializer(
    private val airlineRepository: AirlineRepository,
    private val aircraftTypeRepository: AircraftTypeRepository
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (airlineRepository.count() > 0) return

        // TAP Air Portugal
        val tap = airlineRepository.save(
            Airline(name = "TAP Air Portugal", iataCode = "TP")
        )
        aircraftTypeRepository.save(AircraftType(model = "Airbus A320", airline = tap))
        aircraftTypeRepository.save(AircraftType(model = "Airbus A330", airline = tap))

        // Ryanair
        val ryanair = airlineRepository.save(
            Airline(name = "Ryanair", iataCode = "FR")
        )
        aircraftTypeRepository.save(AircraftType(model = "Boeing 737-800", airline = ryanair))
        aircraftTypeRepository.save(AircraftType(model = "Boeing 737 MAX 8", airline = ryanair))

        // EasyJet
        val easyjet = airlineRepository.save(
            Airline(name = "EasyJet", iataCode = "U2")
        )
        aircraftTypeRepository.save(AircraftType(model = "Airbus A319", airline = easyjet))
        aircraftTypeRepository.save(AircraftType(model = "Airbus A321", airline = easyjet))

        println("[DataInitializer] Seeded ${airlineRepository.count()} airlines with aircraft types")
    }
}
