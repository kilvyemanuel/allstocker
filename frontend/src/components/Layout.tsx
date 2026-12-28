import { LayoutDashboard, LogOut, Menu } from 'lucide-react'
import { useState } from 'react'
import { NavLink, Outlet, useNavigate } from 'react-router'
import { logout } from '../auth/logout'
import { useUsuario } from '../auth/useUsuario'
import logo from '../assets/logo.png'
import { menuPorPerfil, perfis } from './menu'

import '@fontsource/manrope/400.css'
import '@fontsource/manrope/600.css'
import '@fontsource/manrope/700.css'

const estiloLink = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-3 rounded-xl px-3 py-2.5 font-semibold transition ${
        isActive ? 'bg-blue-100 text-blue-900' : 'text-slate-700 hover:bg-blue-50'
    }`

export default function Layout() {
    const navegar = useNavigate()
    const usuario = useUsuario()
    const [aberto, setAberto] = useState(false)
    const [erro, setErro] = useState('')
    const [saindo, setSaindo] = useState(false)

    const perfil = usuario ? (perfis[usuario.perfil] ?? usuario.perfil) : ''
    const iniciais = usuario?.nome.split(' ').filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('')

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
        <div className="min-h-screen bg-slate-50 font-['Manrope'] text-slate-900 md:flex">
            {aberto && <div className="fixed inset-0 z-10 bg-slate-950/40 md:hidden" onClick={() => setAberto(false)} />}

            <aside className={`fixed inset-y-0 left-0 z-10 w-64 flex-col border-r border-slate-200 bg-slate-100 p-4 md:sticky md:top-0 md:flex md:h-screen ${aberto ? 'flex' : 'hidden'}`}>
                <div className="mb-6 flex items-center gap-3">
                    <img src={logo} alt="" className="h-12 w-12 rounded-xl bg-blue-950 object-contain p-1" />
                    <div>
                        <strong className="block text-lg leading-tight">AllStocker</strong>
                        <span className="text-sm text-slate-500">Controle de estoque</span>
                    </div>
                </div>

                <nav className="flex-1 overflow-y-auto" onClick={() => setAberto(false)}>
                    <NavLink to="/" end className={estiloLink}>
                        <LayoutDashboard size={20} /> Início
                    </NavLink>
                    {menuPorPerfil(usuario?.perfil).map((secao) => (
                        <div key={secao.grupo} className="mt-6">
                            <p className="mb-2 px-3 text-xs font-bold uppercase tracking-widest text-slate-500">{secao.grupo}</p>
                            {secao.itens.map((item) => (
                                <NavLink key={item.para} to={item.para} className={estiloLink}>
                                    <item.icone size={20} /> {item.texto}
                                </NavLink>
                            ))}
                        </div>
                    ))}
                </nav>

                {usuario && (
                    <div className="flex items-center gap-3 rounded-xl border border-slate-200 bg-white p-3">
                        <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-blue-100 font-bold text-blue-900">{iniciais}</span>
                        <div className="min-w-0">
                            <strong className="block truncate">{usuario.nome}</strong>
                            <span className="text-sm text-slate-500">{perfil}</span>
                        </div>
                    </div>
                )}
            </aside>

            <div className="min-w-0 flex-1">
                <header className="flex h-20 items-center justify-between gap-4 border-b border-slate-200 bg-white px-6">
                    <button type="button" className="cursor-pointer md:hidden" aria-label="Abrir menu" onClick={() => setAberto(true)}>
                        <Menu />
                    </button>
                    <div className="ml-auto flex items-center gap-5">
                        {usuario && <span className="hidden text-slate-500 sm:block">{usuario.nome} · {perfil}</span>}
                        <button type="button" onClick={realizarLogout} disabled={saindo}
                                className="inline-flex cursor-pointer items-center gap-2 rounded-lg px-3 py-2 font-semibold hover:bg-blue-50 hover:text-blue-700 disabled:opacity-60">
                            <LogOut size={18} /> {saindo ? 'Saindo...' : 'Sair'}
                        </button>
                    </div>
                </header>

                <main className="mx-auto max-w-5xl p-6 md:py-10">
                    {erro && <p role="alert" className="mb-4 text-red-600">{erro}</p>}
                    <Outlet context={usuario} />
                </main>
            </div>
        </div>
    )
}
