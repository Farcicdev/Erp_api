import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Alert, Button, Chip, Dialog, DialogActions, DialogContent, DialogTitle, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material'
import { Link, useParams } from 'react-router'
import keycloak from '../auth/keycloak'
import { apiClient } from '../api/apiClient'
import { ConsultaEstado } from '../components/ConsultaEstado'
import { useConsulta } from '../hooks/useConsulta'
import type { PageResponse } from '../types/PageResponse'

type Registro = { id: number; ativo: boolean; [campo: string]: unknown }
type Campo = { nome: string; titulo: string; obrigatorio?: boolean; max?: number; tipo?: string; pattern?: string; opcoes?: string[] }
type Config = { titulo: string; lista: string; criar: string; editar?: (id: number) => string; status: (id: number) => string; campos: Campo[]; links?: (r: Registro) => { titulo: string; url: string }[]; ajuda?: string }
const camposRevenda: Campo[] = [
    { nome: 'nome', titulo: 'Nome', obrigatorio: true, max: 100 },
    { nome: 'emailContato', titulo: 'E-mail de contato', tipo: 'email', obrigatorio: true, max: 150 },
    { nome: 'cnpj', titulo: 'CNPJ (14 números)', obrigatorio: true, pattern: '[0-9]{14}', max: 14 },
]
const camposCliente: Campo[] = [
    { nome: 'nome', titulo: 'Nome', obrigatorio: true, max: 255 },
    { nome: 'emailContato', titulo: 'E-mail de contato', tipo: 'email', max: 255 },
    { nome: 'telefone', titulo: 'Telefone', max: 30 },
]
const camposLoja: Campo[] = [
    { nome: 'nome', titulo: 'Nome', obrigatorio: true, max: 255 },
    { nome: 'nomeFantasia', titulo: 'Nome fantasia', obrigatorio: true, max: 255 },
    { nome: 'razaoSocial', titulo: 'Razão social', obrigatorio: true, max: 255 },
    { nome: 'cnpj', titulo: 'CNPJ (14 números)', obrigatorio: true, pattern: '[0-9]{14}', max: 14 },
    { nome: 'inscricaoEstadual', titulo: 'Inscrição estadual', obrigatorio: true, max: 15 },
    { nome: 'regimeTributario', titulo: 'Regime tributário', obrigatorio: true, opcoes: ['SIMPLES_NACIONAL', 'LUCRO_PRESUMIDO', 'LUCRO_REAL'] },
]
const camposUsuario: Campo[] = [{ nome: 'keycloakSub', titulo: 'Identificador do usuário no Keycloak', obrigatorio: true, max: 255 }]

function Formulario({ config, registro, fechar, concluido }: { config: Config; registro: Registro | null; fechar: () => void; concluido: () => void }) {
    const [valores, setValores] = useState<Record<string, string>>(() => Object.fromEntries(config.campos.map(c => [c.nome, String(registro?.[c.nome] ?? '')])))
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)
    const ocupado = useRef(false)
    async function salvar(e: FormEvent) {
        e.preventDefault()
        if (ocupado.current) return
        if (config.campos.some(c => c.obrigatorio && !valores[c.nome].trim())) { setErro('Preencha os campos obrigatórios.'); return }
        ocupado.current = true; setSalvando(true); setErro('')
        try {
            await apiClient(registro && config.editar ? config.editar(registro.id) : config.criar, {
                method: registro ? 'PUT' : 'POST', body: JSON.stringify(Object.fromEntries(Object.entries(valores).map(([k, v]) => [k, v.trim()]))),
            })
            concluido()
        } catch (e) { setErro(e instanceof Error ? e.message : 'Não foi possível salvar.') }
        finally { ocupado.current = false; setSalvando(false) }
    }
    return <Dialog open onClose={() => { if (!salvando) fechar() }} fullWidth maxWidth="sm"><form onSubmit={salvar}>
        <DialogTitle>{registro ? 'Editar registro' : 'Novo registro'} — {config.titulo}</DialogTitle>
        <DialogContent><Stack spacing={2} sx={{ pt: 1 }}>
            {erro && <Alert severity="error">{erro}</Alert>}
            {config.campos.map(c => <TextField key={c.nome} label={c.titulo} value={valores[c.nome]} required={c.obrigatorio} disabled={salvando} type={c.tipo ?? 'text'} select={!!c.opcoes}
                onChange={e => setValores(v => ({ ...v, [c.nome]: e.target.value }))} slotProps={{ htmlInput: { maxLength: c.max, pattern: c.pattern } }}>
                {c.opcoes?.map(o => <MenuItem key={o} value={o}>{o.replaceAll('_', ' ')}</MenuItem>)}
            </TextField>)}
        </Stack></DialogContent><DialogActions><Button disabled={salvando} onClick={fechar}>Cancelar</Button><Button type="submit" variant="contained" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar'}</Button></DialogActions>
    </form></Dialog>
}

