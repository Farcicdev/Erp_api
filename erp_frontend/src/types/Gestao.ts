export type ProdutoGestao = {
    produtoId: number; codigoInterno: string; descricao: string; unidade: string; ativo: boolean
    saldo: number; estoqueMinimo: number; precoVenda: number | null; versao: number
}
export type ResumoGestao = {
    produtosAtivos: number; produtosInativos: number; estoquesNegativos: number; estoquesBaixos: number
    produtosSemPreco: number; vendasRecebidas: number; vendasCanceladas: number
}
export type Movimentacao = {
    id: number; produtoId: number; tipo: 'ENTRADA' | 'SAIDA'; origem: string; quantidade: number
    saldoAnterior: number; saldoPosterior: number; motivo: string; usuarioId: number; ocorridoEm: string; criadoEm: string
}
export type VendaRecebida = {
    vendaId: string; ocorridoEm: string; recebidoEm: string; canceladoEm: string | null
    itens: { produtoId: number; quantidade: number }[]
}
export const quantidade = (n: number) => n.toLocaleString('pt-BR', { maximumFractionDigits: 3 })
export const dinheiro = (n: number | null) => n === null ? 'Não definido' : n.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
export const dataHora = (s: string) => new Date(s).toLocaleString('pt-BR')
