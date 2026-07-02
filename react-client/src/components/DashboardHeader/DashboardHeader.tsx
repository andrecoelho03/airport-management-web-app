import { useContext } from "react"
import { useNavigate } from "react-router-dom"
import { AuthContext } from "../../context/AuthContext.tsx"
import "./DashboardHeader.css"

export function DashboardHeader() {
    const { session, logout } = useContext(AuthContext)!
    const navigate = useNavigate()

    function handleLogout() {
        logout()
        navigate('/login')
    }

    if (!session) return null

    return (
        <header className="dashboard-header">
            <div className="dashboard-header__brand">
                <i className="bi bi-airplane-engines-fill"></i>
                <span>AirportMS</span>
            </div>
            <div className="dashboard-header__user">
                <span className="dashboard-header__user-name">{session.username}</span>
                <span className="dashboard-header__user-role">{session.role}</span>
                <button className="dashboard-header__logout" onClick={handleLogout}>
                    <i className="bi bi-box-arrow-right"></i>
                    Logout
                </button>
            </div>
        </header>
    )
}
