import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import type { ProxyOptions } from 'vite'
import { defineConfig } from 'vitest/config'

const api: ProxyOptions = {
  target: 'http://localhost:8080',
  bypass: (req) => (req.headers.accept?.includes('text/html') ? '/index.html' : undefined),
}

export default defineConfig({
  plugins: [react(), tailwindcss()],

  server: {
    proxy: {
      '/auth': api,
      '/usuarios': api,
      '/categorias': api,
      '/produtos': api,
      '/clientes': api,
      '/fornecedores': api,
      '/estoque': api,
      '/compras': api,
      '/vendas': api,
      '/caixas' : api,
      '/orcamentos': api,
    },
  },

  test: { environment: 'jsdom' },
})