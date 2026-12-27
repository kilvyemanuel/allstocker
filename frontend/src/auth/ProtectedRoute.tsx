import { useEffect, useState } from 'react'
import { Navigate, Outlet } from 'react-router'
import { obterAccessToken, renovarSessao } from '../api/auth'

export default function ProtectedRoute() {

    const [verificando, setVerificando] = useState(true)
    const [erro, setErro] = useState('')

    useEffect(() => {

        async function verificarSessao() {
            try {
                if (obterAccessToken() === null) {
                    await renovarSessao()
                }
            } catch {
                setErro('Não foi possível verificar sua sessão.')
            } finally {
                setVerificando(false)
            }
        }

        verificarSessao()

    }, [])

    const token = obterAccessToken()

    if (verificando) {
        return <p>Carregando...</p>
    }

    if (erro) {
        return (
            <div className="min-h-screen flex flex-col items-center justify-center gap-4">
                <p className="text-red-600">{erro}</p>

                <button
                    onClick={() => window.location.reload()}
                    className="bg-blue-600 text-white rounded-lg p-3"
                >
                    Tentar novamente
                </button>
            </div>
        )
    }

    if (token === null) {
        return <Navigate to="/login" replace />
    }

    return <Outlet />
}