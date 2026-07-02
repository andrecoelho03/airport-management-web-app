import { useEffect, useState } from "react"
import { FlightCard } from "../components/FlightCard/FlightCard.tsx"
import type { Flight } from "../models/flight.model.ts"
import { flightService } from "../services/flightService.ts"

export function AdminDashboard() {
    const [flights, setFlights] = useState<Flight[] | null>(null)
    const [error, setError] = useState(false)

    useEffect(() => {
        flightService.listFlights()
            .then(setFlights)
            .catch(() => setError(true))
    }, [])

    return (
        <section className="dashboard__section">
            <h2 className="dashboard__section-title">All Flights</h2>
            {error && <p className="dashboard__error">Failed to load flights.</p>}
            {flights === null && !error && <p className="dashboard__loading">Loading flights…</p>}
            {flights && flights.length === 0 && <p className="dashboard__loading">No flights yet.</p>}
            {flights && flights.length > 0 && (
                <div className="dashboard__journeys">
                    {flights.map(flight => (
                        <FlightCard key={flight.id} initialFlight={flight} />
                    ))}
                </div>
            )}
        </section>
    )
}
