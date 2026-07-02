export interface BaggageClaim {
    id: number
    receiptIssued: boolean
    passengerId: number
    bookingId: number
    flightId: number
}

export interface Item {
    id: number
    tagNumber: number
    baggageClaimId: number
}
