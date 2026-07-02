package pt.iadi.flight

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import pt.iadi.flight.domain.Flight
import pt.iadi.flight.domain.Schedule
import pt.iadi.flight.repository.FlightRepository
import pt.iadi.flight.repository.ScheduleRepository
import java.time.LocalDateTime

@Component
class DataInitializer(
    private val flightRepository: FlightRepository,
    private val scheduleRepository: ScheduleRepository
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (flightRepository.count() > 0) return

        // Flight 1: TAP TP101 LIS -> LHR (airlineId=1, aircraftTypeId=1 = A320)
        val schedule1 = scheduleRepository.save(
            Schedule(
                departure = LocalDateTime.of(2026, 6, 15, 8, 0),
                arrival = LocalDateTime.of(2026, 6, 15, 10, 30),
                operationDays = 127  // all days
            )
        )
        flightRepository.save(
            Flight(
                flightNumber = "TP101",
                route = "LIS-LHR",
                origin = "Lisbon",
                destination = "London",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.of(2026, 6, 15, 8, 0),
                airlineId = 1L,
                schedule = schedule1,
                aircraftTypeId = 1L
            )
        )

        // Flight 2: Ryanair FR202 OPO -> BCN (airlineId=2, aircraftTypeId=3 = B737-800)
        val schedule2 = scheduleRepository.save(
            Schedule(
                departure = LocalDateTime.of(2026, 6, 16, 14, 30),
                arrival = LocalDateTime.of(2026, 6, 16, 16, 45),
                operationDays = 62   // Mon-Fri
            )
        )
        flightRepository.save(
            Flight(
                flightNumber = "FR202",
                route = "OPO-BCN",
                origin = "Porto",
                destination = "Barcelona",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.of(2026, 6, 16, 14, 30),
                airlineId = 2L,
                schedule = schedule2,
                aircraftTypeId = 3L
            )
        )

        // Flight 3: EasyJet U2303 LIS -> CDG (airlineId=3, aircraftTypeId=5 = A319)
        val schedule3 = scheduleRepository.save(
            Schedule(
                departure = LocalDateTime.of(2026, 6, 17, 11, 0),
                arrival = LocalDateTime.of(2026, 6, 17, 13, 20),
                operationDays = 127
            )
        )
        flightRepository.save(
            Flight(
                flightNumber = "U2303",
                route = "LIS-CDG",
                origin = "Lisbon",
                destination = "Paris",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.of(2026, 6, 17, 11, 0),
                airlineId = 3L,
                schedule = schedule3,
                aircraftTypeId = 5L
            )
        )

        // Flight 4: TAP TP205 LIS -> MAD — passenger 4 , SCHEDULED
        val schedule4 = scheduleRepository.save(
            Schedule(
                departure = LocalDateTime.of(2026, 6, 20, 9, 45),
                arrival = LocalDateTime.of(2026, 6, 20, 11, 15),
                operationDays = 127
            )
        )
        flightRepository.save(
            Flight(
                flightNumber = "TP205",
                route = "LIS-MAD",
                origin = "Lisbon",
                destination = "Madrid",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.of(2026, 6, 20, 9, 45),
                airlineId = 1L,
                schedule = schedule4,
                aircraftTypeId = 1L
            )
        )

        // Flight 5: TAP TP410 LIS -> JFK — passenger 4, BOARDING
        val schedule5 = scheduleRepository.save(
            Schedule(
                departure = LocalDateTime.of(2026, 7, 5, 11, 30),
                arrival = LocalDateTime.of(2026, 7, 5, 20, 0),
                operationDays = 62
            )
        )
        flightRepository.save(
            Flight(
                flightNumber = "TP410",
                route = "LIS-JFK",
                origin = "Lisbon",
                destination = "New York",
                status = "SCHEDULED",
                dateOfOperation = LocalDateTime.of(2026, 7, 5, 11, 30),
                airlineId = 1L,
                schedule = schedule5,
                aircraftTypeId = 2L
            )
        )

        println("[DataInitializer] Seeded ${flightRepository.count()} flights")
    }
}
