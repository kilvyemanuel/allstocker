import { useState, type FormEvent } from 'react'
import { ajustarEstoque } from '../../api/estoque'
import type { Produto } from '../../api/catalogo'
import Modal from '../../components/Modal'
import { campo, botao } from '../../components/estilos'

type Props = {
    produto: Produto
    aoFechar: () => void
    aoSalvar: () => void
}

export default function AjusteForm({
    produto,
    aoFechar,
    aoSalvar
}: Props) {

    const [saldoContado, setSaldoContado] = useState('')
    const [motivo, setMotivo] = useState('')
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)

    async function salvar(event: FormEvent) {
        event.preventDefault()
        setErro('')

        if (!/^\d{1,9}(\.\d{1,3})?$/.test(saldoContado)) {
            setErro('Informe um saldo válido com até 3 casas decimais.')
            return
        }

        if (!motivo.trim()) {
            setErro('Informe o motivo do ajuste.')
            return
        }

        setSalvando(true)

        try {
            await ajustarEstoque({
                produtoId: produto.id,
                saldoContado: Number(saldoContado),
                motivo: motivo.trim()
            })

            aoSalvar()

        } catch (error) {
            setErro(
                error instanceof Error
                    ? error.message
                    : 'Não foi possível ajustar o estoque.'
            )
        } finally {
            setSalvando(false)
        }
    }

    return (
        <Modal
            titulo="Ajustar estoque"
            aoFechar={() => {
                if (!salvando) aoFechar()
            }}
        >
            <form onSubmit={salvar} className="flex flex-col gap-4">

                <div className="rounded-xl bg-blue-50 p-4">

                    <p className="font-bold text-blue-900">
                        {produto.nome}
                    </p>

                    <p className="mt-1 text-slate-600">
                        Saldo atual: {produto.saldo} {produto.unidade}
                    </p>

                </div>

                <label className="font-semibold">
                    Saldo contado

                    <input
                        type="number"
                        className={campo}
                        value={saldoContado}
                        onChange={e => setSaldoContado(e.target.value)}
                        min={0}
                        max={999999999.999}
                        step="0.001"
                        required
                    />
                </label>

                <label className="font-semibold">
                    Motivo do ajuste

                    <textarea
                        className={campo}
                        value={motivo}
                        onChange={e => setMotivo(e.target.value)}
                        placeholder="Informe o motivo do ajuste"
                        maxLength={255}
                        rows={3}
                        required
                    />
                </label>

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
                    {salvando ? 'Ajustando...' : 'Confirmar ajuste'}
                </button>

            </form>
        </Modal>
    )
}