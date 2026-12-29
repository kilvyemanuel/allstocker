import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { listarProdutos } from '../../api/catalogo'
import { ajustarEstoque, listarMovimentacoes } from '../../api/estoque'
import EstoquePage from './EstoquePage'

vi.mock('../../api/catalogo', () => ({
    listarProdutos: vi.fn()
}))

vi.mock('../../api/estoque', () => ({
    listarMovimentacoes: vi.fn(),
    ajustarEstoque: vi.fn()
}))

const produto = {
    id: '1',
    sku: 'TESTE001',
    codigoBarras: null,
    nome: 'Arroz Teste',
    unidade: 'UN',
    categoriaId: null,
    nomeCategoria: null,
    precoVenda: 10,
    estoqueMinimo: 5,
    saldo: 20,
    ativo: true
}

const movimentacao = {
    id: '1',
    produtoId: '1',
    tipo: 'AJUSTE' as const,
    quantidade: -8,
    saldoResultante: 12,
    origemTipo: 'AJUSTE',
    origemId: null,
    motivo: 'Conferência física',
    usuarioId: '1',
    criadoEm: '2026-12-28T20:00:00Z'
}

function simularApi() {
    vi.mocked(listarProdutos).mockResolvedValue({
        content: [produto],
        page: {
            number: 0,
            totalElements: 1,
            totalPages: 1
        }
    })

    vi.mocked(listarMovimentacoes).mockResolvedValue({
        content: [movimentacao],
        page: {
            size: 10,
            number: 0,
            totalElements: 1,
            totalPages: 1
        }
    })
}

afterEach(() => {
    cleanup()
    vi.clearAllMocks()
})

describe('EstoquePage', () => {

    it('exibe os produtos e seus saldos', async () => {
        simularApi()

        render(<EstoquePage />)

        expect(await screen.findByText('Arroz Teste')).toBeTruthy()
        expect(screen.getByText('20 UN')).toBeTruthy()
    })

    it('consulta o extrato do produto selecionado', async () => {
        simularApi()

        render(<EstoquePage />)

        fireEvent.click(
            await screen.findByRole('button', {
                name: 'Extrato de Arroz Teste'
            })
        )

        expect(
            await screen.findByText(/Conferência física/)
        ).toBeTruthy()

        expect(listarMovimentacoes).toHaveBeenCalledWith('1', 0)
    })

    it('envia o saldo contado e o motivo do ajuste', async () => {
        simularApi()

        vi.mocked(ajustarEstoque).mockResolvedValue(movimentacao)

        render(<EstoquePage />)

        fireEvent.click(
            await screen.findByRole('button', {
                name: 'Ajustar estoque de Arroz Teste'
            })
        )

        fireEvent.change(screen.getByLabelText('Saldo contado'), {
            target: { value: '12' }
        })

        fireEvent.change(screen.getByLabelText('Motivo do ajuste'), {
            target: { value: 'Conferência física' }
        })

        fireEvent.click(
            screen.getByRole('button', {
                name: 'Confirmar ajuste'
            })
        )

        await waitFor(() => {
            expect(ajustarEstoque).toHaveBeenCalledWith({
                produtoId: '1',
                saldoContado: 12,
                motivo: 'Conferência física'
            })
        })
    })

})