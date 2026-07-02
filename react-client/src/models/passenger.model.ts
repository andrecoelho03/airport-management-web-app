export interface TravelDocument {
    id: number
    type: string
    issueCountry: string
    documentNumber: string
}

export interface Passenger {
    id: number
    email: string | null
    name: string | null
    travelDocuments: TravelDocument[]
}
