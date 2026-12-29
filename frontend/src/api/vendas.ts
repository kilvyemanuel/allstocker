import { api } from './http'
import type { Pagina } from './catalogo'
import type { Parceiro } from './parceiros'

export type FormaPagamento = 'DINHEIRO' | 'PIX' | 'DEBITO' | 'CREDITO'

export type NovaVenda = {
    clienteId: string | null
    desconto: number
    itens: { produtoId: string; quantidade: number }[]
    pagamentos: { forma: FormaPagamento; valor: number }[]
}

export const confirmarVenda = (venda: NovaVenda) =>
    api<{ id: string; total: number }>('/vendas', 'POST', venda)

export const listarClientesAtivos = async () =>
    (await api<Pagina<Parceiro>>('/clientes?size=1000&sort=nome'))
        .content.filter(c => c.ativo)
