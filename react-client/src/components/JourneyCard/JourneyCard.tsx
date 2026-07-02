import { useEffect, useReducer, useState } from "react"
import type { Journey } from "../../models/journey.model.ts"
import type { Flight } from "../../models/flight.model.ts"
import { journeyService } from "../../services/journeyService.ts"
import { flightService } from "../../services/flightService.ts"
import "./JourneyCard.css"

interface JourneyCardProps {
    initialJourney: Journey
}

type State =
    | { status: "loading"; journey: Journey }
    | { status: "success"; journey: Journey; flight: Flight }
    | { status: "error"; journey: Journey; error: string }

type Action =
    | { type: "FETCH_START" }
    | { type: "FETCH_SUCCESS"; journey: Journey; flight: Flight }
    | { type: "FETCH_ERROR"; error: string }

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "FETCH_START":
            return { status: "loading", journey: state.journey }
        case "FETCH_SUCCESS":
            return { status: "success", journey: action.journey, flight: action.flight }
        case "FETCH_ERROR":
            return { status: "error", journey: state.journey, error: action.error }
        default:
            return state
    }
}

const STATE_VARIANT: Record<string, string> = {
    BOOKED: 'state-booked',
    CHECKED_IN: 'state-checked-in',
    BAGGAGE_DROPPED: 'state-baggage',
    IN_FLIGHT: 'state-flying',
    ARRIVED: 'state-arrived',
    COMPLETED: 'state-completed'
}

function formatDateTime(value: string | undefined): string {
    if (!value) return '—'
    const d = new Date(value)
    if (isNaN(d.getTime())) return value
    return d.toLocaleString()
}

export function JourneyCard({ initialJourney }: JourneyCardProps) {
    const journeyId = initialJourney.id
    const [state, dispatch] = useReducer(reducer, { status: "loading", journey: initialJourney })
    const [needsRefresh, setNeedsRefresh] = useState(true)

    useEffect(() => {
        if (!needsRefresh) return
        dispatch({ type: "FETCH_START" })
        Promise.all([
            journeyService.getJourney(journeyId),
            flightService.getFlight(initialJourney.flightId)
        ])
            .then(([journey, flight]) => {
                dispatch({ type: "FETCH_SUCCESS", journey, flight })
                setNeedsRefresh(false)
            })
            .catch(exception => {
                dispatch({ type: "FETCH_ERROR", error: exception.message })
                setNeedsRefresh(false)
            })
    }, [journeyId, initialJourney.flightId, needsRefresh])

    const { journey } = state
    const flight = state.status === "success" ? state.flight : null
    const loading = state.status === "loading"
    const stateClass = STATE_VARIANT[journey.state] ?? 'state-default'

    return (
        <div className="journey-card">
            <div className="journey-card__header">
                <div>
                    <p className="journey-card__eyebrow">Journey #{journey.id}</p>
                    <h3 className="journey-card__route">
                        {flight ? `${flight.origin} → ${flight.destination}` : 'Loading route…'}
                    </h3>
                </div>
                <span className={`journey-card__state journey-card__state--${stateClass}`}>
                    {journey.state.replace('_', ' ')}
                </span>
            </div>

            {state.status === "error" && (
                <p className="journey-card__error">{state.error}</p>
            )}

            <div className="journey-card__grid">
                <div className="journey-card__field">
                    <span className="journey-card__label">Flight</span>
                    <span className="journey-card__value">{flight?.flightNumber ?? '—'}</span>
                </div>
                <div className="journey-card__field">
                    <span className="journey-card__label">Flight Status</span>
                    <span className="journey-card__value">{flight?.status ?? '—'}</span>
                </div>
                <div className="journey-card__field">
                    <span className="journey-card__label">Departure</span>
                    <span className="journey-card__value">{formatDateTime(flight?.scheduleDeparture)}</span>
                </div>
                <div className="journey-card__field">
                    <span className="journey-card__label">Arrival</span>
                    <span className="journey-card__value">{formatDateTime(flight?.scheduleArrival)}</span>
                </div>
                <div className="journey-card__field">
                    <span className="journey-card__label">Booking</span>
                    <span className="journey-card__value">#{journey.bookingId}</span>
                </div>
                <div className="journey-card__field">
                    <span className="journey-card__label">Baggage Claim</span>
                    <span className="journey-card__value">{journey.baggageClaimId ? `#${journey.baggageClaimId}` : '—'}</span>
                </div>
            </div>

            <div className="journey-card__footer">
                <button className="journey-card__refresh" onClick={() => setNeedsRefresh(true)} disabled={loading}>
                    <i className={`bi ${loading ? 'bi-arrow-repeat journey-card__spin' : 'bi-arrow-clockwise'}`}></i>
                    {loading ? 'Refreshing…' : 'Refresh'}
                </button>
            </div>
        </div>
    )
}
