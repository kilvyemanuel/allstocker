import { useEffect, useState } from 'react'
import { api } from '../api/http'

export function usePodeOperarCaixa(): boolean {
    const [pode, setPode] = useState(false)

    useEffect(() => {
        api<{ perfil: string }>('/usuarios/me')
            .then((u) => setPode(u.perfil === 'ADMIN' || u.perfil === 'CAIXA'))
            .catch(() => setPode(false))
    }, [])

    return pode
}