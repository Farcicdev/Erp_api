import keycloak from '../auth/keycloak'
import { lerOperacao, guardarOperacao, concluirOperacao } from '../utils/operacaoPendente'
import type { OperacaoEstoque } from '../utils/operacaoPendente'
import { useRef, useState } from 'react'
import type { FormEvent } from 'react'
import { Alert, Button, MenuItem, Paper, Stack, Table, TableBody, TableCell, TableContainer, TableHead, TablePagination, TableRow, TextField, Typography } from '@mui/material'
import { Link, useParams } from 'react-router'
import { apiClient } from '../api/apiClient'
import { ConsultaEstado } from '../components/ConsultaEstado'
import { useLoja } from '../contexts/useLoja'
import { useConsulta } from '../hooks/useConsulta'
import { dataHora, dinheiro, quantidade } from '../types/Gestao'
import type { ProdutoGestao, Movimentacao } from '../types/Gestao'
import type { PageResponse } from '../types/PageResponse'



function Parametros({ produto, url, concluido }: { produto: ProdutoGestao; url: string; concluido: () => void }) {
    const [preco, setPreco] = useState(produto.precoVenda === null ? '' : String(produto.precoVenda))
    const [minimo, setMinimo] = useState(String(produto.estoqueMinimo))
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)
    const ocupado = useRef(false)
    async function salvar(e: FormEvent) {
        e.preventDefault()
        if (ocupado.current) return
        ocupado.current = true; setSalvando(true); setErro('')
        try {
            await apiClient(url, { method: 'PUT', body: JSON.stringify({ precoVenda: preco === '' ? null : Number(preco), estoqueMinimo: Number(minimo), versao: produto.versao }) })
            concluido()
        } catch (e) { setErro(e instanceof Error ? e.message : 'Erro ao salvar.') }
        finally { ocupado.current = false; setSalvando(false) }
    }
    return <Paper component="form" variant="outlined" sx={{ p: 3 }} onSubmit={salvar}><Stack spacing={2}>
        <Typography variant="h6" component="h2">Preço e reposição</Typography>
        {erro && <Alert severity="error">{erro}</Alert>}
        <TextField label="Preço de venda (R$)" type="number" value={preco} onChange={e => setPreco(e.target.value)} disabled={salvando} helperText="Deixe vazio se o preço ainda não foi definido." slotProps={{ htmlInput: { min: 0, max: 9999999999999.99, step: '0.01' } }} />
        <TextField label="Estoque mínimo" type="number" required value={minimo} onChange={e => setMinimo(e.target.value)} disabled={salvando} slotProps={{ htmlInput: { min: 0, max: 999999999999.999, step: '0.001' } }} />
        <Button variant="contained" type="submit" disabled={salvando}>{salvando ? 'Salvando...' : 'Salvar parâmetros'}</Button>
    </Stack></Paper>
}

function MovimentoForm({ url, concluido }: { url: string; concluido: () => void }) {
    const chave = `erp.estoque.pendente:${keycloak.subject}:${url}`
    const [inicial] = useState(() => {
        try { return { operacao: lerOperacao(chave), erro: '' } }
        catch { return { operacao: null, erro: 'Não foi possível ler as operações pendentes neste navegador. Confira o histórico e o armazenamento do site antes de continuar.' } }
    })
    const [tipo, setTipo] = useState<'ENTRADA' | 'SAIDA'>(inicial.operacao?.tipo ?? 'ENTRADA')
    const [valor, setValor] = useState(inicial.operacao ? String(inicial.operacao.quantidade) : '')
    const [motivo, setMotivo] = useState(inicial.operacao?.motivo ?? '')
    const [pendente, setPendente] = useState<OperacaoEstoque | null>(inicial.operacao)
    const [erro, setErro] = useState('')
    const [salvando, setSalvando] = useState(false)
    const ocupado = useRef(false)
    async function salvar(e: FormEvent) {
        e.preventDefault()
        if (ocupado.current || inicial.erro) return
        if (!motivo.trim()) { setErro('Informe o motivo.'); return }
        const operacao: OperacaoEstoque = pendente ?? { operacaoId: crypto.randomUUID(), tipo, quantidade: Number(valor), motivo: motivo.trim(), ocorridoEm: new Date().toISOString() }
        try { guardarOperacao(chave, operacao) }
        catch { setErro('Não foi possível guardar a operação neste navegador. Libere o armazenamento do site antes de enviar.'); return }
        setPendente(operacao); ocupado.current = true; setSalvando(true); setErro('')
        try {
            await apiClient(url, { method: 'POST', body: JSON.stringify(operacao) })
            concluirOperacao(chave, operacao.operacaoId)
            setPendente(null); setValor(''); setMotivo(''); concluido()
        } catch (e) { setErro(e instanceof Error ? e.message : 'Erro ao registrar movimentação.') }
        finally { ocupado.current = false; setSalvando(false) }
    }
    return <Paper component="form" variant="outlined" sx={{ p: 3 }} onSubmit={salvar}><Stack spacing={2}>
        <Typography variant="h6" component="h2">Registrar movimentação</Typography>
        {inicial.erro && <Alert severity="error">{inicial.erro}</Alert>}
        {erro && <Alert severity="error">{erro}</Alert>}
        {pendente && !salvando && <Alert severity="warning">O envio ainda não foi confirmado. Tente novamente para consultar ou concluir a mesma operação, sem duplicar o saldo. Confira o histórico antes de iniciar outra movimentação.</Alert>}
        <TextField label="Tipo" select value={tipo} onChange={e => setTipo(e.target.value as 'ENTRADA' | 'SAIDA')} disabled={!!pendente}>
            <MenuItem value="ENTRADA">Entrada</MenuItem><MenuItem value="SAIDA">Saída</MenuItem>
        </TextField>
        <TextField label="Quantidade" type="number" required value={valor} onChange={e => setValor(e.target.value)} disabled={!!pendente} slotProps={{ htmlInput: { min: '0.001', max: '999999999999.999', step: '0.001' } }} />
        <TextField label="Motivo" required multiline value={motivo} onChange={e => setMotivo(e.target.value)} disabled={!!pendente} slotProps={{ htmlInput: { maxLength: 500 } }} />
        <Button type="submit" variant="contained" disabled={salvando || !!inicial.erro}>{salvando ? 'Registrando...' : pendente ? 'Confirmar envio pendente' : 'Registrar movimentação'}</Button>
        {pendente && !salvando && <Button onClick={() => { if (window.confirm('Confira o histórico: a operação pode ter sido processada. Deseja liberar o formulário para uma nova operação?')) { try { concluirOperacao(chave, pendente.operacaoId); setPendente(null); setErro('') } catch { setErro('Não foi possível liberar o registro local.') } } }}>Liberar formulário</Button>}
    </Stack></Paper>
}

