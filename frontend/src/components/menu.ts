import { Package, Tags } from 'lucide-react'

export const menu = [
    {
        grupo: 'Cadastros',
        itens: [
            { para: '/produtos', texto: 'Produtos', icone: Package, descricao: 'Consulte preços e saldos e cadastre produtos.' },
            { para: '/categorias', texto: 'Categorias', icone: Tags, descricao: 'Organize os produtos por categoria.' },
        ],
    },
]

export const perfis: Record<string, string> = {
    ADMIN: 'Administrador',
    VENDEDOR: 'Vendedor',
    CAIXA: 'Caixa',
    ESTOQUISTA: 'Estoquista',
    FINANCEIRO: 'Financeiro',
}
