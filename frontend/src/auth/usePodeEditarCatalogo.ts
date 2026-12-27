import { useEffect, useState } from 'react'
import { api } from '../api/http'

export function usePodeEditarCatalogo(): boolean {
    const [pode, setPode] = useState(false)

    useEffect(() => {
        api<{ perfil: string }>('/usuarios/me')
            .then((u) => setPode(u.perfil === 'ADMIN' || u.perfil === 'ESTOQUISTA'))
            .catch(() => setPode(false))
    }, [])

    return pode
}
