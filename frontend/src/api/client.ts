import { obterAccessToken, renovarSessao } from './auth'

async function enviarRequisicao(
    url: string,
    metodo: string
): Promise<Response> {

    const token = obterAccessToken()

    const headers = new Headers()

    if (token !== null) {
        headers.set('Authorization', `Bearer ${token}`)
    }

    return fetch(url, {
        method: metodo,
        headers,
        mode: 'same-origin'
    })
}

export async function requisicao(
    url: string,
    metodo: string = 'GET'
): Promise<Response> {

    const resposta = await enviarRequisicao(url, metodo)

    if (resposta.status === 401) {

        const renovou = await renovarSessao()

        if (renovou) {
            return enviarRequisicao(url, metodo)
        }
    }

    return resposta
}