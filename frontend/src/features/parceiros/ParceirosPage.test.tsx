import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { listarParceiros } from '../../api/parceiros'
import ParceirosPage from './ParceirosPage'

vi.mock('../../api/parceiros', () => ({
    listarParceiros: vi.fn(),
    salvarParceiro: vi.fn()
}))

function simularApi() {
    vi.mocked(listarParceiros).mockResolvedValue({
        content: [
            {
                id: '1',
                nome: 'Cadastro de teste',
                documento: '12345678901',
                telefone: '79999999999',
                email: 'teste@example.com',
                ativo: true
            }
        ],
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

describe('ParceirosPage', () => {

    it('lista os clientes retornados pela API', async () => {
        simularApi()

        render(<ParceirosPage tipo="clientes" />)

        expect(await screen.findByText('Cadastro de teste')).toBeTruthy()
        expect(listarParceiros).toHaveBeenCalledWith('clientes', 0)
    })

    it('lista os fornecedores retornados pela API', async () => {
        simularApi()

        render(<ParceirosPage tipo="fornecedores" />)

        expect(await screen.findByText('Cadastro de teste')).toBeTruthy()
        expect(listarParceiros).toHaveBeenCalledWith('fornecedores', 0)
    })

    it('abre o formulário de novo cliente', () => {
        simularApi()

        render(<ParceirosPage tipo="clientes" />)

        fireEvent.click(
            screen.getByRole('button', { name: 'Novo cliente' })
        )

        expect(
            screen.getByRole('dialog', { name: 'Novo cliente' })
        ).toBeTruthy()
    })

})