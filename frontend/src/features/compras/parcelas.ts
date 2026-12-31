/** Total da compra em centavos, com o mesmo arredondamento do back-end. */
export function totalEmCentavos(itens: { quantidade: string; custoUnitario: string }[]): number {
    // Quantidade tem 3 casas e custo tem 4: em inteiros a conta fica exata
    const soma = itens.reduce((s, i) =>
        s + Math.round(Number(i.quantidade) * 1000) * Math.round(Number(i.custoUnitario) * 10000), 0)

    return Math.round(soma / 100000)
}

/** Mesmo dia nos meses seguintes; se o mês for mais curto, usa o último dia. */
export function somarMeses(data: string, meses: number): string {
    const [ano, mes, dia] = data.split('-').map(Number)
    const ultimoDia = new Date(Date.UTC(ano, mes - 1 + meses + 1, 0)).getUTCDate()

    return new Date(Date.UTC(ano, mes - 1 + meses, Math.min(dia, ultimoDia))).toISOString().slice(0, 10)
}

/** Parcelas mensais; a sobra dos centavos vai na última. */
export function gerarParcelas(centavos: number, quantidade: number, primeiroVencimento: string) {
    const base = Math.floor(centavos / quantidade)
    if (base <= 0 || !primeiroVencimento) return []

    return Array.from({ length: quantidade }, (_, i) => ({
        vencimento: somarMeses(primeiroVencimento, i),
        valor: (i === quantidade - 1 ? centavos - base * (quantidade - 1) : base) / 100,
    }))
}
