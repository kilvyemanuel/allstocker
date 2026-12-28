import { Link, useOutletContext } from 'react-router'
import type { Usuario } from '../../auth/useUsuario'
import { menuPorPerfil, perfis } from '../../components/menu'

export default function HomePage() {
    const usuario = useOutletContext<Usuario | null>()

    return (
        <>
            <h1 className="text-3xl font-bold">Olá{usuario && `, ${usuario.nome.split(' ')[0]}`}</h1>
            {usuario && (
                <p className="mt-1 text-slate-500">
                    Você está usando o sistema como <strong>{perfis[usuario.perfil] ?? usuario.perfil}</strong>.
                </p>
            )}

            {menuPorPerfil(usuario?.perfil).map((secao) => (
                <section key={secao.grupo} className="mt-8">
                    <h2 className="mb-3 text-xs font-bold uppercase tracking-widest text-slate-500">{secao.grupo}</h2>
                    <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
                        {secao.itens.map((item) => (
                            <Link key={item.para} to={item.para}
                                  className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm transition hover:-translate-y-0.5 hover:border-blue-300 hover:shadow-md">
                                <div className="flex items-center gap-4">
                                    <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-blue-100 text-blue-800">
                                        <item.icone size={20} />
                                    </span>
                                    <h3 className="text-lg font-bold">{item.texto}</h3>
                                </div>
                                <p className="mt-3 text-slate-500">{item.descricao}</p>
                            </Link>
                        ))}
                    </div>
                </section>
            ))}
        </>
    )
}
