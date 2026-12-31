import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { afterEach, expect, test, vi } from 'vitest'
import { abrirCaixa, listarCaixas, registrarMovimento } from '../../api/caixa'
import CaixaPage from './CaixaPage'

vi.mock('../../api/caixa', () => ({ listarCaixas: vi.fn(), abrirCaixa: vi.fn(), registrarMovimento: vi.fn() }))
vi.mock('../../auth/usePodeOperarCaixa', () => ({ usePodeOperarCaixa: () => true }))

const caixa = {
    id: 'c1', operadorId: 'u1', status: 'ABERTO' as const,
    abertoEm: '2026-01-10T12:00:00Z', saldoInicial: 100, esperado: 100,
}

function renderizar() {
    vi.mocked(listarCaixas).mockResolvedValue({ content: [caixa], page: { number: 0, totalPages: 1, totalElements: 1 } })
    render(<CaixaPage />)
}

afterEach(() => {
    cleanup()
    vi.resetAllMocks()
})

test('mostra o erro ao tentar abrir um segundo caixa', async () => {
    vi.mocked(abrirCaixa).mockRejectedValue(new Error('Você já tem um caixa aberto'))
    renderizar()

    fireEvent.click(screen.getByRole('button', { name: 'Abrir caixa' }))
    fireEvent.change(screen.getByLabelText('Saldo inicial (R$)'), { target: { value: '50' } })
    fireEvent.submit(screen.getByLabelText('Saldo inicial (R$)').closest('form')!)

    expect((await screen.findByRole('alert')).textContent).toContain('já tem um caixa aberto')
})

test('registra uma sangria', async () => {
    vi.mocked(registrarMovimento).mockResolvedValue({ ...caixa, esperado: 70 })
    renderizar()

    fireEvent.click(await screen.findByRole('button', { name: 'Movimentar caixa' }))
    fireEvent.change(screen.getByLabelText('Tipo de movimento'), { target: { value: 'SANGRIA' } })
    fireEvent.change(screen.getByLabelText('Valor (R$)'), { target: { value: '30' } })
    fireEvent.click(screen.getByRole('button', { name: 'Registrar movimento' }))

    await waitFor(() => expect(registrarMovimento).toHaveBeenCalledWith('c1', { tipo: 'SANGRIA', valor: 30 }))
})