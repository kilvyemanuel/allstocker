import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { registrarCompra } from '../../api/compras'
import ComprasPage from './ComprasPage'

vi.mock('../../api/compras', () => ({
    listarCompras: vi.fn().mockResolvedValue({ content: [], page: { number: 0, totalPages: 0, totalElements: 0 } }),
    listarFornecedoresAtivos: vi.fn().mockResolvedValue([{ id: 'f1', nome: 'Distribuidora' }]),
    listarProdutosAtivos: vi.fn().mockResolvedValue([{ id: 'p1', sku: 'A1', nome: 'Caneta' }]),
    registrarCompra: vi.fn().mockResolvedValue({})
}))

afterEach(cleanup)

describe('ComprasPage', () => {
    it('registra fornecedor, itens e custos', async () => {
        render(<ComprasPage />)

        fireEvent.click(screen.getByRole('button', { name: 'Nova compra' }))
        await screen.findByRole('option', { name: 'Distribuidora' })

        fireEvent.change(screen.getByLabelText('Fornecedor'), { target: { value: 'f1' } })
        fireEvent.change(screen.getByLabelText('Data'), { target: { value: '2026-01-10' } })
        fireEvent.change(screen.getByLabelText('Produto'), { target: { value: 'p1' } })
        fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '10' } })
        fireEvent.change(screen.getByLabelText('Custo unitário'), { target: { value: '2.5' } })

        fireEvent.change(screen.getByLabelText('Parcelas'), { target: { value: '2' } })
        fireEvent.change(screen.getByLabelText('Primeiro vencimento'), { target: { value: '2026-02-10' } })

        expect(screen.getByText(/Total:/).textContent).toContain('25,00')

        fireEvent.click(screen.getByRole('button', { name: 'Registrar compra' }))

        await waitFor(() => expect(registrarCompra).toHaveBeenCalledWith({
            fornecedorId: 'f1',
            data: '2026-01-10',
            itens: [{ produtoId: 'p1', quantidade: 10, custoUnitario: 2.5 }],
            parcelas: [
                { vencimento: '2026-02-10', valor: 12.5 },
                { vencimento: '2026-03-10', valor: 12.5 }
            ]
        }))
    })
})
