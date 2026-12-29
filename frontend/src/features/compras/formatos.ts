export const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })

export const dataBr = (iso: string) => iso.split('-').reverse().join('/')
