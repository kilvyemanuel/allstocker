import { Route, Routes } from 'react-router'
import ProtectedRoute from './auth/ProtectedRoute'
import Layout from './components/Layout'
import LoginPage from './features/auth/LoginPage'
import CategoriasPage from './features/categorias/CategoriasPage'
import HomePage from './features/home/HomePage'
import ProdutosPage from './features/produtos/ProdutosPage'
import UsuariosPage from './features/usuarios/UsuariosPage'
import AdminRoute from './auth/AdminRoute'

export default function App() {
    return (
        <Routes>
            <Route path="/login" element={<LoginPage />} />

            <Route element={<ProtectedRoute />}>
                <Route element={<Layout />}>
                    <Route path="/" element={<HomePage />} />
                    <Route path="/produtos" element={<ProdutosPage />} />
                    <Route path="/categorias" element={<CategoriasPage />} />
                    <Route element={<AdminRoute />}>
                        <Route path="/usuarios" element={<UsuariosPage />} />
                    </Route>
                </Route>
            </Route>
        </Routes>
    )
}