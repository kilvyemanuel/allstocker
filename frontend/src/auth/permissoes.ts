export const perfisClientes = ['VENDEDOR', 'CAIXA']

export const perfisFornecedores = ['ESTOQUISTA', 'FINANCEIRO']

export const perfisEstoque = ['ESTOQUISTA']

export const perfisCompras = ['ESTOQUISTA']

export function podeAcessar(
    perfil: string | undefined,
    permitidos?: readonly string[]
): boolean {

    if (!permitidos) return true

    if (perfil === 'ADMIN') return true

    return perfil !== undefined && permitidos.includes(perfil)
}