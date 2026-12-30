import { ArrowRightLeft, Eye, Pencil, Plus, XCircle } from 'lucide-react'
import { useEffect, useState } from 'react'
import type { Pagina } from '../../api/catalogo'
import {
    buscarOrcamento,
    cancelarOrcamento,
    listarClientes,
    listarOrcamentos,
    type Orcamento,
    type StatusOrcamento
} from '../../api/orcamentos'
import type { Parceiro } from '../../api/parceiros'
import { botao, botaoSecundario, cartao } from '../../components/estilos'
import Modal from '../../components/Modal'
import { dataBr, moeda } from '../compras/formatos'
import ConverterOrcamentoForm from './ConverterOrcamentoForm'
import EditarOrcamentoForm from './EditarOrcamentoForm'

const rotulosStatus: Record<StatusOrcamento, string> = {
    ABERTO: 'Aberto',
    CONVERTIDO: 'Convertido',
    CANCELADO: 'Cancelado'
}

const coresStatus: Record<StatusOrcamento, string> = {
    ABERTO: 'bg-blue-100 text-blue-800',
    CONVERTIDO: 'bg-green-100 text-green-800',
    CANCELADO: 'bg-slate-200 text-slate-700'
}

export default function OrcamentosPage() {
    const [hoje] = useState(() => new Date().toLocaleDateString('en-CA')) // AAAA-MM-DD local

    const [dados, setDados] = useState<Pagina<Orcamento> | null>(null)
    const [clientes, setClientes] = useState<Parceiro[]>([])
    const [pagina, setPagina] = useState(0)
    const [atualizacao, setAtualizacao] = useState(0)

    const [criando, setCriando] = useState(false)
    const [detalhe, setDetalhe] = useState<Orcamento | null>(null)
    const [erroDetalhe, setErroDetalhe] = useState('')
    const [editando, setEditando] = useState<Orcamento | null>(null)
    const [convertendo, setConvertendo] = useState<Orcamento | null>(null)
    const [cancelando, setCancelando] = useState<Orcamento | null>(null)
    const [cancelandoEnvio, setCancelandoEnvio] = useState(false)
    const [erroCancelamento, setErroCancelamento] = useState('')

    const [erro, setErro] = useState('')
    const [sucesso, setSucesso] = useState('')

    useEffect(() => {
        let atual = true
        listarClientes()
            .then(lista => { if (atual) setClientes(lista) })
            .catch(() => { if (atual) setClientes([]) })
        return () => { atual = false }
    }, [])

    useEffect(() => {
        let atual = true
        listarOrcamentos(pagina)
            .then(d => { if (atual) { setDados(d); setErro('') } })
            .catch((e: Error) => { if (atual) setErro(e.message) })
        return () => { atual = false }
    }, [pagina, atualizacao])

    const detalheId = detalhe?.id

    useEffect(() => {
        if (!detalheId) return
        let atual = true
        buscarOrcamento(detalheId)
            .then(d => { if (atual) { setDetalhe(d); setErroDetalhe('') } })
            .catch((e: Error) => { if (atual) setErroDetalhe(e.message) })
        return () => { atual = false }
    }, [detalheId])

    const clientesPorId = new Map(clientes.map(c => [c.id, c.nome]))

    function nomeCliente(clienteId: string | null) {
        if (!clienteId) return 'Sem cliente'
        return clientesPorId.get(clienteId) ?? 'Cliente não encontrado'
    }

    function estaExpirado(orcamento: Orcamento) {
        return orcamento.status === 'ABERTO' && orcamento.validade < hoje
    }

    function aoCriar() {
        setCriando(false)
        setPagina(0)
        setSucesso('Orçamento criado com sucesso.')
        setAtualizacao(v => v + 1)
    }

    function aoSalvarEdicao() {
        setEditando(null)
        setSucesso('Orçamento atualizado com sucesso.')
        setAtualizacao(v => v + 1)
    }

    function aoConverter() {
        setConvertendo(null)
        setSucesso('Orçamento convertido em venda com sucesso.')
        setAtualizacao(v => v + 1)
    }

    async function confirmarCancelamento() {
        if (!cancelando) return
        setErroCancelamento('')
        setCancelandoEnvio(true)

        try {
            await cancelarOrcamento(cancelando.id)
            setCancelando(null)
            setSucesso('Orçamento cancelado com sucesso.')
            setAtualizacao(v => v + 1)
        } catch (e) {
            setErroCancelamento(
                e instanceof Error ? e.message : 'Não foi possível cancelar o orçamento.'
            )
        } finally {
            setCancelandoEnvio(false)
        }
    }

    const totalPaginas = dados?.page.totalPages ?? 0

    return (
        <>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Orçamentos</h1>
                <button
                    type="button"
                    className={botao}
                    onClick={() => { setSucesso(''); setCriando(true) }}
                >
                    <Plus size={18} /> Novo orçamento
                </button>
            </div>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}
            {sucesso && <p role="status" className="mb-4 text-green-700">{sucesso}</p>}

            <div className={cartao}>
                <table className="w-full text-left">
                    <thead className="border-b border-gray-200 text-sm text-slate-500">
                    <tr>
                        {['Validade', 'Cliente', 'Status', 'Itens', 'Total', ''].map(t => (
                            <th key={t} className="p-3">{t}</th>
                        ))}
                    </tr>
                    </thead>
                    <tbody>
                    {dados?.content.map(o => {
                        const cliente = nomeCliente(o.clienteId)
                        const expirado = estaExpirado(o)
                        const podeAlterar = o.status === 'ABERTO' && !expirado
                        const rotuloStatus = expirado ? 'Expirado' : rotulosStatus[o.status]
                        const corStatus = expirado ? 'bg-amber-100 text-amber-800' : coresStatus[o.status]

                        return (
                            <tr key={o.id} className="border-b border-gray-100">
                                <td className="p-3">{dataBr(o.validade)}</td>
                                <td className="p-3">{cliente}</td>
                                <td className="p-3">
                                    <span className={`inline-block rounded-full px-2.5 py-0.5 text-xs font-semibold ${corStatus}`}>
                                        {rotuloStatus}
                                    </span>
                                </td>
                                <td className="p-3">{o.itens.length}</td>
                                <td className="p-3">{moeda.format(o.total)}</td>
                                <td className="p-3">
                                    <div className="flex items-center justify-end gap-2">
                                        <button
                                            type="button"
                                            className={botaoSecundario}
                                            title="Ver detalhes"
                                            aria-label={`Ver orçamento de ${cliente}`}
                                            onClick={() => { setErroDetalhe(''); setDetalhe(o) }}
                                        >
                                            <Eye size={16} />
                                        </button>

                                        {podeAlterar && (
                                            <>
                                                <button
                                                    type="button"
                                                    className={botaoSecundario}
                                                    title="Editar orçamento"
                                                    aria-label={`Editar orçamento de ${cliente}`}
                                                    onClick={() => { setSucesso(''); setEditando(o) }}
                                                >
                                                    <Pencil size={16} />
                                                </button>

                                                <button
                                                    type="button"
                                                    className={botaoSecundario}
                                                    title="Converter em venda"
                                                    aria-label={`Converter orçamento de ${cliente}`}
                                                    onClick={() => { setSucesso(''); setConvertendo(o) }}
                                                >
                                                    <ArrowRightLeft size={16} />
                                                </button>

                                                <button
                                                    type="button"
                                                    className="inline-flex items-center justify-center gap-2 rounded-lg border border-gray-300 px-3 py-2 font-semibold text-red-600 cursor-pointer transition hover:bg-red-50 disabled:opacity-50 disabled:cursor-not-allowed"
                                                    title="Cancelar orçamento"
                                                    aria-label={`Cancelar orçamento de ${cliente}`}
                                                    onClick={() => {
                                                        setSucesso('')
                                                        setErroCancelamento('')
                                                        setCancelando(o)
                                                    }}
                                                >
                                                    <XCircle size={16} />
                                                </button>
                                            </>
                                        )}
                                    </div>
                                </td>
                            </tr>
                        )
                    })}
                    </tbody>
                </table>
                {dados?.content.length === 0 && (
                    <p className="p-4 text-slate-500">Nenhum orçamento encontrado.</p>
                )}
            </div>

            {totalPaginas > 1 && (
                <div className="mt-4 flex items-center justify-center gap-4">
                    <button
                        type="button"
                        className={botaoSecundario}
                        disabled={pagina === 0}
                        onClick={() => { setSucesso(''); setPagina(pagina - 1) }}
                    >
                        Anterior
                    </button>
                    <span>{pagina + 1} de {totalPaginas}</span>
                    <button
                        type="button"
                        className={botaoSecundario}
                        disabled={pagina + 1 >= totalPaginas}
                        onClick={() => { setSucesso(''); setPagina(pagina + 1) }}
                    >
                        Próxima
                    </button>
                </div>
            )}

            {criando && (
                <Modal titulo="Novo orçamento" aoFechar={() => setCriando(false)}>
                    <EditarOrcamentoForm aoSalvar={aoCriar} />
                </Modal>
            )}

            {detalhe && (
                <Modal
                    titulo="Detalhes do orçamento"
                    aoFechar={() => { setDetalhe(null); setErroDetalhe('') }}
                >
                    {erroDetalhe && (
                        <p role="alert" className="mb-3 text-sm text-red-600">{erroDetalhe}</p>
                    )}
                    <p className="mb-3 text-slate-600">
                        {nomeCliente(detalhe.clienteId)} · Validade: {dataBr(detalhe.validade)} ·{' '}
                        {estaExpirado(detalhe) ? 'Expirado' : rotulosStatus[detalhe.status]}
                    </p>
                    <ul>
                        {detalhe.itens.map((i, indice) => (
                            <li
                                key={`${i.produtoId}-${indice}`}
                                className="flex justify-between gap-3 border-b border-gray-100 py-2"
                            >
                                <span>{i.produtoNome}</span>
                                <span>{i.quantidade} × {moeda.format(i.precoUnitario)}</span>
                            </li>
                        ))}
                    </ul>
                    <div className="mt-3 text-right">
                        <p className="text-sm text-slate-600">
                            Desconto: {moeda.format(detalhe.desconto)}
                        </p>
                        <p className="font-bold">Total: {moeda.format(detalhe.total)}</p>
                    </div>
                </Modal>
            )}

            {editando && (
                <Modal titulo="Editar orçamento" aoFechar={() => setEditando(null)}>
                    <EditarOrcamentoForm orcamento={editando} aoSalvar={aoSalvarEdicao} />
                </Modal>
            )}

            {convertendo && (
                <Modal titulo="Converter orçamento em venda" aoFechar={() => setConvertendo(null)}>
                    <ConverterOrcamentoForm orcamento={convertendo} aoConverter={aoConverter} />
                </Modal>
            )}

            {cancelando && (
                <Modal
                    titulo="Cancelar orçamento"
                    aoFechar={() => {
                        if (!cancelandoEnvio) {
                            setCancelando(null)
                            setErroCancelamento('')
                        }
                    }}
                >
                    <p className="mb-4 text-slate-600">
                        Tem certeza que deseja cancelar o orçamento de{' '}
                        <strong className="text-slate-900">{nomeCliente(cancelando.clienteId)}</strong>{' '}
                        no valor de{' '}
                        <strong className="text-slate-900">{moeda.format(cancelando.total)}</strong>?
                        Essa ação não pode ser desfeita.
                    </p>

                    {erroCancelamento && (
                        <p role="alert" className="mb-4 text-sm text-red-600">{erroCancelamento}</p>
                    )}

                    <div className="flex justify-end gap-3">
                        <button
                            type="button"
                            className={botaoSecundario}
                            disabled={cancelandoEnvio}
                            onClick={() => { setCancelando(null); setErroCancelamento('') }}
                        >
                            Voltar
                        </button>
                        <button
                            type="button"
                            className="inline-flex items-center justify-center gap-2 rounded-xl bg-red-600 px-4 py-3 font-semibold text-white cursor-pointer transition hover:bg-red-700 disabled:opacity-60 disabled:cursor-not-allowed"
                            disabled={cancelandoEnvio}
                            onClick={confirmarCancelamento}
                        >
                            {cancelandoEnvio ? 'Cancelando...' : 'Confirmar cancelamento'}
                        </button>
                    </div>
                </Modal>
            )}
        </>
    )
}