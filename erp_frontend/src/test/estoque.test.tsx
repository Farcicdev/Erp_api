import { beforeEach, describe, expect, it, vi } from 'vitest'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { EstoqueProdutoPage } from '../pages/EstoqueProdutoPage'
import { EstoquePage } from '../pages/EstoquePage'
import { apiClient } from '../api/apiClient'

vi.mock('../api/apiClient', () => ({ apiClient: vi.fn() }))
vi.mock('../auth/keycloak', () => ({ default: { subject: 'usuario-teste' } }))
vi.mock('../contexts/useLoja', () => ({ useLoja: () => ({ lojaAtual: { id: 1, nomeFantasia: 'Loja teste' } }) }))
const produto = { produtoId: 8, codigoInterno: 'A', descricao: 'Arroz', unidade: 'KG', ativo: true, saldo: 0, estoqueMinimo: 2, precoVenda: null, versao: 0 }
const pagina = { content: [], totalElements: 0 }
const api = vi.mocked(apiClient)
function montar() { return render(<MemoryRouter initialEntries={['/estoque/8']}><Routes><Route path="/estoque/:produtoId" element={<EstoqueProdutoPage />} /></Routes></MemoryRouter>) }

beforeEach(() => {
    api.mockReset()
    api.mockImplementation(async url => url.includes('/movimentacoes') ? pagina : produto)
})
describe('Estoque', () => {
    it('recupera envio pendente após remontar e confirma com a mesma identificação', async () => {
        const usuario = userEvent.setup()
        let falhar = true
        api.mockImplementation(async (url, options) => {
            if (options?.method === 'POST') { if (falhar) throw new Error('Conexão interrompida'); return { id: 1 } }
            return url.includes('/movimentacoes') ? pagina : produto
        })
        const tela = montar()
        await screen.findByRole('heading', { name: 'Registrar movimentação' })
        await usuario.type(screen.getByLabelText(/Quantidade/), '3.125')
        await usuario.type(screen.getByLabelText(/Motivo/), 'Conferência física')
        await usuario.click(screen.getByRole('button', { name: 'Registrar movimentação' }))
        await screen.findByText('Conexão interrompida')
        const primeiro = api.mock.calls.find(([, options]) => options?.method === 'POST')?.[1]?.body
        expect(JSON.parse(String(primeiro))).toMatchObject({ quantidade: 3.125, motivo: 'Conferência física' })
        tela.unmount()
        falhar = false
        montar()
        await screen.findByRole('button', { name: 'Confirmar envio pendente' })
        expect(screen.getByLabelText(/Quantidade/)).toHaveValue(3.125)
        await usuario.click(screen.getByRole('button', { name: 'Confirmar envio pendente' }))
        await screen.findByText('Movimentação confirmada.')
        const envios = api.mock.calls.filter(([, options]) => options?.method === 'POST')
        expect(envios).toHaveLength(2)
        expect(envios[1][1]?.body).toBe(primeiro)
        expect(localStorage.length).toBe(0)
    })

    it('mostra conflito de preço sem anunciar sucesso', async () => {
        const usuario = userEvent.setup()
        api.mockImplementation(async (url, options) => {
            if (options?.method === 'PUT') throw new Error('Os parâmetros foram alterados. Recarregue os dados.')
            return url.includes('/movimentacoes') ? pagina : produto
        })
        montar()
        await screen.findByText('Preço e reposição')
        await usuario.type(screen.getByLabelText('Preço de venda (R$)'), '15.50')
        await usuario.click(screen.getByRole('button', { name: 'Salvar parâmetros' }))
        await screen.findByText('Os parâmetros foram alterados. Recarregue os dados.')
        const body = api.mock.calls.find(([, options]) => options?.method === 'PUT')?.[1]?.body
        expect(JSON.parse(String(body))).toEqual({ precoVenda: 15.5, estoqueMinimo: 2, versao: 0 })
        expect(screen.queryByText('Parâmetros atualizados.')).not.toBeInTheDocument()
    })

    it('lista produtos e envia os filtros selecionados à API', async () => {
        const usuario = userEvent.setup()
        api.mockResolvedValue({ content: [produto], totalElements: 1 })
        render(<MemoryRouter><EstoquePage /></MemoryRouter>)
        await screen.findByText('Arroz')
        expect(screen.getByRole('link', { name: 'Gerenciar' })).toHaveAttribute('href', '/estoque/8')
        await usuario.type(screen.getByLabelText('Descrição, código ou código de barras'), 'arroz')
        await usuario.click(screen.getByRole('button', { name: 'Buscar' }))
        await waitFor(() => expect(api.mock.calls.at(-1)?.[0]).toContain('busca=arroz'))
        await usuario.click(screen.getByRole('combobox', { name: 'Saldo' }))
        await usuario.click(within(screen.getByRole('listbox')).getByText('Negativo'))
        await waitFor(() => expect(api.mock.calls.at(-1)?.[0]).toContain('saldo=NEGATIVO'))
    })
})
