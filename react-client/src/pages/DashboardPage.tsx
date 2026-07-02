import { useContext } from "react"
import { Navigate } from "react-router-dom"
import { AuthContext } from "../context/AuthContext.tsx"
import { DashboardHeader } from "../components/DashboardHeader/DashboardHeader.tsx"
import { PassengerDashboard } from "./PassengerDashboard.tsx"
import { AdminDashboard } from "./AdminDashboard.tsx"
import "./DashboardPage.css"

export function DashboardPage() {
    const { session } = useContext(AuthContext)!

    if (!session) return <Navigate to="/login"/>

    return (
        <div className="dashboard">
            <DashboardHeader />

            <main className="dashboard__main">
                {session.role === 'PASSENGER' && (
                    <PassengerDashboard passengerId={session.passengerId} />
                )}
                {session.role === 'AIRPORT_ADMIN' && (
                    <AdminDashboard />
                )}
                {session.role !== 'PASSENGER' && session.role !== 'AIRPORT_ADMIN' && (
                    <div className="dashboard__placeholder">
                        <i className="bi bi-tools"></i>
                        <p>Dashboard for role <strong>{session.role}</strong> not available.</p>
                    </div>
                )}
            </main>
        </div>
    )
}
