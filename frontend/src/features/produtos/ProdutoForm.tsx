import { useState, type FormEvent } from 'react'
import { salvarProduto, type Categoria, type Produto } from '../../api/catalogo'
import { botao, campo } from '../../components/estilos'

type Props = { produto?: Produto; categorias: Categoria[]; aoSalvar: () => void }

export default function ProdutoForm({ produto, categorias, aoSalvar }: Props) {
    const [dados, setDados] = useState({
        sku: produto?.sku ?? '',
        codigoBarras: produto?.codigoBarras ?? '',
        nome: produto?.nome ?? '',
        unidade: produto?.unidade ?? 'UN',
        categoriaId: produto?.categoriaId ?? '',
        precoVenda: String(produto?.precoVenda ?? ''),
        estoqueMinimo: String(produto?.estoqueMinimo ?? 0),
        ativo: produto?.ativo ?? true,
    })
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    const alterar = (nome: keyof typeof dados) => (e: { target: { value: string } }) =>
        setDados((atual) => ({ ...atual, [nome]: e.target.value }))

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setSalvando(true)
        setErro('')
        try {
            await salvarProduto({
                ...dados,
                codigoBarras: dados.codigoBarras.trim() || null,
                categoriaId: dados.categoriaId || null,
                precoVenda: Number(dados.precoVenda),
                estoqueMinimo: Number(dados.estoqueMinimo),
            }, produto?.id)
            aoSalvar()
        } catch (e) {
            setErro((e as Error).message)
        } finally {
            setSalvando(false)
        }
    }

    return (
        <form onSubmit={salvar} className="grid gap-4 font-semibold sm:grid-cols-2">
            <label className="sm:col-span-2">Nome
                <input className={campo} value={dados.nome} onChange={alterar('nome')} required maxLength={160} autoFocus />
            </label>
            <label>SKU
                <input className={campo} value={dados.sku} onChange={alterar('sku')} required maxLength={40} />
            </label>
            <label>Código de barras
                <input className={campo} value={dados.codigoBarras} onChange={alterar('codigoBarras')} maxLength={20} />
            </label>
            <label>Unidade
                <input className={campo} value={dados.unidade} onChange={alterar('unidade')} required maxLength={6} />
            </label>
            <label>Categoria
                <select className={campo} value={dados.categoriaId} onChange={alterar('categoriaId')}>
                    <option value="">Sem categoria</option>
                    {categorias.map((c) => <option key={c.id} value={c.id}>{c.nome}</option>)}
                </select>
            </label>
            <label>Preço de venda
                <input className={campo} type="number" min="0" step="0.01" value={dados.precoVenda} onChange={alterar('precoVenda')} required />
            </label>
            <label>Estoque mínimo
                <input className={campo} type="number" min="0" step="0.001" value={dados.estoqueMinimo} onChange={alterar('estoqueMinimo')} required />
            </label>
            {produto && (
                <label className="flex items-center gap-2 sm:col-span-2">
                    <input type="checkbox" checked={dados.ativo} onChange={(e) => setDados({ ...dados, ativo: e.target.checked })} />
                    Produto ativo
                </label>
            )}
            {erro && <p role="alert" className="text-sm text-red-600 sm:col-span-2">{erro}</p>}
            <button type="submit" className={`${botao} sm:col-span-2`} disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</button>
        </form>
    )
}
