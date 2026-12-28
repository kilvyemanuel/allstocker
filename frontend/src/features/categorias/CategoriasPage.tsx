import { Pencil, Plus } from 'lucide-react'
import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { listarCategorias, salvarCategoria, type Categoria } from '../../api/catalogo'
import { usePodeEditarCatalogo } from '../../auth/usePodeEditarCatalogo'
import { botao, botaoSecundario, campo, cartao } from '../../components/estilos'
import Modal from '../../components/Modal'

export default function CategoriasPage() {
    const podeEditar = usePodeEditarCatalogo()
    const [categorias, setCategorias] = useState<Categoria[]>([])
    const [editando, setEditando] = useState<Partial<Categoria> | null>(null)
    const [nome, setNome] = useState('')
    const [erro, setErro] = useState('')
    const [erroForm, setErroForm] = useState('')
    const [salvando, setSalvando] = useState(false)

    const carregar = useCallback(() => {
        listarCategorias()
            .then((lista) => setCategorias([...lista].sort((a, b) => a.nome.localeCompare(b.nome))))
            .catch((e: Error) => setErro(e.message))
    }, [])

    useEffect(carregar, [carregar])

    function abrir(categoria: Partial<Categoria>) {
        setEditando(categoria)
        setNome(categoria.nome ?? '')
        setErroForm('')
    }

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setSalvando(true)
        try {
            await salvarCategoria(nome.trim(), editando?.id)
            setEditando(null)
            carregar()
        } catch (e) {
            setErroForm((e as Error).message)
        } finally {
            setSalvando(false)
        }
    }

    return (
        <>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Categorias</h1>
                {podeEditar && (
                    <button type="button" className={botao} onClick={() => abrir({})}>
                        <Plus size={18} /> Nova categoria
                    </button>
                )}
            </div>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}

            <ul className={cartao}>
                {categorias.map((c) => (
                    <li key={c.id} className="flex items-center justify-between border-b border-gray-100 p-4">
                        {c.nome}
                        {podeEditar && (
                            <button type="button" className={botaoSecundario} onClick={() => abrir(c)} aria-label={`Editar ${c.nome}`}>
                                <Pencil size={16} />
                            </button>
                        )}
                    </li>
                ))}
                {categorias.length === 0 && <li className="p-4 text-slate-500">Nenhuma categoria cadastrada.</li>}
            </ul>

            {editando && (
                <Modal titulo={editando.id ? 'Editar categoria' : 'Nova categoria'} aoFechar={() => setEditando(null)}>
                    <form onSubmit={salvar} className="flex flex-col gap-4">
                        <label className="font-semibold">
                            Nome
                            <input className={campo} value={nome} onChange={(e) => setNome(e.target.value)} required maxLength={80} autoFocus />
                        </label>
                        {erroForm && <p role="alert" className="text-sm text-red-600">{erroForm}</p>}
                        <button type="submit" className={botao} disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</button>
                    </form>
                </Modal>
            )}
        </>
    )
}
