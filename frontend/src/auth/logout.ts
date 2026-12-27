import { limparAccessToken } from '../api/auth'
import { requisicao } from '../api/client'

export async function logout(): Promise<void> {

    const resposta = await requisicao('/auth/logout', 'POST')

    if (!resposta.ok && resposta.status !== 401) {
        throw new Error('Não foi possível encerrar a sessão')
    }

    limparAccessToken()
}