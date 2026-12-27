import { obterAccessToken, renovarSessao } from './auth'

async function enviarRequisicao(url: string, metodo: string, corpo?: unknown): Promise<Response> {
    const token = obterAccessToken()
    const headers = new Headers()

    if (token !== null) {
        headers.set('Authorization', `Bearer ${token}`)
    }
    if (corpo !== undefined) {
        headers.set('Content-Type', 'application/json')
    }

    return fetch(url, {
        method: metodo,
        headers,
        body: corpo === undefined ? undefined : JSON.stringify(corpo),
        mode: 'same-origin'
    })
}

export async function requisicao(url: string, metodo: string = 'GET', corpo?: unknown): Promise<Response> {
    const resposta = await enviarRequisicao(url, metodo, corpo)

    if (resposta.status === 401) {
        const renovou = await renovarSessao()

        if (renovou) {
            return enviarRequisicao(url, metodo, corpo)
        }
    }

    return resposta
}
