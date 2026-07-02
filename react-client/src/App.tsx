import './App.css'
import {AuthContext, AuthProvider} from "./context/AuthContext.tsx";
import { BrowserRouter, Routes, Route, Navigate } from "react-router-dom";
import {LoginPage} from "./pages/LoginPage.tsx";
import {DashboardPage} from "./pages/DashboardPage.tsx";
import {OAuth2CallbackPage} from "./pages/OAuth2CallbackPage.tsx";
import {useContext} from "react";

function AppRoutes() {
    const { session } = useContext(AuthContext)!
    return (
        <Routes>
            <Route path="/login" element={ session ? <Navigate to="/dashboard" /> : <LoginPage/> } />
            <Route path="/oauth2/callback" element={<OAuth2CallbackPage/>} />
            <Route path="/dashboard" element={ session ? <DashboardPage/> : <Navigate to="/login" /> } />
            <Route path="*" element={ <Navigate to="/dashboard" /> } />
        </Routes>
    )
}

function App() {
  return (
    <AuthProvider>
        <BrowserRouter basename={import.meta.env.BASE_URL}>
            <AppRoutes/>
        </BrowserRouter>
    </AuthProvider>
  )
}

export default App
