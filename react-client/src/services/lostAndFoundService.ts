import type { LostAndFound } from "../models/lostAndFound.model.ts"
import { getToken } from "./session.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function listReports(): Promise<LostAndFound[]> {
    const response = await fetch(`${API_GATEWAY_URL}/api/lost-and-found`, {
        headers: { 'Authorization': `Bearer ${getToken()}` }
    })

    if (!response.ok) {
        throw new Error(`Failed to fetch lost & found reports (${response.status})`)
    }

    return await response.json() as LostAndFound[]
}

export const lostAndFoundService = { listReports }
