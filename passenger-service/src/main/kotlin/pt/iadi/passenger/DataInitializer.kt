package pt.iadi.passenger

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.stereotype.Component
import pt.iadi.passenger.domain.Passenger
import pt.iadi.passenger.domain.TravelDocument
import pt.iadi.passenger.repository.PassengerRepository

@Component
class DataInitializer(
    private val passengerRepository: PassengerRepository
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        if (passengerRepository.count() > 0) return

        // Passenger 1
        val p1 = Passenger(email = "ana.silva@email.com")
        p1.travelDocuments.add(
            TravelDocument(type = "PASSPORT", issueCountry = "PT", documentNumber = "PT123456", passenger = p1)
        )
        passengerRepository.save(p1)

        // Passenger 2
        val p2 = Passenger(email = "joao.costa@email.com")
        p2.travelDocuments.add(
            TravelDocument(type = "PASSPORT", issueCountry = "PT", documentNumber = "PT789012", passenger = p2)
        )
        p2.travelDocuments.add(
            TravelDocument(type = "ID_CARD", issueCountry = "PT", documentNumber = "12345678", passenger = p2)
        )
        passengerRepository.save(p2)

        // Passenger 3
        val p3 = Passenger(email = "maria.santos@email.com")
        p3.travelDocuments.add(
            TravelDocument(type = "PASSPORT", issueCountry = "ES", documentNumber = "ES654321", passenger = p3)
        )
        passengerRepository.save(p3)

        println("[DataInitializer] Seeded ${passengerRepository.count()} passengers")
    }
}
