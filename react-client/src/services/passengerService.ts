import type { Passenger } from "../models/passenger.model.ts"
import { getToken } from "./session.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function getPassenger(id: number): Promise<Passenger> {
    const response = await fetch(`${API_GATEWAY_URL}/api/passengers/${id}`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to fetch passenger (${response.status})`)
    }

    return await response.json() as Passenger
}

export const passengerService = { getPassenger }
