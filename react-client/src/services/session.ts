export const SESSION_KEY = 'session_key'

interface StoredSession {
    token: string
    [key: string]: unknown
}

export function getToken(): string {
    const stored = sessionStorage.getItem(SESSION_KEY)
    if (!stored) throw new Error('Not authenticated')
    const session = JSON.parse(stored) as StoredSession
    return session.token
}
