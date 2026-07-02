export interface Flight {
    id: number
    flightNumber: string
    route: string
    origin: string
    destination: string
    status: string
    dateOfOperation: string
    airlineId: number
    aircraftTypeId: number
    scheduleDeparture: string
    scheduleArrival: string
    operationDays: number
}
