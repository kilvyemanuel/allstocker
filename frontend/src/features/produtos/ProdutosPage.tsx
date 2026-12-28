import { Pencil, Plus, Search } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { listarCategorias, listarProdutos, type Categoria, type Pagina, type Produto } from '../../api/catalogo'
import { usePodeEditarCatalogo } from '../../auth/usePodeEditarCatalogo'
import { botao, botaoSecundario, campo, cartao } from '../../components/estilos'
import Modal from '../../components/Modal'
import ProdutoForm from './ProdutoForm'

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export default function ProdutosPage() {
    const podeEditar = usePodeEditarCatalogo()
    const [categorias, setCategorias] = useState<Categoria[]>([])
    const [pagina, setPagina] = useState<Pagina<Produto> | null>(null)
    const [texto, setTexto] = useState('')
    const [filtro, setFiltro] = useState({ busca: '', categoriaId: '', page: 0 })
    const [editando, setEditando] = useState<{ produto?: Produto } | null>(null)
    const [erro, setErro] = useState('')

    useEffect(() => {
        listarCategorias().then(setCategorias).catch((e: Error) => setErro(e.message))
    }, [])

    const carregar = useCallback(() => {
        let atual = true // ignora resposta de um filtro antigo
        listarProdutos(filtro)
            .then((p) => { if (atual) { setPagina(p); setErro('') } })
            .catch((e: Error) => { if (atual) setErro(e.message) })
        return () => { atual = false }
    }, [filtro])

    useEffect(carregar, [carregar])

    function buscar(evento: FormEvent) {
        evento.preventDefault()
        setFiltro({ ...filtro, busca: texto.trim(), page: 0 })
    }

    const numero = pagina?.page.number ?? 0
    const total = pagina?.page.totalPages ?? 0

    return (
        <>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Produtos</h1>
                {podeEditar && (
                    <button type="button" className={botao} onClick={() => setEditando({})}>
                        <Plus size={18} /> Novo produto
                    </button>
                )}
            </div>

            <form onSubmit={buscar} className="mb-4 flex flex-wrap gap-3">
                <input className={`${campo} flex-1`} aria-label="Buscar por nome" placeholder="Buscar por nome"
                       value={texto} onChange={(e) => setTexto(e.target.value)} />
                <select className={`${campo} sm:w-56`} aria-label="Filtrar por categoria" value={filtro.categoriaId}
                        onChange={(e) => setFiltro({ ...filtro, categoriaId: e.target.value, page: 0 })}>
                    <option value="">Todas as categorias</option>
                    {categorias.map((c) => <option key={c.id} value={c.id}>{c.nome}</option>)}
                </select>
                <button type="submit" className={botao}><Search size={18} /> Buscar</button>
            </form>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}

            <div className={cartao}>
                <table className="w-full text-left">
                    <thead className="border-b border-gray-200 text-sm text-slate-500">
                    <tr>
                        {['SKU', 'Nome', 'Categoria', 'Preço', 'Saldo', 'Situação', ''].map((t) => <th key={t} className="p-3">{t}</th>)}
                    </tr>
                    </thead>
                    <tbody>
                    {pagina?.content.map((p) => (
                        <tr key={p.id} className="border-b border-gray-100">
                            <td className="p-3">{p.sku}</td>
                            <td className="p-3">{p.nome}</td>
                            <td className="p-3">{p.nomeCategoria ?? '—'}</td>
                            <td className="p-3">{moeda.format(p.precoVenda)}</td>
                            <td className={`p-3 ${p.saldo < p.estoqueMinimo ? 'font-bold text-red-600' : ''}`}>{p.saldo} {p.unidade}</td>
                            <td className="p-3">{p.ativo ? 'Ativo' : 'Inativo'}</td>
                            <td className="p-3">
                                {podeEditar && (
                                    <button type="button" className={botaoSecundario} aria-label={`Editar ${p.nome}`} onClick={() => setEditando({ produto: p })}>
                                        <Pencil size={16} />
                                    </button>
                                )}
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
                {pagina?.content.length === 0 && <p className="p-4 text-slate-500">Nenhum produto encontrado.</p>}
            </div>

            {total > 1 && (
                <div className="mt-4 flex items-center justify-center gap-4">
                    <button type="button" className={botaoSecundario} disabled={numero === 0} onClick={() => setFiltro({ ...filtro, page: numero - 1 })}>Anterior</button>
                    <span>{numero + 1} de {total}</span>
                    <button type="button" className={botaoSecundario} disabled={numero + 1 >= total} onClick={() => setFiltro({ ...filtro, page: numero + 1 })}>Próxima</button>
                </div>
            )}

            {editando && (
                <Modal titulo={editando.produto ? 'Editar produto' : 'Novo produto'} aoFechar={() => setEditando(null)}>
                    <ProdutoForm produto={editando.produto} categorias={categorias}
                                 aoSalvar={() => { setEditando(null); carregar() }} />
                </Modal>
            )}
        </>
    )
}
