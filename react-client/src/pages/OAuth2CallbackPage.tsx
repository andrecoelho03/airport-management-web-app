import { useEffect, useContext } from "react"
import { useNavigate, useSearchParams } from "react-router-dom"
import { AuthContext } from "../context/AuthContext.tsx"
import type { User } from "../models/user.model.ts"

export function OAuth2CallbackPage() {
    const [searchParams] = useSearchParams()
    const { setSessionFromOAuth } = useContext(AuthContext)!
    const navigate = useNavigate()

    useEffect(() => {
        const error = searchParams.get("oauth_error")
        if (error) {
            console.error("OAuth error:", error)
            navigate("/login?error=" + encodeURIComponent(error))
            return
        }

        const token = searchParams.get("token")
        const id = searchParams.get("id")
        const username = searchParams.get("username")
        const role = searchParams.get("role")
        const passengerId = searchParams.get("passengerId")
        const airlineId = searchParams.get("airlineId")

        if (!token || !id || !username || !role) {
            navigate("/login")
            return
        }

        const user: User = {
            id: Number(id),
            username,
            role,
            passengerId: passengerId ? Number(passengerId) : null,
            airlineId: airlineId ? Number(airlineId) : null,
            token,
        }

        setSessionFromOAuth(user)
        navigate("/dashboard")
    }, [])

    return <p>Authenticating...</p>
}
