import { api } from './http'
import type { Pagina } from './catalogo'

export type StatusCaixa = 'ABERTO' | 'FECHADO'

export type TipoMovimentoCaixa =
    | 'VENDA'
    | 'RECEBIMENTO'
    | 'PAGAMENTO'
    | 'SUPRIMENTO'
    | 'SANGRIA'
    | 'DEVOLUCAO'

export type Caixa = {
    id: string
    operadorId: string
    status: StatusCaixa
    abertoEm: string
    saldoInicial: number
    esperado: number
}

export type AbrirCaixa = {
    saldoInicial: number
}

export type MovimentoCaixa = {
    tipo: TipoMovimentoCaixa
    valor: number
}

export const listarCaixas = (pagina: number) =>
    api<Pagina<Caixa>>(`/caixas?page=${pagina}`)

export const buscarCaixa = (caixaId: string) =>
    api<Caixa>(`/caixas/${caixaId}`)

export const abrirCaixa = (dados: AbrirCaixa) =>
    api<Caixa>('/caixas/abrir', 'POST', dados)

export const registrarMovimento = (caixaId: string, dados: MovimentoCaixa) =>
    api<Caixa>(`/caixas/${caixaId}/movimentos`, 'POST', dados)