import { useEffect, useReducer, useState, useRef } from "react"
import type { Flight } from "../../models/flight.model.ts"
import type { Journey } from "../../models/journey.model.ts"
import { journeyService } from "../../services/journeyService.ts"
import { flightService } from "../../services/flightService.ts"
import "./CountdownCard.css"

// Only show countdown for these statuses
const COUNTDOWNABLE = new Set(["SCHEDULED", "BOARDING", "DELAYED"])

type NextFlight = { journey: Journey; flight: Flight }

type State =
    | { status: "loading" }
    | { status: "none" }           // no upcoming flight
    | { status: "ready"; data: NextFlight }
    | { status: "error"; error: string }

type Action =
    | { type: "FETCH_START" }
    | { type: "FETCH_NONE" }
    | { type: "FETCH_SUCCESS"; data: NextFlight }
    | { type: "FETCH_ERROR"; error: string }

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "FETCH_START":   return { status: "loading" }
        case "FETCH_NONE":    return { status: "none" }
        case "FETCH_SUCCESS": return { status: "ready", data: action.data }
        case "FETCH_ERROR":   return { status: "error", error: action.error }
        default:              return state
    }
}

function pad(n: number): string {
    return String(Math.max(0, n)).padStart(2, "0")
}

function getSecondsUntil(dateStr: string): number {
    return Math.floor((new Date(dateStr).getTime() - Date.now()) / 1000)
}

function formatCountdown(totalSeconds: number): { h: string; m: string; s: string } {
    const abs = Math.max(0, totalSeconds)
    const h = Math.floor(abs / 3600)
    const m = Math.floor((abs % 3600) / 60)
    const s = abs % 60
    return { h: pad(h), m: pad(m), s: pad(s) }
}

function formatDateTime(value: string | undefined): string {
    if (!value) return "—"
    const d = new Date(value)
    if (isNaN(d.getTime())) return value
    return d.toLocaleString()
}

export function CountdownCard() {
    const [state, dispatch] = useReducer(reducer, { status: "loading" })
    const [needsRefresh, setNeedsRefresh] = useState(true)
    const [seconds, setSeconds] = useState<number | null>(null)
    const intervalRef = useRef<ReturnType<typeof setInterval> | null>(null)

    // Fetch next upcoming flight
    useEffect(() => {
        if (!needsRefresh) return
        dispatch({ type: "FETCH_START" })

        journeyService.listJourneys()
            .then(journeys => {
                const upcoming = journeys.filter(j => COUNTDOWNABLE.has(j.state) || true)
                return Promise.all(
                    upcoming.map(j =>
                        flightService.getFlight(j.flightId)
                            .then(flight => ({ journey: j, flight }))
                            .catch(() => null)
                    )
                )
            })
            .then(results => {
                const valid = results.filter(
                    (r): r is NextFlight =>
                        r !== null && COUNTDOWNABLE.has(r.flight.status)
                )
                // Pick the one with the earliest departure
                if (valid.length === 0) {
                    dispatch({ type: "FETCH_NONE" })
                } else {
                    const next = valid.reduce((a, b) =>
                        new Date(a.flight.scheduleDeparture) <= new Date(b.flight.scheduleDeparture) ? a : b
                    )
                    dispatch({ type: "FETCH_SUCCESS", data: next })
                    setSeconds(getSecondsUntil(next.flight.scheduleDeparture))
                }
                setNeedsRefresh(false)
            })
            .catch(exception => {
                dispatch({ type: "FETCH_ERROR", error: exception.message })
                setNeedsRefresh(false)
            })
    }, [needsRefresh])

    // Countdown tick
    useEffect(() => {
        if (state.status !== "ready") return

        if (intervalRef.current) clearInterval(intervalRef.current)

        intervalRef.current = setInterval(() => {
            setSeconds(prev => (prev !== null ? prev - 1 : null))
        }, 1000)

        return () => {
            if (intervalRef.current) clearInterval(intervalRef.current)
        }
    }, [state.status])

    const loading = state.status === "loading"
    const countdown = seconds !== null ? formatCountdown(seconds) : null

    const badgeClass = state.status === "ready"
        ? `countdown-card__flight-badge--${state.data.flight.status.toLowerCase()}`
        : ""

    return (
        <div className="countdown-card">
            <div className="countdown-card__header">
                <div className="countdown-card__icon">
                    <i className="bi bi-clock-fill"></i>
                </div>
                <div>
                    <h2 className="countdown-card__title">Next Flight</h2>
                    <p className="countdown-card__subtitle">Time until your next departure</p>
                </div>
            </div>

            {state.status === "loading" && (
                <p className="countdown-card__status">Loading…</p>
            )}

            {state.status === "error" && (
                <p className="countdown-card__status countdown-card__status--error">{state.error}</p>
            )}

            {state.status === "none" && (
                <p className="countdown-card__status">No upcoming flights.</p>
            )}

            {state.status === "ready" && countdown && (
                <div className="countdown-card__flight">
                    <div className="countdown-card__route">
                        <span>{state.data.flight.origin}</span>
                        <i className="bi bi-arrow-right countdown-card__route-arrow"></i>
                        <span>{state.data.flight.destination}</span>
                    </div>

                    <div className="countdown-card__meta">
                        <div className="countdown-card__field">
                            <span className="countdown-card__label">Flight</span>
                            <span className="countdown-card__value">{state.data.flight.flightNumber}</span>
                        </div>
                        <div className="countdown-card__field">
                            <span className="countdown-card__label">Departure</span>
                            <span className="countdown-card__value">{formatDateTime(state.data.flight.scheduleDeparture)}</span>
                        </div>
                    </div>

                    <div className="countdown-card__timer">
                        <span className="countdown-card__timer-label">Departing in</span>

                        <div className="countdown-card__timer-digits">
                            <div className="countdown-card__unit">
                                <div className="countdown-card__digit">{countdown.h}</div>
                                <span className="countdown-card__unit-label">hours</span>
                            </div>
                            <span className="countdown-card__colon">:</span>
                            <div className="countdown-card__unit">
                                <div className="countdown-card__digit">{countdown.m}</div>
                                <span className="countdown-card__unit-label">min</span>
                            </div>
                            <span className="countdown-card__colon">:</span>
                            <div className="countdown-card__unit">
                                <div className="countdown-card__digit">{countdown.s}</div>
                                <span className="countdown-card__unit-label">sec</span>
                            </div>
                        </div>

                        <span className={`countdown-card__flight-badge ${badgeClass}`}>
                            <i className="bi bi-circle-fill" style={{ fontSize: ".45rem" }}></i>
                            {state.data.flight.status.replace("_", " ")}
                        </span>
                    </div>
                </div>
            )}

            <div style={{ display: "flex", justifyContent: "flex-end" }}>
                <button
                    className="journey-card__refresh"
                    onClick={() => setNeedsRefresh(true)}
                    disabled={loading}
                >
                    <i className={`bi ${loading ? "bi-arrow-repeat journey-card__spin" : "bi-arrow-clockwise"}`}></i>
                    {loading ? "Refreshing…" : "Refresh"}
                </button>
            </div>
        </div>
    )
}
