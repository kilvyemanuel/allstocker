import {
    Package,
    Tags,
    Users,
    Truck,
    UserCog,
    Warehouse,
    ShoppingCart,
    Wallet,
    FileText,
    ReceiptText,
    type LucideIcon
} from 'lucide-react'

import {
    podeAcessar,
    perfisCaixa,
    perfisClientes,
    perfisFornecedores,
    perfisCompras,
    perfisOrcamentos,
    perfisVendas,
    perfisEstoque
} from '../auth/permissoes'

type ItemMenu = {
    para: string
    texto: string
    icone: LucideIcon
    descricao: string
    perfisPermitidos?: readonly string[]
}

export const menu: { grupo: string; itens: ItemMenu[] }[] = [
    {
        grupo: 'Cadastros',
        itens: [
            {
                para: '/produtos',
                texto: 'Produtos',
                icone: Package,
                descricao: 'Consulte preços e saldos e cadastre produtos.',
            },
            {
                para: '/categorias',
                texto: 'Categorias',
                icone: Tags,
                descricao: 'Organize os produtos por categoria.',
            },
            {
                para: '/clientes',
                texto: 'Clientes',
                icone: Users,
                descricao: 'Gerencie os cadastros de clientes.',
                perfisPermitidos: perfisClientes,
            },
            {
                para: '/fornecedores',
                texto: 'Fornecedores',
                icone: Truck,
                descricao: 'Gerencie os cadastros de fornecedores.',
                perfisPermitidos: perfisFornecedores,
            },
            {
                para: '/usuarios',
                texto: 'Usuários',
                icone: UserCog,
                descricao: 'Gerencie os usuários e seus perfis de acesso.',
                perfisPermitidos: [], // só ADMIN
            },
        ],
    },
    {
        grupo: 'Estoque',
        itens: [
            {
                para: '/estoque',
                texto: 'Estoque',
                icone: Warehouse,
                descricao: 'Consulte saldos, movimentações e realize ajustes.',
                perfisPermitidos: perfisEstoque,
            },
            {
                para: '/compras',
                texto: 'Compras',
                icone: ShoppingCart,
                descricao: 'Registre compras e entradas no estoque.',
                perfisPermitidos: perfisCompras,
            },
        ],
    },
    {
        grupo: 'Vendas',
        itens: [
            {
                para: '/vendas/nova',
                texto: 'Nova venda',
                icone: ReceiptText,
                descricao: 'Venda com leitor de código de barras, desconto e pagamentos.',
                perfisPermitidos: perfisVendas
            },
            {
                para: '/orcamentos',
                texto: 'Orçamentos',
                icone: FileText,
                descricao: 'Crie, consulte, edite, cancele e converta orçamentos em vendas.',
                perfisPermitidos: perfisOrcamentos
            }
        ],
    },
    {
        grupo: 'Financeiro',
        itens: [
            {
                para: '/caixa',
                texto: 'Caixa',
                icone: Wallet,
                descricao: 'Abra o caixa e registre suprimentos e sangrias.',
                perfisPermitidos: perfisCaixa
            }
        ],
    },
]

export function menuPorPerfil(perfil?: string) {
    return menu
        .map(secao => ({
            ...secao,
            itens: secao.itens.filter(item =>
                podeAcessar(perfil, item.perfisPermitidos)
            )
        }))
        .filter(secao => secao.itens.length > 0)
}

export const perfis: Record<string, string> = {
    ADMIN: 'Administrador',
    VENDEDOR: 'Vendedor',
    CAIXA: 'Caixa',
    ESTOQUISTA: 'Estoquista',
    FINANCEIRO: 'Financeiro',
}