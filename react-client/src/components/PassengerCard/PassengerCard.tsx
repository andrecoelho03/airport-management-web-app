import { useEffect, useReducer } from "react"
import type { Passenger } from "../../models/passenger.model.ts"
import { passengerService } from "../../services/passengerService.ts"
import "./PassengerCard.css"

interface PassengerCardProps {
    passengerId: number
}

type State =
    | { status: "loading" }
    | { status: "success"; passenger: Passenger }
    | { status: "error"; error: string }

type Action =
    | { type: "FETCH_START" }
    | { type: "FETCH_SUCCESS"; payload: Passenger }
    | { type: "FETCH_ERROR"; payload: string }

function reducer(state: State, action: Action): State {
    switch (action.type) {
        case "FETCH_START":   return { status: "loading" }
        case "FETCH_SUCCESS": return { status: "success", passenger: action.payload }
        case "FETCH_ERROR":   return { status: "error", error: action.payload }
        default:              return state
    }
}

export function PassengerCard({ passengerId }: PassengerCardProps) {
    const [state, dispatch] = useReducer(reducer, { status: "loading" })

    useEffect(() => {
        dispatch({ type: "FETCH_START" })
        passengerService.getPassenger(passengerId)
            .then(p => dispatch({ type: "FETCH_SUCCESS", payload: p }))
            .catch(e => dispatch({ type: "FETCH_ERROR", payload: e.message }))
    }, [passengerId])

    return (
        <div className="passenger-card">
            <div className="passenger-card__header">
                <div className="passenger-card__avatar">
                    <i className="bi bi-person-fill"></i>
                </div>
                <div>
                    <h2 className="passenger-card__title">Personal Information</h2>
                    <p className="passenger-card__subtitle">Your account details</p>
                </div>
            </div>

            {state.status === "loading" && <p className="passenger-card__status">Loading…</p>}
            {state.status === "error" && <p className="passenger-card__status passenger-card__status--error">{state.error}</p>}

            {state.status === "success" && (
                <div className="passenger-card__body">
                    <div className="passenger-card__row">
                        <span className="passenger-card__label">Name</span>
                        <span className="passenger-card__value">{state.passenger.name ?? '—'}</span>
                    </div>
                    <div className="passenger-card__row">
                        <span className="passenger-card__label">Email</span>
                        <span className="passenger-card__value">{state.passenger.email ?? '—'}</span>
                    </div>
                    <div className="passenger-card__row">
                        <span className="passenger-card__label">Passenger ID</span>
                        <span className="passenger-card__value">#{state.passenger.id}</span>
                    </div>

                    <div className="passenger-card__docs">
                        <p className="passenger-card__docs-title">Travel Documents</p>
                        {state.passenger.travelDocuments.length === 0 ? (
                            <p className="passenger-card__status">No documents on file.</p>
                        ) : (
                            <ul className="passenger-card__docs-list">
                                {state.passenger.travelDocuments.map(travelDoc => (
                                    <li key={travelDoc.id} className="passenger-card__doc">
                                        <i className="bi bi-card-text"></i>
                                        <span>{travelDoc.type} · {travelDoc.issueCountry} · {travelDoc.documentNumber}</span>
                                    </li>
                                ))}
                            </ul>
                        )}
                    </div>
                </div>
            )}
        </div>
    )
}
