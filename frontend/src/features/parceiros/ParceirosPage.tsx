import { useEffect, useState } from 'react'
import { Plus, Pencil } from 'lucide-react'

import {
    listarParceiros,
    type Parceiro,
    type PaginaParceiros,
    type TipoParceiro
} from '../../api/parceiros'

import { botao, botaoSecundario, cartao } from '../../components/estilos'
import ParceiroForm from './ParceiroForm'

type Props = {
    tipo: TipoParceiro
}

export default function ParceirosPage({ tipo }: Props) {

    const [dados, setDados] = useState<PaginaParceiros | null>(null)
    const [pagina, setPagina] = useState(0)
    const [erro, setErro] = useState('')
    const [carregando, setCarregando] = useState(true)
    const [atualizacao, setAtualizacao] = useState(0)

    const [formularioAberto, setFormularioAberto] = useState(false)
    const [editando, setEditando] = useState<Parceiro | null>(null)

    const entidade = tipo === 'clientes' ? 'cliente' : 'fornecedor'
    const titulo = tipo === 'clientes' ? 'Clientes' : 'Fornecedores'

    useEffect(() => {
        let ativo = true

        async function carregar() {
            setCarregando(true)
            setErro('')

            try {
                const resposta = await listarParceiros(tipo, pagina)

                if (ativo) setDados(resposta)

            } catch (error) {
                if (ativo) {
                    setErro(
                        error instanceof Error
                            ? error.message
                            : 'Não foi possível carregar os cadastros.'
                    )
                }
            } finally {
                if (ativo) setCarregando(false)
            }
        }

        carregar()

        return () => {
            ativo = false
        }
    }, [tipo, pagina, atualizacao])

    function abrirFormulario(parceiro: Parceiro | null) {
        setEditando(parceiro)
        setFormularioAberto(true)
    }

    function atualizarLista() {
        setFormularioAberto(false)
        setAtualizacao(valor => valor + 1)
    }

    return (
        <section>

            <div className="mb-6 flex items-center justify-between gap-4">

                <div>
                    <h1 className="text-2xl font-bold">{titulo}</h1>

                    <p className="mt-1 text-slate-500">
                        Gerencie os {tipo} do AllStocker
                    </p>
                </div>

                <button
                    className={botao}
                    onClick={() => abrirFormulario(null)}
                >
                    <Plus size={18} />
                    Novo {entidade}
                </button>

            </div>

            {carregando && <p>Carregando...</p>}

            {erro && (
                <p role="alert" className="text-red-600">{erro}</p>
            )}

            {!carregando && !erro && dados && (
                <>
                    <div className={cartao}>

                        <table className="w-full text-left">

                            <thead className="bg-slate-100 text-slate-700">
                                <tr>
                                    <th className="p-4">Nome</th>
                                    <th className="p-4">CPF/CNPJ</th>
                                    <th className="p-4">Telefone</th>
                                    <th className="p-4">E-mail</th>
                                    <th className="p-4">Status</th>
                                    <th className="p-4">Ações</th>
                                </tr>
                            </thead>

                            <tbody>

                                {dados.content.map(parceiro => (
                                    <tr
                                        key={parceiro.id}
                                        className="border-b border-gray-100"
                                    >
                                        <td className="p-4">{parceiro.nome}</td>
                                        <td className="p-4">{parceiro.documento}</td>
                                        <td className="p-4">{parceiro.telefone}</td>
                                        <td className="p-4">{parceiro.email}</td>

                                        <td className="p-4">
                                            <span className={
                                                parceiro.ativo
                                                    ? 'rounded-full bg-green-100 px-3 py-1 text-green-700'
                                                    : 'rounded-full bg-red-100 px-3 py-1 text-red-700'
                                            }>
                                                {parceiro.ativo ? 'Ativo' : 'Inativo'}
                                            </span>
                                        </td>

                                        <td className="p-4">
                                            <button
                                                className={botaoSecundario}
                                                onClick={() => abrirFormulario(parceiro)}
                                                aria-label={`Editar ${parceiro.nome}`}
                                            >
                                                <Pencil size={16} />
                                            </button>
                                        </td>
                                    </tr>
                                ))}

                                {dados.content.length === 0 && (
                                    <tr>
                                        <td colSpan={6} className="p-4 text-center">
                                            Nenhum {entidade} encontrado.
                                        </td>
                                    </tr>
                                )}

                            </tbody>
                        </table>

                    </div>

                    <div className="mt-4 flex items-center justify-between">

                        <button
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
                            className={botaoSecundario}
                            disabled={pagina + 1 >= dados.page.totalPages}
                            onClick={() => setPagina(pagina + 1)}
                        >
                            Próxima
                        </button>

                    </div>
                </>
            )}

            {formularioAberto && (
                <ParceiroForm
                    tipo={tipo}
                    parceiro={editando}
                    aoFechar={() => setFormularioAberto(false)}
                    aoSalvar={atualizarLista}
                />
            )}

        </section>
    )
}