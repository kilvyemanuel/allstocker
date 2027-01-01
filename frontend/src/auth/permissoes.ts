export const perfisClientes = ['VENDEDOR', 'CAIXA']

export const perfisFornecedores = ['ESTOQUISTA', 'FINANCEIRO']

export const perfisEstoque = ['ESTOQUISTA']

export const perfisCompras = ['ESTOQUISTA']

export const perfisVendas = ['VENDEDOR', 'CAIXA']

export const perfisCaixa = ['CAIXA', 'FINANCEIRO']

export const perfisOrcamentos = ['VENDEDOR', 'CAIXA']

export function podeAcessar(
    perfil: string | undefined,
    permitidos?: readonly string[]
): boolean {

    if (!permitidos) return true

    if (perfil === 'ADMIN') return true

    return perfil !== undefined && permitidos.includes(perfil)
}