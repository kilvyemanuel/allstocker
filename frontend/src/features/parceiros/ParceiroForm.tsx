import { useState, type FormEvent } from 'react'
import { salvarParceiro, type Parceiro, type ParceiroDados, type TipoParceiro } from '../../api/parceiros'
import Modal from '../../components/Modal'
import { campo, botao } from '../../components/estilos'

type Props = {
    tipo: TipoParceiro
    parceiro: Parceiro | null
    aoFechar: () => void
    aoSalvar: () => void
}

export default function ParceiroForm({
    tipo,
    parceiro,
    aoFechar,
    aoSalvar
}: Props) {

    const [dados, setDados] = useState<ParceiroDados>({
        nome: parceiro?.nome ?? '',
        documento: parceiro?.documento ?? '',
        telefone: parceiro?.telefone ?? '',
        email: parceiro?.email ?? '',
        ativo: parceiro?.ativo ?? true
    })

    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    const entidade = tipo === 'clientes' ? 'cliente' : 'fornecedor'

    async function salvar(event: FormEvent) {
        event.preventDefault()
        setErro('')

        const documento = dados.documento.replace(/\D/g, '')

        if (documento.length !== 11 && documento.length !== 14) {
            setErro('Informe um CPF ou CNPJ válido em quantidade de dígitos.')
            return
        }

        setSalvando(true)

        try {
            await salvarParceiro(tipo, {
                ...dados,
                nome: dados.nome.trim(),
                documento,
                email: dados.email.trim(),
                telefone: dados.telefone.trim()
            }, parceiro?.id)

            aoSalvar()

        } catch (error) {
            setErro(
                error instanceof Error
                    ? error.message
                    : 'Não foi possível salvar o cadastro.'
            )
        } finally {
            setSalvando(false)
        }
    }

    return (
        <Modal
            titulo={parceiro ? `Editar ${entidade}` : `Novo ${entidade}`}
            aoFechar={() => {
                if (!salvando) aoFechar()
            }}
        >
            <form onSubmit={salvar} className="flex flex-col gap-4">

                <label className="font-semibold">
                    Nome
                    <input
                        className={campo}
                        value={dados.nome}
                        onChange={e => setDados({ ...dados, nome: e.target.value })}
                        required
                        maxLength={150}
                    />
                </label>

                <label className="font-semibold">
                    CPF ou CNPJ
                    <input
                        className={campo}
                        value={dados.documento}
                        onChange={e => setDados({ ...dados, documento: e.target.value })}
                        required
                        maxLength={18}
                    />
                </label>

                <label className="font-semibold">
                    Telefone
                    <input
                        type="tel"
                        className={campo}
                        value={dados.telefone}
                        onChange={e => setDados({ ...dados, telefone: e.target.value })}
                        required
                        maxLength={20}
                    />
                </label>

                <label className="font-semibold">
                    E-mail
                    <input
                        type="email"
                        className={campo}
                        value={dados.email}
                        onChange={e => setDados({ ...dados, email: e.target.value })}
                        required
                        maxLength={150}
                    />
                </label>

                <label className="flex items-center gap-2">
                    <input
                        type="checkbox"
                        checked={dados.ativo}
                        onChange={e => setDados({ ...dados, ativo: e.target.checked })}
                    />
                    Ativo
                </label>

                {erro && (
                    <p role="alert" className="text-red-600 text-sm">
                        {erro}
                    </p>
                )}

                <button
                    type="submit"
                    className={botao}
                    disabled={salvando}
                >
                    {salvando ? 'Salvando...' : `Salvar ${entidade}`}
                </button>

            </form>
        </Modal>
    )
}