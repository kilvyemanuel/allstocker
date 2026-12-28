import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { listarCategorias, salvarCategoria } from '../../api/catalogo'
import CategoriasPage from './CategoriasPage'

vi.mock('../../api/catalogo', () => ({ listarCategorias: vi.fn(), salvarCategoria: vi.fn() }))
vi.mock('../../auth/usePodeEditarCatalogo', () => ({ usePodeEditarCatalogo: () => true }))

beforeEach(() => {
    vi.mocked(listarCategorias).mockResolvedValue([{ id: '1', nome: 'Bebidas' }])
})

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

function criar(nome: string) {
    fireEvent.click(screen.getByRole('button', { name: /nova categoria/i }))
    fireEvent.change(screen.getByLabelText('Nome'), { target: { value: nome } })
    fireEvent.click(screen.getByRole('button', { name: 'Salvar' }))
}

test('lista e cria categoria', async () => {
    vi.mocked(salvarCategoria).mockResolvedValue({ id: '2', nome: 'Limpeza' })
    render(<CategoriasPage />)
    expect(await screen.findByText('Bebidas')).toBeDefined()

    criar('  Limpeza ')

    await vi.waitFor(() => expect(listarCategorias).toHaveBeenCalledTimes(2))
    expect(salvarCategoria).toHaveBeenCalledWith('Limpeza', undefined)
    expect(screen.queryByRole('dialog')).toBeNull()
})

test('mostra o erro da API e mantém o formulário aberto', async () => {
    vi.mocked(salvarCategoria).mockRejectedValue(new Error('Já existe uma categoria com esse nome'))
    render(<CategoriasPage />)

    criar('Bebidas')

    expect(await screen.findByText('Já existe uma categoria com esse nome')).toBeDefined()
    expect(screen.getByRole('dialog')).toBeDefined()
})
