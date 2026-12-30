import { useState, type FormEvent } from 'react'
import { registrarMovimento, type Caixa } from '../../api/caixa'
import { botao, campo } from '../../components/estilos'

const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

type Props = { caixa: Caixa; aoSalvar: () => void }

export default function MovimentoCaixaForm({ caixa, aoSalvar }: Props) {
    const [tipo, setTipo] = useState<'SUPRIMENTO' | 'SANGRIA'>('SUPRIMENTO')
    const [valor, setValor] = useState('')
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    async function salvar(evento: FormEvent) {
        evento.preventDefault()
        setSalvando(true)
        setErro('')
        try {
            await registrarMovimento(caixa.id, { tipo, valor: Number(valor) })
            aoSalvar()
        } catch (e) {
            setErro((e as Error).message)
        } finally {
            setSalvando(false)
        }
    }

    return (
        <form onSubmit={salvar} className="grid gap-4 font-semibold">
            <p className="text-sm font-normal text-slate-600">
                Disponível em caixa: <strong>{moeda.format(caixa.esperado)}</strong>
            </p>
            <label>Tipo de movimento
                <select
                    className={campo}
                    value={tipo}
                    onChange={(e) => setTipo(e.target.value === 'SANGRIA' ? 'SANGRIA' : 'SUPRIMENTO')}
                >
                    <option value="SUPRIMENTO">Suprimento (entrada)</option>
                    <option value="SANGRIA">Sangria (retirada)</option>
                </select>
            </label>
            <label>Valor (R$)
                <input
                    className={campo}
                    type="number"
                    min="0.01"
                    max="9999999999.99"
                    step="0.01"
                    value={valor}
                    onChange={(e) => setValor(e.target.value)}
                    required
                    autoFocus
                />
            </label>
            {erro && <p role="alert" className="text-sm text-red-600">{erro}</p>}
            <button type="submit" className={botao} disabled={salvando}>
                {salvando ? 'Salvando...' : 'Registrar movimento'}
            </button>
        </form>
    )
}