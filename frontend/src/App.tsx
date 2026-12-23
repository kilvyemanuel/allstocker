import { Route, Routes } from 'react-router'
import LoginPage from './features/auth/LoginPage'
import HomePage from './features/home/HomePage'

export default function App() {
  return (
      <Routes>
        <Route path="/" element={<HomePage />} />
        <Route path="/login" element={<LoginPage />} />
      </Routes>
  )
}