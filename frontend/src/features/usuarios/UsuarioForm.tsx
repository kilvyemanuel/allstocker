import { useState, type FormEvent } from 'react'
import { cadastrarUsuario, editarUsuario, type Usuario } from '../../api/usuarios'
import Modal from '../../components/Modal'
import { campo, botao } from '../../components/estilos'
import { perfis } from '../../components/menu'

type Props = {
    usuario: Usuario | null
    proprioUsuario: boolean
    aoFechar: () => void
    aoSalvar: () => void
}

export default function UsuarioForm({
    usuario,
    proprioUsuario,
    aoFechar,
    aoSalvar
}: Props) {

    const [nome, setNome] = useState(usuario?.nome ?? '')
    const [email, setEmail] = useState(usuario?.email ?? '')
    const [perfil, setPerfil] = useState(usuario?.perfil ?? 'VENDEDOR')
    const [senha, setSenha] = useState('')
    const [ativo, setAtivo] = useState(usuario?.ativo ?? true)
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    async function salvar(event: FormEvent) {
        event.preventDefault()

        setSalvando(true)
        setErro('')

        try {
            if (usuario) {
                await editarUsuario(usuario.id, {
                    nome: nome.trim(),
                    email: email.trim(),
                    perfil: proprioUsuario ? usuario.perfil : perfil,
                    ativo: proprioUsuario ? usuario.ativo : ativo
                })
            } else {
                await cadastrarUsuario({
                    nome: nome.trim(),
                    email: email.trim(),
                    senha,
                    perfil
                })
            }

            aoSalvar()

        } catch (error) {
            setErro(
                error instanceof Error
                    ? error.message
                    : 'Não foi possível salvar o usuário.'
            )
        } finally {
            setSalvando(false)
        }
    }

    return (
        <Modal
            titulo={usuario ? 'Editar usuário' : 'Novo usuário'}
            aoFechar={() => {
                if (!salvando) aoFechar()
            }}
        >
            <form onSubmit={salvar} className="flex flex-col gap-4">

                <label className="font-semibold">
                    Nome
                    <input
                        className={campo}
                        value={nome}
                        onChange={e => setNome(e.target.value)}
                        required
                        maxLength={120}
                    />
                </label>

                <label className="font-semibold">
                    E-mail
                    <input
                        type="email"
                        className={campo}
                        value={email}
                        onChange={e => setEmail(e.target.value)}
                        required
                        maxLength={160}
                    />
                </label>

                {!usuario && (
                    <label className="font-semibold">
                        Senha
                        <input
                            type="password"
                            className={campo}
                            value={senha}
                            onChange={e => setSenha(e.target.value)}
                            required
                            minLength={8}
                            maxLength={72}
                            autoComplete="new-password"
                        />
                    </label>
                )}

                {!proprioUsuario && (
                    <label className="font-semibold">
                        Perfil
                        <select
                            className={campo}
                            value={perfil}
                            onChange={e => setPerfil(e.target.value)}
                        >
                            {Object.entries(perfis).map(([valor, texto]) => (
                                <option key={valor} value={valor}>
                                    {texto}
                                </option>
                            ))}
                        </select>
                    </label>
                )}

                {usuario && !proprioUsuario && (
                    <label className="flex items-center gap-2 font-semibold">
                        <input
                            type="checkbox"
                            checked={ativo}
                            onChange={e => setAtivo(e.target.checked)}
                        />
                        Usuário ativo
                    </label>
                )}

                {erro && (
                    <p role="alert" className="text-sm text-red-600">
                        {erro}
                    </p>
                )}

                <button
                    type="submit"
                    className={botao}
                    disabled={salvando}
                >
                    {salvando ? 'Salvando...' : 'Salvar usuário'}
                </button>

            </form>
        </Modal>
    )
}