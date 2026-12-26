import { useState } from 'react'
import { useNavigate } from 'react-router'
import { logout } from '../../auth/logout'

export default function HomePage() {
    const navegar = useNavigate()
    const [erro, setErro] = useState('')
    const [saindo, setSaindo] = useState(false)

    async function realizarLogout() {
        setSaindo(true)
        setErro('')

        try {
            await logout()
            navegar('/login', { replace: true })
        } catch {
            setErro('Não foi possível encerrar a sessão.')
        } finally {
            setSaindo(false)
        }
    }

    return (
        <main className="p-6">
            <header className="flex justify-between items-center">

                <h1 className="text-2xl font-semibold">
                    AllStocker
                </h1>

                <button
                    type="button"
                    onClick={realizarLogout}
                    disabled={saindo}
                    className="bg-red-600 text-white px-5 py-2 rounded-lg hover:bg-red-800 transition-colors cursor-pointer"
                >
                    {saindo ? 'Saindo...' : 'Sair'}
                </button>

            </header>

            {erro && (
                <p className="text-red-600 mt-4">{erro}</p>
            )}
        </main>
    )
}