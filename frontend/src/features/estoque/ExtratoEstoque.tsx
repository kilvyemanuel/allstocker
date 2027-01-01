import { useEffect, useState } from 'react'
import {
    listarMovimentacoes,
    type PaginaMovimentacoes
} from '../../api/estoque'

import type { Produto } from '../../api/catalogo'
import Modal from '../../components/Modal'
import { botaoSecundario } from '../../components/estilos'

type Props = {
    produto: Produto
    aoFechar: () => void
}

const tipos = {
    ENTRADA: 'Entrada',
    SAIDA: 'Saída',
    AJUSTE: 'Ajuste',
    ESTORNO: 'Estorno'
}

export default function ExtratoEstoque({
    produto,
    aoFechar
}: Props) {

    const [dados, setDados] = useState<PaginaMovimentacoes | null>(null)
    const [pagina, setPagina] = useState(0)
    const [carregando, setCarregando] = useState(true)
    const [erro, setErro] = useState('')

    useEffect(() => {
        let ativo = true

        async function carregarExtrato() {
            setCarregando(true)
            setErro('')

            try {
                const resposta = await listarMovimentacoes(
                    produto.id,
                    pagina
                )

                if (ativo) setDados(resposta)

            } catch (error) {
                if (ativo) {
                    setErro(
                        error instanceof Error
                            ? error.message
                            : 'Não foi possível consultar o extrato.'
                    )
                }
            } finally {
                if (ativo) setCarregando(false)
            }
        }

        carregarExtrato()

        return () => {
            ativo = false
        }
    }, [produto.id, pagina])

    return (
        <Modal
            titulo="Extrato de estoque"
            aoFechar={aoFechar}
        >

            <div className="mb-4 rounded-xl bg-blue-50 p-4">

                <p className="font-bold text-blue-900">
                    {produto.nome}
                </p>

                <p className="mt-1 text-sm text-slate-600">
                    SKU: {produto.sku}
                </p>

            </div>

            {carregando && <p>Carregando movimentações...</p>}

            {erro && (
                <p role="alert" className="text-red-600">
                    {erro}
                </p>
            )}

            {!carregando && !erro && dados && (
                <>

                    <div className="flex flex-col gap-3">

                        {dados.content.map(movimentacao => (
                            <div
                                key={movimentacao.id}
                                className="rounded-xl border border-slate-200 p-4"
                            >

                                <div className="flex flex-wrap items-center justify-between gap-2">

                                    <span className="font-bold text-blue-700">
                                        {tipos[movimentacao.tipo]}
                                    </span>

                                    <span className="text-sm text-slate-500">
                                        {new Date(movimentacao.criadoEm).toLocaleString(
                                            'pt-BR',
                                            {
                                                timeZone: 'America/Maceio',
                                                dateStyle: 'short',
                                                timeStyle: 'short'
                                            }
                                        )}
                                    </span>

                                </div>

                                <div className="mt-3 grid grid-cols-2 gap-2">

                                    <div>
                                        <p className="text-sm text-slate-500">
                                            Quantidade
                                        </p>

                                        <p className="font-semibold">
                                            {movimentacao.quantidade} {produto.unidade}
                                        </p>
                                    </div>

                                    <div>
                                        <p className="text-sm text-slate-500">
                                            Saldo resultante
                                        </p>

                                        <p className="font-semibold">
                                            {movimentacao.saldoResultante} {produto.unidade}
                                        </p>
                                    </div>

                                </div>

                                {movimentacao.motivo && (
                                    <p className="mt-3 text-sm text-slate-600">
                                        <strong>Motivo:</strong> {movimentacao.motivo}
                                    </p>
                                )}

                                <p className="mt-2 text-xs text-slate-500">
                                    Origem: {movimentacao.origemTipo}
                                </p>

                            </div>
                        ))}

                        {dados.content.length === 0 && (
                            <p className="py-4 text-center text-slate-500">
                                Nenhuma movimentação encontrada.
                            </p>
                        )}

                    </div>

                    <div className="mt-4 flex items-center justify-between gap-2">

                        <button
                            type="button"
                            className={botaoSecundario}
                            disabled={pagina === 0}
                            onClick={() => setPagina(pagina - 1)}
                        >
                            Anterior
                        </button>

                        <span className="text-sm">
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

        </Modal>
    )
}