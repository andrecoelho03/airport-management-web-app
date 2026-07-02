export interface StaffLoginRequestDto {
    username: string
    password: string
}

export interface AuthResponseDto {
    id: number
    username: string
    role: string
    passengerId: number | null
    airlineId: number | null
    token: string
}

export interface ErrorResponseDto {
    message?: string
    error?: string
}