function ConteudoEstoqueProduto() {
    const { produtoId } = useParams()
    const { lojaAtual } = useLoja()
    const [pagina, setPagina] = useState(0)
    const [sucesso, setSucesso] = useState('')
    const valido = Number.isSafeInteger(Number(produtoId)) && Number(produtoId) > 0
    const base = `/api/lojas/${lojaAtual?.id}`
    const produto = useConsulta<ProdutoGestao>(lojaAtual && valido ? `${base}/gestao/produtos/${produtoId}` : null)
    const historico = useConsulta<PageResponse<Movimentacao>>(lojaAtual && valido ? `${base}/estoques/${produtoId}/movimentacoes?page=${pagina}&size=20` : null)
    function atualizar(mensagem: string) { setSucesso(mensagem); produto.recarregar(); historico.recarregar() }
    if (!valido) return <Alert severity="error">Produto inválido.</Alert>
    return <Stack spacing={2}>
        <Button component={Link} to="/estoque" sx={{ alignSelf: 'flex-start' }}>Voltar ao estoque</Button>
        <Typography variant="h4" component="h1">{produto.dados?.descricao ?? 'Estoque do produto'}</Typography>
        <ConsultaEstado {...produto} />
        {sucesso && <Alert severity="success" onClose={() => setSucesso('')}>{sucesso}</Alert>}
        {produto.dados && <>
            <Typography>Código {produto.dados.codigoInterno} · Saldo: <strong>{quantidade(produto.dados.saldo)} {produto.dados.unidade}</strong> · Preço: {dinheiro(produto.dados.precoVenda)}</Typography>
            {produto.dados.saldo < 0 && <Alert severity="warning">Saldo negativo. Confira as movimentações e faça o ajuste conforme a contagem física.</Alert>}
            {!produto.dados.ativo && <Alert severity="info">Produto inativo. O histórico e os ajustes de estoque continuam disponíveis.</Alert>}
            <Stack direction={{ xs: 'column', md: 'row' }} spacing={2} sx={{ '& > *': { flex: 1 } }}>
                <MovimentoForm url={`${base}/estoques/${produtoId}/movimentacoes`} concluido={() => atualizar('Movimentação confirmada.')} />
                <Parametros key={produto.dados.versao} produto={produto.dados} url={`${base}/gestao/produtos/${produtoId}/parametros`} concluido={() => atualizar('Parâmetros atualizados.')} />
            </Stack>
        </>}
        <Typography variant="h6" component="h2">Histórico de movimentações</Typography>
        <ConsultaEstado {...historico} />
        {historico.dados && <Paper variant="outlined">
            {!historico.dados.content.length && <Alert severity="info">Nenhuma movimentação registrada.</Alert>}
            <TableContainer><Table aria-label="Histórico de estoque"><TableHead><TableRow>{['Ocorrência', 'Recebimento', 'Tipo / origem', 'Quantidade', 'Saldo anterior → posterior', 'Motivo', 'Usuário'].map(c => <TableCell key={c}>{c}</TableCell>)}</TableRow></TableHead>
                <TableBody>{historico.dados.content.map(m => <TableRow key={m.id}><TableCell>{dataHora(m.ocorridoEm)}</TableCell><TableCell>{dataHora(m.criadoEm)}</TableCell><TableCell>{m.tipo} / {m.origem}</TableCell><TableCell>{quantidade(m.quantidade)}</TableCell><TableCell>{quantidade(m.saldoAnterior)} → {quantidade(m.saldoPosterior)}</TableCell><TableCell>{m.motivo}</TableCell><TableCell>#{m.usuarioId}</TableCell></TableRow>)}</TableBody>
            </Table></TableContainer>
            <TablePagination component="div" count={historico.dados.totalElements} page={pagina} rowsPerPage={20} rowsPerPageOptions={[20]} onPageChange={(_, p) => setPagina(p)} />
        </Paper>}
    </Stack>
}

export function EstoqueProdutoPage() {
    const { produtoId } = useParams()
    const { lojaAtual } = useLoja()
    return <ConteudoEstoqueProduto key={`${lojaAtual?.id}:${produtoId}`} />
}
