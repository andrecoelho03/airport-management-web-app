import type { Journey } from "../models/journey.model.ts"
import { getToken } from "./session.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function listJourneys(): Promise<Journey[]> {
    const response = await fetch(`${API_GATEWAY_URL}/api/journeys`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to list journeys (${response.status})`)
    }

    return await response.json() as Journey[]
}

async function getJourney(id: number): Promise<Journey> {
    const response = await fetch(`${API_GATEWAY_URL}/api/journeys/${id}`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to fetch journey (${response.status})`)
    }

    return await response.json() as Journey
}

export const journeyService = { listJourneys, getJourney }
