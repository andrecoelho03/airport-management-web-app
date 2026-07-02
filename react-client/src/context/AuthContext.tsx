import * as React from 'react'
import type {User} from "../models/user.model.ts";
import {authService} from "../services/authService.ts";
import {SESSION_KEY} from "../services/session.ts";

type AuthContextType = {
    session: User | undefined;
    login: (username: string, password: string) => Promise<boolean>;
    setSessionFromOAuth: (user: User) => void;
    logout: () => void;
}

export const AuthContext = React.createContext<AuthContextType | null>(null)

function loadSession(): User | undefined {
    const stored = sessionStorage.getItem(SESSION_KEY)
    return stored ? JSON.parse(stored) : undefined
}

export function AuthProvider({children} : { children: React.ReactNode}) {
    const [session, setSession] = React.useState<User | undefined>(loadSession)

    function setUserSession(user: User | undefined) {
        if (user) sessionStorage.setItem(SESSION_KEY, JSON.stringify(user))
        else sessionStorage.removeItem(SESSION_KEY)
        setSession(user)
    }

    async function login(username: string, password: string): Promise<boolean> {
        try {
            const data = await authService.staffLogin({username, password})
            setUserSession({
                id: data.id,
                username: data.username,
                role: data.role,
                passengerId: data.passengerId,
                airlineId: data.airlineId,
                token: data.token
            })
            return true
        } catch {
            return false
        }
    }

    function setSessionFromOAuth(user: User) {
        setUserSession(user)
    }

    function logout() {
        setUserSession(undefined)
    }

    return (
        <AuthContext.Provider value={{ session, login, setSessionFromOAuth, logout }}>
            {children}
        </AuthContext.Provider>
    )
}
