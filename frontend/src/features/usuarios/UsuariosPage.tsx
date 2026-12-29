import { useEffect, useState } from 'react'
import { useOutletContext } from 'react-router'
import { Plus, Pencil, UserX } from 'lucide-react'

import {
    listarUsuarios,
    desativarUsuario,
    type Usuario,
    type PaginaUsuarios
} from '../../api/usuarios'

import {
    botao,
    botaoSecundario,
    cartao
} from '../../components/estilos'

import { perfis } from '../../components/menu'
import Modal from '../../components/Modal'
import UsuarioForm from './UsuarioForm'

export default function UsuariosPage() {

    const administrador = useOutletContext<Usuario>()

    const [dados, setDados] = useState<PaginaUsuarios | null>(null)
    const [pagina, setPagina] = useState(0)
    const [erro, setErro] = useState('')
    const [erroAcao, setErroAcao] = useState('')
    const [carregando, setCarregando] = useState(true)

    const [atualizacao, setAtualizacao] = useState(0)
    const [formularioAberto, setFormularioAberto] = useState(false)
    const [usuarioEditando, setUsuarioEditando] = useState<Usuario | null>(null)
    const [desativando, setDesativando] = useState(false)

    const [usuarioParaDesativar, setUsuarioParaDesativar] =
        useState<Usuario | null>(null)

    useEffect(() => {
        let ativo = true

        async function carregarUsuarios() {
            setCarregando(true)
            setErro('')

            try {
                const resposta = await listarUsuarios(pagina)

                if (ativo) setDados(resposta)

            } catch (error) {
                if (ativo) {
                    setErro(
                        error instanceof Error
                            ? error.message
                            : 'Erro ao carregar usuários'
                    )
                }
            } finally {
                if (ativo) setCarregando(false)
            }
        }

        carregarUsuarios()

        return () => {
            ativo = false
        }
    }, [pagina, atualizacao])

    function abrirFormulario(usuario: Usuario | null) {
        setUsuarioEditando(usuario)
        setFormularioAberto(true)
    }

    function atualizarLista() {
        setFormularioAberto(false)
        setAtualizacao(valor => valor + 1)
    }

    async function desativar(usuario: Usuario) {

        if (
            usuario.id === administrador.id ||
            !usuario.ativo ||
            desativando
        ) return

        setErroAcao('')
        setDesativando(true)

        try {
            await desativarUsuario(usuario.id)

            setUsuarioParaDesativar(null)
            setAtualizacao(valor => valor + 1)

        } catch (error) {
            setErroAcao(
                error instanceof Error
                    ? error.message
                    : 'Erro ao desativar usuário'
            )
        } finally {
            setDesativando(false)
        }
    }

    return (
        <section>

            <div className="mb-6 flex items-center justify-between gap-4">

                <div>
                    <h1 className="text-2xl font-bold">
                        Gerenciamento de usuários
                    </h1>

                    <p className="mt-1 text-slate-500">
                        Gerencie os usuários do AllStocker
                    </p>
                </div>

                <button
                    type="button"
                    className={botao}
                    onClick={() => abrirFormulario(null)}
                    disabled={desativando}
                >
                    <Plus size={18} />
                    Novo usuário
                </button>

            </div>

            {carregando && <p>Carregando usuários...</p>}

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
                                    <th className="p-4">Nome</th>
                                    <th className="p-4">E-mail</th>
                                    <th className="p-4">Perfil</th>
                                    <th className="p-4">Status</th>
                                    <th className="p-4">Ações</th>
                                </tr>
                            </thead>

                            <tbody>

                                {dados.content.map(usuario => (
                                    <tr
                                        key={usuario.id}
                                        className="border-b border-gray-100"
                                    >
                                        <td className="p-4">
                                            {usuario.nome}
                                        </td>

                                        <td className="p-4">
                                            {usuario.email}
                                        </td>

                                        <td className="p-4">
                                            {perfis[usuario.perfil] ?? usuario.perfil}
                                        </td>

                                        <td className="p-4">
                                            <span className={
                                                usuario.ativo
                                                    ? 'rounded-full bg-green-100 px-3 py-1 text-green-700'
                                                    : 'rounded-full bg-red-100 px-3 py-1 text-red-700'
                                            }>
                                                {usuario.ativo ? 'Ativo' : 'Inativo'}
                                            </span>
                                        </td>

                                        <td className="flex gap-2 p-4">

                                            <button
                                                type="button"
                                                className={botaoSecundario}
                                                onClick={() => abrirFormulario(usuario)}
                                                disabled={desativando}
                                                aria-label={`Editar ${usuario.nome}`}
                                            >
                                                <Pencil size={16} />
                                            </button>

                                            <button
                                                type="button"
                                                className={botaoSecundario}
                                                onClick={() => {
                                                    setErroAcao('')
                                                    setUsuarioParaDesativar(usuario)
                                                }}
                                                disabled={
                                                    usuario.id === administrador.id ||
                                                    !usuario.ativo ||
                                                    desativando
                                                }
                                                aria-label={`Desativar ${usuario.nome}`}
                                            >
                                                <UserX size={16} />
                                            </button>

                                        </td>
                                    </tr>
                                ))}

                                {dados.content.length === 0 && (
                                    <tr>
                                        <td colSpan={5} className="p-4 text-center">
                                            Nenhum usuário encontrado.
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
                            disabled={pagina === 0 || desativando}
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
                            disabled={pagina + 1 >= dados.page.totalPages || desativando}
                            onClick={() => setPagina(pagina + 1)}
                        >
                            Próxima
                        </button>

                    </div>
                </>
            )}

            {formularioAberto && (
                <UsuarioForm
                    usuario={usuarioEditando}
                    proprioUsuario={usuarioEditando?.id === administrador.id}
                    aoFechar={() => setFormularioAberto(false)}
                    aoSalvar={atualizarLista}
                />
            )}

            {usuarioParaDesativar && (
                <Modal
                    titulo="Desativar usuário"
                    aoFechar={() => {
                        if (!desativando) setUsuarioParaDesativar(null)
                    }}
                >
                    <p className="text-slate-600">
                        Deseja desativar o usuário {usuarioParaDesativar.nome}?
                    </p>

                    {erroAcao && (
                        <p role="alert" className="mt-3 text-sm text-red-600">
                            {erroAcao}
                        </p>
                    )}

                    <div className="mt-6 flex justify-end gap-3">

                        <button
                            type="button"
                            className={botaoSecundario}
                            disabled={desativando}
                            onClick={() => setUsuarioParaDesativar(null)}
                        >
                            Cancelar
                        </button>

                        <button
                            type="button"
                            disabled={desativando}
                            onClick={() => desativar(usuarioParaDesativar)}
                            className="rounded-lg bg-red-600 px-4 py-2 font-semibold text-white hover:bg-red-700 disabled:opacity-60 cursor-pointer"
                        >
                            {desativando ? 'Desativando...' : 'Desativar'}
                        </button>

                    </div>
                </Modal>
            )}

        </section>
    )
}