import { Plus, Trash2 } from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import { listarFornecedoresAtivos, listarProdutosAtivos, registrarCompra } from '../../api/compras'
import type { Produto } from '../../api/catalogo'
import type { Parceiro } from '../../api/parceiros'
import { botao, botaoSecundario, campo } from '../../components/estilos'
import { moeda } from './formatos'

let proximaChave = 0
const itemVazio = () => ({ chave: proximaChave++, produtoId: '', quantidade: '', custoUnitario: '' })

export default function CompraForm({ aoSalvar }: { aoSalvar: () => void }) {
    const [hoje] = useState(() => new Date().toLocaleDateString('en-CA')) // AAAA-MM-DD local

    const [fornecedores, setFornecedores] = useState<Parceiro[]>([])
    const [produtos, setProdutos] = useState<Produto[]>([])
    const [fornecedorId, setFornecedorId] = useState('')
    const [data, setData] = useState(hoje)
    const [itens, setItens] = useState(() => [itemVazio()])
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    useEffect(() => {
        Promise.all([listarFornecedoresAtivos(), listarProdutosAtivos()])
            .then(([f, p]) => {
                setFornecedores(f)
                setProdutos(p)
            })
            .catch((e: Error) => setErro(e.message))
    }, [])

    const total = itens.reduce((soma, i) => soma + Number(i.quantidade) * Number(i.custoUnitario), 0)

    function alterar(chave: number, mudanca: Partial<ReturnType<typeof itemVazio>>) {
        setItens(itens.map(i => (i.chave === chave ? { ...i, ...mudanca } : i)))
    }

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setErro('')
        setSalvando(true)

        try {
            await registrarCompra({
                fornecedorId,
                data,
                itens: itens.map(i => ({
                    produtoId: i.produtoId,
                    quantidade: Number(i.quantidade),
                    custoUnitario: Number(i.custoUnitario)
                }))
            })
            aoSalvar()
        } catch (e) {
            setErro(e instanceof Error ? e.message : 'Não foi possível registrar a compra.')
            setSalvando(false)
        }
    }

    return (
        <form onSubmit={salvar} className="flex flex-col gap-4">
            <label className="font-semibold">
                Fornecedor
                <select className={campo} value={fornecedorId} required
                        onChange={e => setFornecedorId(e.target.value)}>
                    <option value="">Selecione</option>
                    {fornecedores.map(f => <option key={f.id} value={f.id}>{f.nome}</option>)}
                </select>
            </label>

            <label className="font-semibold">
                Data
                <input type="date" className={campo} value={data} max={hoje} required
                       onChange={e => setData(e.target.value)} />
            </label>

            {itens.map((item, indice) => (
                <fieldset key={item.chave} className="rounded-xl border border-gray-200 p-3">
                    <legend className="px-1 text-sm font-semibold text-slate-500">Item {indice + 1}</legend>

                    <label className="font-semibold">
                        Produto
                        <select className={campo} value={item.produtoId} required
                                onChange={e => alterar(item.chave, { produtoId: e.target.value })}>
                            <option value="">Selecione</option>
                            {produtos.map(p => <option key={p.id} value={p.id}>{p.sku} - {p.nome}</option>)}
                        </select>
                    </label>

                    <div className="mt-3 flex items-end gap-3">
                        <label className="flex-1 font-semibold">
                            Quantidade
                            <input type="number" min="0.001" step="0.001" className={campo} required
                                   value={item.quantidade}
                                   onChange={e => alterar(item.chave, { quantidade: e.target.value })} />
                        </label>

                        <label className="flex-1 font-semibold">
                            Custo unitário
                            <input type="number" min="0" step="0.0001" className={campo} required
                                   value={item.custoUnitario}
                                   onChange={e => alterar(item.chave, { custoUnitario: e.target.value })} />
                        </label>

                        <button type="button" className={botaoSecundario} disabled={itens.length === 1}
                                aria-label={`Remover item ${indice + 1}`}
                                onClick={() => setItens(itens.filter(i => i.chave !== item.chave))}>
                            <Trash2 size={16} />
                        </button>
                    </div>
                </fieldset>
            ))}

            <button type="button" className={botaoSecundario} onClick={() => setItens([...itens, itemVazio()])}>
                <Plus size={16} /> Adicionar item
            </button>

            <p className="text-right text-lg font-bold">Total: {moeda.format(total)}</p>

            {erro && <p role="alert" className="text-sm text-red-600">{erro}</p>}

            <button type="submit" className={botao} disabled={salvando}>
                {salvando ? 'Registrando...' : 'Registrar compra'}
            </button>
        </form>
    )
}
