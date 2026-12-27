import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { listarCategorias, listarProdutos } from '../../api/catalogo'
import ProdutosPage from './ProdutosPage'

vi.mock('../../api/catalogo', () => ({
    listarCategorias: vi.fn(),
    listarProdutos: vi.fn(),
    salvarProduto: vi.fn(),
}))
vi.mock('../../auth/usePodeEditarCatalogo', () => ({ usePodeEditarCatalogo: () => false }))

beforeEach(() => {
    vi.mocked(listarCategorias).mockResolvedValue([{ id: 'c1', nome: 'Bebidas' }])
    vi.mocked(listarProdutos).mockResolvedValue({ content: [], page: { number: 0, totalPages: 0, totalElements: 0 } })
})

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

test('busca por nome e filtra por categoria', async () => {
    render(<ProdutosPage />)
    await screen.findByRole('option', { name: 'Bebidas' })

    fireEvent.change(screen.getByLabelText('Filtrar por categoria'), { target: { value: 'c1' } })
    fireEvent.change(screen.getByLabelText('Buscar por nome'), { target: { value: 'suco' } })
    fireEvent.click(screen.getByRole('button', { name: /buscar/i }))

    await vi.waitFor(() =>
        expect(listarProdutos).toHaveBeenLastCalledWith({ busca: 'suco', categoriaId: 'c1', page: 0 }))
})

test('quem não pode editar não vê o botão de cadastro', async () => {
    render(<ProdutosPage />)

    expect(await screen.findByText('Nenhum produto encontrado.')).toBeDefined()
    expect(screen.queryByRole('button', { name: /novo produto/i })).toBeNull()
})
