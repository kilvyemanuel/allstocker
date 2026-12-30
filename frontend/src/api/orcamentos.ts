import { api } from './http'
import type { Pagina } from './catalogo'
import type { Parceiro } from './parceiros'

export type StatusOrcamento = 'ABERTO' | 'CONVERTIDO' | 'CANCELADO'

export type StatusVenda = 'CONFIRMADA' | 'CANCELADA'

export type FormaPagamento = 'DINHEIRO' | 'PIX' | 'DEBITO' | 'CREDITO'

export type ItemOrcamento = {
    produtoId: string
    produtoNome: string
    quantidade: number
    precoUnitario: number
}

export type Orcamento = {
    id: string
    clienteId: string | null
    validade: string
    status: StatusOrcamento
    desconto: number
    total: number
    criadoEm: string
    itens: ItemOrcamento[]
}

export type ItemOrcamentoRequest = {
    produtoId: string
    quantidade: number
}

export type OrcamentoRequest = {
    clienteId: string | null
    validade: string
    desconto: number
    itens: ItemOrcamentoRequest[]
}

export type PagamentoRequest = {
    forma: FormaPagamento
    valor: number
}

export type ParcelaRequest = {
    vencimento: string
    valor: number
}

export type ConversaoRequest = {
    pagamentos: PagamentoRequest[]
    parcelas?: ParcelaRequest[]
}

export type ItemVenda = {
    produtoId: string
    nome: string
    quantidade: number
    precoUnitario: number
    subtotal: number
}

export type PagamentoVenda = {
    forma: FormaPagamento
    valor: number
}

export type Venda = {
    id: string
    clienteId: string | null
    usuarioId: string
    caixaId: string | null
    status: StatusVenda
    desconto: number
    total: number
    criadoEm: string
    itens: ItemVenda[]
    pagamentos: PagamentoVenda[]
}

export const listarOrcamentos = (pagina: number) =>
    api<Pagina<Orcamento>>(`/orcamentos?page=${pagina}`)

export const buscarOrcamento = (id: string) =>
    api<Orcamento>(`/orcamentos/${id}`)

export const criarOrcamento = (dados: OrcamentoRequest) =>
    api<Orcamento>('/orcamentos', 'POST', dados)

export const atualizarOrcamento = (id: string, dados: OrcamentoRequest) =>
    api<Orcamento>(`/orcamentos/${id}`, 'PUT', dados)

export const cancelarOrcamento = (id: string) =>
    api<Orcamento>(`/orcamentos/${id}/cancelar`, 'POST')

export const converterOrcamento = (id: string, dados: ConversaoRequest) =>
    api<Venda>(`/orcamentos/${id}/converter`, 'POST', dados)

export const listarClientes = async () =>
    (await api<Pagina<Parceiro>>('/clientes?size=1000&sort=nome')).content