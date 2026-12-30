import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { listarProdutosAtivos } from '../../api/compras'
import {
    atualizarOrcamento,
    buscarOrcamento,
    cancelarOrcamento,
    converterOrcamento,
    criarOrcamento,
    listarClientes,
    listarOrcamentos,
    type Orcamento
} from '../../api/orcamentos'
import OrcamentoPage from './OrcamentoPage'

vi.mock('../../api/orcamentos', () => ({
    listarOrcamentos: vi.fn(),
    buscarOrcamento: vi.fn(),
    criarOrcamento: vi.fn(),
    atualizarOrcamento: vi.fn(),
    cancelarOrcamento: vi.fn(),
    listarClientes: vi.fn(),
    converterOrcamento: vi.fn()
}))

vi.mock('../../api/compras', () => ({
    listarProdutosAtivos: vi.fn()
}))

function dataLocal(dias: number) {
    const data = new Date()
    data.setDate(data.getDate() + dias)
    return data.toLocaleDateString('en-CA')
}

const validadeFutura = dataLocal(7)
const validadePassada = dataLocal(-1)

const clientes = [
    { id: 'c1', nome: 'Maria', documento: '111', telefone: '', email: '', ativo: true },
    { id: 'c2', nome: 'João', documento: '222', telefone: '', email: '', ativo: true }
]

const produto = {
    id: 'p1',
    sku: 'A1',
    codigoBarras: null,
    nome: 'Caneta',
    unidade: 'UN',
    categoriaId: null,
    nomeCategoria: null,
    precoVenda: 50,
    estoqueMinimo: 0,
    saldo: 10,
    ativo: true
}

const orcamentoAberto: Orcamento = {
    id: 'o1',
    clienteId: 'c1',
    validade: validadeFutura,
    status: 'ABERTO',
    desconto: 0,
    total: 100,
    criadoEm: '2026-12-30T10:00:00Z',
    itens: [{ produtoId: 'p1', produtoNome: 'Caneta', quantidade: 2, precoUnitario: 50 }]
}

const orcamentoExpirado: Orcamento = {
    ...orcamentoAberto,
    id: 'o2',
    clienteId: 'c2',
    validade: validadePassada,
    total: 50
}

const orcamentoConvertido: Orcamento = {
    ...orcamentoAberto,
    id: 'o3',
    clienteId: null,
    status: 'CONVERTIDO',
    total: 30
}

function renderizar(lista: Orcamento[] = [orcamentoAberto]) {
    vi.mocked(listarOrcamentos).mockResolvedValue({
        content: lista,
        page: { number: 0, totalPages: 1, totalElements: lista.length }
    })
    vi.mocked(listarClientes).mockResolvedValue(clientes)
    vi.mocked(listarProdutosAtivos).mockResolvedValue([produto])
    render(<OrcamentoPage />)
}

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

test('lista orçamentos e exibe ações apenas para os abertos e válidos', async () => {
    renderizar([orcamentoAberto, orcamentoExpirado, orcamentoConvertido])

    expect(await screen.findByText('Maria')).toBeDefined()
    expect(screen.getByText('João')).toBeDefined()
    expect(screen.getByText('Sem cliente')).toBeDefined()

    expect(screen.getByText('Aberto')).toBeDefined()
    expect(screen.getByText('Expirado')).toBeDefined()
    expect(screen.getByText('Convertido')).toBeDefined()

    expect(screen.getByRole('button', { name: 'Editar orçamento de Maria' })).toBeDefined()
    expect(screen.getByRole('button', { name: 'Converter orçamento de Maria' })).toBeDefined()
    expect(screen.getByRole('button', { name: 'Cancelar orçamento de Maria' })).toBeDefined()

    expect(screen.queryByRole('button', { name: 'Editar orçamento de João' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Converter orçamento de João' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Cancelar orçamento de João' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Editar orçamento de Sem cliente' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Converter orçamento de Sem cliente' })).toBeNull()
    expect(screen.queryByRole('button', { name: 'Cancelar orçamento de Sem cliente' })).toBeNull()
})

