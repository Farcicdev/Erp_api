import { Button, Paper, Stack, Typography } from '@mui/material'
import { Link } from 'react-router'
import { useConsulta } from '../hooks/useConsulta'
import { ConsultaEstado } from './ConsultaEstado'
import type { ResumoGestao } from '../types/Gestao'

export function IndicadoresLoja({ lojaId }: { lojaId: number }) {
    const consulta = useConsulta<ResumoGestao>(`/api/lojas/${lojaId}/gestao/resumo`)
    const d = consulta.dados
    const indicadores = d ? [
        ['Produtos ativos', d.produtosAtivos], ['Produtos inativos', d.produtosInativos],
        ['Saldos negativos', d.estoquesNegativos], ['Ativos abaixo do mínimo', d.estoquesBaixos],
        ['Ativos sem preço', d.produtosSemPreco], ['Vendas recebidas', d.vendasRecebidas], ['Vendas canceladas', d.vendasCanceladas],
    ] as const : []
    return <Stack spacing={2} sx={{ mt: 3 }}>
        <ConsultaEstado {...consulta} />
        <Stack direction="row" sx={{ flexWrap: 'wrap', gap: 2 }}>{indicadores.map(([titulo, valor]) => <Paper variant="outlined" key={titulo} sx={{ p: 2, minWidth: 160, flex: 1 }}><Typography color="text.secondary">{titulo}</Typography><Typography variant="h4">{valor.toLocaleString('pt-BR')}</Typography></Paper>)}</Stack>
        <Typography variant="caption" color="text.secondary">Totais da loja desde o início dos registros. Vendas recebidas incluem as canceladas.</Typography>
        <Stack direction="row" spacing={1}><Button component={Link} to="/estoque">Gerenciar estoque e preços</Button><Button component={Link} to="/vendas">Consultar vendas</Button><Button onClick={consulta.recarregar}>Atualizar</Button></Stack>
    </Stack>
}
