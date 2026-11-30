import { useState } from 'react'
import { Alert, Button, Chip, Dialog, DialogContent, DialogTitle, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material'
import { Link } from 'react-router'
import { useLoja } from '../contexts/useLoja'
import { useConsulta } from '../hooks/useConsulta'
import { ConsultaEstado } from '../components/ConsultaEstado'
import type { PageResponse } from '../types/PageResponse'
import { dataHora, quantidade } from '../types/Gestao'
import type { VendaRecebida } from '../types/Gestao'

export function VendasPage() {
    const { lojaAtual } = useLoja()
    const [page, setPage] = useState(0)
    const [situacao, setSituacao] = useState('')
    const [selecionada, setSelecionada] = useState<VendaRecebida | null>(null)
    const [busca, setBusca] = useState('')
    const [id, setId] = useState('')
    const params = new URLSearchParams({ page: String(page), size: '20' })
    if (situacao) params.set('cancelada', situacao)
    const base = `/api/lojas/${lojaAtual?.id}/estoques/vendas`
    const consulta = useConsulta<PageResponse<VendaRecebida>>(lojaAtual ? `${base}?${params}` : null)
    const detalhe = useConsulta<VendaRecebida>(lojaAtual && id ? `${base}/${encodeURIComponent(id)}` : null)
    const venda = selecionada ?? detalhe.dados
    return <Stack spacing={2}>
        <Typography variant="h4" component="h1">Vendas recebidas</Typography>
        <Typography color="text.secondary">Acompanhe as vendas enviadas à loja {lojaAtual?.nomeFantasia} e seus efeitos no estoque.</Typography>
        <Alert severity="info">Estes registros contêm produtos e quantidades. Valores, pagamentos e fechamento de caixa ainda não fazem parte da integração.</Alert>
        <Stack direction={{ xs: 'column', sm: 'row' }} spacing={2} component="form" onSubmit={e => { e.preventDefault(); setSelecionada(null); setId(busca.trim()); detalhe.recarregar() }}>
            <TextField label="Identificação da venda" value={busca} onChange={e => setBusca(e.target.value)} sx={{ flex: 1 }} required slotProps={{ htmlInput: { pattern: '[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}' } }} />
            <Button type="submit">Consultar venda</Button>
            <TextField label="Situação" select value={situacao} sx={{ minWidth: 160 }} onChange={e => { setSituacao(e.target.value); setPage(0) }}>
                <MenuItem value="">Todas</MenuItem><MenuItem value="false">Confirmadas</MenuItem><MenuItem value="true">Canceladas</MenuItem>
            </TextField>
        </Stack>
        <ConsultaEstado {...consulta} /><ConsultaEstado {...detalhe} />
        {consulta.dados && <Paper variant="outlined">
            {!consulta.dados.content.length && <Alert severity="info">Nenhuma venda recebida com esse filtro.</Alert>}
            <TableContainer><Table aria-label="Vendas recebidas"><TableHead><TableRow>{['Identificação', 'Ocorrência', 'Recebimento', 'Situação', 'Ações'].map(c => <TableCell key={c}>{c}</TableCell>)}</TableRow></TableHead><TableBody>
                {consulta.dados.content.map(v => <TableRow key={v.vendaId}><TableCell sx={{ overflowWrap: 'anywhere' }}>{v.vendaId}</TableCell><TableCell>{dataHora(v.ocorridoEm)}</TableCell><TableCell>{dataHora(v.recebidoEm)}</TableCell><TableCell><Chip size="small" label={v.canceladoEm ? 'Cancelada' : 'Confirmada'} color={v.canceladoEm ? 'default' : 'success'} /></TableCell><TableCell><Button onClick={() => { setId(''); setSelecionada(v) }}>Detalhes</Button></TableCell></TableRow>)}
            </TableBody></Table></TableContainer>
            <TablePagination component="div" page={page} count={consulta.dados.totalElements} rowsPerPage={20} rowsPerPageOptions={[20]} onPageChange={(_, p) => setPage(p)} />
        </Paper>}
        <Dialog open={!!venda} onClose={() => { setSelecionada(null); setId('') }} fullWidth maxWidth="sm">
            <DialogTitle>Detalhes da venda</DialogTitle><DialogContent><Stack spacing={2}>
                <Typography sx={{ overflowWrap: 'anywhere' }}>{venda?.vendaId}</Typography>
                {venda?.canceladoEm && <Alert severity="info">Cancelada em {dataHora(venda.canceladoEm)}. Quantidades devolvidas ao estoque.</Alert>}
                {venda?.itens.map(i => <Stack key={i.produtoId} direction="row" sx={{ justifyContent: 'space-between' }}><Button component={Link} to={`/estoque/${i.produtoId}`}>Produto #{i.produtoId}</Button><Typography>{quantidade(i.quantidade)}</Typography></Stack>)}
                <Button onClick={() => { setSelecionada(null); setId('') }}>Fechar</Button>
            </Stack></DialogContent>
        </Dialog>
    </Stack>
}