test('cria um novo orçamento', async () => {
    vi.mocked(criarOrcamento).mockResolvedValue({
        ...orcamentoAberto,
        desconto: 5,
        total: 95
    })
    renderizar([])

    fireEvent.click(screen.getByRole('button', { name: 'Novo orçamento' }))
    await screen.findByRole('option', { name: 'Maria' })

    fireEvent.change(screen.getByLabelText('Cliente'), { target: { value: 'c1' } })
    fireEvent.change(screen.getByLabelText('Validade'), { target: { value: validadeFutura } })
    fireEvent.change(screen.getByLabelText('Desconto (R$)'), { target: { value: '5' } })
    fireEvent.change(screen.getByLabelText('Produto'), { target: { value: 'p1' } })
    fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '2' } })

    expect(screen.getByText(/Total estimado:/).textContent).toContain('95,00')

    fireEvent.click(screen.getByRole('button', { name: 'Criar orçamento' }))

    await waitFor(() => expect(criarOrcamento).toHaveBeenCalledWith({
        clienteId: 'c1',
        validade: validadeFutura,
        desconto: 5,
        itens: [{ produtoId: 'p1', quantidade: 2 }]
    }))

    expect((await screen.findByRole('status')).textContent).toContain('criado com sucesso')
})

test('busca detalhes atualizados ao abrir um orçamento', async () => {
    vi.mocked(buscarOrcamento).mockResolvedValue(orcamentoAberto)
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Ver orçamento de Maria' }))

    await waitFor(() => expect(buscarOrcamento).toHaveBeenCalledWith('o1'))
    expect(await screen.findByText('Caneta')).toBeDefined()
})

test('edita um orçamento aberto', async () => {
    vi.mocked(atualizarOrcamento).mockResolvedValue({
        ...orcamentoAberto,
        desconto: 10,
        total: 140
    })
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Editar orçamento de Maria' }))
    await screen.findByText(/Total estimado:/)

    fireEvent.change(screen.getByLabelText('Desconto (R$)'), { target: { value: '10' } })
    fireEvent.change(screen.getByLabelText('Quantidade'), { target: { value: '3' } })

    expect(screen.getByText(/Total estimado:/).textContent).toContain('140,00')

    fireEvent.click(screen.getByRole('button', { name: 'Salvar alterações' }))

    await waitFor(() => expect(atualizarOrcamento).toHaveBeenCalledWith('o1', {
        clienteId: 'c1',
        validade: validadeFutura,
        desconto: 10,
        itens: [{ produtoId: 'p1', quantidade: 3 }]
    }))

    expect((await screen.findByRole('status')).textContent).toContain('atualizado com sucesso')
})

test('cancela um orçamento aberto após confirmação', async () => {
    vi.mocked(cancelarOrcamento).mockResolvedValue({
        ...orcamentoAberto,
        status: 'CANCELADO'
    })
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Cancelar orçamento de Maria' }))
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar cancelamento' }))

    await waitFor(() => expect(cancelarOrcamento).toHaveBeenCalledWith('o1'))
    expect((await screen.findByRole('status')).textContent).toContain('cancelado com sucesso')
})

test('converte um orçamento dividindo entre duas formas de pagamento', async () => {
    vi.mocked(converterOrcamento).mockResolvedValue({
        id: 'v1',
        clienteId: 'c1',
        usuarioId: 'u1',
        caixaId: 'cx1',
        status: 'CONFIRMADA',
        desconto: 0,
        total: 100,
        criadoEm: '2026-12-30T11:00:00Z',
        itens: [],
        pagamentos: []
    })
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Converter orçamento de Maria' }))

    fireEvent.change(screen.getByLabelText('Forma'), { target: { value: 'PIX' } })
    fireEvent.change(screen.getByLabelText('Valor'), { target: { value: '60' } })

    fireEvent.click(screen.getByRole('button', { name: 'Adicionar pagamento' }))

    const formas = screen.getAllByLabelText('Forma')
    const valores = screen.getAllByLabelText('Valor') as HTMLInputElement[]
    expect(valores[1].value).toBe('40.00')

    fireEvent.change(formas[1], { target: { value: 'CREDITO' } })
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar conversão' }))

    await waitFor(() => expect(converterOrcamento).toHaveBeenCalledWith('o1', {
        pagamentos: [
            { forma: 'PIX', valor: 60 },
            { forma: 'CREDITO', valor: 40 }
        ]
    }))

    expect((await screen.findByRole('status')).textContent).toContain('convertido em venda com sucesso')
})

test('impede converter quando a soma dos pagamentos não bate com o total', async () => {
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Converter orçamento de Maria' }))
    fireEvent.change(screen.getByLabelText('Valor'), { target: { value: '80' } })
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar conversão' }))

    expect((await screen.findByRole('alert')).textContent).toContain('soma dos pagamentos')
    expect(converterOrcamento).not.toHaveBeenCalled()
})

test('mostra erro do backend ao tentar converter sem caixa aberto', async () => {
    vi.mocked(converterOrcamento).mockRejectedValue(new Error('Não há caixa aberto'))
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Converter orçamento de Maria' }))
    fireEvent.click(screen.getByRole('button', { name: 'Confirmar conversão' }))

    expect((await screen.findByRole('alert')).textContent).toContain('caixa aberto')
})