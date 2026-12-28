import { Package, Tags, Users, type LucideIcon } from 'lucide-react'

type ItemMenu = {
    para: string
    texto: string
    icone: LucideIcon
    descricao: string
    somenteAdmin?: boolean
}

export const menu: { grupo: string; itens: ItemMenu[] }[] = [
    {
        grupo: 'Cadastros',
        itens: [
            {
                para: '/produtos',
                texto: 'Produtos',
                icone: Package,
                descricao: 'Consulte preços e saldos e cadastre produtos.'
            },
            {
                para: '/categorias',
                texto: 'Categorias',
                icone: Tags,
                descricao: 'Organize os produtos por categoria.'
            },
            {
                para: '/usuarios',
                texto: 'Usuários',
                icone: Users,
                descricao: 'Gerencie os usuários e seus perfis de acesso.',
                somenteAdmin: true
            },
        ],
    },
]

export function menuPorPerfil(perfil?: string) {
    return menu.map(secao => ({
        ...secao,
        itens: secao.itens.filter(item =>
            !item.somenteAdmin || perfil === 'ADMIN'
        )
    })).filter(secao => secao.itens.length > 0)
}

export const perfis: Record<string, string> = {
    ADMIN: 'Administrador',
    VENDEDOR: 'Vendedor',
    CAIXA: 'Caixa',
    ESTOQUISTA: 'Estoquista',
    FINANCEIRO: 'Financeiro',
}