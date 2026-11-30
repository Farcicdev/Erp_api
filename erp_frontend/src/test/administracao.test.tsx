import { beforeEach, expect, it, vi } from 'vitest'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes } from 'react-router'
import { AdministracaoColecao } from '../pages/AdministracaoPage'
import { RequireRole } from '../routes/RequireRole'
import { apiClient } from '../api/apiClient'
import keycloak from '../auth/keycloak'
vi.mock('../api/apiClient', () => ({ apiClient: vi.fn() }))
vi.mock('../auth/keycloak', () => ({ default: { hasResourceRole: vi.fn(() => true) } }))
const api = vi.mocked(apiClient)
beforeEach(() => { api.mockReset(); vi.mocked(keycloak.hasResourceRole).mockReturnValue(true) })
function montar() {
    render(<MemoryRouter initialEntries={['/revendas/7/clientes']}><Routes><Route path="/revendas/:revendaId/clientes" element={<AdministracaoColecao tipo="clientes" />} /></Routes></MemoryRouter>)
}
it('cadastra cliente na revenda da rota e atualiza a listagem', async () => {
    api.mockResolvedValue({ content: [], totalElements: 0 })
    const usuario = userEvent.setup()
    montar()
    await screen.findByText('Nenhum registro cadastrado.')
    await usuario.click(screen.getByRole('button', { name: 'Novo registro' }))
    const dialogo = within(screen.getByRole('dialog'))
    await usuario.type(dialogo.getByLabelText(/Nome/), 'Cliente novo')
    await usuario.click(dialogo.getByRole('button', { name: 'Salvar' }))
    await screen.findByText('Registro salvo.')
    const envio = api.mock.calls.find(([, o]) => o?.method === 'POST')
    expect(envio?.[0]).toBe('/api/revendas/7/clientes')
    expect(JSON.parse(String(envio?.[1]?.body)).nome).toBe('Cliente novo')
})
it('exige confirmação para reativar cliente', async () => {
    api.mockResolvedValue({ content: [{ id: 4, nome: 'Cliente antigo', ativo: false }], totalElements: 1 })
    const usuario = userEvent.setup()
    montar()
    await screen.findByText('Cliente antigo')
    await usuario.click(screen.getByRole('button', { name: 'Reativar' }))
    expect(api.mock.calls.some(([, o]) => o?.method === 'PATCH')).toBe(false)
    await usuario.click(within(screen.getByRole('dialog')).getByRole('button', { name: 'Confirmar' }))
    await waitFor(() => expect(api).toHaveBeenCalledWith('/api/revendas/7/clientes/4/status', { method: 'PATCH', body: '{"ativo":true}' }))
})
it('não renderiza páginas administrativas para perfil sem permissão', () => {
    vi.mocked(keycloak.hasResourceRole).mockReturnValue(false)
    render(<MemoryRouter initialEntries={['/admin']}><Routes><Route path="/dashboard" element={<p>Início</p>} /><Route element={<RequireRole roles={['OWNER']} />}><Route path="/admin" element={<p>Área administrativa</p>} /></Route></Routes></MemoryRouter>)
    expect(screen.getByText('Início')).toBeInTheDocument()
    expect(screen.queryByText('Área administrativa')).not.toBeInTheDocument()
})
