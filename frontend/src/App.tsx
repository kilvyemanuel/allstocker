import { Route, Routes } from 'react-router'
import ProtectedRoute from './auth/ProtectedRoute'
import AdminRoute from './auth/AdminRoute'
import PerfilRoute from './auth/PerfilRoute'
import {
    perfisCaixa,
    perfisClientes,
    perfisCompras,
    perfisFornecedores,
    perfisOrcamentos,
    perfisVendas,
    perfisEstoque
} from './auth/permissoes'

import Layout from './components/Layout'
import LoginPage from './features/auth/LoginPage'
import CategoriasPage from './features/categorias/CategoriasPage'
import HomePage from './features/home/HomePage'
import ProdutosPage from './features/produtos/ProdutosPage'
import ClientesPage from './features/clientes/ClientesPage'
import FornecedoresPage from './features/fornecedores/FornecedoresPage'
import ComprasPage from './features/compras/ComprasPage'
import UsuariosPage from './features/usuarios/UsuariosPage'
import EstoquePage from './features/estoque/EstoquePage'
import NovaVendaPage from './features/vendas/NovaVendaPage'
import CaixaPage from './features/caixa/CaixaPage'
import OrcamentosPage from './features/orcamentos/OrcamentoPage'

export default function App() {
    return (
        <Routes>
            <Route path="/login" element={<LoginPage />} />

            <Route element={<ProtectedRoute />}>
                <Route element={<Layout />}>
                    <Route path="/" element={<HomePage />} />
                    <Route path="/produtos" element={<ProdutosPage />} />
                    <Route path="/categorias" element={<CategoriasPage />} />

                    <Route element={<PerfilRoute permitidos={perfisClientes} />}>
                        <Route path="/clientes" element={<ClientesPage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisFornecedores} />}>
                        <Route path="/fornecedores" element={<FornecedoresPage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisCompras} />}>
                        <Route path="/compras" element={<ComprasPage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisEstoque} />}>
                        <Route path="/estoque" element={<EstoquePage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisVendas} />}>
                        <Route path="/vendas/nova" element={<NovaVendaPage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisCaixa} />}>
                        <Route path="/caixa" element={<CaixaPage />} />
                    </Route>

                    <Route element={<PerfilRoute permitidos={perfisOrcamentos} />}>
                        <Route path="/orcamentos" element={<OrcamentosPage />} />
                    </Route>

                    <Route element={<AdminRoute />}>
                        <Route path="/usuarios" element={<UsuariosPage />} />
                    </Route>
                </Route>
            </Route>
        </Routes>
    )
}