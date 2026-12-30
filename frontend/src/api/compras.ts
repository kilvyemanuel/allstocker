import { api } from './http'
import type { Pagina, Produto } from './catalogo'
import type { Parceiro } from './parceiros'

export type Compra = {
    id: string
    fornecedorNome: string
    data: string
    total: number
    status: string
    itens: {
        id: string
        produtoId: string
        produtoNome: string
        quantidade: number
        custoUnitario: number
    }[]
}

export type NovaCompra = {
    fornecedorId: string
    data: string
    itens: { produtoId: string; quantidade: number; custoUnitario: number }[]
    parcelas: { vencimento: string; valor: number }[]
}

export const listarCompras = (pagina: number) =>
    api<Pagina<Compra>>(`/compras?page=${pagina}&size=10&sort=data,desc`)

export const registrarCompra = (dados: NovaCompra) =>
    api<Compra>('/compras', 'POST', dados)

export const listarFornecedoresAtivos = async () =>
    (await api<Pagina<Parceiro>>('/fornecedores?size=1000&sort=nome'))
        .content.filter(f => f.ativo)

export const listarProdutosAtivos = async () =>
    (await api<Pagina<Produto>>('/produtos?size=1000&sort=nome'))
        .content.filter(p => p.ativo)
