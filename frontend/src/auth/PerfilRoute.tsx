import { useEffect, useState } from 'react'
import { Navigate, Outlet } from 'react-router'
import { api } from '../api/http'
import type { Usuario } from './useUsuario'
import { podeAcessar } from './permissoes'

type Props = {
    permitidos: readonly string[]
}

export default function PerfilRoute({ permitidos }: Props) {

    const [usuario, setUsuario] = useState<Usuario | null>(null)
    const [carregando, setCarregando] = useState(true)
    const [erro, setErro] = useState('')

    useEffect(() => {
        let ativo = true

        api<Usuario>('/usuarios/me')
            .then(resposta => {
                if (ativo) setUsuario(resposta)
            })
            .catch(() => {
                if (ativo) setErro('Não foi possível verificar suas permissões.')
            })
            .finally(() => {
                if (ativo) setCarregando(false)
            })

        return () => {
            ativo = false
        }
    }, [])

    if (carregando) {
        return <p>Verificando permissões...</p>
    }

    if (erro) {
        return <p role="alert" className="text-red-600">{erro}</p>
    }

    if (!usuario || !podeAcessar(usuario.perfil, permitidos)) {
        return <Navigate to="/" replace />
    }

    return <Outlet context={usuario} />
}