import { expect, test } from 'vitest'
import { gerarParcelas, somarMeses, totalEmCentavos } from './parcelas'

test('a sobra dos centavos vai na última parcela', () => {
    expect(gerarParcelas(10000, 3, '2027-01-10')).toEqual([
        { vencimento: '2027-01-10', valor: 33.33 },
        { vencimento: '2027-02-10', valor: 33.33 },
        { vencimento: '2027-03-10', valor: 33.34 },
    ])
})

test('respeita o fim do mês', () => {
    expect(somarMeses('2027-01-31', 1)).toBe('2027-02-28')
    expect(somarMeses('2027-01-31', 2)).toBe('2027-03-31')
})

test('soma os itens antes de arredondar, como o back-end', () => {
    const item = { quantidade: '1', custoUnitario: '0.0025' }

    expect(totalEmCentavos([item, item])).toBe(1)
})

test('não gera parcela de valor zero', () => {
    expect(gerarParcelas(2, 3, '2027-01-10')).toEqual([])
})
