import type { StaffLoginRequestDto, AuthResponseDto, ErrorResponseDto } from "./authService.dto.ts"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

async function staffLogin(request: StaffLoginRequestDto): Promise<AuthResponseDto> {
    const response = await fetch(`${API_GATEWAY_URL}/api/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(request)
    })

    if (!response.ok) {
        const err = await response.json().catch(() => ({})) as ErrorResponseDto
        throw new Error(err.message ?? err.error ?? `Login failed (${response.status})`)
    }

    return await response.json() as AuthResponseDto
}

export const authService = { staffLogin }
