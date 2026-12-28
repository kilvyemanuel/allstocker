import { describe, expect, it } from 'vitest'
import {
    podeAcessar,
    perfisClientes,
    perfisFornecedores
} from './permissoes'

describe('Permissões de acesso', () => {

    it('permite que o administrador acesse ambas as telas', () => {
        expect(podeAcessar('ADMIN', perfisClientes)).toBe(true)
        expect(podeAcessar('ADMIN', perfisFornecedores)).toBe(true)
    })

    it('permite clientes e restringe fornecedores ao vendedor e ao caixa', () => {
        for (const perfil of ['VENDEDOR', 'CAIXA']) {
            expect(podeAcessar(perfil, perfisClientes)).toBe(true)
            expect(podeAcessar(perfil, perfisFornecedores)).toBe(false)
        }
    })

    it('permite fornecedores e restringe clientes ao estoquista e financeiro', () => {
        for (const perfil of ['ESTOQUISTA', 'FINANCEIRO']) {
            expect(podeAcessar(perfil, perfisClientes)).toBe(false)
            expect(podeAcessar(perfil, perfisFornecedores)).toBe(true)
        }
    })

    it('nega acesso quando o perfil ainda não foi identificado', () => {
        expect(podeAcessar(undefined, perfisClientes)).toBe(false)
        expect(podeAcessar(undefined, perfisFornecedores)).toBe(false)
    })

})