import { Mail, Lock, Eye, EyeOff } from 'lucide-react'
import { useState } from 'react'
import { login, type Credenciais } from '../../api/auth'
import { useNavigate } from 'react-router'


import logo from '../../assets/logo.png'
import '@fontsource/manrope/400.css'
import '@fontsource/manrope/600.css'
import '@fontsource/manrope/700.css'
import "@fontsource/manrope";

export default function LoginPage() {

    const [email, setEmail] = useState('')
    const [senha, setSenha] = useState('')
    const [erro, setErro] = useState('')
    const [mostrarSenha, setMostrarSenha] = useState(false)
    const [carregando, setCarregando] = useState(false)
    const navegar = useNavigate()

    async function realizarLogin() {
        const credenciais: Credenciais = { email, senha }

        setCarregando(true)
        setErro('')

        try {
            const autenticado = await login(credenciais)

            if (autenticado) {
                navegar('/', { replace: true })
            } else {
                setErro('E-mail ou senha incorretos!')
            }
        } catch {
            setErro('Não foi possível conectar ao servidor!')
        } finally {
            setCarregando(false)
        }
    }

    return (


        <main className="min-h-screen bg-linear-to-br from-slate-950 via-blue-950 to-blue-800 flex items-center justify-center p-4">
            <div className='w-full max-w-md rounded-2xl bg-white text-center p-8 shadow-2xl'>
                <img
                    src={logo}
                    alt="Firm.dev"
                    className="w-28 mx-auto mb-4"
                />
                <h1 className="font-['Manrope'] text-4xl font-bold tracking-tight text-slate-900">
                    Entrar
                </h1>

                <p className="font-['Manrope'] mt-2 text-base text-slate-500">
                    Bem-vindo ao AllStocker
                </p>
                <form onSubmit={(event) => {
                    event.preventDefault()
                    realizarLogin()
                }} className="mt-8 flex flex-col gap-4 text-left">
                    <div className="font-['Manrope'] font-semibold flex flex-col gap-2">
                        <label htmlFor="email">E-mail</label>
                        <div className="relative">

                            <Mail
                                size={20}
                                className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 pointer-events-none"
                            />

                            <input
                                id="email"
                                type="email"
                                placeholder="Digite seu e-mail"
                                required
                                value={email}
                                onChange={(event) => setEmail(event.target.value)}
                                className="w-full rounded-lg border border-gray-300 p-3 pl-11 outline-none transition focus:border-blue-400 focus:ring-2 focus:ring-blue-200"
                            />

                        </div>
                    </div>

                    <div className="font-['Manrope'] font-semibold flex flex-col gap-2">

                        <label htmlFor="senha">Senha</label>

                        <div className="relative">

                            <Lock
                                size={20}
                                className="absolute left-3 top-1/2 -translate-y-1/2 text-gray-400 pointer-events-none"
                            />

                            <input
                                id="senha"
                                type={mostrarSenha ? 'text' : 'password'}
                                placeholder="Digite sua senha"
                                required
                                value={senha}
                                onChange={(event) => setSenha(event.target.value)}
                                className="w-full rounded-lg border border-gray-300 p-3 px-11 outline-none transition focus:border-blue-400 focus:ring-2 focus:ring-blue-200"
                            />

                            <button
                                type="button"
                                onClick={() => setMostrarSenha(!mostrarSenha)}
                                aria-label={mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
                                className="absolute right-3 top-1/2 -translate-y-1/2 text-gray-400 hover:text-blue-600 cursor-pointer transition"
                            >
                                {mostrarSenha ? <EyeOff size={20} /> : <Eye size={20} />}
                            </button>

                        </div>
                    </div>

                    {erro && (
                        <p className="text-sm text-red-600">
                            {erro}
                        </p>
                    )}
                    <button
                        type="submit"
                        disabled={carregando}
                        className="font-['Manrope'] bg-blue-600 text-white font-semibold
                            rounded-xl py-3.5 mt-2 cursor-pointer
                            hover:bg-blue-700 active:scale-[0.98]
                            transition-all duration-200
                            disabled:opacity-60 disabled:cursor-not-allowed"
                    >
                        {carregando ? 'Entrando...' : 'Entrar'}
                    </button>


                </form>
            </div>
        </main>

    )
}
