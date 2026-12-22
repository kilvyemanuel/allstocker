import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import App from './App'

test('mostra a tela de login na rota /login', () => {
    render(
        <MemoryRouter initialEntries={['/login']}>
            <App />
        </MemoryRouter>,
    )
    expect(screen.getByRole('heading', { name: 'Entrar' })).toBeDefined()
})