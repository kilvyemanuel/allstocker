import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, Outlet } from 'react-router'
import { listarUsuarios } from '../../api/usuarios'
import UsuariosPage from './UsuariosPage'

vi.mock('../../api/usuarios', () => ({
    listarUsuarios: vi.fn(),
    cadastrarUsuario: vi.fn(),
    editarUsuario: vi.fn(),
    desativarUsuario: vi.fn()
}))

const administrador = {
    id: '1',
    nome: 'Administrador',
    email: 'admin@allstocker.local',
    perfil: 'ADMIN',
    ativo: true
}

function renderizarPagina() {
    vi.mocked(listarUsuarios).mockResolvedValue({
        content: [administrador],
        page: {
            size: 10,
            number: 0,
            totalElements: 1,
            totalPages: 1
        }
    })

    render(
        <MemoryRouter>
            <Routes>
                <Route element={<Outlet context={administrador} />}>
                    <Route path="/" element={<UsuariosPage />} />
                </Route>
            </Routes>
        </MemoryRouter>
    )
}

afterEach(() => {
    cleanup()
    vi.clearAllMocks()
})

describe('UsuariosPage', () => {

    it('exibe os usuários retornados pela API', async () => {
        renderizarPagina()

        const email = await screen.findByText('admin@allstocker.local')

        expect(email).toBeTruthy()
    })

    it('impede que o administrador desative a própria conta', async () => {
        renderizarPagina()

        const botao = await screen.findByRole<HTMLButtonElement>(
            'button',
            { name: 'Desativar Administrador' }
        )

        expect(botao.disabled).toBe(true)
    })

})