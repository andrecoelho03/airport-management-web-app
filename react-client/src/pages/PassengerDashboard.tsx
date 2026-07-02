import { useEffect, useState } from "react"
import { PassengerCard } from "../components/PassengerCard/PassengerCard.tsx"
import { JourneyCard } from "../components/JourneyCard/JourneyCard.tsx"
import { BaggageCard } from "../components/BaggageCard/BaggageCard.tsx"
import { CountdownCard } from "../components/CountdownCard/CountdownCard.tsx"
import type { Journey } from "../models/journey.model.ts"
import { journeyService } from "../services/journeyService.ts"

interface PassengerDashboardProps {
    passengerId: number | null
}

export function PassengerDashboard({ passengerId }: PassengerDashboardProps) {
    const [journeys, setJourneys] = useState<Journey[] | null>(null)
    const [error, setError] = useState(false)

    useEffect(() => {
        journeyService.listJourneys()
            .then(setJourneys)
            .catch(() => setError(true))
    }, [])

    if (passengerId == null) {
        return (
            <div className="dashboard__notice">
                <i className="bi bi-exclamation-triangle"></i>
                <p>Your account is not linked to a passenger profile yet.</p>
            </div>
        )
    }

    return (
        <div className="dashboard__grid">
            <PassengerCard passengerId={passengerId} />

            <BaggageCard />

            <CountdownCard />

            <section className="dashboard__section">
                <h2 className="dashboard__section-title">Your Journeys</h2>
                {error && <p className="dashboard__error">Failed to load journeys.</p>}
                {journeys === null && !error && <p className="dashboard__loading">Loading journeys…</p>}
                {journeys && journeys.length === 0 && <p className="dashboard__loading">No journeys yet.</p>}
                {journeys && journeys.length > 0 && (
                    <div className="dashboard__journeys">
                        {journeys.map(journey => (
                            <JourneyCard key={journey.id} initialJourney={journey} />
                        ))}
                    </div>
                )}
            </section>
        </div>
    )
}
