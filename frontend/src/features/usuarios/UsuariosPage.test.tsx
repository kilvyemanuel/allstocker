import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes, Outlet } from 'react-router'
import { listarUsuarios, editarUsuario } from '../../api/usuarios'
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

const usuarioInativo = {
    id: '2',
    nome: 'Carlos',
    email: 'carlos@example.com',
    perfil: 'VENDEDOR',
    ativo: false
}

const usuarioAtivo = {
    id: '3',
    nome: 'Maria',
    email: 'maria@example.com',
    perfil: 'VENDEDOR',
    ativo: true
}

function renderizarPagina() {
    vi.mocked(listarUsuarios).mockResolvedValue({
        content: [administrador, usuarioInativo, usuarioAtivo],
        page: {
            size: 10,
            number: 0,
            totalElements: 3,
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

        expect(
            await screen.findByText('admin@allstocker.local')
        ).toBeTruthy()
    })

    it('impede que o administrador desative a própria conta', async () => {
        renderizarPagina()

        const botao = await screen.findByRole<HTMLButtonElement>(
            'button',
            { name: 'Desativar Administrador' }
        )

        expect(botao.disabled).toBe(true)
    })

    it('oculta o perfil na edição da própria conta', async () => {
        renderizarPagina()

        fireEvent.click(
            await screen.findByRole('button', {
                name: 'Editar Administrador'
            })
        )

        const modal = screen.getByRole('dialog', {
            name: 'Editar usuário'
        })

        expect(within(modal).queryByLabelText('Perfil')).toBeNull()
        expect(within(modal).queryByLabelText('Usuário ativo')).toBeNull()
    })

    it('permite reativar um usuário inativo', async () => {
        renderizarPagina()

        vi.mocked(editarUsuario).mockResolvedValue({
            ...usuarioInativo,
            ativo: true
        })

        fireEvent.click(
            await screen.findByRole('button', {
                name: 'Editar Carlos'
            })
        )

        fireEvent.click(screen.getByLabelText('Usuário ativo'))

        fireEvent.click(
            screen.getByRole('button', {
                name: 'Salvar usuário'
            })
        )

        await waitFor(() => {
            expect(editarUsuario).toHaveBeenCalledWith('2', {
                nome: 'Carlos',
                email: 'carlos@example.com',
                perfil: 'VENDEDOR',
                ativo: true
            })
        })
    })

    it('abre o modal de confirmação de desativação', async () => {
        renderizarPagina()

        fireEvent.click(
            await screen.findByRole('button', {
                name: 'Desativar Maria'
            })
        )

        expect(
            screen.getByRole('dialog', {
                name: 'Desativar usuário'
            })
        ).toBeTruthy()
    })

})