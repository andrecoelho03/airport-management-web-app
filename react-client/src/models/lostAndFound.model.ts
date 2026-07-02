export interface LostAndFound {
    id: number
    description: string
    status: string
    baggageClaimId: number
    passengerId: number
    itemId: number | null
}
