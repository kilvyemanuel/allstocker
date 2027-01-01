import { useEffect, useState } from 'react'
import { History, SlidersHorizontal } from 'lucide-react'

import {
    listarProdutos,
    type Produto,
    type Pagina
} from '../../api/catalogo'

import {
    botaoSecundario,
    cartao,
    campo
} from '../../components/estilos'

import AjusteForm from './AjusteForm'
import ExtratoEstoque from './ExtratoEstoque'

export default function EstoquePage() {

    const [dados, setDados] = useState<Pagina<Produto> | null>(null)
    const [pagina, setPagina] = useState(0)
    const [busca, setBusca] = useState('')
    const [erro, setErro] = useState('')
    const [carregando, setCarregando] = useState(true)
    const [atualizacao, setAtualizacao] = useState(0)

    const [produtoAjuste, setProdutoAjuste] = useState<Produto | null>(null)
    const [produtoExtrato, setProdutoExtrato] = useState<Produto | null>(null)

    useEffect(() => {
        let ativo = true

        async function carregarProdutos() {
            setCarregando(true)
            setErro('')

            try {
                const resposta = await listarProdutos({
                    busca,
                    categoriaId: '',
                    page: pagina
                })

                if (ativo) setDados(resposta)

            } catch (error) {
                if (ativo) {
                    setErro(
                        error instanceof Error
                            ? error.message
                            : 'Não foi possível carregar o estoque.'
                    )
                }
            } finally {
                if (ativo) setCarregando(false)
            }
        }

        carregarProdutos()

        return () => {
            ativo = false
        }
    }, [pagina, busca, atualizacao])

    function atualizarEstoque() {
        setProdutoAjuste(null)
        setAtualizacao(valor => valor + 1)
    }

    return (
        <section>

            <div className="mb-6">

                <h1 className="text-2xl font-bold">
                    Estoque
                </h1>

                <p className="mt-1 text-slate-500">
                    Consulte saldos, movimentações e realize ajustes.
                </p>

            </div>

            <div className="mb-6 max-w-md">

                <label className="font-semibold">
                    Buscar produto

                    <input
                        className={campo}
                        placeholder="Digite o nome do produto"
                        value={busca}
                        onChange={e => {
                            setBusca(e.target.value)
                            setPagina(0)
                        }}
                    />
                </label>

            </div>

            {carregando && <p>Carregando estoque...</p>}

            {erro && (
                <p role="alert" className="text-red-600">
                    {erro}
                </p>
            )}

            {!carregando && !erro && dados && (
                <>

                    <div className={cartao}>

                        <table className="w-full text-left">

                            <thead className="bg-slate-100 text-slate-700">

                                <tr>
                                    <th className="p-4">Produto</th>
                                    <th className="p-4">SKU</th>
                                    <th className="p-4">Saldo atual</th>
                                    <th className="p-4">Estoque mínimo</th>
                                    <th className="p-4">Ações</th>
                                </tr>

                            </thead>

                            <tbody>

                                {dados.content.map(produto => (
                                    <tr
                                        key={produto.id}
                                        className="border-b border-gray-100"
                                    >

                                        <td className="p-4 font-semibold">
                                            {produto.nome}

                                            {!produto.ativo && (
                                                <span className="ml-2 text-xs text-slate-500">
                                                    (Inativo)
                                                </span>
                                            )}
                                        </td>

                                        <td className="p-4">
                                            {produto.sku}
                                        </td>

                                        <td className="p-4">

                                            <span className={
                                                produto.saldo < produto.estoqueMinimo
                                                    ? 'font-bold text-red-600'
                                                    : 'font-semibold text-slate-700'
                                            }>
                                                {produto.saldo} {produto.unidade}
                                            </span>

                                        </td>

                                        <td className="p-4">
                                            {produto.estoqueMinimo} {produto.unidade}
                                        </td>

                                        <td className="p-4">

                                            <div className="flex gap-2">

                                                <button
                                                    type="button"
                                                    className={botaoSecundario}
                                                    onClick={() => setProdutoExtrato(produto)}
                                                    aria-label={`Extrato de ${produto.nome}`}
                                                >
                                                    <History size={16} />
                                                    Extrato
                                                </button>

                                                <button
                                                    type="button"
                                                    className={botaoSecundario}
                                                    onClick={() => setProdutoAjuste(produto)}
                                                    aria-label={`Ajustar estoque de ${produto.nome}`}
                                                >
                                                    <SlidersHorizontal size={16} />
                                                    Ajustar
                                                </button>

                                            </div>

                                        </td>

                                    </tr>
                                ))}

                                {dados.content.length === 0 && (
                                    <tr>
                                        <td colSpan={5} className="p-4 text-center">
                                            Nenhum produto encontrado.
                                        </td>
                                    </tr>
                                )}

                            </tbody>

                        </table>

                    </div>

                    <div className="mt-4 flex items-center justify-between">

                        <button
                            type="button"
                            className={botaoSecundario}
                            disabled={pagina === 0}
                            onClick={() => setPagina(pagina - 1)}
                        >
                            Anterior
                        </button>

                        <span>
                            Página {pagina + 1} de {Math.max(1, dados.page.totalPages)}
                        </span>

                        <button
                            type="button"
                            className={botaoSecundario}
                            disabled={pagina + 1 >= dados.page.totalPages}
                            onClick={() => setPagina(pagina + 1)}
                        >
                            Próxima
                        </button>

                    </div>

                </>
            )}

            {produtoAjuste && (
                <AjusteForm
                    produto={produtoAjuste}
                    aoFechar={() => setProdutoAjuste(null)}
                    aoSalvar={atualizarEstoque}
                />
            )}

            {produtoExtrato && (
                <ExtratoEstoque
                    produto={produtoExtrato}
                    aoFechar={() => setProdutoExtrato(null)}
                />
            )}

        </section>
    )
}