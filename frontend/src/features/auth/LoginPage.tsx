import { useState } from 'react'
import { login, type Credenciais } from '../../api/auth'
import { useNavigate } from 'react-router'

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


        <main className="min-h-screen bg-blue-900 flex items-center justify-center p-4">
            <div className='w-full max-w-md rounded-2xl bg-white text-center p-8 shadow-2xl'>
                <h1 className="font-['Manrope'] font-semibold text-5xl text-black"
                >Entrar</h1>
                <p className="font-['Manrope'] font-semibold mt-3 text-lg text-gray-600">
                    Bem-vindo ao AllStocker
                </p>
                <form onSubmit={(event) => {
                    event.preventDefault()
                    realizarLogin()
                }} className="mt-8 flex flex-col gap-4 text-left">
                    <div className="font-['Manrope'] font-semibold flex flex-col gap-2">
                        <label htmlFor="email">E-mail</label>
                        <input
                            id="email"
                            type="email"
                            placeholder="Digite seu e-mail"
                            required
                            value={email}
                            onChange={(event) => setEmail(event.target.value)}
                            className="rounded-lg border border-gray-300 p-3 outline-none transition focus:border-blue-400 focus:ring-2 focus:ring-blue-200"
                        />
                    </div>

                    <div className="font-['Manrope'] font-semibold flex flex-col gap-2">
                        <label htmlFor="senha">Senha</label>
                        <input
                            id="senha"
                            type={mostrarSenha ? 'text' : 'password'}
                            placeholder="Digite sua senha"
                            required
                            value={senha}
                            onChange={(event) => setSenha(event.target.value)}
                            className="rounded-lg border border-gray-300 p-3 outline-none transition focus:border-blue-400 focus:ring-2 focus:ring-blue-200"
                        />
                    </div>

                    {erro && (
                        <p className="text-sm text-red-600">
                            {erro}
                        </p>
                    )}
                    <button
                        type="submit"
                        disabled={carregando}
                        className="font-['Manrope'] font-semibold rounded-lg bg-blue-600 p-3  text-white transition hover:bg-blue-800"
                    >
                        {carregando ? 'Entrando...' : 'Entrar'}
                    </button>

                    <button
                        type="button"
                        onClick={() => setMostrarSenha(!mostrarSenha)}
                        className="font-['Manrope'] font-semibold self-center rounded-lg bg-yellow-200 px-4 py-2"
                    >
                        {mostrarSenha ? 'Ocultar senha' : 'Mostrar senha'}
                    </button>
                </form>
            </div>
        </main>

    )
}
