import { api } from './http'

export type Categoria = { id: string; nome: string }

export type Produto = {
    id: string
    sku: string
    codigoBarras: string | null
    nome: string
    unidade: string
    categoriaId: string | null
    nomeCategoria: string | null
    precoVenda: number
    estoqueMinimo: number
    saldo: number
    ativo: boolean
}

export type ProdutoDados = Omit<Produto, 'id' | 'nomeCategoria' | 'saldo'>

export type Pagina<T> = {
    content: T[]
    page: { number: number; totalPages: number; totalElements: number }
}

export const listarCategorias = () => api<Categoria[]>('/categorias')

export const salvarCategoria = (nome: string, id?: string) =>
    api<Categoria>(id ? `/categorias/${id}` : '/categorias', id ? 'PUT' : 'POST', { nome })

export function listarProdutos(filtro: { busca: string; categoriaId: string; page: number }) {
    const parametros = new URLSearchParams({ page: String(filtro.page), size: '10' })
    if (filtro.busca) parametros.set('busca', filtro.busca)
    if (filtro.categoriaId) parametros.set('categoriaId', filtro.categoriaId)

    return api<Pagina<Produto>>(`/produtos?${parametros}`)
}

export const salvarProduto = (dados: ProdutoDados, id?: string) =>
    api<Produto>(id ? `/produtos/${id}` : '/produtos', id ? 'PUT' : 'POST', dados)
