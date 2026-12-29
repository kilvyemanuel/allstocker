import { useEffect, useState } from 'react'
import { Navigate, Outlet } from 'react-router'
import { api } from '../api/http'
import type { Usuario } from '../api/usuarios'

export default function AdminRoute() {

    const [usuario, setUsuario] = useState<Usuario | null>(null)
    const [carregando, setCarregando] = useState(true)
    const [erro, setErro] = useState('')

    useEffect(() => {
        api<Usuario>('/usuarios/me')
            .then(setUsuario)
            .catch(() => setErro('Não foi possível verificar suas permissões.'))
            .finally(() => setCarregando(false))
    }, [])

    if (carregando) {
        return <p>Verificando permissões...</p>
    }

    if (erro) {
        return <p className="text-red-600">{erro}</p>
    }

    if (usuario === null || usuario.perfil !== 'ADMIN') {
        return <Navigate to="/" replace />
    }

    return <Outlet context={usuario} />
}