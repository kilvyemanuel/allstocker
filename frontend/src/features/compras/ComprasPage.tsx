import { Eye, Plus } from 'lucide-react'
import { useEffect, useState } from 'react'
import { listarCompras, type Compra } from '../../api/compras'
import type { Pagina } from '../../api/catalogo'
import { botao, botaoSecundario, cartao } from '../../components/estilos'
import Modal from '../../components/Modal'
import CompraForm from './CompraForm'
import { dataBr, moeda } from './formatos'

export default function ComprasPage() {
    const [dados, setDados] = useState<Pagina<Compra> | null>(null)
    const [pagina, setPagina] = useState(0)
    const [atualizacao, setAtualizacao] = useState(0)
    const [nova, setNova] = useState(false)
    const [detalhe, setDetalhe] = useState<Compra | null>(null)
    const [erro, setErro] = useState('')

    useEffect(() => {
        let atual = true
        listarCompras(pagina)
            .then(d => { if (atual) { setDados(d); setErro('') } })
            .catch((e: Error) => { if (atual) setErro(e.message) })
        return () => { atual = false }
    }, [pagina, atualizacao])

    function aoSalvar() {
        setNova(false)
        setPagina(0)
        setAtualizacao(v => v + 1)
    }

    const total = dados?.page.totalPages ?? 0

    return (
        <>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Compras</h1>
                <button type="button" className={botao} onClick={() => setNova(true)}>
                    <Plus size={18} /> Nova compra
                </button>
            </div>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}

            <div className={cartao}>
                <table className="w-full text-left">
                    <thead className="border-b border-gray-200 text-sm text-slate-500">
                    <tr>
                        {['Data', 'Fornecedor', 'Itens', 'Total', ''].map(t => <th key={t} className="p-3">{t}</th>)}
                    </tr>
                    </thead>
                    <tbody>
                    {dados?.content.map(c => (
                        <tr key={c.id} className="border-b border-gray-100">
                            <td className="p-3">{dataBr(c.data)}</td>
                            <td className="p-3">{c.fornecedorNome}</td>
                            <td className="p-3">{c.itens.length}</td>
                            <td className="p-3">{moeda.format(c.total)}</td>
                            <td className="p-3">
                                <button type="button" className={botaoSecundario} onClick={() => setDetalhe(c)}
                                        aria-label={`Ver compra de ${c.fornecedorNome}`}>
                                    <Eye size={16} />
                                </button>
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
                {dados?.content.length === 0 && <p className="p-4 text-slate-500">Nenhuma compra registrada.</p>}
            </div>

            {total > 1 && (
                <div className="mt-4 flex items-center justify-center gap-4">
                    <button type="button" className={botaoSecundario} disabled={pagina === 0}
                            onClick={() => setPagina(pagina - 1)}>Anterior</button>
                    <span>{pagina + 1} de {total}</span>
                    <button type="button" className={botaoSecundario} disabled={pagina + 1 >= total}
                            onClick={() => setPagina(pagina + 1)}>Próxima</button>
                </div>
            )}

            {nova && (
                <Modal titulo="Nova compra" aoFechar={() => setNova(false)}>
                    <CompraForm aoSalvar={aoSalvar} />
                </Modal>
            )}

            {detalhe && (
                <Modal titulo="Detalhes da compra" aoFechar={() => setDetalhe(null)}>
                    <p className="mb-3 text-slate-600">{detalhe.fornecedorNome} · {dataBr(detalhe.data)}</p>
                    <ul>
                        {detalhe.itens.map(i => (
                            <li key={i.id} className="flex justify-between gap-3 border-b border-gray-100 py-2">
                                <span>{i.produtoNome}</span>
                                <span>{i.quantidade} × {moeda.format(i.custoUnitario)}</span>
                            </li>
                        ))}
                    </ul>
                    <p className="mt-3 text-right font-bold">Total: {moeda.format(detalhe.total)}</p>
                </Modal>
            )}
        </>
    )
}
