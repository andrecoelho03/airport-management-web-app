import { useEffect, useReducer, useState } from "react"
import type { BaggageClaim, Item } from "../../models/baggageClaim.model.ts"
import type { Flight } from "../../models/flight.model.ts"
import type { LostAndFound } from "../../models/lostAndFound.model.ts"
import { baggageService } from "../../services/baggageService.ts"
import { flightService } from "../../services/flightService.ts"
import { lostAndFoundService } from "../../services/lostAndFoundService.ts"
import "./BaggageCard.css"

type ClaimWithItems = BaggageClaim & { items: Item[]; flight: Flight | null; lostAndFound: LostAndFound | null }

type State =
    | { status: "loading" }
    | { status: "success"; claims: ClaimWithItems[] }
    | { status: "error"; error: string }

type Action =
    | { type: "FETCH_START" }
    | { type: "FETCH_SUCCESS"; claims: ClaimWithItems[] }
    | { type: "FETCH_ERROR"; error: string }

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "FETCH_START":   return { status: "loading" }
        case "FETCH_SUCCESS": return { status: "success", claims: action.claims }
        case "FETCH_ERROR":   return { status: "error", error: action.error }
        default:              return state
    }
}

export function BaggageCard() {
    const [state, dispatch] = useReducer(reducer, { status: "loading" })
    const [needsRefresh, setNeedsRefresh] = useState(true)

    useEffect(() => {
        if (!needsRefresh) return
        dispatch({ type: "FETCH_START" })
        Promise.all([
            baggageService.listBaggageClaims(),
            lostAndFoundService.listReports().catch(() => [] as LostAndFound[])
        ])
            .then(([claims, reports]) =>
                Promise.all(
                    claims.map(claim =>
                        Promise.all([
                            baggageService.listItems(claim.id).catch(() => [] as Item[]),
                            flightService.getFlight(claim.flightId).catch(() => null)
                        ]).then(([items, flight]) => ({
                            ...claim,
                            items,
                            flight,
                            lostAndFound: reports.find(r => r.baggageClaimId === claim.id) ?? null
                        }))
                    )
                )
            )
            .then(claimsWithItems => {
                dispatch({ type: "FETCH_SUCCESS", claims: claimsWithItems })
                setNeedsRefresh(false)
            })
            .catch(exception => {
                dispatch({ type: "FETCH_ERROR", error: exception.message })
                setNeedsRefresh(false)
            })
    }, [needsRefresh])

    const loading = state.status === "loading"

    return (
        <div className="baggage-card">
            <div className="baggage-card__header">
                <div className="baggage-card__icon">
                    <i className="bi bi-luggage-fill"></i>
                </div>
                <div>
                    <h2 className="baggage-card__title">Your Baggage</h2>
                    <p className="baggage-card__subtitle">Baggage claims and registered items</p>
                </div>
            </div>

            {state.status === "loading" && (
                <p className="baggage-card__status">Loading baggage…</p>
            )}

            {state.status === "error" && (
                <p className="baggage-card__status baggage-card__status--error">{state.error}</p>
            )}

            {state.status === "success" && state.claims.length === 0 && (
                <p className="baggage-card__status">No baggage claims found.</p>
            )}

            {state.status === "success" && state.claims.length > 0 && (
                <div className="baggage-card__claims">
                    {state.claims.map(claim => (
                        <div key={claim.id} className="baggage-card__claim">
                            <div className="baggage-card__claim-header">
                                <span className="baggage-card__claim-id">Claim #{claim.id}</span>
                                <span className={`baggage-card__receipt baggage-card__receipt--${claim.receiptIssued ? 'issued' : 'pending'}`}>
                                    <i className={`bi ${claim.receiptIssued ? 'bi-check-circle-fill' : 'bi-clock'}`}></i>
                                    {claim.receiptIssued ? 'Receipt issued' : 'Pending'}
                                </span>
                            </div>

                            <div className="baggage-card__claim-grid">
                                <div className="baggage-card__field">
                                    <span className="baggage-card__label">Flight</span>
                                    {claim.flight ? (
                                        <span className="baggage-card__value">
                                            {claim.flight.flightNumber}
                                            <span className="baggage-card__route"> · {claim.flight.origin} → {claim.flight.destination}</span>
                                        </span>
                                    ) : (
                                        <span className="baggage-card__value">#{claim.flightId}</span>
                                    )}
                                </div>
                                <div className="baggage-card__field">
                                    <span className="baggage-card__label">Booking</span>
                                    <span className="baggage-card__value">#{claim.bookingId}</span>
                                </div>
                            </div>

                            {claim.lostAndFound && (
                                <div className="baggage-card__lost">
                                    <p className="baggage-card__lost-label">
                                        <i className="bi bi-exclamation-triangle-fill"></i>
                                        Lost & Found Report
                                        <span className={`baggage-card__lost-status baggage-card__lost-status--${claim.lostAndFound.status.toLowerCase()}`}>
                                            {claim.lostAndFound.status}
                                        </span>
                                    </p>
                                    <p className="baggage-card__lost-description">"{claim.lostAndFound.description}"</p>
                                </div>
                            )}

                            <div className="baggage-card__items">
                                <p className="baggage-card__items-title">Registered Items</p>
                                {claim.items.length === 0 ? (
                                    <p className="baggage-card__items-empty">No items registered.</p>
                                ) : (
                                    <ul className="baggage-card__items-list">
                                        {claim.items.map(item => (
                                            <li key={item.id} className="baggage-card__item">
                                                <i className="bi bi-tag-fill"></i>
                                                Tag #{item.tagNumber}
                                            </li>
                                        ))}
                                    </ul>
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}

            <div className="baggage-card__footer">
                <button
                    className="baggage-card__refresh"
                    onClick={() => setNeedsRefresh(true)}
                    disabled={loading}
                >
                    <i className={`bi ${loading ? 'bi-arrow-repeat baggage-card__spin' : 'bi-arrow-clockwise'}`}></i>
                    {loading ? 'Refreshing…' : 'Refresh'}
                </button>
            </div>
        </div>
    )
}
