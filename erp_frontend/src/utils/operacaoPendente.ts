export type OperacaoEstoque = { operacaoId: string; tipo: 'ENTRADA' | 'SAIDA'; quantidade: number; motivo: string; ocorridoEm: string }

export function lerOperacao(chave: string): OperacaoEstoque | null {
    const salvo = localStorage.getItem(chave)
    if (!salvo) return null
    const o: unknown = JSON.parse(salvo)
    if (!o || typeof o !== 'object' || !('operacaoId' in o) || typeof o.operacaoId !== 'string'
        || !('tipo' in o) || !['ENTRADA', 'SAIDA'].includes(String(o.tipo))
        || !('quantidade' in o) || typeof o.quantidade !== 'number' || !Number.isFinite(o.quantidade) || o.quantidade <= 0
        || !('motivo' in o) || typeof o.motivo !== 'string'
        || !('ocorridoEm' in o) || typeof o.ocorridoEm !== 'string' || !Number.isFinite(Date.parse(o.ocorridoEm))) {
        throw new Error('O registro local pendente não pôde ser lido. Confira o histórico antes de limpar os dados deste site.')
    }
    return o as OperacaoEstoque
}

export function guardarOperacao(chave: string, operacao: OperacaoEstoque) {
    localStorage.setItem(chave, JSON.stringify(operacao))
}

export function concluirOperacao(chave: string, operacaoId: string) {
    // Outra aba pode ter iniciado uma operação diferente enquanto esta aguardava a resposta.
    if (lerOperacao(chave)?.operacaoId === operacaoId) localStorage.removeItem(chave)
}
