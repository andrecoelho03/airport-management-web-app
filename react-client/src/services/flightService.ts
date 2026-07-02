import type { Flight } from "../models/flight.model.ts"
import type { UpdateFlightStatusRequest } from "./flightService.dto.ts"
import { getToken } from "./session.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function getFlight(id: number): Promise<Flight> {
    const response = await fetch(`${API_GATEWAY_URL}/api/flights/${id}`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to fetch flight (${response.status})`)
    }

    return await response.json() as Flight
}

async function listFlights(): Promise<Flight[]> {
    const response = await fetch(`${API_GATEWAY_URL}/api/flights`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to list flights (${response.status})`)
    }

    return await response.json() as Flight[]
}

async function updateStatus(id: number, status: string): Promise<Flight> {
    const body: UpdateFlightStatusRequest = { status }
    const response = await fetch(`${API_GATEWAY_URL}/api/flights/${id}`, {
        method: 'PATCH',
        headers: {
            'Authorization': `Bearer ${getToken()}`,
            'Content-Type': 'application/json'
        },
        body: JSON.stringify(body)
    })

    if (!response.ok) {
        throw new Error(`Failed to update flight status (${response.status})`)
    }

    return await response.json() as Flight
}

export const flightService = { getFlight, listFlights, updateStatus }
