import { useState } from 'react'
import { Alert, Button, Chip, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material'
import { Link } from 'react-router'
import { useLoja } from '../contexts/useLoja'
import { useConsulta } from '../hooks/useConsulta'
import { ConsultaEstado } from '../components/ConsultaEstado'
import type { PageResponse } from '../types/PageResponse'
import { dinheiro, quantidade } from '../types/Gestao'
import type { ProdutoGestao } from '../types/Gestao'

export function EstoquePage() {
    const { lojaAtual } = useLoja()
    const [busca, setBusca] = useState('')
    const [filtro, setFiltro] = useState('')
    const [saldo, setSaldo] = useState('TODOS')
    const [ativo, setAtivo] = useState('true')
    const [page, setPage] = useState(0)
    const params = new URLSearchParams({ busca: filtro, saldo, page: String(page), size: '20' })
    if (ativo) params.set('ativo', ativo)
    const consulta = useConsulta<PageResponse<ProdutoGestao>>(lojaAtual ? `/api/lojas/${lojaAtual.id}/gestao/produtos?${params}` : null)
    return <Stack spacing={2}>
        <Typography variant="h4" component="h1">Estoque e preços</Typography>
        <Typography color="text.secondary">{lojaAtual?.nomeFantasia} · Saldos, reposição e preços de venda</Typography>
        <Stack component="form" direction={{ xs: 'column', sm: 'row' }} spacing={2} onSubmit={e => { e.preventDefault(); setFiltro(busca.trim()); setPage(0) }}>
            <TextField label="Descrição, código ou código de barras" value={busca} onChange={e => setBusca(e.target.value)} sx={{ flex: 1 }} />
            <Button type="submit" variant="contained">Buscar</Button>
            <TextField select label="Saldo" value={saldo} sx={{ minWidth: 170 }} onChange={e => { setSaldo(e.target.value); setPage(0) }}>
                <MenuItem value="TODOS">Todos</MenuItem><MenuItem value="NEGATIVO">Negativo</MenuItem><MenuItem value="BAIXO">Abaixo do mínimo</MenuItem><MenuItem value="ZERADO">Zerado</MenuItem>
            </TextField>
            <TextField select label="Produtos" value={ativo} sx={{ minWidth: 130 }} onChange={e => { setAtivo(e.target.value); setPage(0) }}>
                <MenuItem value="true">Ativos</MenuItem><MenuItem value="false">Inativos</MenuItem><MenuItem value="">Todos</MenuItem>
            </TextField>
        </Stack>
        <ConsultaEstado {...consulta} />
        {consulta.dados && <Paper variant="outlined">
            {!consulta.dados.content.length && <Alert severity="info">Nenhum produto encontrado com esses filtros.</Alert>}
            <TableContainer><Table aria-label="Estoque da loja"><TableHead><TableRow>
                {['Código', 'Produto', 'Saldo', 'Mínimo', 'Preço de venda', 'Situação', 'Ações'].map(c => <TableCell key={c}>{c}</TableCell>)}
            </TableRow></TableHead><TableBody>{consulta.dados.content.map(p => <TableRow key={p.produtoId}>
                <TableCell>{p.codigoInterno}</TableCell><TableCell>{p.descricao}{!p.ativo && ' (inativo)'}</TableCell>
                <TableCell>{quantidade(p.saldo)} {p.unidade}</TableCell><TableCell>{quantidade(p.estoqueMinimo)}</TableCell><TableCell>{dinheiro(p.precoVenda)}</TableCell>
                <TableCell><Chip size="small" color={p.saldo < 0 ? 'error' : p.saldo < p.estoqueMinimo ? 'warning' : 'default'} label={p.saldo < 0 ? 'Negativo' : p.saldo < p.estoqueMinimo ? 'Repor' : 'Regular'} /></TableCell>
                <TableCell><Button component={Link} to={`/estoque/${p.produtoId}`}>Gerenciar</Button></TableCell>
            </TableRow>)}</TableBody></Table></TableContainer>
            <TablePagination component="div" count={consulta.dados.totalElements} page={page} rowsPerPage={20} rowsPerPageOptions={[20]} onPageChange={(_, p) => setPage(p)} labelRowsPerPage="Por página" />
        </Paper>}
    </Stack>
}
