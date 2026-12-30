import { Plus, Trash2 } from 'lucide-react'
import { useEffect, useState, type FormEvent } from 'react'
import type { Produto } from '../../api/catalogo'
import { listarProdutosAtivos } from '../../api/compras'
import {
    atualizarOrcamento,
    criarOrcamento,
    listarClientes,
    type Orcamento
} from '../../api/orcamentos'
import type { Parceiro } from '../../api/parceiros'
import { botao, botaoSecundario, campo } from '../../components/estilos'
import { moeda } from '../compras/formatos'

type LinhaItem = {
    chave: number
    produtoId: string
    produtoNome: string
    quantidade: string
}

const emCentavos = (valor: number) => Math.round(valor * 100)

let proximaChave = 0
const itemVazio = (): LinhaItem => ({
    chave: proximaChave++,
    produtoId: '',
    produtoNome: '',
    quantidade: ''
})

export default function EditarOrcamentoForm({
    orcamento,
    aoSalvar
}: {
    orcamento?: Orcamento
    aoSalvar: () => void
}) {
    const [hoje] = useState(() => new Date().toLocaleDateString('en-CA')) // AAAA-MM-DD local

    const [clientes, setClientes] = useState<Parceiro[]>([])
    const [produtos, setProdutos] = useState<Produto[]>([])
    const [carregando, setCarregando] = useState(true)

    const [clienteId, setClienteId] = useState(orcamento?.clienteId ?? '')
    const [validade, setValidade] = useState(orcamento?.validade ?? hoje)
    const [desconto, setDesconto] = useState(
        orcamento ? orcamento.desconto.toFixed(2) : '0.00'
    )
    const [itens, setItens] = useState<LinhaItem[]>(() =>
        orcamento && orcamento.itens.length > 0
            ? orcamento.itens.map(i => ({
                chave: proximaChave++,
                produtoId: i.produtoId,
                produtoNome: i.produtoNome,
                quantidade: String(i.quantidade)
            }))
            : [itemVazio()]
    )

    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    useEffect(() => {
        let atual = true
        Promise.all([listarClientes(), listarProdutosAtivos()])
            .then(([c, p]) => {
                if (!atual) return
                setClientes(c)
                setProdutos(p)
            })
            .catch((e: Error) => {
                if (atual) setErro(e.message)
            })
            .finally(() => {
                if (atual) setCarregando(false)
            })
        return () => { atual = false }
    }, [])

    const produtosPorId = new Map(produtos.map(p => [p.id, p]))
    const todosProdutosEncontrados =
        !carregando && itens.every(i => i.produtoId !== '' && produtosPorId.has(i.produtoId))

    const subtotalCentavos = itens.reduce((soma, i) => {
        const produto = produtosPorId.get(i.produtoId)
        if (!produto) return soma
        return soma + emCentavos((Number(i.quantidade) || 0) * produto.precoVenda)
    }, 0)

    const descontoCentavos = emCentavos(Number(desconto) || 0)
    const totalCentavos = Math.max(0, subtotalCentavos - descontoCentavos)
    const descontoInvalido = todosProdutosEncontrados && descontoCentavos > subtotalCentavos

    function alterar(chave: number, mudanca: Partial<LinhaItem>) {
        setItens(itens.map(i => (i.chave === chave ? { ...i, ...mudanca } : i)))
    }

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setErro('')

        if (descontoInvalido) {
            setErro('O desconto deve estar entre zero e o subtotal.')
            return
        }

        setSalvando(true)

        const dados = {
            clienteId: clienteId || null,
            validade,
            desconto: Number(Number(desconto).toFixed(2)),
            itens: itens.map(i => ({
                produtoId: i.produtoId,
                quantidade: Number(i.quantidade)
            }))
        }

        try {
            if (orcamento) {
                await atualizarOrcamento(orcamento.id, dados)
            } else {
                await criarOrcamento(dados)
            }
            aoSalvar()
        } catch (e) {
            const mensagemPadrao = orcamento
                ? 'Não foi possível atualizar o orçamento.'
                : 'Não foi possível criar o orçamento.'
            setErro(e instanceof Error ? e.message : mensagemPadrao)
            setSalvando(false)
        }
    }

    const textoBotao = orcamento
        ? (salvando ? 'Salvando...' : 'Salvar alterações')
        : (salvando ? 'Criando...' : 'Criar orçamento')

    return (
        <form onSubmit={salvar} className="flex flex-col gap-4">
            <label className="font-semibold">
                Cliente
                <select
                    className={campo}
                    value={clienteId}
                    onChange={e => setClienteId(e.target.value)}
                >
                    <option value="">Sem cliente</option>
                    {clientes
                        .filter(c => c.ativo || c.id === orcamento?.clienteId)
                        .map(c => (
                            <option key={c.id} value={c.id}>
                                {c.nome}{c.ativo ? '' : ' (inativo)'}
                            </option>
                        ))}
                </select>
            </label>

            <div className="flex gap-3">
                <label className="flex-1 font-semibold">
                    Validade
                    <input
                        type="date"
                        className={campo}
                        value={validade}
                        min={hoje}
                        required
                        onChange={e => setValidade(e.target.value)}
                    />
                </label>

                <label className="flex-1 font-semibold">
                    Desconto (R$)
                    <input
                        type="number"
                        min="0"
                        step="0.01"
                        className={campo}
                        value={desconto}
                        required
                        onChange={e => setDesconto(e.target.value)}
                    />
                </label>
            </div>

            {itens.map((item, indice) => {
                const produtoInativo =
                    !carregando && item.produtoId !== '' && !produtosPorId.has(item.produtoId)

                return (
                    <fieldset key={item.chave} className="rounded-xl border border-gray-200 p-3">
                        <legend className="px-1 text-sm font-semibold text-slate-500">
                            Item {indice + 1}
                        </legend>

                        <label className="font-semibold">
                            Produto
                            <select
                                className={campo}
                                value={item.produtoId}
                                required
                                onChange={e => {
                                    const selecionado = produtosPorId.get(e.target.value)
                                    alterar(item.chave, {
                                        produtoId: e.target.value,
                                        produtoNome: selecionado?.nome ?? ''
                                    })
                                }}
                            >
                                <option value="">Selecione</option>
                                {produtoInativo && (
                                    <option value={item.produtoId}>
                                        {item.produtoNome || item.produtoId} (inativo)
                                    </option>
                                )}
                                {produtos.map(p => (
                                    <option key={p.id} value={p.id}>
                                        {p.sku} - {p.nome} ({moeda.format(p.precoVenda)})
                                    </option>
                                ))}
                            </select>
                        </label>

                        <div className="mt-3 flex items-end gap-3">
                            <label className="flex-1 font-semibold">
                                Quantidade
                                <input
                                    type="number"
                                    min="0.001"
                                    max="999999999.999"
                                    step="0.001"
                                    className={campo}
                                    required
                                    value={item.quantidade}
                                    onChange={e => alterar(item.chave, { quantidade: e.target.value })}
                                />
                            </label>

                            <button
                                type="button"
                                className={botaoSecundario}
                                disabled={itens.length === 1}
                                aria-label={`Remover item ${indice + 1}`}
                                onClick={() => setItens(itens.filter(i => i.chave !== item.chave))}
                            >
                                <Trash2 size={16} />
                            </button>
                        </div>
                    </fieldset>
                )
            })}

            <button
                type="button"
                className={botaoSecundario}
                onClick={() => setItens([...itens, itemVazio()])}
            >
                <Plus size={16} /> Adicionar item
            </button>

            {!carregando && (
                <div className="text-right text-sm">
                    <p className="text-slate-600">Subtotal: {moeda.format(subtotalCentavos / 100)}</p>
                    <p className="text-lg font-bold text-slate-900">
                        Total estimado: {moeda.format(totalCentavos / 100)}
                    </p>
                    {descontoInvalido && (
                        <p className="text-red-600">O desconto não pode ser maior que o subtotal.</p>
                    )}
                    <p className="text-xs text-slate-500">
                        Os preços unitários usam o valor atual do cadastro de produtos ao salvar.
                    </p>
                </div>
            )}

            {erro && <p role="alert" className="text-sm text-red-600">{erro}</p>}

            <button type="submit" className={botao} disabled={salvando || carregando}>
                {textoBotao}
            </button>
        </form>
    )
}