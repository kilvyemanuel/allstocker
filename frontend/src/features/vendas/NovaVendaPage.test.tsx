import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { afterEach, beforeEach, expect, test, vi } from 'vitest'
import { listarProdutosAtivos } from '../../api/compras'
import { confirmarVenda, listarClientesAtivos } from '../../api/vendas'
import NovaVendaPage from './NovaVendaPage'

vi.mock('../../api/compras', () => ({ listarProdutosAtivos: vi.fn() }))
vi.mock('../../api/vendas', () => ({ confirmarVenda: vi.fn(), listarClientesAtivos: vi.fn() }))

beforeEach(() => {
    vi.mocked(listarProdutosAtivos).mockResolvedValue([{
        id: 'p1', sku: 'CAN-001', codigoBarras: '789', nome: 'Caneta', unidade: 'UN', categoriaId: null,
        nomeCategoria: null, precoVenda: 10, estoqueMinimo: 0, saldo: 5, ativo: true,
    }])
    vi.mocked(listarClientesAtivos).mockResolvedValue([])
})

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

async function ler(codigo: string) {
    await screen.findByRole('option', { name: 'Caneta' })
    const leitor = screen.getByLabelText('Código de barras ou SKU')
    fireEvent.change(leitor, { target: { value: codigo } })
    fireEvent.submit(leitor.closest('form')!)
}

const finalizar = () => screen.getByRole('button', { name: 'Finalizar venda' }) as HTMLButtonElement

test('lê o código, aplica desconto, paga e finaliza', async () => {
    vi.mocked(confirmarVenda).mockResolvedValue({ id: 'v1', total: 19 })
    render(<NovaVendaPage />)

    await ler('789')
    await ler('can-001') // o mesmo produto soma a quantidade
    expect((screen.getByLabelText('Quantidade de Caneta') as HTMLInputElement).value).toBe('2')
    expect(finalizar().disabled).toBe(true)

    fireEvent.change(screen.getByLabelText('Desconto (R$)'), { target: { value: '1' } })
    fireEvent.click(screen.getByRole('button', { name: /adicionar pagamento/i }))
    fireEvent.click(finalizar())

    expect((await screen.findByRole('status')).textContent).toContain('Venda registrada')
    expect(confirmarVenda).toHaveBeenCalledWith({
        clienteId: null,
        desconto: 1,
        itens: [{ produtoId: 'p1', quantidade: 2 }],
        pagamentos: [{ forma: 'DINHEIRO', valor: 19 }],
    })
    expect(screen.getByText('Nenhum item na venda.')).toBeDefined()
})

test('avisa quando o código não existe', async () => {
    render(<NovaVendaPage />)

    await ler('000')

    expect(screen.getByRole('alert').textContent).toContain('000')
})

test('mostra o erro da API e mantém os itens', async () => {
    vi.mocked(confirmarVenda).mockRejectedValue(new Error('Abra um caixa para receber o pagamento'))
    render(<NovaVendaPage />)

    await ler('789')
    fireEvent.click(screen.getByRole('button', { name: /adicionar pagamento/i }))
    fireEvent.click(finalizar())

    expect((await screen.findByRole('alert')).textContent).toContain('Abra um caixa')
    expect(screen.getByLabelText('Quantidade de Caneta')).toBeDefined()
})
