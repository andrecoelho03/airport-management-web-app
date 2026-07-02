import { useEffect, useReducer } from "react"
import type { Flight } from "../../models/flight.model.ts"
import { flightService } from "../../services/flightService.ts"
import "./FlightCard.css"

interface FlightCardProps {
    initialFlight: Flight
}

type PendingRequest =
    | { kind: "refresh" }
    | { kind: "update"; target: string }

type State =
    | { status: "loading"; flight: Flight; request: PendingRequest }
    | { status: "success"; flight: Flight }
    | { status: "error"; flight: Flight; error: string }

type Action =
    | { type: "FETCH_START"; request: PendingRequest }
    | { type: "FETCH_SUCCESS"; flight: Flight }
    | { type: "FETCH_ERROR"; error: string }

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "FETCH_START":   return { status: "loading", flight: state.flight, request: action.request }
        case "FETCH_SUCCESS": return { status: "success", flight: action.flight }
        case "FETCH_ERROR":   return { status: "error", flight: state.flight, error: action.error }
        default:              return state
    }
}

const STATE_VARIANT: Record<string, string> = {
    SCHEDULED: 'state-scheduled',
    BOARDING: 'state-boarding',
    IN_FLIGHT: 'state-flying',
    ARRIVED: 'state-arrived',
    DELAYED: 'state-delayed',
    CANCELLED: 'state-cancelled'
}

const ALLOWED_TRANSITIONS: Record<string, string[]> = {
    SCHEDULED: ['BOARDING', 'DELAYED', 'CANCELLED'],
    BOARDING: ['IN_FLIGHT', 'DELAYED', 'CANCELLED'],
    IN_FLIGHT: ['ARRIVED', 'DELAYED'],
    DELAYED: ['SCHEDULED', 'BOARDING', 'IN_FLIGHT', 'CANCELLED'],
    ARRIVED: [],
    CANCELLED: []
}

function formatDateTime(value: string | undefined): string {
    if (!value) return '—'
    const d = new Date(value)
    if (isNaN(d.getTime())) return value
    return d.toLocaleString()
}

export function FlightCard({ initialFlight }: FlightCardProps) {
    const flightId = initialFlight.id
    const [state, dispatch] = useReducer(reducer, { status: "success", flight: initialFlight })

    const isRefreshing = state.status === "loading" && state.request.kind === "refresh"
    const updateTarget = state.status === "loading" && state.request.kind === "update" ? state.request.target : null

    useEffect(() => {
        if (!isRefreshing) return
        flightService.getFlight(flightId)
            .then(flight => dispatch({ type: "FETCH_SUCCESS", flight }))
            .catch(exception => dispatch({ type: "FETCH_ERROR", error: exception.message }))
    }, [isRefreshing, flightId])

    useEffect(() => {
        if (!updateTarget) return
        flightService.updateStatus(flightId, updateTarget)
            .then(flight => dispatch({ type: "FETCH_SUCCESS", flight }))
            .catch(exception => dispatch({ type: "FETCH_ERROR", error: exception.message }))
    }, [updateTarget, flightId])

    const { flight } = state
    const loading = state.status === "loading"
    const stateClass = STATE_VARIANT[flight.status] ?? 'state-default'
    const transitions = ALLOWED_TRANSITIONS[flight.status] ?? []

    return (
        <div className="flight-card">
            <div className="flight-card__header">
                <div>
                    <p className="flight-card__eyebrow">Flight #{flight.id}</p>
                    <h3 className="flight-card__route">
                        {flight.flightNumber} · {flight.origin} → {flight.destination}
                    </h3>
                </div>
                <span className={`flight-card__state flight-card__state--${stateClass}`}>
                    {flight.status.replace('_', ' ')}
                </span>
            </div>

            {state.status === "error" && <p className="flight-card__error">{state.error}</p>}

            <div className="flight-card__grid">
                <div className="flight-card__field">
                    <span className="flight-card__label">Route</span>
                    <span className="flight-card__value">{flight.route}</span>
                </div>
                <div className="flight-card__field">
                    <span className="flight-card__label">Date</span>
                    <span className="flight-card__value">{formatDateTime(flight.dateOfOperation)}</span>
                </div>
                <div className="flight-card__field">
                    <span className="flight-card__label">Departure</span>
                    <span className="flight-card__value">{formatDateTime(flight.scheduleDeparture)}</span>
                </div>
                <div className="flight-card__field">
                    <span className="flight-card__label">Arrival</span>
                    <span className="flight-card__value">{formatDateTime(flight.scheduleArrival)}</span>
                </div>
            </div>

            {transitions.length > 0 && (
                <div className="flight-card__actions">
                    <p className="flight-card__actions-title">Change status</p>
                    <div className="flight-card__actions-row">
                        {transitions.map(target => (
                            <button
                                key={target}
                                className="flight-card__action"
                                disabled={loading}
                                onClick={() => dispatch({ type: "FETCH_START", request: { kind: "update", target } })}
                            >
                                {target.replace('_', ' ')}
                            </button>
                        ))}
                    </div>
                </div>
            )}

            <div className="flight-card__footer">
                <button
                    className="flight-card__refresh"
                    onClick={() => dispatch({ type: "FETCH_START", request: { kind: "refresh" } })}
                    disabled={loading}
                >
                    <i className={`bi ${loading ? 'bi-arrow-repeat flight-card__spin' : 'bi-arrow-clockwise'}`}></i>
                    {loading ? 'Refreshing…' : 'Refresh'}
                </button>
            </div>
        </div>
    )
}
