import { Route, Routes } from 'react-router'
import LoginPage from './features/auth/LoginPage'
import HomePage from './features/home/HomePage'
import ProtectedRoute from './auth/ProtectedRoute'

export default function App() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/" element={<HomePage />} />
      </Route>
    </Routes>
  )
}