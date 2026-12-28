import { api } from './http'
import { requisicao } from './client'

export type Usuario = {
    id: string
    nome: string
    email: string
    perfil: string
    ativo: boolean
}

export type PaginaUsuarios = {
    content: Usuario[]
    page: {
        size: number
        number: number
        totalElements: number
        totalPages: number
    }
}

export type NovoUsuario = {
    nome: string
    email: string
    senha: string
    perfil: string
}

export type EdicaoUsuario = {
    nome: string
    email: string
    perfil: string
    ativo: boolean
}

export function listarUsuarios(pagina: number = 0) {
    return api<PaginaUsuarios>(`/usuarios?page=${pagina}`)
}

export function cadastrarUsuario(dados: NovoUsuario) {
    return api<Usuario>('/usuarios', 'POST', dados)
}

export function editarUsuario(id: string, dados: EdicaoUsuario) {
    return api<Usuario>(`/usuarios/${id}`, 'PUT', dados)
}

export async function desativarUsuario(id: string): Promise<void> {
    const resposta = await requisicao(`/usuarios/${id}`, 'DELETE')

    if (resposta.status === 401) {
        window.location.assign('/login')
    }

    if (!resposta.ok) {
        const problema = await resposta.json().catch(() => null)
        throw new Error(problema?.detail || 'Não foi possível desativar o usuário')
    }
}