let accessToken: string | null = null
let renovacaoEmAndamento: Promise<boolean> | null = null
export type Credenciais = {
    email: string
    senha: string
}


export async function login(credenciais: Credenciais): Promise<boolean> {
    const dadosJSON = JSON.stringify(credenciais)

    const resposta = await fetch('/auth/login', {
        method: 'POST',

        headers: {
            'Content-Type': 'application/json'
        },

        body: dadosJSON
    })

    if (resposta.status === 401) {
        accessToken = null
        return false
    }
    if (!resposta.ok) {
        throw new Error('Erro ao realizar login')
    }

    const dados = await resposta.json()

    if (typeof dados?.accessToken !== 'string' || !dados.accessToken.trim()) {
        accessToken = null
        throw new Error('Token inválido')
    }

    accessToken = dados.accessToken

    return true

}

export function obterAccessToken(): string | null {
    return accessToken
}

async function solicitarRenovacao(): Promise<boolean> {
    const resposta = await fetch('/auth/refresh', {
        method: 'POST',
        credentials: 'include'
    })

    if (resposta.status === 401) {
        accessToken = null
        return false
    }

    if (!resposta.ok) {
        throw new Error('Erro ao renovar a sessão')
    }

    const dados = await resposta.json()

    if (typeof dados?.accessToken !== 'string' || !dados.accessToken.trim()) {
        accessToken = null
        throw new Error('Token inválido')
    }

    accessToken = dados.accessToken

    return true
}

export function renovarSessao(): Promise<boolean> {

    if (renovacaoEmAndamento === null) {

        renovacaoEmAndamento = solicitarRenovacao().finally(() => {
            renovacaoEmAndamento = null
        })

    }

    return renovacaoEmAndamento
}

export function limparAccessToken(): void {
    accessToken = null
}