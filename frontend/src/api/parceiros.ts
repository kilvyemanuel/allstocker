import { api } from './http'

export type TipoParceiro = 'clientes' | 'fornecedores'

export type Parceiro = {
    id: string
    nome: string
    documento: string
    telefone: string
    email: string
    ativo: boolean
}

export type ParceiroDados = Omit<Parceiro, 'id'>

export type PaginaParceiros = {
    content: Parceiro[]
    page: {
        size: number
        number: number
        totalElements: number
        totalPages: number
    }
}

export function listarParceiros(tipo: TipoParceiro, pagina = 0) {
    return api<PaginaParceiros>(
        `/${tipo}?page=${pagina}&size=10&sort=nome`
    )
}

export function salvarParceiro(
    tipo: TipoParceiro,
    dados: ParceiroDados,
    id?: string
) {
    return api<Parceiro>(
        id ? `/${tipo}/${id}` : `/${tipo}`,
        id ? 'PUT' : 'POST',
        dados
    )
}