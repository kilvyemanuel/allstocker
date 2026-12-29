import { api } from './http'

export type Movimentacao = {
    id: string
    produtoId: string
    tipo: 'ENTRADA' | 'SAIDA' | 'AJUSTE' | 'ESTORNO'
    quantidade: number
    saldoResultante: number
    origemTipo: string
    origemId: string | null
    motivo: string | null
    usuarioId: string
    criadoEm: string
}

export type AjusteDados = {
    produtoId: string
    saldoContado: number
    motivo: string
}

export type PaginaMovimentacoes = {
    content: Movimentacao[]
    page: {
        size: number
        number: number
        totalElements: number
        totalPages: number
    }
}

export function listarMovimentacoes(produtoId: string, pagina = 0) {
    const parametros = new URLSearchParams({
        produtoId,
        page: String(pagina)
    })

    return api<PaginaMovimentacoes>(
        `/estoque/movimentacoes?${parametros}`
    )
}

export function ajustarEstoque(dados: AjusteDados) {
    return api<Movimentacao>('/estoque/ajustes', 'POST', dados)
}