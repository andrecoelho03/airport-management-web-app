export interface User {
    id: number,
    username: string,
    role: string,
    passengerId: number | null,
    airlineId: number | null,
    token: string
}