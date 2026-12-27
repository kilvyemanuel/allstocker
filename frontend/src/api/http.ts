import { requisicao } from './client'

export async function api<T>(url: string, metodo = 'GET', corpo?: unknown): Promise<T> {
    const resposta = await requisicao(url, metodo, corpo)

    if (resposta.status === 401) {
        window.location.assign('/login')
    }

    if (!resposta.ok) {
        const problema = await resposta.json().catch(() => null)
        const campos: string[] = problema?.campos ?? []
        throw new Error(campos.join('; ') || problema?.detail || 'Não foi possível concluir a operação')
    }

    return resposta.json()
}
