export interface Journey {
    id: number
    state: string
    bookingId: number
    flightId: number
    passengerId: number
    baggageClaimId: number | null
}
