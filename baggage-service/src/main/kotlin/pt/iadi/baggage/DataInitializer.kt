package pt.iadi.baggage

import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component
import pt.iadi.baggage.domain.BaggageClaim
import pt.iadi.baggage.domain.HandlingZone
import pt.iadi.baggage.domain.Item
import pt.iadi.baggage.domain.LostAndFound
import pt.iadi.baggage.domain.Terminal
import pt.iadi.baggage.repository.BaggageClaimRepository
import pt.iadi.baggage.repository.LostAndFoundRepository
import pt.iadi.baggage.repository.TerminalRepository

@Component
@Profile("!test")
class DataInitializer(
    private val baggageClaimRepository: BaggageClaimRepository,
    private val terminalRepository: TerminalRepository,
    private val lostAndFoundRepository: LostAndFoundRepository
) : ApplicationRunner {

    override fun run(args: ApplicationArguments) {
        seedTerminals()
        seedBaggageClaims()
        seedLostAndFoundReports()
    }

    private fun seedTerminals() {
        if (terminalRepository.count() > 0) return

        val t1 = Terminal(name = "Terminal 1")
        t1.handlingZones.add(HandlingZone(name = "Zone A", type = "ARRIVAL", terminal = t1))
        t1.handlingZones.add(HandlingZone(name = "Zone B", type = "DEPARTURE", terminal = t1))
        terminalRepository.save(t1)

        val t2 = Terminal(name = "Terminal 2")
        t2.handlingZones.add(HandlingZone(name = "Zone C", type = "ARRIVAL", terminal = t2))
        t2.handlingZones.add(HandlingZone(name = "Zone D", type = "TRANSFER", terminal = t2))
        terminalRepository.save(t2)

        val t3 = Terminal(name = "Terminal 3")
        t3.handlingZones.add(HandlingZone(name = "Zone E", type = "ARRIVAL", terminal = t3))
        terminalRepository.save(t3)

        println("[DataInitializer] Seeded ${terminalRepository.count()} terminals")
    }

    private fun seedBaggageClaims() {
        if (baggageClaimRepository.count() > 0) return

        val claim1 = BaggageClaim(receiptIssued = true, passengerId = 1L, bookingId = 1L, flightId = 1L)
        claim1.items.add(Item(tagNumber = 10001, baggageClaim = claim1))
        baggageClaimRepository.save(claim1)

        val claim2 = BaggageClaim(receiptIssued = false, passengerId = 2L, bookingId = 2L, flightId = 2L)
        claim2.items.add(Item(tagNumber = 10002, baggageClaim = claim2))
        claim2.items.add(Item(tagNumber = 10003, baggageClaim = claim2))
        baggageClaimRepository.save(claim2)

        val claim3 = BaggageClaim(receiptIssued = false, passengerId = 3L, bookingId = 3L, flightId = 3L)
        claim3.items.add(Item(tagNumber = 10004, baggageClaim = claim3))
        baggageClaimRepository.save(claim3)

        // Claim 4: passengeiro 4, flight 4 (TP205 LIS->MAD) — TEM Lost & Found
        val claim4 = BaggageClaim(receiptIssued = false, passengerId = 4L, bookingId = 4L, flightId = 4L)
        claim4.items.add(Item(tagNumber = 20001, baggageClaim = claim4))
        claim4.items.add(Item(tagNumber = 20002, baggageClaim = claim4))
        baggageClaimRepository.save(claim4)

        // Claim 5: passengeiro 4, flight 5 (TP410 LIS->JFK) — SEM Lost & Found
        val claim5 = BaggageClaim(receiptIssued = true, passengerId = 4L, bookingId = 5L, flightId = 5L)
        claim5.items.add(Item(tagNumber = 20003, baggageClaim = claim5))
        baggageClaimRepository.save(claim5)

        println("[DataInitializer] Seeded ${baggageClaimRepository.count()} baggage claims")
    }

    private fun seedLostAndFoundReports() {
        if (lostAndFoundRepository.count() > 0) return

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Black hard-shell suitcase with red ribbon, brand Samsonite",
                status = "INVESTIGATING",
                baggageClaimId = 1L,
                passengerId = 1L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Blue Adidas backpack with laptop inside",
                status = "MATCHED",
                itemId = 2L,
                baggageClaimId = 2L,
                passengerId = 2L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Brown leather travel bag with initials M.S.",
                status = "RESOLVED",
                itemId = 4L,
                baggageClaimId = 3L,
                passengerId = 3L
            )
        )

        lostAndFoundRepository.save(
            LostAndFound(
                description = "Red hard-shell trolley suitcase with white sticker, brand Delsey",
                status = "INVESTIGATING",
                baggageClaimId = 4L,
                passengerId = 4L
            )
        )

        println("[DataInitializer] Seeded ${lostAndFoundRepository.count()} lost & found reports")
    }
}
