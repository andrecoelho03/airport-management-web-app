import type { BaggageClaim, Item } from "../models/baggageClaim.model.ts"
import { getToken } from "./session.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function listBaggageClaims(): Promise<BaggageClaim[]> {
    const response = await fetch(`${API_GATEWAY_URL}/api/baggage-claims`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to list baggage claims (${response.status})`)
    }

    return await response.json() as BaggageClaim[]
}

async function getBaggageClaim(id: number): Promise<BaggageClaim> {
    const response = await fetch(`${API_GATEWAY_URL}/api/baggage-claims/${id}`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to fetch baggage claim (${response.status})`)
    }

    return await response.json() as BaggageClaim
}

async function listItems(baggageClaimId: number): Promise<Item[]> {
    const response = await fetch(`${API_GATEWAY_URL}/api/items?baggageClaimId=${baggageClaimId}`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to list items (${response.status})`)
    }

    return await response.json() as Item[]
}

export const baggageService = { listBaggageClaims, getBaggageClaim, listItems }
