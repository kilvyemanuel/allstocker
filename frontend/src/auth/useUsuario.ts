import { useEffect, useState } from 'react'
import { api } from '../api/http'

export type Usuario = { nome: string; email: string; perfil: string }

export function useUsuario(): Usuario | null {
    const [usuario, setUsuario] = useState<Usuario | null>(null)

    useEffect(() => {
        api<Usuario>('/usuarios/me').then(setUsuario).catch(() => setUsuario(null))
    }, [])

    return usuario
}
