import { Plus, Trash2 } from 'lucide-react'
import { useState, type FormEvent } from 'react'
import {
    converterOrcamento,
    type FormaPagamento,
    type Orcamento
} from '../../api/orcamentos'
import { botao, botaoSecundario, campo } from '../../components/estilos'
import { moeda } from '../compras/formatos'

type LinhaPagamento = {
    chave: number
    forma: FormaPagamento
    valor: string
}

const formasPagamento: { valor: FormaPagamento; rotulo: string }[] = [
    { valor: 'DINHEIRO', rotulo: 'Dinheiro' },
    { valor: 'PIX', rotulo: 'Pix' },
    { valor: 'DEBITO', rotulo: 'Débito' },
    { valor: 'CREDITO', rotulo: 'Crédito' }
]

const emCentavos = (valor: number) => Math.round(valor * 100)

let proximaChave = 0
const pagamentoInicial = (valor: number): LinhaPagamento => ({
    chave: proximaChave++,
    forma: 'DINHEIRO',
    valor: valor > 0 ? valor.toFixed(2) : ''
})

export default function ConverterOrcamentoForm({
    orcamento,
    aoConverter
}: {
    orcamento: Orcamento
    aoConverter: () => void
}) {
    const totalCentavos = emCentavos(orcamento.total)
    const [pagamentos, setPagamentos] = useState<LinhaPagamento[]>(() =>
        totalCentavos > 0 ? [pagamentoInicial(orcamento.total)] : []
    )
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    const somaCentavos = pagamentos.reduce(
        (soma, p) => soma + emCentavos(Number(p.valor) || 0),
        0
    )
    const restanteCentavos = totalCentavos - somaCentavos

    function alterar(chave: number, mudanca: Partial<LinhaPagamento>) {
        setPagamentos(pagamentos.map(p => (p.chave === chave ? { ...p, ...mudanca } : p)))
    }

    function adicionarPagamento() {
        const valorSugerido = restanteCentavos > 0 ? restanteCentavos / 100 : 0
        setPagamentos([...pagamentos, pagamentoInicial(valorSugerido)])
    }

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setErro('')

        if (totalCentavos > 0 && restanteCentavos !== 0) {
            setErro(`A soma dos pagamentos deve ser igual ao total: ${moeda.format(orcamento.total)}`)
            return
        }

        setSalvando(true)

        try {
            await converterOrcamento(orcamento.id, {
                pagamentos: totalCentavos > 0
                    ? pagamentos.map(p => ({
                        forma: p.forma,
                        valor: Number(Number(p.valor).toFixed(2))
                    }))
                    : []
            })
            aoConverter()
        } catch (e) {
            setErro(e instanceof Error ? e.message : 'Não foi possível converter o orçamento.')
            setSalvando(false)
        }
    }

    return (
        <form onSubmit={salvar} className="flex flex-col gap-4">
            <p className="text-slate-600">
                Total do orçamento: <strong className="text-slate-900">{moeda.format(orcamento.total)}</strong>
            </p>

            {totalCentavos === 0 ? (
                <p className="rounded-lg border border-gray-200 bg-slate-50 p-3 text-sm text-slate-600">
                    Orçamento com total zerado: nenhum pagamento será registrado na conversão.
                </p>
            ) : (
                <>
                    {pagamentos.map((pagamento, indice) => (
                        <fieldset key={pagamento.chave} className="rounded-xl border border-gray-200 p-3">
                            <legend className="px-1 text-sm font-semibold text-slate-500">
                                Pagamento {indice + 1}
                            </legend>

                            <div className="flex items-end gap-3">
                                <label className="flex-1 font-semibold">
                                    Forma
                                    <select
                                        className={campo}
                                        value={pagamento.forma}
                                        required
                                        onChange={e => alterar(pagamento.chave, { forma: e.target.value as FormaPagamento })}
                                    >
                                        {formasPagamento.map(f => (
                                            <option key={f.valor} value={f.valor}>{f.rotulo}</option>
                                        ))}
                                    </select>
                                </label>

                                <label className="flex-1 font-semibold">
                                    Valor
                                    <input
                                        type="number"
                                        min="0.01"
                                        step="0.01"
                                        className={campo}
                                        required
                                        value={pagamento.valor}
                                        onChange={e => alterar(pagamento.chave, { valor: e.target.value })}
                                    />
                                </label>

                                <button
                                    type="button"
                                    className={botaoSecundario}
                                    disabled={pagamentos.length === 1}
                                    aria-label={`Remover pagamento ${indice + 1}`}
                                    onClick={() => setPagamentos(pagamentos.filter(p => p.chave !== pagamento.chave))}
                                >
                                    <Trash2 size={16} />
                                </button>
                            </div>
                        </fieldset>
                    ))}

                    <button type="button" className={botaoSecundario} onClick={adicionarPagamento}>
                        <Plus size={16} /> Adicionar pagamento
                    </button>

                    <div className="text-right text-sm">
                        <p className="font-semibold">
                            Soma dos pagamentos: {moeda.format(somaCentavos / 100)}
                        </p>
                        {restanteCentavos > 0 && (
                            <p className="text-amber-700">Faltam: {moeda.format(restanteCentavos / 100)}</p>
                        )}
                        {restanteCentavos < 0 && (
                            <p className="text-red-600">Excede em: {moeda.format(Math.abs(restanteCentavos) / 100)}</p>
                        )}
                    </div>
                </>
            )}

            {erro && <p role="alert" className="text-sm text-red-600">{erro}</p>}

            <button type="submit" className={botao} disabled={salvando}>
                {salvando ? 'Convertendo...' : 'Confirmar conversão'}
            </button>
        </form>
    )
}