function Colecao({ config }: { config: Config }) {
    const [page, setPage] = useState(0)
    const consulta = useConsulta<PageResponse<Registro>>(`${config.lista}?page=${page}&size=20`)
    const [formulario, setFormulario] = useState<{ registro: Registro | null } | null>(null)
    const [confirmacao, setConfirmacao] = useState<Registro | null>(null)
    const [salvando, setSalvando] = useState(false)
    const ocupado = useRef(false)
    const [erro, setErro] = useState('')
    const [sucesso, setSucesso] = useState('')
    async function mudarStatus() {
        if (!confirmacao || ocupado.current) return
        ocupado.current = true; setSalvando(true); setErro(''); setSucesso('')
        try {
            await apiClient(config.status(confirmacao.id), { method: 'PATCH', body: JSON.stringify({ ativo: !confirmacao.ativo }) })
            setConfirmacao(null); setSucesso('Situação atualizada.'); consulta.recarregar()
        } catch (e) { setErro(e instanceof Error ? e.message : 'Não foi possível alterar a situação.') }
        finally { ocupado.current = false; setSalvando(false) }
    }
    return <Stack spacing={2}>
        <Typography variant="h4" component="h1">{config.titulo}</Typography>
        {config.ajuda && <Alert severity="info">{config.ajuda}</Alert>}
        <Stack direction="row" spacing={1}><Button variant="contained" onClick={() => { setSucesso(''); setFormulario({ registro: null }) }}>Novo registro</Button><Button onClick={consulta.recarregar}>Atualizar</Button><Button component={Link} to="/administracao">Administração</Button></Stack>
        {sucesso && <Alert severity="success" onClose={() => setSucesso('')}>{sucesso}</Alert>}
        <ConsultaEstado {...consulta} />
        {consulta.dados && <Paper variant="outlined">
            {!consulta.dados.content.length && <Alert severity="info">Nenhum registro cadastrado.</Alert>}
            <TableContainer><Table aria-label={config.titulo}><TableHead><TableRow><TableCell>ID</TableCell>{config.campos.map(c => <TableCell key={c.nome}>{c.titulo}</TableCell>)}<TableCell>Situação</TableCell><TableCell>Ações</TableCell></TableRow></TableHead><TableBody>
                {consulta.dados.content.map(r => <TableRow key={r.id}><TableCell>{r.id}</TableCell>{config.campos.map(c => <TableCell key={c.nome} sx={{ overflowWrap: 'anywhere' }}>{String(r[c.nome] ?? '—')}</TableCell>)}<TableCell><Chip size="small" label={r.ativo ? 'Ativo' : 'Inativo'} color={r.ativo ? 'success' : 'default'} /></TableCell><TableCell>
                    {config.editar && <Button onClick={() => setFormulario({ registro: r })}>Editar</Button>}
                    <Button onClick={() => { setErro(''); setConfirmacao(r) }}>{r.ativo ? 'Inativar' : 'Reativar'}</Button>
                    {config.links?.(r).map(l => <Button key={l.url} component={Link} to={l.url}>{l.titulo}</Button>)}
                </TableCell></TableRow>)}
            </TableBody></Table></TableContainer><TablePagination component="div" count={consulta.dados.totalElements} rowsPerPage={20} rowsPerPageOptions={[20]} page={page} onPageChange={(_, p) => setPage(p)} />
        </Paper>}
        {formulario && <Formulario config={config} registro={formulario.registro} fechar={() => setFormulario(null)} concluido={() => { setFormulario(null); setSucesso('Registro salvo.'); consulta.recarregar() }} />}
        <Dialog open={!!confirmacao} onClose={() => { if (!salvando) setConfirmacao(null) }}><DialogTitle>{confirmacao?.ativo ? 'Inativar' : 'Reativar'} registro #{confirmacao?.id}?</DialogTitle><DialogContent><Stack spacing={2}>
            <Typography>A alteração afeta o acesso a este registro e aos recursos vinculados a ele.</Typography>{erro && <Alert severity="error">{erro}</Alert>}
        </Stack></DialogContent><DialogActions><Button disabled={salvando} onClick={() => setConfirmacao(null)}>Voltar</Button><Button disabled={salvando} onClick={() => void mudarStatus()} variant="contained">Confirmar</Button></DialogActions></Dialog>
    </Stack>
}

