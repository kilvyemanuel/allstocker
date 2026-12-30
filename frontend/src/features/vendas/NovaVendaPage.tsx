import { Plus, ScanBarcode, Trash2 } from 'lucide-react'
import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import type { Produto } from '../../api/catalogo'
import { listarProdutosAtivos } from '../../api/compras'
import type { Parceiro } from '../../api/parceiros'
import { confirmarVenda, listarClientesAtivos, type FormaPagamento } from '../../api/vendas'
import { botao, botaoSecundario, campo, cartao } from '../../components/estilos'
import { moeda } from '../compras/formatos'

const formas: Record<FormaPagamento, string> = { DINHEIRO: 'Dinheiro', PIX: 'Pix', DEBITO: 'Débito', CREDITO: 'Crédito' }

// As contas são feitas em centavos para evitar erros de ponto flutuante
const centavos = (valor: number) => Math.round(valor * 100 + 1e-7)
const reais = (valor: number) => moeda.format(valor / 100)

type Item = { produto: Produto; quantidade: string }
type Pagamento = { chave: number; forma: FormaPagamento; valor: string }

let proximaChave = 0

export default function NovaVendaPage() {
    const [produtos, setProdutos] = useState<Produto[]>([])
    const [clientes, setClientes] = useState<Parceiro[]>([])
    const [codigo, setCodigo] = useState('')
    const [itens, setItens] = useState<Item[]>([])
    const [clienteId, setClienteId] = useState('')
    const [desconto, setDesconto] = useState('')
    const [pagamentos, setPagamentos] = useState<Pagamento[]>([])
    const [erro, setErro] = useState('')
    const [aviso, setAviso] = useState('')
    const [salvando, setSalvando] = useState(false)
    const leitor = useRef<HTMLInputElement>(null)

    const carregarProdutos = useCallback(() => {
        listarProdutosAtivos().then(setProdutos).catch((e: Error) => setErro(e.message))
    }, [])

    useEffect(carregarProdutos, [carregarProdutos])

    useEffect(() => {
        listarClientesAtivos().then(setClientes).catch((e: Error) => setErro(e.message))
    }, [])

    const subtotal = itens.reduce((soma, i) => soma + centavos(i.produto.precoVenda * Number(i.quantidade)), 0)
    const total = subtotal - centavos(Number(desconto))
    const pago = pagamentos.reduce((soma, p) => soma + centavos(Number(p.valor)), 0)
    const falta = total - pago
    const podeFinalizar = itens.length > 0 && total >= 0 && falta === 0 && !salvando

    function adicionar(produto: Produto) {
        setErro('')
        setAviso('')
        setItens((atuais) => atuais.some((i) => i.produto.id === produto.id)
            ? atuais.map((i) => i.produto.id === produto.id ? { ...i, quantidade: String(Number(i.quantidade) + 1) } : i)
            : [...atuais, { produto, quantidade: '1' }])
    }

    function lerCodigo(evento: FormEvent) {
        evento.preventDefault()
        const lido = codigo.trim().toLowerCase()
        if (!lido) return

        const produto = produtos.find((p) => p.codigoBarras === codigo.trim())
            ?? produtos.find((p) => p.sku.toLowerCase() === lido)

        if (produto) adicionar(produto)
        else setErro(`Nenhum produto ativo com o código ${codigo.trim()}`)
        setCodigo('')
    }

    function alterarPagamento(chave: number, mudanca: Partial<Pagamento>) {
        setPagamentos(pagamentos.map((p) => p.chave === chave ? { ...p, ...mudanca } : p))
    }

    async function finalizar(evento: FormEvent) {
        evento.preventDefault()
        setErro('')
        setSalvando(true)

        try {
            const venda = await confirmarVenda({
                clienteId: clienteId || null,
                desconto: Number(desconto),
                itens: itens.map((i) => ({ produtoId: i.produto.id, quantidade: Number(i.quantidade) })),
                pagamentos: pagamentos.map((p) => ({ forma: p.forma, valor: Number(p.valor) })),
            })
            setItens([])
            setPagamentos([])
            setDesconto('')
            setClienteId('')
            setAviso(`Venda registrada: ${moeda.format(venda.total)}`)
            carregarProdutos() // atualiza os saldos
            leitor.current?.focus()
        } catch (e) {
            setErro((e as Error).message)
        } finally {
            setSalvando(false)
        }
    }

    return (
        <>
            <h1 className="mb-4 text-2xl font-bold">Nova venda</h1>

            {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}
            {aviso && <p role="status" className="mb-4 font-semibold text-green-700">{aviso}</p>}

            <div className="mb-4 flex flex-wrap gap-3">
                <form onSubmit={lerCodigo} className="relative min-w-64 flex-1">
                    <ScanBarcode size={20} className="absolute left-3 top-3.5 text-gray-400" />
                    <input ref={leitor} autoFocus className={`${campo} pl-11`} value={codigo}
                           aria-label="Código de barras ou SKU" placeholder="Leia o código de barras ou digite o SKU"
                           onChange={(e) => setCodigo(e.target.value)} />
                </form>
                <select className={`${campo} sm:w-64`} aria-label="Adicionar pelo nome" value=""
                        onChange={(e) => { const p = produtos.find((x) => x.id === e.target.value); if (p) adicionar(p) }}>
                    <option value="">Ou escolha pelo nome</option>
                    {produtos.map((p) => <option key={p.id} value={p.id}>{p.nome}</option>)}
                </select>
            </div>

            <form onSubmit={finalizar} className="flex flex-col gap-4">
                <div className={cartao}>
                    <table className="w-full text-left">
                        <thead className="border-b border-gray-200 text-sm text-slate-500">
                        <tr>{['Produto', 'Preço', 'Quantidade', 'Subtotal', ''].map((t) => <th key={t} className="p-3">{t}</th>)}</tr>
                        </thead>
                        <tbody>
                        {itens.map(({ produto, quantidade }) => (
                            <tr key={produto.id} className="border-b border-gray-100">
                                <td className="p-3">
                                    {produto.nome}
                                    {Number(quantidade) > produto.saldo && (
                                        <span className="block text-sm text-red-600">Saldo disponível: {produto.saldo}</span>
                                    )}
                                </td>
                                <td className="p-3">{moeda.format(produto.precoVenda)}</td>
                                <td className="p-3">
                                    <input type="number" min="0.001" step="0.001" required className={`${campo} w-28`}
                                           aria-label={`Quantidade de ${produto.nome}`} value={quantidade}
                                           onChange={(e) => setItens(itens.map((i) => i.produto.id === produto.id ? { ...i, quantidade: e.target.value } : i))} />
                                </td>
                                <td className="p-3">{reais(centavos(produto.precoVenda * Number(quantidade)))}</td>
                                <td className="p-3">
                                    <button type="button" className={botaoSecundario} aria-label={`Remover ${produto.nome}`}
                                            onClick={() => setItens(itens.filter((i) => i.produto.id !== produto.id))}>
                                        <Trash2 size={16} />
                                    </button>
                                </td>
                            </tr>
                        ))}
                        </tbody>
                    </table>
                    {itens.length === 0 && <p className="p-4 text-slate-500">Nenhum item na venda.</p>}
                </div>

                <div className="grid gap-4 md:grid-cols-2">
                    <div className="flex flex-col gap-4 rounded-2xl bg-white p-5 font-semibold shadow">
                        <label>Cliente (opcional)
                            <select className={campo} value={clienteId} onChange={(e) => setClienteId(e.target.value)}>
                                <option value="">Consumidor não identificado</option>
                                {clientes.map((c) => <option key={c.id} value={c.id}>{c.nome}</option>)}
                            </select>
                        </label>
                        <label>Desconto (R$)
                            <input type="number" min="0" step="0.01" className={campo} value={desconto}
                                   onChange={(e) => setDesconto(e.target.value)} />
                        </label>
                        <p className="text-slate-500">Subtotal: {reais(subtotal)}</p>
                        <p className="text-2xl font-bold">Total: {reais(total)}</p>
                    </div>

                    <div className="flex flex-col gap-3 rounded-2xl bg-white p-5 shadow">
                        <h2 className="font-bold">Pagamentos</h2>
                        {pagamentos.map((p, indice) => (
                            <div key={p.chave} className="flex gap-2">
                                <select className={campo} aria-label={`Forma do pagamento ${indice + 1}`} value={p.forma}
                                        onChange={(e) => alterarPagamento(p.chave, { forma: e.target.value as FormaPagamento })}>
                                    {Object.entries(formas).map(([valor, nome]) => <option key={valor} value={valor}>{nome}</option>)}
                                </select>
                                <input type="number" min="0.01" step="0.01" required className={campo} value={p.valor}
                                       aria-label={`Valor do pagamento ${indice + 1}`}
                                       onChange={(e) => alterarPagamento(p.chave, { valor: e.target.value })} />
                                <button type="button" className={botaoSecundario} aria-label={`Remover pagamento ${indice + 1}`}
                                        onClick={() => setPagamentos(pagamentos.filter((x) => x.chave !== p.chave))}>
                                    <Trash2 size={16} />
                                </button>
                            </div>
                        ))}
                        <button type="button" className={botaoSecundario} disabled={falta <= 0}
                                onClick={() => setPagamentos([...pagamentos, { chave: proximaChave++, forma: 'DINHEIRO', valor: (falta / 100).toFixed(2) }])}>
                            <Plus size={16} /> Adicionar pagamento
                        </button>
                        {itens.length > 0 && falta !== 0 && (
                            <p className="font-semibold text-red-600">{falta > 0 ? `Falta ${reais(falta)}` : `Excedeu ${reais(-falta)}`}</p>
                        )}
                        <button type="submit" className={botao} disabled={!podeFinalizar}>
                            {salvando ? 'Registrando...' : 'Finalizar venda'}
                        </button>
                    </div>
                </div>
            </form>
        </>
    )
}
