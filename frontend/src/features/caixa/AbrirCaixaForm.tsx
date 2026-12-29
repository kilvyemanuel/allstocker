import { useState, type FormEvent } from 'react'
import { abrirCaixa } from '../../api/caixa'
import { botao, campo } from '../../components/estilos'

type Props = { aoSalvar: () => void }

export default function AbrirCaixaForm({ aoSalvar }: Props) {
    const [saldoInicial, setSaldoInicial] = useState('')
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setSalvando(true)
        setErro('')
        try {
            await abrirCaixa({ saldoInicial: Number(saldoInicial) })
            aoSalvar()
        } catch (e) {
            setErro((e as Error).message)
        } finally {
            setSalvando(false)
        }
    }

    return (
        <form onSubmit={salvar} className="grid gap-4 font-semibold">
            <label>Saldo inicial (R$)
                <input
                    className={campo}
                    type="number"
                    min="0"
                    max="9999999999.99"
                    step="0.01"
                    value={saldoInicial}
                    onChange={(e) => setSaldoInicial(e.target.value)}
                    required
                    autoFocus
                />
            </label>
            {erro && <p role="alert" className="text-sm text-red-600">{erro}</p>}
            <button type="submit" className={botao} disabled={salvando}>
                {salvando ? 'Abrindo...' : 'Abrir caixa'}
            </button>
        </form>
    )
}