export function AdministracaoPage() {
    const owner = keycloak.hasResourceRole('OWNER', 'erp-api')
    const admin = keycloak.hasResourceRole('ADMIN_REVENDA', 'erp-api')
    const consulta = useConsulta<{ revendaId: number; nome: string }[]>(admin ? '/api/me/revendas' : null)
    return <Stack spacing={2}>
        <Typography variant="h4" component="h1">Administração</Typography>
        <Typography color="text.secondary">Organizações e acessos sob sua responsabilidade.</Typography>
        {owner && <Paper variant="outlined" sx={{ p: 3 }}><Typography variant="h6" component="h2">Gestão de revendas</Typography><Typography>Cadastre revendas e vincule seus administradores.</Typography><Button component={Link} to="/administracao/revendas">Abrir revendas</Button></Paper>}
        <ConsultaEstado {...consulta} />
        {admin && consulta.dados?.length === 0 && <Alert severity="info">Seu usuário não possui vínculo ativo com uma revenda.</Alert>}
        {consulta.dados?.map(r => <Paper variant="outlined" sx={{ p: 3 }} key={r.revendaId}><Typography variant="h6" component="h2">{r.nome}</Typography><Button component={Link} to={`/administracao/revendas/${r.revendaId}/clientes`}>Clientes e lojas</Button></Paper>)}
    </Stack>
}

export function AdministracaoColecao({ tipo }: { tipo: 'revendas' | 'clientes' | 'lojas' | 'usuariosRevenda' | 'usuariosCliente' }) {
    const { revendaId, clienteId } = useParams()
    if (tipo !== 'revendas' && (!Number.isSafeInteger(Number(revendaId)) || Number(revendaId) < 1)) return <Alert severity="error">Revenda inválida.</Alert>
    if (['lojas', 'usuariosCliente'].includes(tipo) && (!Number.isSafeInteger(Number(clienteId)) || Number(clienteId) < 1)) return <Alert severity="error">Cliente inválido.</Alert>
    const r = `/revendas/${revendaId}`
    const c = `${r}/clientes/${clienteId}`
    const configs: Record<typeof tipo, Config> = {
        revendas: { titulo: 'Revendas', lista: '/api/revendas', criar: '/api/revendas', editar: id => `/api/administracao/revendas/${id}`, status: id => `/api/administracao/revendas/${id}/status`, campos: camposRevenda,
            links: v => [{ titulo: 'Administradores', url: `/administracao/revendas/${v.id}/usuarios` }] },
        clientes: { titulo: `Clientes · Revenda #${revendaId}`, lista: `/api/administracao${r}/clientes`, criar: `/api${r}/clientes`, editar: id => `/api/administracao${r}/clientes/${id}`, status: id => `/api${r}/clientes/${id}/status`, campos: camposCliente,
            links: v => [{ titulo: 'Lojas', url: `/administracao${r}/clientes/${v.id}/lojas` }, { titulo: 'Usuários', url: `/administracao${r}/clientes/${v.id}/usuarios` }] },
        lojas: { titulo: `Lojas · Cliente #${clienteId}`, lista: `/api/administracao${c}/lojas`, criar: `/api${c}/lojas`, editar: id => `/api/administracao${c}/lojas/${id}`, status: id => `/api${c}/lojas/${id}/status`, campos: camposLoja },
        usuariosRevenda: { titulo: `Administradores · Revenda #${revendaId}`, lista: `/api/administracao${r}/usuarios`, criar: `/api${r}/usuarios`, status: id => `/api/administracao${r}/usuarios/${id}/status`, campos: camposUsuario,
            ajuda: 'O usuário deve existir no Keycloak com o perfil ADMIN_REVENDA. Informe seu identificador (sub). O vínculo concede acesso à revenda; não cria uma conta de login.' },
        usuariosCliente: { titulo: `Usuários · Cliente #${clienteId}`, lista: `/api/administracao${c}/usuarios`, criar: `/api${c}/usuarios`, status: id => `/api/administracao${c}/usuarios/${id}/status`, campos: camposUsuario,
            ajuda: 'O usuário deve existir no Keycloak com o perfil ADMIN_CLIENTE. O vínculo permite acesso às lojas ativas deste cliente; não cria uma conta de login.' },
    }
    return <Colecao key={configs[tipo].lista} config={configs[tipo]} />
}
