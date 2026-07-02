import { useRef, useState, useContext, useEffect } from "react"
import { useNavigate } from "react-router-dom"
import { AuthContext } from "../context/AuthContext.tsx"
import { Button } from "../components/Button/Button.tsx"
import { Input } from "../components/Input/Input.tsx"
import "./LoginPage.css"

const API_GATEWAY_URL = import.meta.env.VITE_API_GATEWAY_URL

export function LoginPage() {
    const { session, login } = useContext(AuthContext)!
    const usernameRef = useRef<HTMLInputElement>(null)
    const passwordRef = useRef<HTMLInputElement>(null)
    const [error, setError] = useState(false)
    const navigate = useNavigate()

    useEffect(() => {
        if (session) navigate('/dashboard')
    }, [session, navigate])

    async function handleLogin() {
        const username = usernameRef.current?.value ?? ''
        const password = passwordRef.current?.value ?? ''
        const success = await login(username, password)
        if (!success) setError(true)
    }

    function handleGithubLogin() {
        window.location.href = `${API_GATEWAY_URL}/oauth2/authorization/github`
    }

    return (
        <div className="login-page">
            <div className="login-page__wrapper">

                <div className="login-page__brand">
                    <div className="login-page__brand-icon">
                        <i className="bi bi-airplane-engines-fill"></i>
                    </div>
                    <h1 className="login-page__brand-title">AirportMS</h1>
                    <p className="login-page__brand-subtitle">Airport Management System</p>
                </div>

                <div className="login-page__card">

                    {error && (
                        <div className="login-page__error">
                            <i className="bi bi-exclamation-circle-fill"></i>
                            Invalid credentials
                        </div>
                    )}

                    <div className="login-page__section">
                        <p className="login-page__section-title">Staff Sign In</p>

                        <form>
                            <Input
                                ref={usernameRef}
                                label="Username"
                                name="username"
                                type="text"
                                icon="bi-person"
                                placeholder="Enter username"
                                autoFocus
                                required
                            />
                            <Input
                                ref={passwordRef}
                                label="Password"
                                name="password"
                                type="password"
                                icon="bi-lock"
                                placeholder="Enter password"
                                required
                            />
                            <Button type="button" variant="primary" fullWidth icon="bi-box-arrow-in-right" onClick={handleLogin}>
                                Sign In
                            </Button>
                        </form>
                    </div>

                    <div className="login-page__divider">
                        <div className="login-page__divider-line"></div>
                        <span className="login-page__divider-text">or</span>
                        <div className="login-page__divider-line"></div>
                    </div>

                    <div className="login-page__section login-page__section--oauth">
                        <p className="login-page__section-title">Passenger Sign In</p>

                        <Button variant="github" fullWidth onClick={handleGithubLogin}>
                            <i className="bi bi-github"></i>
                            Continue with GitHub
                        </Button>

                        <p className="login-page__hint">
                            Passenger accounts are created automatically on first sign-in.
                        </p>
                    </div>
                </div>
            </div>
        </div>
    )
}
