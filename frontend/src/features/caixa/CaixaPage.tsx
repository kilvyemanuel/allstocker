import { ArrowLeftRight, Plus } from 'lucide-react'
import { useCallback, useEffect, useState } from 'react'
import { listarCaixas, type Caixa } from '../../api/caixa'
import type { Pagina } from '../../api/catalogo'
import { usePodeOperarCaixa } from '../../auth/usePodeOperarCaixa'
import { botao, botaoSecundario, cartao } from '../../components/estilos'
import Modal from '../../components/Modal'
import AbrirCaixaForm from './AbrirCaixaForm'
import MovimentoCaixaForm from './MovimentoCaixaForm'

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })
const dataHora = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

export default function CaixaPage() {
    const podeOperar = usePodeOperarCaixa()
    const [pagina, setPagina] = useState<Pagina<Caixa> | null>(null)
    const [page, setPage] = useState(0)
    const [abrindo, setAbrindo] = useState(false)
    const [movimentando, setMovimentando] = useState<Caixa | null>(null)
    const [erro, setErro] = useState('')

    const carregar = useCallback(() => {
        let atual = true
        listarCaixas(page)
            .then((p) => { if (atual) { setPagina(p); setErro('') } })
            .catch((e: Error) => { if (atual) setErro(e.message) })
        return () => { atual = false }
    }, [page])

    useEffect(carregar, [carregar])

    const numero = pagina?.page.number ?? 0
    const total = pagina?.page.totalPages ?? 0

    return (
        <>
            <div className="mb-4 flex items-center justify-between">
                <h1 className="text-2xl font-bold">Caixa</h1>
                {podeOperar && (
                    <button type="button" className={botao} onClick={() => setAbrindo(true)}>
                        <Plus size={18} /> Abrir caixa
                    </button>
                )}
            </div>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}

            <div className={cartao}>
                <table className="w-full text-left">
                    <thead className="border-b border-gray-200 text-sm text-slate-500">
                    <tr>
                        {['Aberto em', 'Status', 'Saldo inicial', 'Esperado', ''].map((t) => <th key={t} className="p-3">{t}</th>)}
                    </tr>
                    </thead>
                    <tbody>
                    {pagina?.content.map((c) => (
                        <tr key={c.id} className="border-b border-gray-100">
                            <td className="p-3">{dataHora.format(new Date(c.abertoEm))}</td>
                            <td className="p-3">{c.status === 'ABERTO' ? 'Aberto' : 'Fechado'}</td>
                            <td className="p-3">{moeda.format(c.saldoInicial)}</td>
                            <td className="p-3">{moeda.format(c.esperado)}</td>
                            <td className="p-3">
                                {podeOperar && c.status === 'ABERTO' && (
                                    <button
                                        type="button"
                                        className={botaoSecundario}
                                        aria-label="Movimentar caixa"
                                        title="Movimentar caixa"
                                        onClick={() => setMovimentando(c)}
                                    >
                                        <ArrowLeftRight size={16} />
                                    </button>
                                )}
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
                {pagina?.content.length === 0 && <p className="p-4 text-slate-500">Nenhum caixa encontrado.</p>}
            </div>

            {total > 1 && (
                <div className="mt-4 flex items-center justify-center gap-4">
                    <button type="button" className={botaoSecundario} disabled={numero === 0} onClick={() => setPage(numero - 1)}>Anterior</button>
                    <span>{numero + 1} de {total}</span>
                    <button type="button" className={botaoSecundario} disabled={numero + 1 >= total} onClick={() => setPage(numero + 1)}>Próxima</button>
                </div>
            )}

            {abrindo && (
                <Modal titulo="Abrir caixa" aoFechar={() => setAbrindo(false)}>
                    <AbrirCaixaForm aoSalvar={() => {
                        setAbrindo(false)
                        if (page === 0) carregar()
                        else setPage(0)
                    }} />
                </Modal>
            )}

            {movimentando && (
                <Modal titulo="Registrar movimento" aoFechar={() => setMovimentando(null)}>
                    <MovimentoCaixaForm
                        caixa={movimentando}
                        aoSalvar={() => { setMovimentando(null); carregar() }}
                    />
                </Modal>
            )}
        </>
    )
}